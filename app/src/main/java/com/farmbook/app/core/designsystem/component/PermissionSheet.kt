package com.farmbook.app.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.farmbook.app.R
import com.farmbook.app.core.designsystem.theme.FarmTheme

/**
 * Educational rationale sheet shown before triggering Android system permission dialogs or Google Sign-In.
 * Handles denied state gracefully by pointing to system app settings.
 */
@Composable
fun PermissionSheet(
    title: String,
    reasonBody: String,
    benefitSummary: String,
    icon: ImageVector,
    onAllow: () -> Unit,
    onDismiss: () -> Unit,
    permanentlyDenied: Boolean = false,
    onOpenSettings: (() -> Unit)? = null
) {
    val primaryText = if (permanentlyDenied && onOpenSettings != null) {
        stringResource(R.string.popup_open_settings)
    } else {
        stringResource(R.string.popup_allow)
    }
    val primaryClick = if (permanentlyDenied && onOpenSettings != null) {
        onOpenSettings
    } else {
        onAllow
    }

    FarmSheet(
        title = title,
        detent = FarmSheetDetent.COMPACT,
        onDismissRequest = onDismiss,
        primaryLabel = primaryText,
        onPrimaryClick = primaryClick,
        secondaryLabel = stringResource(R.string.popup_not_now),
        onSecondaryClick = onDismiss
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .clip(CircleShape)
                    .background(FarmTheme.colors.brand.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = FarmTheme.colors.brand,
                    modifier = Modifier.size(32.dp)
                )
            }
        }
        Text(
            text = reasonBody,
            style = FarmTheme.typography.body,
            color = FarmTheme.colors.ink
        )
        Text(
            text = benefitSummary,
            style = FarmTheme.typography.label,
            color = FarmTheme.colors.inkMuted
        )
    }
}
