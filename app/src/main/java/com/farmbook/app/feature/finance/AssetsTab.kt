package com.farmbook.app.feature.finance

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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
import com.farmbook.app.core.common.format.AppFormatter
import com.farmbook.app.core.common.format.FormatConfig
import com.farmbook.app.core.common.format.filterDecimalInput
import com.farmbook.app.core.common.format.filterIntInput
import com.farmbook.app.core.designsystem.component.EmptyState
import com.farmbook.app.core.designsystem.component.FarmCard
import com.farmbook.app.core.designsystem.component.FarmSheet
import com.farmbook.app.core.designsystem.component.FarmSheetDetent
import com.farmbook.app.core.designsystem.component.FarmSnackbarTone
import com.farmbook.app.core.designsystem.component.KpiTile
import com.farmbook.app.core.designsystem.component.LocalFarmSnackbar
import com.farmbook.app.core.designsystem.component.SecondaryButton
import com.farmbook.app.core.designsystem.theme.FarmTheme

@Composable
fun AssetsTabContent(
    state: MoneyUiState,
    onAddAsset: (String, String, String, String, String, String) -> Unit,
    onDeleteAsset: (String) -> Unit
) {
    val cfg = FarmTheme.formatConfig
    val snackbar = LocalFarmSnackbar.current
    val savedMsg = stringResource(R.string.assets_saved_msg)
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
                    value = AppFormatter.formatMoney(state.totalInvestedMinor, cfg),
                    modifier = Modifier.weight(1f)
                )
                KpiTile(
                    label = stringResource(R.string.assets_book_value),
                    value = AppFormatter.formatMoney(state.totalBookValueMinor, cfg),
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
                        androidx.compose.foundation.layout.Column(modifier = Modifier.weight(1f)) {
                            Text(
                                row.asset.name,
                                style = FarmTheme.typography.sectionTitle,
                                color = FarmTheme.colors.ink
                            )
                            Text(
                                "${row.asset.assetClass} · ${
                                    stringResource(
                                        R.string.assets_months_short,
                                        AppFormatter.formatNumber(row.asset.lifeMonths, 0, cfg)
                                    )
                                }",
                                style = FarmTheme.typography.caption,
                                color = FarmTheme.colors.inkMuted
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                "${stringResource(R.string.assets_monthly_dep)}: ${
                                    stringResource(
                                        R.string.assets_monthly_dep_rate,
                                        AppFormatter.formatMoney(row.monthlyDepMinor, cfg)
                                    )
                                } · ${stringResource(R.string.assets_book_value)}: ${
                                    AppFormatter.formatMoney(row.bookValueMinor, cfg)
                                }",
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
            cfg = cfg,
            onDismiss = { showSheet = false },
            onSave = { projectId, name, cost, salvage, life, cls ->
                onAddAsset(projectId, name, cost, salvage, life, cls)
                showSheet = false
                snackbar?.show(savedMsg, FarmSnackbarTone.SUCCESS)
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AddAssetBottomSheet(
    state: MoneyUiState,
    cfg: FormatConfig,
    onDismiss: () -> Unit,
    onSave: (String, String, String, String, String, String) -> Unit
) {
    val defaultClass = stringResource(R.string.assets_default_class_equipment)
    val initialSalvage = remember(cfg) { AppFormatter.formatNumber(0, 0, cfg) }
    val initialLife = remember(cfg) { AppFormatter.formatNumber(60, 0, cfg) }

    var projectId by remember(state.projects) {
        mutableStateOf(state.selectedProjectId ?: state.projects.firstOrNull()?.id.orEmpty())
    }
    var name by remember { mutableStateOf("") }
    var cost by remember { mutableStateOf("") }
    var salvage by remember(initialSalvage) { mutableStateOf(initialSalvage) }
    var lifeMonths by remember(initialLife) { mutableStateOf(initialLife) }
    var assetClass by remember(defaultClass) { mutableStateOf(defaultClass) }

    val parsedCost = AppFormatter.parseMoneyToPoisha(cost, cfg)?.first
    val isDirty = name.isNotBlank() || cost.isNotBlank() || salvage != initialSalvage || lifeMonths != initialLife

    FarmSheet(
        title = stringResource(R.string.assets_add),
        detent = FarmSheetDetent.EXPANDED,
        isDirty = isDirty,
        primaryLabel = stringResource(R.string.qa_save),
        primaryEnabled = projectId.isNotBlank() && name.isNotBlank() && parsedCost != null && parsedCost.isPositive,
        onPrimaryClick = { onSave(projectId, name, cost, salvage, lifeMonths, assetClass) },
        secondaryLabel = stringResource(R.string.action_cancel),
        onSecondaryClick = onDismiss,
        onDismissRequest = onDismiss
    ) {
        if (state.projects.isNotEmpty()) {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs)) {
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
            onValueChange = { raw -> cost = filterDecimalInput(raw) },
            label = { Text(stringResource(R.string.assets_cost_label)) },
            suffix = { Text(cfg.displayCurrency.symbol) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        Row(horizontalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs)) {
            OutlinedTextField(
                value = salvage,
                onValueChange = { raw -> salvage = filterDecimalInput(raw) },
                label = { Text(stringResource(R.string.assets_salvage_label)) },
                suffix = { Text(cfg.displayCurrency.symbol) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
            OutlinedTextField(
                value = lifeMonths,
                onValueChange = { raw -> lifeMonths = filterIntInput(raw) },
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
    }
}
