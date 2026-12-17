package com.farmbook.app.core.designsystem.component

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.TableChart
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.farmbook.app.R
import com.farmbook.app.core.designsystem.theme.FarmBookTheme
import com.farmbook.app.core.designsystem.theme.FarmTheme
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

/**
 * Standard period filter options for [ChartCard].
 */
enum class ChartPeriod(val labelRes: Int) {
    D7(R.string.period_7d),
    D30(R.string.period_30d),
    D90(R.string.period_90d),
    Y1(R.string.period_1y),
    ALL(R.string.period_all)
}

/**
 * Chart container with period chips, accessible "View as table" action, and one-sentence insight.
 */
@Composable
fun ChartCard(
    title: String,
    selectedPeriod: ChartPeriod,
    onPeriodSelected: (ChartPeriod) -> Unit,
    onViewAsTableClick: () -> Unit,
    modifier: Modifier = Modifier,
    periods: List<ChartPeriod> = ChartPeriod.entries,
    insight: String? = null,
    chartContent: @Composable () -> Unit
) {
    FarmCard(modifier = modifier) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = title,
                style = FarmTheme.typography.sectionTitle,
                color = FarmTheme.colors.ink,
                modifier = Modifier.weight(1f),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            TextButton(
                onClick = onViewAsTableClick,
                modifier = Modifier.heightIn(min = FarmTheme.spacing.minTouchTarget)
            ) {
                Icon(
                    imageVector = Icons.Rounded.TableChart,
                    contentDescription = null,
                    tint = FarmTheme.colors.brand
                )
                Spacer(modifier = Modifier.sizeIn(minWidth = 6.dp))
                Text(
                    text = stringResource(R.string.action_view_as_table),
                    style = FarmTheme.typography.label,
                    color = FarmTheme.colors.brand
                )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs)
        ) {
            periods.forEach { period ->
                val isSelected = period == selectedPeriod
                FilterChip(
                    selected = isSelected,
                    onClick = { onPeriodSelected(period) },
                    label = {
                        Text(
                            text = stringResource(period.labelRes),
                            style = FarmTheme.typography.label
                        )
                    },
                    shape = FarmTheme.shapes.chip,
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = FarmTheme.colors.brand,
                        selectedLabelColor = FarmTheme.colors.onBrand,
                        containerColor = FarmTheme.colors.surfaceAlt,
                        labelColor = FarmTheme.colors.ink
                    ),
                    border = null
                )
            }
        }

        Spacer(modifier = Modifier.height(FarmTheme.spacing.sm))
        chartContent()

        if (!insight.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(FarmTheme.spacing.sm))
            Text(
                text = insight,
                style = FarmTheme.typography.label,
                color = FarmTheme.colors.inkMuted
            )
        }
    }
}

/**
 * Glove-friendly quick-log stepper row with >=48dp +/- buttons, long-press repeat, and keypad entry.
 */
@Composable
fun StepperRow(
    label: String,
    value: Int,
    onValueChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
    unit: String = "",
    minValue: Int = 0,
    maxValue: Int = 100_000,
    step: Int = 1
) {
    var showKeypad by remember { mutableStateOf(false) }
    val currentValue by rememberUpdatedState(value)
    val decDescription = stringResource(R.string.action_decrease, label)
    val incDescription = stringResource(R.string.action_increase, label)

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = FarmTheme.shapes.input,
        color = FarmTheme.colors.surfaceAlt,
        border = BorderStroke(FarmTheme.spacing.hairline, FarmTheme.colors.line)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = FarmTheme.spacing.sm, vertical = FarmTheme.spacing.xs),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs)
        ) {
            Text(
                text = label,
                style = FarmTheme.typography.body,
                color = FarmTheme.colors.ink,
                modifier = Modifier.weight(1f),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            StepperButton(
                enabled = value > minValue,
                description = decDescription,
                onStep = { onValueChange((currentValue - step).coerceAtLeast(minValue)) },
                icon = {
                    Icon(
                        imageVector = Icons.Rounded.Remove,
                        contentDescription = null,
                        tint = if (value >
                            minValue
                        ) {
                            FarmTheme.colors.ink
                        } else {
                            FarmTheme.colors.inkMuted
                        }
                    )
                }
            )

            Box(
                modifier = Modifier
                    .sizeIn(minWidth = 64.dp, minHeight = FarmTheme.spacing.minTouchTarget)
                    .clip(FarmTheme.shapes.chip)
                    .background(FarmTheme.colors.surface)
                    .clickable(role = Role.Button) { showKeypad = true }
                    .padding(horizontal = 12.dp),
                contentAlignment = Alignment.Center
            ) {
                val formatted = if (unit.isBlank()) "$value" else "$value $unit"
                Text(
                    text = formatted,
                    style = FarmTheme.typography.numericBody,
                    color = FarmTheme.colors.ink,
                    maxLines = 1
                )
            }

            StepperButton(
                enabled = value < maxValue,
                description = incDescription,
                onStep = { onValueChange((currentValue + step).coerceAtMost(maxValue)) },
                icon = {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = null,
                        tint = if (value <
                            maxValue
                        ) {
                            FarmTheme.colors.ink
                        } else {
                            FarmTheme.colors.inkMuted
                        }
                    )
                }
            )
        }
    }

    if (showKeypad) {
        var textInput by remember(value) { mutableStateOf(value.toString()) }
        AlertDialog(
            onDismissRequest = { showKeypad = false },
            title = {
                Text(
                    text = stringResource(R.string.stepper_enter_value_title, label),
                    style = FarmTheme.typography.sectionTitle
                )
            },
            text = {
                OutlinedTextField(
                    value = textInput,
                    onValueChange = { input ->
                        textInput = input.filter { it.isDigit() }
                    },
                    singleLine = true,
                    suffix = if (unit.isNotBlank()) {
                        { Text(text = unit, style = FarmTheme.typography.label) }
                    } else {
                        null
                    },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val parsed = textInput.toIntOrNull()?.coerceIn(minValue, maxValue) ?: value
                        onValueChange(parsed)
                        showKeypad = false
                    }
                ) {
                    Text(stringResource(R.string.action_apply))
                }
            },
            dismissButton = {
                TextButton(onClick = { showKeypad = false }) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        )
    }
}

@Composable
private fun StepperButton(enabled: Boolean, description: String, onStep: () -> Unit, icon: @Composable () -> Unit) {
    val latestOnStep by rememberUpdatedState(onStep)
    Surface(
        shape = FarmTheme.shapes.chip,
        color = FarmTheme.colors.surface,
        border = BorderStroke(FarmTheme.spacing.hairline, FarmTheme.colors.line),
        modifier = Modifier
            .sizeIn(
                minWidth = FarmTheme.spacing.minTouchTarget,
                minHeight = FarmTheme.spacing.minTouchTarget
            )
            .semantics {
                contentDescription = description
                role = Role.Button
                onClick {
                    if (enabled) latestOnStep()
                    enabled
                }
            }
            .pointerInput(enabled) {
                if (!enabled) return@pointerInput
                coroutineScope {
                    awaitEachGesture {
                        awaitFirstDown(requireUnconsumed = false)
                        latestOnStep()
                        val initialRelease = withTimeoutOrNull(400L) {
                            waitForUpOrCancellation()
                        }
                        if (initialRelease == null) {
                            val repeatJob = launch {
                                while (true) {
                                    latestOnStep()
                                    delay(90L)
                                }
                            }
                            waitForUpOrCancellation()
                            repeatJob.cancel()
                        }
                    }
                }
            }
    ) {
        Box(contentAlignment = Alignment.Center) {
            icon()
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun ChartAndStepperPreview() {
    FarmBookTheme {
        Column(
            modifier = Modifier
                .background(FarmTheme.colors.bg)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            ChartCard(
                title = "Milk yield",
                selectedPeriod = ChartPeriod.D30,
                onPeriodSelected = {},
                onViewAsTableClick = {},
                insight = "Feed cost per litre is up 8% this month."
            ) {
                Sparkline(
                    points = listOf(12f, 15f, 14f, 17f, 19f, 18f, 21f),
                    lineColor = FarmTheme.colors.cow.accent,
                    fillColor = FarmTheme.colors.cow.accentSoft,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(100.dp)
                )
            }
            StepperRow(
                label = "Eggs collected",
                value = 420,
                unit = "eggs",
                onValueChange = {}
            )
        }
    }
}
