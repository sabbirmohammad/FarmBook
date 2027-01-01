package com.farmbook.app.feature.projects

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import com.farmbook.app.R
import com.farmbook.app.core.designsystem.component.FilterActionPill
import com.farmbook.app.core.designsystem.theme.FarmTheme
import com.farmbook.app.core.designsystem.theme.ProjectModuleType

data class HubSubTab(val key: String, @StringRes val labelRes: Int)

data class HubTabBadge(val count: Int, val isCritical: Boolean = false)

object ProjectHubTabMapping {

    fun subTabsFor(type: ProjectModuleType, parentTabKey: String): List<HubSubTab> = when (parentTabKey) {
        "daily" -> dailySubTabs(type)

        "routines" -> careSubTabs(type)

        "money" -> listOf(
            HubSubTab("money", R.string.project_tab_money),
            HubSubTab("insights", R.string.project_tab_insights)
        )

        else -> emptyList()
    }

    private fun dailySubTabs(type: ProjectModuleType): List<HubSubTab> = when (type) {
        ProjectModuleType.COW -> listOf(
            HubSubTab("milk", R.string.project_tab_milk),
            HubSubTab("feed", R.string.project_tab_feed)
        )

        ProjectModuleType.POULTRY -> listOf(
            HubSubTab("daily_log", R.string.project_tab_daily_log),
            HubSubTab("weights", R.string.project_tab_weights),
            HubSubTab("eggs", R.string.project_tab_eggs)
        )

        ProjectModuleType.FISH -> listOf(
            HubSubTab("water", R.string.project_tab_water),
            HubSubTab("growth", R.string.project_tab_growth),
            HubSubTab("feeding", R.string.project_tab_feeding),
            HubSubTab("events", R.string.project_tab_events)
        )

        ProjectModuleType.CROP -> listOf(
            HubSubTab("activities", R.string.project_tab_activities),
            HubSubTab("harvest", R.string.project_tab_harvest)
        )
    }

    private fun careSubTabs(type: ProjectModuleType): List<HubSubTab> = when (type) {
        ProjectModuleType.COW -> listOf(
            HubSubTab("routines", R.string.project_tab_routines),
            HubSubTab("health", R.string.project_tab_health),
            HubSubTab("breeding", R.string.project_tab_breeding)
        )

        ProjectModuleType.POULTRY -> listOf(
            HubSubTab("routines", R.string.project_tab_routines),
            HubSubTab("health", R.string.project_tab_health)
        )

        ProjectModuleType.FISH -> listOf(
            HubSubTab("routines", R.string.project_tab_routines)
        )

        ProjectModuleType.CROP -> listOf(
            HubSubTab("routines", R.string.project_tab_routines),
            HubSubTab("scouting", R.string.project_tab_scouting),
            HubSubTab("weather_soil", R.string.project_tab_weather_soil)
        )
    }

    fun resolveTarget(type: ProjectModuleType, requestedKey: String): Pair<String, String?> = when (requestedKey) {
        "milk", "feed", "daily_log", "weights", "eggs",
        "water", "growth", "feeding", "events",
        "activities", "harvest" -> "daily" to requestedKey

        "health", "breeding", "scouting", "weather_soil" -> "routines" to requestedKey

        "insights" -> "money" to "insights"

        "routines" -> "routines" to "routines"

        "money" -> "money" to "money"

        "daily" -> "daily" to dailySubTabs(type).firstOrNull()?.key

        else -> requestedKey to null
    }
}

internal fun computeHubTabBadges(
    type: ProjectModuleType,
    cowOverdueCount: Int,
    fishWaterAlertCount: Int,
    dueRoutinesCount: Int,
    lowStockCount: Int
): Map<String, HubTabBadge> = buildMap {
    if (type == ProjectModuleType.COW && cowOverdueCount > 0) {
        put("herd", HubTabBadge(count = cowOverdueCount, isCritical = false))
    }
    if (type == ProjectModuleType.FISH && fishWaterAlertCount > 0) {
        put("daily", HubTabBadge(count = fishWaterAlertCount, isCritical = true))
    }
    if (dueRoutinesCount > 0) {
        put("routines", HubTabBadge(count = dueRoutinesCount, isCritical = false))
    }
    if (lowStockCount > 0) {
        put("stock", HubTabBadge(count = lowStockCount, isCritical = false))
    }
}

@Composable
internal fun HubSubTabPillBar(
    subTabs: List<HubSubTab>,
    selectedKey: String,
    accentColor: Color,
    onSelectSubTab: (String) -> Unit
) {
    if (subTabs.size <= 1) return
    LazyRow(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("hub_subtab_pills"),
        horizontalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs)
    ) {
        items(subTabs, key = { it.key }) { subTab ->
            FilterActionPill(
                label = stringResource(subTab.labelRes),
                active = subTab.key == selectedKey,
                accentColor = accentColor,
                onClick = { onSelectSubTab(subTab.key) }
            )
        }
    }
}
