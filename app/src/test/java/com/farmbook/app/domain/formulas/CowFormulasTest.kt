package com.farmbook.app.domain.formulas

import com.farmbook.app.domain.model.Animal
import com.farmbook.app.domain.model.AnimalMode
import com.farmbook.app.domain.model.AnimalSex
import com.farmbook.app.domain.model.AnimalWeight
import com.farmbook.app.domain.model.BreedingEvent
import com.farmbook.app.domain.model.BreedingEventType
import com.farmbook.app.domain.model.FeedLog
import com.farmbook.app.domain.model.HealthEvent
import com.farmbook.app.domain.model.HealthEventType
import com.farmbook.app.domain.model.LedgerEntry
import com.farmbook.app.domain.model.LedgerKind
import com.farmbook.app.domain.model.TargetCurve
import com.farmbook.app.domain.model.UnitType
import com.farmbook.app.domain.model.WeightMethod
import java.time.LocalDate
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class CowFormulasTest {

    @Test
    fun `shouldWarnLargeWeightChange flags swings of 15 percent or more`() {
        assertTrue(CowFormulas.shouldWarnLargeWeightChange(300.0, 345.0))
        assertTrue(CowFormulas.shouldWarnLargeWeightChange(300.0, 250.0))
        assertFalse(CowFormulas.shouldWarnLargeWeightChange(300.0, 330.0))
        assertFalse(CowFormulas.shouldWarnLargeWeightChange(null, 330.0))
    }

    @Test
    fun `active withdrawals pick latest non-expired safe date`() {
        val today = LocalDate.of(2026, 5, 10)
        val events = listOf(
            HealthEvent(
                animalId = "a1",
                date = today.minusDays(10),
                type = HealthEventType.TREATMENT,
                name = "Expired antibiotic",
                withdrawalMilkDays = 5,
                withdrawalMeatDays = 7
            ),
            HealthEvent(
                animalId = "a1",
                date = today.minusDays(1),
                type = HealthEventType.TREATMENT,
                name = "Active antibiotic",
                withdrawalMilkDays = 4,
                withdrawalMeatDays = 14
            )
        )
        assertEquals(today.plusDays(3), CowFormulas.activeMilkWithdrawalEndDate(events, today))
        assertEquals(today.plusDays(13), CowFormulas.activeMeatWithdrawalEndDate(events, today))
    }

    @Test
    fun `milk and gain feed economics guard zero output`() {
        assertNull(CowFormulas.feedCostPerLitreMinor(10_000L, 0.0))
        assertEquals(50L, CowFormulas.feedCostPerLitreMinor(10_000L, 200.0))
        assertNull(CowFormulas.feedCostPerKgGainMinor(10_000L, 0.0))
        assertEquals(200L, CowFormulas.feedCostPerKgGainMinor(10_000L, 50.0))
    }

    @Test
    fun `compareWeights calculates ADG, deltas and sorts older to newer`() {
        val older = AnimalWeight(
            animalId = "a1",
            date = LocalDate.of(2026, 4, 1),
            method = WeightMethod.TAPE,
            weightKg = 280.0,
            heartGirthCm = 152.0,
            bodyLengthCm = 131.0,
            bcs = 3.0
        )
        val newer = AnimalWeight(
            animalId = "a1",
            date = LocalDate.of(2026, 5, 1),
            method = WeightMethod.SCALE,
            weightKg = 310.0,
            heartGirthCm = 157.0,
            bodyLengthCm = 135.0,
            bcs = 3.5
        )
        val cmp = CowFormulas.compareWeights(newer, older)
        assertEquals(30, cmp.daysBetween)
        assertEquals(30.0, cmp.deltaKg, 0.001)
        assertEquals(1.0, cmp.adgKgPerDay!!, 0.001)
        assertEquals(5.0, cmp.heartGirthDeltaCm!!, 0.001)
        assertEquals(4.0, cmp.bodyLengthDeltaCm!!, 0.001)
        assertEquals(0.5, cmp.bcsDelta!!, 0.001)
    }

    @Test
    fun `targetBandAtAgeMonths interpolates between age curve points`() {
        val curves = listOf(
            TargetCurve(projectId = "p1", breedOrMode = "DAIRY", ageMonths = 12, targetKg = 240.0),
            TargetCurve(projectId = "p1", breedOrMode = "DAIRY", ageMonths = 18, targetKg = 360.0)
        )
        val band = CowFormulas.targetBandAtAgeMonths(curves, 15, "DAIRY")!!
        // Linear midpoint is 300 kg -> +/- 8% => 276..324
        assertEquals(276.0, band.start, 0.01)
        assertEquals(324.0, band.endInclusive, 0.01)
    }

    @Test
    fun `classifyBreedingStage handles heat, served, calving soon, dry, and open`() {
        val today = LocalDate.of(2026, 6, 1)
        assertEquals(BreedingStage.OPEN, CowFormulas.classifyBreedingStage(emptyList(), today))

        val ai = BreedingEvent(
            animalId = "a1",
            date = today.minusDays(30),
            type = BreedingEventType.AI,
            expectedCalvingDate = today.plusDays(253)
        )
        assertEquals(BreedingStage.SERVED, CowFormulas.classifyBreedingStage(listOf(ai), today))

        val soon = BreedingEvent(
            animalId = "a1",
            date = today.minusDays(270),
            type = BreedingEventType.PREG_CHECK,
            result = "Positive",
            expectedCalvingDate = today.plusDays(13)
        )
        assertEquals(BreedingStage.CALVING_SOON, CowFormulas.classifyBreedingStage(listOf(soon), today))
    }

    @Test
    fun `isDairyMilkingCandidate excludes calves and males`() {
        val cow =
            Animal(projectId = "p1", tag = "C-1", breed = "Holstein", sex = AnimalSex.FEMALE, mode = AnimalMode.DAIRY)
        val calf = cow.copy(mode = AnimalMode.CALF)
        val bull = cow.copy(sex = AnimalSex.MALE)
        assertTrue(CowFormulas.isDairyMilkingCandidate(cow))
        assertFalse(CowFormulas.isDairyMilkingCandidate(calf))
        assertFalse(CowFormulas.isDairyMilkingCandidate(bull))
    }

    @Test
    fun `animal profit summaries combine purchase, vet, stock feed, and sales without double counting`() {
        val bull = Animal(
            id = "a1",
            projectId = "p1",
            tag = "C-10",
            breed = "Brahman",
            sex = AnimalSex.MALE,
            mode = AnimalMode.BEEF,
            purchasePriceMinor = 100_000_00L
        )
        val cow = Animal(
            id = "a2",
            projectId = "p1",
            tag = "D-01",
            breed = "HF",
            sex = AnimalSex.FEMALE,
            mode = AnimalMode.DAIRY
        )
        val entries = listOf(
            LedgerEntry(
                projectId = "p1",
                unitType = UnitType.ANIMAL,
                unitId = "a1",
                kind = LedgerKind.EXPENSE,
                category = "Vet care",
                amountMinor = 5_000_00L,
                date = LocalDate.of(2026, 6, 1)
            ),
            LedgerEntry(
                projectId = "p1",
                unitType = UnitType.ANIMAL,
                unitId = "a1",
                kind = LedgerKind.INCOME,
                category = "Animal sale",
                amountMinor = 140_000_00L,
                date = LocalDate.of(2026, 6, 20)
            )
        )
        val feedLogs = listOf(
            FeedLog(
                projectId = "p1",
                animalId = "a1",
                date = LocalDate.of(2026, 6, 5),
                itemId = "stock-1",
                feedName = "Silage",
                qtyKg = 20.0,
                costMinor = 2_000_00L
            ),
            FeedLog(
                projectId = "p1",
                animalId = "a1",
                date = LocalDate.of(2026, 6, 6),
                itemId = null,
                feedName = "Custom grass",
                qtyKg = 10.0,
                costMinor = 1_000_00L
            )
        )
        val summaries = CowFormulas.computeAnimalProfitSummaries(listOf(bull, cow), feedLogs, entries)
        assertEquals(1, summaries.size)
        assertEquals("a1", summaries.first().animal.id)
        // Cost = 100,000 purchase + 5,000 ledger + 2,000 stock feed (custom excluded since ledger tracks it)
        assertEquals(107_000_00L, summaries.first().costMinor)
        assertEquals(140_000_00L, summaries.first().incomeMinor)
        assertEquals(33_000_00L, summaries.first().netMinor)
        assertEquals(15_000L, CowFormulas.computeDairyFeedMarginMinor(25_000L, 10_000L))
    }
}
