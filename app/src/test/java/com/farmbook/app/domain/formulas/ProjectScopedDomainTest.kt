package com.farmbook.app.domain.formulas

import com.farmbook.app.core.common.format.FormatConfig
import com.farmbook.app.core.designsystem.theme.ProjectModuleType
import com.farmbook.app.domain.model.InventoryBalance
import com.farmbook.app.domain.model.InventoryCategory
import com.farmbook.app.domain.model.InventoryItem
import com.farmbook.app.domain.model.PoultryBatchType
import com.farmbook.app.domain.model.Project
import com.farmbook.app.domain.model.StandardCurve
import com.farmbook.app.domain.model.TargetCurve
import com.farmbook.app.feature.cow.defaultCowTargetCurves
import java.time.LocalDate
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class ProjectScopedDomainTest {

    @Test
    fun cowTargetCurvesMergePreservesAllDefaultMilestonesWhenOnePointEdited() {
        val edited = TargetCurve(
            id = "cow-curve-p1-dairy-12",
            projectId = "p1",
            breedOrMode = "DAIRY",
            ageMonths = 12,
            targetKg = 285.0
        )

        val merged = defaultCowTargetCurves(listOf(edited), projectId = "p1")

        // 7 default DAIRY milestones + 5 default BEEF milestones = 12 checkpoints
        assertEquals(12, merged.size)
        val dairy12 = merged.first { it.breedOrMode == "DAIRY" && it.ageMonths == 12 }
        assertEquals(285.0, dairy12.targetKg, 0.001)
        assertTrue(merged.any { it.breedOrMode == "BEEF" && it.ageMonths == 24 && it.targetKg == 490.0 })
    }

    @Test
    fun lowStockReminderCarriesOwningProjectIdForDirectHubNavigation() {
        val today = LocalDate.of(2026, 6, 15)
        val fishProject = Project(
            id = "proj-fish-1",
            farmId = "f1",
            type = ProjectModuleType.FISH,
            name = "North Pond",
            startDate = today
        )
        val notices = ReminderEvaluator.evaluateReminders(
            input = ReminderSnapshotInput(
                today = today,
                weighIntervalDays = 14,
                projects = listOf(fishProject),
                lowStockItems = listOf(
                    InventoryBalance(
                        item = InventoryItem(
                            id = "inv-fish-1",
                            farmId = "f1",
                            name = "Floating Pelleted Feed",
                            category = InventoryCategory.FEED,
                            unit = "kg",
                            minStock = 40.0,
                            projectId = "proj-fish-1"
                        ),
                        onHandQty = 12.0,
                        isLowStock = true
                    )
                )
            ),
            formatConfig = FormatConfig(),
            labels = ReminderLabels()
        )

        val lowStockNotice = notices.first { it.key == "low_stock_inv-fish-1" }
        assertEquals(ReminderTarget.INVENTORY, lowStockNotice.target)
        assertEquals("proj-fish-1", lowStockNotice.projectId)
    }

    @Test
    fun standardCurveSupportsProjectScopingWithoutBreakingDefaults() {
        val defaults = PoultryFormulas.defaultStandardCurves()
        assertTrue(defaults.all { it.projectId == null })

        val projectOverride = StandardCurve(
            id = "std-poultry1-cobb-500-broiler-35",
            strain = "Cobb 500",
            birdType = PoultryBatchType.BROILER,
            dayOrWeek = 35,
            targetWeightG = 2450.0,
            targetMortalityPct = 3.2,
            targetFcr = 1.54,
            projectId = "poultry1"
        )
        assertEquals("poultry1", projectOverride.projectId)
        assertEquals(2450.0, projectOverride.targetWeightG, 0.001)
    }
}
