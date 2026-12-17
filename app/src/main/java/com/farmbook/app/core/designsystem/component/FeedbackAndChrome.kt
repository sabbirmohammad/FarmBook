package com.farmbook.app.core.designsystem.component

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.farmbook.app.R
import com.farmbook.app.core.designsystem.theme.FarmBookTheme
import com.farmbook.app.core.designsystem.theme.FarmTheme
import com.farmbook.app.core.designsystem.theme.ProjectModuleType

/**
 * Simple two-color empty state illustration, one sentence message, and single primary CTA.
 */
@Composable
fun EmptyState(
    title: String,
    message: String,
    ctaText: String,
    onCtaClick: () -> Unit,
    modifier: Modifier = Modifier,
    accentColor: Color = FarmTheme.colors.brand,
    accentSoft: Color = FarmTheme.colors.surfaceAlt
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(FarmTheme.spacing.xl),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(FarmTheme.spacing.sm)
    ) {
        Canvas(modifier = Modifier.size(84.dp)) {
            val w = size.width
            val h = size.height
            drawCircle(color = accentSoft, radius = w * 0.42f, center = Offset(w * 0.5f, h * 0.5f))
            val stroke = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round)
            val ledger = Path().apply {
                moveTo(w * 0.30f, h * 0.30f)
                lineTo(w * 0.70f, h * 0.30f)
                lineTo(w * 0.70f, h * 0.72f)
                lineTo(w * 0.30f, h * 0.72f)
                close()
            }
            drawPath(ledger, color = accentColor, style = stroke)
            drawLine(
                accentColor,
                Offset(w * 0.38f, h * 0.44f),
                Offset(w * 0.62f, h * 0.44f),
                stroke.width,
                StrokeCap.Round
            )
            drawLine(
                accentColor,
                Offset(w * 0.38f, h * 0.55f),
                Offset(w * 0.56f, h * 0.55f),
                stroke.width,
                StrokeCap.Round
            )
        }
        Text(
            text = title,
            style = FarmTheme.typography.sectionTitle,
            color = FarmTheme.colors.ink,
            textAlign = TextAlign.Center
        )
        Text(
            text = message,
            style = FarmTheme.typography.body,
            color = FarmTheme.colors.inkMuted,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(FarmTheme.spacing.xs))
        PrimaryButton(
            text = ctaText,
            onClick = onCtaClick,
            containerColor = accentColor
        )
    }
}

/**
 * Subtle offline reassurance chip displayed on Today.
 */
@Composable
fun OfflineChip(modifier: Modifier = Modifier, text: String = stringResource(R.string.offline_chip_label)) {
    Row(
        modifier = modifier
            .clip(FarmTheme.shapes.chip)
            .background(FarmTheme.colors.surfaceAlt)
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Icon(
            imageVector = Icons.Rounded.CloudOff,
            contentDescription = null,
            tint = FarmTheme.colors.inkMuted,
            modifier = Modifier.size(14.dp)
        )
        Text(
            text = text,
            style = FarmTheme.typography.caption,
            color = FarmTheme.colors.inkMuted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/**
 * Helper to trigger a standard Undo snackbar after save or delete.
 */
suspend fun SnackbarHostState.showUndoSnackbar(message: String, undoLabel: String, onUndo: () -> Unit) {
    val result = showSnackbar(
        message = message,
        actionLabel = undoLabel,
        duration = SnackbarDuration.Short
    )
    if (result == SnackbarResult.ActionPerformed) {
        onUndo()
    }
}

/**
 * Styled Field Instrument snackbar host for Undo notifications.
 */
@Composable
fun FarmUndoSnackbarHost(hostState: SnackbarHostState, modifier: Modifier = Modifier) {
    SnackbarHost(hostState = hostState, modifier = modifier) { data ->
        Snackbar(
            shape = FarmTheme.shapes.chip,
            containerColor = FarmTheme.colors.ink,
            contentColor = FarmTheme.colors.surface,
            action = {
                data.visuals.actionLabel?.let { label ->
                    TextButton(onClick = { data.performAction() }) {
                        Text(
                            text = label,
                            style = FarmTheme.typography.label,
                            color = FarmTheme.colors.brand
                        )
                    }
                }
            }
        ) {
            Text(
                text = data.visuals.message,
                style = FarmTheme.typography.label
            )
        }
    }
}

/**
 * Modal bottom sheet scaffold following the 28dp top corner radius rule.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FarmBottomSheet(
    title: String,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        sheetState = sheetState,
        modifier = modifier,
        shape = FarmTheme.shapes.sheet,
        containerColor = FarmTheme.colors.surface,
        contentColor = FarmTheme.colors.ink
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = FarmTheme.spacing.screenPadding)
                .padding(bottom = FarmTheme.spacing.xl)
        ) {
            Text(
                text = title,
                style = FarmTheme.typography.screenTitle,
                color = FarmTheme.colors.ink
            )
            if (!subtitle.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = subtitle,
                    style = FarmTheme.typography.label,
                    color = FarmTheme.colors.inkMuted
                )
            }
            Spacer(modifier = Modifier.height(FarmTheme.spacing.md))
            content()
        }
    }
}

/**
 * Top bar with optional collapsing accent header for project hubs and detail screens.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CollapsingAccentTopBar(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    projectType: ProjectModuleType? = null,
    collapsed: Boolean = false,
    onBackClick: (() -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {},
    expandedContent: @Composable ColumnScope.() -> Unit = {}
) {
    val accent = projectType?.let { FarmTheme.projectAccent(it) }
    val bgColor = accent?.accentSoft ?: FarmTheme.colors.surface
    val titleColor = FarmTheme.colors.ink

    Surface(
        modifier = modifier.fillMaxWidth(),
        color = bgColor,
        border = BorderStroke(0.dp, Color.Transparent)
    ) {
        Column(
            modifier = Modifier
                .windowInsetsPadding(WindowInsets.statusBars)
                .padding(
                    horizontal = FarmTheme.spacing.screenPadding,
                    vertical = FarmTheme.spacing.sm
                )
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs)
            ) {
                if (onBackClick != null) {
                    IconButton(
                        onClick = onBackClick,
                        modifier = Modifier.sizeIn(
                            minWidth = FarmTheme.spacing.minTouchTarget,
                            minHeight = FarmTheme.spacing.minTouchTarget
                        )
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(R.string.action_back),
                            tint = titleColor
                        )
                    }
                }
                FlowRow(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xxs),
                    itemVerticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier
                            .widthIn(min = 140.dp)
                            .padding(end = FarmTheme.spacing.xs)
                    ) {
                        Text(
                            text = title,
                            style = FarmTheme.typography.screenTitle,
                            color = titleColor,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (!subtitle.isNullOrBlank()) {
                            Text(
                                text = subtitle,
                                style = FarmTheme.typography.caption,
                                color = accent?.accentStrong ?: FarmTheme.colors.inkMuted,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    Row(content = actions)
                }
            }

            AnimatedVisibility(visible = !collapsed) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = FarmTheme.spacing.sm),
                    content = expandedContent
                )
            }
        }
    }
    HorizontalDivider(thickness = FarmTheme.spacing.hairline, color = FarmTheme.colors.line)
}

@Preview(showBackground = true)
@Composable
private fun FeedbackAndChromePreview() {
    FarmBookTheme {
        Column(modifier = Modifier.background(FarmTheme.colors.bg)) {
            CollapsingAccentTopBar(
                title = "Cow Barn A",
                subtitle = "24 active animals",
                projectType = ProjectModuleType.COW,
                onBackClick = {}
            ) {
                OfflineChip()
            }
            EmptyState(
                title = "No weights yet",
                message = "No weights yet. Add the first one to see growth.",
                ctaText = "Add your first cow",
                onCtaClick = {},
                accentColor = FarmTheme.colors.cow.accent,
                accentSoft = FarmTheme.colors.cow.accentSoft
            )
        }
    }
}
