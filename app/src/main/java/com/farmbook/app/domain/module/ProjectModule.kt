package com.farmbook.app.domain.module

import androidx.annotation.StringRes
import androidx.navigation.NavGraphBuilder
import com.farmbook.app.core.designsystem.theme.ProjectModuleType
import com.farmbook.app.domain.model.ProjectPnL

/**
 * Action shown in the context-aware Quick Add sheet or project hub FAB.
 */
data class QuickAction(val id: String, @StringRes val labelRes: Int, val type: ProjectModuleType?)

/**
 * Definition of one KPI tile displayed in a project hub header.
 */
data class KpiDefinition(val key: String, @StringRes val labelRes: Int)

/**
 * Tab slot inside a project hub.
 */
data class ProjectTab(val key: String, @StringRes val labelRes: Int)

/**
 * Automatic reminder template attached to a project module.
 */
data class ReminderRule(val key: String, val defaultIntervalDays: Int)

/**
 * Dashboard widget metadata contributed by a project module.
 */
data class DashboardWidget(val key: String, @StringRes val titleRes: Int)

/**
 * Contract each farm project module (Cow, Poultry, Fish, Crop) implements per architecture section 3.
 */
interface ProjectModule {
    val type: ProjectModuleType

    @get:StringRes
    val unitLabel: Int

    val tabs: List<ProjectTab>
    val quickActions: List<QuickAction>
    val dashboardWidgets: List<DashboardWidget>
    val kpis: List<KpiDefinition>
    val reminderRules: List<ReminderRule>

    fun navGraph(builder: NavGraphBuilder) {}

    fun defaultKpiValues(pnl: ProjectPnL?): Map<String, String> = emptyMap()
}
