package com.farmbook.app.feature.cow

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
class CowProjectModule @Inject constructor() : ProjectModule {
    override val type: ProjectModuleType = ProjectModuleType.COW
    override val unitLabel: Int = R.string.unit_animal

    override val tabs: List<ProjectTab> = listOf(
        ProjectTab("herd", R.string.project_tab_herd),
        ProjectTab("milk", R.string.project_tab_milk),
        ProjectTab("breeding", R.string.project_tab_breeding),
        ProjectTab("health", R.string.project_tab_health),
        ProjectTab("feed", R.string.project_tab_feed),
        ProjectTab("stock", R.string.project_tab_stock),
        ProjectTab("routines", R.string.project_tab_routines),
        ProjectTab("money", R.string.project_tab_money),
        ProjectTab("insights", R.string.project_tab_insights)
    )

    override val quickActions: List<QuickAction> = listOf(
        QuickAction("cow_weight", R.string.qa_record_weight, ProjectModuleType.COW),
        QuickAction("cow_milk", R.string.qa_log_milk, ProjectModuleType.COW),
        QuickAction("cow_add", R.string.qa_add_animal, ProjectModuleType.COW)
    )

    override val dashboardWidgets: List<DashboardWidget> = listOf(
        DashboardWidget("cow_herd_snapshot", R.string.widget_cow_herd)
    )

    override val kpis: List<KpiDefinition> = listOf(
        KpiDefinition("animals", R.string.unit_animal),
        KpiDefinition("milk_today", R.string.project_tab_milk),
        KpiDefinition("avg_adg", R.string.project_tab_growth),
        KpiDefinition("profit", R.string.today_net_profit_label)
    )

    override val reminderRules: List<ReminderRule> = listOf(
        ReminderRule("cow_weighing", 14),
        ReminderRule("cow_vaccine", 90)
    )
}
