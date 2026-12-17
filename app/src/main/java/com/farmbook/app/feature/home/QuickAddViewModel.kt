package com.farmbook.app.feature.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.farmbook.app.R
import com.farmbook.app.core.common.money.MoneyFormatter
import com.farmbook.app.core.common.units.LengthUnit
import com.farmbook.app.core.common.units.WeightUnit
import com.farmbook.app.core.designsystem.theme.ProjectModuleType
import com.farmbook.app.domain.formulas.CowFormulas
import com.farmbook.app.domain.formulas.FarmFormulas
import com.farmbook.app.domain.model.Animal
import com.farmbook.app.domain.model.AnimalStatus
import com.farmbook.app.domain.model.AnimalWeight
import com.farmbook.app.domain.model.LedgerEntry
import com.farmbook.app.domain.model.LedgerKind
import com.farmbook.app.domain.model.MilkRecord
import com.farmbook.app.domain.model.Project
import com.farmbook.app.domain.model.TaskItem
import com.farmbook.app.domain.model.WeightMethod
import com.farmbook.app.domain.module.ProjectModuleRegistry
import com.farmbook.app.domain.module.QuickAction
import com.farmbook.app.domain.repository.CowCareRepository
import com.farmbook.app.domain.repository.CowRepository
import com.farmbook.app.domain.repository.FarmRepository
import com.farmbook.app.domain.repository.FinanceRepository
import com.farmbook.app.domain.repository.UserPreferencesRepository
import com.farmbook.app.feature.cow.AnimalSummaryRow
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import javax.inject.Inject
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class QuickAddUiState(
    val projects: List<Project> = emptyList(),
    val activeProject: Project? = null,
    val currencyCode: String = "USD",
    val weightUnit: WeightUnit = WeightUnit.KG,
    val lengthUnit: LengthUnit = LengthUnit.CM,
    val hapticsEnabled: Boolean = true,
    val cowProjectId: String? = null,
    val cowRows: List<AnimalSummaryRow> = emptyList(),
    val milkingCandidates: List<Animal> = emptyList(),
    val milkWithdrawals: Map<String, LocalDate> = emptyMap(),
    val prioritizedActions: List<QuickAction> = emptyList()
)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class QuickAddViewModel @Inject constructor(
    private val farmRepository: FarmRepository,
    private val financeRepository: FinanceRepository,
    private val cowRepository: CowRepository,
    private val cowCareRepository: CowCareRepository,
    private val moduleRegistry: ProjectModuleRegistry,
    preferencesRepository: UserPreferencesRepository
) : ViewModel() {

    private val activeProjectIdFlow = MutableStateFlow<String?>(null)

    private val baseProjectsFlow = combine(
        farmRepository.observeAllProjects(),
        preferencesRepository.preferences,
        activeProjectIdFlow
    ) { projects, prefs, activeId ->
        Triple(projects, prefs, activeId)
    }

    val uiState: StateFlow<QuickAddUiState> = baseProjectsFlow.flatMapLatest { (projects, prefs, activeId) ->
        val activeProject = projects.firstOrNull { it.id == activeId }
        val cowProj = if (activeProject?.type == ProjectModuleType.COW) {
            activeProject
        } else {
            projects.firstOrNull { it.type == ProjectModuleType.COW }
        }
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
        if (cowProj == null) {
            flowOf(
                QuickAddUiState(
                    projects = projects,
                    activeProject = activeProject,
                    currencyCode = prefs.currencyCode,
                    weightUnit = prefs.weightUnit,
                    lengthUnit = prefs.lengthUnit,
                    hapticsEnabled = prefs.hapticsEnabled,
                    prioritizedActions = projectActions + commonActions
                )
            )
        } else {
            combine(
                cowRepository.observeAnimals(cowProj.id),
                cowRepository.observeProjectWeights(cowProj.id),
                cowCareRepository.observeProjectHealthEvents(cowProj.id)
            ) { animals, weights, health ->
                val today = LocalDate.now()
                val byAnimal = weights.groupBy { it.animalId }
                val rows = animals.filter { it.status == AnimalStatus.ACTIVE }.map { animal ->
                    val list = byAnimal[animal.id].orEmpty().sortedBy { it.date }
                    val latest = list.lastOrNull()
                    val prev = if (list.size >= 2) list[list.size - 2] else null
                    AnimalSummaryRow(
                        animal = animal,
                        latestWeight = latest,
                        previousWeight = prev,
                        deltaKg = if (latest != null && prev != null) latest.weightKg - prev.weightKg else null,
                        adgKgPerDay = null,
                        daysSinceLastWeighing = latest?.let { ChronoUnit.DAYS.between(it.date, today).toInt() },
                        isOverdueWeighing = false,
                        calibrationFactor = list.lastOrNull { it.calibrationFactor != null }?.calibrationFactor
                    )
                }
                val wds = health.groupBy { it.animalId }.mapNotNull { (id, ev) ->
                    CowFormulas.activeMilkWithdrawalEndDate(ev, today)?.let { id to it }
                }.toMap()
                QuickAddUiState(
                    projects = projects,
                    activeProject = activeProject,
                    currencyCode = prefs.currencyCode,
                    weightUnit = prefs.weightUnit,
                    lengthUnit = prefs.lengthUnit,
                    hapticsEnabled = prefs.hapticsEnabled,
                    cowProjectId = cowProj.id,
                    cowRows = rows,
                    milkingCandidates = animals.filter { CowFormulas.isDairyMilkingCandidate(it) },
                    milkWithdrawals = wds,
                    prioritizedActions = projectActions + commonActions
                )
            }
        }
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

    fun saveCowWeight(weight: AnimalWeight, dualScaleKg: Double?, onSaved: () -> Unit) {
        viewModelScope.launch {
            cowRepository.saveWeight(CowFormulas.applyCalibratedScaleReading(weight, dualScaleKg))
            onSaved()
        }
    }

    fun saveCowAnimal(animal: Animal, onSaved: () -> Unit) {
        viewModelScope.launch {
            cowRepository.saveAnimal(animal)
            onSaved()
        }
    }

    fun saveMilkBatch(date: LocalDate, entries: Map<String, Pair<Double, Double>>, onSaved: () -> Unit) {
        viewModelScope.launch {
            val records = entries.mapNotNull { (animalId, amPm) ->
                val (am, pm) = amPm
                if (am <= 0.0 && pm <= 0.0) return@mapNotNull null
                MilkRecord(animalId = animalId, date = date, amLitres = am, pmLitres = pm)
            }
            if (records.isNotEmpty()) cowCareRepository.saveMilkRecords(records)
            onSaved()
        }
    }
}
