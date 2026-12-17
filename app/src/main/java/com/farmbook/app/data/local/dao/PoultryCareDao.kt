package com.farmbook.app.data.local.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import com.farmbook.app.data.local.entity.BatchHealthEventEntity
import com.farmbook.app.data.local.entity.EggRecordEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface PoultryCareDao {
    @Query(
        "SELECT e.* FROM egg_records e " +
            "INNER JOIN batches b ON e.batchId = b.id " +
            "WHERE b.projectId = :projectId AND b.deletedAt IS NULL AND e.deletedAt IS NULL " +
            "ORDER BY e.dateEpochDay ASC"
    )
    fun observeProjectEggRecords(projectId: String): Flow<List<EggRecordEntity>>

    @Query("SELECT * FROM egg_records WHERE batchId = :batchId AND deletedAt IS NULL ORDER BY dateEpochDay ASC")
    fun observeBatchEggRecords(batchId: String): Flow<List<EggRecordEntity>>

    @Upsert
    suspend fun upsertEggRecord(record: EggRecordEntity)

    @Query(
        "SELECT h.* FROM batch_health_events h " +
            "INNER JOIN batches b ON h.batchId = b.id " +
            "WHERE b.projectId = :projectId AND b.deletedAt IS NULL AND h.deletedAt IS NULL " +
            "ORDER BY h.dateEpochDay ASC"
    )
    fun observeProjectHealthEvents(projectId: String): Flow<List<BatchHealthEventEntity>>

    @Query(
        "SELECT * FROM batch_health_events " +
            "WHERE batchId = :batchId AND deletedAt IS NULL ORDER BY dateEpochDay ASC"
    )
    fun observeBatchHealthEvents(batchId: String): Flow<List<BatchHealthEventEntity>>

    @Upsert
    suspend fun upsertHealthEvents(events: List<BatchHealthEventEntity>)
}
