package com.farmbook.app.data.repository

import android.content.Context
import com.farmbook.app.core.designsystem.theme.ProjectModuleType
import com.farmbook.app.data.local.dao.CareRoutineDao
import com.farmbook.app.data.local.entity.toDomain
import com.farmbook.app.data.local.entity.toEntity
import com.farmbook.app.data.worker.RoutineAlarmScheduler
import com.farmbook.app.domain.formulas.CareRoutineEvaluator
import com.farmbook.app.domain.model.CareRoutine
import com.farmbook.app.domain.repository.CareRoutineRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

@Singleton
class RoomCareRoutineRepository @Inject constructor(
    @ApplicationContext private val context: Context,
    private val dao: CareRoutineDao
) : CareRoutineRepository {

    override fun observeAll(): Flow<List<CareRoutine>> = dao.observeAll().map { list -> list.map { it.toDomain() } }

    override fun observeByProject(projectId: String): Flow<List<CareRoutine>> =
        dao.observeByProject(projectId).map { list -> list.map { it.toDomain() } }

    override fun observeBySector(sector: ProjectModuleType): Flow<List<CareRoutine>> =
        dao.observeBySector(sector).map { list -> list.map { it.toDomain() } }

    override suspend fun getActiveOnce(): List<CareRoutine> = dao.getActiveRoutinesOnce().map { it.toDomain() }

    override suspend fun getById(id: String): CareRoutine? = dao.getById(id)?.toDomain()

    override suspend fun saveRoutine(routine: CareRoutine) {
        val now = System.currentTimeMillis()
        dao.upsert(routine.copy(updatedAt = now).toEntity())
        rescheduleAlarms(now)
    }

    override suspend fun markCompleted(routineId: String, completedAtMillis: Long): CareRoutine? {
        val current = dao.getById(routineId)?.toDomain() ?: return null
        val nextDue = CareRoutineEvaluator.computeNextDueAfterCompletion(current, completedAtMillis)
        val updated = current.copy(
            lastCompletedAtMillis = completedAtMillis,
            lastNotifiedAtMillis = null,
            nextDueAtMillis = nextDue,
            updatedAt = completedAtMillis
        )
        dao.upsert(updated.toEntity())
        rescheduleAlarms(completedAtMillis)
        return updated
    }

    override suspend fun snooze(routineId: String, newNextDueAtMillis: Long): CareRoutine? {
        val current = dao.getById(routineId)?.toDomain() ?: return null
        val now = System.currentTimeMillis()
        val updated = current.copy(
            nextDueAtMillis = newNextDueAtMillis,
            lastNotifiedAtMillis = null,
            updatedAt = now
        )
        dao.upsert(updated.toEntity())
        rescheduleAlarms(now)
        return updated
    }

    override suspend fun setActive(routineId: String, active: Boolean) {
        val current = dao.getById(routineId)?.toDomain() ?: return
        val now = System.currentTimeMillis()
        dao.upsert(current.copy(active = active, updatedAt = now).toEntity())
        rescheduleAlarms(now)
    }

    override suspend fun markNotified(routineId: String, notifiedAtMillis: Long) {
        val current = dao.getById(routineId)?.toDomain() ?: return
        dao.upsert(current.copy(lastNotifiedAtMillis = notifiedAtMillis, updatedAt = notifiedAtMillis).toEntity())
    }

    override suspend fun deleteRoutine(routineId: String) {
        val now = System.currentTimeMillis()
        dao.softDelete(routineId, now)
        rescheduleAlarms(now)
    }

    private suspend fun rescheduleAlarms(nowMillis: Long) {
        val active = getActiveOnce()
        RoutineAlarmScheduler.syncNextAlarm(context, active, nowMillis)
    }
}
