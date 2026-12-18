package com.farmbook.app.feature.fish

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.farmbook.app.R
import com.farmbook.app.core.common.format.AppFormatter
import com.farmbook.app.core.common.format.temperatureFromC
import com.farmbook.app.core.common.units.TemperatureUnit
import com.farmbook.app.core.designsystem.theme.FarmTheme
import com.farmbook.app.core.designsystem.theme.ProjectModuleType
import com.farmbook.app.domain.model.SafeRange
import com.farmbook.app.domain.model.WaterQuality

enum class WaterMetric(val paramKey: String) {
    DO("do"),
    PH("ph"),
    TEMP("temp"),
    AMMONIA("ammonia")
}

@Composable
fun WaterMetric.localizedLabel(tempUnit: TemperatureUnit): String = when (this) {
    WaterMetric.DO -> stringResource(R.string.fish_metric_do_unit)
    WaterMetric.PH -> stringResource(R.string.fish_metric_ph)
    WaterMetric.TEMP -> stringResource(R.string.fish_metric_temp_unit, tempUnit.symbol)
    WaterMetric.AMMONIA -> stringResource(R.string.fish_metric_ammonia_unit)
}

fun extractWaterMetricValue(
    water: WaterQuality,
    metric: WaterMetric,
    tempUnit: TemperatureUnit = TemperatureUnit.CELSIUS
): Double? = when (metric) {
    WaterMetric.DO -> water.doMgL
    WaterMetric.PH -> water.ph
    WaterMetric.TEMP -> water.tempC?.let { temperatureFromC(it, tempUnit) }
    WaterMetric.AMMONIA -> water.ammoniaMgL
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WaterSafeBandChart(
    tests: List<WaterQuality>,
    safeRanges: List<SafeRange>,
    selectedMetric: WaterMetric,
    onSelectMetric: (WaterMetric) -> Unit,
    modifier: Modifier = Modifier,
    tempUnit: TemperatureUnit = TemperatureUnit.CELSIUS
) {
    val cfg = FarmTheme.formatConfig
    val rawRange = safeRanges.firstOrNull { it.parameter.equals(selectedMetric.paramKey, true) }
    val range = if (rawRange != null && selectedMetric == WaterMetric.TEMP) {
        rawRange.copy(
            minOk = temperatureFromC(rawRange.minOk, tempUnit),
            maxOk = temperatureFromC(rawRange.maxOk, tempUnit)
        )
    } else {
        rawRange
    }
    val points = tests.mapNotNull { t -> extractWaterMetricValue(t, selectedMetric, tempUnit) }
    val fishAccent = FarmTheme.projectAccent(ProjectModuleType.FISH).accent
    val safeColor = FarmTheme.colors.gain
    val warnColor = FarmTheme.colors.loss

    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs),
            verticalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs)
        ) {
            WaterMetric.entries.forEach { metric ->
                FilterChip(
                    selected = selectedMetric == metric,
                    onClick = { onSelectMetric(metric) },
                    label = { Text(metric.localizedLabel(tempUnit)) }
                )
            }
        }
        if (points.isEmpty()) return@Column

        val minAll = minOf(points.minOrNull() ?: 0.0, range?.minOk ?: 0.0)
        val maxAll = maxOf(points.maxOrNull() ?: 10.0, range?.maxOk ?: 10.0)
        val span = (maxAll - minAll).coerceAtLeast(1.0)
        val minPlot = (minAll - span * 0.15).coerceAtLeast(0.0)
        val maxPlot = maxAll + span * 0.15

        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(
                modifier = Modifier
                    .height(160.dp)
                    .padding(end = 6.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    AppFormatter.formatNumber(maxPlot, decimals = 1, config = cfg, southAsianGrouping = false),
                    style = FarmTheme.typography.caption,
                    color = FarmTheme.colors.inkMuted
                )
                Text(
                    AppFormatter.formatNumber(minPlot, decimals = 1, config = cfg, southAsianGrouping = false),
                    style = FarmTheme.typography.caption,
                    color = FarmTheme.colors.inkMuted
                )
            }
            Canvas(
                modifier = Modifier
                    .weight(1f)
                    .height(160.dp)
            ) {
                drawSafeBandAndPoints(points, range, minPlot, maxPlot, fishAccent, safeColor, warnColor)
            }
        }
    }
}

private fun DrawScope.drawSafeBandAndPoints(
    points: List<Double>,
    range: SafeRange?,
    minPlot: Double,
    maxPlot: Double,
    lineColor: Color,
    safeColor: Color,
    warnColor: Color
) {
    val pad = 10.dp.toPx()
    val w = (size.width - pad * 2).coerceAtLeast(1f)
    val h = (size.height - pad * 2).coerceAtLeast(1f)
    val plotSpan = (maxPlot - minPlot).coerceAtLeast(0.1)
    fun yFor(v: Double): Float = pad + (1f - ((v - minPlot) / plotSpan).toFloat()) * h

    if (range != null) {
        val topY = yFor(range.maxOk.coerceIn(minPlot, maxPlot))
        val botY = yFor(range.minOk.coerceIn(minPlot, maxPlot))
        drawRect(
            color = safeColor.copy(alpha = 0.16f),
            topLeft = Offset(pad, topY),
            size = Size(w, (botY - topY).coerceAtLeast(2f))
        )
    }

    val denom = (points.size - 1).coerceAtLeast(1).toFloat()
    val offsets = points.mapIndexed { idx, v ->
        val x = if (points.size == 1) pad + w / 2f else pad + (idx / denom) * w
        Offset(x, yFor(v))
    }
    if (offsets.size >= 2) {
        val path = Path().apply {
            moveTo(offsets.first().x, offsets.first().y)
            offsets.drop(1).forEach { lineTo(it.x, it.y) }
        }
        drawPath(
            path,
            color = lineColor,
            style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
    }
    offsets.forEachIndexed { idx, pt ->
        val inRange = range == null || points[idx] in range.minOk..range.maxOk
        drawCircle(color = if (inRange) safeColor else warnColor, radius = 5.dp.toPx(), center = pt)
    }
}
