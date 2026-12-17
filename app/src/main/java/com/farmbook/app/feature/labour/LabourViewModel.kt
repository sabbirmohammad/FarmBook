package com.farmbook.app.feature.labour

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.farmbook.app.core.common.money.MoneyFormatter
import com.farmbook.app.domain.formulas.FinanceEngineFormulas
import com.farmbook.app.domain.model.Attendance
import com.farmbook.app.domain.model.AttendanceStatus
import com.farmbook.app.domain.model.LedgerEntry
import com.farmbook.app.domain.model.LedgerKind
import com.farmbook.app.domain.model.PayType
import com.farmbook.app.domain.model.Project
import com.farmbook.app.domain.model.WagePayment
import com.farmbook.app.domain.model.WagePaymentType
import com.farmbook.app.domain.model.Worker
import com.farmbook.app.domain.repository.FarmRepository
import com.farmbook.app.domain.repository.FinanceRepository
import com.farmbook.app.domain.repository.LabourInventoryRepository
import com.farmbook.app.domain.repository.UserPreferencesRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.LocalDate
import java.time.YearMonth
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class WorkerSummary(
    val worker: Worker,
    val earnedMinor: Long,
    val paidMinor: Long,
    val dueMinor: Long,
    val selectedDateStatus: AttendanceStatus?
)

data class LabourUiState(
    val currencyCode: String = "USD",
    val selectedDate: LocalDate = LocalDate.now(),
    val projects: List<Project> = emptyList(),
    val selectedProjectId: String? = null,
    val workers: List<WorkerSummary> = emptyList(),
    val monthPayrollMinor: Long = 0L
)

@HiltViewModel
class LabourViewModel @Inject constructor(
    private val farmRepository: FarmRepository,
    private val financeRepository: FinanceRepository,
    private val labourRepository: LabourInventoryRepository,
    preferencesRepository: UserPreferencesRepository
) : ViewModel() {

    private val selectedDateFlow = MutableStateFlow(LocalDate.now())
    private val selectedProjectFlow = MutableStateFlow<String?>(null)

    val uiState: StateFlow<LabourUiState> = combine(
        farmRepository.observeAllProjects(),
        labourRepository.observeAllWorkers(),
        labourRepository.observeAllAttendance(),
        labourRepository.observeAllWagePayments(),
        combine(preferencesRepository.preferences, selectedDateFlow, selectedProjectFlow) { prefs, date, projId ->
            Triple(prefs, date, projId)
        }
    ) { projects, workers, attendance, payments, (prefs, selectedDate, selectedProjId) ->
        val activeProjId = selectedProjId ?: projects.firstOrNull()?.id
        val attByWorker = attendance.groupBy { it.workerId }
        val payByWorker = payments.groupBy { it.workerId }

        val summaries = workers.map { worker ->
            val wAtt = attByWorker[worker.id].orEmpty()
            val wPay = payByWorker[worker.id].orEmpty()
            val earned = FinanceEngineFormulas.workerEarnedMinor(worker.payType, worker.rateMinor, wAtt)
            val paid = wPay.sumOf { it.amountMinor }
            val statusToday = wAtt.firstOrNull { it.date == selectedDate }?.status
            WorkerSummary(
                worker = worker,
                earnedMinor = earned,
                paidMinor = paid,
                dueMinor = FinanceEngineFormulas.workerWageDueMinor(earned, paid),
                selectedDateStatus = statusToday
            )
        }

        val currentMonth = YearMonth.from(selectedDate)
        val monthPaid = payments
            .filter { YearMonth.from(it.date) == currentMonth }
            .sumOf { it.amountMinor }

        LabourUiState(
            currencyCode = prefs.currencyCode,
            selectedDate = selectedDate,
            projects = projects,
            selectedProjectId = activeProjId,
            workers = summaries,
            monthPayrollMinor = monthPaid
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = LabourUiState()
    )

    fun selectDate(date: LocalDate) {
        selectedDateFlow.value = date
    }

    fun selectProject(projectId: String) {
        selectedProjectFlow.value = projectId
    }

    fun addWorker(name: String, phone: String, payType: PayType, rateText: String, currencyCode: String) {
        val rateMinor = MoneyFormatter.fromMajorString(rateText, currencyCode) ?: return
        if (name.isBlank() || rateMinor <= 0L) return
        viewModelScope.launch {
            val farm = farmRepository.getPrimaryFarm() ?: return@launch
            labourRepository.saveWorker(
                Worker(
                    farmId = farm.id,
                    name = name.trim(),
                    phone = phone.trim().ifBlank { null },
                    payType = payType,
                    rateMinor = rateMinor
                )
            )
        }
    }

    fun recordAttendance(workerId: String, projectId: String, status: AttendanceStatus) {
        val date = selectedDateFlow.value
        viewModelScope.launch {
            labourRepository.saveAttendance(
                Attendance(
                    id = "att-$workerId-${date.toEpochDay()}",
                    workerId = workerId,
                    projectId = projectId,
                    date = date,
                    status = status,
                    hours = when (status) {
                        AttendanceStatus.PRESENT -> 8.0
                        AttendanceStatus.HALF -> 4.0
                        AttendanceStatus.ABSENT -> 0.0
                    }
                )
            )
        }
    }

    fun payWorker(
        worker: Worker,
        projectId: String,
        amountText: String,
        type: WagePaymentType,
        currencyCode: String,
        note: String
    ) {
        val minor = MoneyFormatter.fromMajorString(amountText, currencyCode) ?: return
        if (minor <= 0L) return
        val today = LocalDate.now()
        viewModelScope.launch {
            val payment = WagePayment(
                workerId = worker.id,
                projectId = projectId,
                amountMinor = minor,
                date = today,
                type = type,
                note = note.ifBlank { null }
            )
            labourRepository.saveWagePayment(payment)
            financeRepository.saveEntry(
                LedgerEntry(
                    projectId = projectId,
                    kind = LedgerKind.LABOUR,
                    category = "Wages · ${type.name.lowercase().replaceFirstChar { it.uppercase() }}",
                    amountMinor = minor,
                    date = today,
                    partyName = worker.name,
                    note = note.ifBlank { "Worker wage payment" }
                )
            )
        }
    }
}
