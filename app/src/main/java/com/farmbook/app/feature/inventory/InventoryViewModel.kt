package com.farmbook.app.feature.inventory

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.farmbook.app.R
import com.farmbook.app.core.common.format.AppFormatter
import com.farmbook.app.core.common.format.FormatConfig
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

data class InventoryUiState(
    val projects: List<Project> = emptyList(),
    val balances: List<InventoryBalance> = emptyList()
)

@HiltViewModel
class InventoryViewModel @Inject constructor(
    private val farmRepository: FarmRepository,
    private val financeRepository: FinanceRepository,
    private val labourRepository: LabourInventoryRepository,
    @ApplicationContext private val appContext: Context
) : ViewModel() {

    val uiState: StateFlow<InventoryUiState> = combine(
        farmRepository.observeAllProjects(),
        labourRepository.observeInventoryBalances()
    ) { projects, balances ->
        InventoryUiState(
            projects = projects,
            balances = balances
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = InventoryUiState()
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
                    minStock = minStock.coerceAtLeast(0.0)
                )
            )
        }
    }

    fun recordMovement(
        item: InventoryItem,
        projectId: String?,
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
            if (reason == StockReason.PURCHASE && unitCostMinor > 0L && projectId != null) {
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
                            enteredAmountMinor = audit?.enteredAmountMinor?.let { (qty * it).roundToLong() },
                            fxRateUsed = audit?.fxRateUsed
                        )
                    )
                }
            }
        }
    }
}
