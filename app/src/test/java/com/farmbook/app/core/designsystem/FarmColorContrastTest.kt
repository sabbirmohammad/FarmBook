package com.farmbook.app.core.designsystem

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import com.farmbook.app.core.designsystem.theme.DarkFarmColors
import com.farmbook.app.core.designsystem.theme.FarmColors
import com.farmbook.app.core.designsystem.theme.HighSunFarmColors
import com.farmbook.app.core.designsystem.theme.LightFarmColors
import kotlin.math.max
import kotlin.math.min
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class FarmColorContrastTest {

    @Test
    fun lightPaletteMeetsContrastTargets() {
        assertPaletteContrast(LightFarmColors, "Light")
    }

    @Test
    fun darkPaletteMeetsContrastTargets() {
        assertPaletteContrast(DarkFarmColors, "Dark")
    }

    @Test
    fun highSunPaletteMeetsContrastTargets() {
        assertPaletteContrast(HighSunFarmColors, "HighSun")
    }

    private fun assertPaletteContrast(colors: FarmColors, label: String) {
        assertContrast("$label ink/bg", colors.ink, colors.bg, 4.5)
        assertContrast("$label ink/surface", colors.ink, colors.surface, 4.5)
        assertContrast("$label ink/surfaceAlt", colors.ink, colors.surfaceAlt, 4.5)
        assertContrast("$label inkMuted/bg", colors.inkMuted, colors.bg, 4.5)
        assertContrast("$label inkMuted/surface", colors.inkMuted, colors.surface, 4.5)
        assertContrast("$label inkMuted/surfaceAlt", colors.inkMuted, colors.surfaceAlt, 4.5)
        assertContrast("$label onBrand/brand", colors.onBrand, colors.brand, 4.5)
        assertContrast("$label gain/surface (graphic >=3.0)", colors.gain, colors.surface, 3.0)
        assertContrast("$label loss/surface (graphic >=3.0)", colors.loss, colors.surface, 3.0)
    }

    private fun assertContrast(name: String, fg: Color, bg: Color, minRatio: Double) {
        val ratio = contrastRatio(fg, bg)
        assertTrue(ratio >= minRatio) {
            "$name contrast ratio was %.2f, expected >= %.2f".format(ratio, minRatio)
        }
    }

    private fun contrastRatio(fg: Color, bg: Color): Double {
        val l1 = fg.luminance().toDouble()
        val l2 = bg.luminance().toDouble()
        return (max(l1, l2) + 0.05) / (min(l1, l2) + 0.05)
    }
}
