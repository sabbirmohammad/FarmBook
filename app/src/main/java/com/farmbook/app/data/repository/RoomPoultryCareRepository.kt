package com.farmbook.app.data.repository

import com.farmbook.app.data.local.dao.PoultryCareDao
import com.farmbook.app.data.local.entity.toDomain
import com.farmbook.app.data.local.entity.toEntity
import com.farmbook.app.domain.model.BatchHealthEvent
import com.farmbook.app.domain.model.EggRecord
import com.farmbook.app.domain.repository.PoultryCareRepository
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

@Singleton
class RoomPoultryCareRepository @Inject constructor(private val dao: PoultryCareDao) : PoultryCareRepository {

    override fun observeProjectEggRecords(projectId: String): Flow<List<EggRecord>> =
        dao.observeProjectEggRecords(projectId).map { list -> list.map { it.toDomain() } }

    override fun observeBatchEggRecords(batchId: String): Flow<List<EggRecord>> =
        dao.observeBatchEggRecords(batchId).map { list -> list.map { it.toDomain() } }

    override suspend fun saveEggRecord(record: EggRecord) {
        dao.upsertEggRecord(record.copy(updatedAt = System.currentTimeMillis()).toEntity())
    }

    override fun observeProjectHealthEvents(projectId: String): Flow<List<BatchHealthEvent>> =
        dao.observeProjectHealthEvents(projectId).map { list -> list.map { it.toDomain() } }

    override fun observeBatchHealthEvents(batchId: String): Flow<List<BatchHealthEvent>> =
        dao.observeBatchHealthEvents(batchId).map { list -> list.map { it.toDomain() } }

    override suspend fun saveHealthEvents(events: List<BatchHealthEvent>) {
        val now = System.currentTimeMillis()
        dao.upsertHealthEvents(events.map { it.copy(updatedAt = now).toEntity() })
    }
}
