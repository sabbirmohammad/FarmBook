package com.farmbook.app.data.repository

import com.farmbook.app.data.local.dao.AnimalDao
import com.farmbook.app.data.local.dao.CowEventDao
import com.farmbook.app.data.local.dao.WeightMilkDao
import com.farmbook.app.data.local.entity.toDomain
import com.farmbook.app.data.local.entity.toEntity
import com.farmbook.app.domain.formulas.FarmFormulas
import com.farmbook.app.domain.model.AdgPoint
import com.farmbook.app.domain.model.Animal
import com.farmbook.app.domain.model.AnimalAdgRank
import com.farmbook.app.domain.model.AnimalStatus
import com.farmbook.app.domain.model.AnimalWeight
import com.farmbook.app.domain.model.LatestTwoWeights
import com.farmbook.app.domain.model.OverdueAnimal
import com.farmbook.app.domain.model.TargetCurve
import com.farmbook.app.domain.repository.CowRepository
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map

@Singleton
class RoomCowRepository @Inject constructor(
    private val animalDao: AnimalDao,
    private val weightMilkDao: WeightMilkDao,
    private val cowEventDao: CowEventDao
) : CowRepository {

    override fun observeAnimals(projectId: String): Flow<List<Animal>> =
        animalDao.observeAnimals(projectId).map { list -> list.map { it.toDomain() } }

    override fun observeAnimal(animalId: String): Flow<Animal?> =
        animalDao.observeAnimal(animalId).map { it?.toDomain() }

    override fun observeOffspring(animalId: String): Flow<List<Animal>> =
        animalDao.observeOffspring(animalId).map { list -> list.map { it.toDomain() } }

    override suspend fun saveAnimal(animal: Animal) {
        animalDao.upsertAnimal(animal.copy(updatedAt = System.currentTimeMillis()).toEntity())
    }

    override suspend fun deleteAnimal(animalId: String) {
        animalDao.softDeleteAnimal(animalId, System.currentTimeMillis())
    }

    override fun observeWeightHistory(animalId: String): Flow<List<AnimalWeight>> =
        weightMilkDao.observeWeightHistory(animalId).map { list -> list.map { it.toDomain() } }

    override fun observeLatestTwoWeights(animalId: String): Flow<LatestTwoWeights> =
        weightMilkDao.observeLatestTwoWeights(animalId).map { list ->
            val latest = list.getOrNull(0)?.toDomain()
            val prev = list.getOrNull(1)?.toDomain()
            if (latest == null) {
                LatestTwoWeights(null, null, null, null, null, null)
            } else if (prev == null) {
                LatestTwoWeights(latest, null, null, null, null, null)
            } else {
                val days = ChronoUnit.DAYS.between(prev.date, latest.date).toInt()
                val delta = latest.weightKg - prev.weightKg
                LatestTwoWeights(
                    latest = latest,
                    previous = prev,
                    deltaKg = delta,
                    deltaPct = FarmFormulas.weightDeltaPct(prev.weightKg, latest.weightKg),
                    daysBetween = days,
                    adgKgPerDay = FarmFormulas.adg(prev.weightKg, latest.weightKg, days)
                )
            }
        }

    override fun observeAdgSeries(animalId: String): Flow<List<AdgPoint>> =
        observeWeightHistory(animalId).map { weights ->
            weights.mapIndexed { index, current ->
                if (index == 0) {
                    AdgPoint(current.date, current.weightKg, null, null)
                } else {
                    val prev = weights[index - 1]
                    val days = ChronoUnit.DAYS.between(prev.date, current.date).toInt()
                    AdgPoint(
                        date = current.date,
                        weightKg = current.weightKg,
                        adgKgPerDay = FarmFormulas.adg(prev.weightKg, current.weightKg, days),
                        daysSincePrevious = days
                    )
                }
            }
        }

    override fun observeHerdAdgRanking(projectId: String): Flow<List<AnimalAdgRank>> = combine(
        observeAnimals(projectId),
        observeProjectWeights(projectId)
    ) { animals, weights ->
        val byAnimal = weights.groupBy { it.animalId }
        animals.filter { it.status == AnimalStatus.ACTIVE }
            .map { animal ->
                val list = byAnimal[animal.id].orEmpty()
                val latest = list.lastOrNull()
                val prev = if (list.size >= 2) list[list.size - 2] else null
                val adg = if (latest != null && prev != null) {
                    val days = ChronoUnit.DAYS.between(prev.date, latest.date).toInt()
                    FarmFormulas.adg(prev.weightKg, latest.weightKg, days)
                } else {
                    null
                }
                AnimalAdgRank(animal, latest, prev, adg)
            }
            .sortedByDescending { it.adgKgPerDay ?: Double.NEGATIVE_INFINITY }
    }

    override fun observeOverdueWeighing(
        projectId: String,
        overdueDays: Int,
        today: LocalDate
    ): Flow<List<OverdueAnimal>> {
        val cutoff = today.minusDays(overdueDays.toLong()).toEpochDay()
        return combine(
            observeAnimals(projectId),
            animalDao.observeOverdueAnimals(projectId, cutoff)
        ) { animals, overdueRows ->
            val animalMap = animals.associateBy { it.id }
            overdueRows.mapNotNull { row ->
                val animal = animalMap[row.animalId] ?: return@mapNotNull null
                val lastDate = row.lastDateEpochDay?.let(LocalDate::ofEpochDay)
                val days = lastDate?.let { ChronoUnit.DAYS.between(it, today).toInt() }
                OverdueAnimal(animal, lastDate, days)
            }
        }
    }

    override fun observeProjectWeights(projectId: String): Flow<List<AnimalWeight>> =
        weightMilkDao.observeProjectWeights(projectId).map { list -> list.map { it.toDomain() } }

    override suspend fun saveWeight(weight: AnimalWeight) {
        weightMilkDao.upsertWeight(weight.copy(updatedAt = System.currentTimeMillis()).toEntity())
    }

    override suspend fun deleteWeight(weightId: String) {
        weightMilkDao.softDeleteWeight(weightId, System.currentTimeMillis())
    }

    override suspend fun restoreWeight(weightId: String) {
        weightMilkDao.restoreWeight(weightId, System.currentTimeMillis())
    }

    override fun observeTargetCurves(projectId: String): Flow<List<TargetCurve>> =
        cowEventDao.observeTargetCurves(projectId).map { list -> list.map { it.toDomain() } }

    override suspend fun saveTargetCurves(curves: List<TargetCurve>) {
        val now = System.currentTimeMillis()
        cowEventDao.upsertTargetCurves(curves.map { it.copy(updatedAt = now).toEntity() })
    }
}
