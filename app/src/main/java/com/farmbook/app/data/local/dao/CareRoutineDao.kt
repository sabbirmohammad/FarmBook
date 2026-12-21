package com.farmbook.app.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.farmbook.app.core.designsystem.theme.ProjectModuleType
import com.farmbook.app.data.local.entity.CareRoutineEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface CareRoutineDao {
    @Query("SELECT * FROM care_routines WHERE deletedAt IS NULL ORDER BY active DESC, nextDueAtMillis ASC")
    fun observeAll(): Flow<List<CareRoutineEntity>>

    @Query(
        """
        SELECT * FROM care_routines
        WHERE projectId = :projectId AND deletedAt IS NULL
        ORDER BY active DESC, nextDueAtMillis ASC
        """
    )
    fun observeByProject(projectId: String): Flow<List<CareRoutineEntity>>

    @Query(
        """
        SELECT * FROM care_routines
        WHERE sector = :sector AND deletedAt IS NULL
        ORDER BY active DESC, nextDueAtMillis ASC
        """
    )
    fun observeBySector(sector: ProjectModuleType): Flow<List<CareRoutineEntity>>

    @Query("SELECT * FROM care_routines WHERE active = 1 AND deletedAt IS NULL ORDER BY nextDueAtMillis ASC")
    suspend fun getActiveRoutinesOnce(): List<CareRoutineEntity>

    @Query("SELECT * FROM care_routines WHERE id = :id AND deletedAt IS NULL")
    suspend fun getById(id: String): CareRoutineEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(routine: CareRoutineEntity)

    @Query("UPDATE care_routines SET deletedAt = :deletedAt, active = 0, updatedAt = :deletedAt WHERE id = :id")
    suspend fun softDelete(id: String, deletedAt: Long)
}
