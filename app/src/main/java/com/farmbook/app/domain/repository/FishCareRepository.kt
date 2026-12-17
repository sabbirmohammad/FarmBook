package com.farmbook.app.domain.repository

import com.farmbook.app.domain.model.FishFeedLog
import com.farmbook.app.domain.model.FishHarvest
import com.farmbook.app.domain.model.PondEvent
import com.farmbook.app.domain.model.WaterQuality
import kotlinx.coroutines.flow.Flow

interface FishCareRepository {
    fun observeProjectWaterQualities(projectId: String): Flow<List<WaterQuality>>
    fun observePondWaterQualities(pondId: String): Flow<List<WaterQuality>>
    suspend fun saveWaterQuality(water: WaterQuality)

    fun observeProjectFeedLogs(projectId: String): Flow<List<FishFeedLog>>
    fun observeCycleFeedLogs(cycleId: String): Flow<List<FishFeedLog>>
    suspend fun saveFeedLog(log: FishFeedLog)

    fun observeProjectEvents(projectId: String): Flow<List<PondEvent>>
    fun observeCycleEvents(cycleId: String): Flow<List<PondEvent>>
    suspend fun savePondEvent(event: PondEvent)

    fun observeProjectHarvests(projectId: String): Flow<List<FishHarvest>>
    fun observeCycleHarvests(cycleId: String): Flow<List<FishHarvest>>
    suspend fun saveHarvest(harvest: FishHarvest)
}
