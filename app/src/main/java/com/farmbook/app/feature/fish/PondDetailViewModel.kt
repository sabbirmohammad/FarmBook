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
import com.farmbook.app.domain.model.Cycle
import com.farmbook.app.domain.model.FishFeedLog
import com.farmbook.app.domain.model.FishHarvest
import com.farmbook.app.domain.model.FishSampling
import com.farmbook.app.domain.model.LedgerEntry
import com.farmbook.app.domain.model.LedgerKind
import com.farmbook.app.domain.model.Pond
import com.farmbook.app.domain.model.PondCycleStatus
import com.farmbook.app.domain.model.PondEvent
import com.farmbook.app.domain.model.PondSnapshot
import com.farmbook.app.domain.model.SafeRange
import com.farmbook.app.domain.model.Stocking
import com.farmbook.app.domain.model.TaskItem
import com.farmbook.app.domain.model.TaskSource
import com.farmbook.app.domain.model.UnitProfit
import com.farmbook.app.domain.model.UnitType
import com.farmbook.app.domain.model.WaterQuality
import com.farmbook.app.domain.repository.FarmRepository
import com.farmbook.app.domain.repository.FinanceRepository
import com.farmbook.app.domain.repository.FishCareRepository
import com.farmbook.app.domain.repository.FishRepository
import com.farmbook.app.domain.repository.UserPreferencesRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class PondDetailUiState(
    val isLoading: Boolean = true,
    val projectId: String = "",
    val snapshot: PondSnapshot? = null,
    val waterTests: List<WaterQuality> = emptyList(),
    val samplings: List<FishSampling> = emptyList(),
    val feedLogs: List<FishFeedLog> = emptyList(),
    val events: List<PondEvent> = emptyList(),
    val harvests: List<FishHarvest> = emptyList(),
    val safeRanges: List<SafeRange> = emptyList(),
    val unitProfit: UnitProfit? = null,
    val areaUnit: AreaUnit = AreaUnit.DECIMAL,
    val tempUnit: TemperatureUnit = TemperatureUnit.CELSIUS,
    val currencyCode: String = "USD"
)

private data class PondCoreData(
    val pond: Pond?,
    val cycles: List<Cycle>,
    val stockings: List<Stocking>,
    val samplings: List<FishSampling>,
    val safeRanges: List<SafeRange>
)

private data class PondOpsData(
    val waters: List<WaterQuality>,
    val feedLogs: List<FishFeedLog>,
    val events: List<PondEvent>,
    val harvests: List<FishHarvest>,
    val unitProfit: UnitProfit
)

@HiltViewModel
class PondDetailViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val fishRepository: FishRepository,
    private val fishCareRepository: FishCareRepository,
    private val financeRepository: FinanceRepository,
    private val farmRepository: FarmRepository,
    preferencesRepository: UserPreferencesRepository,
    @ApplicationContext private val appContext: Context
) : ViewModel() {

    private val route = savedStateHandle.toRoute<FarmBookRoute.PondDetail>()
    private val projectId: String = route.projectId
    private val pondId: String = route.pondId

    private val coreDataFlow: Flow<PondCoreData> = combine(
        fishRepository.observePond(pondId),
        fishRepository.observePondCycles(pondId),
        fishRepository.observeProjectStockings(projectId),
        fishRepository.observeProjectSamplings(projectId),
        fishRepository.observeSafeRanges()
    ) { pond, cycles, stockings, samplings, ranges ->
        PondCoreData(pond, cycles, stockings, samplings, ranges)
    }

    private val opsDataFlow: Flow<PondOpsData> = combine(
        fishCareRepository.observePondWaterQualities(pondId),
        fishCareRepository.observeProjectFeedLogs(projectId),
        fishCareRepository.observeProjectEvents(projectId),
        fishCareRepository.observeProjectHarvests(projectId),
        financeRepository.observeUnitProfit(UnitType.POND, pondId)
    ) { waters, feed, events, harvests, profit ->
        PondOpsData(waters, feed, events, harvests, profit)
    }

    val uiState: StateFlow<PondDetailUiState> = combine(
        coreDataFlow,
        opsDataFlow,
        preferencesRepository.preferences
    ) { core, ops, prefs ->
        val pond = core.pond
        if (pond == null) {
            PondDetailUiState(isLoading = false, projectId = projectId)
        } else {
            val activeCycle = core.cycles.firstOrNull { it.status == PondCycleStatus.ACTIVE }
                ?: core.cycles.firstOrNull()
            val cId = activeCycle?.id
            val ranges = core.safeRanges.ifEmpty { FishFormulas.defaultSafeRanges() }
            val cStock = core.stockings.filter { it.cycleId == cId }
            val cSample = core.samplings.filter { it.cycleId == cId }.sortedBy { it.date }
            val cFeed = ops.feedLogs.filter { it.cycleId == cId }
            val cEvents = ops.events.filter { it.cycleId == cId }
            val cHarvest = ops.harvests.filter { it.cycleId == cId }
            val isBangla = appContext.resources.configuration.locales[0]?.language == "bn"
            val fmtCfg = prefs.toFormatConfig(isBangla)
            val snap = FishFormulas.computePondSnapshot(
                pond = pond,
                cycle = activeCycle,
                stockings = cStock,
                samplings = cSample,
                feedLogs = cFeed,
                harvests = cHarvest,
                events = cEvents,
                latestWater = ops.waters.lastOrNull(),
                safeRanges = ranges,
                formatConfig = fmtCfg,
                tempUnit = prefs.temperatureUnit
            )
            PondDetailUiState(
                isLoading = false,
                projectId = projectId,
                snapshot = snap,
                waterTests = ops.waters,
                samplings = cSample,
                feedLogs = cFeed,
                events = cEvents,
                harvests = cHarvest,
                safeRanges = ranges,
                unitProfit = ops.unitProfit,
                areaUnit = prefs.areaUnit,
                tempUnit = prefs.temperatureUnit,
                currencyCode = prefs.currencyCode
            )
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = PondDetailUiState(projectId = projectId)
    )

    fun saveWaterTest(water: WaterQuality) {
        viewModelScope.launch {
            fishCareRepository.saveWaterQuality(water)
            val vitals = FishFormulas.evaluateWaterVitals(water, uiState.value.safeRanges)
            if (FishFormulas.hasCriticalOrWarningWaterAlert(vitals)) {
                val pondName = uiState.value.snapshot?.pond?.name
                    ?: appContext.getString(R.string.fish_pond_default_name)
                farmRepository.saveTask(
                    TaskItem(
                        projectId = projectId,
                        unitType = UnitType.POND,
                        unitId = pondId,
                        title = appContext.getString(R.string.fish_water_alert_task_fmt, pondName),
                        dueAt = LocalDate.now(),
                        source = TaskSource.AUTO,
                        ruleKey = "water_alert_$pondId"
                    )
                )
            }
        }
    }

    fun saveSampling(sampleCount: Int, totalWeightKg: Double, survivorsEst: Int) {
        val snap = uiState.value.snapshot ?: return
        val cycleId = snap.activeCycle?.id ?: return
        val prevSample = uiState.value.samplings.maxByOrNull { it.date }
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
        val surv = if (survivorsEst > 0) survivorsEst else snap.stockedCount
        val biomass = FarmFormulas.biomassKg(surv, avgG) ?: 0.0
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
                    estimatedSurvivors = surv,
                    biomassKg = biomass
                )
            )
        }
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
                        unitId = pondId,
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
}
