package com.farmbook.app.domain.model

import java.time.LocalDate
import java.util.UUID

data class Animal(
    val id: String = UUID.randomUUID().toString(),
    val projectId: String,
    val tag: String,
    val name: String? = null,
    val photoUri: String? = null,
    val breed: String,
    val sex: AnimalSex = AnimalSex.FEMALE,
    val dob: LocalDate? = null,
    val dobEstimated: Boolean = false,
    val mode: AnimalMode = AnimalMode.DAIRY,
    val source: AnimalSource = AnimalSource.BORN,
    val purchaseDate: LocalDate? = null,
    val purchasePriceMinor: Long? = null,
    val damId: String? = null,
    val sireId: String? = null,
    val groupName: String? = null,
    val targetWeightKg: Double? = null,
    val status: AnimalStatus = AnimalStatus.ACTIVE,
    val statusDate: LocalDate? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = createdAt,
    val deletedAt: Long? = null,
    val syncState: SyncState = SyncState.LOCAL,
    val enteredCurrency: String? = null,
    val enteredAmountMinor: Long? = null,
    val fxRateUsed: Double? = null
)

data class AnimalWeight(
    val id: String = UUID.randomUUID().toString(),
    val animalId: String,
    val date: LocalDate,
    val recordedAtMillis: Long = System.currentTimeMillis(),
    val method: WeightMethod,
    val weightKg: Double,
    val heartGirthCm: Double? = null,
    val bodyLengthCm: Double? = null,
    val heightCm: Double? = null,
    val bcs: Double? = null,
    val estimatedWeightKg: Double? = null,
    val calibrationFactor: Double? = null,
    val photoUri: String? = null,
    val note: String? = null,
    val recordedBy: String? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = createdAt,
    val deletedAt: Long? = null,
    val syncState: SyncState = SyncState.LOCAL
)

data class MilkRecord(
    val id: String = UUID.randomUUID().toString(),
    val animalId: String,
    val date: LocalDate,
    val amLitres: Double = 0.0,
    val pmLitres: Double = 0.0,
    val fatPct: Double? = null,
    val snfPct: Double? = null,
    val scc: Int? = null,
    val lactationNumber: Int? = null,
    val note: String? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = createdAt,
    val deletedAt: Long? = null,
    val syncState: SyncState = SyncState.LOCAL
) {
    val totalLitres: Double get() = amLitres + pmLitres
}

data class BreedingEvent(
    val id: String = UUID.randomUUID().toString(),
    val animalId: String,
    val date: LocalDate,
    val type: BreedingEventType,
    val bullOrSemenId: String? = null,
    val result: String? = null,
    val expectedCalvingDate: LocalDate? = null,
    val calfAnimalId: String? = null,
    val note: String? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = createdAt,
    val deletedAt: Long? = null,
    val syncState: SyncState = SyncState.LOCAL
)

data class HealthEvent(
    val id: String = UUID.randomUUID().toString(),
    val animalId: String,
    val date: LocalDate,
    val type: HealthEventType,
    val name: String,
    val dose: String? = null,
    val vet: String? = null,
    val costMinor: Long? = null,
    val nextDueDate: LocalDate? = null,
    val withdrawalMilkDays: Int? = null,
    val withdrawalMeatDays: Int? = null,
    val note: String? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = createdAt,
    val deletedAt: Long? = null,
    val syncState: SyncState = SyncState.LOCAL,
    val enteredCurrency: String? = null,
    val enteredAmountMinor: Long? = null,
    val fxRateUsed: Double? = null
)

data class FeedLog(
    val id: String = UUID.randomUUID().toString(),
    val projectId: String,
    val animalId: String? = null,
    val groupName: String? = null,
    val date: LocalDate,
    val itemId: String? = null,
    val feedName: String,
    val qtyKg: Double,
    val costMinor: Long,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = createdAt,
    val deletedAt: Long? = null,
    val syncState: SyncState = SyncState.LOCAL,
    val enteredCurrency: String? = null,
    val enteredAmountMinor: Long? = null,
    val fxRateUsed: Double? = null
)

data class TargetCurve(
    val id: String = UUID.randomUUID().toString(),
    val projectId: String,
    val breedOrMode: String,
    val ageMonths: Int,
    val targetKg: Double,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = createdAt,
    val deletedAt: Long? = null,
    val syncState: SyncState = SyncState.LOCAL
)

data class LatestTwoWeights(
    val latest: AnimalWeight?,
    val previous: AnimalWeight?,
    val deltaKg: Double?,
    val deltaPct: Double?,
    val daysBetween: Int?,
    val adgKgPerDay: Double?
)

data class AdgPoint(val date: LocalDate, val weightKg: Double, val adgKgPerDay: Double?, val daysSincePrevious: Int?)

data class AnimalAdgRank(
    val animal: Animal,
    val latestWeight: AnimalWeight?,
    val previousWeight: AnimalWeight?,
    val adgKgPerDay: Double?
)

data class OverdueAnimal(val animal: Animal, val lastWeighedDate: LocalDate?, val daysSinceLastWeighing: Int?)

data class AnimalProfitSummary(val animal: Animal, val incomeMinor: Long, val costMinor: Long, val netMinor: Long)

data class CowUnitEconomicsSummary(
    val feedCostPerDayMinor: Long? = null,
    val feedCostPerLitreMinor: Long? = null,
    val beefFeedPerKgGain: Double? = null,
    val recent30dFeedCostMinor: Long = 0L,
    val recent30dMilkLitres: Double = 0.0,
    val recent30dMilkIncomeMinor: Long = 0L,
    val recent30dMilkMarginMinor: Long? = null
)
