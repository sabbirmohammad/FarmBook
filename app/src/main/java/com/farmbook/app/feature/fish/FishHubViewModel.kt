package com.farmbook.app.feature.fish

import android.content.Context
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.farmbook.app.R
import com.farmbook.app.core.common.units.AreaUnit
import com.farmbook.app.core.common.units.TemperatureUnit
import com.farmbook.app.core.navigation.FarmBookRoute
import com.farmbook.app.domain.formulas.FarmFormulas
import com.farmbook.app.domain.formulas.FishFormulas
import com.farmbook.app.domain.model.CategoryTotal
import com.farmbook.app.domain.model.Cycle
import com.farmbook.app.domain.model.FishCycleComparison
import com.farmbook.app.domain.model.FishCycleEconomics
import com.farmbook.app.domain.model.FishFeedLog
import com.farmbook.app.domain.model.FishHarvest
import com.farmbook.app.domain.model.FishSampling
import com.farmbook.app.domain.model.InventoryBalance
import com.farmbook.app.domain.model.InventoryCategory
import com.farmbook.app.domain.model.LedgerEntry
import com.farmbook.app.domain.model.LedgerKind
import com.farmbook.app.domain.model.MonthlyCashPoint
import com.farmbook.app.domain.model.Pond
import com.farmbook.app.domain.model.PondCycleStatus
import com.farmbook.app.domain.model.PondEvent
import com.farmbook.app.domain.model.PondSnapshot
import com.farmbook.app.domain.model.ProjectPnL
import com.farmbook.app.domain.model.SafeRange
import com.farmbook.app.domain.model.Stocking
import com.farmbook.app.domain.model.TaskItem
import com.farmbook.app.domain.model.TaskSource
import com.farmbook.app.domain.model.UnitType
import com.farmbook.app.domain.model.WaterQuality
import com.farmbook.app.domain.repository.FarmRepository
import com.farmbook.app.domain.repository.FinanceRepository
import com.farmbook.app.domain.repository.FishCareRepository
import com.farmbook.app.domain.repository.FishRepository
import com.farmbook.app.domain.repository.LabourInventoryRepository
import com.farmbook.app.domain.repository.UserPreferencesRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import java.time.LocalDate
import java.time.YearMonth
import java.time.temporal.ChronoUnit
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class FishHubUiState(
    val isLoading: Boolean = true,
    val projectId: String = "",
    val ponds: List<Pond> = emptyList(),
    val cycles: List<Cycle> = emptyList(),
    val snapshots: List<PondSnapshot> = emptyList(),
    val cycleEconomics: List<FishCycleEconomics> = emptyList(),
    val cycleComparison: FishCycleComparison? = null,
    val waterTests: List<WaterQuality> = emptyList(),
    val samplings: List<FishSampling> = emptyList(),
    val feedLogs: List<FishFeedLog> = emptyList(),
    val pondEvents: List<PondEvent> = emptyList(),
    val harvests: List<FishHarvest> = emptyList(),
    val safeRanges: List<SafeRange> = emptyList(),
    val feedInventory: List<InventoryBalance> = emptyList(),
    val projectEntries: List<LedgerEntry> = emptyList(),
    val projectPnl: ProjectPnL? = null,
    val costBreakdown: List<CategoryTotal> = emptyList(),
    val monthlyTrend: List<MonthlyCashPoint> = emptyList(),
    val areaUnit: AreaUnit = AreaUnit.DECIMAL,
    val tempUnit: TemperatureUnit = TemperatureUnit.CELSIUS,
    val currencyCode: String = "USD"
)

private data class FishCoreBundle(
    val ponds: List<Pond>,
    val cycles: List<Cycle>,
    val stockings: List<Stocking>,
    val samplings: List<FishSampling>,
    val safeRanges: List<SafeRange>
)

private data class FishCareBundle(
    val waterTests: List<WaterQuality>,
    val feedLogs: List<FishFeedLog>,
    val pondEvents: List<PondEvent>,
    val harvests: List<FishHarvest>,
    val inventory: List<InventoryBalance>
)

private data class FishFinanceBundle(
    val entries: List<LedgerEntry>,
    val pnl: ProjectPnL,
    val breakdown: List<CategoryTotal>,
    val trend: List<MonthlyCashPoint>
)

@HiltViewModel
class FishHubViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val fishRepository: FishRepository,
    private val fishCareRepository: FishCareRepository,
    private val financeRepository: FinanceRepository,
    private val farmRepository: FarmRepository,
    private val labourInventoryRepository: LabourInventoryRepository,
    preferencesRepository: UserPreferencesRepository,
    @ApplicationContext private val appContext: Context
) : ViewModel() {

    private val projectId: String = savedStateHandle.toRoute<FarmBookRoute.ProjectHub>().projectId
    private val today = LocalDate.now()
    private val monthStart = YearMonth.from(today).atDay(1)

    init {
        viewModelScope.launch { fishRepository.ensureDefaultSafeRanges() }
    }

    private val coreFlow: Flow<FishCoreBundle> = combine(
        fishRepository.observePonds(projectId),
        fishRepository.observeProjectCycles(projectId),
        fishRepository.observeProjectStockings(projectId),
        fishRepository.observeProjectSamplings(projectId),
        fishRepository.observeSafeRanges()
    ) { ponds, cycles, stockings, samplings, ranges ->
        FishCoreBundle(ponds, cycles, stockings, samplings, ranges)
    }

    private val careFlow: Flow<FishCareBundle> = combine(
        fishCareRepository.observeProjectWaterQualities(projectId),
        fishCareRepository.observeProjectFeedLogs(projectId),
        fishCareRepository.observeProjectEvents(projectId),
        fishCareRepository.observeProjectHarvests(projectId),
        labourInventoryRepository.observeInventoryBalances(projectId)
    ) { water, feed, events, harvests, inv ->
        FishCareBundle(water, feed, events, harvests, inv)
    }

    private val financeFlow: Flow<FishFinanceBundle> = combine(
        financeRepository.observeProjectEntries(projectId),
        financeRepository.observeProjectPnL(projectId, monthStart, today),
        financeRepository.observeCostBreakdown(projectId, monthStart, today),
        financeRepository.observeMonthlyTrend(projectId, 6)
    ) { entries, pnl, breakdown, trend ->
        FishFinanceBundle(entries, pnl, breakdown, trend)
    }

    val uiState: StateFlow<FishHubUiState> = combine(
        coreFlow,
        careFlow,
        financeFlow,
        preferencesRepository.preferences
    ) { core, care, finance, prefs ->
        val ranges = core.safeRanges.ifEmpty { FishFormulas.defaultSafeRanges() }
        val isBangla = appContext.resources.configuration.locales[0]?.language == "bn"
        val fmtCfg = prefs.toFormatConfig(isBangla)
        val snaps = core.ponds.map { pond ->
            val cycle = core.cycles.firstOrNull { it.pondId == pond.id && it.status == PondCycleStatus.ACTIVE }
                ?: core.cycles.firstOrNull { it.pondId == pond.id }
            val cId = cycle?.id
            FishFormulas.computePondSnapshot(
                pond = pond,
                cycle = cycle,
                stockings = core.stockings.filter { it.cycleId == cId },
                samplings = core.samplings.filter { it.cycleId == cId },
                feedLogs = care.feedLogs.filter { it.cycleId == cId },
                harvests = care.harvests.filter { it.cycleId == cId },
                events = care.pondEvents.filter { it.cycleId == cId },
                latestWater = care.waterTests.lastOrNull { it.pondId == pond.id },
                safeRanges = ranges,
                formatConfig = fmtCfg,
                tempUnit = prefs.temperatureUnit
            )
        }
        val cycleEcon = FishFormulas.computeAllCycleEconomics(
            ponds = core.ponds,
            cycles = core.cycles,
            stockings = core.stockings,
            samplings = core.samplings,
            feedLogs = care.feedLogs,
            events = care.pondEvents,
            harvests = care.harvests
        )
        val cycleCompare = FishFormulas.compareLatestCycles(cycleEcon)
        FishHubUiState(
            isLoading = false,
            projectId = projectId,
            ponds = core.ponds,
            cycles = core.cycles,
            snapshots = snaps,
            cycleEconomics = cycleEcon,
            cycleComparison = cycleCompare,
            waterTests = care.waterTests,
            samplings = core.samplings,
            feedLogs = care.feedLogs,
            pondEvents = care.pondEvents,
            harvests = care.harvests,
            safeRanges = ranges,
            feedInventory = care.inventory.filter { it.item.category == InventoryCategory.FEED },
            projectEntries = finance.entries,
            projectPnl = finance.pnl,
            costBreakdown = finance.breakdown,
            monthlyTrend = finance.trend,
            areaUnit = prefs.areaUnit,
            tempUnit = prefs.temperatureUnit,
            currencyCode = prefs.currencyCode
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = FishHubUiState(projectId = projectId)
    )

    fun savePond(pond: Pond) {
        viewModelScope.launch { fishRepository.savePond(pond) }
    }

    fun saveCycleWithStocking(cycle: Cycle, stocking: Stocking) {
        viewModelScope.launch {
            fishRepository.saveCycle(cycle)
            fishRepository.saveStocking(stocking)
            if (stocking.costMinor > 0L) {
                financeRepository.saveEntry(
                    LedgerEntry(
                        projectId = projectId,
                        unitType = UnitType.POND,
                        unitId = cycle.pondId,
                        kind = LedgerKind.EXPENSE,
                        category = appContext.getString(R.string.fish_cat_fingerlings),
                        amountMinor = stocking.costMinor,
                        date = stocking.date,
                        qty = stocking.count.toDouble(),
                        unitName = appContext.getString(R.string.fish_unit_fish),
                        note = "${cycle.code} · ${stocking.species}",
                        enteredCurrency = stocking.enteredCurrency,
                        enteredAmountMinor = stocking.enteredAmountMinor,
                        fxRateUsed = stocking.fxRateUsed
                    )
                )
            }
        }
    }

    fun saveWaterTest(water: WaterQuality) {
        viewModelScope.launch {
            fishCareRepository.saveWaterQuality(water)
            val ranges = uiState.value.safeRanges
            val vitals = FishFormulas.evaluateWaterVitals(water, ranges)
            if (FishFormulas.hasCriticalOrWarningWaterAlert(vitals)) {
                val pondName = uiState.value.ponds.firstOrNull { it.id == water.pondId }?.name
                    ?: appContext.getString(R.string.fish_pond_default_name)
                farmRepository.saveTask(
                    TaskItem(
                        projectId = projectId,
                        unitType = UnitType.POND,
                        unitId = water.pondId,
                        title = appContext.getString(R.string.fish_water_alert_task_fmt, pondName),
                        dueAt = LocalDate.now(),
                        source = TaskSource.AUTO,
                        ruleKey = "water_alert_${water.pondId}"
                    )
                )
            }
        }
    }

    fun saveSampling(cycleId: String, sampleCount: Int, totalWeightKg: Double, survivorsEst: Int) {
        val snap = uiState.value.snapshots.firstOrNull { it.activeCycle?.id == cycleId }
        val prevSample = uiState.value.samplings.filter { it.cycleId == cycleId }.maxByOrNull { it.date }
        val date = LocalDate.now()
        val avgG = if (sampleCount > 0) totalWeightKg * 1000.0 / sampleCount.toDouble() else 0.0
        val days = prevSample?.let { ChronoUnit.DAYS.between(it.date, date).toInt() }
        val adgG = if (prevSample != null && days != null && days > 0) {
            (avgG - prevSample.avgWeightG) / days.toDouble()
        } else {
            null
        }
        val sgr = if (prevSample != null && days != null) {
            FarmFormulas.sgrPctPerDay(prevSample.avgWeightG, avgG, days)
        } else {
            null
        }
        val estSurv = if (survivorsEst > 0) survivorsEst else (snap?.stockedCount ?: 0)
        val biomass = FarmFormulas.biomassKg(estSurv, avgG) ?: 0.0
        viewModelScope.launch {
            fishRepository.saveSampling(
                FishSampling(
                    cycleId = cycleId,
                    date = date,
                    sampleCount = sampleCount,
                    totalWeightG = totalWeightKg * 1000.0,
                    avgWeightG = avgG,
                    adgGPerDay = adgG,
                    sgrPct = sgr,
                    estimatedSurvivors = estSurv,
                    biomassKg = biomass
                )
            )
        }
    }

    fun saveFeedLog(log: FishFeedLog, createExpenseIfCustom: Boolean) {
        viewModelScope.launch {
            val snap = uiState.value.snapshots.firstOrNull { it.activeCycle?.id == log.cycleId }
            val ratePct = snap?.biomassKg?.takeIf { it > 0.0 }?.let {
                FarmFormulas.feedRatePctOfBiomass(log.qtyKg, it)
            }
            val usedCost = if (log.itemId != null && log.qtyKg > 0.0) {
                labourInventoryRepository.consumeStockForActivity(
                    itemId = log.itemId,
                    projectId = projectId,
                    qty = log.qtyKg,
                    date = log.date,
                    linkedLogId = log.id
                )
            } else {
                0L
            }
            val resolvedCost = if (log.itemId != null && log.costMinor <= 0L && usedCost > 0L) {
                usedCost
            } else {
                log.costMinor
            }
            val finalLog = log.copy(feedingRatePctBiomass = ratePct, costMinor = resolvedCost)
            fishCareRepository.saveFeedLog(finalLog)
            if (log.itemId == null && createExpenseIfCustom && finalLog.costMinor > 0L) {
                financeRepository.saveEntry(
                    LedgerEntry(
                        projectId = projectId,
                        unitType = UnitType.POND,
                        unitId = snap?.pond?.id,
                        kind = LedgerKind.EXPENSE,
                        category = appContext.getString(R.string.fish_cat_feed),
                        amountMinor = finalLog.costMinor,
                        date = finalLog.date,
                        qty = finalLog.qtyKg,
                        unitName = appContext.getString(R.string.unit_weight_kg),
                        note = finalLog.feedName,
                        enteredCurrency = finalLog.enteredCurrency,
                        enteredAmountMinor = finalLog.enteredAmountMinor,
                        fxRateUsed = finalLog.fxRateUsed
                    )
                )
            }
        }
    }

    fun savePondEvent(event: PondEvent) {
        viewModelScope.launch {
            fishCareRepository.savePondEvent(event)
            val cost = event.costMinor
            if (cost != null && cost > 0L) {
                financeRepository.saveEntry(
                    LedgerEntry(
                        projectId = projectId,
                        kind = LedgerKind.EXPENSE,
                        category = appContext.getString(R.string.fish_cat_treatment),
                        amountMinor = cost,
                        date = event.date,
                        note = event.productOrAction,
                        enteredCurrency = event.enteredCurrency,
                        enteredAmountMinor = event.enteredAmountMinor,
                        fxRateUsed = event.fxRateUsed
                    )
                )
            }
        }
    }

    fun saveHarvest(harvest: FishHarvest, completeCycle: Boolean) {
        viewModelScope.launch {
            fishCareRepository.saveHarvest(harvest)
            if (harvest.totalAmountMinor > 0L) {
                financeRepository.saveEntry(
                    LedgerEntry(
                        projectId = projectId,
                        kind = LedgerKind.INCOME,
                        category = appContext.getString(R.string.fish_cat_harvest),
                        amountMinor = harvest.totalAmountMinor,
                        date = harvest.date,
                        qty = harvest.kgHarvested,
                        unitName = appContext.getString(R.string.unit_weight_kg),
                        partyName = harvest.buyer,
                        enteredCurrency = harvest.enteredCurrency,
                        enteredAmountMinor = harvest.enteredAmountMinor,
                        fxRateUsed = harvest.fxRateUsed
                    )
                )
            }
            if (completeCycle) {
                val cycle = uiState.value.cycles.firstOrNull { it.id == harvest.cycleId }
                if (cycle != null) {
                    fishRepository.saveCycle(
                        cycle.copy(status = PondCycleStatus.HARVESTED, harvestedDate = harvest.date)
                    )
                }
            }
        }
    }
}
