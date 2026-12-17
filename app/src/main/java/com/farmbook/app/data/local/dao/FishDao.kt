package com.farmbook.app.data.local.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import com.farmbook.app.data.local.entity.CycleEntity
import com.farmbook.app.data.local.entity.FishSamplingEntity
import com.farmbook.app.data.local.entity.PondEntity
import com.farmbook.app.data.local.entity.SafeRangeEntity
import com.farmbook.app.data.local.entity.StockingEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface FishDao {
    @Query("SELECT * FROM ponds WHERE projectId = :projectId AND deletedAt IS NULL ORDER BY name ASC")
    fun observePonds(projectId: String): Flow<List<PondEntity>>

    @Query("SELECT * FROM ponds WHERE id = :pondId AND deletedAt IS NULL LIMIT 1")
    fun observePond(pondId: String): Flow<PondEntity?>

    @Upsert
    suspend fun upsertPond(pond: PondEntity)

    @Query(
        "SELECT c.* FROM cycles c INNER JOIN ponds p ON c.pondId = p.id " +
            "WHERE p.projectId = :projectId AND p.deletedAt IS NULL AND c.deletedAt IS NULL " +
            "ORDER BY c.startDateEpochDay DESC"
    )
    fun observeProjectCycles(projectId: String): Flow<List<CycleEntity>>

    @Query("SELECT * FROM cycles WHERE pondId = :pondId AND deletedAt IS NULL ORDER BY startDateEpochDay DESC")
    fun observePondCycles(pondId: String): Flow<List<CycleEntity>>

    @Upsert
    suspend fun upsertCycle(cycle: CycleEntity)

    @Query(
        "SELECT s.* FROM stockings s INNER JOIN cycles c ON s.cycleId = c.id " +
            "INNER JOIN ponds p ON c.pondId = p.id " +
            "WHERE p.projectId = :projectId AND p.deletedAt IS NULL AND c.deletedAt IS NULL AND s.deletedAt IS NULL"
    )
    fun observeProjectStockings(projectId: String): Flow<List<StockingEntity>>

    @Query("SELECT * FROM stockings WHERE cycleId = :cycleId AND deletedAt IS NULL ORDER BY dateEpochDay ASC")
    fun observeCycleStockings(cycleId: String): Flow<List<StockingEntity>>

    @Upsert
    suspend fun upsertStocking(stocking: StockingEntity)

    @Query(
        "SELECT f.* FROM fish_samplings f INNER JOIN cycles c ON f.cycleId = c.id " +
            "INNER JOIN ponds p ON c.pondId = p.id " +
            "WHERE p.projectId = :projectId AND p.deletedAt IS NULL AND c.deletedAt IS NULL AND f.deletedAt IS NULL " +
            "ORDER BY f.dateEpochDay ASC"
    )
    fun observeProjectSamplings(projectId: String): Flow<List<FishSamplingEntity>>

    @Query("SELECT * FROM fish_samplings WHERE cycleId = :cycleId AND deletedAt IS NULL ORDER BY dateEpochDay ASC")
    fun observeCycleSamplings(cycleId: String): Flow<List<FishSamplingEntity>>

    @Upsert
    suspend fun upsertSampling(sampling: FishSamplingEntity)

    @Query("SELECT * FROM safe_ranges WHERE deletedAt IS NULL")
    fun observeSafeRanges(): Flow<List<SafeRangeEntity>>

    @Query("SELECT COUNT(*) FROM safe_ranges WHERE deletedAt IS NULL")
    suspend fun countSafeRanges(): Int

    @Upsert
    suspend fun upsertSafeRanges(ranges: List<SafeRangeEntity>)
}
