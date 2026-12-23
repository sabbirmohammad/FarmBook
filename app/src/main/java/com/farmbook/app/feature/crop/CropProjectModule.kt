package com.farmbook.app.feature.crop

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
class CropProjectModule @Inject constructor() : ProjectModule {
    override val type: ProjectModuleType = ProjectModuleType.CROP
    override val unitLabel: Int = R.string.unit_plot

    override val tabs: List<ProjectTab> = listOf(
        ProjectTab("plots", R.string.project_tab_plots),
        ProjectTab("activities", R.string.project_tab_activities),
        ProjectTab("scouting", R.string.project_tab_scouting),
        ProjectTab("weather_soil", R.string.project_tab_weather_soil),
        ProjectTab("harvest", R.string.project_tab_harvest),
        ProjectTab("stock", R.string.project_tab_stock),
        ProjectTab("routines", R.string.project_tab_routines),
        ProjectTab("money", R.string.project_tab_money),
        ProjectTab("insights", R.string.project_tab_insights)
    )

    override val quickActions: List<QuickAction> = listOf(
        QuickAction("crop_activity", R.string.qa_crop_activity, ProjectModuleType.CROP),
        QuickAction("crop_scout", R.string.qa_crop_scouting, ProjectModuleType.CROP)
    )

    override val dashboardWidgets: List<DashboardWidget> = listOf(
        DashboardWidget("crop_stages", R.string.widget_crop_stages)
    )

    override val kpis: List<KpiDefinition> = listOf(
        KpiDefinition("plots", R.string.unit_plot),
        KpiDefinition("area", R.string.onboarding_area_unit_label),
        KpiDefinition("cost", R.string.today_cost_label),
        KpiDefinition("margin", R.string.today_net_profit_label)
    )

    override val reminderRules: List<ReminderRule> = listOf(
        ReminderRule("crop_scouting", 7),
        ReminderRule("crop_irrigation", 5)
    )
}
