package com.farmbook.app.data.repository

import com.farmbook.app.data.local.dao.CowEventDao
import com.farmbook.app.data.local.dao.WeightMilkDao
import com.farmbook.app.data.local.entity.toDomain
import com.farmbook.app.data.local.entity.toEntity
import com.farmbook.app.domain.model.BreedingEvent
import com.farmbook.app.domain.model.FeedLog
import com.farmbook.app.domain.model.HealthEvent
import com.farmbook.app.domain.model.MilkRecord
import com.farmbook.app.domain.repository.CowCareRepository
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

@Singleton
class RoomCowCareRepository @Inject constructor(
    private val weightMilkDao: WeightMilkDao,
    private val cowEventDao: CowEventDao
) : CowCareRepository {

    override fun observeProjectMilkRecords(projectId: String): Flow<List<MilkRecord>> =
        weightMilkDao.observeProjectMilkRecords(projectId).map { list -> list.map { it.toDomain() } }

    override fun observeAnimalMilkRecords(animalId: String): Flow<List<MilkRecord>> =
        weightMilkDao.observeAnimalMilkRecords(animalId).map { list -> list.map { it.toDomain() } }

    override suspend fun saveMilkRecord(record: MilkRecord) {
        weightMilkDao.upsertMilkRecord(record.copy(updatedAt = System.currentTimeMillis()).toEntity())
    }

    override suspend fun saveMilkRecords(records: List<MilkRecord>) {
        val now = System.currentTimeMillis()
        weightMilkDao.upsertMilkRecords(records.map { it.copy(updatedAt = now).toEntity() })
    }

    override suspend fun deleteMilkRecord(recordId: String) {
        weightMilkDao.softDeleteMilkRecord(recordId, System.currentTimeMillis())
    }

    override fun observeProjectBreedingEvents(projectId: String): Flow<List<BreedingEvent>> =
        cowEventDao.observeProjectBreedingEvents(projectId).map { list -> list.map { it.toDomain() } }

    override fun observeAnimalBreedingEvents(animalId: String): Flow<List<BreedingEvent>> =
        cowEventDao.observeAnimalBreedingEvents(animalId).map { list -> list.map { it.toDomain() } }

    override suspend fun saveBreedingEvent(event: BreedingEvent) {
        cowEventDao.upsertBreedingEvent(event.copy(updatedAt = System.currentTimeMillis()).toEntity())
    }

    override suspend fun deleteBreedingEvent(eventId: String) {
        cowEventDao.softDeleteBreedingEvent(eventId, System.currentTimeMillis())
    }

    override fun observeProjectHealthEvents(projectId: String): Flow<List<HealthEvent>> =
        cowEventDao.observeProjectHealthEvents(projectId).map { list -> list.map { it.toDomain() } }

    override fun observeAnimalHealthEvents(animalId: String): Flow<List<HealthEvent>> =
        cowEventDao.observeAnimalHealthEvents(animalId).map { list -> list.map { it.toDomain() } }

    override suspend fun saveHealthEvent(event: HealthEvent) {
        cowEventDao.upsertHealthEvent(event.copy(updatedAt = System.currentTimeMillis()).toEntity())
    }

    override suspend fun deleteHealthEvent(eventId: String) {
        cowEventDao.softDeleteHealthEvent(eventId, System.currentTimeMillis())
    }

    override fun observeProjectFeedLogs(projectId: String): Flow<List<FeedLog>> =
        cowEventDao.observeProjectFeedLogs(projectId).map { list -> list.map { it.toDomain() } }

    override suspend fun saveFeedLog(log: FeedLog) {
        cowEventDao.upsertFeedLog(log.copy(updatedAt = System.currentTimeMillis()).toEntity())
    }

    override suspend fun deleteFeedLog(logId: String) {
        cowEventDao.softDeleteFeedLog(logId, System.currentTimeMillis())
    }
}
