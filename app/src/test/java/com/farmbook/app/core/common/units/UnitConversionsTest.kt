package com.farmbook.app.core.common.units

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class UnitConversionsTest {

    @Test
    fun kgAndLbRoundTripPreservesValue() {
        val kg = 312.5
        val lb = UnitConversions.kgToLb(kg)
        assertEquals(688.944, lb, 0.01)
        assertEquals(kg, UnitConversions.lbToKg(lb), 1e-6)
    }

    @Test
    fun cmAndInchesRoundTripPreservesValue() {
        val cm = 165.0
        val inches = UnitConversions.cmToInches(cm)
        assertEquals(64.9606, inches, 0.001)
        assertEquals(cm, UnitConversions.inchesToCm(inches), 1e-6)
    }

    @Test
    fun areaConversionsMatchStandardAndCustomBighaFactors() {
        val oneAcreSqm = UnitConversions.areaToSqm(1.0, AreaUnit.ACRE)
        assertEquals(100.0, UnitConversions.areaFromSqm(oneAcreSqm, AreaUnit.DECIMAL), 1e-6)
        assertEquals(0.4046856, UnitConversions.areaFromSqm(oneAcreSqm, AreaUnit.HECTARE), 1e-5)
        assertEquals(1.0, UnitConversions.areaFromSqm(oneAcreSqm, AreaUnit.ACRE), 1e-6)

        val standardBighaSqm = UnitConversions.areaToSqm(1.0, AreaUnit.BIGHA, bighaDecimals = 33.0)
        assertEquals(33.0, UnitConversions.areaFromSqm(standardBighaSqm, AreaUnit.DECIMAL), 1e-6)

        val pakkiBighaSqm = UnitConversions.areaToSqm(1.0, AreaUnit.BIGHA, bighaDecimals = 52.0)
        assertEquals(52.0, UnitConversions.areaFromSqm(pakkiBighaSqm, AreaUnit.DECIMAL), 1e-6)
    }

    @Test
    fun weightMaundGramEggsAndFeedBagSupportCustomSettings() {
        assertEquals(1_500.0, UnitConversions.weightFromKg(1.5, WeightUnit.G), 1e-6)
        assertEquals(2.0, UnitConversions.weightFromKg(80.0, WeightUnit.MAUND, maundKg = 40.0), 1e-6)
        assertEquals(84.0, UnitConversions.weightToKg(2.0, WeightUnit.MAUND, maundKg = 42.0), 1e-6)

        assertEquals(6.0, UnitConversions.eggsFromPieces(24, EggUnit.HALI), 1e-6)
        assertEquals(2.0, UnitConversions.eggsFromPieces(24, EggUnit.DOZEN), 1e-6)
        assertEquals(2.0, UnitConversions.eggsFromPieces(60, EggUnit.TRAY, trayCount = 30), 1e-6)
        assertEquals(50, UnitConversions.eggsToPieces(2.0, EggUnit.TRAY, trayCount = 25))

        assertEquals(3.0, UnitConversions.feedFromKg(75.0, FeedUnit.BAG, bagKg = 25.0), 1e-6)
        assertEquals(150.0, UnitConversions.feedToKg(3.0, FeedUnit.BAG, bagKg = 50.0), 1e-6)
    }

    @Test
    fun celsiusAndFahrenheitRoundTripPreservesValue() {
        val c = 28.5
        val f = UnitConversions.celsiusToFahrenheit(c)
        assertEquals(83.3, f, 0.01)
        assertEquals(c, UnitConversions.fahrenheitToCelsius(f), 1e-6)
    }

    @Test
    fun snapToStepClampsAndRounds() {
        assertEquals(312.4, UnitConversions.snapToStep(312.44, 0.1, 10.0, 1200.0))
        assertEquals(10.0, UnitConversions.snapToStep(2.0, 0.1, 10.0, 1200.0))
        assertEquals(1200.0, UnitConversions.snapToStep(1500.0, 0.1, 10.0, 1200.0))
    }
}
