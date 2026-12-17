package com.farmbook.app.feature.cow

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.farmbook.app.R
import com.farmbook.app.core.common.units.LengthUnit
import com.farmbook.app.core.common.units.UnitConversions
import com.farmbook.app.core.common.units.WeightUnit
import com.farmbook.app.core.designsystem.component.ChartPeriod
import com.farmbook.app.core.designsystem.component.ChartTableRow
import com.farmbook.app.core.designsystem.theme.FarmTheme
import com.farmbook.app.core.designsystem.theme.ProjectModuleType
import com.farmbook.app.domain.formulas.CowFormulas
import com.farmbook.app.domain.model.Animal
import com.farmbook.app.domain.model.AnimalWeight
import com.farmbook.app.domain.model.TargetCurve
import com.farmbook.app.domain.model.WeightMethod
import java.time.LocalDate
import kotlin.math.abs

fun filterWeightsForPeriod(
    weights: List<AnimalWeight>,
    period: ChartPeriod,
    today: LocalDate = LocalDate.now()
): List<AnimalWeight> {
    val cutoff = when (period) {
        ChartPeriod.D7 -> today.minusDays(7)
        ChartPeriod.D30 -> today.minusDays(30)
        ChartPeriod.D90 -> today.minusDays(90)
        ChartPeriod.Y1 -> today.minusYears(1)
        ChartPeriod.ALL -> null
    } ?: return weights
    val filtered = weights.filter { !it.date.isBefore(cutoff) }
    return if (filtered.size >= 2) filtered else weights.takeLast(6)
}

fun buildWeightTableRows(
    weights: List<AnimalWeight>,
    weightUnit: WeightUnit,
    lengthUnit: LengthUnit
): List<ChartTableRow> = weights.sortedByDescending { it.date }.map { record ->
    val methodText = if (record.method == WeightMethod.TAPE) "Tape" else "Scale"
    val girth = record.heartGirthCm?.let { "HG ${CowFormatters.formatLength(it, lengthUnit)}" }
    ChartTableRow(
        label = "${CowFormatters.formatFullDate(record.date)} · $methodText",
        primaryValue = CowFormatters.formatWeight(record.weightKg, weightUnit),
        secondaryValue = girth
    )
}

private data class GrowthChartSpec(
    val sorted: List<AnimalWeight>,
    val bands: List<ClosedFloatingPointRange<Double>?>,
    val minKg: Double,
    val maxKg: Double,
    val startEpoch: Long,
    val endEpoch: Long,
    val projectionDate: LocalDate?
)

private fun buildGrowthChartSpec(
    animal: Animal,
    weights: List<AnimalWeight>,
    targetCurves: List<TargetCurve>,
    projectedTargetDate: LocalDate?
): GrowthChartSpec {
    val sorted = weights.sortedBy { it.date }
    val bands = sorted.map { w ->
        val ageMonths = animal.dob?.let { CowFormulas.animalAgeMonths(it, w.date) }
        if (ageMonths != null) {
            CowFormulas.targetBandAtAgeMonths(targetCurves, ageMonths, animal.mode.name)
        } else {
            animal.targetWeightKg?.let { t -> (t * 0.92)..(t * 1.08) }
        }
    }
    val allValues = buildList {
        sorted.forEach { add(it.weightKg) }
        bands.filterNotNull().forEach {
            add(it.start)
            add(it.endInclusive)
        }
        animal.targetWeightKg?.let { add(it) }
    }
    val minKg = ((allValues.minOrNull() ?: 0.0) * 0.92).coerceAtLeast(0.0)
    val maxKg = ((allValues.maxOrNull() ?: 100.0) * 1.06).coerceAtLeast(minKg + 10.0)
    val startEpoch = sorted.first().date.toEpochDay()
    val lastDataEpoch = sorted.last().date.toEpochDay()
    val validProj = projectedTargetDate?.takeIf {
        animal.targetWeightKg != null && it.isAfter(sorted.last().date)
    }
    val endEpoch = if (validProj != null) {
        maxOf(lastDataEpoch + 1, validProj.toEpochDay())
    } else {
        maxOf(startEpoch + 1, lastDataEpoch)
    }
    return GrowthChartSpec(sorted, bands, minKg, maxKg, startEpoch, endEpoch, validProj)
}

/**
 * Custom Canvas chart distinguishing Scale (solid dots) vs Tape (amber hollow rings),
 * shaded target growth curve band, and dotted projection line toward target weight.
 */
@Composable
fun CattleGrowthChart(
    animal: Animal,
    weights: List<AnimalWeight>,
    targetCurves: List<TargetCurve>,
    projectedTargetDate: LocalDate?,
    weightUnit: WeightUnit,
    modifier: Modifier = Modifier
) {
    if (weights.isEmpty()) return
    val spec = remember(animal, weights, targetCurves, projectedTargetDate) {
        buildGrowthChartSpec(animal, weights, targetCurves, projectedTargetDate)
    }
    var selectedIdx by remember(spec.sorted) { mutableStateOf<Int?>(null) }

    val cowAccent = FarmTheme.projectAccent(ProjectModuleType.COW).accent
    val tapeColor = FarmTheme.colors.warn
    val projectionColor = FarmTheme.colors.gain
    val summaryDesc = "${animal.tag} ${CowFormatters.formatWeight(spec.sorted.last().weightKg, weightUnit)}"

    Column(modifier = modifier.fillMaxWidth()) {
        SelectedPointCallout(
            record = selectedIdx?.let { spec.sorted.getOrNull(it) },
            weightUnit = weightUnit
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            YAxisLabels(spec.minKg, spec.maxKg, weightUnit)
            GrowthCanvas(
                animal = animal,
                spec = spec,
                selectedIdx = selectedIdx,
                cowAccent = cowAccent,
                tapeColor = tapeColor,
                projectionColor = projectionColor,
                summaryDesc = summaryDesc,
                onSelectIndex = { idx -> selectedIdx = if (idx == selectedIdx) null else idx },
                modifier = Modifier
                    .weight(1f)
                    .height(190.dp)
            )
        }
        Spacer(modifier = Modifier.height(4.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(
                text = CowFormatters.formatShortDate(spec.sorted.first().date),
                style = FarmTheme.typography.caption,
                color = FarmTheme.colors.inkMuted
            )
            val endLabelDate = spec.projectionDate ?: spec.sorted.last().date
            Text(
                text = CowFormatters.formatShortDate(endLabelDate),
                style = FarmTheme.typography.caption,
                color = FarmTheme.colors.inkMuted
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        GrowthChartLegend(
            scaleColor = cowAccent,
            tapeColor = tapeColor,
            bandColor = cowAccent.copy(alpha = 0.25f),
            projectedColor = projectionColor,
            showProjected = spec.projectionDate != null
        )
    }
}

@Composable
private fun SelectedPointCallout(record: AnimalWeight?, weightUnit: WeightUnit) {
    if (record == null) return
    Box(
        modifier = Modifier
            .padding(bottom = 6.dp)
            .clip(FarmTheme.shapes.chip)
            .background(FarmTheme.colors.surfaceAlt)
            .padding(horizontal = 10.dp, vertical = 4.dp)
    ) {
        val methodRes = if (record.method == WeightMethod.TAPE) {
            R.string.cow_method_tape
        } else {
            R.string.cow_method_scale
        }
        val methodLabel = stringResource(methodRes)
        val dateText = CowFormatters.formatShortDate(record.date)
        val weightText = CowFormatters.formatWeight(record.weightKg, weightUnit)
        Text(
            text = "$dateText · $weightText ($methodLabel)",
            style = FarmTheme.typography.numericLabel,
            color = FarmTheme.colors.ink
        )
    }
}

@Composable
private fun YAxisLabels(minKg: Double, maxKg: Double, weightUnit: WeightUnit) {
    val midKg = (minKg + maxKg) / 2.0
    Column(
        modifier = Modifier
            .height(190.dp)
            .padding(end = 6.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = "%.0f".format(UnitConversions.weightFromKg(maxKg, weightUnit)),
            style = FarmTheme.typography.caption,
            color = FarmTheme.colors.inkMuted
        )
        Text(
            text = "%.0f".format(UnitConversions.weightFromKg(midKg, weightUnit)),
            style = FarmTheme.typography.caption,
            color = FarmTheme.colors.inkMuted
        )
        Text(
            text = "%.0f ${weightUnit.symbol}".format(UnitConversions.weightFromKg(minKg, weightUnit)),
            style = FarmTheme.typography.caption,
            color = FarmTheme.colors.inkMuted
        )
    }
}

@Composable
private fun GrowthCanvas(
    animal: Animal,
    spec: GrowthChartSpec,
    selectedIdx: Int?,
    cowAccent: Color,
    tapeColor: Color,
    projectionColor: Color,
    summaryDesc: String,
    onSelectIndex: (Int?) -> Unit,
    modifier: Modifier = Modifier
) {
    val surfaceColor = FarmTheme.colors.surface
    val gridColor = FarmTheme.colors.line
    val bandFill = cowAccent.copy(alpha = 0.14f)
    var pointOffsets by remember { mutableStateOf<List<Offset>>(emptyList()) }

    Canvas(
        modifier = modifier
            .semantics { contentDescription = summaryDesc }
            .pointerInput(spec.sorted, pointOffsets) {
                detectTapGestures { tap ->
                    if (pointOffsets.isNotEmpty()) {
                        val nearest = pointOffsets.indices.minByOrNull { abs(pointOffsets[it].x - tap.x) }
                        onSelectIndex(nearest)
                    }
                }
            }
    ) {
        val pad = 10.dp.toPx()
        val usableW = (size.width - pad * 2).coerceAtLeast(1f)
        val usableH = (size.height - pad * 2).coerceAtLeast(1f)
        val epochSpan = (spec.endEpoch - spec.startEpoch).coerceAtLeast(1L).toFloat()
        val weightSpan = (spec.maxKg - spec.minKg).coerceAtLeast(1.0)
        fun xForEpoch(epoch: Long): Float = pad + ((epoch - spec.startEpoch).toFloat() / epochSpan) * usableW
        fun yForKg(kg: Double): Float = pad + (1f - ((kg - spec.minKg) / weightSpan).toFloat()) * usableH

        drawGridLines(pad, usableH, gridColor)
        drawTargetBandPath(spec, bandFill, ::xForEpoch, ::yForKg)
        drawTargetAndProjectionLines(animal, spec, pad, projectionColor, ::xForEpoch, ::yForKg)

        val pts = spec.sorted.map { Offset(xForEpoch(it.date.toEpochDay()), yForKg(it.weightKg)) }
        pointOffsets = pts
        drawActualSeriesAndMarkers(pts, spec.sorted, selectedIdx, cowAccent, tapeColor, surfaceColor)
    }
}

private fun DrawScope.drawGridLines(pad: Float, usableH: Float, gridColor: Color) {
    listOf(0f, 0.5f, 1f).forEach { fraction ->
        val y = pad + fraction * usableH
        drawLine(
            color = gridColor.copy(alpha = 0.45f),
            start = Offset(pad, y),
            end = Offset(size.width - pad, y),
            strokeWidth = 1.dp.toPx()
        )
    }
}

private fun DrawScope.drawTargetBandPath(
    spec: GrowthChartSpec,
    bandFill: Color,
    xForEpoch: (Long) -> Float,
    yForKg: (Double) -> Float
) {
    val validIndices = spec.bands.indices.filter { spec.bands[it] != null }
    if (validIndices.size < 2) return
    val bandPath = Path()
    val firstBand = spec.bands[validIndices.first()]!!
    bandPath.moveTo(xForEpoch(spec.sorted[validIndices.first()].date.toEpochDay()), yForKg(firstBand.endInclusive))
    validIndices.drop(1).forEach { idx ->
        val band = spec.bands[idx]!!
        bandPath.lineTo(xForEpoch(spec.sorted[idx].date.toEpochDay()), yForKg(band.endInclusive))
    }
    validIndices.reversed().forEach { idx ->
        val band = spec.bands[idx]!!
        bandPath.lineTo(xForEpoch(spec.sorted[idx].date.toEpochDay()), yForKg(band.start))
    }
    bandPath.close()
    drawPath(bandPath, color = bandFill)
}

private fun DrawScope.drawTargetAndProjectionLines(
    animal: Animal,
    spec: GrowthChartSpec,
    pad: Float,
    projectionColor: Color,
    xForEpoch: (Long) -> Float,
    yForKg: (Double) -> Float
) {
    val dashEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)
    val targetKg = animal.targetWeightKg ?: return
    val targetY = yForKg(targetKg)
    drawLine(
        color = projectionColor.copy(alpha = 0.55f),
        start = Offset(pad, targetY),
        end = Offset(size.width - pad, targetY),
        strokeWidth = 1.5.dp.toPx(),
        pathEffect = dashEffect
    )
    val projDate = spec.projectionDate ?: return
    val lastRec = spec.sorted.lastOrNull() ?: return
    val lastPt = Offset(xForEpoch(lastRec.date.toEpochDay()), yForKg(lastRec.weightKg))
    val projPt = Offset(xForEpoch(projDate.toEpochDay()), targetY)
    drawLine(
        color = projectionColor,
        start = lastPt,
        end = projPt,
        strokeWidth = 2.dp.toPx(),
        pathEffect = dashEffect
    )
    drawCircle(color = projectionColor, radius = 4.dp.toPx(), center = projPt)
}

private fun DrawScope.drawActualSeriesAndMarkers(
    pts: List<Offset>,
    sorted: List<AnimalWeight>,
    selectedIdx: Int?,
    cowAccent: Color,
    tapeColor: Color,
    surfaceColor: Color
) {
    if (pts.size >= 2) {
        val linePath = Path().apply {
            moveTo(pts.first().x, pts.first().y)
            pts.drop(1).forEach { lineTo(it.x, it.y) }
        }
        drawPath(
            path = linePath,
            color = cowAccent,
            style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
    }
    pts.forEachIndexed { idx, offset ->
        val isTape = sorted[idx].method == WeightMethod.TAPE
        val radius = if (idx == selectedIdx) 6.5.dp.toPx() else 4.5.dp.toPx()
        if (isTape) {
            drawCircle(color = surfaceColor, radius = radius, center = offset)
            drawCircle(color = tapeColor, radius = radius, center = offset, style = Stroke(width = 2.2.dp.toPx()))
        } else {
            drawCircle(color = cowAccent, radius = radius, center = offset)
        }
    }
}

@Composable
private fun GrowthChartLegend(
    scaleColor: Color,
    tapeColor: Color,
    bandColor: Color,
    projectedColor: Color,
    showProjected: Boolean
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        LegendDot(color = scaleColor, hollow = false, label = stringResource(R.string.animal_legend_scale))
        LegendDot(color = tapeColor, hollow = true, label = stringResource(R.string.animal_legend_tape))
        LegendDot(color = bandColor, hollow = false, label = stringResource(R.string.animal_legend_target))
        if (showProjected) {
            LegendDot(color = projectedColor, hollow = false, label = stringResource(R.string.animal_legend_projected))
        }
    }
}

@Composable
private fun LegendDot(color: Color, hollow: Boolean, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        if (hollow) {
            Canvas(modifier = Modifier.size(10.dp)) {
                drawCircle(color = color, radius = size.minDimension / 2f - 1f, style = Stroke(width = 2.dp.toPx()))
            }
        } else {
            Box(
                modifier = Modifier
                    .size(9.dp)
                    .clip(CircleShape)
                    .background(color)
            )
        }
        Text(text = label, style = FarmTheme.typography.caption, color = FarmTheme.colors.inkMuted)
    }
}
