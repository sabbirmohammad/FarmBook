package com.farmbook.app.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.farmbook.app.core.designsystem.theme.FarmTheme

enum class FarmDialogTone {
    DANGER,
    CAUTION,
    INFO
}

/**
 * Confirmation dialog built specifically for blocking destructive or high-impact decisions.
 * Width = screen - 48dp (max 360dp), 28dp radius, 24dp padding, 48dp tinted icon circle,
 * stacked 52dp / 48dp verb buttons with initial focus on the safe dismiss option.
 */
@Composable
fun FarmDialog(
    title: String,
    message: String,
    confirmLabel: String,
    dismissLabel: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    tone: FarmDialogTone = FarmDialogTone.INFO,
    icon: ImageVector? = null
) {
    val safeButtonFocus = remember { FocusRequester() }
    LaunchedEffect(Unit) {
        runCatching { safeButtonFocus.requestFocus() }
    }

    val (tintColor, tintBg, defaultIcon) = dialogToneVisuals(tone)
    val scrimColor = FarmTheme.colors.ink.copy(alpha = if (FarmTheme.colors.isDark) 0.60f else 0.40f)
    val titleStyle = FarmTheme.typography.screenTitle.copy(fontSize = 20.sp, lineHeight = 26.sp)

    val hostContext = LocalContext.current
    val hostConfig = LocalConfiguration.current
    val hostResources = LocalResources.current
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            dismissOnBackPress = true,
            dismissOnClickOutside = true
        )
    ) {
        CompositionLocalProvider(
            LocalContext provides hostContext,
            LocalConfiguration provides hostConfig,
            LocalResources provides hostResources
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(scrimColor)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = onDismiss
                    )
                    .padding(horizontal = 24.dp),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    modifier = modifier
                        .fillMaxWidth()
                        .widthIn(max = 360.dp)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = {}
                        )
                        .semantics { paneTitle = title },
                    shape = RoundedCornerShape(28.dp),
                    color = FarmTheme.colors.surface,
                    contentColor = FarmTheme.colors.ink,
                    tonalElevation = 0.dp,
                    shadowElevation = 6.dp
                ) {
                    Column(
                        modifier = Modifier
                            .verticalScroll(rememberScrollState())
                            .padding(24.dp),
                        verticalArrangement = Arrangement.spacedBy(FarmTheme.spacing.sm)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(tintBg),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = icon ?: defaultIcon,
                                contentDescription = null,
                                tint = tintColor,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                        Text(
                            text = title,
                            style = titleStyle,
                            color = FarmTheme.colors.ink,
                            maxLines = 2,
                            modifier = Modifier.semantics { heading() }
                        )
                        Text(
                            text = message,
                            style = FarmTheme.typography.body,
                            color = FarmTheme.colors.inkMuted,
                            maxLines = 4
                        )
                        Spacer(modifier = Modifier.height(FarmTheme.spacing.xs))
                        Button(
                            onClick = onConfirm,
                            shape = FarmTheme.shapes.input,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (tone == FarmDialogTone.DANGER) {
                                    FarmTheme.colors.loss
                                } else {
                                    FarmTheme.colors.brand
                                },
                                contentColor = FarmTheme.colors.onBrand
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 52.dp)
                        ) {
                            Text(text = confirmLabel, style = FarmTheme.typography.label)
                        }
                        TextButton(
                            onClick = onDismiss,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .focusRequester(safeButtonFocus)
                        ) {
                            Text(
                                text = dismissLabel,
                                style = FarmTheme.typography.label,
                                color = FarmTheme.colors.inkMuted
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun dialogToneVisuals(tone: FarmDialogTone): Triple<Color, Color, ImageVector> = when (tone) {
    FarmDialogTone.DANGER -> Triple(FarmTheme.colors.loss, FarmTheme.colors.lossSoft, Icons.Rounded.DeleteForever)

    FarmDialogTone.CAUTION -> Triple(FarmTheme.colors.warn, FarmTheme.colors.warnSoft, Icons.Rounded.WarningAmber)

    FarmDialogTone.INFO -> Triple(
        FarmTheme.colors.brand,
        FarmTheme.colors.brand.copy(alpha = 0.12f),
        Icons.Rounded.Info
    )
}
