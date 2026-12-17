package com.farmbook.app.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.farmbook.app.domain.model.Animal
import com.farmbook.app.domain.model.AnimalMode
import com.farmbook.app.domain.model.AnimalSex
import com.farmbook.app.domain.model.AnimalSource
import com.farmbook.app.domain.model.AnimalStatus
import com.farmbook.app.domain.model.AnimalWeight
import com.farmbook.app.domain.model.BreedingEvent
import com.farmbook.app.domain.model.BreedingEventType
import com.farmbook.app.domain.model.FeedLog
import com.farmbook.app.domain.model.HealthEvent
import com.farmbook.app.domain.model.HealthEventType
import com.farmbook.app.domain.model.MilkRecord
import com.farmbook.app.domain.model.SyncState
import com.farmbook.app.domain.model.TargetCurve
import com.farmbook.app.domain.model.WeightMethod
import java.time.LocalDate

@Entity(
    tableName = "animals",
    foreignKeys = [
        ForeignKey(
            entity = ProjectEntity::class,
            parentColumns = ["id"],
            childColumns = ["projectId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("projectId"), Index("tag"), Index("status"), Index("deletedAt")]
)
data class AnimalEntity(
    @PrimaryKey val id: String,
    val projectId: String,
    val tag: String,
    val name: String?,
    val photoUri: String?,
    val breed: String,
    val sex: AnimalSex,
    val dobEpochDay: Long?,
    val dobEstimated: Boolean,
    val mode: AnimalMode,
    val source: AnimalSource,
    val purchaseDateEpochDay: Long?,
    val purchasePriceMinor: Long?,
    val damId: String?,
    val sireId: String?,
    val groupName: String?,
    val targetWeightKg: Double?,
    val status: AnimalStatus,
    val statusDateEpochDay: Long?,
    val createdAt: Long,
    val updatedAt: Long,
    val deletedAt: Long?,
    val syncState: SyncState,
    val enteredCurrency: String? = null,
    val enteredAmountMinor: Long? = null,
    val fxRateUsed: Double? = null
)

@Entity(
    tableName = "animal_weights",
    foreignKeys = [
        ForeignKey(
            entity = AnimalEntity::class,
            parentColumns = ["id"],
            childColumns = ["animalId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("animalId"), Index("dateEpochDay"), Index("deletedAt")]
)
data class AnimalWeightEntity(
    @PrimaryKey val id: String,
    val animalId: String,
    val dateEpochDay: Long,
    val recordedAtMillis: Long,
    val method: WeightMethod,
    val weightKg: Double,
    val heartGirthCm: Double?,
    val bodyLengthCm: Double?,
    val heightCm: Double?,
    val bcs: Double?,
    val estimatedWeightKg: Double?,
    val calibrationFactor: Double?,
    val photoUri: String?,
    val note: String?,
    val recordedBy: String?,
    val createdAt: Long,
    val updatedAt: Long,
    val deletedAt: Long?,
    val syncState: SyncState
)

@Entity(
    tableName = "milk_records",
    foreignKeys = [
        ForeignKey(
            entity = AnimalEntity::class,
            parentColumns = ["id"],
            childColumns = ["animalId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("animalId"), Index("dateEpochDay"), Index("deletedAt")]
)
data class MilkRecordEntity(
    @PrimaryKey val id: String,
    val animalId: String,
    val dateEpochDay: Long,
    val amLitres: Double,
    val pmLitres: Double,
    val fatPct: Double?,
    val snfPct: Double?,
    val scc: Int?,
    val lactationNumber: Int?,
    val note: String?,
    val createdAt: Long,
    val updatedAt: Long,
    val deletedAt: Long?,
    val syncState: SyncState
)

@Entity(
    tableName = "breeding_events",
    foreignKeys = [
        ForeignKey(
            entity = AnimalEntity::class,
            parentColumns = ["id"],
            childColumns = ["animalId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("animalId"), Index("dateEpochDay"), Index("expectedCalvingDateEpochDay"), Index("deletedAt")]
)
data class BreedingEventEntity(
    @PrimaryKey val id: String,
    val animalId: String,
    val dateEpochDay: Long,
    val type: BreedingEventType,
    val bullOrSemenId: String?,
    val result: String?,
    val expectedCalvingDateEpochDay: Long?,
    val calfAnimalId: String?,
    val note: String?,
    val createdAt: Long,
    val updatedAt: Long,
    val deletedAt: Long?,
    val syncState: SyncState
)

@Entity(
    tableName = "health_events",
    foreignKeys = [
        ForeignKey(
            entity = AnimalEntity::class,
            parentColumns = ["id"],
            childColumns = ["animalId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("animalId"), Index("dateEpochDay"), Index("nextDueDateEpochDay"), Index("deletedAt")]
)
data class HealthEventEntity(
    @PrimaryKey val id: String,
    val animalId: String,
    val dateEpochDay: Long,
    val type: HealthEventType,
    val name: String,
    val dose: String?,
    val vet: String?,
    val costMinor: Long?,
    val nextDueDateEpochDay: Long?,
    val withdrawalMilkDays: Int?,
    val withdrawalMeatDays: Int?,
    val note: String?,
    val createdAt: Long,
    val updatedAt: Long,
    val deletedAt: Long?,
    val syncState: SyncState,
    val enteredCurrency: String? = null,
    val enteredAmountMinor: Long? = null,
    val fxRateUsed: Double? = null
)

@Entity(
    tableName = "feed_logs",
    foreignKeys = [
        ForeignKey(
            entity = ProjectEntity::class,
            parentColumns = ["id"],
            childColumns = ["projectId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("projectId"), Index("animalId"), Index("dateEpochDay"), Index("deletedAt")]
)
data class FeedLogEntity(
    @PrimaryKey val id: String,
    val projectId: String,
    val animalId: String?,
    val groupName: String?,
    val dateEpochDay: Long,
    val itemId: String?,
    val feedName: String,
    val qtyKg: Double,
    val costMinor: Long,
    val createdAt: Long,
    val updatedAt: Long,
    val deletedAt: Long?,
    val syncState: SyncState,
    val enteredCurrency: String? = null,
    val enteredAmountMinor: Long? = null,
    val fxRateUsed: Double? = null
)

@Entity(
    tableName = "target_curves",
    foreignKeys = [
        ForeignKey(
            entity = ProjectEntity::class,
            parentColumns = ["id"],
            childColumns = ["projectId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("projectId"), Index("breedOrMode"), Index("deletedAt")]
)
data class TargetCurveEntity(
    @PrimaryKey val id: String,
    val projectId: String,
    val breedOrMode: String,
    val ageMonths: Int,
    val targetKg: Double,
    val createdAt: Long,
    val updatedAt: Long,
    val deletedAt: Long?,
    val syncState: SyncState
)

fun AnimalEntity.toDomain() = Animal(
    id, projectId, tag, name, photoUri, breed, sex,
    dobEpochDay?.let(LocalDate::ofEpochDay), dobEstimated, mode, source,
    purchaseDateEpochDay?.let(LocalDate::ofEpochDay), purchasePriceMinor,
    damId, sireId, groupName, targetWeightKg, status,
    statusDateEpochDay?.let(LocalDate::ofEpochDay),
    createdAt, updatedAt, deletedAt, syncState,
    enteredCurrency, enteredAmountMinor, fxRateUsed
)

fun Animal.toEntity() = AnimalEntity(
    id, projectId, tag, name, photoUri, breed, sex,
    dob?.toEpochDay(), dobEstimated, mode, source,
    purchaseDate?.toEpochDay(), purchasePriceMinor,
    damId, sireId, groupName, targetWeightKg, status,
    statusDate?.toEpochDay(),
    createdAt, updatedAt, deletedAt, syncState,
    enteredCurrency, enteredAmountMinor, fxRateUsed
)

fun AnimalWeightEntity.toDomain() = AnimalWeight(
    id, animalId, LocalDate.ofEpochDay(dateEpochDay), recordedAtMillis,
    method, weightKg, heartGirthCm, bodyLengthCm, heightCm, bcs,
    estimatedWeightKg, calibrationFactor, photoUri, note, recordedBy,
    createdAt, updatedAt, deletedAt, syncState
)

fun AnimalWeight.toEntity() = AnimalWeightEntity(
    id, animalId, date.toEpochDay(), recordedAtMillis,
    method, weightKg, heartGirthCm, bodyLengthCm, heightCm, bcs,
    estimatedWeightKg, calibrationFactor, photoUri, note, recordedBy,
    createdAt, updatedAt, deletedAt, syncState
)

fun MilkRecordEntity.toDomain() = MilkRecord(
    id, animalId, LocalDate.ofEpochDay(dateEpochDay),
    amLitres, pmLitres, fatPct, snfPct, scc, lactationNumber, note,
    createdAt, updatedAt, deletedAt, syncState
)

fun MilkRecord.toEntity() = MilkRecordEntity(
    id, animalId, date.toEpochDay(),
    amLitres, pmLitres, fatPct, snfPct, scc, lactationNumber, note,
    createdAt, updatedAt, deletedAt, syncState
)

fun BreedingEventEntity.toDomain() = BreedingEvent(
    id, animalId, LocalDate.ofEpochDay(dateEpochDay), type,
    bullOrSemenId, result, expectedCalvingDateEpochDay?.let(LocalDate::ofEpochDay),
    calfAnimalId, note, createdAt, updatedAt, deletedAt, syncState
)

fun BreedingEvent.toEntity() = BreedingEventEntity(
    id, animalId, date.toEpochDay(), type,
    bullOrSemenId, result, expectedCalvingDate?.toEpochDay(),
    calfAnimalId, note, createdAt, updatedAt, deletedAt, syncState
)

fun HealthEventEntity.toDomain() = HealthEvent(
    id, animalId, LocalDate.ofEpochDay(dateEpochDay), type, name, dose, vet,
    costMinor, nextDueDateEpochDay?.let(LocalDate::ofEpochDay),
    withdrawalMilkDays, withdrawalMeatDays, note,
    createdAt, updatedAt, deletedAt, syncState,
    enteredCurrency, enteredAmountMinor, fxRateUsed
)

fun HealthEvent.toEntity() = HealthEventEntity(
    id, animalId, date.toEpochDay(), type, name, dose, vet,
    costMinor, nextDueDate?.toEpochDay(),
    withdrawalMilkDays, withdrawalMeatDays, note,
    createdAt, updatedAt, deletedAt, syncState,
    enteredCurrency, enteredAmountMinor, fxRateUsed
)

fun FeedLogEntity.toDomain() = FeedLog(
    id, projectId, animalId, groupName, LocalDate.ofEpochDay(dateEpochDay),
    itemId, feedName, qtyKg, costMinor, createdAt, updatedAt, deletedAt, syncState,
    enteredCurrency, enteredAmountMinor, fxRateUsed
)

fun FeedLog.toEntity() = FeedLogEntity(
    id, projectId, animalId, groupName, date.toEpochDay(),
    itemId, feedName, qtyKg, costMinor, createdAt, updatedAt, deletedAt, syncState,
    enteredCurrency, enteredAmountMinor, fxRateUsed
)

fun TargetCurveEntity.toDomain() = TargetCurve(
    id, projectId, breedOrMode, ageMonths, targetKg, createdAt, updatedAt, deletedAt, syncState
)

fun TargetCurve.toEntity() = TargetCurveEntity(
    id, projectId, breedOrMode, ageMonths, targetKg, createdAt, updatedAt, deletedAt, syncState
)
