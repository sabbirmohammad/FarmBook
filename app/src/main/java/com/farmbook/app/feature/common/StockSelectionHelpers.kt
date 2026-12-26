package com.farmbook.app.feature.common

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.farmbook.app.R
import com.farmbook.app.core.common.format.AppFormatter
import com.farmbook.app.core.designsystem.theme.FarmTheme
import com.farmbook.app.domain.formulas.InventoryValuationFormulas
import com.farmbook.app.domain.model.InventoryBalance

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun StockSourceChipRow(
    stockItems: List<InventoryBalance>,
    selectedItemId: String?,
    onToggleItem: (InventoryBalance) -> Unit
) {
    if (stockItems.isEmpty()) return
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs),
        verticalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs)
    ) {
        stockItems.forEach { bal ->
            FilterChip(
                selected = selectedItemId == bal.item.id,
                onClick = { onToggleItem(bal) },
                label = { Text(bal.item.name) }
            )
        }
    }
}

@Composable
fun EstimatedStockCostText(selectedBalance: InventoryBalance?, qty: Double?) {
    val balance = selectedBalance ?: return
    val validQty = qty?.takeIf { it > 0.0 } ?: return
    if (balance.avgUnitCostMinor <= 0L) return
    val cfg = FarmTheme.formatConfig
    val estMinor = InventoryValuationFormulas.computeUsageCostMinor(validQty, balance.avgUnitCostMinor)
    Text(
        text = stringResource(R.string.stock_usage_est_cost_fmt, AppFormatter.formatMoney(estMinor, cfg)),
        style = FarmTheme.typography.numericLabel,
        color = FarmTheme.colors.brand
    )
}
