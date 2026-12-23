package com.farmbook.app.feature.fish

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
class FishProjectModule @Inject constructor() : ProjectModule {
    override val type: ProjectModuleType = ProjectModuleType.FISH
    override val unitLabel: Int = R.string.unit_pond

    override val tabs: List<ProjectTab> = listOf(
        ProjectTab("ponds", R.string.project_tab_ponds),
        ProjectTab("water", R.string.project_tab_water),
        ProjectTab("growth", R.string.project_tab_growth),
        ProjectTab("feeding", R.string.project_tab_feeding),
        ProjectTab("events", R.string.project_tab_events),
        ProjectTab("stock", R.string.project_tab_stock),
        ProjectTab("routines", R.string.project_tab_routines),
        ProjectTab("money", R.string.project_tab_money),
        ProjectTab("insights", R.string.project_tab_insights)
    )

    override val quickActions: List<QuickAction> = listOf(
        QuickAction("fish_water", R.string.qa_water_test, ProjectModuleType.FISH),
        QuickAction("fish_sample", R.string.qa_fish_sampling, ProjectModuleType.FISH),
        QuickAction("fish_feed", R.string.qa_fish_feed, ProjectModuleType.FISH)
    )

    override val dashboardWidgets: List<DashboardWidget> = listOf(
        DashboardWidget("fish_vitals", R.string.widget_fish_vitals)
    )

    override val kpis: List<KpiDefinition> = listOf(
        KpiDefinition("ponds", R.string.unit_pond),
        KpiDefinition("biomass", R.string.project_tab_growth),
        KpiDefinition("survival", R.string.project_tab_ponds),
        KpiDefinition("profit", R.string.today_net_profit_label)
    )

    override val reminderRules: List<ReminderRule> = listOf(
        ReminderRule("fish_water_test", 3),
        ReminderRule("fish_sampling", 15)
    )
}
