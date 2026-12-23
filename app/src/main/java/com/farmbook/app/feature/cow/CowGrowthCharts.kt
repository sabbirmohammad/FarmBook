package com.farmbook.app.feature.cow

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import com.farmbook.app.core.common.format.AppFormatter
import com.farmbook.app.core.common.format.DateStyle
import com.farmbook.app.core.common.format.FormatConfig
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

fun defaultCowTargetCurves(curves: List<TargetCurve>, projectId: String): List<TargetCurve> {
    val dairyPoints = listOf(0 to 38.0, 3 to 95.0, 6 to 155.0, 12 to 260.0, 18 to 360.0, 24 to 450.0, 36 to 520.0)
    val beefPoints = listOf(0 to 40.0, 6 to 165.0, 12 to 290.0, 18 to 410.0, 24 to 490.0)
    val defaults = dairyPoints.map { (m, kg) ->
        TargetCurve(
            id = "cow-curve-$projectId-dairy-$m",
            projectId = projectId,
            breedOrMode = "DAIRY",
            ageMonths = m,
            targetKg = kg
        )
    } + beefPoints.map { (m, kg) ->
        TargetCurve(
            id = "cow-curve-$projectId-beef-$m",
            projectId = projectId,
            breedOrMode = "BEEF",
            ageMonths = m,
            targetKg = kg
        )
    }
    if (curves.isEmpty()) return defaults
    val overridesByKey = curves.associateBy { it.breedOrMode.uppercase() to it.ageMonths }
    val merged = defaults.map { base ->
        overridesByKey[base.breedOrMode.uppercase() to base.ageMonths] ?: base
    }
    val baseKeys = merged.map { it.breedOrMode.uppercase() to it.ageMonths }.toSet()
    val extras = curves.filter { (it.breedOrMode.uppercase() to it.ageMonths) !in baseKeys }
    return (merged + extras).sortedWith(compareBy({ it.breedOrMode }, { it.ageMonths }))
}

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

@Composable
fun rememberWeightTableRows(
    weights: List<AnimalWeight>,
    weightUnit: WeightUnit,
    lengthUnit: LengthUnit,
    cfg: FormatConfig = FarmTheme.formatConfig
): List<ChartTableRow> {
    val tapeLabel = stringResource(R.string.cow_method_tape)
    val scaleLabel = stringResource(R.string.cow_method_scale)
    return weights.sortedByDescending { it.date }.map { record ->
        val methodText = if (record.method == WeightMethod.TAPE) tapeLabel else scaleLabel
        val girth = record.heartGirthCm?.let {
            stringResource(R.string.cow_hg_short, AppFormatter.formatLength(it, lengthUnit, cfg))
        }
        ChartTableRow(
            label = "${AppFormatter.formatDate(record.date, cfg, DateStyle.MEDIUM)} · $methodText",
            primaryValue = AppFormatter.formatWeight(record.weightKg, weightUnit, cfg),
            secondaryValue = girth
        )
    }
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
    modifier: Modifier = Modifier,
    cfg: FormatConfig = FarmTheme.formatConfig
) {
    if (weights.isEmpty()) return
    val spec = remember(animal, weights, targetCurves, projectedTargetDate) {
        buildGrowthChartSpec(animal, weights, targetCurves, projectedTargetDate)
    }
    var selectedIdx by remember(spec.sorted) { mutableStateOf<Int?>(null) }

    val cowAccent = FarmTheme.projectAccent(ProjectModuleType.COW).accent
    val tapeColor = FarmTheme.colors.warn
    val projectionColor = FarmTheme.colors.gain
    val summaryDesc = "${animal.tag} ${AppFormatter.formatWeight(spec.sorted.last().weightKg, weightUnit, cfg)}"

    Column(modifier = modifier.fillMaxWidth()) {
        SelectedPointCallout(
            record = selectedIdx?.let { spec.sorted.getOrNull(it) },
            weightUnit = weightUnit,
            cfg = cfg
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            YAxisLabels(spec.minKg, spec.maxKg, weightUnit, cfg)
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
                text = AppFormatter.formatDate(spec.sorted.first().date, cfg, DateStyle.SHORT),
                style = FarmTheme.typography.caption,
                color = FarmTheme.colors.inkMuted
            )
            val endLabelDate = spec.projectionDate ?: spec.sorted.last().date
            Text(
                text = AppFormatter.formatDate(endLabelDate, cfg, DateStyle.SHORT),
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
private fun SelectedPointCallout(record: AnimalWeight?, weightUnit: WeightUnit, cfg: FormatConfig) {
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
        val dateText = AppFormatter.formatDate(record.date, cfg, DateStyle.SHORT)
        val weightText = AppFormatter.formatWeight(record.weightKg, weightUnit, cfg)
        Text(
            text = "$dateText · $weightText ($methodLabel)",
            style = FarmTheme.typography.numericLabel,
            color = FarmTheme.colors.ink
        )
    }
}

@Composable
private fun YAxisLabels(minKg: Double, maxKg: Double, weightUnit: WeightUnit, cfg: FormatConfig) {
    val midKg = (minKg + maxKg) / 2.0
    Column(
        modifier = Modifier
            .height(190.dp)
            .padding(end = 6.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = AppFormatter.formatNumber(UnitConversions.weightFromKg(maxKg, weightUnit, cfg.maundKg), 0, cfg),
            style = FarmTheme.typography.caption,
            color = FarmTheme.colors.inkMuted
        )
        Text(
            text = AppFormatter.formatNumber(UnitConversions.weightFromKg(midKg, weightUnit, cfg.maundKg), 0, cfg),
            style = FarmTheme.typography.caption,
            color = FarmTheme.colors.inkMuted
        )
        Text(
            text = AppFormatter.formatWeight(minKg, weightUnit, cfg),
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
    onSelectIndex: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val surfaceColor = FarmTheme.colors.surface
    val span = (spec.endEpoch - spec.startEpoch).coerceAtLeast(1L).toFloat()
    val rangeKg = (spec.maxKg - spec.minKg).coerceAtLeast(1.0)
    Canvas(
        modifier = modifier
            .semantics { contentDescription = summaryDesc }
            .pointerInput(spec.sorted) {
                detectTapGestures { tap ->
                    val pad = 12.dp.toPx()
                    val usableW = (size.width - pad * 2f).coerceAtLeast(1f)
                    val nearest = spec.sorted.indices.minByOrNull { i ->
                        val x = pad + ((spec.sorted[i].date.toEpochDay() - spec.startEpoch) / span) * usableW
                        abs(x - tap.x)
                    }
                    if (nearest != null) onSelectIndex(nearest)
                }
            }
    ) {
        val pad = 12.dp.toPx()
        val usableW = (size.width - pad * 2f).coerceAtLeast(1f)
        val usableH = (size.height - pad * 2f).coerceAtLeast(1f)
        fun xForEpoch(day: Long) = pad + ((day - spec.startEpoch) / span) * usableW
        fun yForKg(kg: Double) = pad + ((1.0 - (kg - spec.minKg) / rangeKg).toFloat() * usableH)

        drawTargetBand(spec, ::xForEpoch, ::yForKg, cowAccent.copy(alpha = 0.14f))
        drawTargetAndProjection(animal, spec, pad, projectionColor, ::xForEpoch, ::yForKg)
        val pts = spec.sorted.map { Offset(xForEpoch(it.date.toEpochDay()), yForKg(it.weightKg)) }
        drawActualSeriesAndMarkers(pts, spec.sorted, selectedIdx, cowAccent, tapeColor, surfaceColor)
    }
}

private fun DrawScope.drawTargetBand(
    spec: GrowthChartSpec,
    xForEpoch: (Long) -> Float,
    yForKg: (Double) -> Float,
    fillColor: Color
) {
    val bandedPoints = spec.sorted.zip(spec.bands).filter { it.second != null }
    if (bandedPoints.size < 2) return
    val bandPath = Path().apply {
        val first = bandedPoints.first()
        moveTo(xForEpoch(first.first.date.toEpochDay()), yForKg(first.second!!.endInclusive))
        bandedPoints.drop(1).forEach { (w, r) ->
            lineTo(xForEpoch(w.date.toEpochDay()), yForKg(r!!.endInclusive))
        }
        bandedPoints.reversed().forEach { (w, r) ->
            lineTo(xForEpoch(w.date.toEpochDay()), yForKg(r!!.start))
        }
        close()
    }
    drawPath(bandPath, color = fillColor)
}

private fun DrawScope.drawTargetAndProjection(
    animal: Animal,
    spec: GrowthChartSpec,
    pad: Float,
    projectionColor: Color,
    xForEpoch: (Long) -> Float,
    yForKg: (Double) -> Float
) {
    val targetKg = animal.targetWeightKg ?: return
    val dashEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun GrowthChartLegend(
    scaleColor: Color,
    tapeColor: Color,
    bandColor: Color,
    projectedColor: Color,
    showProjected: Boolean
) {
    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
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
