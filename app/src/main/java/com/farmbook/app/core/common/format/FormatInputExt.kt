package com.farmbook.app.core.common.format

import com.farmbook.app.core.common.units.LengthUnit
import com.farmbook.app.core.common.units.TemperatureUnit
import com.farmbook.app.core.common.units.UnitConversions
import com.farmbook.app.core.common.units.WeightUnit
import java.time.YearMonth

/** Filters typed decimal input while permitting both ASCII (`0-9`) and Bengali (`০-৯`) digits. */
fun filterDecimalInput(raw: String): String = raw.filter { ch -> ch.isDigit() || ch in '০'..'৯' || ch == '.' }

/** Filters typed integer input while permitting both ASCII (`0-9`) and Bengali (`০-৯`) digits. */
fun filterIntInput(raw: String): String = raw.filter { ch -> ch.isDigit() || ch in '০'..'৯' }

/** Converts stored Taka poisha [poisha] to chart-plottable major units in the active display currency. */
fun poishaToDisplayMajor(poisha: Long, config: FormatConfig): Double = when (config.displayCurrency) {
    DisplayCurrency.BDT -> poisha.toDouble() / Money.POISHA_PER_TAKA

    DisplayCurrency.USD -> {
        val rate = config.usdToBdtRate?.takeIf { it > 0.0 }
        if (rate == null) 0.0 else poisha.toDouble() / (Money.POISHA_PER_TAKA * rate)
    }
}

/** Formats the month label of [yearMonth] cleanly in English or Bangla. */
fun formatMonthShort(yearMonth: YearMonth, config: FormatConfig): String =
    BanglaCalendarAndDigits.monthLabel(yearMonth.atDay(1), config.isBangla)

/** Formats a signed weight delta (`+12.4 kg` / `+১২.৪ কেজি`), returning `null` if missing. */
fun formatSignedWeightDelta(deltaKg: Double?, unit: WeightUnit, config: FormatConfig): String? {
    if (deltaKg == null || !deltaKg.isFinite()) return null
    val converted = UnitConversions.weightFromKg(deltaKg, unit, config.maundKg)
    val decimals = if (unit == WeightUnit.G) 0 else 1
    val num = AppFormatter.formatNumber(converted, decimals = decimals, config = config, showSign = true)
    return "$num ${AppFormatterSupport.defaultWeightLabel(unit, config.isBangla)}"
}

/** Formats a signed length delta (`+3.5 cm`), returning `null` if missing. */
fun formatSignedLengthDelta(deltaCm: Double?, unit: LengthUnit, config: FormatConfig): String? {
    if (deltaCm == null || !deltaCm.isFinite()) return null
    val converted = UnitConversions.lengthFromCm(deltaCm, unit)
    val num = AppFormatter.formatNumber(converted, decimals = 1, config = config, showSign = true)
    return "$num ${AppFormatterSupport.defaultLengthLabel(unit, config.isBangla)}"
}

/** Converts canonical Celsius [tempC] into the user's preferred [TemperatureUnit]. */
fun temperatureFromC(tempC: Double, unit: TemperatureUnit): Double = when (unit) {
    TemperatureUnit.CELSIUS -> tempC
    TemperatureUnit.FAHRENHEIT -> UnitConversions.celsiusToFahrenheit(tempC)
}

/** Converts user-entered [value] from [unit] back into canonical Celsius for storage. */
fun temperatureToC(value: Double, unit: TemperatureUnit): Double = when (unit) {
    TemperatureUnit.CELSIUS -> value
    TemperatureUnit.FAHRENHEIT -> UnitConversions.fahrenheitToCelsius(value)
}

/** Formats canonical Celsius [tempC] in the active [unit], digits, and rounding rules. */
fun formatTemperature(
    tempC: Double?,
    unit: TemperatureUnit,
    config: FormatConfig,
    decimals: Int = 1,
    includeUnitSymbol: Boolean = true
): String {
    if (tempC == null || !tempC.isFinite()) return AppFormatter.EM_DASH
    val converted = temperatureFromC(tempC, unit)
    val num = AppFormatter.formatNumber(converted, decimals = decimals, config = config, southAsianGrouping = false)
    return if (includeUnitSymbol) "$num${unit.symbol}" else num
}
