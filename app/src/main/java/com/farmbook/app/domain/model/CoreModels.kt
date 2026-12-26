package com.farmbook.app.domain.model

import com.farmbook.app.core.common.units.AreaUnit
import com.farmbook.app.core.common.units.WeightUnit
import com.farmbook.app.core.designsystem.theme.ProjectModuleType
import java.time.LocalDate
import java.util.UUID

data class Farm(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val ownerName: String,
    val currency: String = "BDT",
    val defaultAreaUnit: AreaUnit = AreaUnit.DECIMAL,
    val defaultWeightUnit: WeightUnit = WeightUnit.KG,
    val logoUri: String? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = createdAt,
    val deletedAt: Long? = null,
    val syncState: SyncState = SyncState.LOCAL
)

data class Project(
    val id: String = UUID.randomUUID().toString(),
    val farmId: String,
    val type: ProjectModuleType,
    val name: String,
    val status: ProjectStatus = ProjectStatus.ACTIVE,
    val startDate: LocalDate,
    val endDate: LocalDate? = null,
    val colorKey: String = type.toColorKey(),
    val budgetTotalMinor: Long? = null,
    val notes: String? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = createdAt,
    val deletedAt: Long? = null,
    val syncState: SyncState = SyncState.LOCAL,
    val enteredCurrency: String? = null,
    val enteredAmountMinor: Long? = null,
    val fxRateUsed: Double? = null
)

data class LedgerEntry(
    val id: String = UUID.randomUUID().toString(),
    val projectId: String,
    val unitType: UnitType? = null,
    val unitId: String? = null,
    val kind: LedgerKind,
    val category: String,
    val amountMinor: Long,
    val date: LocalDate,
    val qty: Double? = null,
    val unitName: String? = null,
    val ratePerUnitMinor: Long? = null,
    val partyName: String? = null,
    val paidAmountMinor: Long = amountMinor,
    val paymentMethod: String = "Cash",
    val receiptUri: String? = null,
    val note: String? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = createdAt,
    val deletedAt: Long? = null,
    val syncState: SyncState = SyncState.LOCAL,
    val enteredCurrency: String? = null,
    val enteredAmountMinor: Long? = null,
    val fxRateUsed: Double? = null
)

data class Category(
    val id: String = UUID.randomUUID().toString(),
    val farmId: String? = null,
    val kind: LedgerKind,
    val name: String,
    val iconKey: String,
    val isCustom: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = createdAt,
    val deletedAt: Long? = null,
    val syncState: SyncState = SyncState.LOCAL
)

data class CapitalAsset(
    val id: String = UUID.randomUUID().toString(),
    val projectId: String,
    val name: String,
    val costMinor: Long,
    val purchaseDate: LocalDate,
    val salvageValueMinor: Long = 0L,
    val lifeMonths: Int,
    val assetClass: String,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = createdAt,
    val deletedAt: Long? = null,
    val syncState: SyncState = SyncState.LOCAL,
    val enteredCurrency: String? = null,
    val enteredAmountMinor: Long? = null,
    val fxRateUsed: Double? = null
)

data class Worker(
    val id: String = UUID.randomUUID().toString(),
    val farmId: String,
    val name: String,
    val phone: String? = null,
    val payType: PayType,
    val rateMinor: Long,
    val photoUri: String? = null,
    val active: Boolean = true,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = createdAt,
    val deletedAt: Long? = null,
    val syncState: SyncState = SyncState.LOCAL,
    val enteredCurrency: String? = null,
    val enteredAmountMinor: Long? = null,
    val fxRateUsed: Double? = null
)

data class Attendance(
    val id: String = UUID.randomUUID().toString(),
    val workerId: String,
    val projectId: String,
    val date: LocalDate,
    val status: AttendanceStatus,
    val hours: Double? = null,
    val overtimeHours: Double? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = createdAt,
    val deletedAt: Long? = null,
    val syncState: SyncState = SyncState.LOCAL
)

data class WagePayment(
    val id: String = UUID.randomUUID().toString(),
    val workerId: String,
    val projectId: String? = null,
    val amountMinor: Long,
    val date: LocalDate,
    val type: WagePaymentType,
    val note: String? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = createdAt,
    val deletedAt: Long? = null,
    val syncState: SyncState = SyncState.LOCAL,
    val enteredCurrency: String? = null,
    val enteredAmountMinor: Long? = null,
    val fxRateUsed: Double? = null
)

data class InventoryItem(
    val id: String = UUID.randomUUID().toString(),
    val farmId: String,
    val name: String,
    val category: InventoryCategory,
    val unit: String,
    val minStock: Double = 0.0,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = createdAt,
    val deletedAt: Long? = null,
    val syncState: SyncState = SyncState.LOCAL,
    val projectId: String? = null
)

data class StockMovement(
    val id: String = UUID.randomUUID().toString(),
    val itemId: String,
    val projectId: String? = null,
    val qtyDelta: Double,
    val unitCostMinor: Long,
    val date: LocalDate,
    val reason: StockReason,
    val linkedLogId: String? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = createdAt,
    val deletedAt: Long? = null,
    val syncState: SyncState = SyncState.LOCAL,
    val enteredCurrency: String? = null,
    val enteredAmountMinor: Long? = null,
    val fxRateUsed: Double? = null
)

data class TaskItem(
    val id: String = UUID.randomUUID().toString(),
    val projectId: String? = null,
    val unitType: UnitType? = null,
    val unitId: String? = null,
    val title: String,
    val dueAt: LocalDate,
    val repeatRule: String? = null,
    val status: TaskStatus = TaskStatus.PENDING,
    val source: TaskSource = TaskSource.MANUAL,
    val ruleKey: String? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = createdAt,
    val deletedAt: Long? = null,
    val syncState: SyncState = SyncState.LOCAL
)

data class Attachment(
    val id: String = UUID.randomUUID().toString(),
    val ownerType: OwnerType,
    val ownerId: String,
    val uri: String,
    val kind: AttachmentKind,
    val caption: String? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = createdAt,
    val deletedAt: Long? = null,
    val syncState: SyncState = SyncState.LOCAL
)

data class Note(
    val id: String = UUID.randomUUID().toString(),
    val ownerType: OwnerType,
    val ownerId: String,
    val text: String,
    val date: LocalDate,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = createdAt,
    val deletedAt: Long? = null,
    val syncState: SyncState = SyncState.LOCAL
)

data class ProjectPnL(
    val projectId: String,
    val incomeMinor: Long,
    val expenseMinor: Long,
    val labourMinor: Long,
    val depreciationMinor: Long,
    val investmentMinor: Long,
    val netProfitMinor: Long,
    val roiPct: Double?
)

data class CategoryTotal(val category: String, val kind: LedgerKind, val totalMinor: Long)

data class MonthlyCashPoint(val yearMonth: String, val incomeMinor: Long, val costMinor: Long)

data class UnitProfit(
    val unitType: UnitType,
    val unitId: String,
    val incomeMinor: Long,
    val costMinor: Long,
    val netMinor: Long
)

data class InventoryBalance(
    val item: InventoryItem,
    val onHandQty: Double,
    val isLowStock: Boolean,
    val avgUnitCostMinor: Long = 0L,
    val stockValueMinor: Long = 0L,
    val consumedCostTotalMinor: Long = 0L,
    val avgDailyUsageQty: Double? = null,
    val estimatedDaysLeft: Int? = null
)
