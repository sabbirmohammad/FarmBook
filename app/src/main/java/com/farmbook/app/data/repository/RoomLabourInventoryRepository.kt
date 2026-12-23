package com.farmbook.app.data.repository

import com.farmbook.app.data.local.dao.LabourInventoryDao
import com.farmbook.app.data.local.entity.toDomain
import com.farmbook.app.data.local.entity.toEntity
import com.farmbook.app.domain.model.Attendance
import com.farmbook.app.domain.model.InventoryBalance
import com.farmbook.app.domain.model.InventoryItem
import com.farmbook.app.domain.model.StockMovement
import com.farmbook.app.domain.model.WagePayment
import com.farmbook.app.domain.model.Worker
import com.farmbook.app.domain.repository.LabourInventoryRepository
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
            val sumByItem = movements.groupBy { it.itemId }
                .mapValues { (_, list) -> list.sumOf { it.qtyDelta } }
            items.map { entity ->
                val item = entity.toDomain()
                val onHand = sumByItem[item.id] ?: 0.0
                InventoryBalance(item = item, onHandQty = onHand, isLowStock = onHand <= item.minStock)
            }
        }
    }

    override suspend fun saveInventoryItem(item: InventoryItem) {
        labourInventoryDao.upsertInventoryItem(item.copy(updatedAt = System.currentTimeMillis()).toEntity())
    }

    override fun observeItemMovements(itemId: String): Flow<List<StockMovement>> =
        labourInventoryDao.observeItemMovements(itemId).map { list -> list.map { it.toDomain() } }

    override suspend fun saveStockMovement(movement: StockMovement) {
        labourInventoryDao.upsertStockMovement(movement.copy(updatedAt = System.currentTimeMillis()).toEntity())
    }
}
