package com.farmbook.app.feature.inventory

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.rememberScrollState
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
import com.farmbook.app.core.designsystem.component.EmptyState
import com.farmbook.app.core.designsystem.component.FarmBottomSheet
import com.farmbook.app.core.designsystem.component.FarmCard
import com.farmbook.app.core.designsystem.component.PrimaryButton
import com.farmbook.app.core.designsystem.component.SecondaryButton
import com.farmbook.app.core.designsystem.theme.FarmTheme
import com.farmbook.app.domain.model.InventoryBalance
import com.farmbook.app.domain.model.InventoryCategory
import com.farmbook.app.domain.model.InventoryItem
import com.farmbook.app.domain.model.StockReason
import java.util.Locale

@Composable
fun InventoryTabRoute(viewModel: InventoryViewModel = hiltViewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    InventoryTabContent(
        state = state,
        onAddItem = viewModel::addItem,
        onRecordMovement = { item, projectId, qty, unitCost, reason ->
            viewModel.recordMovement(item, projectId, qty, unitCost, reason, state.currencyCode)
        }
    )
}

@Composable
fun InventoryTabContent(
    state: InventoryUiState,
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
                    onAddStock = { movementTarget = bal.item to StockReason.PURCHASE },
                    onUseStock = { movementTarget = bal.item to StockReason.USAGE }
                )
            }
        }
    }

    if (showAddItem) {
        AddInventoryItemSheet(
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
            state = state,
            onDismiss = { movementTarget = null },
            onSave = { projId, qty, cost ->
                onRecordMovement(item, projId, qty, cost, reason)
                movementTarget = null
            }
        )
    }
}

@Composable
private fun InventoryItemCard(balance: InventoryBalance, onAddStock: () -> Unit, onUseStock: () -> Unit) {
    val item = balance.item
    val targetScale = (item.minStock * 2.0).coerceAtLeast(balance.onHandQty).coerceAtLeast(1.0)
    val fillRatio = (balance.onHandQty / targetScale).toFloat().coerceIn(0.03f, 1f)

    FarmCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(item.name, style = FarmTheme.typography.sectionTitle, color = FarmTheme.colors.ink)
                Text(
                    stringResource(
                        R.string.inv_on_hand,
                        String.format(Locale.US, "%.1f", balance.onHandQty),
                        item.unit
                    ),
                    style = FarmTheme.typography.numericLabel,
                    color = FarmTheme.colors.inkMuted
                )
            }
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
private fun AddInventoryItemSheet(onDismiss: () -> Unit, onSave: (String, InventoryCategory, String, String) -> Unit) {
    var name by remember { mutableStateOf("") }
    var category by remember { mutableStateOf(InventoryCategory.FEED) }
    var unit by remember { mutableStateOf("kg") }
    var minStock by remember { mutableStateOf("50") }

    FarmBottomSheet(title = stringResource(R.string.inv_add_item), onDismissRequest = onDismiss) {
        Column(verticalArrangement = Arrangement.spacedBy(FarmTheme.spacing.sm)) {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text(stringResource(R.string.inv_item_name)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            FlowRow(horizontalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs)) {
                InventoryCategory.entries.forEach { cat ->
                    FilterChip(
                        selected = category == cat,
                        onClick = { category = cat },
                        label = { Text(cat.name.lowercase().replaceFirstChar { it.uppercase() }) }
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
                    onValueChange = { raw -> minStock = raw.filter { it.isDigit() || it == '.' } },
                    label = { Text(stringResource(R.string.inv_min_stock)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }
            PrimaryButton(
                text = stringResource(R.string.qa_save),
                enabled = name.isNotBlank() && unit.isNotBlank(),
                onClick = { onSave(name, category, unit, minStock) },
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun StockMovementSheet(
    item: InventoryItem,
    reason: StockReason,
    state: InventoryUiState,
    onDismiss: () -> Unit,
    onSave: (String?, String, String) -> Unit
) {
    var projectId by remember(state.projects) { mutableStateOf(state.projects.firstOrNull()?.id) }
    var qty by remember { mutableStateOf("") }
    var unitCost by remember { mutableStateOf("") }
    val titleRes = if (reason == StockReason.PURCHASE) R.string.inv_add_stock else R.string.inv_use_stock

    FarmBottomSheet(title = "${stringResource(titleRes)} · ${item.name}", onDismissRequest = onDismiss) {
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
                            label = { Text(proj.name) }
                        )
                    }
                }
            }
            OutlinedTextField(
                value = qty,
                onValueChange = { raw -> qty = raw.filter { it.isDigit() || it == '.' } },
                label = { Text(stringResource(R.string.money_qty_label)) },
                suffix = { Text(item.unit) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            if (reason == StockReason.PURCHASE) {
                OutlinedTextField(
                    value = unitCost,
                    onValueChange = { raw -> unitCost = raw.filter { it.isDigit() || it == '.' } },
                    label = { Text(stringResource(R.string.money_rate_label)) },
                    suffix = { Text(state.currencyCode) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
            PrimaryButton(
                text = stringResource(R.string.qa_save),
                enabled = (qty.toDoubleOrNull() ?: 0.0) > 0.0,
                onClick = { onSave(projectId, qty, unitCost) },
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}
