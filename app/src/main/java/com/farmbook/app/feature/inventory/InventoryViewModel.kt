package com.farmbook.app.feature.inventory

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.farmbook.app.core.common.money.MoneyFormatter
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
import com.farmbook.app.domain.repository.UserPreferencesRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.LocalDate
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class InventoryUiState(
    val currencyCode: String = "USD",
    val projects: List<Project> = emptyList(),
    val balances: List<InventoryBalance> = emptyList()
)

@HiltViewModel
class InventoryViewModel @Inject constructor(
    private val farmRepository: FarmRepository,
    private val financeRepository: FinanceRepository,
    private val labourRepository: LabourInventoryRepository,
    preferencesRepository: UserPreferencesRepository
) : ViewModel() {

    val uiState: StateFlow<InventoryUiState> = combine(
        farmRepository.observeAllProjects(),
        labourRepository.observeInventoryBalances(),
        preferencesRepository.preferences
    ) { projects, balances, prefs ->
        InventoryUiState(
            currencyCode = prefs.currencyCode,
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
        val minStock = minStockText.toDoubleOrNull() ?: 0.0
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
        currencyCode: String
    ) {
        val qty = qtyText.toDoubleOrNull() ?: return
        if (qty <= 0.0) return
        val signedQty = when (reason) {
            StockReason.PURCHASE, StockReason.ADJUST -> qty
            StockReason.USAGE, StockReason.WASTE -> -qty
        }
        val unitCostMinor = MoneyFormatter.fromMajorString(unitCostText, currencyCode) ?: 0L
        val today = LocalDate.now()

        viewModelScope.launch {
            labourRepository.saveStockMovement(
                StockMovement(
                    itemId = item.id,
                    projectId = projectId,
                    qtyDelta = signedQty,
                    unitCostMinor = unitCostMinor,
                    date = today,
                    reason = reason
                )
            )
            if (reason == StockReason.PURCHASE && unitCostMinor > 0L && projectId != null) {
                val totalMinor = (qty * unitCostMinor).toLong()
                if (totalMinor > 0L) {
                    financeRepository.saveEntry(
                        LedgerEntry(
                            projectId = projectId,
                            kind = LedgerKind.EXPENSE,
                            category = item.category.name.lowercase().replaceFirstChar { it.uppercase() },
                            amountMinor = totalMinor,
                            date = today,
                            qty = qty,
                            unitName = item.unit,
                            ratePerUnitMinor = unitCostMinor,
                            note = "Stock purchase · ${item.name}"
                        )
                    )
                }
            }
        }
    }
}
