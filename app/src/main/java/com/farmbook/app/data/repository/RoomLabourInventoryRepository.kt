package com.farmbook.app.data.repository

import com.farmbook.app.data.local.dao.LabourInventoryDao
import com.farmbook.app.data.local.entity.toDomain
import com.farmbook.app.data.local.entity.toEntity
import com.farmbook.app.domain.formulas.InventoryValuationFormulas
import com.farmbook.app.domain.model.Attendance
import com.farmbook.app.domain.model.InventoryBalance
import com.farmbook.app.domain.model.InventoryItem
import com.farmbook.app.domain.model.StockMovement
import com.farmbook.app.domain.model.StockReason
import com.farmbook.app.domain.model.WagePayment
import com.farmbook.app.domain.model.Worker
import com.farmbook.app.domain.repository.LabourInventoryRepository
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map

@Singleton
class RoomLabourInventoryRepository @Inject constructor(private val labourInventoryDao: LabourInventoryDao) :
    LabourInventoryRepository {

    override fun observeAllWorkers(): Flow<List<Worker>> =
        labourInventoryDao.observeAllWorkers().map { list -> list.map { it.toDomain() } }

    override suspend fun saveWorker(worker: Worker) {
        labourInventoryDao.upsertWorker(worker.copy(updatedAt = System.currentTimeMillis()).toEntity())
    }

    override fun observeAllAttendance(): Flow<List<Attendance>> =
        labourInventoryDao.observeAllAttendance().map { list -> list.map { it.toDomain() } }

    override suspend fun saveAttendance(attendance: Attendance) {
        labourInventoryDao.upsertAttendance(attendance.copy(updatedAt = System.currentTimeMillis()).toEntity())
    }

    override fun observeAllWagePayments(): Flow<List<WagePayment>> =
        labourInventoryDao.observeAllWagePayments().map { list -> list.map { it.toDomain() } }

    override suspend fun saveWagePayment(payment: WagePayment) {
        labourInventoryDao.upsertWagePayment(payment.copy(updatedAt = System.currentTimeMillis()).toEntity())
    }

    override fun observeInventoryBalances(projectId: String?): Flow<List<InventoryBalance>> {
        val itemsFlow = if (projectId != null) {
            labourInventoryDao.observeProjectInventoryItems(projectId)
        } else {
            labourInventoryDao.observeInventoryItems()
        }
        return combine(
            itemsFlow,
            labourInventoryDao.observeAllStockMovements()
        ) { items, movements ->
            val today = LocalDate.now()
            val byItem = movements.map { it.toDomain() }.groupBy { it.itemId }
            items.map { entity ->
                val item = entity.toDomain()
                val valuation = InventoryValuationFormulas.computeValuation(
                    item = item,
                    movements = byItem[item.id].orEmpty(),
                    today = today
                )
                InventoryBalance(
                    item = item,
                    onHandQty = valuation.onHandQty,
                    isLowStock = valuation.onHandQty <= item.minStock,
                    avgUnitCostMinor = valuation.avgUnitCostMinor,
                    stockValueMinor = valuation.stockValueMinor,
                    consumedCostTotalMinor = valuation.consumedCostTotalMinor,
                    avgDailyUsageQty = valuation.avgDailyUsageQty,
                    estimatedDaysLeft = valuation.estimatedDaysLeft
                )
            }
        }
    }

    override suspend fun saveInventoryItem(item: InventoryItem) {
        labourInventoryDao.upsertInventoryItem(item.copy(updatedAt = System.currentTimeMillis()).toEntity())
    }

    override fun observeItemMovements(itemId: String): Flow<List<StockMovement>> =
        labourInventoryDao.observeItemMovements(itemId).map { list -> list.map { it.toDomain() } }

    override fun observeAllStockMovements(): Flow<List<StockMovement>> =
        labourInventoryDao.observeAllStockMovements().map { list -> list.map { it.toDomain() } }

    override fun observeProjectStockMovements(projectId: String): Flow<List<StockMovement>> =
        labourInventoryDao.observeProjectStockMovements(projectId).map { list -> list.map { it.toDomain() } }

    override suspend fun saveStockMovement(movement: StockMovement) {
        labourInventoryDao.upsertStockMovement(movement.copy(updatedAt = System.currentTimeMillis()).toEntity())
    }

    override suspend fun consumeStockForActivity(
        itemId: String,
        projectId: String?,
        qty: Double,
        date: LocalDate,
        linkedLogId: String?,
        reason: StockReason
    ): Long {
        if (qty <= 0.0) return 0L
        val unitCostMinor = currentAvgCostMinor(itemId, date)
        saveStockMovement(
            StockMovement(
                itemId = itemId,
                projectId = projectId,
                qtyDelta = -qty,
                unitCostMinor = unitCostMinor,
                date = date,
                reason = reason,
                linkedLogId = linkedLogId
            )
        )
        return InventoryValuationFormulas.computeUsageCostMinor(qty, unitCostMinor)
    }

    override suspend fun syncUsageMovementForLog(
        itemId: String,
        projectId: String?,
        linkedLogId: String,
        newQty: Double,
        date: LocalDate
    ): Long {
        if (newQty <= 0.0) return 0L
        val existing = labourInventoryDao.findLinkedMovement(itemId, linkedLogId)?.toDomain()
        if (existing != null) {
            val resolvedUnitCost = existing.unitCostMinor.takeIf { it > 0L } ?: currentAvgCostMinor(itemId, date)
            saveStockMovement(
                existing.copy(
                    qtyDelta = -newQty,
                    unitCostMinor = resolvedUnitCost,
                    date = date
                )
            )
            return InventoryValuationFormulas.computeUsageCostMinor(newQty, resolvedUnitCost)
        }
        return consumeStockForActivity(
            itemId = itemId,
            projectId = projectId,
            qty = newQty,
            date = date,
            linkedLogId = linkedLogId
        )
    }

    private suspend fun currentAvgCostMinor(itemId: String, asOf: LocalDate): Long {
        val history = labourInventoryDao.getItemMovementsOnce(itemId).map { it.toDomain() }
        val dummyItem = InventoryItem(
            id = itemId,
            farmId = "",
            name = "",
            category = com.farmbook.app.domain.model.InventoryCategory.OTHER,
            unit = ""
        )
        return InventoryValuationFormulas.computeValuation(dummyItem, history, asOf).avgUnitCostMinor
    }
}
