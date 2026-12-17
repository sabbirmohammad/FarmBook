package com.farmbook.app.core.common.format

import androidx.compose.runtime.Immutable
import java.math.BigDecimal
import java.math.RoundingMode

/**
 * Display currencies supported at the UI edge. Storage is always Bangladeshi Taka poisha (BDT).
 */
enum class DisplayCurrency(val code: String, val symbol: String) {
    BDT("BDT", "৳"),
    USD("USD", "$");

    companion object {
        fun fromCode(code: String?): DisplayCurrency = when (code?.uppercase()) {
            "USD" -> USD
            else -> BDT
        }
    }
}

/**
 * User preference for rendered numerals. Stored data always uses ASCII numerals internally.
 */
enum class DigitStylePreference {
    AUTO,
    BENGALI,
    ENGLISH;

    fun resolveBengaliDigits(isBangla: Boolean): Boolean = when (this) {
        AUTO -> isBangla
        BENGALI -> true
        ENGLISH -> false
    }
}

/**
 * Audit metadata recorded alongside converted transactions entered while displaying USD or BDT.
 */
@Immutable
data class MoneyAudit(val enteredCurrency: String, val enteredAmountMinor: Long, val fxRateUsed: Double)

/**
 * Single monetary value representation backed by Taka poisha (`Long`, 100 poisha = 1 Taka).
 */
@JvmInline
@Immutable
value class Money(val poisha: Long) {
    val isNegative: Boolean get() = poisha < 0L
    val isPositive: Boolean get() = poisha > 0L
    val isZero: Boolean get() = poisha == 0L

    operator fun plus(other: Money): Money = Money(poisha + other.poisha)

    operator fun minus(other: Money): Money = Money(poisha - other.poisha)

    operator fun unaryMinus(): Money = Money(-poisha)

    fun toTakaBigDecimal(): BigDecimal = BigDecimal.valueOf(poisha).divide(POISHA_BD, 2, RoundingMode.HALF_EVEN)

    companion object {
        const val POISHA_PER_TAKA = 100L
        private val POISHA_BD = BigDecimal.valueOf(POISHA_PER_TAKA)
        val ZERO = Money(0L)

        fun ofPoisha(poisha: Long): Money = Money(poisha)

        fun ofTaka(taka: Long): Money = Money(taka * POISHA_PER_TAKA)

        fun fromTaka(taka: Double): Money = Money(
            BigDecimal.valueOf(taka)
                .multiply(POISHA_BD)
                .setScale(0, RoundingMode.HALF_EVEN)
                .toLong()
        )
    }
}
