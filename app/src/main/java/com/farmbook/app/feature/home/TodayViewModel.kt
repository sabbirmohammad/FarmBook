package com.farmbook.app.feature.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.farmbook.app.core.designsystem.component.DeltaDirection
import com.farmbook.app.core.designsystem.theme.ProjectModuleType
import com.farmbook.app.domain.formulas.CareRoutineEvaluator
import com.farmbook.app.domain.model.CareRoutine
import com.farmbook.app.domain.model.LedgerEntry
import com.farmbook.app.domain.model.LedgerKind
import com.farmbook.app.domain.model.ProjectStatus
import com.farmbook.app.domain.model.TaskItem
import com.farmbook.app.domain.model.TaskStatus
import com.farmbook.app.domain.repository.CareRoutineRepository
import com.farmbook.app.domain.repository.CowCareRepository
import com.farmbook.app.domain.repository.CowRepository
import com.farmbook.app.domain.repository.FarmRepository
import com.farmbook.app.domain.repository.FinanceRepository
import com.farmbook.app.domain.repository.LabourInventoryRepository
import com.farmbook.app.domain.repository.UserPreferencesRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.LocalDate
import java.time.YearMonth
import javax.inject.Inject
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class TodayProjectSummary(
    val id: String,
    val name: String,
    val type: ProjectModuleType,
    val netProfitMinor: Long,
    val deltaMinor: Long?,
    val deltaDirection: DeltaDirection,
    val sparklinePoints: List<Float>,
    val isActive: Boolean
)

data class TodayAlert(
    val id: String,
    val kind: TodayAlertKind,
    val param1: String,
    val param2: String = "",
    val int1: Int = 0,
    val int2: Int = 0,
    val double1: Double = 0.0,
    val date1: LocalDate? = null,
    val projectId: String? = null,
    val projectName: String? = null
)

enum class TodayAlertKind {
    LOW_STOCK,
    OVERDUE_WEIGHING,
    MILK_WITHDRAWAL
}

data class TodayUiState(
    val isLoading: Boolean = true,
    val farmName: String = "",
    val date: LocalDate = LocalDate.now(),
    val monthNetProfitMinor: Long = 0L,
    val monthIncomeMinor: Long = 0L,
    val monthCostMinor: Long = 0L,
    val prevMonthNetProfitMinor: Long = 0L,
    val projects: List<TodayProjectSummary> = emptyList(),
    val dueTasks: List<TaskItem> = emptyList(),
    val dueRoutines: List<CareRoutine> = emptyList(),
    val alerts: List<TodayAlert> = emptyList(),
    val topInsightProjectName: String? = null,
    val topInsightNetMinor: Long? = null,
    val showStarterChecklist: Boolean = false
)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class TodayViewModel @Inject constructor(
    private val farmRepository: FarmRepository,
    private val financeRepository: FinanceRepository,
    private val labourInventoryRepository: LabourInventoryRepository,
    private val cowRepository: CowRepository,
    private val cowCareRepository: CowCareRepository,
    private val careRoutineRepository: CareRoutineRepository,
    preferencesRepository: UserPreferencesRepository
) : ViewModel() {

    private val today: LocalDate = LocalDate.now()

    private val cowAlertsFlow: Flow<List<TodayAlert>> = farmRepository.observeAllProjects()
        .combine(preferencesRepository.preferences) { projects, prefs ->
            projects.filter { it.type == ProjectModuleType.COW } to prefs.reminderWeighIntervalDays
        }
        .flatMapLatest { (cowProjects, intervalDays) ->
            if (cowProjects.isEmpty()) {
                flowOf(emptyList())
            } else {
                val perProjectFlows = cowProjects.map { proj ->
                    combine(
                        cowRepository.observeOverdueWeighing(proj.id, intervalDays, today),
                        cowCareRepository.observeProjectHealthEvents(proj.id),
                        cowRepository.observeAnimals(proj.id)
                    ) { overdue, health, animals ->
                        val animalNames = animals.associateBy { it.id }
                        buildList {
                            if (overdue.isNotEmpty()) {
                                add(
                                    TodayAlert(
                                        id = "overdue-${proj.id}",
                                        kind = TodayAlertKind.OVERDUE_WEIGHING,
                                        param1 = proj.name,
                                        int1 = overdue.size,
                                        int2 = intervalDays,
                                        projectId = proj.id,
                                        projectName = proj.name
                                    )
                                )
                            }
                            health.forEach { ev ->
                                val milkDays = ev.withdrawalMilkDays ?: 0
                                val safeDate = ev.date.plusDays(milkDays.toLong())
                                if (milkDays > 0 && !safeDate.isBefore(today)) {
                                    val animal = animalNames[ev.animalId]
                                    val label = animal?.name?.ifBlank { animal.tag } ?: animal?.tag.orEmpty()
                                    add(
                                        TodayAlert(
                                            id = "withdrawal-${ev.id}",
                                            kind = TodayAlertKind.MILK_WITHDRAWAL,
                                            param1 = label,
                                            date1 = safeDate,
                                            projectId = proj.id,
                                            projectName = proj.name
                                        )
                                    )
                                }
                            }
                        }
                    }
                }
                combine(perProjectFlows) { lists -> lists.flatMap { it } }
            }
        }

    private val allAlertsFlow: Flow<List<TodayAlert>> = combine(
        farmRepository.observeAllProjects(),
        labourInventoryRepository.observeInventoryBalances(),
        cowAlertsFlow
    ) { projects, inventory, cowAlerts ->
        val projectNames = projects.associate { it.id to it.name }
        val stockAlerts = inventory.filter { it.isLowStock }.map { bal ->
            TodayAlert(
                id = "stock-${bal.item.id}",
                kind = TodayAlertKind.LOW_STOCK,
                param1 = bal.item.name,
                param2 = bal.item.unit,
                double1 = bal.onHandQty,
                projectId = bal.item.projectId,
                projectName = bal.item.projectId?.let { projectNames[it] }
            )
        }
        stockAlerts + cowAlerts
    }

    private data class TodayPrimaryInputs(
        val farm: com.farmbook.app.domain.model.Farm?,
        val projects: List<com.farmbook.app.domain.model.Project>,
        val entries: List<LedgerEntry>
    )

    val uiState: StateFlow<TodayUiState> = combine(
        combine(
            farmRepository.observePrimaryFarm(),
            farmRepository.observeAllProjects(),
            financeRepository.observeAllEntries()
        ) { farm, projects, entries -> TodayPrimaryInputs(farm, projects, entries) },
        combine(
            farmRepository.observeAllTasks(),
            allAlertsFlow,
            careRoutineRepository.observeAll()
        ) { tasks, alerts, routines -> Triple(tasks, alerts, routines) }
    ) { primary, secondary ->
        val (farm, projects, entries) = primary
        val (tasks, alerts, routines) = secondary
        val nowMillis = System.currentTimeMillis()
        val dueSoonCutoff = nowMillis + 24L * 3_600_000L
        val dueRoutines = routines
            .filter {
                it.active &&
                    (CareRoutineEvaluator.isDueOrOverdue(it, nowMillis) || it.nextDueAtMillis <= dueSoonCutoff)
            }
            .sortedBy { it.nextDueAtMillis }
        val thisMonth = YearMonth.from(today)
        val lastMonth = thisMonth.minusMonths(1)
        val thisMonthEntries = entries.filter { YearMonth.from(it.date) == thisMonth }
        val lastMonthEntries = entries.filter { YearMonth.from(it.date) == lastMonth }

        val monthIncome = thisMonthEntries.filter { it.kind == LedgerKind.INCOME }.sumOf { it.amountMinor }
        val monthCost = thisMonthEntries
            .filter { it.kind == LedgerKind.EXPENSE || it.kind == LedgerKind.LABOUR }
            .sumOf { it.amountMinor }
        val monthNet = monthIncome - monthCost

        val prevIncome = lastMonthEntries.filter { it.kind == LedgerKind.INCOME }.sumOf { it.amountMinor }
        val prevCost = lastMonthEntries
            .filter { it.kind == LedgerKind.EXPENSE || it.kind == LedgerKind.LABOUR }
            .sumOf { it.amountMinor }
        val prevNet = prevIncome - prevCost

        val projectSummaries = projects.map { proj ->
            val projMonthEntries = thisMonthEntries.filter { it.projectId == proj.id }
            val pIncome = projMonthEntries.filter { it.kind == LedgerKind.INCOME }.sumOf { it.amountMinor }
            val pCost = projMonthEntries
                .filter { it.kind == LedgerKind.EXPENSE || it.kind == LedgerKind.LABOUR }
                .sumOf { it.amountMinor }
            val pNet = pIncome - pCost

            val projLastEntries = lastMonthEntries.filter { it.projectId == proj.id }
            val lastNet = projLastEntries.filter { it.kind == LedgerKind.INCOME }.sumOf { it.amountMinor } -
                projLastEntries
                    .filter { it.kind == LedgerKind.EXPENSE || it.kind == LedgerKind.LABOUR }
                    .sumOf { it.amountMinor }
            val delta = pNet - lastNet
            val dir = when {
                delta > 0L -> DeltaDirection.GAIN
                delta < 0L -> DeltaDirection.LOSS
                else -> DeltaDirection.NEUTRAL
            }
            val sparkline = build14DaySparkline(entries.filter { it.projectId == proj.id }, today)
            TodayProjectSummary(
                id = proj.id,
                name = proj.name,
                type = proj.type,
                netProfitMinor = pNet,
                deltaMinor = if (projLastEntries.isEmpty() && projMonthEntries.isEmpty()) null else delta,
                deltaDirection = dir,
                sparklinePoints = sparkline,
                isActive = proj.status == ProjectStatus.ACTIVE
            )
        }

        val topProj = projectSummaries.maxByOrNull { it.netProfitMinor }
        val dueTasks = tasks.filter { it.status == TaskStatus.PENDING && !it.dueAt.isAfter(today.plusDays(1)) }

        TodayUiState(
            isLoading = false,
            farmName = farm?.name.orEmpty(),
            date = today,
            monthNetProfitMinor = monthNet,
            monthIncomeMinor = monthIncome,
            monthCostMinor = monthCost,
            prevMonthNetProfitMinor = prevNet,
            projects = projectSummaries,
            dueTasks = dueTasks,
            dueRoutines = dueRoutines,
            alerts = alerts,
            topInsightProjectName = topProj?.name?.takeIf { thisMonthEntries.isNotEmpty() },
            topInsightNetMinor = topProj?.netProfitMinor?.takeIf { thisMonthEntries.isNotEmpty() },
            showStarterChecklist = entries.isEmpty() && tasks.isEmpty()
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = TodayUiState(isLoading = true)
    )

    fun completeTask(taskId: String) {
        viewModelScope.launch {
            farmRepository.updateTaskStatus(taskId, TaskStatus.DONE)
        }
    }

    fun reopenTask(taskId: String) {
        viewModelScope.launch {
            farmRepository.updateTaskStatus(taskId, TaskStatus.PENDING)
        }
    }

    fun completeRoutine(routineId: String, onDone: (CareRoutine?) -> Unit = {}) {
        viewModelScope.launch {
            val updated = careRoutineRepository.markCompleted(routineId, System.currentTimeMillis())
            onDone(updated)
        }
    }

    private fun build14DaySparkline(entries: List<LedgerEntry>, today: LocalDate): List<Float> {
        var cumulative = 0L
        val byDate = entries.groupBy { it.date }
        return (13 downTo 0).map { daysAgo ->
            val day = today.minusDays(daysAgo.toLong())
            val dayNet = byDate[day].orEmpty().sumOf { entry ->
                when (entry.kind) {
                    LedgerKind.INCOME -> entry.amountMinor
                    LedgerKind.EXPENSE, LedgerKind.LABOUR -> -entry.amountMinor
                    LedgerKind.INVESTMENT -> 0L
                }
            }
            cumulative += dayNet
            cumulative.toFloat()
        }
    }
}
