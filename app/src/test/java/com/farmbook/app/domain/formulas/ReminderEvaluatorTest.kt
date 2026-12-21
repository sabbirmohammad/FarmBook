package com.farmbook.app.domain.formulas

import com.farmbook.app.core.designsystem.theme.ProjectModuleType
import com.farmbook.app.domain.model.Animal
import com.farmbook.app.domain.model.AnimalMode
import com.farmbook.app.domain.model.Batch
import com.farmbook.app.domain.model.BreedingEvent
import com.farmbook.app.domain.model.BreedingEventType
import com.farmbook.app.domain.model.CareRoutine
import com.farmbook.app.domain.model.CareRoutineCategory
import com.farmbook.app.domain.model.CropActivity
import com.farmbook.app.domain.model.CropActivityType
import com.farmbook.app.domain.model.InventoryBalance
import com.farmbook.app.domain.model.InventoryCategory
import com.farmbook.app.domain.model.InventoryItem
import com.farmbook.app.domain.model.Pond
import com.farmbook.app.domain.model.PoultryBatchType
import com.farmbook.app.domain.model.Project
import com.farmbook.app.domain.model.RoutineIntervalUnit
import com.farmbook.app.domain.model.WaterQuality
import java.time.LocalDate
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class ReminderEvaluatorTest {

    private val today = LocalDate.of(2026, 6, 1)

    @Test
    fun `evaluateReminders produces overdue weighing, calving, water alert, PHI and low stock notices`() {
        val projCow = Project(
            id = "p1",
            farmId = "f1",
            type = ProjectModuleType.COW,
            name = "Dairy",
            startDate = today
        )
        val projPoultry = Project(
            id = "p2",
            farmId = "f1",
            type = ProjectModuleType.POULTRY,
            name = "Broilers",
            startDate = today
        )
        val projFish = Project(
            id = "p3",
            farmId = "f1",
            type = ProjectModuleType.FISH,
            name = "North Pond",
            startDate = today
        )

        val notices = ReminderEvaluator.evaluateReminders(
            ReminderSnapshotInput(
                today = today,
                weighIntervalDays = 14,
                projects = listOf(projCow, projPoultry, projFish),
                lowStockItems = listOf(
                    InventoryBalance(
                        item = InventoryItem(
                            id = "i1",
                            farmId = "f1",
                            name = "Silage",
                            category = InventoryCategory.FEED,
                            unit = "kg",
                            minStock = 20.0
                        ),
                        onHandQty = 5.0,
                        isLowStock = true
                    )
                ),
                cowAnimals = listOf(
                    Animal(id = "a1", projectId = "p1", tag = "C-1", breed = "Holstein", mode = AnimalMode.DAIRY)
                ),
                cowBreeding = listOf(
                    BreedingEvent(
                        animalId = "a1",
                        date = today.minusDays(278),
                        type = BreedingEventType.AI,
                        expectedCalvingDate = today.plusDays(5)
                    )
                ),
                poultryBatches = listOf(
                    Batch(
                        id = "b1",
                        projectId = "p2",
                        batchCode = "BR-01",
                        batchType = PoultryBatchType.BROILER,
                        strain = "Cobb 500",
                        placementDate = today.minusDays(36),
                        initialCount = 200,
                        chickCostMinor = 10_000L
                    )
                ),
                fishPonds = listOf(Pond(id = "pond1", projectId = "p3", name = "Pond-A", areaSqm = 1000.0)),
                fishWaters = listOf(WaterQuality(pondId = "pond1", doMgL = 2.8, ph = 7.4)),
                cropActivities = listOf(
                    CropActivity(
                        cycleId = "c1",
                        date = today.minusDays(13),
                        type = CropActivityType.PESTICIDE,
                        product = "NeemSpray",
                        phiDays = 14
                    )
                )
            )
        )
        assertTrue(notices.any { it.key == "weigh_overdue_p1" })
        assertTrue(notices.any { it.key.startsWith("calving_") })
        assertTrue(notices.any { it.key == "batch_ready_b1" })
        assertTrue(notices.any { it.key == "water_alert_pond1" })
        assertTrue(notices.any { it.key.startsWith("phi_ends_") })
        assertTrue(notices.any { it.key == "low_stock_i1" })
    }

    @Test
    fun `evaluateReminders emits routine alerts for active due cow and crop routines`() {
        val nowMillis = 1_780_000_000_000L
        val cowProj = Project(
            id = "p-cow",
            farmId = "f1",
            type = ProjectModuleType.COW,
            name = "Dairy Barn",
            startDate = today
        )
        val cropProj = Project(
            id = "p-crop",
            farmId = "f1",
            type = ProjectModuleType.CROP,
            name = "Boro Field",
            startDate = today
        )
        val dueVaccine = CareRoutine(
            id = "r1",
            projectId = "p-cow",
            sector = ProjectModuleType.COW,
            category = CareRoutineCategory.VACCINE,
            title = "FMD Vaccine",
            doseOrQty = "2 ml",
            intervalAmount = 6,
            intervalUnit = RoutineIntervalUnit.MONTHS,
            nextDueAtMillis = nowMillis - 60_000L,
            active = true
        )
        val futureSpray = CareRoutine(
            id = "r2",
            projectId = "p-crop",
            sector = ProjectModuleType.CROP,
            category = CareRoutineCategory.CROP_MEDICINE,
            title = "Blast Spray",
            intervalAmount = 10,
            intervalUnit = RoutineIntervalUnit.DAYS,
            nextDueAtMillis = nowMillis + 86_400_000L,
            active = true
        )

        val notices = ReminderEvaluator.evaluateReminders(
            ReminderSnapshotInput(
                today = today,
                weighIntervalDays = 14,
                projects = listOf(cowProj, cropProj),
                careRoutines = listOf(dueVaccine, futureSpray),
                nowMillis = nowMillis
            )
        )

        val routineNotice = notices.firstOrNull { it.key == "care_routine_r1" }
        assertTrue(routineNotice != null)
        assertEquals(ReminderTarget.ROUTINES, routineNotice?.target)
        assertEquals("p-cow", routineNotice?.projectId)
        assertTrue(notices.none { it.key == "care_routine_r2" })
    }
}
