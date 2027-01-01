package com.farmbook.app.feature.poultry

import android.content.Context
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.farmbook.app.R
import com.farmbook.app.core.common.units.EggUnit
import com.farmbook.app.core.common.units.FeedUnit
import com.farmbook.app.core.common.units.TemperatureUnit
import com.farmbook.app.core.navigation.FarmBookRoute
import com.farmbook.app.domain.formulas.BatchComparison
import com.farmbook.app.domain.formulas.BatchEconomics
import com.farmbook.app.domain.formulas.PoultryFormulas
import com.farmbook.app.domain.model.Batch
import com.farmbook.app.domain.model.BatchDaily
import com.farmbook.app.domain.model.BatchHealthEvent
import com.farmbook.app.domain.model.BatchSnapshot
import com.farmbook.app.domain.model.BatchStatus
import com.farmbook.app.domain.model.BatchWeighing
import com.farmbook.app.domain.model.CategoryTotal
import com.farmbook.app.domain.model.EggRecord
import com.farmbook.app.domain.model.House
import com.farmbook.app.domain.model.InventoryBalance
import com.farmbook.app.domain.model.InventoryCategory
import com.farmbook.app.domain.model.LedgerEntry
import com.farmbook.app.domain.model.LedgerKind
import com.farmbook.app.domain.model.MonthlyCashPoint
import com.farmbook.app.domain.model.PoultryBatchType
import com.farmbook.app.domain.model.ProjectPnL
import com.farmbook.app.domain.model.StandardCurve
import com.farmbook.app.domain.model.StockMovement
import com.farmbook.app.domain.model.UnitType
import com.farmbook.app.domain.repository.FinanceRepository
import com.farmbook.app.domain.repository.LabourInventoryRepository
import com.farmbook.app.domain.repository.PoultryCareRepository
import com.farmbook.app.domain.repository.PoultryRepository
import com.farmbook.app.domain.repository.UserPreferencesRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import java.time.LocalDate
import java.time.YearMonth
import java.time.temporal.ChronoUnit
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class PoultryHubUiState(
    val isLoading: Boolean = true,
    val projectId: String = "",
    val houses: List<House> = emptyList(),
    val batches: List<Batch> = emptyList(),
    val snapshots: List<BatchSnapshot> = emptyList(),
    val filteredSnapshots: List<BatchSnapshot> = emptyList(),
    val batchEconomics: List<BatchEconomics> = emptyList(),
    val batchComparison: BatchComparison? = null,
    val statusFilter: BatchStatus? = BatchStatus.ACTIVE,
    val dailies: List<BatchDaily> = emptyList(),
    val weighings: List<BatchWeighing> = emptyList(),
    val eggRecords: List<EggRecord> = emptyList(),
    val healthEvents: List<BatchHealthEvent> = emptyList(),
    val standardCurves: List<StandardCurve> = emptyList(),
    val feedInventory: List<InventoryBalance> = emptyList(),
    val projectEntries: List<LedgerEntry> = emptyList(),
    val projectPnl: ProjectPnL? = null,
    val costBreakdown: List<CategoryTotal> = emptyList(),
    val monthlyTrend: List<MonthlyCashPoint> = emptyList(),
    val eggUnit: EggUnit = EggUnit.PIECE,
    val feedUnit: FeedUnit = FeedUnit.KG,
    val temperatureUnit: TemperatureUnit = TemperatureUnit.CELSIUS
)

private data class PoultryCoreBundle(
    val houses: List<House>,
    val batches: List<Batch>,
    val dailies: List<BatchDaily>,
    val weighings: List<BatchWeighing>,
    val eggs: List<EggRecord>
)

private data class PoultryOpsBundle(
    val health: List<BatchHealthEvent>,
    val curves: List<StandardCurve>,
    val inventory: List<InventoryBalance>,
    val entries: List<LedgerEntry>,
    val pnl: ProjectPnL
)

private data class PoultryTrendsBundle(
    val breakdown: List<CategoryTotal>,
    val trend: List<MonthlyCashPoint>,
    val eggUnit: EggUnit,
    val feedUnit: FeedUnit,
    val temperatureUnit: TemperatureUnit,
    val statusFilter: BatchStatus?,
    val movements: List<StockMovement>
)

@HiltViewModel
class PoultryHubViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val poultryRepository: PoultryRepository,
    private val poultryCareRepository: PoultryCareRepository,
    private val financeRepository: FinanceRepository,
    private val labourInventoryRepository: LabourInventoryRepository,
    preferencesRepository: UserPreferencesRepository,
    @ApplicationContext private val appContext: Context
) : ViewModel() {

    private val projectId: String = savedStateHandle.toRoute<FarmBookRoute.ProjectHub>().projectId
    private val statusFilterFlow = MutableStateFlow<BatchStatus?>(BatchStatus.ACTIVE)
    private val today = LocalDate.now()
    private val monthStart = YearMonth.from(today).atDay(1)

    init {
        viewModelScope.launch {
            poultryRepository.ensureDefaultStandardCurves()
        }
    }

    private val coreBundleFlow: Flow<PoultryCoreBundle> = combine(
        poultryRepository.observeHouses(projectId),
        poultryRepository.observeBatches(projectId),
        poultryRepository.observeProjectDailies(projectId),
        poultryRepository.observeProjectWeighings(projectId),
        poultryCareRepository.observeProjectEggRecords(projectId)
    ) { houses, batches, dailies, weighings, eggs ->
        PoultryCoreBundle(houses, batches, dailies, weighings, eggs)
    }

    private val opsBundleFlow: Flow<PoultryOpsBundle> = combine(
        poultryCareRepository.observeProjectHealthEvents(projectId),
        poultryRepository.observeStandardCurvesForProject(projectId),
        labourInventoryRepository.observeInventoryBalances(projectId),
        financeRepository.observeProjectEntries(projectId),
        financeRepository.observeProjectPnL(projectId, monthStart, today)
    ) { health, curves, inventory, entries, pnl ->
        PoultryOpsBundle(health, curves, inventory, entries, pnl)
    }

    private val trendsBundleFlow: Flow<PoultryTrendsBundle> = combine(
        financeRepository.observeCostBreakdown(projectId, monthStart, today),
        financeRepository.observeMonthlyTrend(projectId, 6),
        preferencesRepository.preferences,
        statusFilterFlow,
        labourInventoryRepository.observeProjectStockMovements(projectId)
    ) { breakdown, trend, prefs, statusFilter, movements ->
        PoultryTrendsBundle(
            breakdown = breakdown,
            trend = trend,
            eggUnit = prefs.eggUnit,
            feedUnit = prefs.feedUnit,
            temperatureUnit = prefs.temperatureUnit,
            statusFilter = statusFilter,
            movements = movements
        )
    }

    val uiState: StateFlow<PoultryHubUiState> = combine(
        coreBundleFlow,
        opsBundleFlow,
        trendsBundleFlow
    ) { core, ops, trends ->
        buildState(core, ops, trends)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = PoultryHubUiState(projectId = projectId)
    )

    private fun buildState(
        core: PoultryCoreBundle,
        ops: PoultryOpsBundle,
        trends: PoultryTrendsBundle
    ): PoultryHubUiState {
        val dailiesByBatch = core.dailies.groupBy { it.batchId }
        val weighByBatch = core.weighings.groupBy { it.batchId }
        val eggsByBatch = core.eggs.groupBy { it.batchId }
        val snapshots = core.batches.map { batch ->
            PoultryFormulas.computeBatchSnapshot(
                batch = batch,
                dailies = dailiesByBatch[batch.id].orEmpty(),
                weighings = weighByBatch[batch.id].orEmpty(),
                eggs = eggsByBatch[batch.id].orEmpty(),
                today = today
            )
        }
        val filtered = trends.statusFilter?.let { st -> snapshots.filter { it.batch.status == st } } ?: snapshots
        val batchEcon = PoultryFormulas.computeBatchEconomics(
            snapshots = snapshots,
            dailies = core.dailies,
            movements = trends.movements,
            projectEntries = ops.entries
        )
        val batchCompare = PoultryFormulas.compareLatestBatches(batchEcon)
        return PoultryHubUiState(
            isLoading = false,
            projectId = projectId,
            houses = core.houses,
            batches = core.batches,
            snapshots = snapshots,
            filteredSnapshots = filtered,
            batchEconomics = batchEcon,
            batchComparison = batchCompare,
            statusFilter = trends.statusFilter,
            dailies = core.dailies,
            weighings = core.weighings,
            eggRecords = core.eggs,
            healthEvents = ops.health,
            standardCurves = ops.curves.ifEmpty { PoultryFormulas.defaultStandardCurves() },
            feedInventory = ops.inventory.filter { it.item.category == InventoryCategory.FEED },
            projectEntries = ops.entries,
            projectPnl = ops.pnl,
            costBreakdown = trends.breakdown,
            monthlyTrend = trends.trend,
            eggUnit = trends.eggUnit,
            feedUnit = trends.feedUnit,
            temperatureUnit = trends.temperatureUnit
        )
    }

    fun setStatusFilter(status: BatchStatus?) {
        statusFilterFlow.value = status
    }

    fun saveBatch(batch: Batch) {
        viewModelScope.launch {
            poultryRepository.saveBatch(batch)
            if (batch.chickCostMinor > 0L) {
                financeRepository.saveEntry(
                    LedgerEntry(
                        projectId = projectId,
                        unitType = UnitType.BATCH,
                        unitId = batch.id,
                        kind = LedgerKind.EXPENSE,
                        category = appContext.getString(R.string.poultry_cat_chicks),
                        amountMinor = batch.chickCostMinor,
                        date = batch.placementDate,
                        qty = batch.initialCount.toDouble(),
                        unitName = appContext.getString(R.string.poultry_unit_birds),
                        note = "${batch.batchCode} · ${batch.strain}",
                        enteredCurrency = batch.enteredCurrency,
                        enteredAmountMinor = batch.enteredAmountMinor,
                        fxRateUsed = batch.fxRateUsed
                    )
                )
            }
        }
    }

    fun saveDaily(daily: BatchDaily, feedItemId: String? = null) {
        viewModelScope.launch {
            val existing = poultryRepository.getDailyForDate(daily.batchId, daily.date)
            val merged = if (existing != null) daily.copy(id = existing.id) else daily
            poultryRepository.saveDaily(merged)
            if (feedItemId != null && daily.feedKg > 0.0) {
                labourInventoryRepository.syncUsageMovementForLog(
                    itemId = feedItemId,
                    projectId = projectId,
                    linkedLogId = merged.id,
                    newQty = daily.feedKg,
                    date = daily.date
                )
            }
        }
    }

    fun saveWeighing(batchId: String, sampleCount: Int, totalWeightKg: Double, individualWeightsG: List<Double>) {
        viewModelScope.launch {
            val snap = uiState.value.snapshots.firstOrNull { it.batch.id == batchId } ?: return@launch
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

    fun saveEggRecord(record: EggRecord) {
        viewModelScope.launch {
            poultryCareRepository.saveEggRecord(record)
            val sale = record.saleAmountMinor
            if (sale != null && sale > 0L) {
                financeRepository.saveEntry(
                    LedgerEntry(
                        projectId = projectId,
                        unitType = UnitType.BATCH,
                        unitId = record.batchId,
                        kind = LedgerKind.INCOME,
                        category = appContext.getString(R.string.poultry_cat_egg_sales),
                        amountMinor = sale,
                        date = record.date,
                        qty = record.traysSold?.toDouble(),
                        unitName = appContext.getString(R.string.poultry_unit_trays),
                        enteredCurrency = record.enteredCurrency,
                        enteredAmountMinor = record.enteredAmountMinor,
                        fxRateUsed = record.fxRateUsed
                    )
                )
            }
        }
    }

    fun saveHealthEvent(event: BatchHealthEvent) {
        viewModelScope.launch {
            poultryCareRepository.saveHealthEvents(listOf(event))
            val cost = event.costMinor
            if (cost != null && cost > 0L) {
                financeRepository.saveEntry(
                    LedgerEntry(
                        projectId = projectId,
                        unitType = UnitType.BATCH,
                        unitId = event.batchId,
                        kind = LedgerKind.EXPENSE,
                        category = appContext.getString(R.string.cow_vet_category),
                        amountMinor = cost,
                        date = event.date,
                        note = event.name,
                        enteredCurrency = event.enteredCurrency,
                        enteredAmountMinor = event.enteredAmountMinor,
                        fxRateUsed = event.fxRateUsed
                    )
                )
            }
        }
    }

    fun loadStandardVaccineSchedule(batchId: String) {
        val batch = uiState.value.batches.firstOrNull { it.id == batchId } ?: return
        viewModelScope.launch {
            poultryCareRepository.saveHealthEvents(PoultryFormulas.defaultVaccinationSchedule(batch))
        }
    }

    fun toggleHealthDone(event: BatchHealthEvent) {
        viewModelScope.launch {
            poultryCareRepository.saveHealthEvents(listOf(event.copy(done = !event.done)))
        }
    }

    fun saveProjectStandardCurve(curve: StandardCurve, targetWeightG: Double) {
        if (targetWeightG <= 0.0) return
        viewModelScope.launch {
            poultryRepository.saveProjectStandardCurve(
                projectId = projectId,
                curve = curve.copy(targetWeightG = targetWeightG)
            )
        }
    }
}
