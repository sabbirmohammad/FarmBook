package com.farmbook.app.domain.repository

import com.farmbook.app.domain.model.Batch
import com.farmbook.app.domain.model.BatchDaily
import com.farmbook.app.domain.model.BatchWeighing
import com.farmbook.app.domain.model.House
import com.farmbook.app.domain.model.StandardCurve
import java.time.LocalDate
import kotlinx.coroutines.flow.Flow

interface PoultryRepository {
    fun observeHouses(projectId: String): Flow<List<House>>
    suspend fun saveHouse(house: House)

    fun observeBatches(projectId: String): Flow<List<Batch>>
    fun observeBatch(batchId: String): Flow<Batch?>
    suspend fun saveBatch(batch: Batch)

    fun observeProjectDailies(projectId: String): Flow<List<BatchDaily>>
    fun observeBatchDailies(batchId: String): Flow<List<BatchDaily>>
    suspend fun getDailyForDate(batchId: String, date: LocalDate): BatchDaily?
    suspend fun saveDaily(daily: BatchDaily)

    fun observeProjectWeighings(projectId: String): Flow<List<BatchWeighing>>
    fun observeBatchWeighings(batchId: String): Flow<List<BatchWeighing>>
    suspend fun saveWeighing(weighing: BatchWeighing)

    fun observeStandardCurves(): Flow<List<StandardCurve>>
    fun observeStandardCurvesForProject(projectId: String): Flow<List<StandardCurve>>
    suspend fun saveStandardCurves(curves: List<StandardCurve>)
    suspend fun saveProjectStandardCurve(projectId: String, curve: StandardCurve)
    suspend fun ensureDefaultStandardCurves()
}
