package com.farmbook.app.core.designsystem.component

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.farmbook.app.R
import com.farmbook.app.core.designsystem.theme.FarmTheme

enum class AlertBannerTone {
    WARN,
    LOSS,
    INFO,
    GAIN
}

/**
 * Non-blocking inline alert banner for water out of range, overdue backup, low stock, or weight checks.
 */
@Composable
fun AlertBanner(
    title: String,
    message: String,
    modifier: Modifier = Modifier,
    tone: AlertBannerTone = AlertBannerTone.WARN,
    icon: ImageVector? = null,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    onSnooze: (() -> Unit)? = null,
    snoozeLabel: String? = null
) {
    val (accentColor, containerBg, defaultIcon) = alertBannerVisuals(tone)

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = containerBg,
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.35f))
    ) {
        Column(
            modifier = Modifier.padding(FarmTheme.spacing.md),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = icon ?: defaultIcon,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(22.dp)
                )
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(text = title, style = FarmTheme.typography.sectionTitle, color = FarmTheme.colors.ink)
                    Text(text = message, style = FarmTheme.typography.body, color = FarmTheme.colors.inkMuted)
                }
            }
            if (actionLabel != null || onSnooze != null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (onSnooze != null) {
                        TextButton(
                            onClick = onSnooze,
                            modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                        ) {
                            Text(
                                text = snoozeLabel ?: stringResource(R.string.popup_snooze),
                                style = FarmTheme.typography.label,
                                color = FarmTheme.colors.inkMuted
                            )
                        }
                    }
                    if (actionLabel != null && onAction != null) {
                        TextButton(
                            onClick = onAction,
                            modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                        ) {
                            Text(
                                text = actionLabel,
                                style = FarmTheme.typography.label,
                                color = accentColor
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * First-use coach mark card (max 3 shown, skippable, concise hint).
 */
@Composable
fun CoachMarkTip(
    stepNumber: Int,
    totalSteps: Int,
    title: String,
    message: String,
    onGotIt: () -> Unit,
    onSkip: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = FarmTheme.colors.ink,
        contentColor = FarmTheme.colors.surface,
        shadowElevation = 4.dp
    ) {
        Column(
            modifier = Modifier.padding(FarmTheme.spacing.md),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Lightbulb,
                    contentDescription = null,
                    tint = FarmTheme.colors.poultry.accent,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = "$stepNumber / $totalSteps · $title",
                    style = FarmTheme.typography.sectionTitle,
                    color = FarmTheme.colors.surface,
                    modifier = Modifier.weight(1f)
                )
            }
            Text(text = message, style = FarmTheme.typography.body, color = FarmTheme.colors.surface.copy(alpha = 0.9f))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                TextButton(
                    onClick = onSkip,
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text(
                        text = stringResource(R.string.cow_weigh_group_skip),
                        style = FarmTheme.typography.label,
                        color = FarmTheme.colors.surface.copy(alpha = 0.8f)
                    )
                }
                TextButton(
                    onClick = onGotIt,
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text(
                        text = stringResource(R.string.popup_got_it),
                        style = FarmTheme.typography.label,
                        color = FarmTheme.colors.poultry.accent
                    )
                }
            }
        }
    }
}

@Composable
private fun alertBannerVisuals(tone: AlertBannerTone): Triple<Color, Color, ImageVector> = when (tone) {
    AlertBannerTone.WARN -> Triple(FarmTheme.colors.warn, FarmTheme.colors.warnSoft, Icons.Rounded.WarningAmber)

    AlertBannerTone.LOSS -> Triple(FarmTheme.colors.loss, FarmTheme.colors.lossSoft, Icons.Rounded.ErrorOutline)

    AlertBannerTone.GAIN -> Triple(FarmTheme.colors.gain, FarmTheme.colors.gainSoft, Icons.Rounded.CheckCircle)

    AlertBannerTone.INFO -> Triple(
        FarmTheme.colors.brand,
        FarmTheme.colors.brand.copy(alpha = 0.10f),
        Icons.Rounded.Info
    )
}
