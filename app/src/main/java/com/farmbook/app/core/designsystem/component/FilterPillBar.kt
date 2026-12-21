package com.farmbook.app.core.designsystem.component

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.farmbook.app.core.designsystem.theme.FarmTheme

/**
 * Compact 1-line filter pill with >=48dp touch target opening a [ChoiceSheet] or toggling a quick filter.
 * Replaces multi-row wrapping chip groups while preserving clean high-contrast sunlight readability.
 */
@Composable
fun FilterDropdownPill(
    label: String,
    active: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    accentColor: Color = FarmTheme.colors.brand,
    leadingIcon: (@Composable () -> Unit)? = null,
    showChevron: Boolean = true
) {
    val bgColor = if (active) accentColor.copy(alpha = 0.12f) else FarmTheme.colors.surface
    val borderColor = if (active) accentColor else FarmTheme.colors.line
    val contentColor = if (active) accentColor else FarmTheme.colors.ink

    Box(
        modifier = modifier
            .heightIn(min = FarmTheme.spacing.minTouchTarget)
            .clip(FarmTheme.shapes.pill)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { this.selected = active },
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = FarmTheme.shapes.pill,
            color = bgColor,
            border = BorderStroke(1.dp, borderColor),
            modifier = Modifier.heightIn(min = 38.dp)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (leadingIcon != null) {
                    leadingIcon()
                }
                Text(
                    text = label,
                    style = FarmTheme.typography.label,
                    color = contentColor
                )
                if (showChevron) {
                    Icon(
                        imageVector = Icons.Rounded.KeyboardArrowDown,
                        contentDescription = null,
                        tint = contentColor,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun FilterActionPill(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    active: Boolean = false,
    accentColor: Color = FarmTheme.colors.brand,
    icon: ImageVector? = null
) {
    FilterDropdownPill(
        label = label,
        active = active,
        onClick = onClick,
        modifier = modifier,
        accentColor = accentColor,
        leadingIcon = icon?.let { vector ->
            {
                Icon(
                    imageVector = vector,
                    contentDescription = null,
                    tint = if (active) accentColor else FarmTheme.colors.inkMuted,
                    modifier = Modifier.size(16.dp)
                )
            }
        },
        showChevron = false
    )
}
