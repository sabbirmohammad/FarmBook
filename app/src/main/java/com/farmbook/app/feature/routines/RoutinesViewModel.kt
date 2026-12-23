package com.farmbook.app.feature.routines

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.farmbook.app.core.designsystem.theme.ProjectModuleType
import com.farmbook.app.data.worker.RoutineAlarmScheduler
import com.farmbook.app.domain.formulas.CareRoutineEvaluator
import com.farmbook.app.domain.model.CareRoutine
import com.farmbook.app.domain.model.CareRoutineCategory
import com.farmbook.app.domain.model.Project
import com.farmbook.app.domain.model.RoutineIntervalUnit
import com.farmbook.app.domain.repository.CareRoutineRepository
import com.farmbook.app.domain.repository.FarmRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import java.time.LocalDate
import java.time.ZoneId
import java.util.UUID
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class RoutineDraft(
    val existingId: String? = null,
    val createdAt: Long? = null,
    val lastCompletedAtMillis: Long? = null,
    val sector: ProjectModuleType = ProjectModuleType.COW,
    val projectId: String? = null,
    val category: CareRoutineCategory = CareRoutineCategory.VACCINE,
    val title: String = "",
    val doseOrQty: String = "",
    val doctorOrAdvisor: String = "",
    val startDate: LocalDate = LocalDate.now(),
    val intervalAmount: Int = 1,
    val intervalUnit: RoutineIntervalUnit = RoutineIntervalUnit.DAYS,
    val timeSlots: List<Pair<Int, Int>> = listOf(8 to 0),
    val note: String = ""
)

fun CareRoutine.toDraft(): RoutineDraft = RoutineDraft(
    existingId = id,
    createdAt = createdAt,
    lastCompletedAtMillis = lastCompletedAtMillis,
    sector = sector,
    projectId = projectId,
    category = category,
    title = title,
    doseOrQty = doseOrAdvisorOrBlank(doseOrQty),
    doctorOrAdvisor = doseOrAdvisorOrBlank(doctorOrAdvisor),
    startDate = startDate,
    intervalAmount = intervalAmount.coerceAtLeast(1),
    intervalUnit = intervalUnit,
    timeSlots = CareRoutineEvaluator.parseTimeSlots(reminderHour, reminderMinute, extraTimesCsv),
    note = note.orEmpty()
)

private fun doseOrAdvisorOrBlank(value: String?): String = value.orEmpty()

data class RoutinesUiState(
    val isLoading: Boolean = true,
    val selectedSectorFilter: ProjectModuleType? = null,
    val selectedCategoryFilter: CareRoutineCategory? = null,
    val dueOnlyFilter: Boolean = false,
    val selectedProjectIdFilter: String? = null,
    val projects: List<Project> = emptyList(),
    val dueRoutines: List<CareRoutine> = emptyList(),
    val upcomingRoutines: List<CareRoutine> = emptyList(),
    val totalRoutineCount: Int = 0,
    val activeCount: Int = 0,
    val dueCount: Int = 0,
    val canScheduleExactAlarms: Boolean = true
)

private data class RoutineFilterSpec(
    val sector: ProjectModuleType?,
    val projectId: String?,
    val category: CareRoutineCategory?,
    val dueOnly: Boolean,
    val strictProject: Boolean
)

@HiltViewModel
class RoutinesViewModel @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val careRoutineRepository: CareRoutineRepository,
    private val farmRepository: FarmRepository
) : ViewModel() {

    private val sectorFilter = MutableStateFlow<ProjectModuleType?>(null)
    private val projectIdFilter = MutableStateFlow<String?>(null)
    private val categoryFilter = MutableStateFlow<CareRoutineCategory?>(null)
    private val dueOnlyFilter = MutableStateFlow(false)
    private val strictProjectMode = MutableStateFlow(false)
    private val exactAlarmPermitted = MutableStateFlow(RoutineAlarmScheduler.canScheduleExactAlarms(context))
    private var appliedInitialRouteKey: String? = null

    private val filterSpecFlow = combine(
        sectorFilter,
        projectIdFilter,
        categoryFilter,
        dueOnlyFilter,
        strictProjectMode
    ) { sector, projId, category, dueOnly, strict ->
        RoutineFilterSpec(sector, projId, category, dueOnly, strict)
    }

    val uiState: StateFlow<RoutinesUiState> = combine(
        careRoutineRepository.observeAll(),
        farmRepository.observeAllProjects(),
        filterSpecFlow,
        exactAlarmPermitted
    ) { routines, projects, filters, exactAllowed ->
        val nowMillis = System.currentTimeMillis()
        val projectScopedBase = if (filters.strictProject && filters.projectId != null) {
            routines.filter { it.projectId == filters.projectId }
        } else {
            routines
        }
        val filtered = projectScopedBase.filter { routine ->
            (filters.sector == null || routine.sector == filters.sector) &&
                (filters.projectId == null || routine.projectId == null || routine.projectId == filters.projectId) &&
                (filters.category == null || routine.category == filters.category)
        }
        val due = filtered.filter { CareRoutineEvaluator.isDueOrOverdue(it, nowMillis) }
            .sortedBy { it.nextDueAtMillis }
        val dueIds = due.map { it.id }.toSet()
        val upcoming = if (filters.dueOnly) {
            emptyList()
        } else {
            filtered.filter { it.id !in dueIds }
                .sortedWith(compareByDescending<CareRoutine> { it.active }.thenBy { it.nextDueAtMillis })
        }

        RoutinesUiState(
            isLoading = false,
            selectedSectorFilter = filters.sector,
            selectedCategoryFilter = filters.category,
            dueOnlyFilter = filters.dueOnly,
            selectedProjectIdFilter = filters.projectId,
            projects = projects,
            dueRoutines = due,
            upcomingRoutines = upcoming,
            totalRoutineCount = filtered.size,
            activeCount = projectScopedBase.count { it.active },
            dueCount = projectScopedBase.count { CareRoutineEvaluator.isDueOrOverdue(it, nowMillis) },
            canScheduleExactAlarms = exactAllowed
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = RoutinesUiState(
            isLoading = true,
            canScheduleExactAlarms = RoutineAlarmScheduler.canScheduleExactAlarms(context)
        )
    )

    fun applyRouteFilter(sectorName: String?, projectId: String?) {
        val routeKey = "${sectorName.orEmpty()}|${projectId.orEmpty()}"
        if (appliedInitialRouteKey == routeKey) return
        appliedInitialRouteKey = routeKey
        sectorFilter.value = sectorName?.let { name ->
            ProjectModuleType.entries.firstOrNull { it.name.equals(name, ignoreCase = true) }
        }
        projectIdFilter.value = projectId
    }

    fun setSectorFilter(sector: ProjectModuleType?) {
        sectorFilter.value = sector
        projectIdFilter.value = null
        val currentCat = categoryFilter.value
        if (sector != null && currentCat != null && currentCat !in categoriesForSector(sector)) {
            categoryFilter.value = null
        }
    }

    fun setCategoryFilter(category: CareRoutineCategory?) {
        categoryFilter.value = category
    }

    fun setDueOnlyFilter(dueOnly: Boolean) {
        dueOnlyFilter.value = dueOnly
    }

    fun lockToProject(sector: ProjectModuleType, projectId: String) {
        strictProjectMode.value = true
        sectorFilter.value = sector
        projectIdFilter.value = projectId
    }

    fun clearFilters() {
        if (!strictProjectMode.value) {
            sectorFilter.value = null
            projectIdFilter.value = null
        }
        categoryFilter.value = null
        dueOnlyFilter.value = false
    }

    fun refreshExactAlarmPermission() {
        exactAlarmPermitted.value = RoutineAlarmScheduler.canScheduleExactAlarms(context)
    }

    fun openExactAlarmSettings(): Boolean = RoutineAlarmScheduler.openExactAlarmSettings(context)

    fun saveRoutine(draft: RoutineDraft, onSaved: () -> Unit) {
        val trimmedTitle = draft.title.trim()
        if (trimmedTitle.isEmpty()) return
        val normalizedSlots = draft.timeSlots
            .ifEmpty { listOf(8 to 0) }
            .map { (h, m) -> h.coerceIn(0, 23) to m.coerceIn(0, 59) }
            .distinct()
            .sortedWith(compareBy({ it.first }, { it.second }))
        val primary = normalizedSlots.first()
        val extraCsv = CareRoutineEvaluator.formatExtraTimesCsv(normalizedSlots.drop(1))
        val safeInterval = draft.intervalAmount.coerceAtLeast(1)
        val nowMillis = System.currentTimeMillis()
        val initialDue = CareRoutineEvaluator.computeInitialDueAtMillis(
            startDate = draft.startDate,
            reminderHour = primary.first,
            reminderMinute = primary.second,
            extraTimesCsv = extraCsv,
            intervalAmount = safeInterval,
            intervalUnit = draft.intervalUnit,
            nowMillis = nowMillis
        )
        val routine = CareRoutine(
            id = draft.existingId ?: UUID.randomUUID().toString(),
            projectId = draft.projectId?.takeIf { it.isNotBlank() },
            sector = draft.sector,
            category = draft.category,
            title = trimmedTitle,
            doseOrQty = draft.doseOrQty.trim().takeIf { it.isNotEmpty() },
            doctorOrAdvisor = draft.doctorOrAdvisor.trim().takeIf { it.isNotEmpty() },
            startDate = draft.startDate,
            intervalAmount = safeInterval,
            intervalUnit = draft.intervalUnit,
            reminderHour = primary.first,
            reminderMinute = primary.second,
            extraTimesCsv = extraCsv,
            nextDueAtMillis = initialDue,
            lastCompletedAtMillis = draft.lastCompletedAtMillis,
            active = true,
            note = draft.note.trim().takeIf { it.isNotEmpty() },
            createdAt = draft.createdAt ?: nowMillis,
            updatedAt = nowMillis
        )
        viewModelScope.launch {
            careRoutineRepository.saveRoutine(routine)
            onSaved()
        }
    }

    fun markDone(routineId: String, onDone: (CareRoutine?) -> Unit) {
        viewModelScope.launch {
            val updated = careRoutineRepository.markCompleted(routineId, System.currentTimeMillis())
            onDone(updated)
        }
    }

    fun snoozeByHours(routineId: String, hours: Int, onDone: (CareRoutine?) -> Unit) {
        val targetMillis = System.currentTimeMillis() + hours.coerceAtLeast(1) * 3_600_000L
        viewModelScope.launch {
            val updated = careRoutineRepository.snooze(routineId, targetMillis)
            onDone(updated)
        }
    }

    fun snoozeTomorrowMorning(routineId: String, onDone: (CareRoutine?) -> Unit) {
        val targetMillis = LocalDate.now()
            .plusDays(1)
            .atTime(8, 0)
            .atZone(ZoneId.systemDefault())
            .toInstant()
            .toEpochMilli()
        viewModelScope.launch {
            val updated = careRoutineRepository.snooze(routineId, targetMillis)
            onDone(updated)
        }
    }

    fun toggleActive(routineId: String, active: Boolean) {
        viewModelScope.launch {
            careRoutineRepository.setActive(routineId, active)
        }
    }

    fun deleteRoutine(routineId: String, onDeleted: () -> Unit) {
        viewModelScope.launch {
            careRoutineRepository.deleteRoutine(routineId)
            onDeleted()
        }
    }
}
