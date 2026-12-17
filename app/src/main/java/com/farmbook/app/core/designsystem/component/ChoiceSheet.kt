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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.farmbook.app.R
import com.farmbook.app.core.designsystem.theme.FarmTheme
import com.farmbook.app.core.designsystem.theme.ProjectModuleType

data class ChoiceOption<T>(
    val value: T,
    val title: String,
    val subtitle: String? = null,
    val leadingIcon: ImageVector? = null,
    val recent: Boolean = false
)

/**
 * Searchable single-select choice sheet replacing all dropdowns and spinners.
 * Rows are >= 56dp with optional leading icon, secondary line, recent-first ordering,
 * search bar when options > 8, and optional "Add new" action row at the bottom.
 */
@Composable
fun <T> ChoiceSheet(
    title: String,
    options: List<ChoiceOption<T>>,
    selectedValue: T?,
    onSelect: (T) -> Unit,
    onDismiss: () -> Unit,
    subtitle: String? = null,
    projectType: ProjectModuleType? = null,
    onAddNew: (() -> Unit)? = null,
    addNewLabel: String? = null
) {
    var query by remember { mutableStateOf("") }
    val showSearch = options.size > 8
    val ordered = remember(options, query) {
        val sorted = options.sortedByDescending { it.recent }
        val q = query.trim()
        if (q.isEmpty()) {
            sorted
        } else {
            sorted.filter {
                it.title.contains(q, ignoreCase = true) ||
                    (it.subtitle?.contains(q, ignoreCase = true) == true)
            }
        }
    }

    FarmSheet(
        title = title,
        subtitle = subtitle,
        projectType = projectType,
        detent = if (options.size > 6) FarmSheetDetent.HALF else FarmSheetDetent.COMPACT,
        onDismissRequest = onDismiss
    ) {
        if (showSearch) {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text(stringResource(R.string.popup_search_hint)) },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        }
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            ordered.forEach { opt ->
                val isSelected = opt.value == selectedValue
                ChoiceOptionRow(
                    option = opt,
                    isSelected = isSelected,
                    onClick = { onSelect(opt.value) }
                )
            }
            if (onAddNew != null) {
                HorizontalDivider(
                    modifier = Modifier.padding(vertical = 4.dp),
                    thickness = FarmTheme.spacing.hairline,
                    color = FarmTheme.colors.line
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 56.dp)
                        .clip(FarmTheme.shapes.input)
                        .clickable(role = Role.Button, onClick = onAddNew)
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(FarmTheme.colors.brand.copy(alpha = 0.12f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = null,
                            tint = FarmTheme.colors.brand,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Text(
                        text = addNewLabel ?: stringResource(R.string.popup_add_new),
                        style = FarmTheme.typography.body,
                        color = FarmTheme.colors.brand
                    )
                }
            }
        }
    }
}

@Composable
private fun <T> ChoiceOptionRow(option: ChoiceOption<T>, isSelected: Boolean, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .clip(FarmTheme.shapes.input)
            .background(if (isSelected) FarmTheme.colors.brand.copy(alpha = 0.08f) else FarmTheme.colors.surface)
            .clickable(role = Role.RadioButton, onClick = onClick)
            .semantics { selected = isSelected }
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (option.leadingIcon != null) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(FarmTheme.colors.surfaceAlt),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = option.leadingIcon,
                    contentDescription = null,
                    tint = if (isSelected) FarmTheme.colors.brand else FarmTheme.colors.inkMuted,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = option.title,
                style = FarmTheme.typography.body,
                color = FarmTheme.colors.ink,
                maxLines = 2
            )
            if (!option.subtitle.isNullOrBlank()) {
                Text(
                    text = option.subtitle,
                    style = FarmTheme.typography.label,
                    color = FarmTheme.colors.inkMuted,
                    maxLines = 2
                )
            }
        }
        Icon(
            imageVector = if (isSelected) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
            contentDescription = null,
            tint = if (isSelected) FarmTheme.colors.brand else FarmTheme.colors.inkMuted,
            modifier = Modifier.size(22.dp)
        )
    }
}
