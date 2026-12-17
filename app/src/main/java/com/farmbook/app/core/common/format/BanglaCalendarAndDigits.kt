package com.farmbook.app.core.common.format

import java.math.BigDecimal
import java.time.DayOfWeek
import java.time.LocalDate

/**
 * Pure helpers for digit script conversion, number normalization, South Asian/Western grouping,
 * and Gregorian Bangla calendar labels.
 */
internal object BanglaCalendarAndDigits {
    private val BANGLA_MONTHS = arrayOf(
        "জানুয়ারি",
        "ফেব্রুয়ারি",
        "মার্চ",
        "এপ্রিল",
        "মে",
        "জুন",
        "জুলাই",
        "আগস্ট",
        "সেপ্টেম্বর",
        "অক্টোবর",
        "নভেম্বর",
        "ডিসেম্বর"
    )

    private val EN_SHORT_MONTHS = arrayOf(
        "Jan",
        "Feb",
        "Mar",
        "Apr",
        "May",
        "Jun",
        "Jul",
        "Aug",
        "Sep",
        "Oct",
        "Nov",
        "Dec"
    )

    private val BANGLA_WEEKDAYS = mapOf(
        DayOfWeek.MONDAY to "সোম",
        DayOfWeek.TUESDAY to "মঙ্গল",
        DayOfWeek.WEDNESDAY to "বুধ",
        DayOfWeek.THURSDAY to "বৃহঃ",
        DayOfWeek.FRIDAY to "শুক্র",
        DayOfWeek.SATURDAY to "শনি",
        DayOfWeek.SUNDAY to "রবি"
    )

    private val EN_WEEKDAYS = mapOf(
        DayOfWeek.MONDAY to "Mon",
        DayOfWeek.TUESDAY to "Tue",
        DayOfWeek.WEDNESDAY to "Wed",
        DayOfWeek.THURSDAY to "Thu",
        DayOfWeek.FRIDAY to "Fri",
        DayOfWeek.SATURDAY to "Sat",
        DayOfWeek.SUNDAY to "Sun"
    )

    fun normalizeNumberText(raw: String): String {
        val sb = StringBuilder(raw.length)
        for (ch in raw.trim()) {
            when (ch) {
                in '০'..'৯' -> sb.append(('0'.code + (ch.code - '০'.code)).toChar())
                '\u2212', '\u2013' -> sb.append('-')
                ',', '\u00A0', '\u2009', ' ' -> Unit
                else -> sb.append(ch)
            }
        }
        return sb.toString()
    }

    fun localizeDigits(input: String, useBengaliDigits: Boolean): String {
        if (!useBengaliDigits) return input
        val sb = StringBuilder(input.length)
        for (ch in input) {
            if (ch in '0'..'9') {
                sb.append(('০'.code + (ch.code - '0'.code)).toChar())
            } else {
                sb.append(ch)
            }
        }
        return sb.toString()
    }

    fun groupSouthAsian(digits: String): String {
        if (digits.length <= 3) return digits
        val tail = digits.takeLast(3)
        val head = digits.dropLast(3)
        val groups = ArrayList<String>()
        var idx = head.length
        while (idx > 0) {
            val start = (idx - 2).coerceAtLeast(0)
            groups.add(head.substring(start, idx))
            idx = start
        }
        groups.reverse()
        return groups.joinToString(",") + "," + tail
    }

    fun groupWestern(digits: String): String {
        if (digits.length <= 3) return digits
        val groups = ArrayList<String>()
        var idx = digits.length
        while (idx > 0) {
            val start = (idx - 3).coerceAtLeast(0)
            groups.add(digits.substring(start, idx))
            idx = start
        }
        groups.reverse()
        return groups.joinToString(",")
    }

    fun formatDecimalString(value: BigDecimal, southAsianGrouping: Boolean): String {
        val plain = value.abs().toPlainString()
        val dotIdx = plain.indexOf('.')
        val intPart = if (dotIdx >= 0) plain.substring(0, dotIdx) else plain
        val fracPart = if (dotIdx >= 0) plain.substring(dotIdx) else ""
        val groupedInt = if (southAsianGrouping) groupSouthAsian(intPart) else groupWestern(intPart)
        return groupedInt + fracPart
    }

    fun monthLabel(date: LocalDate, isBangla: Boolean): String =
        if (isBangla) BANGLA_MONTHS[date.monthValue - 1] else EN_SHORT_MONTHS[date.monthValue - 1]

    fun weekdayLabel(date: LocalDate, isBangla: Boolean): String =
        (if (isBangla) BANGLA_WEEKDAYS[date.dayOfWeek] else EN_WEEKDAYS[date.dayOfWeek]).orEmpty()
}
