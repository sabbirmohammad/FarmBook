package com.farmbook.app.domain.repository

import com.farmbook.app.domain.model.Attendance
import com.farmbook.app.domain.model.InventoryBalance
import com.farmbook.app.domain.model.InventoryItem
import com.farmbook.app.domain.model.StockMovement
import com.farmbook.app.domain.model.StockReason
import com.farmbook.app.domain.model.WagePayment
import com.farmbook.app.domain.model.Worker
import java.time.LocalDate
import kotlinx.coroutines.flow.Flow

interface LabourInventoryRepository {
    fun observeAllWorkers(): Flow<List<Worker>>
    suspend fun saveWorker(worker: Worker)
    fun observeAllAttendance(): Flow<List<Attendance>>
    suspend fun saveAttendance(attendance: Attendance)
    fun observeAllWagePayments(): Flow<List<WagePayment>>
    suspend fun saveWagePayment(payment: WagePayment)

    fun observeInventoryBalances(projectId: String? = null): Flow<List<InventoryBalance>>
    suspend fun saveInventoryItem(item: InventoryItem)
    fun observeItemMovements(itemId: String): Flow<List<StockMovement>>
    fun observeAllStockMovements(): Flow<List<StockMovement>>
    fun observeProjectStockMovements(projectId: String): Flow<List<StockMovement>>
    suspend fun saveStockMovement(movement: StockMovement)
    suspend fun consumeStockForActivity(
        itemId: String,
        projectId: String?,
        qty: Double,
        date: LocalDate,
        linkedLogId: String? = null,
        reason: StockReason = StockReason.USAGE
    ): Long
    suspend fun syncUsageMovementForLog(
        itemId: String,
        projectId: String?,
        linkedLogId: String,
        newQty: Double,
        date: LocalDate
    ): Long
}
