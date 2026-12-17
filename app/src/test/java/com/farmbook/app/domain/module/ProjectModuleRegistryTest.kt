package com.farmbook.app.domain.module

import com.farmbook.app.core.designsystem.theme.ProjectModuleType
import com.farmbook.app.feature.cow.CowProjectModule
import com.farmbook.app.feature.crop.CropProjectModule
import com.farmbook.app.feature.fish.FishProjectModule
import com.farmbook.app.feature.poultry.PoultryProjectModule
import org.junit.jupiter.api.Assertions.assertEquals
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
            assertTrue(mod.tabs.isNotEmpty())
            assertEquals(4, mod.kpis.size)
            assertTrue(mod.quickActions.isNotEmpty())
        }
    }
}
