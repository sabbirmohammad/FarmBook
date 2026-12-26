package com.farmbook.app.feature.projects

import android.content.Context
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.farmbook.app.R
import com.farmbook.app.core.common.format.AppFormatter
import com.farmbook.app.core.common.format.FormatConfig
import com.farmbook.app.core.designsystem.component.EmptyState
import com.farmbook.app.core.designsystem.component.KpiTile
import com.farmbook.app.core.designsystem.component.SecondaryButton
import com.farmbook.app.core.designsystem.theme.FarmTheme
import com.farmbook.app.core.designsystem.theme.ProjectModuleType
import com.farmbook.app.core.navigation.FarmBookRoute
import com.farmbook.app.domain.model.InventoryBalance
import com.farmbook.app.domain.model.InventoryCategory
import com.farmbook.app.domain.model.InventoryItem
import com.farmbook.app.domain.model.LedgerEntry
import com.farmbook.app.domain.model.LedgerKind
import com.farmbook.app.domain.model.Project
import com.farmbook.app.domain.model.StockMovement
import com.farmbook.app.domain.model.StockReason
import com.farmbook.app.domain.repository.FarmRepository
import com.farmbook.app.domain.repository.FinanceRepository
import com.farmbook.app.domain.repository.LabourInventoryRepository
import com.farmbook.app.feature.common.labelRes
import com.farmbook.app.feature.inventory.AddInventoryItemSheet
import com.farmbook.app.feature.inventory.InventoryItemCard
import com.farmbook.app.feature.inventory.StockMovementSheet
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import java.time.LocalDate
import javax.inject.Inject
import kotlin.math.roundToLong
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class ProjectStockUiState(
    val project: Project? = null,
    val balances: List<InventoryBalance> = emptyList(),
    val totalStockValueMinor: Long = 0L
) {
    val allowedCategories: List<InventoryCategory>
        get() = when (project?.type) {
            ProjectModuleType.CROP -> listOf(
                InventoryCategory.SEED,
                InventoryCategory.FERTILIZER,
                InventoryCategory.PESTICIDE,
                InventoryCategory.OTHER
            )

            else -> listOf(
                InventoryCategory.FEED,
                InventoryCategory.MEDICINE,
                InventoryCategory.OTHER
            )
        }
}

@HiltViewModel
class ProjectStockViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val farmRepository: FarmRepository,
    private val financeRepository: FinanceRepository,
    private val labourRepository: LabourInventoryRepository,
    @ApplicationContext private val appContext: Context
) : ViewModel() {

    private val projectId: String = savedStateHandle.toRoute<FarmBookRoute.ProjectHub>().projectId

    val uiState: StateFlow<ProjectStockUiState> = combine(
        farmRepository.observeProject(projectId),
        labourRepository.observeInventoryBalances(projectId)
    ) { project, balances ->
        ProjectStockUiState(
            project = project,
            balances = balances,
            totalStockValueMinor = balances.sumOf { it.stockValueMinor }
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = ProjectStockUiState()
    )

    fun addItem(name: String, category: InventoryCategory, unit: String, minStockText: String) {
        if (name.isBlank() || unit.isBlank()) return
        val minStock = AppFormatter.parseNumber(minStockText) ?: 0.0
        viewModelScope.launch {
            val farm = farmRepository.getPrimaryFarm() ?: return@launch
            labourRepository.saveInventoryItem(
                InventoryItem(
                    farmId = farm.id,
                    name = name.trim(),
                    category = category,
                    unit = unit.trim(),
                    minStock = minStock.coerceAtLeast(0.0),
                    projectId = projectId
                )
            )
        }
    }

    fun recordMovement(
        item: InventoryItem,
        qtyText: String,
        unitCostText: String,
        reason: StockReason,
        formatConfig: FormatConfig
    ) {
        val qty = AppFormatter.parseNumber(qtyText) ?: return
        if (qty <= 0.0) return
        val signedQty = when (reason) {
            StockReason.PURCHASE, StockReason.ADJUST -> qty
            StockReason.USAGE, StockReason.WASTE -> -qty
        }
        val parsedCost = AppFormatter.parseMoneyToPoisha(unitCostText, formatConfig)
        val unitCostMinor = parsedCost?.first?.poisha ?: 0L
        val audit = parsedCost?.second
        val today = LocalDate.now()
        val categoryLabel = appContext.getString(item.category.labelRes())
        val purchaseNote = appContext.getString(R.string.inv_stock_purchase_note_fmt, item.name)

        viewModelScope.launch {
            if (reason == StockReason.USAGE || reason == StockReason.WASTE) {
                labourRepository.consumeStockForActivity(
                    itemId = item.id,
                    projectId = projectId,
                    qty = qty,
                    date = today,
                    linkedLogId = null,
                    reason = reason
                )
                return@launch
            }
            labourRepository.saveStockMovement(
                StockMovement(
                    itemId = item.id,
                    projectId = projectId,
                    qtyDelta = signedQty,
                    unitCostMinor = unitCostMinor,
                    date = today,
                    reason = reason,
                    enteredCurrency = audit?.enteredCurrency,
                    enteredAmountMinor = audit?.enteredAmountMinor,
                    fxRateUsed = audit?.fxRateUsed
                )
            )
            if (reason == StockReason.PURCHASE && unitCostMinor > 0L) {
                val totalMinor = (qty * unitCostMinor).roundToLong()
                if (totalMinor > 0L) {
                    financeRepository.saveEntry(
                        LedgerEntry(
                            projectId = projectId,
                            kind = LedgerKind.EXPENSE,
                            category = categoryLabel,
                            amountMinor = totalMinor,
                            date = today,
                            qty = qty,
                            unitName = item.unit,
                            ratePerUnitMinor = unitCostMinor,
                            note = purchaseNote,
                            enteredCurrency = audit?.enteredCurrency,
                            enteredAmountMinor = audit?.enteredAmountMinor,
                            fxRateUsed = audit?.fxRateUsed
                        )
                    )
                }
            }
        }
    }
}

data class ProjectStockTabActions(
    val onOpenAddItem: () -> Unit = {},
    val onAddStock: (InventoryItem) -> Unit = {},
    val onUseStock: (InventoryItem) -> Unit = {}
)

internal fun LazyListScope.projectStockTabItems(
    state: ProjectStockUiState,
    cfg: FormatConfig,
    actions: ProjectStockTabActions
) {
    item(key = "proj_stock_summary") {
        val lowCount = state.balances.count { it.isLowStock }
        Column(verticalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs)
            ) {
                KpiTile(
                    label = stringResource(R.string.project_stock_items_label),
                    value = AppFormatter.formatNumber(state.balances.size, 0, cfg),
                    modifier = Modifier.weight(1f)
                )
                KpiTile(
                    label = stringResource(R.string.inv_low_stock_badge),
                    value = AppFormatter.formatNumber(lowCount, 0, cfg),
                    accentColor = if (lowCount > 0) FarmTheme.colors.warn else FarmTheme.colors.gain,
                    modifier = Modifier.weight(1f)
                )
            }
            KpiTile(
                label = stringResource(R.string.project_stock_value_label),
                value = AppFormatter.formatMoney(state.totalStockValueMinor, cfg),
                accentColor = FarmTheme.colors.brand,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }

    item(key = "proj_stock_add_btn") {
        SecondaryButton(
            text = stringResource(R.string.inv_add_item),
            onClick = actions.onOpenAddItem,
            leadingIcon = Icons.Rounded.Add,
            modifier = Modifier.fillMaxWidth()
        )
    }

    if (state.balances.isEmpty()) {
        item(key = "proj_stock_empty") {
            Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                EmptyState(
                    title = stringResource(R.string.inv_empty_title),
                    message = stringResource(R.string.project_stock_empty_message),
                    ctaText = stringResource(R.string.inv_add_item),
                    onCtaClick = actions.onOpenAddItem
                )
            }
        }
    } else {
        items(state.balances, key = { "stock_${it.item.id}" }) { bal ->
            InventoryItemCard(
                balance = bal,
                cfg = cfg,
                onAddStock = { actions.onAddStock(bal.item) },
                onUseStock = { actions.onUseStock(bal.item) }
            )
        }
    }
}

@Composable
internal fun ProjectStockSheetsHost(
    project: Project,
    stockState: ProjectStockUiState,
    showAddItem: Boolean,
    movementTarget: Pair<InventoryItem, StockReason>?,
    cfg: FormatConfig,
    onDismissAddItem: () -> Unit,
    onDismissMovement: () -> Unit,
    onAddItem: (String, InventoryCategory, String, String) -> Unit,
    onRecordMovement: (InventoryItem, String, String, StockReason) -> Unit
) {
    if (showAddItem) {
        AddInventoryItemSheet(
            cfg = cfg,
            allowedCategories = stockState.allowedCategories,
            onDismiss = onDismissAddItem,
            onSave = { name, cat, unit, min ->
                onAddItem(name, cat, unit, min)
                onDismissAddItem()
            }
        )
    }

    movementTarget?.let { (item, reason) ->
        StockMovementSheet(
            item = item,
            reason = reason,
            projects = listOf(project),
            lockedProjectId = project.id,
            cfg = cfg,
            onDismiss = onDismissMovement,
            onSave = { _, qty, cost ->
                onRecordMovement(item, qty, cost, reason)
                onDismissMovement()
            }
        )
    }
}
