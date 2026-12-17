package com.farmbook.app.core.designsystem.component

import android.animation.ValueAnimator
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.exponentialDecay
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Dialpad
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.farmbook.app.R
import com.farmbook.app.core.common.units.LengthUnit
import com.farmbook.app.core.common.units.UnitConversions
import com.farmbook.app.core.common.units.WeightUnit
import com.farmbook.app.core.designsystem.theme.FarmBookTheme
import com.farmbook.app.core.designsystem.theme.FarmTheme
import java.util.Locale
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.roundToInt
import kotlinx.coroutines.launch

/**
 * Unit system bridge for [TapeDial] so canonical storage values (kg or cm) convert cleanly at UI edge.
 */
@Immutable
sealed interface TapeUnit {
    val symbol: String
    val switchLabel: String?
    fun fromCanonical(canonical: Double): Double
    fun toCanonical(display: Double): Double
    fun toggled(): TapeUnit

    data object Kg : TapeUnit {
        override val symbol: String = WeightUnit.KG.symbol
        override val switchLabel: String = WeightUnit.LB.symbol
        override fun fromCanonical(canonical: Double): Double = canonical
        override fun toCanonical(display: Double): Double = display
        override fun toggled(): TapeUnit = Lb
    }

    data object Lb : TapeUnit {
        override val symbol: String = WeightUnit.LB.symbol
        override val switchLabel: String = WeightUnit.KG.symbol
        override fun fromCanonical(canonical: Double): Double = UnitConversions.kgToLb(canonical)
        override fun toCanonical(display: Double): Double = UnitConversions.lbToKg(display)
        override fun toggled(): TapeUnit = Kg
    }

    data object Cm : TapeUnit {
        override val symbol: String = LengthUnit.CM.symbol
        override val switchLabel: String = LengthUnit.IN.symbol
        override fun fromCanonical(canonical: Double): Double = canonical
        override fun toCanonical(display: Double): Double = display
        override fun toggled(): TapeUnit = Inch
    }

    data object Inch : TapeUnit {
        override val symbol: String = LengthUnit.IN.symbol
        override val switchLabel: String = LengthUnit.CM.symbol
        override fun fromCanonical(canonical: Double): Double = UnitConversions.cmToInches(canonical)
        override fun toCanonical(display: Double): Double = UnitConversions.inchesToCm(display)
        override fun toggled(): TapeUnit = Cm
    }

    data class Custom(override val symbol: String) : TapeUnit {
        override val switchLabel: String? = null
        override fun fromCanonical(canonical: Double): Double = canonical
        override fun toCanonical(display: Double): Double = display
        override fun toggled(): TapeUnit = this
    }
}

private data class RulerBounds(val min: Double, val max: Double, val step: Double, val pxPerUnit: Float)

private data class RulerColors(val accent: Color, val majorTick: Color, val minorTick: Color, val ghost: Color)

/**
 * FarmBook's signature precision ruler input:
 * horizontal drag/fling tape, 0.1 minor ticks, 1.0 major ticks, haptics on major ticks,
 * ghost marker for previous reading, unit toggle, numeric keypad fallback, and TalkBack actions.
 */
@Composable
fun TapeDial(
    label: String,
    valueCanonical: Double,
    onValueCanonicalChange: (Double) -> Unit,
    modifier: Modifier = Modifier,
    minCanonical: Double = 10.0,
    maxCanonical: Double = 1200.0,
    stepDisplay: Double = 0.1,
    previousCanonical: Double? = null,
    unit: TapeUnit = TapeUnit.Kg,
    onUnitChange: ((TapeUnit) -> Unit)? = null,
    accentColor: Color = FarmTheme.colors.brand,
    hapticsEnabled: Boolean = true,
    reducedMotion: Boolean = !ValueAnimator.areAnimatorsEnabled(),
    onDragFinished: ((Double) -> Unit)? = null
) {
    val displayMin = remember(minCanonical, unit) { round1(unit.fromCanonical(minCanonical)) }
    val displayMax = remember(maxCanonical, unit) { round1(unit.fromCanonical(maxCanonical)) }
    val displayValue = remember(valueCanonical, unit, displayMin, displayMax, stepDisplay) {
        UnitConversions.snapToStep(unit.fromCanonical(valueCanonical), stepDisplay, displayMin, displayMax)
    }
    val displayPrev = remember(previousCanonical, unit) {
        previousCanonical?.let { round1(unit.fromCanonical(it)) }
    }

    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current
    val textMeasurer = rememberTextMeasurer()
    val pxPerUnit = with(density) { 10.dp.toPx() } / stepDisplay.toFloat().coerceAtLeast(0.01f)
    val bounds = remember(displayMin, displayMax, stepDisplay, pxPerUnit) {
        RulerBounds(displayMin, displayMax, stepDisplay, pxPerUnit)
    }

    val animatableDisplay = remember { Animatable(displayValue.toFloat()) }
    var isDragging by remember { mutableStateOf(false) }
    var lastMajorTick by remember(unit) { mutableIntStateOf(floor(displayValue).toInt()) }
    var showKeypad by remember { mutableStateOf(false) }

    val latestOnChange by rememberUpdatedState(onValueCanonicalChange)
    val latestOnFinish by rememberUpdatedState(onDragFinished)
    val latestUnit by rememberUpdatedState(unit)

    LaunchedEffect(displayValue, unit) {
        if (!isDragging && abs(animatableDisplay.value - displayValue.toFloat()) > 0.02f) {
            animatableDisplay.snapTo(displayValue.toFloat())
            lastMajorTick = floor(displayValue).toInt()
        }
    }

    val valueScale by animateFloatAsState(
        targetValue = if (isDragging && !reducedMotion) 1.06f else 1.0f,
        animationSpec = spring(dampingRatio = 0.7f, stiffness = 420f),
        label = "tapeDialScale"
    )

    fun commitDisplayValue(newDisplay: Double, notifyFinish: Boolean = false) {
        val snapped = UnitConversions.snapToStep(newDisplay, stepDisplay, displayMin, displayMax)
        val major = floor(snapped).toInt()
        if (major != lastMajorTick) {
            lastMajorTick = major
            if (hapticsEnabled) {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            }
        }
        val canonical = latestUnit.toCanonical(snapped).coerceIn(minCanonical, maxCanonical)
        latestOnChange(canonical)
        if (notifyFinish) {
            latestOnFinish?.invoke(canonical)
        }
    }

    val formattedCurrent = formatOneDecimal(animatableDisplay.value.toDouble().coerceIn(displayMin, displayMax))
    val a11yModifier = rememberTapeDialSemantics(
        label = label,
        stateText = "$formattedCurrent ${unit.symbol}",
        displayValue = displayValue,
        bounds = bounds,
        onSnapAndCommit = { target, notifyFinish ->
            scope.launch { animatableDisplay.snapTo(target.toFloat()) }
            commitDisplayValue(target, notifyFinish = notifyFinish)
        }
    )

    FarmCard(modifier = modifier.fillMaxWidth().then(a11yModifier)) {
        TapeDialHeader(
            label = label,
            unit = unit,
            onUnitChange = onUnitChange,
            onOpenKeypad = { showKeypad = true }
        )

        Spacer(modifier = Modifier.height(FarmTheme.spacing.sm))

        TapeDialReadout(
            formattedCurrent = formattedCurrent,
            unitSymbol = unit.symbol,
            formattedPrev = displayPrev?.let { formatOneDecimal(it) },
            accentColor = accentColor,
            valueScale = valueScale
        )

        Spacer(modifier = Modifier.height(FarmTheme.spacing.md))

        TapeDialRulerWell(
            animatableDisplay = animatableDisplay,
            bounds = bounds,
            previousDisplay = displayPrev,
            reducedMotion = reducedMotion,
            colors = RulerColors(
                accent = accentColor,
                majorTick = FarmTheme.colors.ink,
                minorTick = FarmTheme.colors.line,
                ghost = FarmTheme.colors.inkMuted
            ),
            textMeasurer = textMeasurer,
            onDragStarted = { isDragging = true },
            onDragEnded = { isDragging = false },
            onCommit = ::commitDisplayValue
        )
    }

    if (showKeypad) {
        TapeDialKeypadDialog(
            label = label,
            currentDisplay = displayValue,
            minDisplay = displayMin,
            maxDisplay = displayMax,
            stepDisplay = stepDisplay,
            unitSymbol = unit.symbol,
            onDismiss = { showKeypad = false },
            onApply = { entered ->
                val snapped = UnitConversions.snapToStep(entered, stepDisplay, displayMin, displayMax)
                scope.launch { animatableDisplay.snapTo(snapped.toFloat()) }
                commitDisplayValue(snapped, notifyFinish = true)
                showKeypad = false
            }
        )
    }
}

@Composable
private fun rememberTapeDialSemantics(
    label: String,
    stateText: String,
    displayValue: Double,
    bounds: RulerBounds,
    onSnapAndCommit: (Double, Boolean) -> Unit
): Modifier {
    val incMinorLabel = stringResource(R.string.tape_dial_step_inc_minor, formatOneDecimal(bounds.step))
    val decMinorLabel = stringResource(R.string.tape_dial_step_dec_minor, formatOneDecimal(bounds.step))
    val incMajorLabel = stringResource(R.string.tape_dial_step_inc_major)
    val decMajorLabel = stringResource(R.string.tape_dial_step_dec_major)

    return Modifier.semantics(mergeDescendants = false) {
        contentDescription = label
        stateDescription = stateText
        progressBarRangeInfo = ProgressBarRangeInfo(
            current = displayValue.toFloat(),
            range = bounds.min.toFloat()..bounds.max.toFloat()
        )
        setProgress { target ->
            val snapped = UnitConversions.snapToStep(target.toDouble(), bounds.step, bounds.min, bounds.max)
            onSnapAndCommit(snapped, true)
            true
        }
        customActions = listOf(
            CustomAccessibilityAction(incMinorLabel) {
                onSnapAndCommit((displayValue + bounds.step).coerceAtMost(bounds.max), true)
                true
            },
            CustomAccessibilityAction(decMinorLabel) {
                onSnapAndCommit((displayValue - bounds.step).coerceAtLeast(bounds.min), true)
                true
            },
            CustomAccessibilityAction(incMajorLabel) {
                onSnapAndCommit((displayValue + 1.0).coerceAtMost(bounds.max), true)
                true
            },
            CustomAccessibilityAction(decMajorLabel) {
                onSnapAndCommit((displayValue - 1.0).coerceAtLeast(bounds.min), true)
                true
            }
        )
    }
}

@Composable
private fun TapeDialHeader(
    label: String,
    unit: TapeUnit,
    onUnitChange: ((TapeUnit) -> Unit)?,
    onOpenKeypad: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = FarmTheme.typography.label,
            color = FarmTheme.colors.inkMuted
        )

        Row(horizontalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs)) {
            val switchSymbol = unit.switchLabel
            if (onUnitChange != null && switchSymbol != null) {
                Surface(
                    shape = FarmTheme.shapes.chip,
                    color = FarmTheme.colors.surfaceAlt,
                    border = BorderStroke(FarmTheme.spacing.hairline, FarmTheme.colors.line),
                    modifier = Modifier
                        .heightIn(min = FarmTheme.spacing.minTouchTarget)
                        .clip(FarmTheme.shapes.chip)
                        .clickable(role = Role.Button) { onUnitChange(unit.toggled()) }
                ) {
                    Box(modifier = Modifier.padding(horizontal = 14.dp), contentAlignment = Alignment.Center) {
                        Text(
                            text = "${unit.symbol} ⇄ $switchSymbol",
                            style = FarmTheme.typography.label,
                            color = FarmTheme.colors.ink
                        )
                    }
                }
            }

            Surface(
                shape = FarmTheme.shapes.chip,
                color = FarmTheme.colors.surfaceAlt,
                border = BorderStroke(FarmTheme.spacing.hairline, FarmTheme.colors.line),
                modifier = Modifier
                    .heightIn(min = FarmTheme.spacing.minTouchTarget)
                    .clip(FarmTheme.shapes.chip)
                    .clickable(role = Role.Button, onClick = onOpenKeypad)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Dialpad,
                        contentDescription = null,
                        tint = FarmTheme.colors.ink
                    )
                    Text(
                        text = stringResource(R.string.tape_dial_type_instead),
                        style = FarmTheme.typography.label,
                        color = FarmTheme.colors.ink
                    )
                }
            }
        }
    }
}

@Composable
private fun TapeDialReadout(
    formattedCurrent: String,
    unitSymbol: String,
    formattedPrev: String?,
    accentColor: Color,
    valueScale: Float
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer {
                scaleX = valueScale
                scaleY = valueScale
            },
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.Bottom
    ) {
        Text(
            text = formattedCurrent,
            style = FarmTheme.typography.heroNumber,
            color = FarmTheme.colors.ink
        )
        Text(
            text = " $unitSymbol",
            style = FarmTheme.typography.sectionTitle,
            color = accentColor,
            modifier = Modifier.padding(bottom = 6.dp)
        )
    }

    if (formattedPrev != null) {
        Spacer(modifier = Modifier.height(4.dp))
        Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            Text(
                text = stringResource(R.string.tape_dial_previous_marker, "$formattedPrev $unitSymbol"),
                style = FarmTheme.typography.caption,
                color = FarmTheme.colors.inkMuted
            )
        }
    }
}

@Composable
private fun TapeDialRulerWell(
    animatableDisplay: Animatable<Float, AnimationVector1D>,
    bounds: RulerBounds,
    previousDisplay: Double?,
    reducedMotion: Boolean,
    colors: RulerColors,
    textMeasurer: TextMeasurer,
    onDragStarted: () -> Unit,
    onDragEnded: () -> Unit,
    onCommit: (Double, Boolean) -> Unit
) {
    val scope = rememberCoroutineScope()
    val tickLabelStyle = FarmTheme.typography.caption.copy(
        color = FarmTheme.colors.inkMuted,
        fontFeatureSettings = "tnum"
    )

    val draggableState = rememberDraggableState { deltaPx ->
        val deltaUnits = -deltaPx / bounds.pxPerUnit
        val next = (animatableDisplay.value + deltaUnits).coerceIn(bounds.min.toFloat(), bounds.max.toFloat())
        scope.launch {
            animatableDisplay.snapTo(next)
            onCommit(next.toDouble(), false)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(96.dp)
            .testTag("tape_dial_ruler")
            .clip(FarmTheme.shapes.input)
            .background(FarmTheme.colors.surfaceAlt)
            .clipToBounds()
            .draggable(
                state = draggableState,
                orientation = Orientation.Horizontal,
                onDragStarted = { onDragStarted() },
                onDragStopped = { velocityPx ->
                    scope.launch {
                        settleRulerFling(
                            animatableDisplay = animatableDisplay,
                            bounds = bounds,
                            velocityPx = velocityPx,
                            reducedMotion = reducedMotion,
                            onCommit = onCommit
                        )
                        onDragEnded()
                    }
                }
            )
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawRuler(
                centerValue = animatableDisplay.value.toDouble(),
                bounds = bounds,
                previousDisplay = previousDisplay,
                colors = colors,
                textMeasurer = textMeasurer,
                labelStyle = tickLabelStyle
            )
        }
    }
}

private suspend fun settleRulerFling(
    animatableDisplay: Animatable<Float, AnimationVector1D>,
    bounds: RulerBounds,
    velocityPx: Float,
    reducedMotion: Boolean,
    onCommit: (Double, Boolean) -> Unit
) {
    if (!reducedMotion && abs(velocityPx) > 120f) {
        val velocityUnits = -velocityPx / bounds.pxPerUnit
        animatableDisplay.updateBounds(bounds.min.toFloat(), bounds.max.toFloat())
        animatableDisplay.animateDecay(
            initialVelocity = velocityUnits,
            animationSpec = exponentialDecay(frictionMultiplier = 2.6f)
        ) {
            onCommit(value.toDouble(), false)
        }
    }
    val finalSnapped = UnitConversions.snapToStep(
        animatableDisplay.value.toDouble(),
        bounds.step,
        bounds.min,
        bounds.max
    )
    if (reducedMotion) {
        animatableDisplay.snapTo(finalSnapped.toFloat())
    } else {
        animatableDisplay.animateTo(finalSnapped.toFloat(), spring(stiffness = 500f))
    }
    onCommit(finalSnapped, true)
}

private fun DrawScope.drawRuler(
    centerValue: Double,
    bounds: RulerBounds,
    previousDisplay: Double?,
    colors: RulerColors,
    textMeasurer: TextMeasurer,
    labelStyle: TextStyle
) {
    drawLine(
        color = colors.minorTick,
        start = Offset(0f, size.height - 1.dp.toPx()),
        end = Offset(size.width, size.height - 1.dp.toPx()),
        strokeWidth = 1.dp.toPx()
    )
    drawRulerTicks(centerValue, bounds, colors, textMeasurer, labelStyle)
    if (previousDisplay != null) {
        drawGhostMarker(centerValue, previousDisplay, bounds.pxPerUnit, colors.ghost)
    }
    drawCenterNeedle(colors.accent)
}

private fun DrawScope.drawRulerTicks(
    centerValue: Double,
    bounds: RulerBounds,
    colors: RulerColors,
    textMeasurer: TextMeasurer,
    labelStyle: TextStyle
) {
    val centerX = size.width / 2f
    val halfVisibleUnits = (size.width / 2f / bounds.pxPerUnit).toDouble() + 1.0
    val startIdx = ceil(((centerValue - halfVisibleUnits).coerceAtLeast(bounds.min) - bounds.min) / bounds.step).toInt()
    val endIdx = floor(((centerValue + halfVisibleUnits).coerceAtMost(bounds.max) - bounds.min) / bounds.step).toInt()

    for (idx in startIdx..endIdx) {
        val tickValue = bounds.min + idx * bounds.step
        val x = centerX + ((tickValue - centerValue) * bounds.pxPerUnit).toFloat()
        if (x !in -8f..(size.width + 8f)) continue

        val tenths = (tickValue * 10.0).roundToInt()
        val isMajor = tenths % 10 == 0
        val isHalf = tenths % 5 == 0 && !isMajor
        val tickHeight = when {
            isMajor -> 38.dp.toPx()
            isHalf -> 24.dp.toPx()
            else -> 14.dp.toPx()
        }

        drawLine(
            color = if (isMajor) colors.majorTick else colors.minorTick,
            start = Offset(x, size.height),
            end = Offset(x, size.height - tickHeight),
            strokeWidth = if (isMajor) 2.dp.toPx() else 1.dp.toPx(),
            cap = StrokeCap.Round
        )
        if (isMajor) {
            val textResult = textMeasurer.measure(text = (tenths / 10).toString(), style = labelStyle)
            drawText(
                textLayoutResult = textResult,
                topLeft = Offset(x - textResult.size.width / 2f, 14.dp.toPx())
            )
        }
    }
}

private fun DrawScope.drawGhostMarker(
    centerValue: Double,
    previousDisplay: Double,
    pxPerUnit: Float,
    ghostColor: Color
) {
    val ghostX = size.width / 2f + ((previousDisplay - centerValue) * pxPerUnit).toFloat()
    if (ghostX !in 6f..(size.width - 6f)) return
    drawLine(
        color = ghostColor.copy(alpha = 0.75f),
        start = Offset(ghostX, 8.dp.toPx()),
        end = Offset(ghostX, size.height),
        strokeWidth = 2.dp.toPx(),
        pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f), 0f)
    )
    drawCircle(
        color = ghostColor,
        radius = 4.dp.toPx(),
        center = Offset(ghostX, 10.dp.toPx())
    )
}

private fun DrawScope.drawCenterNeedle(accentColor: Color) {
    val centerX = size.width / 2f
    drawLine(
        color = accentColor,
        start = Offset(centerX, 6.dp.toPx()),
        end = Offset(centerX, size.height),
        strokeWidth = 2.5.dp.toPx(),
        cap = StrokeCap.Round
    )
    val pointer = Path().apply {
        moveTo(centerX - 6.dp.toPx(), 0f)
        lineTo(centerX + 6.dp.toPx(), 0f)
        lineTo(centerX, 8.dp.toPx())
        close()
    }
    drawPath(pointer, color = accentColor)
}

@Composable
private fun TapeDialKeypadDialog(
    label: String,
    currentDisplay: Double,
    minDisplay: Double,
    maxDisplay: Double,
    stepDisplay: Double,
    unitSymbol: String,
    onDismiss: () -> Unit,
    onApply: (Double) -> Unit
) {
    var text by remember(currentDisplay) { mutableStateOf(formatOneDecimal(currentDisplay)) }
    val parsed = text.toDoubleOrNull()
    val isValid = parsed != null && parsed in minDisplay..maxDisplay

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = stringResource(R.string.tape_dial_enter_title, label),
                style = FarmTheme.typography.sectionTitle
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = text,
                    onValueChange = { raw -> text = raw.filter { it.isDigit() || it == '.' } },
                    singleLine = true,
                    isError = !isValid,
                    suffix = { Text(unitSymbol, style = FarmTheme.typography.label) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.widthIn(min = 200.dp)
                )
                Text(
                    text = stringResource(
                        R.string.tape_dial_range_hint,
                        formatOneDecimal(minDisplay),
                        formatOneDecimal(maxDisplay),
                        unitSymbol
                    ),
                    style = FarmTheme.typography.caption,
                    color = if (isValid) FarmTheme.colors.inkMuted else FarmTheme.colors.loss
                )
            }
        },
        confirmButton = {
            TextButton(
                enabled = isValid,
                onClick = {
                    parsed?.let { onApply(UnitConversions.snapToStep(it, stepDisplay, minDisplay, maxDisplay)) }
                }
            ) {
                Text(stringResource(R.string.action_apply))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_cancel))
            }
        }
    )
}

private fun round1(value: Double): Double = (value * 10.0).roundToInt() / 10.0

private fun formatOneDecimal(value: Double): String = String.format(Locale.US, "%.1f", value)

@Preview(showBackground = true)
@Composable
private fun TapeDialPreview() {
    FarmBookTheme {
        var weightKg by remember { mutableStateOf(312.4) }
        var unit by remember { mutableStateOf<TapeUnit>(TapeUnit.Kg) }
        Column(modifier = Modifier.padding(16.dp)) {
            TapeDial(
                label = "Cow weight",
                valueCanonical = weightKg,
                onValueCanonicalChange = { weightKg = it },
                previousCanonical = 309.0,
                unit = unit,
                onUnitChange = { unit = it },
                accentColor = FarmTheme.colors.cow.accent
            )
        }
    }
}
