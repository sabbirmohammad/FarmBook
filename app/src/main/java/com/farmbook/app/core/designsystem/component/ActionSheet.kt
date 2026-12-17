package com.farmbook.app.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.farmbook.app.core.designsystem.theme.FarmTheme
import com.farmbook.app.core.designsystem.theme.ProjectModuleType

data class FarmActionItem(
    val id: String,
    val label: String,
    val icon: ImageVector,
    val destructive: Boolean = false,
    val enabled: Boolean = true,
    val onClick: () -> Unit
)

/**
 * Thumb-zone action menu sheet replacing long-press menus and DropdownMenu overflows.
 * Normal 56dp rows appear first; destructive actions appear last separated by a hairline in loss color.
 */
@Composable
fun ActionSheet(
    title: String,
    actions: List<FarmActionItem>,
    onDismiss: () -> Unit,
    subtitle: String? = null,
    projectType: ProjectModuleType? = null
) {
    val regularActions = actions.filterNot { it.destructive }
    val destructiveActions = actions.filter { it.destructive }

    FarmSheet(
        title = title,
        subtitle = subtitle,
        projectType = projectType,
        detent = FarmSheetDetent.COMPACT,
        onDismissRequest = onDismiss
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            regularActions.forEach { action ->
                ActionSheetRow(action = action)
            }
            if (regularActions.isNotEmpty() && destructiveActions.isNotEmpty()) {
                HorizontalDivider(
                    modifier = Modifier.padding(vertical = 4.dp),
                    thickness = FarmTheme.spacing.hairline,
                    color = FarmTheme.colors.line
                )
            }
            destructiveActions.forEach { action ->
                ActionSheetRow(action = action)
            }
        }
    }
}

@Composable
private fun ActionSheetRow(action: FarmActionItem) {
    val tint = if (action.destructive) FarmTheme.colors.loss else FarmTheme.colors.ink
    val badgeBg = if (action.destructive) FarmTheme.colors.lossSoft else FarmTheme.colors.surfaceAlt
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .clip(FarmTheme.shapes.input)
            .clickable(enabled = action.enabled, role = Role.Button, onClick = action.onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(CircleShape)
                .background(badgeBg),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = action.icon,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(20.dp)
            )
        }
        Text(
            text = action.label,
            style = FarmTheme.typography.body,
            color = if (action.enabled) tint else FarmTheme.colors.inkMuted,
            maxLines = 2,
            modifier = Modifier.weight(1f)
        )
    }
}
