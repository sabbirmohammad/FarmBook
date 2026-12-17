package com.farmbook.app.core.designsystem.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

/**
 * Project types supported across FarmBook modules.
 */
enum class ProjectModuleType {
    COW,
    POULTRY,
    FISH,
    CROP
}

/**
 * Accent palette for a single farm project type.
 */
@Immutable
data class ProjectAccent(val accent: Color, val accentSoft: Color, val accentStrong: Color, val onAccent: Color)

/**
 * Semantic Field Instrument color tokens for light, dark, and high-sun modes.
 */
@Immutable
data class FarmColors(
    val brand: Color,
    val onBrand: Color,
    val bg: Color,
    val surface: Color,
    val surfaceAlt: Color,
    val ink: Color,
    val inkMuted: Color,
    val line: Color,
    val gain: Color,
    val gainSoft: Color,
    val loss: Color,
    val lossSoft: Color,
    val warn: Color,
    val warnSoft: Color,
    val cow: ProjectAccent,
    val poultry: ProjectAccent,
    val fish: ProjectAccent,
    val crop: ProjectAccent,
    val isDark: Boolean,
    val isHighSun: Boolean
) {
    fun projectAccent(type: ProjectModuleType): ProjectAccent = when (type) {
        ProjectModuleType.COW -> cow
        ProjectModuleType.POULTRY -> poultry
        ProjectModuleType.FISH -> fish
        ProjectModuleType.CROP -> crop
    }
}

val LightFarmColors = FarmColors(
    brand = Color(0xFF1F5D50),
    onBrand = Color(0xFFFFFFFF),
    bg = Color(0xFFF4F6F2),
    surface = Color(0xFFFFFFFF),
    surfaceAlt = Color(0xFFE9EEE8),
    ink = Color(0xFF18221D),
    inkMuted = Color(0xFF5E6B63),
    line = Color(0xFFD8DFD7),
    gain = Color(0xFF1E8A4A),
    gainSoft = Color(0x1F1E8A4A),
    loss = Color(0xFFC2453B),
    lossSoft = Color(0x1FC2453B),
    warn = Color(0xFFC98A12),
    warnSoft = Color(0x1FC98A12),
    cow = ProjectAccent(
        accent = Color(0xFFB5762E),
        accentSoft = Color(0x1FB5762E),
        accentStrong = Color(0xFF8C5619),
        onAccent = Color(0xFFFFFFFF)
    ),
    poultry = ProjectAccent(
        accent = Color(0xFFE9A91C),
        accentSoft = Color(0x1FE9A91C),
        accentStrong = Color(0xFF946500),
        onAccent = Color(0xFF1F1600)
    ),
    fish = ProjectAccent(
        accent = Color(0xFF1C84C6),
        accentSoft = Color(0x1F1C84C6),
        accentStrong = Color(0xFF0E5E92),
        onAccent = Color(0xFFFFFFFF)
    ),
    crop = ProjectAccent(
        accent = Color(0xFF6DA43A),
        accentSoft = Color(0x1F6DA43A),
        accentStrong = Color(0xFF4B7722),
        onAccent = Color(0xFFFFFFFF)
    ),
    isDark = false,
    isHighSun = false
)

val DarkFarmColors = FarmColors(
    brand = Color(0xFF5CC2A5),
    onBrand = Color(0xFF06231C),
    bg = Color(0xFF0E1512),
    surface = Color(0xFF16201B),
    surfaceAlt = Color(0xFF1E2B24),
    ink = Color(0xFFE8F0EB),
    inkMuted = Color(0xFF9DB0A5),
    line = Color(0xFF2A382F),
    gain = Color(0xFF4FCB84),
    gainSoft = Color(0x1F4FCB84),
    loss = Color(0xFFFF8A7E),
    lossSoft = Color(0x1FFF8A7E),
    warn = Color(0xFFF0BE55),
    warnSoft = Color(0x1FF0BE55),
    cow = ProjectAccent(
        accent = Color(0xFFD9984D),
        accentSoft = Color(0x24D9984D),
        accentStrong = Color(0xFFF0B772),
        onAccent = Color(0xFF291602)
    ),
    poultry = ProjectAccent(
        accent = Color(0xFFF3BF49),
        accentSoft = Color(0x24F3BF49),
        accentStrong = Color(0xFFFFD675),
        onAccent = Color(0xFF241900)
    ),
    fish = ProjectAccent(
        accent = Color(0xFF52B0EC),
        accentSoft = Color(0x2452B0EC),
        accentStrong = Color(0xFF88CEF9),
        onAccent = Color(0xFF032034)
    ),
    crop = ProjectAccent(
        accent = Color(0xFF8EC55B),
        accentSoft = Color(0x248EC55B),
        accentStrong = Color(0xFFB3E088),
        onAccent = Color(0xFF152606)
    ),
    isDark = true,
    isHighSun = false
)

/**
 * Maximum-contrast light palette for direct sunlight readability.
 */
val HighSunFarmColors = LightFarmColors.copy(
    brand = Color(0xFF13463B),
    bg = Color(0xFFFFFFFF),
    surface = Color(0xFFFFFFFF),
    surfaceAlt = Color(0xFFE3EAE2),
    ink = Color(0xFF0A100D),
    inkMuted = Color(0xFF2F3D35),
    line = Color(0xFF8A988F),
    gain = Color(0xFF116B35),
    loss = Color(0xFFA62920),
    warn = Color(0xFF9C6600),
    isHighSun = true
)
