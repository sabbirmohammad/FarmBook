package com.farmbook.app.data.repository

import com.farmbook.app.data.local.dao.CropCareDao
import com.farmbook.app.data.local.entity.toDomain
import com.farmbook.app.data.local.entity.toEntity
import com.farmbook.app.domain.model.CropHarvest
import com.farmbook.app.domain.model.Rainfall
import com.farmbook.app.domain.model.Scouting
import com.farmbook.app.domain.model.SoilTest
import com.farmbook.app.domain.repository.CropCareRepository
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

@Singleton
class RoomCropCareRepository @Inject constructor(private val dao: CropCareDao) : CropCareRepository {

    override fun observeProjectScoutings(projectId: String): Flow<List<Scouting>> =
        dao.observeProjectScoutings(projectId).map { list -> list.map { it.toDomain() } }

    override fun observeCycleScoutings(cycleId: String): Flow<List<Scouting>> =
        dao.observeCycleScoutings(cycleId).map { list -> list.map { it.toDomain() } }

    override suspend fun saveScouting(scouting: Scouting) {
        dao.upsertScouting(scouting.copy(updatedAt = System.currentTimeMillis()).toEntity())
    }

    override fun observeProjectRainfalls(projectId: String): Flow<List<Rainfall>> =
        dao.observeProjectRainfalls(projectId).map { list -> list.map { it.toDomain() } }

    override suspend fun saveRainfall(rainfall: Rainfall) {
        dao.upsertRainfall(rainfall.copy(updatedAt = System.currentTimeMillis()).toEntity())
    }

    override fun observeProjectSoilTests(projectId: String): Flow<List<SoilTest>> =
        dao.observeProjectSoilTests(projectId).map { list -> list.map { it.toDomain() } }

    override fun observePlotSoilTests(plotId: String): Flow<List<SoilTest>> =
        dao.observePlotSoilTests(plotId).map { list -> list.map { it.toDomain() } }

    override suspend fun saveSoilTest(test: SoilTest) {
        dao.upsertSoilTest(test.copy(updatedAt = System.currentTimeMillis()).toEntity())
    }

    override fun observeProjectHarvests(projectId: String): Flow<List<CropHarvest>> =
        dao.observeProjectHarvests(projectId).map { list -> list.map { it.toDomain() } }

    override fun observeCycleHarvests(cycleId: String): Flow<List<CropHarvest>> =
        dao.observeCycleHarvests(cycleId).map { list -> list.map { it.toDomain() } }

    override suspend fun saveHarvest(harvest: CropHarvest) {
        dao.upsertHarvest(harvest.copy(updatedAt = System.currentTimeMillis()).toEntity())
    }
}
