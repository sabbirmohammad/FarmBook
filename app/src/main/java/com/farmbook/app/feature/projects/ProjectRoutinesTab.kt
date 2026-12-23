package com.farmbook.app.feature.projects

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AlarmOn
import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import com.farmbook.app.R
import com.farmbook.app.core.common.format.FormatConfig
import com.farmbook.app.core.designsystem.component.AlertBanner
import com.farmbook.app.core.designsystem.component.AlertBannerTone
import com.farmbook.app.core.designsystem.component.EmptyState
import com.farmbook.app.core.designsystem.component.PrimaryButton
import com.farmbook.app.core.designsystem.theme.FarmTheme
import com.farmbook.app.domain.model.CareRoutine
import com.farmbook.app.domain.model.Project
import com.farmbook.app.feature.routines.CareRoutineCard
import com.farmbook.app.feature.routines.RoutinesFilterPillStrip
import com.farmbook.app.feature.routines.RoutinesOverviewCard
import com.farmbook.app.feature.routines.RoutinesUiState

data class ProjectRoutinesTabActions(
    val onOpenCategoryPicker: () -> Unit = {},
    val onToggleDueOnly: () -> Unit = {},
    val onOpenTemplates: () -> Unit = {},
    val onClearFilters: () -> Unit = {},
    val onOpenCreate: () -> Unit = {},
    val onOpenExactAlarmRationale: () -> Unit = {},
    val onMarkDone: (CareRoutine) -> Unit = {},
    val onOpenSnooze: (CareRoutine) -> Unit = {},
    val onOpenRowActions: (CareRoutine) -> Unit = {},
    val onToggleActive: (String, Boolean) -> Unit = { _, _ -> }
)

internal fun LazyListScope.projectRoutinesTabItems(
    project: Project,
    state: RoutinesUiState,
    cfg: FormatConfig,
    actions: ProjectRoutinesTabActions
) {
    if (!state.canScheduleExactAlarms) {
        item(key = "proj_routine_exact_alarm") {
            AlertBanner(
                title = stringResource(R.string.routine_exact_alarm_banner_title),
                message = stringResource(R.string.routine_exact_alarm_banner_body),
                tone = AlertBannerTone.WARN,
                icon = Icons.Rounded.AlarmOn,
                actionLabel = stringResource(R.string.popup_allow),
                onAction = actions.onOpenExactAlarmRationale
            )
        }
    }

    item(key = "proj_routine_overview") {
        RoutinesOverviewCard(
            dueCount = state.dueCount,
            activeCount = state.activeCount,
            cfg = cfg,
            onOpenTemplates = actions.onOpenTemplates
        )
    }

    item(key = "proj_routine_add_btn") {
        PrimaryButton(
            text = stringResource(R.string.routine_add_cta),
            leadingIcon = Icons.Rounded.Add,
            onClick = actions.onOpenCreate,
            containerColor = FarmTheme.projectAccent(project.type).accentStrong,
            modifier = Modifier.fillMaxWidth()
        )
    }

    item(key = "proj_routine_filters") {
        RoutinesFilterPillStrip(
            state = state,
            onOpenSectorPicker = {},
            onOpenCategoryPicker = actions.onOpenCategoryPicker,
            onToggleDueOnly = actions.onToggleDueOnly,
            onClearFilters = actions.onClearFilters,
            showSectorFilter = false
        )
    }

    if (!state.isLoading && state.dueRoutines.isEmpty() && state.upcomingRoutines.isEmpty()) {
        item(key = "proj_routine_empty") {
            EmptyState(
                title = stringResource(R.string.routine_empty_title),
                message = stringResource(R.string.project_routines_empty_message),
                ctaText = stringResource(R.string.routine_add_cta),
                onCtaClick = actions.onOpenCreate
            )
        }
    }

    if (state.dueRoutines.isNotEmpty()) {
        item(key = "proj_routine_due_heading") {
            Text(
                text = stringResource(R.string.routine_due_now_heading),
                style = FarmTheme.typography.sectionTitle,
                color = FarmTheme.colors.warn,
                modifier = Modifier.semantics { heading() }
            )
        }
        items(state.dueRoutines, key = { "proj_due_${it.id}" }) { routine ->
            CareRoutineCard(
                routine = routine,
                projectName = project.name,
                isDue = true,
                cfg = cfg,
                onMarkDone = { actions.onMarkDone(routine) },
                onSnooze = { actions.onOpenSnooze(routine) },
                onOpenActions = { actions.onOpenRowActions(routine) },
                onToggleActive = { active -> actions.onToggleActive(routine.id, active) }
            )
        }
    }

    if (state.upcomingRoutines.isNotEmpty()) {
        item(key = "proj_routine_upcoming_heading") {
            Text(
                text = stringResource(R.string.routine_upcoming_heading),
                style = FarmTheme.typography.sectionTitle,
                color = FarmTheme.colors.ink,
                modifier = Modifier.semantics { heading() }
            )
        }
        items(state.upcomingRoutines, key = { "proj_up_${it.id}" }) { routine ->
            CareRoutineCard(
                routine = routine,
                projectName = project.name,
                isDue = false,
                cfg = cfg,
                onMarkDone = { actions.onMarkDone(routine) },
                onSnooze = { actions.onOpenSnooze(routine) },
                onOpenActions = { actions.onOpenRowActions(routine) },
                onToggleActive = { active -> actions.onToggleActive(routine.id, active) }
            )
        }
    }
}
