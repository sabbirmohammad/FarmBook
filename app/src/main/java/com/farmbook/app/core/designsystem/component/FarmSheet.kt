package com.farmbook.app.core.designsystem.component

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.farmbook.app.R
import com.farmbook.app.core.designsystem.icon.ProjectGlyph
import com.farmbook.app.core.designsystem.theme.FarmTheme
import com.farmbook.app.core.designsystem.theme.ProjectModuleType

enum class FarmSheetDetent {
    COMPACT,
    HALF,
    EXPANDED
}

/**
 * Standard FarmBook bottom sheet with detents, grab handle, dirty discard guard, sticky 56dp action,
 * 400ms check morph on success, 560dp tablet max width, and TalkBack pane announcements.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FarmSheet(
    title: String,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    projectType: ProjectModuleType? = null,
    detent: FarmSheetDetent = FarmSheetDetent.HALF,
    scrollable: Boolean = true,
    isDirty: Boolean = false,
    primaryLabel: String? = null,
    primaryEnabled: Boolean = true,
    primarySuccess: Boolean = false,
    onPrimaryClick: (() -> Unit)? = null,
    secondaryLabel: String? = null,
    onSecondaryClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    var confirmingDiscard by remember { mutableStateOf(false) }
    val shouldWarnDiscard = isDirty && !confirmingDiscard && !primarySuccess
    val requestDismiss = {
        if (shouldWarnDiscard) {
            confirmingDiscard = true
        } else {
            onDismissRequest()
        }
    }

    val sheetState = rememberModalBottomSheetState(
        skipPartiallyExpanded = true,
        confirmValueChange = { target ->
            if (target == SheetValue.Hidden && shouldWarnDiscard) {
                confirmingDiscard = true
                false
            } else {
                true
            }
        }
    )

    val hostContext = LocalContext.current
    val hostConfig = LocalConfiguration.current
    val hostResources = LocalResources.current
    val maxSheetHeight = rememberDetentHeight(detent)
    val scrimAlpha = if (FarmTheme.colors.isDark) 0.60f else 0.40f
    ModalBottomSheet(
        onDismissRequest = { requestDismiss() },
        sheetState = sheetState,
        sheetMaxWidth = 560.dp,
        modifier = modifier,
        shape = FarmTheme.shapes.sheet,
        containerColor = FarmTheme.colors.surface,
        contentColor = FarmTheme.colors.ink,
        scrimColor = FarmTheme.colors.ink.copy(alpha = scrimAlpha),
        dragHandle = null
    ) {
        CompositionLocalProvider(
            LocalContext provides hostContext,
            LocalConfiguration provides hostConfig,
            LocalResources provides hostResources
        ) {
            BackHandler(enabled = confirmingDiscard) { confirmingDiscard = false }
            val titleFocus = remember { FocusRequester() }
            LaunchedEffect(confirmingDiscard) { runCatching { titleFocus.requestFocus() } }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 560.dp)
                    .heightIn(max = maxSheetHeight)
                    .semantics { paneTitle = title }
            ) {
                SheetGrabHandle()
                if (confirmingDiscard) {
                    DiscardChangesSheetContent(
                        onDiscard = onDismissRequest,
                        onKeepEditing = { confirmingDiscard = false }
                    )
                } else {
                    SheetStandardBody(
                        title = title,
                        subtitle = subtitle,
                        projectType = projectType,
                        scrollable = scrollable,
                        titleFocus = titleFocus,
                        onCloseClick = { requestDismiss() },
                        primaryLabel = primaryLabel,
                        primaryEnabled = primaryEnabled,
                        primarySuccess = primarySuccess,
                        onPrimaryClick = onPrimaryClick,
                        secondaryLabel = secondaryLabel,
                        onSecondaryClick = onSecondaryClick,
                        content = content
                    )
                }
            }
        }
    }
}

@Composable
private fun rememberDetentHeight(detent: FarmSheetDetent) = when (detent) {
    FarmSheetDetent.COMPACT -> (LocalConfiguration.current.screenHeightDp.dp * 0.45f).coerceAtLeast(240.dp)
    FarmSheetDetent.HALF -> (LocalConfiguration.current.screenHeightDp.dp * 0.68f).coerceAtLeast(360.dp)
    FarmSheetDetent.EXPANDED -> (LocalConfiguration.current.screenHeightDp.dp - 48.dp).coerceAtLeast(420.dp)
}

@Composable
private fun SheetStandardBody(
    title: String,
    subtitle: String?,
    projectType: ProjectModuleType?,
    scrollable: Boolean,
    titleFocus: FocusRequester,
    onCloseClick: () -> Unit,
    primaryLabel: String?,
    primaryEnabled: Boolean,
    primarySuccess: Boolean,
    onPrimaryClick: (() -> Unit)?,
    secondaryLabel: String?,
    onSecondaryClick: (() -> Unit)?,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        SheetHeaderRow(
            title = title,
            subtitle = subtitle,
            projectType = projectType,
            onCloseClick = onCloseClick,
            titleModifier = Modifier.focusRequester(titleFocus)
        )
        HorizontalDivider(thickness = FarmTheme.spacing.hairline, color = FarmTheme.colors.line)
        val bodyModifier = Modifier
            .weight(1f, fill = false)
            .let { base -> if (scrollable) base.verticalScroll(rememberScrollState()) else base }
            .padding(horizontal = FarmTheme.spacing.md, vertical = FarmTheme.spacing.md)
        Column(
            modifier = bodyModifier,
            verticalArrangement = Arrangement.spacedBy(FarmTheme.spacing.md),
            content = content
        )
        if (primaryLabel != null && onPrimaryClick != null) {
            StickySheetFooter(
                primaryLabel = primaryLabel,
                primaryEnabled = primaryEnabled,
                primarySuccess = primarySuccess,
                onPrimaryClick = onPrimaryClick,
                secondaryLabel = secondaryLabel,
                onSecondaryClick = onSecondaryClick
            )
        } else {
            Spacer(
                modifier = Modifier
                    .navigationBarsPadding()
                    .imePadding()
                    .height(FarmTheme.spacing.md)
            )
        }
    }
}

@Composable
private fun SheetGrabHandle() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 12.dp, bottom = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(width = 32.dp, height = 4.dp)
                .clip(RoundedCornerShape(50))
                .background(FarmTheme.colors.line)
        )
    }
}

@Composable
private fun SheetHeaderRow(
    title: String,
    subtitle: String?,
    projectType: ProjectModuleType?,
    onCloseClick: () -> Unit,
    titleModifier: Modifier = Modifier
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(
                start = FarmTheme.spacing.md,
                end = FarmTheme.spacing.xs,
                bottom = FarmTheme.spacing.sm
            ),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(FarmTheme.spacing.sm)
    ) {
        if (projectType != null) {
            val accent = FarmTheme.projectAccent(projectType)
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(accent.accentSoft),
                contentAlignment = Alignment.Center
            ) {
                ProjectGlyph(type = projectType, size = 20.dp)
            }
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = FarmTheme.typography.sectionTitle,
                color = FarmTheme.colors.ink,
                maxLines = 2,
                modifier = titleModifier.semantics { heading() }
            )
            if (!subtitle.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = FarmTheme.typography.label,
                    color = FarmTheme.colors.inkMuted,
                    maxLines = 2
                )
            }
        }
        IconButton(
            onClick = onCloseClick,
            modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Close,
                contentDescription = stringResource(R.string.action_close),
                tint = FarmTheme.colors.inkMuted
            )
        }
    }
}

@Composable
private fun StickySheetFooter(
    primaryLabel: String,
    primaryEnabled: Boolean,
    primarySuccess: Boolean,
    onPrimaryClick: () -> Unit,
    secondaryLabel: String?,
    onSecondaryClick: (() -> Unit)?
) {
    HorizontalDivider(thickness = FarmTheme.spacing.hairline, color = FarmTheme.colors.line)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .imePadding()
            .padding(FarmTheme.spacing.md),
        verticalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs)
    ) {
        val reducedMotion = rememberPrefersReducedMotion()
        val morphMs = if (reducedMotion) 0 else 400
        Button(
            onClick = { if (!primarySuccess) onPrimaryClick() },
            enabled = primaryEnabled || primarySuccess,
            shape = FarmTheme.shapes.input,
            colors = ButtonDefaults.buttonColors(
                containerColor = if (primarySuccess) FarmTheme.colors.gain else FarmTheme.colors.brand,
                contentColor = FarmTheme.colors.onBrand
            ),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = FarmTheme.spacing.primaryActionHeight)
        ) {
            AnimatedContent(
                targetState = primarySuccess,
                transitionSpec = {
                    fadeIn(tween(morphMs / 2)) togetherWith fadeOut(tween(morphMs / 2))
                },
                label = "sheetPrimarySuccessMorph"
            ) { success ->
                if (success) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = primaryLabel,
                        modifier = Modifier.size(24.dp)
                    )
                } else {
                    Text(text = primaryLabel, style = FarmTheme.typography.label)
                }
            }
        }
        if (secondaryLabel != null && onSecondaryClick != null && !primarySuccess) {
            TextButton(
                onClick = onSecondaryClick,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = FarmTheme.spacing.minTouchTarget)
            ) {
                Text(
                    text = secondaryLabel,
                    style = FarmTheme.typography.label,
                    color = FarmTheme.colors.inkMuted
                )
            }
        }
    }
}

@Composable
private fun DiscardChangesSheetContent(onDiscard: () -> Unit, onKeepEditing: () -> Unit) {
    val safeFocus = remember { FocusRequester() }
    LaunchedEffect(Unit) { runCatching { safeFocus.requestFocus() } }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(FarmTheme.spacing.xl),
        verticalArrangement = Arrangement.spacedBy(FarmTheme.spacing.sm)
    ) {
        Text(
            text = stringResource(R.string.popup_discard_title),
            style = FarmTheme.typography.screenTitle,
            color = FarmTheme.colors.ink,
            maxLines = 2
        )
        Text(
            text = stringResource(R.string.popup_discard_message),
            style = FarmTheme.typography.body,
            color = FarmTheme.colors.inkMuted
        )
        Spacer(modifier = Modifier.height(FarmTheme.spacing.xs))
        Button(
            onClick = onDiscard,
            shape = FarmTheme.shapes.input,
            colors = ButtonDefaults.buttonColors(
                containerColor = FarmTheme.colors.loss,
                contentColor = FarmTheme.colors.onBrand
            ),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 52.dp)
        ) {
            Text(text = stringResource(R.string.popup_discard_confirm), style = FarmTheme.typography.label)
        }
        TextButton(
            onClick = onKeepEditing,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .focusRequester(safeFocus)
        ) {
            Text(text = stringResource(R.string.popup_keep_editing), style = FarmTheme.typography.label)
        }
    }
}
