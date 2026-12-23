package com.farmbook.app.feature.poultry

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.farmbook.app.core.common.units.FeedUnit
import com.farmbook.app.core.common.units.TemperatureUnit
import com.farmbook.app.core.navigation.FarmBookRoute
import com.farmbook.app.domain.formulas.BatchClosingReport
import com.farmbook.app.domain.formulas.PoultryFormulas
import com.farmbook.app.domain.model.Batch
import com.farmbook.app.domain.model.BatchDaily
import com.farmbook.app.domain.model.BatchHealthEvent
import com.farmbook.app.domain.model.BatchSnapshot
import com.farmbook.app.domain.model.BatchStatus
import com.farmbook.app.domain.model.BatchWeighing
import com.farmbook.app.domain.model.EggRecord
import com.farmbook.app.domain.model.StandardCurve
import com.farmbook.app.domain.model.UnitProfit
import com.farmbook.app.domain.model.UnitType
import com.farmbook.app.domain.repository.FinanceRepository
import com.farmbook.app.domain.repository.PoultryCareRepository
import com.farmbook.app.domain.repository.PoultryRepository
import com.farmbook.app.domain.repository.UserPreferencesRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class BatchDetailUiState(
    val isLoading: Boolean = true,
    val projectId: String = "",
    val snapshot: BatchSnapshot? = null,
    val dailies: List<BatchDaily> = emptyList(),
    val weighings: List<BatchWeighing> = emptyList(),
    val eggRecords: List<EggRecord> = emptyList(),
    val healthEvents: List<BatchHealthEvent> = emptyList(),
    val strainCurves: List<StandardCurve> = emptyList(),
    val closingReport: BatchClosingReport? = null,
    val unitProfit: UnitProfit? = null,
    val feedUnit: FeedUnit = FeedUnit.KG,
    val temperatureUnit: TemperatureUnit = TemperatureUnit.CELSIUS
)

private data class BatchRecordsBundle(
    val batch: Batch?,
    val dailies: List<BatchDaily>,
    val weighings: List<BatchWeighing>,
    val eggs: List<EggRecord>,
    val health: List<BatchHealthEvent>
)

@HiltViewModel
class BatchDetailViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val poultryRepository: PoultryRepository,
    private val poultryCareRepository: PoultryCareRepository,
    private val financeRepository: FinanceRepository,
    preferencesRepository: UserPreferencesRepository
) : ViewModel() {

    private val route = savedStateHandle.toRoute<FarmBookRoute.BatchDetail>()
    private val projectId: String = route.projectId
    private val batchId: String = route.batchId

    private val recordsFlow: Flow<BatchRecordsBundle> = combine(
        poultryRepository.observeBatch(batchId),
        poultryRepository.observeBatchDailies(batchId),
        poultryRepository.observeBatchWeighings(batchId),
        poultryCareRepository.observeBatchEggRecords(batchId),
        poultryCareRepository.observeBatchHealthEvents(batchId)
    ) { batch, dailies, weighings, eggs, health ->
        BatchRecordsBundle(batch, dailies, weighings, eggs, health)
    }

    val uiState: StateFlow<BatchDetailUiState> = combine(
        recordsFlow,
        poultryRepository.observeStandardCurvesForProject(projectId),
        financeRepository.observeUnitProfit(UnitType.BATCH, batchId),
        preferencesRepository.preferences
    ) { records, curves, profit, prefs ->
        val today = LocalDate.now()
        val batch = records.batch
        if (batch == null) {
            BatchDetailUiState(isLoading = false, projectId = projectId)
        } else {
            val snap = PoultryFormulas.computeBatchSnapshot(
                batch = batch,
                dailies = records.dailies,
                weighings = records.weighings,
                eggs = records.eggs,
                today = today
            )
            val allCurves = curves.ifEmpty { PoultryFormulas.defaultStandardCurves() }
            val matchingCurves = allCurves.filter {
                it.strain.equals(batch.strain, ignoreCase = true) ||
                    it.birdType == batch.batchType
            }
            val totalCost = maxOf(profit.costMinor, batch.chickCostMinor)
            BatchDetailUiState(
                isLoading = false,
                projectId = projectId,
                snapshot = snap,
                dailies = records.dailies.sortedByDescending { it.date },
                weighings = records.weighings.sortedBy { it.ageDays },
                eggRecords = records.eggs.sortedBy { it.date },
                healthEvents = records.health.sortedBy { it.date },
                strainCurves = matchingCurves.ifEmpty { allCurves }.sortedBy { it.dayOrWeek },
                closingReport = PoultryFormulas.computeClosingReport(snap, totalCost),
                unitProfit = profit,
                feedUnit = prefs.feedUnit,
                temperatureUnit = prefs.temperatureUnit
            )
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = BatchDetailUiState(projectId = projectId)
    )

    fun saveDaily(daily: BatchDaily) {
        viewModelScope.launch {
            val existing = poultryRepository.getDailyForDate(daily.batchId, daily.date)
            poultryRepository.saveDaily(if (existing != null) daily.copy(id = existing.id) else daily)
        }
    }

    fun saveWeighing(sampleCount: Int, totalWeightKg: Double, individualWeightsG: List<Double>) {
        val snap = uiState.value.snapshot ?: return
        viewModelScope.launch {
            val date = LocalDate.now()
            val ageDays = ChronoUnit.DAYS.between(snap.batch.placementDate, date).toInt().coerceAtLeast(1)
            val stats = PoultryFormulas.analyzeIndividualWeightsG(individualWeightsG)
            val count = stats?.sampleCount ?: sampleCount
            val kg = stats?.totalWeightKg ?: totalWeightKg
            val avgG = stats?.avgWeightG ?: PoultryFormulas.sampleAvgWeightG(kg, count) ?: return@launch
            val fcr = PoultryFormulas.cumulativeFcr(snap.totalFeedKg, snap.liveCount, avgG)
            poultryRepository.saveWeighing(
                BatchWeighing(
                    batchId = batchId,
                    date = date,
                    ageDays = ageDays,
                    sampleCount = count,
                    totalWeightKg = kg,
                    avgWeightG = avgG,
                    uniformityPct = stats?.uniformityPct,
                    cvPct = stats?.cvPct,
                    fcrSoFar = fcr
                )
            )
        }
    }

    fun loadStandardVaccines() {
        val batch = uiState.value.snapshot?.batch ?: return
        viewModelScope.launch {
            poultryCareRepository.saveHealthEvents(PoultryFormulas.defaultVaccinationSchedule(batch))
        }
    }

    fun toggleHealthDone(event: BatchHealthEvent) {
        viewModelScope.launch {
            poultryCareRepository.saveHealthEvents(listOf(event.copy(done = !event.done)))
        }
    }

    fun closeBatch() {
        val batch = uiState.value.snapshot?.batch ?: return
        viewModelScope.launch {
            poultryRepository.saveBatch(batch.copy(status = BatchStatus.CLOSED, closedDate = LocalDate.now()))
        }
    }
}
