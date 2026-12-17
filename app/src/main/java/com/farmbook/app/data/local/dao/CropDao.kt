package com.farmbook.app.data.local.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import com.farmbook.app.data.local.entity.CropActivityEntity
import com.farmbook.app.data.local.entity.CropCycleEntity
import com.farmbook.app.data.local.entity.PlotEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface CropDao {
    @Query("SELECT * FROM plots WHERE projectId = :projectId AND deletedAt IS NULL ORDER BY name ASC")
    fun observePlots(projectId: String): Flow<List<PlotEntity>>

    @Query("SELECT * FROM plots WHERE id = :plotId AND deletedAt IS NULL LIMIT 1")
    fun observePlotById(plotId: String): Flow<PlotEntity?>

    @Upsert
    suspend fun upsertPlot(plot: PlotEntity)

    @Query("UPDATE plots SET deletedAt = :now, updatedAt = :now WHERE id = :plotId")
    suspend fun softDeletePlot(plotId: String, now: Long)

    @Query(
        "SELECT c.* FROM crop_cycles c INNER JOIN plots p ON c.plotId = p.id " +
            "WHERE p.projectId = :projectId AND p.deletedAt IS NULL AND c.deletedAt IS NULL " +
            "ORDER BY c.sowDateEpochDay DESC, c.createdAt DESC"
    )
    fun observeProjectCycles(projectId: String): Flow<List<CropCycleEntity>>

    @Query(
        "SELECT * FROM crop_cycles WHERE plotId = :plotId AND deletedAt IS NULL " +
            "ORDER BY sowDateEpochDay DESC, createdAt DESC"
    )
    fun observeCyclesForPlot(plotId: String): Flow<List<CropCycleEntity>>

    @Upsert
    suspend fun upsertCycle(cycle: CropCycleEntity)

    @Query(
        "SELECT a.* FROM crop_activities a INNER JOIN crop_cycles c ON a.cycleId = c.id " +
            "INNER JOIN plots p ON c.plotId = p.id " +
            "WHERE p.projectId = :projectId AND p.deletedAt IS NULL AND c.deletedAt IS NULL AND a.deletedAt IS NULL " +
            "ORDER BY a.dateEpochDay DESC, a.createdAt DESC"
    )
    fun observeProjectActivities(projectId: String): Flow<List<CropActivityEntity>>

    @Query(
        "SELECT * FROM crop_activities WHERE cycleId = :cycleId AND deletedAt IS NULL " +
            "ORDER BY dateEpochDay DESC, createdAt DESC"
    )
    fun observeCycleActivities(cycleId: String): Flow<List<CropActivityEntity>>

    @Upsert
    suspend fun upsertActivity(activity: CropActivityEntity)
}
