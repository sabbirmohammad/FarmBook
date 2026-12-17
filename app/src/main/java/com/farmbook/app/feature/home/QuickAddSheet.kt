package com.farmbook.app.feature.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddCard
import androidx.compose.material.icons.rounded.CheckCircleOutline
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.farmbook.app.R
import com.farmbook.app.core.designsystem.component.FarmBottomSheet
import com.farmbook.app.core.designsystem.component.FarmCard
import com.farmbook.app.core.designsystem.component.PrimaryButton
import com.farmbook.app.core.designsystem.component.SecondaryButton
import com.farmbook.app.core.designsystem.icon.ProjectGlyph
import com.farmbook.app.core.designsystem.theme.FarmTheme
import com.farmbook.app.domain.model.LedgerKind
import com.farmbook.app.domain.module.QuickAction

private enum class QuickAddMode(val titleRes: Int) {
    MENU(R.string.quick_add_title),
    EXPENSE(R.string.qa_quick_expense_title),
    INCOME(R.string.qa_quick_income_title),
    TASK(R.string.qa_add_task)
}

@Composable
fun QuickAddModalSheet(
    contextProjectId: String?,
    onDismiss: () -> Unit,
    onFeedback: (String) -> Unit,
    viewModel: QuickAddViewModel = hiltViewModel()
) {
    LaunchedEffect(contextProjectId) {
        viewModel.setContextProject(contextProjectId)
    }

    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var mode by remember { mutableStateOf(QuickAddMode.MENU) }

    val subtitle = state.activeProject?.let {
        stringResource(R.string.quick_add_context_subtitle, it.name)
    } ?: stringResource(R.string.quick_add_all_subtitle)

    FarmBottomSheet(
        title = stringResource(mode.titleRes),
        subtitle = subtitle,
        onDismissRequest = onDismiss
    ) {
        QuickAddSheetContent(
            mode = mode,
            state = state,
            onModeChange = { mode = it },
            onDismiss = onDismiss,
            onFeedback = onFeedback,
            onSaveLedger = { projectId, kind, category, amount, note, msg ->
                viewModel.saveLedgerEntry(projectId, kind, category, amount, state.currencyCode, note) {
                    onDismiss()
                    onFeedback(msg)
                }
            },
            onSaveTask = { projectId, title, msg ->
                viewModel.saveTask(projectId, title) {
                    onDismiss()
                    onFeedback(msg)
                }
            }
        )
    }
}

@Composable
private fun QuickAddSheetContent(
    mode: QuickAddMode,
    state: QuickAddUiState,
    onModeChange: (QuickAddMode) -> Unit,
    onDismiss: () -> Unit,
    onFeedback: (String) -> Unit,
    onSaveLedger: (String, LedgerKind, String, String, String, String) -> Unit,
    onSaveTask: (String?, String, String) -> Unit
) {
    val savedEntryMsg = stringResource(R.string.qa_saved_entry)
    val savedTaskMsg = stringResource(R.string.qa_saved_task)

    when (mode) {
        QuickAddMode.MENU -> QuickAddActionGrid(
            actions = state.prioritizedActions,
            onActionClick = { action ->
                when (action.id) {
                    "add_expense" -> onModeChange(QuickAddMode.EXPENSE)

                    "add_income" -> onModeChange(QuickAddMode.INCOME)

                    "add_task" -> onModeChange(QuickAddMode.TASK)

                    else -> {
                        onDismiss()
                        onFeedback(action.id)
                    }
                }
            }
        )

        QuickAddMode.EXPENSE, QuickAddMode.INCOME -> {
            val kind = if (mode == QuickAddMode.EXPENSE) LedgerKind.EXPENSE else LedgerKind.INCOME
            QuickLedgerForm(
                state = state,
                kind = kind,
                onBack = { onModeChange(QuickAddMode.MENU) },
                onSave = { projectId, category, amount, note ->
                    onSaveLedger(projectId, kind, category, amount, note, savedEntryMsg)
                }
            )
        }

        QuickAddMode.TASK -> QuickTaskForm(
            state = state,
            onBack = { onModeChange(QuickAddMode.MENU) },
            onSave = { projectId, title -> onSaveTask(projectId, title, savedTaskMsg) }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun QuickAddActionGrid(actions: List<QuickAction>, onActionClick: (QuickAction) -> Unit) {
    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs),
        verticalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs),
        maxItemsInEachRow = 2
    ) {
        actions.forEach { action ->
            val accent = action.type?.let { FarmTheme.projectAccent(it) }
            FarmCard(
                onClick = { onActionClick(action) },
                containerColor = accent?.accentSoft ?: FarmTheme.colors.surfaceAlt,
                borderColor = accent?.accent?.copy(alpha = 0.35f) ?: FarmTheme.colors.line,
                modifier = Modifier.weight(1f)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs)
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(FarmTheme.colors.surface),
                        contentAlignment = Alignment.Center
                    ) {
                        if (action.type != null) {
                            ProjectGlyph(type = action.type, size = 18.dp)
                        } else {
                            val icon = when (action.id) {
                                "add_income" -> Icons.Rounded.Payments
                                "add_task" -> Icons.Rounded.CheckCircleOutline
                                else -> Icons.Rounded.AddCard
                            }
                            Icon(
                                icon,
                                contentDescription = null,
                                tint = FarmTheme.colors.brand,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    Text(
                        text = stringResource(action.labelRes),
                        style = FarmTheme.typography.label,
                        color = FarmTheme.colors.ink
                    )
                }
            }
        }
    }
}

@Composable
private fun QuickLedgerForm(
    state: QuickAddUiState,
    kind: LedgerKind,
    onBack: () -> Unit,
    onSave: (String, String, String, String) -> Unit
) {
    var selectedProjectId by remember(state.activeProject, state.projects) {
        mutableStateOf(state.activeProject?.id ?: state.projects.firstOrNull()?.id.orEmpty())
    }
    var category by remember(kind) { mutableStateOf(if (kind == LedgerKind.INCOME) "Sale" else "Feed") }
    var amount by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }

    Column(verticalArrangement = Arrangement.spacedBy(FarmTheme.spacing.sm)) {
        if (state.projects.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs)
            ) {
                state.projects.forEach { proj ->
                    FilterChip(
                        selected = proj.id == selectedProjectId,
                        onClick = { selectedProjectId = proj.id },
                        label = { Text(proj.name) },
                        border = BorderStroke(FarmTheme.spacing.hairline, FarmTheme.colors.line)
                    )
                }
            }
        }

        OutlinedTextField(
            value = amount,
            onValueChange = { raw -> amount = raw.filter { it.isDigit() || it == '.' } },
            label = { Text(stringResource(R.string.qa_amount_label)) },
            suffix = { Text(state.currencyCode) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        OutlinedTextField(
            value = category,
            onValueChange = { category = it },
            label = { Text(stringResource(R.string.qa_category_label)) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        OutlinedTextField(
            value = note,
            onValueChange = { note = it },
            label = { Text(stringResource(R.string.qa_note_label)) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = FarmTheme.spacing.xs),
            horizontalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs)
        ) {
            SecondaryButton(
                text = stringResource(R.string.action_back),
                onClick = onBack,
                modifier = Modifier.weight(1f)
            )
            PrimaryButton(
                text = stringResource(R.string.qa_save),
                enabled = selectedProjectId.isNotBlank() && (amount.toDoubleOrNull() ?: 0.0) > 0.0,
                onClick = { onSave(selectedProjectId, category, amount, note) },
                modifier = Modifier.weight(1.6f)
            )
        }
    }
}

@Composable
private fun QuickTaskForm(state: QuickAddUiState, onBack: () -> Unit, onSave: (String?, String) -> Unit) {
    var selectedProjectId by remember(state.activeProject, state.projects) {
        mutableStateOf(state.activeProject?.id ?: state.projects.firstOrNull()?.id)
    }
    var title by remember { mutableStateOf("") }

    Column(verticalArrangement = Arrangement.spacedBy(FarmTheme.spacing.sm)) {
        OutlinedTextField(
            value = title,
            onValueChange = { title = it },
            label = { Text(stringResource(R.string.qa_add_task)) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(4.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs)
        ) {
            SecondaryButton(
                text = stringResource(R.string.action_back),
                onClick = onBack,
                modifier = Modifier.weight(1f)
            )
            PrimaryButton(
                text = stringResource(R.string.qa_save),
                enabled = title.isNotBlank(),
                onClick = { onSave(selectedProjectId, title) },
                modifier = Modifier.weight(1.6f)
            )
        }
    }
}
