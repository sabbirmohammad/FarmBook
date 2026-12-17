package com.farmbook.app.feature.projects

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.farmbook.app.core.common.money.MoneyFormatter
import com.farmbook.app.core.common.units.AreaUnit
import com.farmbook.app.core.common.units.UnitConversions
import com.farmbook.app.core.designsystem.theme.ProjectModuleType
import com.farmbook.app.core.navigation.FarmBookRoute
import com.farmbook.app.domain.formulas.FishFormulas
import com.farmbook.app.domain.formulas.PoultryFormulas
import com.farmbook.app.domain.model.Plot
import com.farmbook.app.domain.model.Project
import com.farmbook.app.domain.model.ProjectPnL
import com.farmbook.app.domain.module.ProjectModuleRegistry
import com.farmbook.app.domain.module.ProjectTab
import com.farmbook.app.domain.repository.FarmModuleRepositories
import com.farmbook.app.domain.repository.FarmRepository
import com.farmbook.app.domain.repository.FinanceRepository
import com.farmbook.app.domain.repository.UserPreferencesRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.LocalDate
import java.time.YearMonth
import java.util.Locale
import javax.inject.Inject
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn

data class HubKpiItem(val key: String, val labelRes: Int, val value: String)

data class ProjectHubUiState(
    val isLoading: Boolean = true,
    val project: Project? = null,
    val tabs: List<ProjectTab> = emptyList(),
    val selectedTabIndex: Int = 0,
    val kpis: List<HubKpiItem> = emptyList(),
    val pnl: ProjectPnL? = null,
    val currencyCode: String = "USD"
)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class ProjectHubViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val farmRepository: FarmRepository,
    private val financeRepository: FinanceRepository,
    private val modules: FarmModuleRepositories,
    private val moduleRegistry: ProjectModuleRegistry,
    preferencesRepository: UserPreferencesRepository
) : ViewModel() {

    private val route = savedStateHandle.toRoute<FarmBookRoute.ProjectHub>()
    val projectId: String = route.projectId
    private val selectedTabIndex = MutableStateFlow(0)

    private val today = LocalDate.now()
    private val monthStart = YearMonth.from(today).atDay(1)

    private val poultrySummaryFlow = combine(
        modules.poultry.observeBatches(projectId),
        modules.poultry.observeProjectDailies(projectId),
        modules.poultry.observeProjectWeighings(projectId),
        modules.poultryCare.observeProjectEggRecords(projectId)
    ) { batches, dailies, weighings, eggs ->
        val dByBatch = dailies.groupBy { it.batchId }
        val wByBatch = weighings.groupBy { it.batchId }
        val eByBatch = eggs.groupBy { it.batchId }
        batches.map { b ->
            PoultryFormulas.computeBatchSnapshot(
                b,
                dByBatch[b.id].orEmpty(),
                wByBatch[b.id].orEmpty(),
                eByBatch[b.id].orEmpty(),
                today
            )
        }
    }

    private val fishSummaryFlow = combine(
        modules.fish.observePonds(projectId),
        modules.fish.observeProjectCycles(projectId),
        modules.fish.observeProjectStockings(projectId),
        modules.fish.observeProjectSamplings(projectId),
        modules.fishCare.observeProjectHarvests(projectId)
    ) { ponds, cycles, stockings, samplings, harvests ->
        ponds.map { p ->
            val c = cycles.firstOrNull { it.pondId == p.id }
            FishFormulas.computePondSnapshot(
                pond = p,
                cycle = c,
                stockings = stockings.filter { it.cycleId == c?.id },
                samplings = samplings.filter { it.cycleId == c?.id },
                feedLogs = emptyList(),
                harvests = harvests.filter { it.cycleId == c?.id },
                events = emptyList(),
                latestWater = null
            )
        }
    }

    val uiState: StateFlow<ProjectHubUiState> = farmRepository.observeProject(projectId)
        .flatMapLatest { project ->
            if (project == null) {
                flowOf(ProjectHubUiState(isLoading = false, project = null))
            } else {
                val module = moduleRegistry.moduleFor(project.type)
                val cowFlow = combine(
                    modules.cow.observeAnimals(project.id),
                    modules.cow.observeHerdAdgRanking(project.id),
                    modules.cowCare.observeProjectMilkRecords(project.id)
                ) { animals, adgRanks, milk -> Triple(animals, adgRanks, milk) }
                val moduleMetricsFlow = combine(
                    cowFlow,
                    poultrySummaryFlow,
                    fishSummaryFlow,
                    modules.crop.observePlots(project.id)
                ) { cow, poultry, fish, plots ->
                    HubMetricsBundle(cow.first, cow.second, cow.third, poultry, fish, plots)
                }
                combine(
                    financeRepository.observeProjectPnL(project.id, monthStart, today),
                    moduleMetricsFlow,
                    preferencesRepository.preferences,
                    selectedTabIndex
                ) { pnl, metrics, prefs, tabIdx ->
                    val currency = prefs.currencyCode
                    val kpiValues = buildHubKpis(
                        kpis = module.kpis,
                        pnl = pnl,
                        currency = currency,
                        areaUnit = prefs.areaUnit,
                        metrics = metrics
                    )
                    ProjectHubUiState(
                        isLoading = false,
                        project = project,
                        tabs = module.tabs,
                        selectedTabIndex = tabIdx.coerceIn(0, (module.tabs.size - 1).coerceAtLeast(0)),
                        kpis = kpiValues,
                        pnl = pnl,
                        currencyCode = currency
                    )
                }
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = ProjectHubUiState(isLoading = true)
        )

    private data class HubMetricsBundle(
        val animals: List<com.farmbook.app.domain.model.Animal>,
        val adgRanks: List<com.farmbook.app.domain.model.AnimalAdgRank>,
        val milkRecords: List<com.farmbook.app.domain.model.MilkRecord>,
        val poultrySnaps: List<com.farmbook.app.domain.model.BatchSnapshot>,
        val fishSnaps: List<com.farmbook.app.domain.model.PondSnapshot>,
        val cropPlots: List<Plot>
    )

    private fun buildHubKpis(
        kpis: List<com.farmbook.app.domain.module.KpiDefinition>,
        pnl: ProjectPnL,
        currency: String,
        areaUnit: AreaUnit,
        metrics: HubMetricsBundle
    ): List<HubKpiItem> {
        val map = buildMap {
            putAll(buildCowAndPoultryKpis(metrics))
            putAll(buildFishAndCropKpis(metrics, areaUnit))
            put("profit", MoneyFormatter.format(pnl.netProfitMinor, currency))
            put("margin", MoneyFormatter.format(pnl.netProfitMinor, currency))
            put("cost", MoneyFormatter.format(pnl.expenseMinor + pnl.labourMinor, currency))
        }
        return kpis.map { def -> HubKpiItem(def.key, def.labelRes, map[def.key] ?: MoneyFormatter.EM_DASH) }
    }

    private fun buildCowAndPoultryKpis(metrics: HubMetricsBundle): Map<String, String> {
        val todayMilk = metrics.milkRecords.filter { it.date == today }.sumOf { it.totalLitres }
        val validAdg = metrics.adgRanks.mapNotNull { it.adgKgPerDay }
        val avgAdg = validAdg.takeIf { it.isNotEmpty() }?.average()
        val totalLiveBirds = metrics.poultrySnaps.sumOf { it.liveCount }
        val avgLivability = metrics.poultrySnaps.mapNotNull { it.livabilityPct }.takeIf { it.isNotEmpty() }?.average()
        val avgFcr = metrics.poultrySnaps.mapNotNull { it.fcr }.takeIf { it.isNotEmpty() }?.average()
        return mapOf(
            "animals" to metrics.animals.size.toString(),
            "milk_today" to if (metrics.milkRecords.isEmpty()) {
                MoneyFormatter.EM_DASH
            } else {
                String.format(Locale.US, "%.1f L", todayMilk)
            },
            "avg_adg" to (avgAdg?.let { String.format(Locale.US, "%.2f kg/d", it) } ?: MoneyFormatter.EM_DASH),
            "live_birds" to if (metrics.poultrySnaps.isEmpty()) MoneyFormatter.EM_DASH else totalLiveBirds.toString(),
            "livability" to (avgLivability?.let { String.format(Locale.US, "%.1f%%", it) } ?: MoneyFormatter.EM_DASH),
            "fcr" to (avgFcr?.let { String.format(Locale.US, "%.2f", it) } ?: MoneyFormatter.EM_DASH)
        )
    }

    private fun buildFishAndCropKpis(metrics: HubMetricsBundle, areaUnit: AreaUnit): Map<String, String> {
        val totalBiomass = metrics.fishSnaps.sumOf { it.biomassKg }
        val avgSurvival = metrics.fishSnaps.mapNotNull { it.survivalPct }.takeIf { it.isNotEmpty() }?.average()
        val totalAreaDisplay = UnitConversions.areaFromSqm(metrics.cropPlots.sumOf { it.areaSqm }, areaUnit)
        return mapOf(
            "ponds" to metrics.fishSnaps.size.toString(),
            "biomass" to if (metrics.fishSnaps.isEmpty()) {
                MoneyFormatter.EM_DASH
            } else {
                String.format(Locale.US, "%.1f kg", totalBiomass)
            },
            "survival" to (avgSurvival?.let { String.format(Locale.US, "%.0f%%", it) } ?: MoneyFormatter.EM_DASH),
            "plots" to metrics.cropPlots.size.toString(),
            "area" to if (metrics.cropPlots.isEmpty()) {
                MoneyFormatter.EM_DASH
            } else {
                String.format(Locale.US, "%.1f %s", totalAreaDisplay, areaUnit.symbol)
            }
        )
    }

    fun selectTab(index: Int) {
        selectedTabIndex.value = index
    }
}
