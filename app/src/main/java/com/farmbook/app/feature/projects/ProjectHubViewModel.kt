package com.farmbook.app.feature.projects

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.farmbook.app.core.common.money.MoneyFormatter
import com.farmbook.app.core.navigation.FarmBookRoute
import com.farmbook.app.domain.model.Project
import com.farmbook.app.domain.model.ProjectPnL
import com.farmbook.app.domain.module.ProjectModuleRegistry
import com.farmbook.app.domain.module.ProjectTab
import com.farmbook.app.domain.repository.CowCareRepository
import com.farmbook.app.domain.repository.CowRepository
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
    private val cowRepository: CowRepository,
    private val cowCareRepository: CowCareRepository,
    private val moduleRegistry: ProjectModuleRegistry,
    preferencesRepository: UserPreferencesRepository
) : ViewModel() {

    private val route = savedStateHandle.toRoute<FarmBookRoute.ProjectHub>()
    val projectId: String = route.projectId
    private val selectedTabIndex = MutableStateFlow(0)

    private val today = LocalDate.now()
    private val monthStart = YearMonth.from(today).atDay(1)

    val uiState: StateFlow<ProjectHubUiState> = farmRepository.observeProject(projectId)
        .flatMapLatest { project ->
            if (project == null) {
                flowOf(ProjectHubUiState(isLoading = false, project = null))
            } else {
                val module = moduleRegistry.moduleFor(project.type)
                combine(
                    financeRepository.observeProjectPnL(project.id, monthStart, today),
                    cowRepository.observeAnimals(project.id),
                    cowRepository.observeHerdAdgRanking(project.id),
                    cowCareRepository.observeProjectMilkRecords(project.id),
                    combine(preferencesRepository.preferences, selectedTabIndex) { p, tab -> p to tab }
                ) { pnl, animals, adgRanks, milkRecords, (prefs, tabIdx) ->
                    val currency = prefs.currencyCode
                    val todayMilk = milkRecords.filter { it.date == today }.sumOf { it.totalLitres }
                    val validAdg = adgRanks.mapNotNull { it.adgKgPerDay }
                    val avgAdg = if (validAdg.isNotEmpty()) validAdg.average() else null

                    val kpiValues = module.kpis.map { def ->
                        val v = when (def.key) {
                            "animals" -> animals.size.toString()

                            "milk_today" -> if (milkRecords.isEmpty()) {
                                MoneyFormatter.EM_DASH
                            } else {
                                String.format(
                                    Locale.US,
                                    "%.1f L",
                                    todayMilk
                                )
                            }

                            "avg_adg" -> avgAdg?.let { String.format(Locale.US, "%.2f kg/d", it) }
                                ?: MoneyFormatter.EM_DASH

                            "profit", "margin" -> MoneyFormatter.format(pnl.netProfitMinor, currency)

                            "cost" -> MoneyFormatter.format(pnl.expenseMinor + pnl.labourMinor, currency)

                            else -> MoneyFormatter.EM_DASH
                        }
                        HubKpiItem(def.key, def.labelRes, v)
                    }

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

    fun selectTab(index: Int) {
        selectedTabIndex.value = index
    }
}
