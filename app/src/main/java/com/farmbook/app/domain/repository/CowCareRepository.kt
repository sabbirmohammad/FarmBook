package com.farmbook.app.domain.repository

import com.farmbook.app.domain.model.BreedingEvent
import com.farmbook.app.domain.model.FeedLog
import com.farmbook.app.domain.model.HealthEvent
import com.farmbook.app.domain.model.MilkRecord
import kotlinx.coroutines.flow.Flow

interface CowCareRepository {
    fun observeProjectMilkRecords(projectId: String): Flow<List<MilkRecord>>
    fun observeAnimalMilkRecords(animalId: String): Flow<List<MilkRecord>>
    suspend fun saveMilkRecord(record: MilkRecord)
    suspend fun saveMilkRecords(records: List<MilkRecord>)
    suspend fun deleteMilkRecord(recordId: String)

    fun observeProjectBreedingEvents(projectId: String): Flow<List<BreedingEvent>>
    fun observeAnimalBreedingEvents(animalId: String): Flow<List<BreedingEvent>>
    suspend fun saveBreedingEvent(event: BreedingEvent)
    suspend fun deleteBreedingEvent(eventId: String)

    fun observeProjectHealthEvents(projectId: String): Flow<List<HealthEvent>>
    fun observeAnimalHealthEvents(animalId: String): Flow<List<HealthEvent>>
    suspend fun saveHealthEvent(event: HealthEvent)
    suspend fun deleteHealthEvent(eventId: String)

    fun observeProjectFeedLogs(projectId: String): Flow<List<FeedLog>>
    suspend fun saveFeedLog(log: FeedLog)
    suspend fun deleteFeedLog(logId: String)
}
