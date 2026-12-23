package com.farmbook.app.data.repository

import com.farmbook.app.data.local.dao.PoultryDao
import com.farmbook.app.data.local.entity.toDomain
import com.farmbook.app.data.local.entity.toEntity
import com.farmbook.app.domain.formulas.PoultryFormulas
import com.farmbook.app.domain.model.Batch
import com.farmbook.app.domain.model.BatchDaily
import com.farmbook.app.domain.model.BatchWeighing
import com.farmbook.app.domain.model.House
import com.farmbook.app.domain.model.StandardCurve
import com.farmbook.app.domain.repository.PoultryRepository
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

@Singleton
class RoomPoultryRepository @Inject constructor(private val dao: PoultryDao) : PoultryRepository {

    override fun observeHouses(projectId: String): Flow<List<House>> =
        dao.observeHouses(projectId).map { list -> list.map { it.toDomain() } }

    override suspend fun saveHouse(house: House) {
        dao.upsertHouse(house.copy(updatedAt = System.currentTimeMillis()).toEntity())
    }

    override fun observeBatches(projectId: String): Flow<List<Batch>> =
        dao.observeBatches(projectId).map { list -> list.map { it.toDomain() } }

    override fun observeBatch(batchId: String): Flow<Batch?> = dao.observeBatch(batchId).map { it?.toDomain() }

    override suspend fun saveBatch(batch: Batch) {
        dao.upsertBatch(batch.copy(updatedAt = System.currentTimeMillis()).toEntity())
    }

    override fun observeProjectDailies(projectId: String): Flow<List<BatchDaily>> =
        dao.observeProjectDailies(projectId).map { list -> list.map { it.toDomain() } }

    override fun observeBatchDailies(batchId: String): Flow<List<BatchDaily>> =
        dao.observeBatchDailies(batchId).map { list -> list.map { it.toDomain() } }

    override suspend fun getDailyForDate(batchId: String, date: LocalDate): BatchDaily? =
        dao.getDailyForDate(batchId, date.toEpochDay())?.toDomain()

    override suspend fun saveDaily(daily: BatchDaily) {
        dao.upsertDaily(daily.copy(updatedAt = System.currentTimeMillis()).toEntity())
    }

    override fun observeProjectWeighings(projectId: String): Flow<List<BatchWeighing>> =
        dao.observeProjectWeighings(projectId).map { list -> list.map { it.toDomain() } }

    override fun observeBatchWeighings(batchId: String): Flow<List<BatchWeighing>> =
        dao.observeBatchWeighings(batchId).map { list -> list.map { it.toDomain() } }

    override suspend fun saveWeighing(weighing: BatchWeighing) {
        dao.upsertWeighing(weighing.copy(updatedAt = System.currentTimeMillis()).toEntity())
    }

    override fun observeStandardCurves(): Flow<List<StandardCurve>> =
        dao.observeStandardCurves().map { list -> list.map { it.toDomain() } }

    override fun observeStandardCurvesForProject(projectId: String): Flow<List<StandardCurve>> =
        dao.observeProjectStandardCurves(projectId).map { entities ->
            val domain = entities.map { it.toDomain() }
            val defaults = domain.filter { it.projectId == null }.ifEmpty { PoultryFormulas.defaultStandardCurves() }
            val overridesByKey = domain.filter { it.projectId == projectId }
                .associateBy { Triple(it.strain.lowercase(), it.birdType, it.dayOrWeek) }
            val merged = defaults.map { base ->
                overridesByKey[Triple(base.strain.lowercase(), base.birdType, base.dayOrWeek)] ?: base
            }
            val customKeys = merged.map { Triple(it.strain.lowercase(), it.birdType, it.dayOrWeek) }.toSet()
            val extras = domain.filter {
                it.projectId == projectId && Triple(it.strain.lowercase(), it.birdType, it.dayOrWeek) !in customKeys
            }
            (merged + extras).sortedWith(compareBy({ it.strain }, { it.dayOrWeek }))
        }

    override suspend fun saveStandardCurves(curves: List<StandardCurve>) {
        val now = System.currentTimeMillis()
        dao.upsertStandardCurves(curves.map { it.copy(updatedAt = now).toEntity() })
    }

    override suspend fun saveProjectStandardCurve(projectId: String, curve: StandardCurve) {
        val now = System.currentTimeMillis()
        val slug = curve.strain.lowercase().replace(Regex("[^a-z0-9]+"), "-").trim('-')
        val id = "std-$projectId-$slug-${curve.birdType.name.lowercase()}-${curve.dayOrWeek}"
        val scoped = curve.copy(
            id = id,
            projectId = projectId,
            updatedAt = now
        )
        dao.upsertStandardCurves(listOf(scoped.toEntity()))
    }

    override suspend fun ensureDefaultStandardCurves() {
        if (dao.countStandardCurves() == 0) {
            dao.upsertStandardCurves(PoultryFormulas.defaultStandardCurves().map { it.toEntity() })
        }
    }
}
