package com.farmbook.app.core.common.format

import com.farmbook.app.core.common.units.AreaUnit
import com.farmbook.app.core.common.units.EggUnit
import com.farmbook.app.core.common.units.FeedUnit
import com.farmbook.app.core.common.units.LengthUnit
import com.farmbook.app.core.common.units.WeightUnit
import java.math.BigDecimal
import java.math.RoundingMode

/**
 * Compact money formatters and localized unit label defaults backing [AppFormatter].
 */
internal object AppFormatterSupport {
    val BD_100: BigDecimal = BigDecimal.valueOf(100L)
    private val BD_1_000 = BigDecimal.valueOf(1_000L)
    private val BD_1_LAKH = BigDecimal.valueOf(100_000L)
    private val BD_1_MILLION = BigDecimal.valueOf(1_000_000L)
    private val BD_1_CRORE = BigDecimal.valueOf(10_000_000L)

    fun compactTakaBody(absPoisha: Long, isBangla: Boolean): String {
        val taka = BigDecimal.valueOf(absPoisha).divide(BD_100, 2, RoundingMode.HALF_EVEN)
        return when {
            taka >= BD_1_CRORE -> {
                val crore = taka.divide(BD_1_CRORE, 2, RoundingMode.HALF_EVEN).stripTrailingZeros()
                val suffix = if (isBangla) "কোটি" else "crore"
                "${DisplayCurrency.BDT.symbol}${crore.toPlainString()} $suffix"
            }

            taka >= BD_1_LAKH -> {
                val lakh = taka.divide(BD_1_LAKH, 2, RoundingMode.HALF_EVEN).stripTrailingZeros()
                val suffix = if (isBangla) "লাখ" else "lakh"
                "${DisplayCurrency.BDT.symbol}${lakh.toPlainString()} $suffix"
            }

            else -> {
                val scale = if (absPoisha % 100L == 0L) 0 else 2
                val intTaka = BigDecimal.valueOf(absPoisha).divide(BD_100, scale, RoundingMode.HALF_EVEN)
                DisplayCurrency.BDT.symbol +
                    BanglaCalendarAndDigits.formatDecimalString(intTaka, southAsianGrouping = true)
            }
        }
    }

    fun compactUsdBody(absPoisha: Long, rate: Double?): String? {
        val safeRate = rate?.takeIf { it > 0.0 } ?: return null
        val divisor = BD_100.multiply(BigDecimal.valueOf(safeRate))
        val usd = BigDecimal.valueOf(absPoisha).divide(divisor, 2, RoundingMode.HALF_EVEN)
        return when {
            usd >= BD_1_MILLION -> {
                val millions = usd.divide(BD_1_MILLION, 1, RoundingMode.HALF_EVEN).stripTrailingZeros()
                "${DisplayCurrency.USD.symbol}${millions.toPlainString()}M"
            }

            usd >= BD_1_000 -> {
                val thousands = usd.divide(BD_1_000, 1, RoundingMode.HALF_EVEN).stripTrailingZeros()
                "${DisplayCurrency.USD.symbol}${thousands.toPlainString()}K"
            }

            else ->
                DisplayCurrency.USD.symbol +
                    BanglaCalendarAndDigits.formatDecimalString(usd, southAsianGrouping = false)
        }
    }

    fun defaultWeightLabel(unit: WeightUnit, isBangla: Boolean): String = if (isBangla) {
        when (unit) {
            WeightUnit.KG -> "কেজি"
            WeightUnit.G -> "গ্রাম"
            WeightUnit.MAUND -> "মণ"
            WeightUnit.LB -> "পাউন্ড"
        }
    } else {
        unit.symbol
    }

    fun defaultLengthLabel(unit: LengthUnit, isBangla: Boolean): String = if (isBangla) {
        when (unit) {
            LengthUnit.CM -> "সেমি"
            LengthUnit.IN -> "ইঞ্চি"
        }
    } else {
        unit.symbol
    }

    fun defaultAreaLabel(unit: AreaUnit, isBangla: Boolean): String = if (isBangla) {
        when (unit) {
            AreaUnit.SQM -> "বর্গমি."
            AreaUnit.DECIMAL -> "শতাংশ"
            AreaUnit.ACRE -> "একর"
            AreaUnit.HECTARE -> "হেক্টর"
            AreaUnit.BIGHA -> "বিঘা"
        }
    } else {
        unit.symbol
    }

    fun defaultEggLabel(unit: EggUnit, isBangla: Boolean): String = if (isBangla) {
        when (unit) {
            EggUnit.PIECE -> "পিস"
            EggUnit.HALI -> "হালি"
            EggUnit.DOZEN -> "ডজন"
            EggUnit.TRAY -> "ট্রে"
        }
    } else {
        when (unit) {
            EggUnit.PIECE -> "eggs"
            EggUnit.HALI -> "hali"
            EggUnit.DOZEN -> "doz"
            EggUnit.TRAY -> "trays"
        }
    }

    fun defaultFeedLabel(unit: FeedUnit, isBangla: Boolean): String = if (isBangla) {
        when (unit) {
            FeedUnit.KG -> "কেজি"
            FeedUnit.BAG -> "বস্তা"
        }
    } else {
        unit.symbol
    }
}
