package com.farmbook.app.feature.crop

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.farmbook.app.R
import com.farmbook.app.core.common.format.AppFormatter
import com.farmbook.app.core.common.format.DateStyle
import com.farmbook.app.core.designsystem.theme.FarmTheme
import com.farmbook.app.core.designsystem.theme.ProjectModuleType
import com.farmbook.app.domain.model.CropStage
import com.farmbook.app.domain.model.Rainfall
import com.farmbook.app.domain.model.SoilTest
import com.farmbook.app.feature.common.labelRes

@Composable
fun StageProgressBar(
    currentStage: CropStage,
    modifier: Modifier = Modifier,
    onSelectStage: ((CropStage) -> Unit)? = null
) {
    val accent = FarmTheme.projectAccent(ProjectModuleType.CROP).accent
    val inactiveTrack = FarmTheme.colors.surfaceAlt
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            CropStage.entries.forEach { stage ->
                val active = stage.stepIndex <= currentStage.stepIndex
                val stepModifier = Modifier
                    .weight(1f)
                    .height(8.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(if (active) accent else inactiveTrack)
                    .let { base ->
                        if (onSelectStage != null) base.clickable { onSelectStage(stage) } else base
                    }
                Box(modifier = stepModifier)
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            CropStage.entries.forEach { stage ->
                val isCurrent = stage == currentStage
                Text(
                    text = stringResource(stage.labelRes()),
                    style = FarmTheme.typography.caption,
                    color = if (isCurrent) accent else FarmTheme.colors.inkMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun RainfallBarChart(rainfalls: List<Rainfall>, modifier: Modifier = Modifier) {
    val cfg = FarmTheme.formatConfig
    val recent = rainfalls.takeLast(14)
    if (recent.isEmpty()) return
    val cropColor = FarmTheme.projectAccent(ProjectModuleType.CROP).accent
    val gridColor = FarmTheme.colors.line
    val maxMm = (recent.maxOfOrNull { it.mm } ?: 10.0).coerceAtLeast(10.0)

    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(
                modifier = Modifier
                    .height(140.dp)
                    .padding(end = 6.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    stringResource(
                        R.string.crop_rainfall_mm_fmt,
                        AppFormatter.formatNumber(maxMm, decimals = 0, config = cfg)
                    ),
                    style = FarmTheme.typography.caption,
                    color = FarmTheme.colors.inkMuted
                )
                Text(
                    stringResource(
                        R.string.crop_rainfall_mm_fmt,
                        AppFormatter.formatNumber(0, decimals = 0, config = cfg)
                    ),
                    style = FarmTheme.typography.caption,
                    color = FarmTheme.colors.inkMuted
                )
            }
            Canvas(
                modifier = Modifier
                    .weight(1f)
                    .height(140.dp)
            ) {
                drawLine(
                    color = gridColor,
                    start = Offset(0f, size.height - 2f),
                    end = Offset(size.width, size.height - 2f),
                    strokeWidth = 2f
                )
                val slot = size.width / recent.size.coerceAtLeast(1)
                val barW = (slot * 0.6f).coerceAtMost(32f)
                recent.forEachIndexed { idx, r ->
                    val frac = (r.mm / maxMm).toFloat().coerceIn(0.05f, 1f)
                    val h = size.height * frac
                    val x = idx * slot + (slot - barW) / 2f
                    drawRoundRect(
                        color = cropColor,
                        topLeft = Offset(x, size.height - h),
                        size = Size(barW, h),
                        cornerRadius = CornerRadius(6f, 6f)
                    )
                }
            }
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(
                AppFormatter.formatDate(recent.first().date, cfg, DateStyle.SHORT),
                style = FarmTheme.typography.caption,
                color = FarmTheme.colors.inkMuted
            )
            Text(
                AppFormatter.formatDate(recent.last().date, cfg, DateStyle.SHORT),
                style = FarmTheme.typography.caption,
                color = FarmTheme.colors.inkMuted
            )
        }
    }
}

@Composable
fun SoilNpkMiniBars(test: SoilTest, modifier: Modifier = Modifier) {
    val cfg = FarmTheme.formatConfig
    val cropColor = FarmTheme.projectAccent(ProjectModuleType.CROP).accent
    val track = FarmTheme.colors.surfaceAlt
    val metrics = listOf(
        Triple(stringResource(R.string.crop_soil_n_short), test.nKgHa, 200.0),
        Triple(stringResource(R.string.crop_soil_p_short), test.pKgHa, 60.0),
        Triple(stringResource(R.string.crop_soil_k_short), test.kKgHa, 150.0)
    )
    Row(modifier = modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        metrics.forEach { (label, valKgHa, refMax) ->
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                val formatted = valKgHa?.let { AppFormatter.formatNumber(it, decimals = 0, config = cfg) }
                    ?: AppFormatter.EM_DASH
                Text(
                    text = stringResource(R.string.crop_soil_npk_short, label, formatted),
                    style = FarmTheme.typography.caption,
                    color = FarmTheme.colors.inkMuted
                )
                val ratio = ((valKgHa ?: 0.0) / refMax).toFloat().coerceIn(0f, 1f)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(track)
                ) {
                    if (ratio > 0f) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(ratio)
                                .height(6.dp)
                                .clip(RoundedCornerShape(3.dp))
                                .background(cropColor)
                        )
                    }
                }
            }
        }
    }
}
