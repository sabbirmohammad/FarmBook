package com.farmbook.app.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.farmbook.app.data.local.entity.AnimalEntity
import com.farmbook.app.data.local.entity.AnimalWeightEntity
import com.farmbook.app.data.local.entity.BreedingEventEntity
import com.farmbook.app.data.local.entity.FeedLogEntity
import com.farmbook.app.data.local.entity.HealthEventEntity
import com.farmbook.app.data.local.entity.MilkRecordEntity
import com.farmbook.app.data.local.entity.TargetCurveEntity
import com.farmbook.app.domain.model.AnimalStatus
import kotlinx.coroutines.flow.Flow

data class AnimalLastWeighedRow(val animalId: String, val lastDateEpochDay: Long?)

@Dao
interface AnimalDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAnimal(animal: AnimalEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAnimals(animals: List<AnimalEntity>)

    @Query("SELECT * FROM animals WHERE projectId = :projectId AND deletedAt IS NULL ORDER BY tag ASC")
    fun observeAnimals(projectId: String): Flow<List<AnimalEntity>>

    @Query("SELECT * FROM animals WHERE id = :animalId AND deletedAt IS NULL")
    fun observeAnimal(animalId: String): Flow<AnimalEntity?>

    @Query("SELECT * FROM animals WHERE id = :animalId AND deletedAt IS NULL")
    suspend fun getAnimal(animalId: String): AnimalEntity?

    @Query("SELECT * FROM animals WHERE (damId = :animalId OR sireId = :animalId) AND deletedAt IS NULL")
    fun observeOffspring(animalId: String): Flow<List<AnimalEntity>>

    @Query("UPDATE animals SET deletedAt = :deletedAt, updatedAt = :deletedAt WHERE id = :animalId")
    suspend fun softDeleteAnimal(animalId: String, deletedAt: Long)

    @Query(
        "SELECT a.id AS animalId, MAX(w.dateEpochDay) AS lastDateEpochDay " +
            "FROM animals a LEFT JOIN animal_weights w ON w.animalId = a.id AND w.deletedAt IS NULL " +
            "WHERE a.projectId = :projectId AND a.status = :activeStatus AND a.deletedAt IS NULL " +
            "GROUP BY a.id " +
            "HAVING lastDateEpochDay IS NULL OR lastDateEpochDay < :cutoffEpochDay"
    )
    fun observeOverdueAnimals(
        projectId: String,
        cutoffEpochDay: Long,
        activeStatus: AnimalStatus = AnimalStatus.ACTIVE
    ): Flow<List<AnimalLastWeighedRow>>
}

@Dao
interface WeightMilkDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertWeight(weight: AnimalWeightEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertWeights(weights: List<AnimalWeightEntity>)

    @Query(
        "SELECT * FROM animal_weights WHERE animalId = :animalId AND deletedAt IS NULL " +
            "ORDER BY dateEpochDay ASC, recordedAtMillis ASC"
    )
    fun observeWeightHistory(animalId: String): Flow<List<AnimalWeightEntity>>

    @Query(
        "SELECT * FROM animal_weights WHERE animalId = :animalId AND deletedAt IS NULL " +
            "ORDER BY dateEpochDay ASC, recordedAtMillis ASC"
    )
    suspend fun getWeightHistory(animalId: String): List<AnimalWeightEntity>

    @Query(
        "SELECT * FROM animal_weights WHERE animalId = :animalId AND deletedAt IS NULL " +
            "ORDER BY dateEpochDay DESC, recordedAtMillis DESC LIMIT 2"
    )
    fun observeLatestTwoWeights(animalId: String): Flow<List<AnimalWeightEntity>>

    @Query(
        "SELECT * FROM animal_weights WHERE animalId = :animalId AND deletedAt IS NULL " +
            "ORDER BY dateEpochDay DESC, recordedAtMillis DESC LIMIT 2"
    )
    suspend fun getLatestTwoWeights(animalId: String): List<AnimalWeightEntity>

    @Query(
        "SELECT w.* FROM animal_weights w INNER JOIN animals a ON w.animalId = a.id " +
            "WHERE a.projectId = :projectId AND a.deletedAt IS NULL AND w.deletedAt IS NULL " +
            "ORDER BY w.dateEpochDay ASC, w.recordedAtMillis ASC"
    )
    fun observeProjectWeights(projectId: String): Flow<List<AnimalWeightEntity>>

    @Query("UPDATE animal_weights SET deletedAt = :deletedAt, updatedAt = :deletedAt WHERE id = :weightId")
    suspend fun softDeleteWeight(weightId: String, deletedAt: Long)

    @Query("UPDATE animal_weights SET deletedAt = NULL, updatedAt = :updatedAt WHERE id = :weightId")
    suspend fun restoreWeight(weightId: String, updatedAt: Long)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMilkRecord(record: MilkRecordEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMilkRecords(records: List<MilkRecordEntity>)

    @Query(
        "SELECT m.* FROM milk_records m INNER JOIN animals a ON m.animalId = a.id " +
            "WHERE a.projectId = :projectId AND a.deletedAt IS NULL AND m.deletedAt IS NULL " +
            "ORDER BY m.dateEpochDay DESC"
    )
    fun observeProjectMilkRecords(projectId: String): Flow<List<MilkRecordEntity>>

    @Query("SELECT * FROM milk_records WHERE animalId = :animalId AND deletedAt IS NULL ORDER BY dateEpochDay DESC")
    fun observeAnimalMilkRecords(animalId: String): Flow<List<MilkRecordEntity>>

    @Query("UPDATE milk_records SET deletedAt = :deletedAt, updatedAt = :deletedAt WHERE id = :recordId")
    suspend fun softDeleteMilkRecord(recordId: String, deletedAt: Long)
}

@Dao
interface CowEventDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertBreedingEvent(event: BreedingEventEntity)

    @Query(
        "SELECT b.* FROM breeding_events b INNER JOIN animals a ON b.animalId = a.id " +
            "WHERE a.projectId = :projectId AND a.deletedAt IS NULL AND b.deletedAt IS NULL " +
            "ORDER BY b.dateEpochDay DESC"
    )
    fun observeProjectBreedingEvents(projectId: String): Flow<List<BreedingEventEntity>>

    @Query("SELECT * FROM breeding_events WHERE animalId = :animalId AND deletedAt IS NULL ORDER BY dateEpochDay DESC")
    fun observeAnimalBreedingEvents(animalId: String): Flow<List<BreedingEventEntity>>

    @Query("UPDATE breeding_events SET deletedAt = :deletedAt, updatedAt = :deletedAt WHERE id = :eventId")
    suspend fun softDeleteBreedingEvent(eventId: String, deletedAt: Long)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertHealthEvent(event: HealthEventEntity)

    @Query(
        "SELECT h.* FROM health_events h INNER JOIN animals a ON h.animalId = a.id " +
            "WHERE a.projectId = :projectId AND a.deletedAt IS NULL AND h.deletedAt IS NULL " +
            "ORDER BY h.dateEpochDay DESC"
    )
    fun observeProjectHealthEvents(projectId: String): Flow<List<HealthEventEntity>>

    @Query("SELECT * FROM health_events WHERE animalId = :animalId AND deletedAt IS NULL ORDER BY dateEpochDay DESC")
    fun observeAnimalHealthEvents(animalId: String): Flow<List<HealthEventEntity>>

    @Query("UPDATE health_events SET deletedAt = :deletedAt, updatedAt = :deletedAt WHERE id = :eventId")
    suspend fun softDeleteHealthEvent(eventId: String, deletedAt: Long)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertFeedLog(log: FeedLogEntity)

    @Query("SELECT * FROM feed_logs WHERE projectId = :projectId AND deletedAt IS NULL ORDER BY dateEpochDay DESC")
    fun observeProjectFeedLogs(projectId: String): Flow<List<FeedLogEntity>>

    @Query("UPDATE feed_logs SET deletedAt = :deletedAt, updatedAt = :deletedAt WHERE id = :logId")
    suspend fun softDeleteFeedLog(logId: String, deletedAt: Long)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTargetCurves(curves: List<TargetCurveEntity>)

    @Query(
        "SELECT * FROM target_curves WHERE projectId = :projectId AND deletedAt IS NULL " +
            "ORDER BY breedOrMode ASC, ageMonths ASC"
    )
    fun observeTargetCurves(projectId: String): Flow<List<TargetCurveEntity>>
}
