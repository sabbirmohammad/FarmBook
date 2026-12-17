package com.farmbook.app.data.local.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import com.farmbook.app.data.local.entity.CropHarvestEntity
import com.farmbook.app.data.local.entity.RainfallEntity
import com.farmbook.app.data.local.entity.ScoutingEntity
import com.farmbook.app.data.local.entity.SoilTestEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface CropCareDao {
    @Query(
        "SELECT s.* FROM scoutings s INNER JOIN crop_cycles c ON s.cycleId = c.id " +
            "INNER JOIN plots p ON c.plotId = p.id " +
            "WHERE p.projectId = :projectId AND p.deletedAt IS NULL AND c.deletedAt IS NULL AND s.deletedAt IS NULL " +
            "ORDER BY s.dateEpochDay DESC"
    )
    fun observeProjectScoutings(projectId: String): Flow<List<ScoutingEntity>>

    @Query("SELECT * FROM scoutings WHERE cycleId = :cycleId AND deletedAt IS NULL ORDER BY dateEpochDay DESC")
    fun observeCycleScoutings(cycleId: String): Flow<List<ScoutingEntity>>

    @Upsert
    suspend fun upsertScouting(scouting: ScoutingEntity)

    @Query("SELECT * FROM rainfalls WHERE projectId = :projectId AND deletedAt IS NULL ORDER BY dateEpochDay ASC")
    fun observeProjectRainfalls(projectId: String): Flow<List<RainfallEntity>>

    @Upsert
    suspend fun upsertRainfall(rainfall: RainfallEntity)

    @Query(
        "SELECT t.* FROM soil_tests t INNER JOIN plots p ON t.plotId = p.id " +
            "WHERE p.projectId = :projectId AND p.deletedAt IS NULL AND t.deletedAt IS NULL " +
            "ORDER BY t.dateEpochDay DESC"
    )
    fun observeProjectSoilTests(projectId: String): Flow<List<SoilTestEntity>>

    @Query("SELECT * FROM soil_tests WHERE plotId = :plotId AND deletedAt IS NULL ORDER BY dateEpochDay DESC")
    fun observePlotSoilTests(plotId: String): Flow<List<SoilTestEntity>>

    @Upsert
    suspend fun upsertSoilTest(test: SoilTestEntity)

    @Query(
        "SELECT h.* FROM crop_harvests h INNER JOIN crop_cycles c ON h.cycleId = c.id " +
            "INNER JOIN plots p ON c.plotId = p.id " +
            "WHERE p.projectId = :projectId AND p.deletedAt IS NULL AND c.deletedAt IS NULL AND h.deletedAt IS NULL " +
            "ORDER BY h.dateEpochDay DESC"
    )
    fun observeProjectHarvests(projectId: String): Flow<List<CropHarvestEntity>>

    @Query("SELECT * FROM crop_harvests WHERE cycleId = :cycleId AND deletedAt IS NULL ORDER BY dateEpochDay DESC")
    fun observeCycleHarvests(cycleId: String): Flow<List<CropHarvestEntity>>

    @Upsert
    suspend fun upsertHarvest(harvest: CropHarvestEntity)
}
