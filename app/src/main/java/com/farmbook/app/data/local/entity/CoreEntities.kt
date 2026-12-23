package com.farmbook.app.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.farmbook.app.core.common.units.AreaUnit
import com.farmbook.app.core.common.units.WeightUnit
import com.farmbook.app.core.designsystem.theme.ProjectModuleType
import com.farmbook.app.domain.model.Attachment
import com.farmbook.app.domain.model.AttachmentKind
import com.farmbook.app.domain.model.Attendance
import com.farmbook.app.domain.model.AttendanceStatus
import com.farmbook.app.domain.model.CapitalAsset
import com.farmbook.app.domain.model.Category
import com.farmbook.app.domain.model.Farm
import com.farmbook.app.domain.model.InventoryCategory
import com.farmbook.app.domain.model.InventoryItem
import com.farmbook.app.domain.model.LedgerEntry
import com.farmbook.app.domain.model.LedgerKind
import com.farmbook.app.domain.model.Note
import com.farmbook.app.domain.model.OwnerType
import com.farmbook.app.domain.model.PayType
import com.farmbook.app.domain.model.Project
import com.farmbook.app.domain.model.ProjectStatus
import com.farmbook.app.domain.model.StockMovement
import com.farmbook.app.domain.model.StockReason
import com.farmbook.app.domain.model.SyncState
import com.farmbook.app.domain.model.TaskItem
import com.farmbook.app.domain.model.TaskSource
import com.farmbook.app.domain.model.TaskStatus
import com.farmbook.app.domain.model.UnitType
import com.farmbook.app.domain.model.WagePayment
import com.farmbook.app.domain.model.WagePaymentType
import com.farmbook.app.domain.model.Worker
import java.time.LocalDate

@Entity(tableName = "farms")
data class FarmEntity(
    @PrimaryKey val id: String,
    val name: String,
    val ownerName: String,
    val currency: String,
    val defaultAreaUnit: AreaUnit,
    val defaultWeightUnit: WeightUnit,
    val logoUri: String?,
    val createdAt: Long,
    val updatedAt: Long,
    val deletedAt: Long?,
    val syncState: SyncState
)

@Entity(
    tableName = "projects",
    foreignKeys = [
        ForeignKey(
            entity = FarmEntity::class,
            parentColumns = ["id"],
            childColumns = ["farmId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("farmId"), Index("deletedAt")]
)
data class ProjectEntity(
    @PrimaryKey val id: String,
    val farmId: String,
    val type: ProjectModuleType,
    val name: String,
    val status: ProjectStatus,
    val startDateEpochDay: Long,
    val endDateEpochDay: Long?,
    val colorKey: String,
    val budgetTotalMinor: Long?,
    val notes: String?,
    val createdAt: Long,
    val updatedAt: Long,
    val deletedAt: Long?,
    val syncState: SyncState,
    val enteredCurrency: String? = null,
    val enteredAmountMinor: Long? = null,
    val fxRateUsed: Double? = null
)

@Entity(
    tableName = "ledger_entries",
    foreignKeys = [
        ForeignKey(
            entity = ProjectEntity::class,
            parentColumns = ["id"],
            childColumns = ["projectId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index("projectId"),
        Index("dateEpochDay"),
        Index("kind"),
        Index("unitId"),
        Index("deletedAt")
    ]
)
data class LedgerEntryEntity(
    @PrimaryKey val id: String,
    val projectId: String,
    val unitType: UnitType?,
    val unitId: String?,
    val kind: LedgerKind,
    val category: String,
    val amountMinor: Long,
    val dateEpochDay: Long,
    val qty: Double?,
    val unitName: String?,
    val ratePerUnitMinor: Long?,
    val partyName: String?,
    val paidAmountMinor: Long,
    val paymentMethod: String,
    val receiptUri: String?,
    val note: String?,
    val createdAt: Long,
    val updatedAt: Long,
    val deletedAt: Long?,
    val syncState: SyncState,
    val enteredCurrency: String? = null,
    val enteredAmountMinor: Long? = null,
    val fxRateUsed: Double? = null
)

@Entity(tableName = "categories", indices = [Index("farmId"), Index("kind"), Index("deletedAt")])
data class CategoryEntity(
    @PrimaryKey val id: String,
    val farmId: String?,
    val kind: LedgerKind,
    val name: String,
    val iconKey: String,
    val isCustom: Boolean,
    val createdAt: Long,
    val updatedAt: Long,
    val deletedAt: Long?,
    val syncState: SyncState
)

@Entity(
    tableName = "capital_assets",
    foreignKeys = [
        ForeignKey(
            entity = ProjectEntity::class,
            parentColumns = ["id"],
            childColumns = ["projectId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("projectId"), Index("deletedAt")]
)
data class CapitalAssetEntity(
    @PrimaryKey val id: String,
    val projectId: String,
    val name: String,
    val costMinor: Long,
    val purchaseDateEpochDay: Long,
    val salvageValueMinor: Long,
    val lifeMonths: Int,
    val assetClass: String,
    val createdAt: Long,
    val updatedAt: Long,
    val deletedAt: Long?,
    val syncState: SyncState,
    val enteredCurrency: String? = null,
    val enteredAmountMinor: Long? = null,
    val fxRateUsed: Double? = null
)

@Entity(tableName = "workers", indices = [Index("farmId"), Index("deletedAt")])
data class WorkerEntity(
    @PrimaryKey val id: String,
    val farmId: String,
    val name: String,
    val phone: String?,
    val payType: PayType,
    val rateMinor: Long,
    val photoUri: String?,
    val active: Boolean,
    val createdAt: Long,
    val updatedAt: Long,
    val deletedAt: Long?,
    val syncState: SyncState,
    val enteredCurrency: String? = null,
    val enteredAmountMinor: Long? = null,
    val fxRateUsed: Double? = null
)

@Entity(
    tableName = "attendance",
    foreignKeys = [
        ForeignKey(
            entity = WorkerEntity::class,
            parentColumns = ["id"],
            childColumns = ["workerId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = ProjectEntity::class,
            parentColumns = ["id"],
            childColumns = ["projectId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("workerId"), Index("projectId"), Index("dateEpochDay"), Index("deletedAt")]
)
data class AttendanceEntity(
    @PrimaryKey val id: String,
    val workerId: String,
    val projectId: String,
    val dateEpochDay: Long,
    val status: AttendanceStatus,
    val hours: Double?,
    val overtimeHours: Double?,
    val createdAt: Long,
    val updatedAt: Long,
    val deletedAt: Long?,
    val syncState: SyncState
)

@Entity(
    tableName = "wage_payments",
    foreignKeys = [
        ForeignKey(
            entity = WorkerEntity::class,
            parentColumns = ["id"],
            childColumns = ["workerId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("workerId"), Index("projectId"), Index("dateEpochDay"), Index("deletedAt")]
)
data class WagePaymentEntity(
    @PrimaryKey val id: String,
    val workerId: String,
    val projectId: String?,
    val amountMinor: Long,
    val dateEpochDay: Long,
    val type: WagePaymentType,
    val note: String?,
    val createdAt: Long,
    val updatedAt: Long,
    val deletedAt: Long?,
    val syncState: SyncState,
    val enteredCurrency: String? = null,
    val enteredAmountMinor: Long? = null,
    val fxRateUsed: Double? = null
)

@Entity(
    tableName = "inventory_items",
    indices = [Index("farmId"), Index("projectId"), Index("deletedAt")]
)
data class InventoryItemEntity(
    @PrimaryKey val id: String,
    val farmId: String,
    val name: String,
    val category: InventoryCategory,
    val unit: String,
    val minStock: Double,
    val createdAt: Long,
    val updatedAt: Long,
    val deletedAt: Long?,
    val syncState: SyncState,
    val projectId: String? = null
)

@Entity(
    tableName = "stock_movements",
    foreignKeys = [
        ForeignKey(
            entity = InventoryItemEntity::class,
            parentColumns = ["id"],
            childColumns = ["itemId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("itemId"), Index("projectId"), Index("dateEpochDay"), Index("deletedAt")]
)
data class StockMovementEntity(
    @PrimaryKey val id: String,
    val itemId: String,
    val projectId: String?,
    val qtyDelta: Double,
    val unitCostMinor: Long,
    val dateEpochDay: Long,
    val reason: StockReason,
    val linkedLogId: String?,
    val createdAt: Long,
    val updatedAt: Long,
    val deletedAt: Long?,
    val syncState: SyncState,
    val enteredCurrency: String? = null,
    val enteredAmountMinor: Long? = null,
    val fxRateUsed: Double? = null
)

@Entity(
    tableName = "tasks",
    indices = [Index("projectId"), Index("dueAtEpochDay"), Index("status"), Index("deletedAt")]
)
data class TaskEntity(
    @PrimaryKey val id: String,
    val projectId: String?,
    val unitType: UnitType?,
    val unitId: String?,
    val title: String,
    val dueAtEpochDay: Long,
    val repeatRule: String?,
    val status: TaskStatus,
    val source: TaskSource,
    val ruleKey: String?,
    val createdAt: Long,
    val updatedAt: Long,
    val deletedAt: Long?,
    val syncState: SyncState
)

@Entity(tableName = "attachments", indices = [Index("ownerType", "ownerId"), Index("deletedAt")])
data class AttachmentEntity(
    @PrimaryKey val id: String,
    val ownerType: OwnerType,
    val ownerId: String,
    val uri: String,
    val kind: AttachmentKind,
    val caption: String?,
    val createdAt: Long,
    val updatedAt: Long,
    val deletedAt: Long?,
    val syncState: SyncState
)

@Entity(tableName = "notes", indices = [Index("ownerType", "ownerId"), Index("deletedAt")])
data class NoteEntity(
    @PrimaryKey val id: String,
    val ownerType: OwnerType,
    val ownerId: String,
    val text: String,
    val dateEpochDay: Long,
    val createdAt: Long,
    val updatedAt: Long,
    val deletedAt: Long?,
    val syncState: SyncState
)
