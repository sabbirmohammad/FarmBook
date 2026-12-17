package com.farmbook.app.feature.projects

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ViewList
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.farmbook.app.R
import com.farmbook.app.core.common.money.MoneyFormatter
import com.farmbook.app.core.designsystem.component.CollapsingAccentTopBar
import com.farmbook.app.core.designsystem.component.EmptyState
import com.farmbook.app.core.designsystem.component.FarmBottomSheet
import com.farmbook.app.core.designsystem.component.PrimaryButton
import com.farmbook.app.core.designsystem.component.ProjectCard
import com.farmbook.app.core.designsystem.component.SecondaryButton
import com.farmbook.app.core.designsystem.theme.FarmTheme
import com.farmbook.app.core.designsystem.theme.ProjectModuleType

@Composable
fun ProjectsRoute(
    onProjectClick: (String) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: ProjectsViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    ProjectsScreen(
        state = state,
        onQueryChange = viewModel::updateQuery,
        onToggleLayout = viewModel::toggleLayout,
        onProjectClick = onProjectClick,
        onCreateProject = { name, type, budget ->
            viewModel.createProject(name, type, budget, state.currencyCode)
        },
        modifier = modifier
    )
}

@Composable
fun ProjectsScreen(
    state: ProjectsUiState,
    onQueryChange: (String) -> Unit,
    onToggleLayout: () -> Unit,
    onProjectClick: (String) -> Unit,
    onCreateProject: (String, ProjectModuleType, String) -> Unit,
    modifier: Modifier = Modifier
) {
    var showCreateSheet by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(FarmTheme.colors.bg)
    ) {
        CollapsingAccentTopBar(
            title = stringResource(R.string.projects_title),
            actions = {
                IconButton(
                    onClick = onToggleLayout,
                    modifier = Modifier.sizeIn(
                        minWidth = FarmTheme.spacing.minTouchTarget,
                        minHeight = FarmTheme.spacing.minTouchTarget
                    )
                ) {
                    Icon(
                        imageVector = if (state.isGrid) Icons.AutoMirrored.Rounded.ViewList else Icons.Rounded.GridView,
                        contentDescription = stringResource(R.string.projects_toggle_view),
                        tint = FarmTheme.colors.ink
                    )
                }
            },
            expandedContent = {
                OutlinedTextField(
                    value = state.query,
                    onValueChange = onQueryChange,
                    placeholder = { Text(stringResource(R.string.projects_search_hint)) },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    singleLine = true,
                    shape = FarmTheme.shapes.input,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        )

        if (state.isLoading) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = FarmTheme.colors.brand)
            }
        } else if (state.items.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                EmptyState(
                    title = stringResource(R.string.projects_empty_title),
                    message = stringResource(R.string.projects_empty_message),
                    ctaText = stringResource(R.string.projects_new),
                    onCtaClick = { showCreateSheet = true }
                )
            }
        } else {
            Column(modifier = Modifier.fillMaxSize()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(
                            horizontal = FarmTheme.spacing.screenPadding,
                            vertical = FarmTheme.spacing.xs
                        )
                ) {
                    SecondaryButton(
                        text = stringResource(R.string.projects_new),
                        onClick = { showCreateSheet = true },
                        leadingIcon = Icons.Rounded.Add,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                if (state.isGrid) {
                    LazyVerticalGrid(
                        columns = GridCells.Adaptive(minSize = 240.dp),
                        contentPadding = PaddingValues(
                            start = FarmTheme.spacing.screenPadding,
                            end = FarmTheme.spacing.screenPadding,
                            bottom = 96.dp
                        ),
                        horizontalArrangement = Arrangement.spacedBy(FarmTheme.spacing.sm),
                        verticalArrangement = Arrangement.spacedBy(FarmTheme.spacing.sm),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(state.items, key = { it.project.id }) { item ->
                            ProjectItemCard(
                                item = item,
                                currencyCode = state.currencyCode,
                                onClick = { onProjectClick(item.project.id) }
                            )
                        }
                    }
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(
                            start = FarmTheme.spacing.screenPadding,
                            end = FarmTheme.spacing.screenPadding,
                            bottom = 96.dp
                        ),
                        verticalArrangement = Arrangement.spacedBy(FarmTheme.spacing.sm),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(state.items, key = { it.project.id }) { item ->
                            ProjectItemCard(
                                item = item,
                                currencyCode = state.currencyCode,
                                onClick = { onProjectClick(item.project.id) }
                            )
                        }
                    }
                }
            }
        }
    }

    if (showCreateSheet) {
        NewProjectBottomSheet(
            currencyCode = state.currencyCode,
            onDismiss = { showCreateSheet = false },
            onCreate = { name, type, budget ->
                onCreateProject(name, type, budget)
                showCreateSheet = false
            }
        )
    }
}

@Composable
private fun ProjectItemCard(item: ProjectCardItem, currencyCode: String, onClick: () -> Unit) {
    ProjectCard(
        name = item.project.name,
        type = item.project.type,
        kpiLabel = stringResource(R.string.today_net_profit_label),
        kpiValue = MoneyFormatter.format(item.monthNetMinor, currencyCode),
        sparklinePoints = item.sparklinePoints,
        deltaText = null,
        deltaDirection = item.deltaDirection,
        isActive = item.project.status.name == "ACTIVE",
        onClick = onClick,
        modifier = Modifier.fillMaxWidth()
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun NewProjectBottomSheet(
    currencyCode: String,
    onDismiss: () -> Unit,
    onCreate: (String, ProjectModuleType, String) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var selectedType by remember { mutableStateOf(ProjectModuleType.COW) }
    var budgetText by remember { mutableStateOf("") }
    var showError by remember { mutableStateOf(false) }

    FarmBottomSheet(
        title = stringResource(R.string.projects_new),
        onDismissRequest = onDismiss
    ) {
        OutlinedTextField(
            value = name,
            onValueChange = {
                name = it
                showError = false
            },
            label = { Text(stringResource(R.string.project_name_label)) },
            isError = showError,
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        if (showError) {
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = stringResource(R.string.validation_required_field),
                style = FarmTheme.typography.caption,
                color = FarmTheme.colors.loss
            )
        }
        Spacer(modifier = Modifier.height(FarmTheme.spacing.sm))
        Text(
            text = stringResource(R.string.project_type_label),
            style = FarmTheme.typography.label,
            color = FarmTheme.colors.inkMuted
        )
        Spacer(modifier = Modifier.height(FarmTheme.spacing.xs))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs)) {
            ProjectModuleType.entries.forEach { type ->
                val label = when (type) {
                    ProjectModuleType.COW -> stringResource(R.string.onboarding_cow_title)
                    ProjectModuleType.POULTRY -> stringResource(R.string.onboarding_poultry_title)
                    ProjectModuleType.FISH -> stringResource(R.string.onboarding_fish_title)
                    ProjectModuleType.CROP -> stringResource(R.string.onboarding_crop_title)
                }
                val accent = FarmTheme.projectAccent(type)
                FilterChip(
                    selected = selectedType == type,
                    onClick = { selectedType = type },
                    label = { Text(label) },
                    border = BorderStroke(FarmTheme.spacing.hairline, FarmTheme.colors.line),
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = accent.accent,
                        selectedLabelColor = accent.onAccent
                    )
                )
            }
        }
        Spacer(modifier = Modifier.height(FarmTheme.spacing.sm))
        OutlinedTextField(
            value = budgetText,
            onValueChange = { raw -> budgetText = raw.filter { it.isDigit() || it == '.' } },
            label = { Text(stringResource(R.string.project_budget_label)) },
            suffix = { Text(currencyCode) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(modifier = Modifier.height(FarmTheme.spacing.md))
        PrimaryButton(
            text = stringResource(R.string.project_create_cta),
            onClick = {
                if (name.isBlank()) {
                    showError = true
                } else {
                    onCreate(name, selectedType, budgetText)
                }
            },
            modifier = Modifier.fillMaxWidth()
        )
    }
}
