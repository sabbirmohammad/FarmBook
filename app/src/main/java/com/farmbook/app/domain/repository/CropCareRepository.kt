package com.farmbook.app.domain.repository

import com.farmbook.app.domain.model.CropHarvest
import com.farmbook.app.domain.model.Rainfall
import com.farmbook.app.domain.model.Scouting
import com.farmbook.app.domain.model.SoilTest
import kotlinx.coroutines.flow.Flow

interface CropCareRepository {
    fun observeProjectScoutings(projectId: String): Flow<List<Scouting>>
    fun observeCycleScoutings(cycleId: String): Flow<List<Scouting>>
    suspend fun saveScouting(scouting: Scouting)

    fun observeProjectRainfalls(projectId: String): Flow<List<Rainfall>>
    suspend fun saveRainfall(rainfall: Rainfall)

    fun observeProjectSoilTests(projectId: String): Flow<List<SoilTest>>
    fun observePlotSoilTests(plotId: String): Flow<List<SoilTest>>
    suspend fun saveSoilTest(test: SoilTest)

    fun observeProjectHarvests(projectId: String): Flow<List<CropHarvest>>
    fun observeCycleHarvests(cycleId: String): Flow<List<CropHarvest>>
    suspend fun saveHarvest(harvest: CropHarvest)
}
