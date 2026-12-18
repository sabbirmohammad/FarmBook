package com.farmbook.app.feature.crop

import android.content.Context
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.farmbook.app.R
import com.farmbook.app.core.common.units.AreaUnit
import com.farmbook.app.core.navigation.FarmBookRoute
import com.farmbook.app.domain.formulas.CropFormulas
import com.farmbook.app.domain.model.CropActivity
import com.farmbook.app.domain.model.CropCycle
import com.farmbook.app.domain.model.CropCycleStatus
import com.farmbook.app.domain.model.CropHarvest
import com.farmbook.app.domain.model.CropStage
import com.farmbook.app.domain.model.CycleSummary
import com.farmbook.app.domain.model.LedgerEntry
import com.farmbook.app.domain.model.LedgerKind
import com.farmbook.app.domain.model.Plot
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
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class PlotDetailUiState(
    val isLoading: Boolean = true,
    val plot: Plot? = null,
    val cycles: List<CropCycle> = emptyList(),
    val activeCycle: CropCycle? = null,
    val summary: CycleSummary? = null,
    val seasonComparison: SeasonComparison? = null,
    val activities: List<CropActivity> = emptyList(),
    val scoutings: List<Scouting> = emptyList(),
    val soilTests: List<SoilTest> = emptyList(),
    val rainfalls: List<Rainfall> = emptyList(),
    val harvests: List<CropHarvest> = emptyList(),
    val areaUnit: AreaUnit = AreaUnit.DECIMAL,
    val currencyCode: String = "USD"
)

private data class PlotDetailRecordsBundle(
    val plot: Plot?,
    val cycles: List<CropCycle>,
    val activities: List<CropActivity>,
    val scoutings: List<Scouting>,
    val harvests: List<CropHarvest>
)

@HiltViewModel
class PlotDetailViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val cropRepository: CropRepository,
    private val cropCareRepository: CropCareRepository,
    private val financeRepository: FinanceRepository,
    private val farmRepository: FarmRepository,
    preferencesRepository: UserPreferencesRepository,
    @ApplicationContext private val appContext: Context
) : ViewModel() {

    private val route = savedStateHandle.toRoute<FarmBookRoute.PlotDetail>()
    private val projectId = route.projectId
    private val plotId = route.plotId
    private val today = LocalDate.now()

    private val recordsFlow: Flow<PlotDetailRecordsBundle> = combine(
        cropRepository.observePlotById(plotId),
        cropRepository.observeCyclesForPlot(plotId),
        cropRepository.observeProjectActivities(projectId),
        cropCareRepository.observeProjectScoutings(projectId),
        cropCareRepository.observeProjectHarvests(projectId)
    ) { plot, cycles, activities, scoutings, harvests ->
        PlotDetailRecordsBundle(plot, cycles, activities, scoutings, harvests)
    }

    val uiState: StateFlow<PlotDetailUiState> = combine(
        recordsFlow,
        cropCareRepository.observePlotSoilTests(plotId),
        cropCareRepository.observeProjectRainfalls(projectId),
        preferencesRepository.preferences
    ) { rec, soils, rains, prefs ->
        buildState(rec, soils, rains, prefs.areaUnit, prefs.bighaDecimals, prefs.currencyCode)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = PlotDetailUiState(isLoading = true)
    )

    @Suppress("LongParameterList")
    private fun buildState(
        rec: PlotDetailRecordsBundle,
        soils: List<SoilTest>,
        rains: List<Rainfall>,
        areaUnit: AreaUnit,
        bighaDecimals: Double,
        currencyCode: String
    ): PlotDetailUiState {
        val plot = rec.plot ?: return PlotDetailUiState(isLoading = false)
        val active = rec.cycles.firstOrNull {
            it.status == CropCycleStatus.GROWING || it.status == CropCycleStatus.PREP
        } ?: rec.cycles.firstOrNull()
        val cycleIds = rec.cycles.map { it.id }.toSet()
        val acts = rec.activities.filter { it.cycleId in cycleIds }
        val scouts = rec.scoutings.filter { it.cycleId in cycleIds }
        val harvests = rec.harvests.filter { it.cycleId in cycleIds }

        val curSummary = active?.let { c ->
            CropFormulas.computeCycleSummary(
                cycle = c,
                plot = plot,
                activities = acts.filter { it.cycleId == c.id },
                harvests = harvests.filter { it.cycleId == c.id },
                asOf = today,
                displayAreaUnit = areaUnit,
                bighaDecimals = bighaDecimals
            )
        }
        val prevCycle = rec.cycles.firstOrNull { it.id != active?.id }
        val prevSummary = prevCycle?.let { p ->
            CropFormulas.computeCycleSummary(
                cycle = p,
                plot = plot,
                activities = acts.filter { it.cycleId == p.id },
                harvests = harvests.filter { it.cycleId == p.id },
                asOf = today,
                displayAreaUnit = areaUnit,
                bighaDecimals = bighaDecimals
            )
        }
        return PlotDetailUiState(
            isLoading = false,
            plot = plot,
            cycles = rec.cycles,
            activeCycle = active,
            summary = curSummary,
            seasonComparison = curSummary?.let { CropFormulas.compareSeasons(it, prevSummary) },
            activities = active?.let { c -> acts.filter { it.cycleId == c.id } }.orEmpty(),
            scoutings = active?.let { c -> scouts.filter { it.cycleId == c.id } }.orEmpty(),
            soilTests = soils,
            rainfalls = rains.filter { it.plotId == null || it.plotId == plotId },
            harvests = active?.let { c -> harvests.filter { it.cycleId == c.id } }.orEmpty(),
            areaUnit = areaUnit,
            currencyCode = currencyCode
        )
    }

    fun advanceStage(stage: CropStage) {
        val active = uiState.value.activeCycle ?: return
        viewModelScope.launch { cropRepository.saveCycle(active.copy(stage = stage)) }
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
                        unitId = plotId,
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

    fun saveActivity(activity: CropActivity) {
        viewModelScope.launch {
            cropRepository.saveActivity(activity)
            val cost = activity.costMinor ?: 0L
            val actTypeLabel = appContext.getString(activity.type.labelRes())
            if (cost > 0L) {
                financeRepository.saveEntry(
                    LedgerEntry(
                        projectId = projectId,
                        unitType = UnitType.PLOT,
                        unitId = plotId,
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
                val productName = activity.product?.takeIf { it.isNotBlank() } ?: actTypeLabel
                farmRepository.saveTask(
                    TaskItem(
                        projectId = projectId,
                        title = appContext.getString(R.string.crop_phi_task_fmt, productName),
                        dueAt = activity.date.plusDays(phi.toLong()),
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
                val plotName = uiState.value.plot?.name.orEmpty()
                val kindLabel = appContext.getString(scouting.kind.labelRes()).lowercase()
                farmRepository.saveTask(
                    TaskItem(
                        projectId = projectId,
                        title = appContext.getString(R.string.crop_scout_task_fmt, kindLabel, plotName),
                        dueAt = scouting.date.plusDays(3),
                        source = TaskSource.AUTO,
                        ruleKey = "crop_scout_${scouting.id}"
                    )
                )
            }
        }
    }

    fun saveSoilTest(test: SoilTest) {
        viewModelScope.launch { cropCareRepository.saveSoilTest(test) }
    }

    fun saveHarvest(harvest: CropHarvest, completeCycle: Boolean) {
        viewModelScope.launch {
            cropCareRepository.saveHarvest(harvest)
            if (harvest.totalRevenueMinor > 0L) {
                financeRepository.saveEntry(
                    LedgerEntry(
                        projectId = projectId,
                        unitType = UnitType.PLOT,
                        unitId = plotId,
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
            val active = uiState.value.activeCycle
            if (completeCycle && active != null) {
                cropRepository.saveCycle(
                    active.copy(status = CropCycleStatus.HARVESTED, stage = CropStage.MATURITY)
                )
            }
        }
    }
}
