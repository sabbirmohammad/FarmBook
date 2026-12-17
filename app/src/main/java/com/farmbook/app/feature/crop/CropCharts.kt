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
import com.farmbook.app.core.designsystem.theme.FarmTheme
import com.farmbook.app.core.designsystem.theme.ProjectModuleType
import com.farmbook.app.domain.model.CropActivityType
import com.farmbook.app.domain.model.CropStage
import com.farmbook.app.domain.model.Rainfall
import com.farmbook.app.domain.model.ScoutingKind
import com.farmbook.app.domain.model.SoilTest
import java.time.format.DateTimeFormatter
import java.util.Locale

fun cropStageLabelRes(stage: CropStage): Int = when (stage) {
    CropStage.GERMINATION -> R.string.crop_stage_germination
    CropStage.VEGETATIVE -> R.string.crop_stage_vegetative
    CropStage.FLOWERING -> R.string.crop_stage_flowering
    CropStage.GRAIN_FILL -> R.string.crop_stage_grain_fill
    CropStage.MATURITY -> R.string.crop_stage_maturity
}

fun cropActivityLabelRes(type: CropActivityType): Int = when (type) {
    CropActivityType.LAND_PREP -> R.string.crop_type_land_prep
    CropActivityType.SOWING -> R.string.crop_type_sowing
    CropActivityType.IRRIGATION -> R.string.crop_type_irrigation
    CropActivityType.FERTILIZER -> R.string.crop_type_fertilizer
    CropActivityType.PESTICIDE -> R.string.crop_type_pesticide
    CropActivityType.HERBICIDE -> R.string.crop_type_herbicide
    CropActivityType.WEEDING -> R.string.crop_type_weeding
    CropActivityType.PRUNING -> R.string.crop_type_pruning
    CropActivityType.OTHER -> R.string.crop_type_other
}

fun scoutingKindLabelRes(kind: ScoutingKind): Int = when (kind) {
    ScoutingKind.PEST -> R.string.crop_scout_pest
    ScoutingKind.DISEASE -> R.string.crop_scout_disease
    ScoutingKind.WEED -> R.string.crop_scout_weed
    ScoutingKind.NUTRIENT -> R.string.crop_scout_nutrient
    ScoutingKind.OTHER -> R.string.crop_scout_other
}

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
                    text = stringResource(cropStageLabelRes(stage)),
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
    val recent = rainfalls.takeLast(14)
    if (recent.isEmpty()) return
    val cropColor = FarmTheme.projectAccent(ProjectModuleType.CROP).accent
    val gridColor = FarmTheme.colors.line
    val maxMm = (recent.maxOfOrNull { it.mm } ?: 10.0).coerceAtLeast(10.0)
    val fmt = DateTimeFormatter.ofPattern("d MMM")

    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(
                modifier = Modifier
                    .height(140.dp)
                    .padding(end = 6.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    String.format(Locale.US, "%.0f mm", maxMm),
                    style = FarmTheme.typography.caption,
                    color = FarmTheme.colors.inkMuted
                )
                Text("0 mm", style = FarmTheme.typography.caption, color = FarmTheme.colors.inkMuted)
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
                recent.first().date.format(fmt),
                style = FarmTheme.typography.caption,
                color = FarmTheme.colors.inkMuted
            )
            Text(
                recent.last().date.format(fmt),
                style = FarmTheme.typography.caption,
                color = FarmTheme.colors.inkMuted
            )
        }
    }
}

@Composable
fun SoilNpkMiniBars(test: SoilTest, modifier: Modifier = Modifier) {
    val cropColor = FarmTheme.projectAccent(ProjectModuleType.CROP).accent
    val track = FarmTheme.colors.surfaceAlt
    val metrics = listOf(
        Triple("N", test.nKgHa, 200.0),
        Triple("P", test.pKgHa, 60.0),
        Triple("K", test.kKgHa, 150.0)
    )
    Row(modifier = modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        metrics.forEach { (label, valKgHa, refMax) ->
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = valKgHa?.let { String.format(Locale.US, "%s %.0f", label, it) } ?: "$label —",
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
