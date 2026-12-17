package com.farmbook.app.data.local.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import com.farmbook.app.data.local.entity.FishFeedLogEntity
import com.farmbook.app.data.local.entity.FishHarvestEntity
import com.farmbook.app.data.local.entity.PondEventEntity
import com.farmbook.app.data.local.entity.WaterQualityEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface FishCareDao {
    @Query(
        "SELECT w.* FROM water_qualities w INNER JOIN ponds p ON w.pondId = p.id " +
            "WHERE p.projectId = :projectId AND p.deletedAt IS NULL AND w.deletedAt IS NULL " +
            "ORDER BY w.dateTimeMillis ASC"
    )
    fun observeProjectWaterQualities(projectId: String): Flow<List<WaterQualityEntity>>

    @Query(
        "SELECT * FROM water_qualities WHERE pondId = :pondId AND deletedAt IS NULL ORDER BY dateTimeMillis ASC"
    )
    fun observePondWaterQualities(pondId: String): Flow<List<WaterQualityEntity>>

    @Upsert
    suspend fun upsertWaterQuality(water: WaterQualityEntity)

    @Query(
        "SELECT l.* FROM fish_feed_logs l INNER JOIN cycles c ON l.cycleId = c.id " +
            "INNER JOIN ponds p ON c.pondId = p.id " +
            "WHERE p.projectId = :projectId AND p.deletedAt IS NULL AND c.deletedAt IS NULL AND l.deletedAt IS NULL " +
            "ORDER BY l.dateEpochDay DESC"
    )
    fun observeProjectFeedLogs(projectId: String): Flow<List<FishFeedLogEntity>>

    @Query("SELECT * FROM fish_feed_logs WHERE cycleId = :cycleId AND deletedAt IS NULL ORDER BY dateEpochDay DESC")
    fun observeCycleFeedLogs(cycleId: String): Flow<List<FishFeedLogEntity>>

    @Upsert
    suspend fun upsertFeedLog(log: FishFeedLogEntity)

    @Query(
        "SELECT e.* FROM pond_events e INNER JOIN cycles c ON e.cycleId = c.id " +
            "INNER JOIN ponds p ON c.pondId = p.id " +
            "WHERE p.projectId = :projectId AND p.deletedAt IS NULL AND c.deletedAt IS NULL AND e.deletedAt IS NULL " +
            "ORDER BY e.dateEpochDay DESC"
    )
    fun observeProjectEvents(projectId: String): Flow<List<PondEventEntity>>

    @Query("SELECT * FROM pond_events WHERE cycleId = :cycleId AND deletedAt IS NULL ORDER BY dateEpochDay DESC")
    fun observeCycleEvents(cycleId: String): Flow<List<PondEventEntity>>

    @Upsert
    suspend fun upsertPondEvent(event: PondEventEntity)

    @Query(
        "SELECT h.* FROM fish_harvests h INNER JOIN cycles c ON h.cycleId = c.id " +
            "INNER JOIN ponds p ON c.pondId = p.id " +
            "WHERE p.projectId = :projectId AND p.deletedAt IS NULL AND c.deletedAt IS NULL AND h.deletedAt IS NULL " +
            "ORDER BY h.dateEpochDay DESC"
    )
    fun observeProjectHarvests(projectId: String): Flow<List<FishHarvestEntity>>

    @Query("SELECT * FROM fish_harvests WHERE cycleId = :cycleId AND deletedAt IS NULL ORDER BY dateEpochDay DESC")
    fun observeCycleHarvests(cycleId: String): Flow<List<FishHarvestEntity>>

    @Upsert
    suspend fun upsertHarvest(harvest: FishHarvestEntity)
}
