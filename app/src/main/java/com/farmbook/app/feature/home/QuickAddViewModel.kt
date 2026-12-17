package com.farmbook.app.feature.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.farmbook.app.R
import com.farmbook.app.core.common.money.MoneyFormatter
import com.farmbook.app.domain.model.LedgerEntry
import com.farmbook.app.domain.model.LedgerKind
import com.farmbook.app.domain.model.Project
import com.farmbook.app.domain.model.TaskItem
import com.farmbook.app.domain.module.ProjectModuleRegistry
import com.farmbook.app.domain.module.QuickAction
import com.farmbook.app.domain.repository.FarmRepository
import com.farmbook.app.domain.repository.FinanceRepository
import com.farmbook.app.domain.repository.UserPreferencesRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.LocalDate
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class QuickAddUiState(
    val projects: List<Project> = emptyList(),
    val activeProject: Project? = null,
    val currencyCode: String = "USD",
    val prioritizedActions: List<QuickAction> = emptyList()
)

@HiltViewModel
class QuickAddViewModel @Inject constructor(
    private val farmRepository: FarmRepository,
    private val financeRepository: FinanceRepository,
    private val moduleRegistry: ProjectModuleRegistry,
    preferencesRepository: UserPreferencesRepository
) : ViewModel() {

    private val activeProjectIdFlow = MutableStateFlow<String?>(null)

    val uiState: StateFlow<QuickAddUiState> = combine(
        farmRepository.observeAllProjects(),
        preferencesRepository.preferences,
        activeProjectIdFlow
    ) { projects, prefs, activeId ->
        val activeProject = projects.firstOrNull { it.id == activeId }
        val commonActions = listOf(
            QuickAction("add_expense", R.string.qa_add_expense, null),
            QuickAction("add_income", R.string.qa_add_income, null),
            QuickAction("add_task", R.string.qa_add_task, null)
        )
        val projectActions = if (activeProject != null) {
            moduleRegistry.moduleFor(activeProject.type).quickActions
        } else {
            projects.map { it.type }.distinct().flatMap { moduleRegistry.moduleFor(it).quickActions.take(2) }
        }
        QuickAddUiState(
            projects = projects,
            activeProject = activeProject,
            currencyCode = prefs.currencyCode,
            prioritizedActions = projectActions + commonActions
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = QuickAddUiState()
    )

    fun setContextProject(projectId: String?) {
        activeProjectIdFlow.value = projectId
    }

    fun saveLedgerEntry(
        projectId: String,
        kind: LedgerKind,
        category: String,
        amountText: String,
        currencyCode: String,
        note: String,
        onSaved: () -> Unit
    ) {
        val minor = MoneyFormatter.fromMajorString(amountText, currencyCode) ?: return
        if (minor <= 0L) return
        viewModelScope.launch {
            financeRepository.saveEntry(
                LedgerEntry(
                    projectId = projectId,
                    kind = kind,
                    category = category.ifBlank { if (kind == LedgerKind.INCOME) "Sale" else "Feed" },
                    amountMinor = minor,
                    date = LocalDate.now(),
                    note = note.ifBlank { null }
                )
            )
            onSaved()
        }
    }

    fun saveTask(projectId: String?, title: String, onSaved: () -> Unit) {
        if (title.isBlank()) return
        viewModelScope.launch {
            farmRepository.saveTask(
                TaskItem(
                    projectId = projectId,
                    title = title.trim(),
                    dueAt = LocalDate.now()
                )
            )
            onSaved()
        }
    }
}
