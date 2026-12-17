package com.farmbook.app.core.designsystem.theme

import androidx.compose.foundation.shape.CornerBasedShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.runtime.Immutable
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Spacing scale on a strict 4dp grid.
 */
@Immutable
data class FarmSpacing(
    val xxs: Dp = 4.dp,
    val xs: Dp = 8.dp,
    val sm: Dp = 12.dp,
    val md: Dp = 16.dp,
    val lg: Dp = 20.dp,
    val xl: Dp = 24.dp,
    val xxl: Dp = 32.dp,
    val xxxl: Dp = 40.dp,
    val screenPadding: Dp = 16.dp,
    val cardPadding: Dp = 16.dp,
    val minTouchTarget: Dp = 48.dp,
    val primaryActionHeight: Dp = 56.dp,
    val hairline: Dp = 1.dp
)

/**
 * Radius-with-meaning shapes from design spec section 4.
 */
@Immutable
data class FarmShapes(
    val input: CornerBasedShape = RoundedCornerShape(12.dp),
    val chip: CornerBasedShape = RoundedCornerShape(12.dp),
    val card: CornerBasedShape = RoundedCornerShape(20.dp),
    val sheet: CornerBasedShape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
    val pill: CornerBasedShape = RoundedCornerShape(50)
)

fun FarmShapes.toMaterialShapes(): Shapes = Shapes(
    extraSmall = chip,
    small = input,
    medium = card,
    large = sheet,
    extraLarge = sheet
)
