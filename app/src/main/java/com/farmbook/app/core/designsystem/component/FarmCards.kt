package com.farmbook.app.core.designsystem.component

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.ArrowDropUp
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.farmbook.app.R
import com.farmbook.app.core.designsystem.theme.FarmBookTheme
import com.farmbook.app.core.designsystem.theme.FarmTheme

/**
 * Trend direction for [DeltaPill].
 */
enum class DeltaDirection {
    GAIN,
    LOSS,
    NEUTRAL
}

/**
 * Status level for [VitalStrip] items.
 */
enum class VitalStatus {
    OK,
    WARN,
    ALERT
}

/**
 * Single reading displayed inside a [VitalStrip].
 */
data class VitalReading(val label: String, val value: String, val status: VitalStatus)

/**
 * Standard tonal FarmBook card with 20dp radius, 1dp border, and no shadow.
 */
@Composable
fun FarmCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    containerColor: Color = FarmTheme.colors.surface,
    borderColor: Color = FarmTheme.colors.line,
    contentPadding: PaddingValues = PaddingValues(FarmTheme.spacing.cardPadding),
    content: @Composable ColumnScope.() -> Unit
) {
    val cardModifier = if (onClick != null) {
        modifier
            .clip(FarmTheme.shapes.card)
            .clickable(role = Role.Button, onClick = onClick)
    } else {
        modifier
    }

    Surface(
        modifier = cardModifier,
        shape = FarmTheme.shapes.card,
        color = containerColor,
        border = BorderStroke(FarmTheme.spacing.hairline, borderColor),
        tonalElevation = 0.dp,
        shadowElevation = 0.dp
    ) {
        Column(
            modifier = Modifier.padding(contentPadding),
            content = content
        )
    }
}

/**
 * Pill showing directional delta (`▲ +3.4 kg` / `▼ -1.2 kg` / `● no change`) and optional caption.
 */
@Composable
fun DeltaPill(text: String, direction: DeltaDirection, modifier: Modifier = Modifier, caption: String? = null) {
    val (bg, fg, icon) = when (direction) {
        DeltaDirection.GAIN -> Triple(
            FarmTheme.colors.gainSoft,
            FarmTheme.colors.gain,
            Icons.Rounded.ArrowDropUp
        )

        DeltaDirection.LOSS -> Triple(
            FarmTheme.colors.lossSoft,
            FarmTheme.colors.loss,
            Icons.Rounded.ArrowDropDown
        )

        DeltaDirection.NEUTRAL -> Triple(
            FarmTheme.colors.surfaceAlt,
            FarmTheme.colors.inkMuted,
            Icons.Rounded.Remove
        )
    }

    Row(
        modifier = modifier
            .clip(FarmTheme.shapes.chip)
            .background(bg)
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = fg,
            modifier = Modifier.size(16.dp)
        )
        Text(
            text = text,
            style = FarmTheme.typography.numericLabel,
            color = fg,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        if (!caption.isNullOrBlank()) {
            Text(
                text = caption,
                style = FarmTheme.typography.caption,
                color = FarmTheme.colors.inkMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Compact KPI tile with tabular numerals, label, optional delta pill, and optional tap-through.
 */
@Composable
fun KpiTile(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    deltaText: String? = null,
    deltaDirection: DeltaDirection = DeltaDirection.NEUTRAL,
    accentColor: Color = FarmTheme.colors.ink,
    onClick: (() -> Unit)? = null
) {
    FarmCard(
        modifier = modifier.heightIn(min = 96.dp),
        onClick = onClick
    ) {
        Text(
            text = label,
            style = FarmTheme.typography.caption,
            color = FarmTheme.colors.inkMuted,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(modifier = Modifier.height(FarmTheme.spacing.xs))
        Text(
            text = value,
            style = FarmTheme.typography.kpi,
            color = accentColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        if (!deltaText.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(FarmTheme.spacing.xs))
            DeltaPill(text = deltaText, direction = deltaDirection)
        }
    }
}

/**
 * Row of status chips pairing icon + color so meaning never relies on color alone.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun VitalStrip(readings: List<VitalReading>, modifier: Modifier = Modifier) {
    FlowRow(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs),
        verticalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs)
    ) {
        readings.forEach { reading ->
            val statusLabel = stringResource(
                when (reading.status) {
                    VitalStatus.OK -> R.string.cd_vital_ok
                    VitalStatus.WARN -> R.string.cd_vital_warn
                    VitalStatus.ALERT -> R.string.cd_vital_alert
                }
            )
            val (bg, fg, icon) = when (reading.status) {
                VitalStatus.OK -> Triple(
                    FarmTheme.colors.gainSoft,
                    FarmTheme.colors.gain,
                    Icons.Rounded.Check
                )

                VitalStatus.WARN -> Triple(
                    FarmTheme.colors.warnSoft,
                    FarmTheme.colors.warn,
                    Icons.Rounded.WarningAmber
                )

                VitalStatus.ALERT -> Triple(
                    FarmTheme.colors.lossSoft,
                    FarmTheme.colors.loss,
                    Icons.Rounded.ErrorOutline
                )
            }
            Row(
                modifier = Modifier
                    .clip(FarmTheme.shapes.chip)
                    .background(bg)
                    .semantics(mergeDescendants = true) {
                        contentDescription = "${reading.label} ${reading.value}, $statusLabel"
                    }
                    .padding(horizontal = 8.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = "${reading.label} ${reading.value}",
                    style = FarmTheme.typography.caption,
                    color = FarmTheme.colors.ink
                )
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = fg,
                    modifier = Modifier.size(14.dp)
                )
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun CardsPreview() {
    FarmBookTheme {
        Column(
            modifier = Modifier
                .background(FarmTheme.colors.bg)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                KpiTile(
                    label = "Avg ADG",
                    value = "0.68 kg/d",
                    deltaText = "+0.12 kg",
                    deltaDirection = DeltaDirection.GAIN,
                    modifier = Modifier.weight(1f),
                    onClick = {}
                )
                KpiTile(
                    label = "Mortality",
                    value = "3.8%",
                    deltaText = "+1.1%",
                    deltaDirection = DeltaDirection.LOSS,
                    modifier = Modifier.weight(1f)
                )
            }
            VitalStrip(
                readings = listOf(
                    VitalReading("DO", "5.8", VitalStatus.OK),
                    VitalReading("pH", "7.9", VitalStatus.OK),
                    VitalReading("Temp", "30°", VitalStatus.WARN),
                    VitalReading("NH3", "0.4", VitalStatus.ALERT)
                )
            )
            Box(Modifier.width(1.dp))
        }
    }
}
