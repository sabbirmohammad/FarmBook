package com.farmbook.app.core.common.units

import kotlin.math.roundToInt

/**
 * Supported measurement units for weights, lengths, areas, and temperatures.
 */
enum class WeightUnit(val symbol: String) {
    KG("kg"),
    LB("lb")
}

enum class LengthUnit(val symbol: String) {
    CM("cm"),
    IN("in")
}

enum class AreaUnit(val symbol: String) {
    SQM("m²"),
    DECIMAL("dec"),
    ACRE("acre"),
    HECTARE("ha"),
    BIGHA("bigha")
}

enum class TemperatureUnit(val symbol: String) {
    CELSIUS("°C"),
    FAHRENHEIT("°F")
}

/**
 * Pure conversion helpers keeping canonical storage units (kg, cm, m², °C).
 */
object UnitConversions {
    private const val KG_TO_LB = 2.20462262185
    private const val INCH_TO_CM = 2.54
    private const val DECIMAL_TO_SQM = 40.468564224
    private const val ACRE_TO_SQM = 4046.8564224
    private const val HECTARE_TO_SQM = 10_000.0
    private const val BIGHA_TO_SQM = 1337.803776 // Standard 33-decimal Bengal bigha

    fun kgToLb(kg: Double): Double = kg * KG_TO_LB

    fun lbToKg(lb: Double): Double = lb / KG_TO_LB

    fun cmToInches(cm: Double): Double = cm / INCH_TO_CM

    fun inchesToCm(inches: Double): Double = inches * INCH_TO_CM

    fun weightFromKg(kg: Double, target: WeightUnit): Double = when (target) {
        WeightUnit.KG -> kg
        WeightUnit.LB -> kgToLb(kg)
    }

    fun weightToKg(value: Double, source: WeightUnit): Double = when (source) {
        WeightUnit.KG -> value
        WeightUnit.LB -> lbToKg(value)
    }

    fun lengthFromCm(cm: Double, target: LengthUnit): Double = when (target) {
        LengthUnit.CM -> cm
        LengthUnit.IN -> cmToInches(cm)
    }

    fun lengthToCm(value: Double, source: LengthUnit): Double = when (source) {
        LengthUnit.CM -> value
        LengthUnit.IN -> inchesToCm(value)
    }

    fun areaFromSqm(sqm: Double, target: AreaUnit): Double = when (target) {
        AreaUnit.SQM -> sqm
        AreaUnit.DECIMAL -> sqm / DECIMAL_TO_SQM
        AreaUnit.ACRE -> sqm / ACRE_TO_SQM
        AreaUnit.HECTARE -> sqm / HECTARE_TO_SQM
        AreaUnit.BIGHA -> sqm / BIGHA_TO_SQM
    }

    fun areaToSqm(value: Double, source: AreaUnit): Double = when (source) {
        AreaUnit.SQM -> value
        AreaUnit.DECIMAL -> value * DECIMAL_TO_SQM
        AreaUnit.ACRE -> value * ACRE_TO_SQM
        AreaUnit.HECTARE -> value * HECTARE_TO_SQM
        AreaUnit.BIGHA -> value * BIGHA_TO_SQM
    }

    fun celsiusToFahrenheit(c: Double): Double = c * 9.0 / 5.0 + 32.0

    fun fahrenheitToCelsius(f: Double): Double = (f - 32.0) * 5.0 / 9.0

    fun snapToStep(value: Double, step: Double, min: Double, max: Double): Double {
        if (step <= 0.0) return value.coerceIn(min, max)
        val steps = ((value - min) / step).roundToInt()
        val snapped = min + steps * step
        val scale = 10_000.0
        return ((snapped * scale).roundToInt() / scale).coerceIn(min, max)
    }
}
