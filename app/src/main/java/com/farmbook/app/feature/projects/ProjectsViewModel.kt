package com.farmbook.app.feature.projects

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.farmbook.app.core.common.format.AppFormatter
import com.farmbook.app.core.common.format.FormatConfig
import com.farmbook.app.core.designsystem.component.DeltaDirection
import com.farmbook.app.core.designsystem.theme.ProjectModuleType
import com.farmbook.app.domain.model.LedgerKind
import com.farmbook.app.domain.model.Project
import com.farmbook.app.domain.model.ProjectStatus
import com.farmbook.app.domain.repository.FarmRepository
import com.farmbook.app.domain.repository.FinanceRepository
import com.farmbook.app.domain.repository.UserPreferencesRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.LocalDate
import java.time.YearMonth
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ProjectCardItem(
    val project: Project,
    val monthNetMinor: Long,
    val sparklinePoints: List<Float>,
    val deltaDirection: DeltaDirection
)

data class ProjectsUiState(
    val isLoading: Boolean = true,
    val isGrid: Boolean = true,
    val query: String = "",
    val items: List<ProjectCardItem> = emptyList()
)

@HiltViewModel
class ProjectsViewModel @Inject constructor(
    private val farmRepository: FarmRepository,
    financeRepository: FinanceRepository,
    preferencesRepository: UserPreferencesRepository
) : ViewModel() {

    private val queryFlow = MutableStateFlow("")
    private val isGridFlow = MutableStateFlow(true)

    val uiState: StateFlow<ProjectsUiState> = combine(
        farmRepository.observeAllProjects(),
        financeRepository.observeAllEntries(),
        preferencesRepository.preferences,
        queryFlow,
        isGridFlow
    ) { projects, entries, _, query, isGrid ->
        val today = LocalDate.now()
        val currentMonth = YearMonth.from(today)
        val filtered = if (query.isBlank()) {
            projects
        } else {
            projects.filter { it.name.contains(query, ignoreCase = true) }
        }
        val cardItems = filtered.map { proj ->
            val pEntries = entries.filter { it.projectId == proj.id }
            val monthEntries = pEntries.filter { YearMonth.from(it.date) == currentMonth }
            val income = monthEntries.filter { it.kind == LedgerKind.INCOME }.sumOf { it.amountMinor }
            val cost = monthEntries
                .filter { it.kind == LedgerKind.EXPENSE || it.kind == LedgerKind.LABOUR }
                .sumOf { it.amountMinor }
            val net = income - cost
            var cumulative = 0L
            val byDay = pEntries.groupBy { it.date }
            val spark = (13 downTo 0).map { offset ->
                val day = today.minusDays(offset.toLong())
                val dayNet = byDay[day].orEmpty().sumOf { e ->
                    when (e.kind) {
                        LedgerKind.INCOME -> e.amountMinor
                        LedgerKind.EXPENSE, LedgerKind.LABOUR -> -e.amountMinor
                        LedgerKind.INVESTMENT -> 0L
                    }
                }
                cumulative += dayNet
                cumulative.toFloat()
            }
            ProjectCardItem(
                project = proj,
                monthNetMinor = net,
                sparklinePoints = spark,
                deltaDirection = when {
                    net > 0L -> DeltaDirection.GAIN
                    net < 0L -> DeltaDirection.LOSS
                    else -> DeltaDirection.NEUTRAL
                }
            )
        }
        ProjectsUiState(
            isLoading = false,
            isGrid = isGrid,
            query = query,
            items = cardItems
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = ProjectsUiState(isLoading = true)
    )

    fun updateQuery(q: String) {
        queryFlow.value = q
    }

    fun toggleLayout() {
        isGridFlow.update { !it }
    }

    fun createProject(name: String, type: ProjectModuleType, budgetText: String, formatConfig: FormatConfig) {
        if (name.isBlank()) return
        viewModelScope.launch {
            val farm = farmRepository.getPrimaryFarm() ?: return@launch
            val budgetMinor = AppFormatter.parseMoneyToPoisha(budgetText, formatConfig)?.first?.poisha
            farmRepository.saveProject(
                Project(
                    farmId = farm.id,
                    type = type,
                    name = name.trim(),
                    startDate = LocalDate.now(),
                    budgetTotalMinor = budgetMinor,
                    status = ProjectStatus.ACTIVE
                )
            )
        }
    }
}
