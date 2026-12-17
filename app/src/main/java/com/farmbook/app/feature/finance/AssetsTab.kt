package com.farmbook.app.feature.finance

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material3.FilterChip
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
import com.farmbook.app.R
import com.farmbook.app.core.common.money.MoneyFormatter
import com.farmbook.app.core.designsystem.component.EmptyState
import com.farmbook.app.core.designsystem.component.FarmBottomSheet
import com.farmbook.app.core.designsystem.component.FarmCard
import com.farmbook.app.core.designsystem.component.KpiTile
import com.farmbook.app.core.designsystem.component.PrimaryButton
import com.farmbook.app.core.designsystem.component.SecondaryButton
import com.farmbook.app.core.designsystem.theme.FarmTheme

@Composable
fun AssetsTabContent(
    state: MoneyUiState,
    onAddAsset: (String, String, String, String, String, String) -> Unit,
    onDeleteAsset: (String) -> Unit
) {
    var showSheet by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = FarmTheme.spacing.screenPadding,
            end = FarmTheme.spacing.screenPadding,
            top = FarmTheme.spacing.sm,
            bottom = 96.dp
        ),
        verticalArrangement = Arrangement.spacedBy(FarmTheme.spacing.sm)
    ) {
        item(key = "summary") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs)
            ) {
                KpiTile(
                    label = stringResource(R.string.assets_total_invested),
                    value = MoneyFormatter.format(state.totalInvestedMinor, state.currencyCode),
                    modifier = Modifier.weight(1f)
                )
                KpiTile(
                    label = stringResource(R.string.assets_book_value),
                    value = MoneyFormatter.format(state.totalBookValueMinor, state.currencyCode),
                    modifier = Modifier.weight(1f)
                )
            }
        }

        item(key = "add_btn") {
            SecondaryButton(
                text = stringResource(R.string.assets_add),
                onClick = { showSheet = true },
                leadingIcon = Icons.Rounded.Add,
                modifier = Modifier.fillMaxWidth()
            )
        }

        if (state.assets.isEmpty()) {
            item(key = "empty") {
                Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    EmptyState(
                        title = stringResource(R.string.assets_empty_title),
                        message = stringResource(R.string.assets_empty_message),
                        ctaText = stringResource(R.string.assets_add),
                        onCtaClick = { showSheet = true }
                    )
                }
            }
        } else {
            items(state.assets, key = { it.asset.id }) { row ->
                FarmCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                row.asset.name,
                                style = FarmTheme.typography.sectionTitle,
                                color = FarmTheme.colors.ink
                            )
                            Text(
                                "${row.asset.assetClass} · ${row.asset.lifeMonths} mo",
                                style = FarmTheme.typography.caption,
                                color = FarmTheme.colors.inkMuted
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                "${stringResource(
                                    R.string.assets_monthly_dep
                                )}: ${MoneyFormatter.format(row.monthlyDepMinor, state.currencyCode)}/mo · " +
                                    "${stringResource(
                                        R.string.assets_book_value
                                    )}: ${MoneyFormatter.format(row.bookValueMinor, state.currencyCode)}",
                                style = FarmTheme.typography.numericLabel,
                                color = FarmTheme.colors.inkMuted
                            )
                        }
                        IconButton(
                            onClick = { onDeleteAsset(row.asset.id) },
                            modifier = Modifier.sizeIn(
                                minWidth = FarmTheme.spacing.minTouchTarget,
                                minHeight = FarmTheme.spacing.minTouchTarget
                            )
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteOutline,
                                contentDescription = stringResource(R.string.money_delete_entry),
                                tint = FarmTheme.colors.inkMuted
                            )
                        }
                    }
                }
            }
        }
    }

    if (showSheet) {
        AddAssetBottomSheet(
            state = state,
            onDismiss = { showSheet = false },
            onSave = { projectId, name, cost, salvage, life, cls ->
                onAddAsset(projectId, name, cost, salvage, life, cls)
                showSheet = false
            }
        )
    }
}

@Composable
private fun AddAssetBottomSheet(
    state: MoneyUiState,
    onDismiss: () -> Unit,
    onSave: (String, String, String, String, String, String) -> Unit
) {
    var projectId by remember(state.projects) {
        mutableStateOf(state.selectedProjectId ?: state.projects.firstOrNull()?.id.orEmpty())
    }
    var name by remember { mutableStateOf("") }
    var cost by remember { mutableStateOf("") }
    var salvage by remember { mutableStateOf("0") }
    var lifeMonths by remember { mutableStateOf("60") }
    var assetClass by remember { mutableStateOf("Equipment") }

    FarmBottomSheet(title = stringResource(R.string.assets_add), onDismissRequest = onDismiss) {
        Column(verticalArrangement = Arrangement.spacedBy(FarmTheme.spacing.sm)) {
            if (state.projects.isNotEmpty()) {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs)
                ) {
                    state.projects.forEach { proj ->
                        FilterChip(
                            selected = projectId == proj.id,
                            onClick = { projectId = proj.id },
                            label = { Text(proj.name) },
                            border = BorderStroke(FarmTheme.spacing.hairline, FarmTheme.colors.line)
                        )
                    }
                }
            }
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text(stringResource(R.string.assets_name_label)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = cost,
                onValueChange = { raw -> cost = raw.filter { it.isDigit() || it == '.' } },
                label = { Text(stringResource(R.string.assets_cost_label)) },
                suffix = { Text(state.currencyCode) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Row(horizontalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs)) {
                OutlinedTextField(
                    value = salvage,
                    onValueChange = { raw -> salvage = raw.filter { it.isDigit() || it == '.' } },
                    label = { Text(stringResource(R.string.assets_salvage_label)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = lifeMonths,
                    onValueChange = { raw -> lifeMonths = raw.filter { it.isDigit() } },
                    label = { Text(stringResource(R.string.assets_life_label)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }
            OutlinedTextField(
                value = assetClass,
                onValueChange = { assetClass = it },
                label = { Text(stringResource(R.string.assets_class_label)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            PrimaryButton(
                text = stringResource(R.string.qa_save),
                enabled = projectId.isNotBlank() && name.isNotBlank() && (cost.toDoubleOrNull() ?: 0.0) > 0.0,
                onClick = { onSave(projectId, name, cost, salvage, lifeMonths, assetClass) },
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}
