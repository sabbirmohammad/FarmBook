package com.farmbook.app.core.designsystem.component

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.farmbook.app.R
import com.farmbook.app.core.designsystem.theme.FarmTheme

enum class ProgressSheetState {
    RUNNING,
    SUCCESS,
    ERROR
}

/**
 * Non-dismissible long-operation sheet for backup, restore, and PDF/CSV export.
 * While [state] == [ProgressSheetState.RUNNING], only explicit Cancel closes or cancels it.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProgressSheet(
    title: String,
    stepText: String,
    state: ProgressSheetState,
    progressFraction: Float? = null,
    etaOrHintText: String? = null,
    onCancel: (() -> Unit)? = null,
    actionLabel: String? = null,
    onActionClick: (() -> Unit)? = null,
    onDismissFinished: () -> Unit = {}
) {
    val isFinished = state != ProgressSheetState.RUNNING
    val sheetState = rememberModalBottomSheetState(
        skipPartiallyExpanded = true,
        confirmValueChange = { target ->
            if (target == SheetValue.Hidden && !isFinished) false else true
        }
    )

    val hostContext = LocalContext.current
    val hostConfig = LocalConfiguration.current
    val hostResources = LocalResources.current
    val scrimAlpha = if (FarmTheme.colors.isDark) 0.60f else 0.40f
    ModalBottomSheet(
        onDismissRequest = { if (isFinished) onDismissFinished() },
        sheetState = sheetState,
        sheetMaxWidth = 560.dp,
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
            BackHandler(enabled = !isFinished) {
                onCancel?.invoke()
            }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 560.dp)
                    .navigationBarsPadding()
                    .padding(horizontal = FarmTheme.spacing.xl, vertical = FarmTheme.spacing.lg)
                    .semantics { paneTitle = title },
                verticalArrangement = Arrangement.spacedBy(FarmTheme.spacing.md)
            ) {
                ProgressHeaderRow(title = title, state = state)
                if (state == ProgressSheetState.RUNNING) {
                    ProgressBarTrack(progressFraction = progressFraction)
                }
                Text(
                    text = stepText,
                    style = FarmTheme.typography.body,
                    color = if (state == ProgressSheetState.ERROR) FarmTheme.colors.loss else FarmTheme.colors.ink
                )
                if (!etaOrHintText.isNullOrBlank()) {
                    Text(
                        text = etaOrHintText,
                        style = FarmTheme.typography.label,
                        color = FarmTheme.colors.inkMuted
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                ProgressFooterAction(
                    state = state,
                    onCancel = onCancel,
                    actionLabel = actionLabel,
                    onActionClick = onActionClick
                )
            }
        }
    }
}

@Composable
private fun ProgressHeaderRow(title: String, state: ProgressSheetState) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        when (state) {
            ProgressSheetState.SUCCESS -> Icon(
                imageVector = Icons.Rounded.CheckCircle,
                contentDescription = null,
                tint = FarmTheme.colors.gain,
                modifier = Modifier.size(24.dp)
            )

            ProgressSheetState.ERROR -> Icon(
                imageVector = Icons.Rounded.ErrorOutline,
                contentDescription = null,
                tint = FarmTheme.colors.loss,
                modifier = Modifier.size(24.dp)
            )

            ProgressSheetState.RUNNING -> Unit
        }
        Text(
            text = title,
            style = FarmTheme.typography.sectionTitle,
            color = FarmTheme.colors.ink,
            maxLines = 2,
            modifier = Modifier.semantics { heading() }
        )
    }
}

@Composable
private fun ProgressBarTrack(progressFraction: Float?) {
    if (progressFraction != null) {
        LinearProgressIndicator(
            progress = { progressFraction.coerceIn(0f, 1f) },
            color = FarmTheme.colors.brand,
            trackColor = FarmTheme.colors.surfaceAlt,
            modifier = Modifier.fillMaxWidth()
        )
    } else {
        LinearProgressIndicator(
            color = FarmTheme.colors.brand,
            trackColor = FarmTheme.colors.surfaceAlt,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun ProgressFooterAction(
    state: ProgressSheetState,
    onCancel: (() -> Unit)?,
    actionLabel: String?,
    onActionClick: (() -> Unit)?
) {
    if (state == ProgressSheetState.RUNNING && onCancel != null) {
        TextButton(
            onClick = onCancel,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
        ) {
            Text(
                text = stringResource(R.string.action_cancel),
                style = FarmTheme.typography.label,
                color = FarmTheme.colors.loss
            )
        }
    } else if (state != ProgressSheetState.RUNNING && actionLabel != null && onActionClick != null) {
        Button(
            onClick = onActionClick,
            shape = FarmTheme.shapes.input,
            colors = ButtonDefaults.buttonColors(
                containerColor = if (state == ProgressSheetState.ERROR) {
                    FarmTheme.colors.loss
                } else {
                    FarmTheme.colors.brand
                },
                contentColor = FarmTheme.colors.onBrand
            ),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 56.dp)
        ) {
            Text(text = actionLabel, style = FarmTheme.typography.label)
        }
    }
}
