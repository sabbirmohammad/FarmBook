package com.farmbook.app.feature.inventory

import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.FilterChip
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.farmbook.app.R
import com.farmbook.app.core.common.format.AppFormatter
import com.farmbook.app.core.common.format.FormatConfig
import com.farmbook.app.core.common.format.filterDecimalInput
import com.farmbook.app.core.designsystem.component.EmptyState
import com.farmbook.app.core.designsystem.component.FarmCard
import com.farmbook.app.core.designsystem.component.FarmSheet
import com.farmbook.app.core.designsystem.component.FarmSheetDetent
import com.farmbook.app.core.designsystem.component.FarmSnackbarTone
import com.farmbook.app.core.designsystem.component.LocalFarmSnackbar
import com.farmbook.app.core.designsystem.component.SecondaryButton
import com.farmbook.app.core.designsystem.theme.FarmTheme
import com.farmbook.app.domain.model.InventoryBalance
import com.farmbook.app.domain.model.InventoryCategory
import com.farmbook.app.domain.model.InventoryItem
import com.farmbook.app.domain.model.Project
import com.farmbook.app.domain.model.StockReason
import com.farmbook.app.feature.common.labelRes

@Composable
fun InventoryTabRoute(viewModel: InventoryViewModel = hiltViewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val cfg = FarmTheme.formatConfig
    val snackbar = LocalFarmSnackbar.current
    val savedMsg = stringResource(R.string.inv_saved_msg)

    InventoryTabContent(
        state = state,
        cfg = cfg,
        onAddItem = viewModel::addItem,
        onRecordMovement = { item, projectId, qty, unitCost, reason ->
            viewModel.recordMovement(item, projectId, qty, unitCost, reason, cfg)
            snackbar?.show(savedMsg, FarmSnackbarTone.SUCCESS)
        }
    )
}

@Composable
fun InventoryTabContent(
    state: InventoryUiState,
    cfg: FormatConfig = FarmTheme.formatConfig,
    onAddItem: (String, InventoryCategory, String, String) -> Unit,
    onRecordMovement: (InventoryItem, String?, String, String, StockReason) -> Unit
) {
    var showAddItem by remember { mutableStateOf(false) }
    var movementTarget by remember { mutableStateOf<Pair<InventoryItem, StockReason>?>(null) }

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
        item(key = "add_item_btn") {
            SecondaryButton(
                text = stringResource(R.string.inv_add_item),
                onClick = { showAddItem = true },
                leadingIcon = Icons.Rounded.Add,
                modifier = Modifier.fillMaxWidth()
            )
        }

        if (state.balances.isEmpty()) {
            item(key = "empty") {
                Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    EmptyState(
                        title = stringResource(R.string.inv_empty_title),
                        message = stringResource(R.string.inv_empty_message),
                        ctaText = stringResource(R.string.inv_add_item),
                        onCtaClick = { showAddItem = true }
                    )
                }
            }
        } else {
            items(state.balances, key = { it.item.id }) { bal ->
                InventoryItemCard(
                    balance = bal,
                    cfg = cfg,
                    onAddStock = { movementTarget = bal.item to StockReason.PURCHASE },
                    onUseStock = { movementTarget = bal.item to StockReason.USAGE }
                )
            }
        }
    }

    if (showAddItem) {
        AddInventoryItemSheet(
            cfg = cfg,
            onDismiss = { showAddItem = false },
            onSave = { name, cat, unit, min ->
                onAddItem(name, cat, unit, min)
                showAddItem = false
            }
        )
    }

    movementTarget?.let { (item, reason) ->
        StockMovementSheet(
            item = item,
            reason = reason,
            projects = state.projects,
            cfg = cfg,
            onDismiss = { movementTarget = null },
            onSave = { projId, qty, cost ->
                onRecordMovement(item, projId, qty, cost, reason)
                movementTarget = null
            }
        )
    }
}

@Composable
fun InventoryItemCard(balance: InventoryBalance, cfg: FormatConfig, onAddStock: () -> Unit, onUseStock: () -> Unit) {
    val item = balance.item
    val targetScale = (item.minStock * 2.0).coerceAtLeast(balance.onHandQty).coerceAtLeast(1.0)
    val fillRatio = (balance.onHandQty / targetScale).toFloat().coerceIn(0.03f, 1f)

    FarmCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            androidx.compose.foundation.layout.Column(modifier = Modifier.weight(1f)) {
                Text(item.name, style = FarmTheme.typography.sectionTitle, color = FarmTheme.colors.ink)
                Text(
                    stringResource(
                        R.string.inv_on_hand,
                        AppFormatter.formatNumber(balance.onHandQty, 1, cfg, trimTrailingZeros = true),
                        item.unit
                    ),
                    style = FarmTheme.typography.numericLabel,
                    color = FarmTheme.colors.inkMuted
                )
                if (balance.avgUnitCostMinor > 0L) {
                    Text(
                        text = stringResource(
                            R.string.stock_avg_cost_value_fmt,
                            AppFormatter.formatMoney(balance.avgUnitCostMinor, cfg),
                            item.unit,
                            AppFormatter.formatMoney(balance.stockValueMinor, cfg)
                        ),
                        style = FarmTheme.typography.caption,
                        color = FarmTheme.colors.brand
                    )
                }
            }
            androidx.compose.foundation.layout.Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                if (balance.isLowStock) {
                    Box(
                        modifier = Modifier
                            .clip(FarmTheme.shapes.chip)
                            .background(FarmTheme.colors.warnSoft)
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.inv_low_stock_badge),
                            style = FarmTheme.typography.caption,
                            color = FarmTheme.colors.warn
                        )
                    }
                }
                balance.estimatedDaysLeft?.takeIf { balance.onHandQty > 0.0 }?.let { days ->
                    Box(
                        modifier = Modifier
                            .clip(FarmTheme.shapes.chip)
                            .background(FarmTheme.colors.surfaceAlt)
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = stringResource(
                                R.string.stock_days_left_fmt,
                                AppFormatter.formatNumber(days, 0, cfg)
                            ),
                            style = FarmTheme.typography.caption,
                            color = FarmTheme.colors.inkMuted
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(FarmTheme.spacing.xs))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(FarmTheme.colors.surfaceAlt)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(fillRatio)
                    .height(8.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(if (balance.isLowStock) FarmTheme.colors.warn else FarmTheme.colors.brand)
            )
        }

        Spacer(modifier = Modifier.height(FarmTheme.spacing.sm))
        Row(horizontalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs)) {
            SecondaryButton(
                text = stringResource(R.string.inv_add_stock),
                onClick = onAddStock,
                modifier = Modifier.weight(1f)
            )
            SecondaryButton(
                text = stringResource(R.string.inv_use_stock),
                onClick = onUseStock,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AddInventoryItemSheet(
    cfg: FormatConfig,
    onDismiss: () -> Unit,
    onSave: (String, InventoryCategory, String, String) -> Unit,
    allowedCategories: List<InventoryCategory> = InventoryCategory.entries
) {
    val defaultUnit = stringResource(R.string.unit_weight_kg)
    val defaultMinStock = remember(cfg) { AppFormatter.formatNumber(50, 0, cfg) }

    var name by remember { mutableStateOf("") }
    var category by remember(allowedCategories) {
        mutableStateOf(allowedCategories.firstOrNull() ?: InventoryCategory.FEED)
    }
    var unit by remember(defaultUnit) { mutableStateOf(defaultUnit) }
    var minStock by remember(defaultMinStock) { mutableStateOf(defaultMinStock) }

    FarmSheet(
        title = stringResource(R.string.inv_add_item),
        detent = FarmSheetDetent.HALF,
        isDirty = name.isNotBlank() || unit != defaultUnit || minStock != defaultMinStock,
        primaryLabel = stringResource(R.string.qa_save),
        primaryEnabled = name.isNotBlank() && unit.isNotBlank(),
        onPrimaryClick = { onSave(name, category, unit, minStock) },
        secondaryLabel = stringResource(R.string.action_cancel),
        onSecondaryClick = onDismiss,
        onDismissRequest = onDismiss
    ) {
        OutlinedTextField(
            value = name,
            onValueChange = { name = it },
            label = { Text(stringResource(R.string.inv_item_name)) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        FlowRow(horizontalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs)) {
            allowedCategories.forEach { cat ->
                FilterChip(
                    selected = category == cat,
                    onClick = { category = cat },
                    label = { Text(stringResource(cat.labelRes())) }
                )
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs)) {
            OutlinedTextField(
                value = unit,
                onValueChange = { unit = it },
                label = { Text(stringResource(R.string.inv_unit_name)) },
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
            OutlinedTextField(
                value = minStock,
                onValueChange = { raw -> minStock = filterDecimalInput(raw) },
                label = { Text(stringResource(R.string.inv_min_stock)) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun StockMovementSheet(
    item: InventoryItem,
    reason: StockReason,
    projects: List<Project>,
    cfg: FormatConfig,
    onDismiss: () -> Unit,
    onSave: (String?, String, String) -> Unit,
    lockedProjectId: String? = null
) {
    var projectId by remember(projects, lockedProjectId) {
        mutableStateOf(lockedProjectId ?: projects.firstOrNull()?.id)
    }
    var qty by remember { mutableStateOf("") }
    var unitCost by remember { mutableStateOf("") }
    val titleRes = if (reason == StockReason.PURCHASE) R.string.inv_add_stock else R.string.inv_use_stock
    val parsedQty = AppFormatter.parseNumber(qty)

    FarmSheet(
        title = "${stringResource(titleRes)} · ${item.name}",
        detent = FarmSheetDetent.HALF,
        isDirty = qty.isNotBlank() || unitCost.isNotBlank(),
        primaryLabel = stringResource(R.string.qa_save),
        primaryEnabled = parsedQty != null && parsedQty > 0.0,
        onPrimaryClick = { onSave(lockedProjectId ?: projectId, qty, unitCost) },
        secondaryLabel = stringResource(R.string.action_cancel),
        onSecondaryClick = onDismiss,
        onDismissRequest = onDismiss
    ) {
        if (lockedProjectId == null && projects.isNotEmpty()) {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs)) {
                projects.forEach { proj ->
                    FilterChip(
                        selected = projectId == proj.id,
                        onClick = { projectId = proj.id },
                        label = { Text(proj.name) }
                    )
                }
            }
        }
        OutlinedTextField(
            value = qty,
            onValueChange = { raw -> qty = filterDecimalInput(raw) },
            label = { Text(stringResource(R.string.money_qty_label)) },
            suffix = { Text(item.unit) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        if (reason == StockReason.PURCHASE) {
            OutlinedTextField(
                value = unitCost,
                onValueChange = { raw -> unitCost = filterDecimalInput(raw) },
                label = { Text(stringResource(R.string.money_rate_label)) },
                suffix = { Text(cfg.displayCurrency.symbol) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}
