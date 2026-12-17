package com.farmbook.app.data.repository

import com.farmbook.app.data.local.dao.FishDao
import com.farmbook.app.data.local.entity.toDomain
import com.farmbook.app.data.local.entity.toEntity
import com.farmbook.app.domain.formulas.FishFormulas
import com.farmbook.app.domain.model.Cycle
import com.farmbook.app.domain.model.FishSampling
import com.farmbook.app.domain.model.Pond
import com.farmbook.app.domain.model.SafeRange
import com.farmbook.app.domain.model.Stocking
import com.farmbook.app.domain.repository.FishRepository
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

@Singleton
class RoomFishRepository @Inject constructor(private val dao: FishDao) : FishRepository {

    override fun observePonds(projectId: String): Flow<List<Pond>> =
        dao.observePonds(projectId).map { list -> list.map { it.toDomain() } }

    override fun observePond(pondId: String): Flow<Pond?> = dao.observePond(pondId).map { it?.toDomain() }

    override suspend fun savePond(pond: Pond) {
        dao.upsertPond(pond.copy(updatedAt = System.currentTimeMillis()).toEntity())
    }

    override fun observeProjectCycles(projectId: String): Flow<List<Cycle>> =
        dao.observeProjectCycles(projectId).map { list -> list.map { it.toDomain() } }

    override fun observePondCycles(pondId: String): Flow<List<Cycle>> =
        dao.observePondCycles(pondId).map { list -> list.map { it.toDomain() } }

    override suspend fun saveCycle(cycle: Cycle) {
        dao.upsertCycle(cycle.copy(updatedAt = System.currentTimeMillis()).toEntity())
    }

    override fun observeProjectStockings(projectId: String): Flow<List<Stocking>> =
        dao.observeProjectStockings(projectId).map { list -> list.map { it.toDomain() } }

    override fun observeCycleStockings(cycleId: String): Flow<List<Stocking>> =
        dao.observeCycleStockings(cycleId).map { list -> list.map { it.toDomain() } }

    override suspend fun saveStocking(stocking: Stocking) {
        dao.upsertStocking(stocking.copy(updatedAt = System.currentTimeMillis()).toEntity())
    }

    override fun observeProjectSamplings(projectId: String): Flow<List<FishSampling>> =
        dao.observeProjectSamplings(projectId).map { list -> list.map { it.toDomain() } }

    override fun observeCycleSamplings(cycleId: String): Flow<List<FishSampling>> =
        dao.observeCycleSamplings(cycleId).map { list -> list.map { it.toDomain() } }

    override suspend fun saveSampling(sampling: FishSampling) {
        dao.upsertSampling(sampling.copy(updatedAt = System.currentTimeMillis()).toEntity())
    }

    override fun observeSafeRanges(): Flow<List<SafeRange>> =
        dao.observeSafeRanges().map { list -> list.map { it.toDomain() } }

    override suspend fun ensureDefaultSafeRanges() {
        if (dao.countSafeRanges() == 0) {
            dao.upsertSafeRanges(FishFormulas.defaultSafeRanges().map { it.toEntity() })
        }
    }
}
