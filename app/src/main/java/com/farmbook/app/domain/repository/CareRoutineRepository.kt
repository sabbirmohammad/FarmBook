package com.farmbook.app.domain.repository

import com.farmbook.app.core.designsystem.theme.ProjectModuleType
import com.farmbook.app.domain.model.CareRoutine
import kotlinx.coroutines.flow.Flow

interface CareRoutineRepository {
    fun observeAll(): Flow<List<CareRoutine>>
    fun observeByProject(projectId: String): Flow<List<CareRoutine>>
    fun observeBySector(sector: ProjectModuleType): Flow<List<CareRoutine>>
    suspend fun getActiveOnce(): List<CareRoutine>
    suspend fun getById(id: String): CareRoutine?
    suspend fun saveRoutine(routine: CareRoutine)
    suspend fun markCompleted(routineId: String, completedAtMillis: Long = System.currentTimeMillis()): CareRoutine?
    suspend fun snooze(routineId: String, newNextDueAtMillis: Long): CareRoutine?
    suspend fun setActive(routineId: String, active: Boolean)
    suspend fun markNotified(routineId: String, notifiedAtMillis: Long)
    suspend fun deleteRoutine(routineId: String)
}
