package com.farmbook.app.core.common.units

import kotlin.math.roundToInt

/**
 * Supported measurement units for weights, lengths, areas, temperatures, eggs, and feed bags.
 * Storage always uses canonical SI/base units (`kg`, `cm`, `m²`, `°C`, integer count).
 */
enum class WeightUnit(val symbol: String) {
    KG("kg"),
    G("g"),
    MAUND("maund"),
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

enum class EggUnit(val symbol: String) {
    PIECE("pcs"),
    HALI("hali"),
    DOZEN("doz"),
    TRAY("tray")
}

enum class FeedUnit(val symbol: String) {
    KG("kg"),
    BAG("bag")
}

/**
 * Pure conversion helpers keeping canonical storage units (`kg`, `cm`, `m²`, `°C`, pieces).
 */
object UnitConversions {
    const val DEFAULT_MAUND_KG = 40.0
    const val DEFAULT_BIGHA_DECIMALS = 33.0
    const val DEFAULT_EGG_TRAY_COUNT = 30
    const val DEFAULT_FEED_BAG_KG = 50.0

    private const val KG_TO_LB = 2.20462262185
    private const val GRAMS_PER_KG = 1_000.0
    private const val INCH_TO_CM = 2.54
    private const val DECIMAL_TO_SQM = 40.468564224
    private const val ACRE_TO_SQM = 4046.8564224
    private const val HECTARE_TO_SQM = 10_000.0
    private const val HALI_SIZE = 4.0
    private const val DOZEN_SIZE = 12.0

    fun kgToLb(kg: Double): Double = kg * KG_TO_LB

    fun lbToKg(lb: Double): Double = lb / KG_TO_LB

    fun cmToInches(cm: Double): Double = cm / INCH_TO_CM

    fun inchesToCm(inches: Double): Double = inches * INCH_TO_CM

    fun weightFromKg(kg: Double, target: WeightUnit, maundKg: Double = DEFAULT_MAUND_KG): Double {
        val safeMaund = if (maundKg > 0.0) maundKg else DEFAULT_MAUND_KG
        return when (target) {
            WeightUnit.KG -> kg
            WeightUnit.G -> kg * GRAMS_PER_KG
            WeightUnit.MAUND -> kg / safeMaund
            WeightUnit.LB -> kgToLb(kg)
        }
    }

    fun weightToKg(value: Double, source: WeightUnit, maundKg: Double = DEFAULT_MAUND_KG): Double {
        val safeMaund = if (maundKg > 0.0) maundKg else DEFAULT_MAUND_KG
        return when (source) {
            WeightUnit.KG -> value
            WeightUnit.G -> value / GRAMS_PER_KG
            WeightUnit.MAUND -> value * safeMaund
            WeightUnit.LB -> lbToKg(value)
        }
    }

    fun lengthFromCm(cm: Double, target: LengthUnit): Double = when (target) {
        LengthUnit.CM -> cm
        LengthUnit.IN -> cmToInches(cm)
    }

    fun lengthToCm(value: Double, source: LengthUnit): Double = when (source) {
        LengthUnit.CM -> value
        LengthUnit.IN -> inchesToCm(value)
    }

    fun areaFromSqm(sqm: Double, target: AreaUnit, bighaDecimals: Double = DEFAULT_BIGHA_DECIMALS): Double {
        val safeBighaDecimals = if (bighaDecimals > 0.0) bighaDecimals else DEFAULT_BIGHA_DECIMALS
        return when (target) {
            AreaUnit.SQM -> sqm
            AreaUnit.DECIMAL -> sqm / DECIMAL_TO_SQM
            AreaUnit.ACRE -> sqm / ACRE_TO_SQM
            AreaUnit.HECTARE -> sqm / HECTARE_TO_SQM
            AreaUnit.BIGHA -> sqm / (safeBighaDecimals * DECIMAL_TO_SQM)
        }
    }

    fun areaToSqm(value: Double, source: AreaUnit, bighaDecimals: Double = DEFAULT_BIGHA_DECIMALS): Double {
        val safeBighaDecimals = if (bighaDecimals > 0.0) bighaDecimals else DEFAULT_BIGHA_DECIMALS
        return when (source) {
            AreaUnit.SQM -> value
            AreaUnit.DECIMAL -> value * DECIMAL_TO_SQM
            AreaUnit.ACRE -> value * ACRE_TO_SQM
            AreaUnit.HECTARE -> value * HECTARE_TO_SQM
            AreaUnit.BIGHA -> value * safeBighaDecimals * DECIMAL_TO_SQM
        }
    }

    fun feedFromKg(kg: Double, target: FeedUnit, bagKg: Double = DEFAULT_FEED_BAG_KG): Double {
        val safeBag = if (bagKg > 0.0) bagKg else DEFAULT_FEED_BAG_KG
        return when (target) {
            FeedUnit.KG -> kg
            FeedUnit.BAG -> kg / safeBag
        }
    }

    fun feedToKg(value: Double, source: FeedUnit, bagKg: Double = DEFAULT_FEED_BAG_KG): Double {
        val safeBag = if (bagKg > 0.0) bagKg else DEFAULT_FEED_BAG_KG
        return when (source) {
            FeedUnit.KG -> value
            FeedUnit.BAG -> value * safeBag
        }
    }

    fun eggsFromPieces(pieces: Int, target: EggUnit, trayCount: Int = DEFAULT_EGG_TRAY_COUNT): Double {
        val safeTray = if (trayCount > 0) trayCount.toDouble() else DEFAULT_EGG_TRAY_COUNT.toDouble()
        return when (target) {
            EggUnit.PIECE -> pieces.toDouble()
            EggUnit.HALI -> pieces / HALI_SIZE
            EggUnit.DOZEN -> pieces / DOZEN_SIZE
            EggUnit.TRAY -> pieces / safeTray
        }
    }

    fun eggsToPieces(value: Double, source: EggUnit, trayCount: Int = DEFAULT_EGG_TRAY_COUNT): Int {
        val safeTray = if (trayCount > 0) trayCount.toDouble() else DEFAULT_EGG_TRAY_COUNT.toDouble()
        val pieces = when (source) {
            EggUnit.PIECE -> value
            EggUnit.HALI -> value * HALI_SIZE
            EggUnit.DOZEN -> value * DOZEN_SIZE
            EggUnit.TRAY -> value * safeTray
        }
        return pieces.roundToInt()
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
