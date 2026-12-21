package com.farmbook.app.core.common.format

import androidx.compose.runtime.Immutable
import com.farmbook.app.core.common.units.AreaUnit
import com.farmbook.app.core.common.units.EggUnit
import com.farmbook.app.core.common.units.FeedUnit
import com.farmbook.app.core.common.units.LengthUnit
import com.farmbook.app.core.common.units.UnitConversions
import com.farmbook.app.core.common.units.WeightUnit
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

enum class DateStyle {
    SHORT,
    MEDIUM,
    WEEKDAY_SHORT
}

@Immutable
data class FormatConfig(
    val isBangla: Boolean = false,
    val useBengaliDigits: Boolean = isBangla,
    val displayCurrency: DisplayCurrency = DisplayCurrency.BDT,
    val usdToBdtRate: Double? = null,
    val maundKg: Double = UnitConversions.DEFAULT_MAUND_KG,
    val bighaDecimals: Double = UnitConversions.DEFAULT_BIGHA_DECIMALS,
    val eggTrayCount: Int = UnitConversions.DEFAULT_EGG_TRAY_COUNT,
    val feedBagKg: Double = UnitConversions.DEFAULT_FEED_BAG_KG
)

/**
 * Single authoritative formatter and parser for money, numbers, dates, and measurements.
 */
object AppFormatter {
    const val EM_DASH = "—"
    const val MINUS_SIGN = "\u2212"

    fun normalizeDigits(raw: String): String = BanglaCalendarAndDigits.normalizeNumberText(raw)

    fun parseNumber(raw: String?): Double? {
        if (raw.isNullOrBlank()) return null
        val normalized = normalizeDigits(raw)
        if (normalized.isBlank()) return null
        val parsed = normalized.toBigDecimalOrNull()?.toDouble() ?: return null
        return if (parsed.isFinite()) parsed else null
    }

    fun parseLong(raw: String?): Long? {
        if (raw.isNullOrBlank()) return null
        return normalizeDigits(raw).toLongOrNull()
    }

    fun parseMoneyToPoisha(raw: String?, config: FormatConfig): Pair<Money, MoneyAudit>? {
        val normalized = raw?.let(::normalizeDigits) ?: return null
        val enteredMajor = normalized.toBigDecimalOrNull() ?: return null
        return if (config.displayCurrency == DisplayCurrency.BDT) {
            val poisha = enteredMajor.multiply(AppFormatterSupport.BD_100)
                .setScale(0, RoundingMode.HALF_EVEN)
                .toLong()
            Money(poisha) to MoneyAudit(
                enteredCurrency = DisplayCurrency.BDT.code,
                enteredAmountMinor = poisha,
                fxRateUsed = 1.0
            )
        } else {
            val rate = config.usdToBdtRate?.takeIf { it > 0.0 } ?: return null
            val enteredCents = enteredMajor.multiply(AppFormatterSupport.BD_100)
                .setScale(0, RoundingMode.HALF_EVEN)
                .toLong()
            val bdtPoisha = enteredMajor
                .multiply(BigDecimal.valueOf(rate))
                .multiply(AppFormatterSupport.BD_100)
                .setScale(0, RoundingMode.HALF_EVEN)
                .toLong()
            Money(bdtPoisha) to MoneyAudit(
                enteredCurrency = DisplayCurrency.USD.code,
                enteredAmountMinor = enteredCents,
                fxRateUsed = rate
            )
        }
    }

    fun formatMoney(poisha: Long?, config: FormatConfig, showSign: Boolean = false): String =
        formatMoney(poisha?.let(::Money), config, showSign)

    fun formatMoney(money: Money?, config: FormatConfig, showSign: Boolean = false): String {
        if (money == null) return EM_DASH
        val sign = when {
            money.isNegative -> MINUS_SIGN
            showSign && money.isPositive -> "+"
            else -> ""
        }
        val absPoisha = kotlin.math.abs(money.poisha)
        val formattedBody = when (config.displayCurrency) {
            DisplayCurrency.BDT -> {
                val scale = if (absPoisha % 100L == 0L) 0 else 2
                val taka = BigDecimal.valueOf(
                    absPoisha
                ).divide(AppFormatterSupport.BD_100, scale, RoundingMode.HALF_EVEN)
                DisplayCurrency.BDT.symbol +
                    BanglaCalendarAndDigits.formatDecimalString(taka, southAsianGrouping = true)
            }

            DisplayCurrency.USD -> {
                val rate = config.usdToBdtRate?.takeIf { it > 0.0 } ?: return EM_DASH
                val divisor = AppFormatterSupport.BD_100.multiply(BigDecimal.valueOf(rate))
                val usd = BigDecimal.valueOf(absPoisha).divide(divisor, 2, RoundingMode.HALF_EVEN)
                DisplayCurrency.USD.symbol +
                    BanglaCalendarAndDigits.formatDecimalString(usd, southAsianGrouping = false)
            }
        }
        return BanglaCalendarAndDigits.localizeDigits("$sign$formattedBody", config.useBengaliDigits)
    }

    fun formatMoneyCompact(poisha: Long?, config: FormatConfig, showSign: Boolean = false): String =
        formatMoneyCompact(poisha?.let(::Money), config, showSign)

    fun formatMoneyCompact(money: Money?, config: FormatConfig, showSign: Boolean = false): String {
        if (money == null) return EM_DASH
        val sign = when {
            money.isNegative -> MINUS_SIGN
            showSign && money.isPositive -> "+"
            else -> ""
        }
        val absPoisha = kotlin.math.abs(money.poisha)
        val body = when (config.displayCurrency) {
            DisplayCurrency.BDT -> AppFormatterSupport.compactTakaBody(absPoisha, config.isBangla)
            DisplayCurrency.USD -> AppFormatterSupport.compactUsdBody(absPoisha, config.usdToBdtRate) ?: return EM_DASH
        }
        return BanglaCalendarAndDigits.localizeDigits("$sign$body", config.useBengaliDigits)
    }

    fun formatNumber(
        value: Number?,
        decimals: Int = 0,
        config: FormatConfig,
        southAsianGrouping: Boolean = config.displayCurrency == DisplayCurrency.BDT || config.isBangla,
        showSign: Boolean = false,
        trimTrailingZeros: Boolean = false
    ): String {
        if (value == null) return EM_DASH
        val asDouble = value.toDouble()
        if (!asDouble.isFinite()) return EM_DASH
        var bd = BigDecimal.valueOf(asDouble).setScale(decimals.coerceAtLeast(0), RoundingMode.HALF_EVEN)
        if (trimTrailingZeros && decimals > 0) {
            bd = bd.stripTrailingZeros()
            if (bd.scale() < 0) bd = bd.setScale(0, RoundingMode.HALF_EVEN)
        }
        val sign = when {
            bd.signum() < 0 -> MINUS_SIGN
            showSign && bd.signum() > 0 -> "+"
            else -> ""
        }
        val body = BanglaCalendarAndDigits.formatDecimalString(bd, southAsianGrouping)
        return BanglaCalendarAndDigits.localizeDigits("$sign$body", config.useBengaliDigits)
    }

    fun formatDate(date: LocalDate?, config: FormatConfig, style: DateStyle = DateStyle.MEDIUM): String {
        if (date == null) return EM_DASH
        val day = date.dayOfMonth.toString()
        val month = BanglaCalendarAndDigits.monthLabel(date, config.isBangla)
        val year = date.year.toString()
        val raw = when (style) {
            DateStyle.SHORT -> "$day $month"
            DateStyle.MEDIUM -> "$day $month $year"
            DateStyle.WEEKDAY_SHORT -> "${BanglaCalendarAndDigits.weekdayLabel(date, config.isBangla)}, $day $month"
        }
        return BanglaCalendarAndDigits.localizeDigits(raw, config.useBengaliDigits)
    }

    fun formatDateMillis(
        epochMillis: Long?,
        config: FormatConfig,
        style: DateStyle = DateStyle.MEDIUM,
        includeTime: Boolean = false
    ): String {
        if (epochMillis == null) return EM_DASH
        val zdt = Instant.ofEpochMilli(epochMillis).atZone(ZoneId.systemDefault())
        val dateStr = formatDate(zdt.toLocalDate(), config, style)
        return if (includeTime) "$dateStr · ${formatTime(zdt.hour, zdt.minute, config)}" else dateStr
    }

    fun formatTime(hour: Int, minute: Int, config: FormatConfig): String {
        val h = hour.coerceIn(0, 23)
        val m = minute.coerceIn(0, 59)
        val h12 = when {
            h == 0 -> 12
            h > 12 -> h - 12
            else -> h
        }
        val minPadded = m.toString().padStart(2, '0')
        val clock = "$h12:$minPadded"
        val formatted = if (config.isBangla) {
            val bela = when (h) {
                in 4..11 -> "সকাল"
                in 12..15 -> "দুপুর"
                in 16..18 -> "বিকাল"
                else -> "রাত"
            }
            "$bela $clock"
        } else {
            val amPm = if (h < 12) "AM" else "PM"
            "$clock $amPm"
        }
        return BanglaCalendarAndDigits.localizeDigits(formatted, config.useBengaliDigits)
    }

    fun formatWeight(kg: Double?, unit: WeightUnit, config: FormatConfig, unitLabel: String? = null): String {
        if (kg == null || !kg.isFinite()) return EM_DASH
        val converted = UnitConversions.weightFromKg(kg, unit, config.maundKg)
        val decimals = if (unit == WeightUnit.G) 0 else 1
        val num = formatNumber(converted, decimals = decimals, config = config)
        val label = unitLabel ?: AppFormatterSupport.defaultWeightLabel(unit, config.isBangla)
        return "$num $label"
    }

    fun formatLength(cm: Double?, unit: LengthUnit, config: FormatConfig, unitLabel: String? = null): String {
        if (cm == null || !cm.isFinite()) return EM_DASH
        val converted = UnitConversions.lengthFromCm(cm, unit)
        val num = formatNumber(converted, decimals = 1, config = config)
        val label = unitLabel ?: AppFormatterSupport.defaultLengthLabel(unit, config.isBangla)
        return "$num $label"
    }

    fun formatArea(sqm: Double?, unit: AreaUnit, config: FormatConfig, unitLabel: String? = null): String {
        if (sqm == null || !sqm.isFinite()) return EM_DASH
        val converted = UnitConversions.areaFromSqm(sqm, unit, config.bighaDecimals)
        val decimals = when (unit) {
            AreaUnit.SQM -> 0
            AreaUnit.DECIMAL, AreaUnit.BIGHA -> 1
            AreaUnit.ACRE, AreaUnit.HECTARE -> 2
        }
        val num = formatNumber(converted, decimals = decimals, config = config)
        val label = unitLabel ?: AppFormatterSupport.defaultAreaLabel(unit, config.isBangla)
        return "$num $label"
    }

    fun formatEggs(pieces: Int?, unit: EggUnit, config: FormatConfig, unitLabel: String? = null): String {
        if (pieces == null) return EM_DASH
        val converted = UnitConversions.eggsFromPieces(pieces, unit, config.eggTrayCount)
        val decimals = if (unit == EggUnit.PIECE) 0 else 1
        val num = formatNumber(converted, decimals = decimals, config = config, trimTrailingZeros = true)
        val label = unitLabel ?: AppFormatterSupport.defaultEggLabel(unit, config.isBangla)
        return "$num $label"
    }

    fun formatFeed(kg: Double?, unit: FeedUnit, config: FormatConfig, unitLabel: String? = null): String {
        if (kg == null || !kg.isFinite()) return EM_DASH
        val converted = UnitConversions.feedFromKg(kg, unit, config.feedBagKg)
        val num = formatNumber(converted, decimals = 1, config = config, trimTrailingZeros = true)
        val label = unitLabel ?: AppFormatterSupport.defaultFeedLabel(unit, config.isBangla)
        return "$num $label"
    }

    fun formatPercent(
        percent: Double?,
        decimals: Int = 1,
        config: FormatConfig,
        trimTrailingZeros: Boolean = false
    ): String {
        if (percent == null || !percent.isFinite()) return EM_DASH
        return "${formatNumber(percent, decimals = decimals, config = config, trimTrailingZeros = trimTrailingZeros)}%"
    }

    fun formatMoneyMajorForInput(poisha: Long?, config: FormatConfig): String {
        if (poisha == null) return ""
        val major = poishaToDisplayMajor(poisha, config)
        return formatNumber(major, decimals = 2, config = config, southAsianGrouping = false, trimTrailingZeros = true)
    }
}
