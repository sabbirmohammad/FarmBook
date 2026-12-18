package com.farmbook.app.core.designsystem.component

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.farmbook.app.core.designsystem.theme.FarmTheme
import kotlinx.coroutines.delay

enum class FarmSnackbarTone {
    DEFAULT,
    SUCCESS,
    WARN,
    ERROR
}

data class FarmSnackbarMessage(
    val id: Long = System.nanoTime(),
    val text: String,
    val tone: FarmSnackbarTone = FarmSnackbarTone.DEFAULT,
    val actionLabel: String? = null,
    val onAction: (() -> Unit)? = null
)

/**
 * Single-at-a-time snackbar controller enforcing 4s (or 6s with action) timeouts,
 * replacement semantics, swipe-to-dismiss, and TalkBack live-region announcements.
 */
@Stable
class FarmSnackbarState {
    var current by mutableStateOf<FarmSnackbarMessage?>(null)
        private set

    fun show(
        message: String,
        tone: FarmSnackbarTone = FarmSnackbarTone.DEFAULT,
        actionLabel: String? = null,
        onAction: (() -> Unit)? = null
    ) {
        current = FarmSnackbarMessage(
            text = message,
            tone = tone,
            actionLabel = actionLabel,
            onAction = onAction
        )
    }

    fun dismiss() {
        current = null
    }
}

@Composable
fun rememberFarmSnackbarState(): FarmSnackbarState = remember { FarmSnackbarState() }

val LocalFarmSnackbar = staticCompositionLocalOf<FarmSnackbarState?> { null }

@Composable
fun FarmSnackbarHost(state: FarmSnackbarState, modifier: Modifier = Modifier) {
    val msg = state.current
    LaunchedEffect(msg?.id) {
        if (msg != null) {
            val timeoutMs = if (msg.actionLabel != null) 6_000L else 4_000L
            delay(timeoutMs)
            if (state.current?.id == msg.id) state.dismiss()
        }
    }

    AnimatedVisibility(
        visible = msg != null,
        enter = fadeIn() + slideInVertically { it / 2 },
        exit = fadeOut() + slideOutVertically { it / 2 },
        modifier = modifier
    ) {
        if (msg != null) {
            val dismissState = rememberSwipeToDismissBoxState()
            LaunchedEffect(dismissState.currentValue) {
                if (dismissState.currentValue != SwipeToDismissBoxValue.Settled) {
                    state.dismiss()
                }
            }
            SwipeToDismissBox(
                state = dismissState,
                backgroundContent = {},
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 560.dp)
                    .padding(horizontal = FarmTheme.spacing.md, vertical = FarmTheme.spacing.xs)
            ) {
                SnackbarPill(
                    message = msg,
                    onAction = {
                        msg.onAction?.invoke()
                        state.dismiss()
                    }
                )
            }
        }
    }
}

@Composable
private fun SnackbarPill(message: FarmSnackbarMessage, onAction: () -> Unit) {
    val (icon, tint) = when (message.tone) {
        FarmSnackbarTone.SUCCESS -> Icons.Rounded.CheckCircle to FarmTheme.colors.gain
        FarmSnackbarTone.WARN -> Icons.Rounded.WarningAmber to FarmTheme.colors.warn
        FarmSnackbarTone.ERROR -> Icons.Rounded.ErrorOutline to FarmTheme.colors.loss
        FarmSnackbarTone.DEFAULT -> Icons.Rounded.Info to FarmTheme.colors.surface
    }
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = FarmTheme.colors.ink,
        contentColor = FarmTheme.colors.surface,
        shadowElevation = 4.dp,
        modifier = Modifier
            .fillMaxWidth()
            .semantics { liveRegion = LiveRegionMode.Polite }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 14.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(20.dp)
            )
            Text(
                text = message.text,
                style = FarmTheme.typography.label,
                color = FarmTheme.colors.surface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            message.actionLabel?.let { label ->
                TextButton(
                    onClick = onAction,
                    modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                ) {
                    Text(
                        text = label,
                        style = FarmTheme.typography.label,
                        color = FarmTheme.colors.poultry.accent
                    )
                }
            }
        }
    }
}
