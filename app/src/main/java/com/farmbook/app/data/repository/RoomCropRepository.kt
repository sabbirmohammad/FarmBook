package com.farmbook.app.data.repository

import com.farmbook.app.data.local.dao.CropDao
import com.farmbook.app.data.local.entity.toDomain
import com.farmbook.app.data.local.entity.toEntity
import com.farmbook.app.domain.model.CropActivity
import com.farmbook.app.domain.model.CropCycle
import com.farmbook.app.domain.model.Plot
import com.farmbook.app.domain.repository.CropRepository
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

@Singleton
class RoomCropRepository @Inject constructor(private val dao: CropDao) : CropRepository {

    override fun observePlots(projectId: String): Flow<List<Plot>> =
        dao.observePlots(projectId).map { list -> list.map { it.toDomain() } }

    override fun observePlotById(plotId: String): Flow<Plot?> = dao.observePlotById(plotId).map { it?.toDomain() }

    override suspend fun savePlot(plot: Plot) {
        dao.upsertPlot(plot.copy(updatedAt = System.currentTimeMillis()).toEntity())
    }

    override suspend fun softDeletePlot(plotId: String, now: Long) {
        dao.softDeletePlot(plotId, now)
    }

    override fun observeProjectCycles(projectId: String): Flow<List<CropCycle>> =
        dao.observeProjectCycles(projectId).map { list -> list.map { it.toDomain() } }

    override fun observeCyclesForPlot(plotId: String): Flow<List<CropCycle>> =
        dao.observeCyclesForPlot(plotId).map { list -> list.map { it.toDomain() } }

    override suspend fun saveCycle(cycle: CropCycle) {
        dao.upsertCycle(cycle.copy(updatedAt = System.currentTimeMillis()).toEntity())
    }

    override fun observeProjectActivities(projectId: String): Flow<List<CropActivity>> =
        dao.observeProjectActivities(projectId).map { list -> list.map { it.toDomain() } }

    override fun observeCycleActivities(cycleId: String): Flow<List<CropActivity>> =
        dao.observeCycleActivities(cycleId).map { list -> list.map { it.toDomain() } }

    override suspend fun saveActivity(activity: CropActivity) {
        dao.upsertActivity(activity.copy(updatedAt = System.currentTimeMillis()).toEntity())
    }
}
