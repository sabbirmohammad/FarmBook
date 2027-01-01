package com.farmbook.app.core.designsystem.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import com.farmbook.app.core.common.format.FormatConfig
import com.farmbook.app.core.common.locale.AppLocaleHelper

private val LocalFarmColors = staticCompositionLocalOf { LightFarmColors }
private val LocalFarmTypography = staticCompositionLocalOf { farmTypography() }
private val LocalFarmShapes = staticCompositionLocalOf { FarmShapes() }
private val LocalFarmSpacing = staticCompositionLocalOf { FarmSpacing() }
private val LocalFormatConfig = staticCompositionLocalOf { FormatConfig() }

/**
 * Central design system accessor exposed inside [FarmBookTheme].
 */
object FarmTheme {
    val colors: FarmColors
        @Composable
        @ReadOnlyComposable
        get() = LocalFarmColors.current

    val typography: FarmTypography
        @Composable
        @ReadOnlyComposable
        get() = LocalFarmTypography.current

    val shapes: FarmShapes
        @Composable
        @ReadOnlyComposable
        get() = LocalFarmShapes.current

    val spacing: FarmSpacing
        @Composable
        @ReadOnlyComposable
        get() = LocalFarmSpacing.current

    val formatConfig: FormatConfig
        @Composable
        @ReadOnlyComposable
        get() = LocalFormatConfig.current

    @Composable
    @ReadOnlyComposable
    fun projectAccent(type: ProjectModuleType): ProjectAccent = colors.projectAccent(type)
}

/**
 * Field Instrument theme with custom tokens, tabular figures, high-sun mode, and opt-in dynamic color.
 */
@Composable
fun FarmBookTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    highSunMode: Boolean = false,
    dynamicColor: Boolean = false,
    isBangla: Boolean = AppLocaleHelper.isBanglaConfiguration(LocalConfiguration.current),
    formatConfig: FormatConfig = FormatConfig(isBangla = isBangla),
    content: @Composable () -> Unit
) {
    val farmColors = when {
        highSunMode && !darkTheme -> HighSunFarmColors
        darkTheme -> DarkFarmColors
        else -> LightFarmColors
    }
    val typography = farmTypography(highSun = highSunMode, isBangla = isBangla)
    val shapes = FarmShapes()
    val spacing = FarmSpacing()

    val materialScheme: ColorScheme = if (dynamicColor &&
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    ) {
        val context = LocalContext.current
        if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
    } else {
        farmColors.toMaterialColorScheme()
    }

    CompositionLocalProvider(
        LocalFarmColors provides farmColors,
        LocalFarmTypography provides typography,
        LocalFarmShapes provides shapes,
        LocalFarmSpacing provides spacing,
        LocalFormatConfig provides formatConfig
    ) {
        MaterialTheme(
            colorScheme = materialScheme,
            typography = typography.toMaterialTypography(),
            shapes = shapes.toMaterialShapes(),
            content = content
        )
    }
}

private fun FarmColors.toMaterialColorScheme(): ColorScheme = if (isDark) {
    darkColorScheme(
        primary = brand,
        onPrimary = onBrand,
        primaryContainer = surfaceAlt,
        onPrimaryContainer = ink,
        secondary = brand,
        onSecondary = onBrand,
        secondaryContainer = brand,
        onSecondaryContainer = onBrand,
        background = bg,
        onBackground = ink,
        surface = surface,
        onSurface = ink,
        surfaceVariant = surfaceAlt,
        onSurfaceVariant = inkMuted,
        outline = line,
        outlineVariant = line,
        error = loss,
        onError = onBrand
    )
} else {
    lightColorScheme(
        primary = brand,
        onPrimary = onBrand,
        primaryContainer = surfaceAlt,
        onPrimaryContainer = ink,
        secondary = brand,
        onSecondary = onBrand,
        secondaryContainer = brand,
        onSecondaryContainer = onBrand,
        background = bg,
        onBackground = ink,
        surface = surface,
        onSurface = ink,
        surfaceVariant = surfaceAlt,
        onSurfaceVariant = inkMuted,
        outline = line,
        outlineVariant = line,
        error = loss,
        onError = onBrand
    )
}
