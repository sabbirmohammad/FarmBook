package com.farmbook.app.domain.formulas

import com.farmbook.app.core.designsystem.theme.ProjectModuleType
import com.farmbook.app.domain.model.CareRoutine
import com.farmbook.app.domain.model.CareRoutineCategory
import com.farmbook.app.domain.model.RoutineIntervalUnit
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class CareRoutineEvaluatorTest {

    private val dhaka = ZoneId.of("Asia/Dhaka")

    @Test
    fun parseTimeSlotsAndCsvRoundTripSortCleanly() {
        val slots = CareRoutineEvaluator.parseTimeSlots(7, 0, "17:30, 13:00, 07:00, bad")
        assertEquals(listOf(7 to 0, 13 to 0, 17 to 30), slots)
        assertEquals("13:00,17:30", CareRoutineEvaluator.formatExtraTimesCsv(slots))
    }

    @Test
    fun dailyThreeSlotFeedingAdvancesWithinSameDayAndRollsToNextMorning() {
        val day = LocalDate.of(2026, 12, 22)
        val morning = day.atTime(7, 0).atZone(dhaka).toInstant().toEpochMilli()
        val noon = day.atTime(13, 0).atZone(dhaka).toInstant().toEpochMilli()
        val evening = day.atTime(17, 30).atZone(dhaka).toInstant().toEpochMilli()
        val nextMorning = day.plusDays(1).atTime(7, 0).atZone(dhaka).toInstant().toEpochMilli()

        val routine = CareRoutine(
            sector = ProjectModuleType.COW,
            category = CareRoutineCategory.FEEDING,
            title = "Daily cow feeding",
            startDate = day,
            intervalAmount = 1,
            intervalUnit = RoutineIntervalUnit.DAYS,
            reminderHour = 7,
            reminderMinute = 0,
            extraTimesCsv = "13:00,17:30",
            nextDueAtMillis = morning
        )

        val afterMorning = CareRoutineEvaluator.computeNextDueAfterCompletion(
            routine,
            morning + 5 * 60_000L,
            dhaka
        )
        assertEquals(noon, afterMorning)

        val afterNoon = CareRoutineEvaluator.computeNextDueAfterCompletion(
            routine.copy(nextDueAtMillis = afterMorning),
            noon + 5 * 60_000L,
            dhaka
        )
        assertEquals(evening, afterNoon)

        val afterEvening = CareRoutineEvaluator.computeNextDueAfterCompletion(
            routine.copy(nextDueAtMillis = afterNoon),
            evening + 10 * 60_000L,
            dhaka
        )
        assertEquals(nextMorning, afterEvening)
    }

    @Test
    fun sixMonthCowVaccineAndEveryEightHourVetMedicineAdvanceAccurately() {
        val start = LocalDate.of(2026, 12, 22)
        val initial = start.atTime(9, 0).atZone(dhaka).toInstant().toEpochMilli()
        val vaccine = CareRoutine(
            sector = ProjectModuleType.COW,
            category = CareRoutineCategory.VACCINE,
            title = "FMD Vaccine",
            doctorOrAdvisor = "Dr. Karim",
            startDate = start,
            intervalAmount = 6,
            intervalUnit = RoutineIntervalUnit.MONTHS,
            reminderHour = 9,
            reminderMinute = 0,
            nextDueAtMillis = initial
        )
        val nextVaccine = CareRoutineEvaluator.computeNextDueAfterCompletion(vaccine, initial + 600_000L, dhaka)
        val expected = start.plusMonths(6).atTime(9, 0).atZone(dhaka).toInstant().toEpochMilli()
        assertEquals(expected, nextVaccine)

        val med = vaccine.copy(
            category = CareRoutineCategory.VET_PRESCRIPTION,
            intervalAmount = 8,
            intervalUnit = RoutineIntervalUnit.HOURS
        )
        val doneAt = initial + 3_600_000L
        val nextMed = CareRoutineEvaluator.computeNextDueAfterCompletion(med, doneAt, dhaka)
        assertEquals(doneAt + 8 * 3_600_000L, nextMed)
    }

    @Test
    fun cropMedicineEveryTenDaysSchedulesFutureSlot() {
        val now = ZonedDateTime.of(2026, 12, 22, 10, 0, 0, 0, dhaka).toInstant().toEpochMilli()
        val futureDue = CareRoutineEvaluator.computeInitialDueAtMillis(
            startDate = LocalDate.of(2026, 12, 25),
            reminderHour = 7,
            reminderMinute = 30,
            extraTimesCsv = null,
            intervalAmount = 10,
            intervalUnit = RoutineIntervalUnit.DAYS,
            nowMillis = now,
            zoneId = dhaka
        )
        val zdt = Instant.ofEpochMilli(futureDue).atZone(dhaka)
        assertEquals(LocalDate.of(2026, 12, 25), zdt.toLocalDate())
        assertEquals(7, zdt.hour)
        assertEquals(30, zdt.minute)
        assertTrue(futureDue > now)
    }
}
