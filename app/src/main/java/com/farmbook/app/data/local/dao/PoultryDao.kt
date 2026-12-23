package com.farmbook.app.data.local.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import com.farmbook.app.data.local.entity.BatchDailyEntity
import com.farmbook.app.data.local.entity.BatchEntity
import com.farmbook.app.data.local.entity.BatchWeighingEntity
import com.farmbook.app.data.local.entity.HouseEntity
import com.farmbook.app.data.local.entity.StandardCurveEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface PoultryDao {

    @Query("SELECT * FROM houses WHERE projectId = :projectId AND deletedAt IS NULL ORDER BY name ASC")
    fun observeHouses(projectId: String): Flow<List<HouseEntity>>

    @Upsert
    suspend fun upsertHouse(house: HouseEntity)

    @Query(
        "SELECT * FROM batches WHERE projectId = :projectId AND deletedAt IS NULL ORDER BY placementDateEpochDay DESC"
    )
    fun observeBatches(projectId: String): Flow<List<BatchEntity>>

    @Query("SELECT * FROM batches WHERE id = :batchId AND deletedAt IS NULL LIMIT 1")
    fun observeBatch(batchId: String): Flow<BatchEntity?>

    @Upsert
    suspend fun upsertBatch(batch: BatchEntity)

    @Query(
        "SELECT d.* FROM batch_dailies d " +
            "INNER JOIN batches b ON d.batchId = b.id " +
            "WHERE b.projectId = :projectId AND b.deletedAt IS NULL AND d.deletedAt IS NULL " +
            "ORDER BY d.dateEpochDay DESC"
    )
    fun observeProjectDailies(projectId: String): Flow<List<BatchDailyEntity>>

    @Query("SELECT * FROM batch_dailies WHERE batchId = :batchId AND deletedAt IS NULL ORDER BY dateEpochDay ASC")
    fun observeBatchDailies(batchId: String): Flow<List<BatchDailyEntity>>

    @Query(
        "SELECT * FROM batch_dailies " +
            "WHERE batchId = :batchId AND dateEpochDay = :dateEpochDay AND deletedAt IS NULL LIMIT 1"
    )
    suspend fun getDailyForDate(batchId: String, dateEpochDay: Long): BatchDailyEntity?

    @Upsert
    suspend fun upsertDaily(daily: BatchDailyEntity)

    @Query(
        "SELECT w.* FROM batch_weighings w " +
            "INNER JOIN batches b ON w.batchId = b.id " +
            "WHERE b.projectId = :projectId AND b.deletedAt IS NULL AND w.deletedAt IS NULL " +
            "ORDER BY w.dateEpochDay ASC"
    )
    fun observeProjectWeighings(projectId: String): Flow<List<BatchWeighingEntity>>

    @Query("SELECT * FROM batch_weighings WHERE batchId = :batchId AND deletedAt IS NULL ORDER BY dateEpochDay ASC")
    fun observeBatchWeighings(batchId: String): Flow<List<BatchWeighingEntity>>

    @Upsert
    suspend fun upsertWeighing(weighing: BatchWeighingEntity)

    @Query(
        "SELECT * FROM standard_curves WHERE projectId IS NULL AND deletedAt IS NULL " +
            "ORDER BY strain ASC, dayOrWeek ASC"
    )
    fun observeStandardCurves(): Flow<List<StandardCurveEntity>>

    @Query(
        "SELECT * FROM standard_curves " +
            "WHERE (projectId IS NULL OR projectId = :projectId) AND deletedAt IS NULL " +
            "ORDER BY strain ASC, dayOrWeek ASC"
    )
    fun observeProjectStandardCurves(projectId: String): Flow<List<StandardCurveEntity>>

    @Query("SELECT COUNT(*) FROM standard_curves WHERE projectId IS NULL AND deletedAt IS NULL")
    suspend fun countStandardCurves(): Int

    @Upsert
    suspend fun upsertStandardCurves(curves: List<StandardCurveEntity>)
}
