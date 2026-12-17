package com.farmbook.app.domain.repository

import com.farmbook.app.domain.model.Cycle
import com.farmbook.app.domain.model.FishSampling
import com.farmbook.app.domain.model.Pond
import com.farmbook.app.domain.model.SafeRange
import com.farmbook.app.domain.model.Stocking
import kotlinx.coroutines.flow.Flow

interface FishRepository {
    fun observePonds(projectId: String): Flow<List<Pond>>
    fun observePond(pondId: String): Flow<Pond?>
    suspend fun savePond(pond: Pond)

    fun observeProjectCycles(projectId: String): Flow<List<Cycle>>
    fun observePondCycles(pondId: String): Flow<List<Cycle>>
    suspend fun saveCycle(cycle: Cycle)

    fun observeProjectStockings(projectId: String): Flow<List<Stocking>>
    fun observeCycleStockings(cycleId: String): Flow<List<Stocking>>
    suspend fun saveStocking(stocking: Stocking)

    fun observeProjectSamplings(projectId: String): Flow<List<FishSampling>>
    fun observeCycleSamplings(cycleId: String): Flow<List<FishSampling>>
    suspend fun saveSampling(sampling: FishSampling)

    fun observeSafeRanges(): Flow<List<SafeRange>>
    suspend fun ensureDefaultSafeRanges()
}
