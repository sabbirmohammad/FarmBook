package com.farmbook.app.feature.crop

import android.content.Context
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.farmbook.app.R
import com.farmbook.app.core.common.units.AreaUnit
import com.farmbook.app.core.common.units.UnitConversions
import com.farmbook.app.core.navigation.FarmBookRoute
import com.farmbook.app.domain.formulas.CropFormulas
import com.farmbook.app.domain.model.CategoryTotal
import com.farmbook.app.domain.model.CropActivity
import com.farmbook.app.domain.model.CropCycle
import com.farmbook.app.domain.model.CropCycleStatus
import com.farmbook.app.domain.model.CropHarvest
import com.farmbook.app.domain.model.CropStage
import com.farmbook.app.domain.model.CycleSummary
import com.farmbook.app.domain.model.LedgerEntry
import com.farmbook.app.domain.model.LedgerKind
import com.farmbook.app.domain.model.MonthlyCashPoint
import com.farmbook.app.domain.model.PhiWarning
import com.farmbook.app.domain.model.Plot
import com.farmbook.app.domain.model.PlotOwnership
import com.farmbook.app.domain.model.PlotSnapshot
import com.farmbook.app.domain.model.ProjectPnL
import com.farmbook.app.domain.model.Rainfall
import com.farmbook.app.domain.model.Scouting
import com.farmbook.app.domain.model.SeasonComparison
import com.farmbook.app.domain.model.SoilTest
import com.farmbook.app.domain.model.TaskItem
import com.farmbook.app.domain.model.TaskSource
import com.farmbook.app.domain.model.UnitType
import com.farmbook.app.domain.repository.CropCareRepository
import com.farmbook.app.domain.repository.CropRepository
import com.farmbook.app.domain.repository.FarmRepository
import com.farmbook.app.domain.repository.FinanceRepository
import com.farmbook.app.domain.repository.UserPreferencesRepository
import com.farmbook.app.feature.common.labelRes
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import java.time.LocalDate
import java.time.YearMonth
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class CropHubUiState(
    val isLoading: Boolean = true,
    val projectId: String = "",
    val plots: List<Plot> = emptyList(),
    val cycles: List<CropCycle> = emptyList(),
    val snapshots: List<PlotSnapshot> = emptyList(),
    val activities: List<CropActivity> = emptyList(),
    val scoutings: List<Scouting> = emptyList(),
    val rainfalls: List<Rainfall> = emptyList(),
    val soilTests: List<SoilTest> = emptyList(),
    val harvests: List<CropHarvest> = emptyList(),
    val activePhiWarnings: List<PhiWarning> = emptyList(),
    val seasonComparisons: List<SeasonComparison> = emptyList(),
    val projectEntries: List<LedgerEntry> = emptyList(),
    val projectPnl: ProjectPnL? = null,
    val costBreakdown: List<CategoryTotal> = emptyList(),
    val monthlyTrend: List<MonthlyCashPoint> = emptyList(),
    val areaUnit: AreaUnit = AreaUnit.DECIMAL,
    val currencyCode: String = "USD"
)

private data class CropCoreBundle(
    val plots: List<Plot>,
    val cycles: List<CropCycle>,
    val activities: List<CropActivity>,
    val scoutings: List<Scouting>
)

private data class CropCareBundle(
    val rainfalls: List<Rainfall>,
    val soilTests: List<SoilTest>,
    val harvests: List<CropHarvest>
)

private data class CropFinanceBundle(
    val entries: List<LedgerEntry>,
    val pnl: ProjectPnL,
    val breakdown: List<CategoryTotal>,
    val trend: List<MonthlyCashPoint>
)

@HiltViewModel
class CropHubViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val cropRepository: CropRepository,
    private val cropCareRepository: CropCareRepository,
    private val financeRepository: FinanceRepository,
    private val farmRepository: FarmRepository,
    preferencesRepository: UserPreferencesRepository,
    @ApplicationContext private val appContext: Context
) : ViewModel() {

    private val projectId: String = savedStateHandle.toRoute<FarmBookRoute.ProjectHub>().projectId
    private val today = LocalDate.now()
    private val monthStart = YearMonth.from(today).atDay(1)

    private val coreFlow: Flow<CropCoreBundle> = combine(
        cropRepository.observePlots(projectId),
        cropRepository.observeProjectCycles(projectId),
        cropRepository.observeProjectActivities(projectId),
        cropCareRepository.observeProjectScoutings(projectId)
    ) { plots, cycles, activities, scoutings ->
        CropCoreBundle(plots, cycles, activities, scoutings)
    }

    private val careFlow: Flow<CropCareBundle> = combine(
        cropCareRepository.observeProjectRainfalls(projectId),
        cropCareRepository.observeProjectSoilTests(projectId),
        cropCareRepository.observeProjectHarvests(projectId)
    ) { rainfalls, soils, harvests ->
        CropCareBundle(rainfalls, soils, harvests)
    }

    private val financeFlow: Flow<CropFinanceBundle> = combine(
        financeRepository.observeProjectEntries(projectId),
        financeRepository.observeProjectPnL(projectId, monthStart, today),
        financeRepository.observeCostBreakdown(projectId, monthStart, today),
        financeRepository.observeMonthlyTrend(projectId, 6)
    ) { entries, pnl, breakdown, trend ->
        CropFinanceBundle(entries, pnl, breakdown, trend)
    }

    val uiState: StateFlow<CropHubUiState> = combine(
        coreFlow,
        careFlow,
        financeFlow,
        preferencesRepository.preferences
    ) { core, care, finance, prefs ->
        buildCropHubUiState(core, care, finance, prefs.areaUnit, prefs.bighaDecimals, prefs.currencyCode)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = CropHubUiState(isLoading = true)
    )

    @Suppress("LongParameterList")
    private fun buildCropHubUiState(
        core: CropCoreBundle,
        care: CropCareBundle,
        finance: CropFinanceBundle,
        areaUnit: AreaUnit,
        bighaDecimals: Double,
        currencyCode: String
    ): CropHubUiState {
        val actsByCycle = core.activities.groupBy { it.cycleId }
        val harvestsByCycle = care.harvests.groupBy { it.cycleId }
        val scoutsByCycle = core.scoutings.groupBy { it.cycleId }
        val soilsByPlot = care.soilTests.groupBy { it.plotId }

        val snapshots = core.plots.map { plot ->
            buildPlotSnapshot(
                plot = plot,
                cycles = core.cycles.filter { it.plotId == plot.id },
                actsByCycle = actsByCycle,
                harvestsByCycle = harvestsByCycle,
                scoutsByCycle = scoutsByCycle,
                soils = soilsByPlot[plot.id].orEmpty(),
                areaUnit = areaUnit,
                bighaDecimals = bighaDecimals
            )
        }
        val comparisons = buildSeasonComparisons(
            plots = core.plots,
            cycles = core.cycles,
            actsByCycle = actsByCycle,
            harvestsByCycle = harvestsByCycle,
            areaUnit = areaUnit,
            bighaDecimals = bighaDecimals
        )
        return CropHubUiState(
            isLoading = false,
            projectId = projectId,
            plots = core.plots,
            cycles = core.cycles,
            snapshots = snapshots,
            activities = core.activities,
            scoutings = core.scoutings,
            rainfalls = care.rainfalls,
            soilTests = care.soilTests,
            harvests = care.harvests,
            activePhiWarnings = CropFormulas.activePhiWarnings(core.activities, today),
            seasonComparisons = comparisons,
            projectEntries = finance.entries,
            projectPnl = finance.pnl,
            costBreakdown = finance.breakdown,
            monthlyTrend = finance.trend,
            areaUnit = areaUnit,
            currencyCode = currencyCode
        )
    }

    @Suppress("LongParameterList")
    private fun buildPlotSnapshot(
        plot: Plot,
        cycles: List<CropCycle>,
        actsByCycle: Map<String, List<CropActivity>>,
        harvestsByCycle: Map<String, List<CropHarvest>>,
        scoutsByCycle: Map<String, List<Scouting>>,
        soils: List<SoilTest>,
        areaUnit: AreaUnit,
        bighaDecimals: Double
    ): PlotSnapshot {
        val active = cycles.firstOrNull { it.status == CropCycleStatus.GROWING || it.status == CropCycleStatus.PREP }
        val latest = active ?: cycles.firstOrNull()
        val summary = latest?.let { c ->
            CropFormulas.computeCycleSummary(
                cycle = c,
                plot = plot,
                activities = actsByCycle[c.id].orEmpty(),
                harvests = harvestsByCycle[c.id].orEmpty(),
                asOf = today,
                displayAreaUnit = areaUnit,
                bighaDecimals = bighaDecimals
            )
        }
        val scouts = latest?.let { scoutsByCycle[it.id].orEmpty() }.orEmpty()
        return PlotSnapshot(
            plot = plot,
            activeCycle = active,
            latestCycle = latest,
            summary = summary,
            latestSoilTest = soils.maxByOrNull { it.date },
            scoutingCount = scouts.size,
            maxScoutingSeverity = scouts.maxOfOrNull { it.severity1to5 }
        )
    }

    @Suppress("LongParameterList")
    private fun buildSeasonComparisons(
        plots: List<Plot>,
        cycles: List<CropCycle>,
        actsByCycle: Map<String, List<CropActivity>>,
        harvestsByCycle: Map<String, List<CropHarvest>>,
        areaUnit: AreaUnit,
        bighaDecimals: Double
    ): List<SeasonComparison> {
        val plotMap = plots.associateBy { it.id }
        return plots.mapNotNull { plot ->
            val plotCycles = cycles.filter { it.plotId == plot.id }
            val current = plotCycles.firstOrNull() ?: return@mapNotNull null
            val previous = plotCycles.drop(1).firstOrNull()
            val curSummary = summarizeCycle(
                current,
                plotMap[current.plotId],
                actsByCycle,
                harvestsByCycle,
                areaUnit,
                bighaDecimals
            ) ?: return@mapNotNull null
            val prevSummary = previous?.let { prev ->
                summarizeCycle(prev, plotMap[prev.plotId], actsByCycle, harvestsByCycle, areaUnit, bighaDecimals)
            }
            CropFormulas.compareSeasons(curSummary, prevSummary)
        }
    }

    @Suppress("LongParameterList")
    private fun summarizeCycle(
        cycle: CropCycle,
        plot: Plot?,
        actsByCycle: Map<String, List<CropActivity>>,
        harvestsByCycle: Map<String, List<CropHarvest>>,
        areaUnit: AreaUnit,
        bighaDecimals: Double = UnitConversions.DEFAULT_BIGHA_DECIMALS
    ): CycleSummary? = plot?.let {
        CropFormulas.computeCycleSummary(
            cycle = cycle,
            plot = it,
            activities = actsByCycle[cycle.id].orEmpty(),
            harvests = harvestsByCycle[cycle.id].orEmpty(),
            asOf = today,
            displayAreaUnit = areaUnit,
            bighaDecimals = bighaDecimals
        )
    }

    fun savePlot(plot: Plot) {
        viewModelScope.launch {
            cropRepository.savePlot(plot)
            val leaseCost = plot.leaseCostMinor ?: 0L
            if (plot.ownership == PlotOwnership.LEASED && leaseCost > 0L) {
                financeRepository.saveEntry(
                    LedgerEntry(
                        projectId = projectId,
                        unitType = UnitType.PLOT,
                        unitId = plot.id,
                        kind = LedgerKind.EXPENSE,
                        category = appContext.getString(R.string.crop_cat_lease),
                        amountMinor = leaseCost,
                        date = today,
                        note = plot.name,
                        enteredCurrency = plot.enteredCurrency,
                        enteredAmountMinor = plot.enteredAmountMinor,
                        fxRateUsed = plot.fxRateUsed
                    )
                )
            }
        }
    }

    fun saveCycle(cycle: CropCycle) {
        viewModelScope.launch {
            cropRepository.saveCycle(cycle)
            val seedCost = cycle.seedCostMinor ?: 0L
            if (seedCost > 0L) {
                financeRepository.saveEntry(
                    LedgerEntry(
                        projectId = projectId,
                        unitType = UnitType.PLOT,
                        unitId = cycle.plotId,
                        kind = LedgerKind.EXPENSE,
                        category = appContext.getString(R.string.crop_cat_seed),
                        amountMinor = seedCost,
                        date = cycle.sowDate ?: today,
                        qty = cycle.seedQtyKg,
                        unitName = appContext.getString(R.string.unit_weight_kg),
                        note = "${cycle.crop} · ${cycle.season}",
                        enteredCurrency = cycle.enteredCurrency,
                        enteredAmountMinor = cycle.enteredAmountMinor,
                        fxRateUsed = cycle.fxRateUsed
                    )
                )
            }
        }
    }

    fun updateStage(cycle: CropCycle, stage: CropStage) {
        viewModelScope.launch {
            cropRepository.saveCycle(cycle.copy(stage = stage))
        }
    }

    fun saveActivity(activity: CropActivity) {
        viewModelScope.launch {
            cropRepository.saveActivity(activity)
            val cycle = uiState.value.cycles.firstOrNull { it.id == activity.cycleId }
            val cost = activity.costMinor ?: 0L
            val actTypeLabel = appContext.getString(activity.type.labelRes())
            if (cost > 0L) {
                financeRepository.saveEntry(
                    LedgerEntry(
                        projectId = projectId,
                        unitType = UnitType.PLOT,
                        unitId = cycle?.plotId,
                        kind = LedgerKind.EXPENSE,
                        category = actTypeLabel,
                        amountMinor = cost,
                        date = activity.date,
                        qty = activity.qty,
                        unitName = activity.unit,
                        note = activity.product ?: activity.note,
                        enteredCurrency = activity.enteredCurrency,
                        enteredAmountMinor = activity.enteredAmountMinor,
                        fxRateUsed = activity.fxRateUsed
                    )
                )
            }
            val phi = activity.phiDays ?: 0
            if (phi > 0) {
                val safeDate = activity.date.plusDays(phi.toLong())
                val productName = activity.product?.takeIf { it.isNotBlank() } ?: actTypeLabel
                farmRepository.saveTask(
                    TaskItem(
                        projectId = projectId,
                        title = appContext.getString(R.string.crop_phi_task_fmt, productName),
                        dueAt = safeDate,
                        source = TaskSource.AUTO,
                        ruleKey = "crop_phi_${activity.id}"
                    )
                )
            }
        }
    }

    fun saveScouting(scouting: Scouting) {
        viewModelScope.launch {
            cropCareRepository.saveScouting(scouting)
            if (scouting.severity1to5 >= 4) {
                val cycle = uiState.value.cycles.firstOrNull { it.id == scouting.cycleId }
                val plot = uiState.value.plots.firstOrNull { it.id == cycle?.plotId }
                val label = plot?.name ?: cycle?.crop ?: ""
                val kindLabel = appContext.getString(scouting.kind.labelRes()).lowercase()
                farmRepository.saveTask(
                    TaskItem(
                        projectId = projectId,
                        title = appContext.getString(R.string.crop_scout_task_fmt, kindLabel, label),
                        dueAt = scouting.date.plusDays(3),
                        source = TaskSource.AUTO,
                        ruleKey = "crop_scout_${scouting.id}"
                    )
                )
            }
        }
    }

    fun saveRainfall(rainfall: Rainfall) {
        viewModelScope.launch { cropCareRepository.saveRainfall(rainfall) }
    }

    fun saveSoilTest(test: SoilTest) {
        viewModelScope.launch { cropCareRepository.saveSoilTest(test) }
    }

    fun saveHarvest(harvest: CropHarvest, completeCycle: Boolean) {
        viewModelScope.launch {
            cropCareRepository.saveHarvest(harvest)
            val cycle = uiState.value.cycles.firstOrNull { it.id == harvest.cycleId }
            if (harvest.totalRevenueMinor > 0L) {
                financeRepository.saveEntry(
                    LedgerEntry(
                        projectId = projectId,
                        unitType = UnitType.PLOT,
                        unitId = cycle?.plotId,
                        kind = LedgerKind.INCOME,
                        category = appContext.getString(R.string.crop_cat_harvest),
                        amountMinor = harvest.totalRevenueMinor,
                        date = harvest.date,
                        qty = harvest.soldQtyKg ?: harvest.qtyKg,
                        unitName = appContext.getString(R.string.unit_weight_kg),
                        partyName = harvest.buyer,
                        enteredCurrency = harvest.enteredCurrency,
                        enteredAmountMinor = harvest.enteredAmountMinor,
                        fxRateUsed = harvest.fxRateUsed
                    )
                )
            }
            if (completeCycle && cycle != null) {
                cropRepository.saveCycle(
                    cycle.copy(status = CropCycleStatus.HARVESTED, stage = CropStage.MATURITY)
                )
            }
        }
    }
}
