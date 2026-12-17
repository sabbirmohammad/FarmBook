package com.farmbook.app.data.repository

import com.farmbook.app.data.local.dao.FishCareDao
import com.farmbook.app.data.local.entity.toDomain
import com.farmbook.app.data.local.entity.toEntity
import com.farmbook.app.domain.model.FishFeedLog
import com.farmbook.app.domain.model.FishHarvest
import com.farmbook.app.domain.model.PondEvent
import com.farmbook.app.domain.model.WaterQuality
import com.farmbook.app.domain.repository.FishCareRepository
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

@Singleton
class RoomFishCareRepository @Inject constructor(private val dao: FishCareDao) : FishCareRepository {

    override fun observeProjectWaterQualities(projectId: String): Flow<List<WaterQuality>> =
        dao.observeProjectWaterQualities(projectId).map { list -> list.map { it.toDomain() } }

    override fun observePondWaterQualities(pondId: String): Flow<List<WaterQuality>> =
        dao.observePondWaterQualities(pondId).map { list -> list.map { it.toDomain() } }

    override suspend fun saveWaterQuality(water: WaterQuality) {
        dao.upsertWaterQuality(water.copy(updatedAt = System.currentTimeMillis()).toEntity())
    }

    override fun observeProjectFeedLogs(projectId: String): Flow<List<FishFeedLog>> =
        dao.observeProjectFeedLogs(projectId).map { list -> list.map { it.toDomain() } }

    override fun observeCycleFeedLogs(cycleId: String): Flow<List<FishFeedLog>> =
        dao.observeCycleFeedLogs(cycleId).map { list -> list.map { it.toDomain() } }

    override suspend fun saveFeedLog(log: FishFeedLog) {
        dao.upsertFeedLog(log.copy(updatedAt = System.currentTimeMillis()).toEntity())
    }

    override fun observeProjectEvents(projectId: String): Flow<List<PondEvent>> =
        dao.observeProjectEvents(projectId).map { list -> list.map { it.toDomain() } }

    override fun observeCycleEvents(cycleId: String): Flow<List<PondEvent>> =
        dao.observeCycleEvents(cycleId).map { list -> list.map { it.toDomain() } }

    override suspend fun savePondEvent(event: PondEvent) {
        dao.upsertPondEvent(event.copy(updatedAt = System.currentTimeMillis()).toEntity())
    }

    override fun observeProjectHarvests(projectId: String): Flow<List<FishHarvest>> =
        dao.observeProjectHarvests(projectId).map { list -> list.map { it.toDomain() } }

    override fun observeCycleHarvests(cycleId: String): Flow<List<FishHarvest>> =
        dao.observeCycleHarvests(cycleId).map { list -> list.map { it.toDomain() } }

    override suspend fun saveHarvest(harvest: FishHarvest) {
        dao.upsertHarvest(harvest.copy(updatedAt = System.currentTimeMillis()).toEntity())
    }
}
