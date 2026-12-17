package com.farmbook.app.domain.repository

import com.farmbook.app.domain.model.AdgPoint
import com.farmbook.app.domain.model.Animal
import com.farmbook.app.domain.model.AnimalAdgRank
import com.farmbook.app.domain.model.AnimalWeight
import com.farmbook.app.domain.model.LatestTwoWeights
import com.farmbook.app.domain.model.OverdueAnimal
import com.farmbook.app.domain.model.TargetCurve
import java.time.LocalDate
import kotlinx.coroutines.flow.Flow

interface CowRepository {
    fun observeAnimals(projectId: String): Flow<List<Animal>>
    fun observeAnimal(animalId: String): Flow<Animal?>
    fun observeOffspring(animalId: String): Flow<List<Animal>>
    suspend fun saveAnimal(animal: Animal)
    suspend fun deleteAnimal(animalId: String)

    fun observeWeightHistory(animalId: String): Flow<List<AnimalWeight>>
    fun observeLatestTwoWeights(animalId: String): Flow<LatestTwoWeights>
    fun observeAdgSeries(animalId: String): Flow<List<AdgPoint>>
    fun observeHerdAdgRanking(projectId: String): Flow<List<AnimalAdgRank>>
    fun observeOverdueWeighing(
        projectId: String,
        overdueDays: Int,
        today: LocalDate = LocalDate.now()
    ): Flow<List<OverdueAnimal>>
    fun observeProjectWeights(projectId: String): Flow<List<AnimalWeight>>
    suspend fun saveWeight(weight: AnimalWeight)
    suspend fun deleteWeight(weightId: String)
    suspend fun restoreWeight(weightId: String)

    fun observeTargetCurves(projectId: String): Flow<List<TargetCurve>>
    suspend fun saveTargetCurves(curves: List<TargetCurve>)
}
