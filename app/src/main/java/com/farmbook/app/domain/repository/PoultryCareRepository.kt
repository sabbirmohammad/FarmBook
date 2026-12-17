package com.farmbook.app.domain.repository

import com.farmbook.app.domain.model.BatchHealthEvent
import com.farmbook.app.domain.model.EggRecord
import kotlinx.coroutines.flow.Flow

interface PoultryCareRepository {
    fun observeProjectEggRecords(projectId: String): Flow<List<EggRecord>>
    fun observeBatchEggRecords(batchId: String): Flow<List<EggRecord>>
    suspend fun saveEggRecord(record: EggRecord)

    fun observeProjectHealthEvents(projectId: String): Flow<List<BatchHealthEvent>>
    fun observeBatchHealthEvents(batchId: String): Flow<List<BatchHealthEvent>>
    suspend fun saveHealthEvents(events: List<BatchHealthEvent>)
}
