package com.farmbook.app.domain.formulas

import com.farmbook.app.domain.model.CareRoutine
import com.farmbook.app.domain.model.RoutineIntervalUnit
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime

/**
 * Pure schedule, multi-slot time-of-day, and recurring next-due calculations for vaccines,
 * doctor-suggested medicines, feeding routines, and agricultural medicine sprays.
 */
object CareRoutineEvaluator {

    fun parseTimeSlots(primaryHour: Int, primaryMinute: Int, extraTimesCsv: String?): List<Pair<Int, Int>> {
        val raw = mutableListOf(primaryHour.coerceIn(0, 23) to primaryMinute.coerceIn(0, 59))
        extraTimesCsv
            ?.split(',')
            ?.map { it.trim() }
            ?.filter { it.isNotEmpty() }
            ?.forEach { token ->
                parseHourMinuteToken(token)?.let { raw.add(it) }
            }
        return raw.distinct().sortedWith(compareBy<Pair<Int, Int>> { it.first }.thenBy { it.second })
    }

    fun formatExtraTimesCsv(slots: List<Pair<Int, Int>>): String? {
        val sorted = slots.distinct().sortedWith(compareBy<Pair<Int, Int>> { it.first }.thenBy { it.second })
        if (sorted.size <= 1) return null
        return sorted.drop(1).joinToString(",") { (h, m) ->
            "${h.toString().padStart(2, '0')}:${m.toString().padStart(2, '0')}"
        }
    }

    fun computeInitialDueAtMillis(
        startDate: LocalDate,
        reminderHour: Int,
        reminderMinute: Int,
        extraTimesCsv: String?,
        intervalAmount: Int,
        intervalUnit: RoutineIntervalUnit,
        nowMillis: Long,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): Long {
        val slots = parseTimeSlots(reminderHour, reminderMinute, extraTimesCsv)
        val safeAmount = intervalAmount.coerceAtLeast(1)
        val nowZdt = Instant.ofEpochMilli(nowMillis).atZone(zoneId)
        val today = nowZdt.toLocalDate()

        if (startDate.isAfter(today)) {
            val first = slots.first()
            return startDate.atTime(first.first, first.second).atZone(zoneId).toInstant().toEpochMilli()
        }

        val matchingToday = slots.firstOrNull { (h, m) ->
            val candidate = today.atTime(h, m).atZone(zoneId).toInstant().toEpochMilli()
            candidate >= nowMillis - GRACE_PAST_WINDOW_MS
        }
        if (startDate == today && matchingToday != null) {
            return today.atTime(matchingToday.first, matchingToday.second)
                .atZone(zoneId).toInstant().toEpochMilli()
        }

        val anchor = ZonedDateTime.of(startDate, LocalTime.of(slots.first().first, slots.first().second), zoneId)
        var next = anchor
        var guard = 0
        while (next.toInstant().toEpochMilli() <= nowMillis && guard < MAX_ADVANCE_STEPS) {
            next = advanceBySingleInterval(next, safeAmount, intervalUnit)
            guard++
        }
        return next.toInstant().toEpochMilli()
    }

    fun computeNextDueAfterCompletion(
        routine: CareRoutine,
        completedAtMillis: Long,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): Long {
        val safeAmount = routine.intervalAmount.coerceAtLeast(1)
        if (routine.intervalUnit == RoutineIntervalUnit.HOURS) {
            val baseMillis = maxOf(completedAtMillis, routine.nextDueAtMillis)
            return baseMillis + safeAmount * MILLIS_PER_HOUR
        }

        val slots = parseTimeSlots(routine.reminderHour, routine.reminderMinute, routine.extraTimesCsv)
        val refMillis = maxOf(completedAtMillis, routine.nextDueAtMillis)
        val refZdt = Instant.ofEpochMilli(refMillis).atZone(zoneId)
        val refDate = refZdt.toLocalDate()

        if (slots.size > 1 && routine.intervalUnit == RoutineIntervalUnit.DAYS && safeAmount == 1) {
            val nextSameDaySlot = slots.firstOrNull { (h, m) ->
                val slotZdt = refDate.atTime(h, m).atZone(zoneId)
                slotZdt.toInstant().toEpochMilli() > refMillis + MIN_SLOT_GAP_MS
            }
            if (nextSameDaySlot != null) {
                return refDate.atTime(nextSameDaySlot.first, nextSameDaySlot.second)
                    .atZone(zoneId).toInstant().toEpochMilli()
            }
            val first = slots.first()
            return refDate.plusDays(1L).atTime(first.first, first.second)
                .atZone(zoneId).toInstant().toEpochMilli()
        }

        val dueZdt = Instant.ofEpochMilli(routine.nextDueAtMillis).atZone(zoneId)
        var candidate = dueZdt
        var guard = 0
        while (candidate.toInstant().toEpochMilli() <= completedAtMillis + MIN_SLOT_GAP_MS &&
            guard < MAX_ADVANCE_STEPS
        ) {
            candidate = advanceBySingleInterval(candidate, safeAmount, routine.intervalUnit)
            guard++
        }
        return candidate.toInstant().toEpochMilli()
    }

    fun isDueOrOverdue(routine: CareRoutine, nowMillis: Long): Boolean =
        routine.active && routine.nextDueAtMillis <= nowMillis

    fun computeNextAlarmTriggerAtMillis(
        routine: CareRoutine,
        nowMillis: Long,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): Long? {
        if (!routine.active) return null
        val lastNotified = routine.lastNotifiedAtMillis
        if (lastNotified == null || lastNotified < routine.nextDueAtMillis - GRACE_PAST_WINDOW_MS) {
            return maxOf(routine.nextDueAtMillis, nowMillis + MIN_ALARM_LEAD_MS)
        }
        val base = maxOf(lastNotified, nowMillis)
        val candidate = computeNextDueAfterCompletion(
            routine.copy(nextDueAtMillis = maxOf(routine.nextDueAtMillis, base)),
            completedAtMillis = base,
            zoneId = zoneId
        )
        return maxOf(candidate, nowMillis + MIN_REPEAT_GAP_MS)
    }

    private fun advanceBySingleInterval(zdt: ZonedDateTime, amount: Int, unit: RoutineIntervalUnit): ZonedDateTime =
        when (unit) {
            RoutineIntervalUnit.HOURS -> zdt.plusHours(amount.toLong())
            RoutineIntervalUnit.DAYS -> zdt.plusDays(amount.toLong())
            RoutineIntervalUnit.WEEKS -> zdt.plusWeeks(amount.toLong())
            RoutineIntervalUnit.MONTHS -> zdt.plusMonths(amount.toLong())
        }

    private fun parseHourMinuteToken(token: String): Pair<Int, Int>? {
        val parts = token.split(':')
        if (parts.size != 2) return null
        val h = parseAsciiDigits(parts[0]) ?: return null
        val m = parseAsciiDigits(parts[1]) ?: return null
        return if (h in 0..23 && m in 0..59) h to m else null
    }

    private fun parseAsciiDigits(raw: String): Int? {
        if (raw.isEmpty() || raw.any { it !in '0'..'9' }) return null
        var acc = 0
        for (ch in raw) {
            acc = acc * 10 + (ch - '0')
        }
        return acc
    }

    private const val MILLIS_PER_HOUR = 3_600_000L
    private const val GRACE_PAST_WINDOW_MS = 60_000L
    private const val MIN_SLOT_GAP_MS = 60_000L
    private const val MIN_ALARM_LEAD_MS = 5_000L
    private const val MIN_REPEAT_GAP_MS = 300_000L
    private const val MAX_ADVANCE_STEPS = 2_000
}
