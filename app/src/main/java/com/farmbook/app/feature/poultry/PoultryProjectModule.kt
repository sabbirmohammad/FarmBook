package com.farmbook.app.feature.poultry

import com.farmbook.app.R
import com.farmbook.app.core.designsystem.theme.ProjectModuleType
import com.farmbook.app.domain.module.DashboardWidget
import com.farmbook.app.domain.module.KpiDefinition
import com.farmbook.app.domain.module.ProjectModule
import com.farmbook.app.domain.module.ProjectTab
import com.farmbook.app.domain.module.QuickAction
import com.farmbook.app.domain.module.ReminderRule
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class PoultryProjectModule @Inject constructor() : ProjectModule {
    override val type: ProjectModuleType = ProjectModuleType.POULTRY
    override val unitLabel: Int = R.string.unit_batch

    override val tabs: List<ProjectTab> = listOf(
        ProjectTab("batches", R.string.project_tab_batches),
        ProjectTab("daily_log", R.string.project_tab_daily_log),
        ProjectTab("weights", R.string.project_tab_weights),
        ProjectTab("eggs", R.string.project_tab_eggs),
        ProjectTab("health", R.string.project_tab_health),
        ProjectTab("stock", R.string.project_tab_stock),
        ProjectTab("routines", R.string.project_tab_routines),
        ProjectTab("money", R.string.project_tab_money),
        ProjectTab("insights", R.string.project_tab_insights)
    )

    override val quickActions: List<QuickAction> = listOf(
        QuickAction("poultry_daily", R.string.qa_daily_poultry, ProjectModuleType.POULTRY),
        QuickAction("poultry_weigh", R.string.qa_sample_weigh, ProjectModuleType.POULTRY),
        QuickAction("poultry_eggs", R.string.qa_log_eggs, ProjectModuleType.POULTRY)
    )

    override val dashboardWidgets: List<DashboardWidget> = listOf(
        DashboardWidget("poultry_batch", R.string.widget_poultry_flock)
    )

    override val kpis: List<KpiDefinition> = listOf(
        KpiDefinition("live_birds", R.string.unit_batch),
        KpiDefinition("livability", R.string.project_tab_batches),
        KpiDefinition("fcr", R.string.project_tab_weights),
        KpiDefinition("profit", R.string.today_net_profit_label)
    )

    override val reminderRules: List<ReminderRule> = listOf(
        ReminderRule("poultry_daily_log", 1),
        ReminderRule("poultry_sample_weigh", 7)
    )
}
