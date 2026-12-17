package com.farmbook.app.core.common.money

import java.math.BigDecimal
import java.math.RoundingMode
import java.text.NumberFormat
import java.util.Currency
import java.util.Locale
import kotlin.math.abs

/**
 * Pure currency/minor-unit formatting and conversion helpers.
 * Storage always uses Long minor units (e.g. 100 cents = 1.00 USD); never Double.
 */
object MoneyFormatter {
    const val EM_DASH = "—"

    fun minorFactor(currencyCode: String): Int {
        val fractionDigits = runCatching { Currency.getInstance(currencyCode).defaultFractionDigits }
            .getOrDefault(2)
            .coerceAtLeast(0)
        var factor = 1
        repeat(fractionDigits) { factor *= 10 }
        return factor
    }

    fun toMajorDouble(amountMinor: Long, currencyCode: String): Double {
        val factor = minorFactor(currencyCode)
        return amountMinor.toDouble() / factor
    }

    fun fromMajorString(input: String, currencyCode: String): Long? {
        val cleaned = input.trim().replace(",", "")
        if (cleaned.isEmpty()) return null
        val decimal = cleaned.toBigDecimalOrNull() ?: return null
        val factor = BigDecimal(minorFactor(currencyCode))
        return decimal.multiply(factor).setScale(0, RoundingMode.HALF_UP).toLong()
    }

    fun format(
        amountMinor: Long?,
        currencyCode: String = "USD",
        locale: Locale = Locale.getDefault(),
        showSign: Boolean = false
    ): String {
        if (amountMinor == null) return EM_DASH
        val currency = runCatching { Currency.getInstance(currencyCode) }.getOrNull()
        val factor = minorFactor(currencyCode)
        val major = BigDecimal(abs(amountMinor)).divide(BigDecimal(factor))
        val formatter = NumberFormat.getCurrencyInstance(locale).apply {
            if (currency != null) {
                this.currency = currency
                maximumFractionDigits = currency.defaultFractionDigits.coerceAtLeast(0)
                minimumFractionDigits = if (amountMinor % factor == 0L) 0 else maximumFractionDigits
            }
        }
        val base = formatter.format(major)
        return when {
            amountMinor < 0 -> "-$base"
            showSign && amountMinor > 0 -> "+$base"
            else -> base
        }
    }

    fun formatCompact(amountMinor: Long?, currencyCode: String = "USD", locale: Locale = Locale.getDefault()): String =
        format(amountMinor, currencyCode, locale)
}
