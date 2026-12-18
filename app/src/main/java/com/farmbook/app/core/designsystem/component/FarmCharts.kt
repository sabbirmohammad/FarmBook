package com.farmbook.app.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.farmbook.app.core.common.format.AppFormatter
import com.farmbook.app.core.designsystem.theme.FarmTheme
import com.patrykandpatrick.vico.compose.cartesian.CartesianChartHost
import com.patrykandpatrick.vico.compose.cartesian.axis.HorizontalAxis
import com.patrykandpatrick.vico.compose.cartesian.axis.VerticalAxis
import com.patrykandpatrick.vico.compose.cartesian.data.CartesianChartModelProducer
import com.patrykandpatrick.vico.compose.cartesian.data.CartesianValueFormatter
import com.patrykandpatrick.vico.compose.cartesian.data.columnModel
import com.patrykandpatrick.vico.compose.cartesian.data.lineModel
import com.patrykandpatrick.vico.compose.cartesian.layer.ColumnCartesianLayer
import com.patrykandpatrick.vico.compose.cartesian.layer.LineCartesianLayer
import com.patrykandpatrick.vico.compose.cartesian.layer.rememberColumnCartesianLayer
import com.patrykandpatrick.vico.compose.cartesian.layer.rememberLine
import com.patrykandpatrick.vico.compose.cartesian.layer.rememberLineCartesianLayer
import com.patrykandpatrick.vico.compose.cartesian.marker.rememberDefaultCartesianMarker
import com.patrykandpatrick.vico.compose.cartesian.rememberCartesianChart
import com.patrykandpatrick.vico.compose.common.Fill
import com.patrykandpatrick.vico.compose.common.ProvideVicoTheme
import com.patrykandpatrick.vico.compose.common.component.rememberLineComponent
import com.patrykandpatrick.vico.compose.common.component.rememberTextComponent
import com.patrykandpatrick.vico.compose.m3.common.rememberM3VicoTheme
import java.util.Locale

data class ChartTableRow(val label: String, val primaryValue: String, val secondaryValue: String? = null)

/**
 * Vico paired-column chart for Income vs Cost (with minimal chrome and tap-and-hold tooltip).
 */
@Composable
fun PairedColumnChart(
    labels: List<String>,
    primarySeries: List<Double>,
    secondarySeries: List<Double>,
    modifier: Modifier = Modifier,
    primaryColor: Color = FarmTheme.colors.gain,
    secondaryColor: Color = FarmTheme.colors.loss
) {
    if (labels.isEmpty() || primarySeries.isEmpty()) return
    val modelProducer = remember { CartesianChartModelProducer() }
    LaunchedEffect(labels, primarySeries, secondarySeries) {
        modelProducer.runTransaction {
            columnModel {
                series(primarySeries.map { it.coerceAtLeast(0.0) })
                if (secondarySeries.isNotEmpty()) {
                    series(secondarySeries.map { it.coerceAtLeast(0.0) })
                }
            }
        }
    }

    val xFormatter = remember(labels) {
        CartesianValueFormatter { _, value, _ ->
            labels.getOrElse(value.toInt()) { "" }
        }
    }

    ProvideVicoTheme(rememberM3VicoTheme()) {
        val marker = rememberDefaultCartesianMarker(
            label = rememberTextComponent(style = FarmTheme.typography.caption.copy(color = FarmTheme.colors.ink))
        )
        CartesianChartHost(
            chart = rememberCartesianChart(
                rememberColumnCartesianLayer(
                    columnProvider = ColumnCartesianLayer.ColumnProvider.series(
                        rememberLineComponent(fill = Fill(primaryColor), thickness = 10.dp),
                        rememberLineComponent(fill = Fill(secondaryColor), thickness = 10.dp)
                    )
                ),
                startAxis = VerticalAxis.rememberStart(),
                bottomAxis = HorizontalAxis.rememberBottom(valueFormatter = xFormatter),
                marker = marker
            ),
            modelProducer = modelProducer,
            modifier = modifier
                .fillMaxWidth()
                .height(190.dp)
        )
    }
}

/**
 * Vico single-series line chart with 10% soft area fill and tap-and-hold tooltip.
 */
@Composable
fun VicoLineChart(labels: List<String>, values: List<Double>, lineColor: Color, modifier: Modifier = Modifier) {
    if (labels.isEmpty() || values.isEmpty()) return
    val modelProducer = remember { CartesianChartModelProducer() }
    LaunchedEffect(labels, values) {
        modelProducer.runTransaction {
            lineModel {
                series(values)
            }
        }
    }

    val xFormatter = remember(labels) {
        CartesianValueFormatter { _, value, _ ->
            labels.getOrElse(value.toInt()) { "" }
        }
    }

    ProvideVicoTheme(rememberM3VicoTheme()) {
        val marker = rememberDefaultCartesianMarker(
            label = rememberTextComponent(style = FarmTheme.typography.caption.copy(color = FarmTheme.colors.ink))
        )
        CartesianChartHost(
            chart = rememberCartesianChart(
                rememberLineCartesianLayer(
                    lineProvider = LineCartesianLayer.LineProvider.series(
                        LineCartesianLayer.rememberLine(
                            fill = LineCartesianLayer.LineFill.single(Fill(lineColor)),
                            areaFill = LineCartesianLayer.AreaFill.single(Fill(lineColor.copy(alpha = 0.10f)))
                        )
                    )
                ),
                startAxis = VerticalAxis.rememberStart(),
                bottomAxis = HorizontalAxis.rememberBottom(valueFormatter = xFormatter),
                marker = marker
            ),
            modelProducer = modelProducer,
            modifier = modifier
                .fillMaxWidth()
                .height(190.dp)
        )
    }
}

/**
 * Horizontal breakdown bar list preferred for category cost splits.
 */
@Composable
fun HorizontalBreakdownBars(
    items: List<Triple<String, Long, String>>,
    modifier: Modifier = Modifier,
    barColor: Color = FarmTheme.colors.brand
) {
    val total = items.sumOf { it.second }.coerceAtLeast(1L)
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        items.forEach { (label, amount, formattedValue) ->
            val pct = (amount.toDouble() / total.toDouble()).toFloat().coerceIn(0f, 1f)
            val pctStr = AppFormatter.formatPercent(pct * 100.0, decimals = 0, config = FarmTheme.formatConfig)
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(label, style = FarmTheme.typography.label, color = FarmTheme.colors.ink)
                    Text(
                        text = "$formattedValue ($pctStr)",
                        style = FarmTheme.typography.numericLabel,
                        color = FarmTheme.colors.inkMuted
                    )
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(FarmTheme.colors.surfaceAlt)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(pct.coerceAtLeast(0.03f))
                            .height(8.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(barColor)
                    )
                }
            }
        }
    }
}

/**
 * Accessible "View as table" sheet required for every chart per design spec section 7.
 */
@Composable
fun ChartTableBottomSheet(
    title: String,
    primaryHeader: String,
    secondaryHeader: String?,
    rows: List<ChartTableRow>,
    onDismiss: () -> Unit
) {
    FarmSheet(
        title = title,
        detent = FarmSheetDetent.EXPANDED,
        onDismissRequest = onDismiss
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = title,
                style = FarmTheme.typography.caption,
                color = FarmTheme.colors.inkMuted,
                modifier = Modifier.weight(1.2f)
            )
            Text(
                text = primaryHeader,
                style = FarmTheme.typography.caption,
                color = FarmTheme.colors.inkMuted,
                modifier = Modifier.weight(1f)
            )
            if (secondaryHeader != null) {
                Text(
                    text = secondaryHeader,
                    style = FarmTheme.typography.caption,
                    color = FarmTheme.colors.inkMuted,
                    modifier = Modifier.weight(1f)
                )
            }
        }
        HorizontalDivider(color = FarmTheme.colors.line)
        Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(top = 8.dp)) {
            rows.forEach { row ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        row.label,
                        style = FarmTheme.typography.label,
                        color = FarmTheme.colors.ink,
                        modifier = Modifier.weight(1.2f)
                    )
                    Text(
                        row.primaryValue,
                        style = FarmTheme.typography.numericLabel,
                        color = FarmTheme.colors.ink,
                        modifier = Modifier.weight(1f)
                    )
                    if (secondaryHeader != null) {
                        Text(
                            row.secondaryValue.orEmpty(),
                            style = FarmTheme.typography.numericLabel,
                            color = FarmTheme.colors.inkMuted,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
        Spacer(modifier = Modifier.height(FarmTheme.spacing.md))
    }
}
