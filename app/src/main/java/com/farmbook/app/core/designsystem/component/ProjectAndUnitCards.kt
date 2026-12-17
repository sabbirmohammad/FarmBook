package com.farmbook.app.core.designsystem.component

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.farmbook.app.R
import com.farmbook.app.core.designsystem.icon.ProjectGlyph
import com.farmbook.app.core.designsystem.theme.FarmBookTheme
import com.farmbook.app.core.designsystem.theme.FarmTheme
import com.farmbook.app.core.designsystem.theme.ProjectModuleType

/**
 * Project summary card with accent glyph, key KPI, 14-day sparkline, and monthly profit delta.
 */
@Composable
fun ProjectCard(
    name: String,
    type: ProjectModuleType,
    kpiLabel: String,
    kpiValue: String,
    sparklinePoints: List<Float>,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    deltaText: String? = null,
    deltaDirection: DeltaDirection = DeltaDirection.NEUTRAL,
    isActive: Boolean = true
) {
    val accent = FarmTheme.projectAccent(type)
    FarmCard(
        modifier = modifier,
        onClick = onClick
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(FarmTheme.spacing.sm)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(accent.accentSoft),
                contentAlignment = Alignment.Center
            ) {
                ProjectGlyph(type = type, size = 22.dp, tint = accent.accent)
            }
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = name,
                        style = FarmTheme.typography.sectionTitle,
                        color = FarmTheme.colors.ink,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(
                                if (isActive) FarmTheme.colors.gain else FarmTheme.colors.inkMuted
                            )
                    )
                }
                Text(
                    text = kpiLabel,
                    style = FarmTheme.typography.caption,
                    color = FarmTheme.colors.inkMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Spacer(modifier = Modifier.height(FarmTheme.spacing.sm))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = kpiValue,
                    style = FarmTheme.typography.kpi,
                    color = FarmTheme.colors.ink,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (!deltaText.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(6.dp))
                    DeltaPill(text = deltaText, direction = deltaDirection)
                }
            }
            Sparkline(
                points = sparklinePoints,
                lineColor = accent.accent,
                fillColor = accent.accent.copy(alpha = 0.10f),
                modifier = Modifier
                    .size(width = 88.dp, height = 38.dp)
                    .padding(start = FarmTheme.spacing.xs)
            )
        }
    }
}

/**
 * Clean 14-day sparkline with max 10% tinted fill under the line.
 */
@Composable
fun Sparkline(points: List<Float>, lineColor: Color, fillColor: Color, modifier: Modifier = Modifier) {
    val label = stringResource(R.string.cd_sparkline_trend)
    Canvas(
        modifier = modifier.semantics { contentDescription = label }
    ) {
        if (points.size < 2) {
            val y = size.height / 2f
            drawLine(
                color = lineColor.copy(alpha = 0.4f),
                start = Offset(0f, y),
                end = Offset(size.width, y),
                strokeWidth = 2.dp.toPx(),
                cap = StrokeCap.Round
            )
            return@Canvas
        }

        val min = points.minOrNull() ?: 0f
        val max = points.maxOrNull() ?: 1f
        val range = (max - min).takeIf { it > 0f } ?: 1f
        val pad = 2.dp.toPx()
        val usableW = size.width - pad * 2
        val usableH = size.height - pad * 2

        val linePath = Path()
        val fillPath = Path()
        points.forEachIndexed { index, value ->
            val x = pad + (index.toFloat() / (points.size - 1)) * usableW
            val norm = (value - min) / range
            val y = pad + (1f - norm) * usableH
            if (index == 0) {
                linePath.moveTo(x, y)
                fillPath.moveTo(x, size.height)
                fillPath.lineTo(x, y)
            } else {
                linePath.lineTo(x, y)
                fillPath.lineTo(x, y)
            }
            if (index == points.lastIndex) {
                fillPath.lineTo(x, size.height)
                fillPath.close()
            }
        }

        drawPath(path = fillPath, color = fillColor)
        drawPath(
            path = linePath,
            color = lineColor,
            style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
    }
}

/**
 * Unit card for an individual animal, poultry batch, fish pond, or crop plot.
 */
@Composable
fun UnitCard(
    title: String,
    subtitle: String,
    projectType: ProjectModuleType,
    metricValue: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    photoUri: String? = null,
    deltaText: String? = null,
    deltaDirection: DeltaDirection = DeltaDirection.NEUTRAL,
    dueChipText: String? = null,
    dueChipIsWarn: Boolean = false,
    vitalReadings: List<VitalReading> = emptyList()
) {
    val accent = FarmTheme.projectAccent(projectType)
    FarmCard(modifier = modifier, onClick = onClick) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(FarmTheme.spacing.sm)
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(accent.accentSoft),
                contentAlignment = Alignment.Center
            ) {
                if (!photoUri.isNullOrBlank()) {
                    AsyncImage(
                        model = photoUri,
                        contentDescription = title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                    )
                } else {
                    ProjectGlyph(type = projectType, size = 24.dp, tint = accent.accent)
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = FarmTheme.typography.sectionTitle,
                    color = FarmTheme.colors.ink,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = FarmTheme.typography.label,
                    color = FarmTheme.colors.inkMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = metricValue,
                    style = FarmTheme.typography.numericBody,
                    color = FarmTheme.colors.ink,
                    maxLines = 1
                )
                if (!deltaText.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(4.dp))
                    DeltaPill(text = deltaText, direction = deltaDirection)
                }
            }
        }

        if (vitalReadings.isNotEmpty()) {
            Spacer(modifier = Modifier.height(FarmTheme.spacing.sm))
            VitalStrip(readings = vitalReadings)
        }

        if (!dueChipText.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(FarmTheme.spacing.xs))
            val chipBg = if (dueChipIsWarn) FarmTheme.colors.warnSoft else FarmTheme.colors.surfaceAlt
            val chipFg = if (dueChipIsWarn) FarmTheme.colors.warn else FarmTheme.colors.inkMuted
            Box(
                modifier = Modifier
                    .clip(FarmTheme.shapes.chip)
                    .background(chipBg)
                    .padding(horizontal = 10.dp, vertical = 4.dp)
            ) {
                Text(
                    text = dueChipText,
                    style = FarmTheme.typography.caption,
                    color = chipFg,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun ProjectAndUnitCardsPreview() {
    FarmBookTheme {
        Column(
            modifier = Modifier
                .background(FarmTheme.colors.bg)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            ProjectCard(
                name = "Dairy & Fattening Barn",
                type = ProjectModuleType.COW,
                kpiLabel = "Net profit this month",
                kpiValue = "$1,840",
                sparklinePoints = listOf(10f, 12f, 11f, 14f, 15f, 14f, 18f),
                deltaText = "+14.2%",
                deltaDirection = DeltaDirection.GAIN,
                onClick = {}
            )
            UnitCard(
                title = "C-104 · Kali",
                subtitle = "Holstein · 18 mo",
                projectType = ProjectModuleType.COW,
                metricValue = "312.5 kg",
                deltaText = "+3.4 kg",
                deltaDirection = DeltaDirection.GAIN,
                dueChipText = "Weighing overdue 4d",
                dueChipIsWarn = true,
                onClick = {}
            )
        }
    }
}
