package com.farmbook.app.core.designsystem.icon

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.farmbook.app.R
import com.farmbook.app.core.designsystem.theme.FarmBookTheme
import com.farmbook.app.core.designsystem.theme.FarmTheme
import com.farmbook.app.core.designsystem.theme.ProjectModuleType

/**
 * Custom 2dp rounded-stroke geometric glyph matching each farm project type.
 */
@Composable
fun ProjectGlyph(
    type: ProjectModuleType,
    modifier: Modifier = Modifier,
    size: Dp = 24.dp,
    tint: Color = FarmTheme.projectAccent(type).accent
) {
    val label = stringResource(
        when (type) {
            ProjectModuleType.COW -> R.string.cd_project_glyph_cow
            ProjectModuleType.POULTRY -> R.string.cd_project_glyph_poultry
            ProjectModuleType.FISH -> R.string.cd_project_glyph_fish
            ProjectModuleType.CROP -> R.string.cd_project_glyph_crop
        }
    )
    Canvas(
        modifier = modifier
            .size(size)
            .semantics { contentDescription = label }
    ) {
        val strokeWidth = (this.size.minDimension / 12f).coerceAtLeast(2.dp.toPx())
        val stroke = Stroke(width = strokeWidth, cap = StrokeCap.Round, join = StrokeJoin.Round)
        val w = this.size.width
        val h = this.size.height

        when (type) {
            ProjectModuleType.COW -> drawCowGlyph(w, h, tint, stroke)
            ProjectModuleType.POULTRY -> drawPoultryGlyph(w, h, tint, stroke)
            ProjectModuleType.FISH -> drawFishGlyph(w, h, tint, stroke)
            ProjectModuleType.CROP -> drawCropGlyph(w, h, tint, stroke)
        }
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawCowGlyph(
    w: Float,
    h: Float,
    tint: Color,
    stroke: Stroke
) {
    // Symmetric horned cow head + muzzle
    val head = Path().apply {
        moveTo(w * 0.28f, h * 0.30f)
        lineTo(w * 0.72f, h * 0.30f)
        lineTo(w * 0.78f, h * 0.62f)
        quadraticTo(w * 0.76f, h * 0.84f, w * 0.50f, h * 0.84f)
        quadraticTo(w * 0.24f, h * 0.84f, w * 0.22f, h * 0.62f)
        close()
    }
    drawPath(head, color = tint, style = stroke)

    val horns = Path().apply {
        moveTo(w * 0.28f, h * 0.30f)
        quadraticTo(w * 0.14f, h * 0.24f, w * 0.18f, h * 0.12f)
        moveTo(w * 0.72f, h * 0.30f)
        quadraticTo(w * 0.86f, h * 0.24f, w * 0.82f, h * 0.12f)
    }
    drawPath(horns, color = tint, style = stroke)

    // Ears
    drawLine(
        tint,
        Offset(w * 0.26f, h * 0.40f),
        Offset(w * 0.12f, h * 0.44f),
        stroke.width,
        StrokeCap.Round
    )
    drawLine(
        tint,
        Offset(w * 0.74f, h * 0.40f),
        Offset(w * 0.88f, h * 0.44f),
        stroke.width,
        StrokeCap.Round
    )

    // Muzzle divider + nostrils
    drawLine(
        tint,
        Offset(w * 0.30f, h * 0.64f),
        Offset(w * 0.70f, h * 0.64f),
        stroke.width * 0.8f,
        StrokeCap.Round
    )
    drawCircle(tint, radius = w * 0.045f, center = Offset(w * 0.40f, h * 0.73f))
    drawCircle(tint, radius = w * 0.045f, center = Offset(w * 0.60f, h * 0.73f))
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawPoultryGlyph(
    w: Float,
    h: Float,
    tint: Color,
    stroke: Stroke
) {
    // Hen profile: comb, head, beak, rounded breast
    val body = Path().apply {
        moveTo(w * 0.34f, h * 0.36f)
        quadraticTo(w * 0.34f, h * 0.20f, w * 0.48f, h * 0.20f)
        quadraticTo(w * 0.60f, h * 0.20f, w * 0.62f, h * 0.36f)
        lineTo(w * 0.78f, h * 0.46f)
        quadraticTo(w * 0.80f, h * 0.82f, w * 0.46f, h * 0.82f)
        quadraticTo(w * 0.20f, h * 0.82f, w * 0.22f, h * 0.56f)
        quadraticTo(w * 0.24f, h * 0.42f, w * 0.34f, h * 0.36f)
    }
    drawPath(body, color = tint, style = stroke)
    // Beak & comb
    val beak = Path().apply {
        moveTo(w * 0.34f, h * 0.34f)
        lineTo(w * 0.20f, h * 0.39f)
        lineTo(w * 0.34f, h * 0.44f)
    }
    drawPath(beak, color = tint, style = stroke)
    drawLine(
        tint,
        Offset(w * 0.44f, h * 0.14f),
        Offset(w * 0.44f, h * 0.20f),
        stroke.width,
        StrokeCap.Round
    )
    drawLine(
        tint,
        Offset(w * 0.52f, h * 0.15f),
        Offset(w * 0.51f, h * 0.21f),
        stroke.width,
        StrokeCap.Round
    )
    drawCircle(tint, radius = w * 0.045f, center = Offset(w * 0.43f, h * 0.32f))
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawFishGlyph(
    w: Float,
    h: Float,
    tint: Color,
    stroke: Stroke
) {
    // Sleek geometric fish + tail fin + eye
    val body = Path().apply {
        moveTo(w * 0.16f, h * 0.50f)
        quadraticTo(w * 0.42f, h * 0.22f, w * 0.70f, h * 0.44f)
        lineTo(w * 0.86f, h * 0.30f)
        lineTo(w * 0.86f, h * 0.70f)
        lineTo(w * 0.70f, h * 0.56f)
        quadraticTo(w * 0.42f, h * 0.78f, w * 0.16f, h * 0.50f)
        close()
    }
    drawPath(body, color = tint, style = stroke)
    drawCircle(tint, radius = w * 0.045f, center = Offset(w * 0.34f, h * 0.47f))
    drawArc(
        color = tint,
        startAngle = -55f,
        sweepAngle = 110f,
        useCenter = false,
        topLeft = Offset(w * 0.42f, h * 0.38f),
        size = Size(w * 0.14f, h * 0.24f),
        style = stroke
    )
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawCropGlyph(
    w: Float,
    h: Float,
    tint: Color,
    stroke: Stroke
) {
    // Sprouting stem with twin leaves and soil baseline
    drawLine(
        tint,
        Offset(w * 0.50f, h * 0.82f),
        Offset(w * 0.50f, h * 0.32f),
        stroke.width,
        StrokeCap.Round
    )
    drawLine(
        tint,
        Offset(w * 0.26f, h * 0.84f),
        Offset(w * 0.74f, h * 0.84f),
        stroke.width,
        StrokeCap.Round
    )

    val leftLeaf = Path().apply {
        moveTo(w * 0.50f, h * 0.56f)
        quadraticTo(w * 0.20f, h * 0.56f, w * 0.20f, h * 0.28f)
        quadraticTo(w * 0.48f, h * 0.26f, w * 0.50f, h * 0.56f)
    }
    val rightLeaf = Path().apply {
        moveTo(w * 0.50f, h * 0.44f)
        quadraticTo(w * 0.80f, h * 0.44f, w * 0.80f, h * 0.18f)
        quadraticTo(w * 0.52f, h * 0.16f, w * 0.50f, h * 0.44f)
    }
    drawPath(leftLeaf, color = tint, style = stroke)
    drawPath(rightLeaf, color = tint, style = stroke)
}

@Preview(showBackground = true)
@Composable
private fun ProjectGlyphsPreview() {
    FarmBookTheme {
        Row(
            modifier = Modifier.padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            ProjectModuleType.entries.forEach { type ->
                ProjectGlyph(type = type, size = 32.dp)
            }
        }
    }
}
