package com.farmbook.app.feature.crop

import android.content.Context
import com.farmbook.app.R
import com.farmbook.app.domain.model.CropActivity
import com.farmbook.app.domain.model.CropCycle
import com.farmbook.app.domain.model.LedgerEntry
import com.farmbook.app.domain.model.LedgerKind
import com.farmbook.app.domain.model.TaskItem
import com.farmbook.app.domain.model.TaskSource
import com.farmbook.app.domain.model.UnitType
import com.farmbook.app.domain.repository.CropRepository
import com.farmbook.app.domain.repository.FarmRepository
import com.farmbook.app.domain.repository.FinanceRepository
import com.farmbook.app.domain.repository.LabourInventoryRepository
import com.farmbook.app.feature.common.labelRes
import dagger.hilt.android.qualifiers.ApplicationContext
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Coordinates Crop cycle/activity persistence with per-project stock deduction,
 * weighted-average input costs, Ledger expense creation (for cash purchases only), and PHI tasks.
 */
@Singleton
class CropStockCoordinator @Inject constructor(
    private val cropRepository: CropRepository,
    private val labourInventoryRepository: LabourInventoryRepository,
    private val financeRepository: FinanceRepository,
    private val farmRepository: FarmRepository,
    @param:ApplicationContext private val appContext: Context
) {
    suspend fun saveCycle(projectId: String, cycle: CropCycle, seedItemId: String? = null, today: LocalDate) {
        val qty = cycle.seedQtyKg ?: 0.0
        val usedCost = if (seedItemId != null && qty > 0.0) {
            labourInventoryRepository.consumeStockForActivity(
                itemId = seedItemId,
                projectId = projectId,
                qty = qty,
                date = cycle.sowDate ?: today,
                linkedLogId = cycle.id
            )
        } else {
            0L
        }
        val resolvedCost = cycle.seedCostMinor?.takeIf { it > 0L } ?: usedCost.takeIf { it > 0L }
        val finalCycle = cycle.copy(seedCostMinor = resolvedCost)
        cropRepository.saveCycle(finalCycle)
        if (seedItemId == null && (resolvedCost ?: 0L) > 0L) {
            financeRepository.saveEntry(
                LedgerEntry(
                    projectId = projectId,
                    unitType = UnitType.PLOT,
                    unitId = cycle.plotId,
                    kind = LedgerKind.EXPENSE,
                    category = appContext.getString(R.string.crop_cat_seed),
                    amountMinor = resolvedCost ?: 0L,
                    date = cycle.sowDate ?: today,
                    qty = cycle.seedQtyKg,
                    unitName = appContext.getString(R.string.unit_weight_kg),
                    note = "${cycle.crop} · ${cycle.season}",
                    enteredCurrency = cycle.enteredCurrency,
                    enteredAmountMinor = cycle.enteredAmountMinor,
                    fxRateUsed = cycle.fxRateUsed
                )
            )
        }
    }

    suspend fun saveActivity(projectId: String, plotId: String?, activity: CropActivity, stockItemId: String? = null) {
        val qty = activity.qty ?: 0.0
        val usedCost = if (stockItemId != null && qty > 0.0) {
            labourInventoryRepository.consumeStockForActivity(
                itemId = stockItemId,
                projectId = projectId,
                qty = qty,
                date = activity.date,
                linkedLogId = activity.id
            )
        } else {
            0L
        }
        val resolvedCost = activity.costMinor?.takeIf { it > 0L } ?: usedCost.takeIf { it > 0L }
        val finalActivity = activity.copy(costMinor = resolvedCost)
        cropRepository.saveActivity(finalActivity)

        val actTypeLabel = appContext.getString(activity.type.labelRes())
        if (stockItemId == null && (resolvedCost ?: 0L) > 0L) {
            financeRepository.saveEntry(
                LedgerEntry(
                    projectId = projectId,
                    unitType = UnitType.PLOT,
                    unitId = plotId,
                    kind = LedgerKind.EXPENSE,
                    category = actTypeLabel,
                    amountMinor = resolvedCost ?: 0L,
                    date = activity.date,
                    qty = activity.qty,
                    unitName = activity.unit,
                    note = activity.product ?: activity.note,
                    enteredCurrency = activity.enteredCurrency,
                    enteredAmountMinor = activity.enteredAmountMinor,
                    fxRateUsed = activity.fxRateUsed
                )
            )
        }

        val phi = activity.phiDays ?: 0
        if (phi > 0) {
            val safeDate = activity.date.plusDays(phi.toLong())
            val productName = activity.product?.takeIf { it.isNotBlank() } ?: actTypeLabel
            farmRepository.saveTask(
                TaskItem(
                    projectId = projectId,
                    title = appContext.getString(R.string.crop_phi_task_fmt, productName),
                    dueAt = safeDate,
                    source = TaskSource.AUTO,
                    ruleKey = "crop_phi_${activity.id}"
                )
            )
        }
    }
}
