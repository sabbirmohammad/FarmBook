package com.farmbook.app.feature.projects

import android.content.Context
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.farmbook.app.R
import com.farmbook.app.core.common.format.AppFormatter
import com.farmbook.app.core.common.format.FormatConfig
import com.farmbook.app.core.common.units.AreaUnit
import com.farmbook.app.core.common.units.WeightUnit
import com.farmbook.app.core.designsystem.theme.ProjectModuleType
import com.farmbook.app.core.navigation.FarmBookRoute
import com.farmbook.app.domain.formulas.FishFormulas
import com.farmbook.app.domain.formulas.PoultryFormulas
import com.farmbook.app.domain.model.Animal
import com.farmbook.app.domain.model.AnimalAdgRank
import com.farmbook.app.domain.model.BatchSnapshot
import com.farmbook.app.domain.model.MilkRecord
import com.farmbook.app.domain.model.Plot
import com.farmbook.app.domain.model.PondSnapshot
import com.farmbook.app.domain.model.Project
import com.farmbook.app.domain.model.ProjectPnL
import com.farmbook.app.domain.module.KpiDefinition
import com.farmbook.app.domain.module.ProjectModuleRegistry
import com.farmbook.app.domain.module.ProjectTab
import com.farmbook.app.domain.repository.FarmModuleRepositories
import com.farmbook.app.domain.repository.FarmRepository
import com.farmbook.app.domain.repository.FinanceRepository
import com.farmbook.app.domain.repository.UserPreferences
import com.farmbook.app.domain.repository.UserPreferencesRepository
import com.farmbook.app.feature.common.labelRes
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import java.time.LocalDate
import java.time.YearMonth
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
    val selectedSubTabs: Map<String, String> = emptyMap(),
    val kpis: List<HubKpiItem> = emptyList(),
    val pnl: ProjectPnL? = null
)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class ProjectHubViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val farmRepository: FarmRepository,
    private val financeRepository: FinanceRepository,
    private val modules: FarmModuleRepositories,
    private val moduleRegistry: ProjectModuleRegistry,
    preferencesRepository: UserPreferencesRepository,
    @ApplicationContext private val appContext: Context
) : ViewModel() {

    private val route = savedStateHandle.toRoute<FarmBookRoute.ProjectHub>()
    val projectId: String = route.projectId
    private val selectedTabIndex = MutableStateFlow(0)
    private val selectedSubTabs = MutableStateFlow<Map<String, String>>(emptyMap())
    private var initialTabApplied = false
    private var latestTabs: List<ProjectTab> = emptyList()
    private var latestProjectType: ProjectModuleType? = null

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
                    selectedTabIndex,
                    selectedSubTabs
                ) { pnl, metrics, prefs, tabIdx, subTabs ->
                    val kpiValues = buildHubKpis(
                        kpis = module.kpis,
                        pnl = pnl,
                        prefs = prefs,
                        metrics = metrics
                    )
                    latestTabs = module.tabs
                    latestProjectType = project.type
                    if (!initialTabApplied) {
                        initialTabApplied = true
                        route.initialTabKey?.let { key -> applyTabTarget(project.type, module.tabs, key) }
                    }
                    ProjectHubUiState(
                        isLoading = false,
                        project = project,
                        tabs = module.tabs,
                        selectedTabIndex = selectedTabIndex.value.coerceIn(0, (module.tabs.size - 1).coerceAtLeast(0)),
                        selectedSubTabs = selectedSubTabs.value,
                        kpis = kpiValues,
                        pnl = pnl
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
        val animals: List<Animal>,
        val adgRanks: List<AnimalAdgRank>,
        val milkRecords: List<MilkRecord>,
        val poultrySnaps: List<BatchSnapshot>,
        val fishSnaps: List<PondSnapshot>,
        val cropPlots: List<Plot>
    )

    private fun buildHubKpis(
        kpis: List<KpiDefinition>,
        pnl: ProjectPnL,
        prefs: UserPreferences,
        metrics: HubMetricsBundle
    ): List<HubKpiItem> {
        val isBangla = appContext.resources.configuration.locales[0]?.language == "bn"
        val cfg = prefs.toFormatConfig(isBangla)
        val map = buildMap {
            putAll(buildCowAndPoultryKpis(metrics, cfg))
            putAll(buildFishAndCropKpis(metrics, prefs.areaUnit, cfg))
            put("profit", AppFormatter.formatMoney(pnl.netProfitMinor, cfg))
            put("margin", AppFormatter.formatMoney(pnl.netProfitMinor, cfg))
            put("cost", AppFormatter.formatMoney(pnl.expenseMinor + pnl.labourMinor, cfg))
        }
        return kpis.map { def -> HubKpiItem(def.key, def.labelRes, map[def.key] ?: AppFormatter.EM_DASH) }
    }

    private fun buildCowAndPoultryKpis(metrics: HubMetricsBundle, cfg: FormatConfig): Map<String, String> {
        val todayMilk = metrics.milkRecords.filter { it.date == today }.sumOf { it.totalLitres }
        val validAdg = metrics.adgRanks.mapNotNull { it.adgKgPerDay }
        val avgAdg = validAdg.takeIf { it.isNotEmpty() }?.average()
        val totalLiveBirds = metrics.poultrySnaps.sumOf { it.liveCount }
        val avgLivability = metrics.poultrySnaps.mapNotNull { it.livabilityPct }.takeIf { it.isNotEmpty() }?.average()
        val avgFcr = metrics.poultrySnaps.mapNotNull { it.fcr }.takeIf { it.isNotEmpty() }?.average()
        return mapOf(
            "animals" to AppFormatter.formatNumber(metrics.animals.size, decimals = 0, config = cfg),
            "milk_today" to if (metrics.milkRecords.isEmpty()) {
                AppFormatter.EM_DASH
            } else {
                appContext.getString(
                    R.string.cow_milk_litre_fmt,
                    AppFormatter.formatNumber(todayMilk, decimals = 1, config = cfg)
                )
            },
            "avg_adg" to (
                avgAdg?.let {
                    appContext.getString(
                        R.string.cow_adg_kg_per_day_fmt,
                        AppFormatter.formatNumber(it, decimals = 2, config = cfg, southAsianGrouping = false)
                    )
                } ?: AppFormatter.EM_DASH
                ),
            "live_birds" to if (metrics.poultrySnaps.isEmpty()) {
                AppFormatter.EM_DASH
            } else {
                AppFormatter.formatNumber(totalLiveBirds, decimals = 0, config = cfg)
            },
            "livability" to (
                avgLivability?.let {
                    AppFormatter.formatPercent(it, decimals = 1, config = cfg)
                } ?: AppFormatter.EM_DASH
                ),
            "fcr" to (
                avgFcr?.let {
                    AppFormatter.formatNumber(it, decimals = 2, config = cfg, southAsianGrouping = false)
                } ?: AppFormatter.EM_DASH
                )
        )
    }

    private fun buildFishAndCropKpis(
        metrics: HubMetricsBundle,
        areaUnit: AreaUnit,
        cfg: FormatConfig
    ): Map<String, String> {
        val totalBiomass = metrics.fishSnaps.sumOf { it.biomassKg }
        val avgSurvival = metrics.fishSnaps.mapNotNull { it.survivalPct }.takeIf { it.isNotEmpty() }?.average()
        val totalSqm = metrics.cropPlots.sumOf { it.areaSqm }
        val kgLabel = appContext.getString(R.string.unit_weight_kg)
        val areaLabel = appContext.getString(areaUnit.labelRes())
        return mapOf(
            "ponds" to AppFormatter.formatNumber(metrics.fishSnaps.size, decimals = 0, config = cfg),
            "biomass" to if (metrics.fishSnaps.isEmpty()) {
                AppFormatter.EM_DASH
            } else {
                AppFormatter.formatWeight(totalBiomass, WeightUnit.KG, cfg, kgLabel)
            },
            "survival" to (
                avgSurvival?.let { AppFormatter.formatPercent(it, decimals = 0, config = cfg) }
                    ?: AppFormatter.EM_DASH
                ),
            "plots" to AppFormatter.formatNumber(metrics.cropPlots.size, decimals = 0, config = cfg),
            "area" to if (metrics.cropPlots.isEmpty()) {
                AppFormatter.EM_DASH
            } else {
                AppFormatter.formatArea(totalSqm, areaUnit, cfg, areaLabel)
            }
        )
    }

    fun selectTab(index: Int) {
        selectedTabIndex.value = index
    }

    fun selectTabByKey(key: String) {
        val type = latestProjectType ?: ProjectModuleType.COW
        applyTabTarget(type, latestTabs, key)
    }

    fun selectSubTab(parentKey: String, subKey: String) {
        selectedSubTabs.value = selectedSubTabs.value + (parentKey to subKey)
    }

    private fun applyTabTarget(type: ProjectModuleType, tabs: List<ProjectTab>, requestedKey: String) {
        val (parentKey, subKey) = ProjectHubTabMapping.resolveTarget(type, requestedKey)
        val idx = tabs.indexOfFirst { it.key == parentKey }
        if (idx >= 0) selectedTabIndex.value = idx
        if (subKey != null) {
            selectedSubTabs.value = selectedSubTabs.value + (parentKey to subKey)
        }
    }
}
