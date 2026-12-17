package com.farmbook.app.core.designsystem.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable

private val EmptyLightColorScheme = lightColorScheme()
private val EmptyDarkColorScheme = darkColorScheme()

/**
 * Empty placeholder theme for Phase 0; full Field Instrument tokens arrive in Phase 1.
 */
@Composable
fun FarmBookTheme(darkTheme: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) {
    val colorScheme = if (darkTheme) EmptyDarkColorScheme else EmptyLightColorScheme
    MaterialTheme(
        colorScheme = colorScheme,
        content = content
    )
}
