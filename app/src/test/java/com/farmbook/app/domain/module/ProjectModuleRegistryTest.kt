package com.farmbook.app.domain.module

import com.farmbook.app.core.designsystem.theme.ProjectModuleType
import com.farmbook.app.feature.cow.CowProjectModule
import com.farmbook.app.feature.crop.CropProjectModule
import com.farmbook.app.feature.fish.FishProjectModule
import com.farmbook.app.feature.poultry.PoultryProjectModule
import com.farmbook.app.feature.projects.ProjectHubTabMapping
import com.farmbook.app.feature.projects.computeHubTabBadges
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class ProjectModuleRegistryTest {

    @Test
    fun registryProvidesAllFourModulesWithTabsKpisAndQuickActions() {
        val registry = ProjectModuleRegistry(
            setOf(
                CowProjectModule(),
                PoultryProjectModule(),
                FishProjectModule(),
                CropProjectModule()
            )
        )
        assertEquals(4, registry.allModules().size)
        ProjectModuleType.entries.forEach { type ->
            val mod = registry.moduleFor(type)
            assertEquals(type, mod.type)
            assertEquals(5, mod.tabs.size)
            assertEquals(4, mod.kpis.size)
            assertEquals(4, mod.kpis.map { it.labelRes }.distinct().size)
            assertEquals(4, mod.kpis.map { it.key }.distinct().size)
            assertTrue(mod.quickActions.isNotEmpty())
        }
    }

    @Test
    fun legacySubTabKeysResolveToFiveTabHierarchyAndBadgesReflectAlerts() {
        assertEquals("daily" to "feed", ProjectHubTabMapping.resolveTarget(ProjectModuleType.COW, "feed"))
        assertEquals("routines" to "breeding", ProjectHubTabMapping.resolveTarget(ProjectModuleType.COW, "breeding"))
        assertEquals("money" to "insights", ProjectHubTabMapping.resolveTarget(ProjectModuleType.COW, "insights"))
        assertEquals("daily" to "water", ProjectHubTabMapping.resolveTarget(ProjectModuleType.FISH, "water"))
        assertEquals("routines" to "scouting", ProjectHubTabMapping.resolveTarget(ProjectModuleType.CROP, "scouting"))
        assertEquals("stock" to null, ProjectHubTabMapping.resolveTarget(ProjectModuleType.POULTRY, "stock"))

        val fishBadges = computeHubTabBadges(
            type = ProjectModuleType.FISH,
            cowOverdueCount = 0,
            fishWaterAlertCount = 2,
            dueRoutinesCount = 3,
            lowStockCount = 1
        )
        assertEquals(2, fishBadges["daily"]?.count)
        assertTrue(fishBadges["daily"]?.isCritical == true)
        assertEquals(3, fishBadges["routines"]?.count)
        assertFalse(fishBadges["routines"]?.isCritical == true)
        assertEquals(1, fishBadges["stock"]?.count)
    }
}
