package com.farmbook.app.core.designsystem.component

import android.provider.Settings
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.farmbook.app.R
import com.farmbook.app.core.designsystem.theme.FarmTheme

/**
 * Reads system "Remove animations" preference (`ANIMATOR_DURATION_SCALE == 0f`).
 */
@Composable
fun rememberPrefersReducedMotion(): Boolean {
    val context = LocalContext.current
    return remember(context) {
        val scale = runCatching {
            Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f)
        }.getOrDefault(1f)
        scale == 0f
    }
}

/**
 * DeltaPill wrapper that slides in smoothly (250 ms) unless reduced motion is enabled.
 */
@Composable
fun AnimatedDeltaPill(text: String, direction: DeltaDirection, modifier: Modifier = Modifier, caption: String? = null) {
    val reducedMotion = rememberPrefersReducedMotion()
    if (reducedMotion) {
        DeltaPill(text = text, direction = direction, modifier = modifier, caption = caption)
        return
    }
    AnimatedVisibility(
        visible = true,
        enter = fadeIn(tween(250, easing = FastOutSlowInEasing)) +
            slideInHorizontally(tween(250, easing = FastOutSlowInEasing)) { it / 4 },
        modifier = modifier
    ) {
        DeltaPill(text = text, direction = direction, caption = caption)
    }
}

/**
 * Accessible skeleton loader card used during initial screen loading, respecting reduced-motion settings.
 */
@Composable
fun SkeletonLoadingList(modifier: Modifier = Modifier, cardCount: Int = 4, cardHeight: Dp = 88.dp) {
    val reducedMotion = rememberPrefersReducedMotion()
    val alpha = if (reducedMotion) {
        0.65f
    } else {
        val transition = rememberInfiniteTransition(label = "skeletonPulse")
        val animatedAlpha by transition.animateFloat(
            initialValue = 0.45f,
            targetValue = 0.85f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 700, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "skeletonAlpha"
        )
        animatedAlpha
    }
    val loadingLabel = stringResource(R.string.app_name)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(FarmTheme.spacing.screenPadding)
            .semantics { contentDescription = loadingLabel },
        verticalArrangement = Arrangement.spacedBy(FarmTheme.spacing.sm)
    ) {
        repeat(cardCount) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(cardHeight),
                shape = FarmTheme.shapes.card,
                color = FarmTheme.colors.surfaceAlt.copy(alpha = alpha)
            ) {
                Column(
                    modifier = Modifier.padding(FarmTheme.spacing.cardPadding),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.45f)
                            .height(14.dp)
                            .clip(FarmTheme.shapes.chip)
                            .background(FarmTheme.colors.line)
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.75f)
                            .height(12.dp)
                            .clip(FarmTheme.shapes.chip)
                            .background(FarmTheme.colors.line)
                    )
                }
            }
        }
    }
}
