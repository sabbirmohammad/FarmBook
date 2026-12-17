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
    fun areaConversionsMatchStandardFactors() {
        val oneAcreSqm = UnitConversions.areaToSqm(1.0, AreaUnit.ACRE)
        assertEquals(100.0, UnitConversions.areaFromSqm(oneAcreSqm, AreaUnit.DECIMAL), 1e-6)
        assertEquals(0.4046856, UnitConversions.areaFromSqm(oneAcreSqm, AreaUnit.HECTARE), 1e-5)
        assertEquals(1.0, UnitConversions.areaFromSqm(oneAcreSqm, AreaUnit.ACRE), 1e-6)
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
