package com.farmbook.app.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.farmbook.app.R
import com.farmbook.app.core.common.format.AppFormatter
import com.farmbook.app.core.common.format.FormatConfig
import com.farmbook.app.core.designsystem.theme.FarmTheme
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth

private val EN_WEEKDAY_HEADERS = listOf("S", "M", "T", "W", "T", "F", "S")
private val BN_WEEKDAY_HEADERS = listOf("র", "সো", "ম", "বু", "বৃ", "শু", "শ")

/**
 * Unified picker sheets replacing raw DatePickerDialog, TimePickerDialog, and number dialogs.
 * Respects Bangla Gregorian months and Bengali/English digit preference automatically.
 */
@Composable
fun DatePickerSheet(
    title: String,
    initialDate: LocalDate,
    onDateSelected: (LocalDate) -> Unit,
    onDismiss: () -> Unit,
    minDate: LocalDate? = null,
    maxDate: LocalDate? = null,
    config: FormatConfig = FarmTheme.formatConfig
) {
    val today = remember { LocalDate.now() }
    var selected by remember(initialDate) { mutableStateOf(initialDate) }
    var displayedMonth by remember(initialDate) { mutableStateOf(YearMonth.from(initialDate)) }

    FarmSheet(
        title = title,
        detent = FarmSheetDetent.HALF,
        onDismissRequest = onDismiss,
        primaryLabel = stringResource(R.string.action_apply),
        onPrimaryClick = { onDateSelected(selected) },
        secondaryLabel = stringResource(R.string.action_cancel),
        onSecondaryClick = onDismiss
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            val yesterday = today.minusDays(1)
            FilterChip(
                selected = selected == today,
                onClick = {
                    selected = today
                    displayedMonth = YearMonth.from(today)
                },
                label = { Text(stringResource(R.string.picker_today)) }
            )
            FilterChip(
                selected = selected == yesterday,
                onClick = {
                    selected = yesterday
                    displayedMonth = YearMonth.from(yesterday)
                },
                label = { Text(stringResource(R.string.picker_yesterday)) }
            )
        }

        MonthCalendarGrid(
            month = displayedMonth,
            selected = selected,
            minDate = minDate,
            maxDate = maxDate,
            config = config,
            onPrevMonth = { displayedMonth = displayedMonth.minusMonths(1) },
            onNextMonth = { displayedMonth = displayedMonth.plusMonths(1) },
            onPickDate = { selected = it }
        )
    }
}

@Composable
private fun MonthCalendarGrid(
    month: YearMonth,
    selected: LocalDate,
    minDate: LocalDate?,
    maxDate: LocalDate?,
    config: FormatConfig,
    onPrevMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onPickDate: (LocalDate) -> Unit
) {
    val firstDay = month.atDay(1)
    val monthHeader = AppFormatter.formatDate(firstDay, config)
        .substringAfter(" ")
    val startOffset = when (firstDay.dayOfWeek) {
        DayOfWeek.SUNDAY -> 0
        DayOfWeek.MONDAY -> 1
        DayOfWeek.TUESDAY -> 2
        DayOfWeek.WEDNESDAY -> 3
        DayOfWeek.THURSDAY -> 4
        DayOfWeek.FRIDAY -> 5
        DayOfWeek.SATURDAY -> 6
    }
    val headers = if (config.isBangla) BN_WEEKDAY_HEADERS else EN_WEEKDAY_HEADERS
    val daysCount = month.lengthOfMonth()

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            IconButton(
                onClick = onPrevMonth,
                modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp)
            ) {
                Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, contentDescription = null)
            }
            Text(text = monthHeader, style = FarmTheme.typography.sectionTitle, color = FarmTheme.colors.ink)
            IconButton(
                onClick = onNextMonth,
                modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp)
            ) {
                Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null)
            }
        }
        Row(modifier = Modifier.fillMaxWidth()) {
            headers.forEach { label ->
                Text(
                    text = label,
                    style = FarmTheme.typography.label,
                    color = FarmTheme.colors.inkMuted,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f)
                )
            }
        }
        val totalCells = startOffset + daysCount
        val rows = (totalCells + 6) / 7
        for (row in 0 until rows) {
            Row(modifier = Modifier.fillMaxWidth()) {
                for (col in 0 until 7) {
                    val dayNum = row * 7 + col - startOffset + 1
                    if (dayNum in 1..daysCount) {
                        val date = month.atDay(dayNum)
                        CalendarDayCell(
                            dayNum = dayNum,
                            isSelected = date == selected,
                            enabled = isDateInRange(date, minDate, maxDate),
                            config = config,
                            onClick = { onPickDate(date) },
                            modifier = Modifier.weight(1f)
                        )
                    } else {
                        Box(modifier = Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

private fun isDateInRange(date: LocalDate, minDate: LocalDate?, maxDate: LocalDate?): Boolean =
    (minDate == null || !date.isBefore(minDate)) && (maxDate == null || !date.isAfter(maxDate))

@Composable
private fun CalendarDayCell(
    dayNum: Int,
    isSelected: Boolean,
    enabled: Boolean,
    config: FormatConfig,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .aspectRatio(1.1f)
            .padding(2.dp)
            .clip(CircleShape)
            .background(if (isSelected) FarmTheme.colors.brand else FarmTheme.colors.surface)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .semantics { this.selected = isSelected },
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = AppFormatter.formatNumber(dayNum, 0, config),
            style = FarmTheme.typography.numericLabel,
            color = when {
                isSelected -> FarmTheme.colors.onBrand
                !enabled -> FarmTheme.colors.line
                else -> FarmTheme.colors.ink
            }
        )
    }
}

@Composable
fun TimePickerSheet(
    title: String,
    initialHour: Int,
    initialMinute: Int,
    onTimeSelected: (Int, Int) -> Unit,
    onDismiss: () -> Unit,
    config: FormatConfig = FarmTheme.formatConfig
) {
    var hour by remember(initialHour) { mutableIntStateOf(initialHour.coerceIn(0, 23)) }
    var minute by remember(initialMinute) { mutableIntStateOf(initialMinute.coerceIn(0, 59)) }

    FarmSheet(
        title = title,
        detent = FarmSheetDetent.COMPACT,
        onDismissRequest = onDismiss,
        primaryLabel = stringResource(R.string.action_apply),
        onPrimaryClick = { onTimeSelected(hour, minute) },
        secondaryLabel = stringResource(R.string.action_cancel),
        onSecondaryClick = onDismiss
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            WheelUnitStepper(
                valueText = AppFormatter.formatNumber(hour, 0, config).padStart(2, '0'),
                onIncrement = { hour = (hour + 1) % 24 },
                onDecrement = { hour = (hour + 23) % 24 }
            )
            Text(text = ":", style = FarmTheme.typography.kpi, color = FarmTheme.colors.ink)
            WheelUnitStepper(
                valueText = AppFormatter.formatNumber(minute, 0, config).padStart(2, '0'),
                onIncrement = { minute = (minute + 5) % 60 },
                onDecrement = { minute = (minute + 55) % 60 }
            )
        }
    }
}

@Composable
private fun WheelUnitStepper(valueText: String, onIncrement: () -> Unit, onDecrement: () -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        IconButton(onClick = onIncrement, modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp)) {
            Icon(Icons.Rounded.Add, contentDescription = null)
        }
        Text(text = valueText, style = FarmTheme.typography.kpi, color = FarmTheme.colors.ink)
        IconButton(onClick = onDecrement, modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp)) {
            Icon(Icons.Rounded.Remove, contentDescription = null)
        }
    }
}

/**
 * Compact numeric input sheet parsing both Bengali (`০-৯`) and English (`0-9`) numerals.
 */
@Composable
fun NumberInputSheet(
    title: String,
    initialText: String,
    unitSymbol: String = "",
    allowDecimal: Boolean = true,
    helperHint: String? = null,
    isValidNumber: (Double) -> Boolean = { true },
    onConfirm: (Double) -> Unit,
    onDismiss: () -> Unit
) {
    var text by remember(initialText) { mutableStateOf(initialText) }
    val parsed = AppFormatter.parseNumber(text)
    val valid = parsed != null && isValidNumber(parsed)

    FarmSheet(
        title = title,
        detent = FarmSheetDetent.COMPACT,
        onDismissRequest = onDismiss,
        primaryLabel = stringResource(R.string.action_apply),
        primaryEnabled = valid,
        onPrimaryClick = { parsed?.let(onConfirm) },
        secondaryLabel = stringResource(R.string.action_cancel),
        onSecondaryClick = onDismiss
    ) {
        OutlinedTextField(
            value = text,
            onValueChange = { raw ->
                text = raw.filter { ch ->
                    ch.isDigit() || ch in '০'..'৯' || (allowDecimal && ch == '.')
                }
            },
            singleLine = true,
            isError = !valid,
            suffix = if (unitSymbol.isNotBlank()) {
                { Text(text = unitSymbol, style = FarmTheme.typography.label) }
            } else {
                null
            },
            keyboardOptions = KeyboardOptions(
                keyboardType = if (allowDecimal) KeyboardType.Decimal else KeyboardType.Number
            ),
            modifier = Modifier.fillMaxWidth()
        )
        if (!helperHint.isNullOrBlank()) {
            Text(
                text = helperHint,
                style = FarmTheme.typography.label,
                color = if (valid) FarmTheme.colors.inkMuted else FarmTheme.colors.loss
            )
        }
    }
}
