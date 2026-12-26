package com.farmbook.app.domain.formulas

import com.farmbook.app.domain.model.InventoryCategory
import com.farmbook.app.domain.model.InventoryItem
import com.farmbook.app.domain.model.StockMovement
import com.farmbook.app.domain.model.StockReason
import java.time.LocalDate
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Test

class InventoryValuationFormulasTest {

    private val item = InventoryItem(
        id = "feed-1",
        farmId = "f1",
        name = "Dairy Concentrate",
        category = InventoryCategory.FEED,
        unit = "kg",
        minStock = 50.0,
        projectId = "p1"
    )

    @Test
    fun weightedAverageCostTracksSequentialPurchasesAndConsumption() {
        val today = LocalDate.of(2026, 6, 15)
        val movements = listOf(
            // Buy 100 kg @ 50.00 (5000 minor) = 500_000
            StockMovement("m1", "feed-1", "p1", 100.0, 5_000L, today.minusDays(5), StockReason.PURCHASE),
            // Use 40 kg -> consumed = 40 * 5000 = 200_000; 60 kg @ 5000 left (300_000)
            StockMovement(
                "m2",
                "feed-1",
                "p1",
                -40.0,
                5_000L,
                today.minusDays(3),
                StockReason.USAGE,
                linkedLogId = "d1"
            ),
            // Buy 100 kg @ 60.00 (6000 minor) = 600_000 -> total 160 kg, value = 900_000 -> avg = 5625/kg
            StockMovement("m3", "feed-1", "p1", 100.0, 6_000L, today.minusDays(1), StockReason.PURCHASE)
        )

        val snap = InventoryValuationFormulas.computeValuation(item, movements, today)

        assertEquals(160.0, snap.onHandQty, 0.001)
        assertEquals(5_625L, snap.avgUnitCostMinor)
        assertEquals(900_000L, snap.stockValueMinor)
        assertEquals(200_000L, snap.consumedCostTotalMinor)
        assertNotNull(snap.avgDailyUsageQty)
        // 40 kg used over 4-day span (today-3 .. today) = 10 kg/day -> 16 days left
        assertEquals(10.0, snap.avgDailyUsageQty!!, 0.01)
        assertEquals(16, snap.estimatedDaysLeft)
    }

    @Test
    fun linkedConsumptionCostSumsOnlyMatchingLogMovements() {
        val today = LocalDate.of(2026, 6, 15)
        val movements = listOf(
            StockMovement("m1", "feed-1", "p1", -25.0, 6_400L, today, StockReason.USAGE, linkedLogId = "daily-1"),
            StockMovement("m2", "feed-1", "p1", -30.0, 6_400L, today, StockReason.USAGE, linkedLogId = "daily-2"),
            StockMovement("m3", "feed-1", "p1", -10.0, 6_400L, today, StockReason.USAGE, linkedLogId = "other-batch"),
            StockMovement("m4", "feed-1", "p1", 100.0, 6_400L, today, StockReason.PURCHASE, linkedLogId = "daily-1")
        )

        val cost = InventoryValuationFormulas.linkedConsumptionCostMinor(setOf("daily-1", "daily-2"), movements)
        assertEquals(352_000L, cost) // (25 + 30) * 6400
    }
}
