package com.farmbook.app.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.farmbook.app.data.local.entity.AttachmentEntity
import com.farmbook.app.data.local.entity.AttendanceEntity
import com.farmbook.app.data.local.entity.CapitalAssetEntity
import com.farmbook.app.data.local.entity.CategoryEntity
import com.farmbook.app.data.local.entity.FarmEntity
import com.farmbook.app.data.local.entity.InventoryItemEntity
import com.farmbook.app.data.local.entity.LedgerEntryEntity
import com.farmbook.app.data.local.entity.NoteEntity
import com.farmbook.app.data.local.entity.ProjectEntity
import com.farmbook.app.data.local.entity.StockMovementEntity
import com.farmbook.app.data.local.entity.TaskEntity
import com.farmbook.app.data.local.entity.WagePaymentEntity
import com.farmbook.app.data.local.entity.WorkerEntity
import com.farmbook.app.domain.model.LedgerKind
import com.farmbook.app.domain.model.OwnerType
import com.farmbook.app.domain.model.TaskStatus
import kotlinx.coroutines.flow.Flow

data class KindSumRow(val kind: LedgerKind, val totalMinor: Long)

data class CategorySumRow(val category: String, val kind: LedgerKind, val totalMinor: Long)

data class UnitKindSumRow(val kind: LedgerKind, val totalMinor: Long)

@Dao
interface FarmDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertFarm(farm: FarmEntity)

    @Query("SELECT * FROM farms WHERE deletedAt IS NULL ORDER BY createdAt ASC LIMIT 1")
    fun observePrimaryFarm(): Flow<FarmEntity?>

    @Query("SELECT * FROM farms WHERE deletedAt IS NULL ORDER BY createdAt ASC LIMIT 1")
    suspend fun getPrimaryFarm(): FarmEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProject(project: ProjectEntity)

    @Query("SELECT * FROM projects WHERE farmId = :farmId AND deletedAt IS NULL ORDER BY createdAt ASC")
    fun observeProjects(farmId: String): Flow<List<ProjectEntity>>

    @Query("SELECT * FROM projects WHERE deletedAt IS NULL ORDER BY createdAt ASC")
    fun observeAllProjects(): Flow<List<ProjectEntity>>

    @Query("SELECT * FROM projects WHERE id = :projectId AND deletedAt IS NULL")
    fun observeProject(projectId: String): Flow<ProjectEntity?>

    @Query("SELECT * FROM projects WHERE id = :projectId AND deletedAt IS NULL")
    suspend fun getProject(projectId: String): ProjectEntity?

    @Query("UPDATE projects SET deletedAt = :deletedAt, updatedAt = :deletedAt WHERE id = :projectId")
    suspend fun softDeleteProject(projectId: String, deletedAt: Long)
}

@Dao
interface LedgerDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertEntry(entry: LedgerEntryEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertEntries(entries: List<LedgerEntryEntity>)

    @Query("SELECT * FROM ledger_entries WHERE deletedAt IS NULL ORDER BY dateEpochDay DESC, createdAt DESC")
    fun observeAllEntries(): Flow<List<LedgerEntryEntity>>

    @Query(
        "SELECT * FROM ledger_entries WHERE projectId = :projectId AND deletedAt IS NULL " +
            "ORDER BY dateEpochDay DESC, createdAt DESC"
    )
    fun observeProjectEntries(projectId: String): Flow<List<LedgerEntryEntity>>

    @Query("SELECT * FROM ledger_entries WHERE id = :entryId AND deletedAt IS NULL")
    suspend fun getEntry(entryId: String): LedgerEntryEntity?

    @Query("UPDATE ledger_entries SET deletedAt = :deletedAt, updatedAt = :deletedAt WHERE id = :entryId")
    suspend fun softDeleteEntry(entryId: String, deletedAt: Long)

    @Query("UPDATE ledger_entries SET deletedAt = NULL, updatedAt = :updatedAt WHERE id = :entryId")
    suspend fun restoreEntry(entryId: String, updatedAt: Long)

    @Query(
        "SELECT kind, COALESCE(SUM(amountMinor), 0) AS totalMinor FROM ledger_entries " +
            "WHERE projectId = :projectId AND deletedAt IS NULL " +
            "AND dateEpochDay BETWEEN :fromEpochDay AND :toEpochDay GROUP BY kind"
    )
    fun observeProjectKindSums(projectId: String, fromEpochDay: Long, toEpochDay: Long): Flow<List<KindSumRow>>

    @Query(
        "SELECT category, kind, COALESCE(SUM(amountMinor), 0) AS totalMinor FROM ledger_entries " +
            "WHERE projectId = :projectId AND deletedAt IS NULL " +
            "AND dateEpochDay BETWEEN :fromEpochDay AND :toEpochDay GROUP BY category, kind"
    )
    fun observeCostBreakdown(projectId: String, fromEpochDay: Long, toEpochDay: Long): Flow<List<CategorySumRow>>

    @Query(
        "SELECT kind, COALESCE(SUM(amountMinor), 0) AS totalMinor FROM ledger_entries " +
            "WHERE unitId = :unitId AND deletedAt IS NULL GROUP BY kind"
    )
    fun observeUnitSums(unitId: String): Flow<List<UnitKindSumRow>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCategory(category: CategoryEntity)

    @Query("SELECT * FROM categories WHERE deletedAt IS NULL ORDER BY name ASC")
    fun observeCategories(): Flow<List<CategoryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCapitalAsset(asset: CapitalAssetEntity)

    @Query(
        "SELECT * FROM capital_assets WHERE projectId = :projectId AND deletedAt IS NULL " +
            "ORDER BY purchaseDateEpochDay DESC"
    )
    fun observeProjectAssets(projectId: String): Flow<List<CapitalAssetEntity>>

    @Query("SELECT * FROM capital_assets WHERE deletedAt IS NULL ORDER BY purchaseDateEpochDay DESC")
    fun observeAllAssets(): Flow<List<CapitalAssetEntity>>

    @Query("UPDATE capital_assets SET deletedAt = :deletedAt, updatedAt = :deletedAt WHERE id = :assetId")
    suspend fun softDeleteAsset(assetId: String, deletedAt: Long)
}

@Dao
interface LabourInventoryDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertWorker(worker: WorkerEntity)

    @Query("SELECT * FROM workers WHERE farmId = :farmId AND deletedAt IS NULL ORDER BY name ASC")
    fun observeWorkers(farmId: String): Flow<List<WorkerEntity>>

    @Query("SELECT * FROM workers WHERE deletedAt IS NULL ORDER BY name ASC")
    fun observeAllWorkers(): Flow<List<WorkerEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAttendance(attendance: AttendanceEntity)

    @Query("SELECT * FROM attendance WHERE deletedAt IS NULL ORDER BY dateEpochDay DESC")
    fun observeAllAttendance(): Flow<List<AttendanceEntity>>

    @Query("SELECT * FROM attendance WHERE workerId = :workerId AND deletedAt IS NULL ORDER BY dateEpochDay DESC")
    fun observeWorkerAttendance(workerId: String): Flow<List<AttendanceEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertWagePayment(payment: WagePaymentEntity)

    @Query("SELECT * FROM wage_payments WHERE deletedAt IS NULL ORDER BY dateEpochDay DESC")
    fun observeAllWagePayments(): Flow<List<WagePaymentEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertInventoryItem(item: InventoryItemEntity)

    @Query("SELECT * FROM inventory_items WHERE deletedAt IS NULL ORDER BY name ASC")
    fun observeInventoryItems(): Flow<List<InventoryItemEntity>>

    @Query("SELECT * FROM inventory_items WHERE projectId = :projectId AND deletedAt IS NULL ORDER BY name ASC")
    fun observeProjectInventoryItems(projectId: String): Flow<List<InventoryItemEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertStockMovement(movement: StockMovementEntity)

    @Query("SELECT * FROM stock_movements WHERE deletedAt IS NULL ORDER BY dateEpochDay DESC, createdAt DESC")
    fun observeAllStockMovements(): Flow<List<StockMovementEntity>>

    @Query(
        "SELECT * FROM stock_movements WHERE projectId = :projectId AND deletedAt IS NULL " +
            "ORDER BY dateEpochDay DESC, createdAt DESC"
    )
    fun observeProjectStockMovements(projectId: String): Flow<List<StockMovementEntity>>

    @Query("SELECT * FROM stock_movements WHERE itemId = :itemId AND deletedAt IS NULL ORDER BY dateEpochDay DESC")
    fun observeItemMovements(itemId: String): Flow<List<StockMovementEntity>>

    @Query(
        "SELECT * FROM stock_movements WHERE itemId = :itemId AND deletedAt IS NULL " +
            "ORDER BY dateEpochDay ASC, createdAt ASC"
    )
    suspend fun getItemMovementsOnce(itemId: String): List<StockMovementEntity>

    @Query(
        "SELECT * FROM stock_movements WHERE itemId = :itemId AND linkedLogId = :linkedLogId " +
            "AND deletedAt IS NULL LIMIT 1"
    )
    suspend fun findLinkedMovement(itemId: String, linkedLogId: String): StockMovementEntity?
}

@Dao
interface TaskNoteDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTask(task: TaskEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTasks(tasks: List<TaskEntity>)

    @Query("SELECT * FROM tasks WHERE deletedAt IS NULL ORDER BY dueAtEpochDay ASC")
    fun observeAllTasks(): Flow<List<TaskEntity>>

    @Query("SELECT * FROM tasks WHERE projectId = :projectId AND deletedAt IS NULL ORDER BY dueAtEpochDay ASC")
    fun observeProjectTasks(projectId: String): Flow<List<TaskEntity>>

    @Query("UPDATE tasks SET status = :status, updatedAt = :updatedAt WHERE id = :taskId")
    suspend fun updateTaskStatus(taskId: String, status: TaskStatus, updatedAt: Long)

    @Query("UPDATE tasks SET deletedAt = :deletedAt, updatedAt = :deletedAt WHERE id = :taskId")
    suspend fun softDeleteTask(taskId: String, deletedAt: Long)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAttachment(attachment: AttachmentEntity)

    @Query("SELECT * FROM attachments WHERE ownerType = :ownerType AND ownerId = :ownerId AND deletedAt IS NULL")
    fun observeAttachments(ownerType: OwnerType, ownerId: String): Flow<List<AttachmentEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertNote(note: NoteEntity)

    @Query(
        "SELECT * FROM notes WHERE ownerType = :ownerType AND ownerId = :ownerId AND deletedAt IS NULL " +
            "ORDER BY dateEpochDay DESC"
    )
    fun observeNotes(ownerType: OwnerType, ownerId: String): Flow<List<NoteEntity>>
}
