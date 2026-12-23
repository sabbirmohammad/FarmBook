package com.farmbook.app.domain.model

import java.time.LocalDate
import java.util.UUID

data class House(
    val id: String = UUID.randomUUID().toString(),
    val projectId: String,
    val name: String,
    val capacity: Int,
    val houseType: String,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = createdAt,
    val deletedAt: Long? = null,
    val syncState: SyncState = SyncState.LOCAL
)

data class Batch(
    val id: String = UUID.randomUUID().toString(),
    val projectId: String,
    val houseId: String? = null,
    val batchCode: String,
    val batchType: PoultryBatchType,
    val strain: String,
    val placementDate: LocalDate,
    val initialCount: Int,
    val chickCostMinor: Long,
    val status: BatchStatus = BatchStatus.ACTIVE,
    val closedDate: LocalDate? = null,
    val note: String? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = createdAt,
    val deletedAt: Long? = null,
    val syncState: SyncState = SyncState.LOCAL,
    val enteredCurrency: String? = null,
    val enteredAmountMinor: Long? = null,
    val fxRateUsed: Double? = null
)

data class BatchDaily(
    val id: String = UUID.randomUUID().toString(),
    val batchId: String,
    val date: LocalDate,
    val feedKg: Double,
    val feedName: String? = null,
    val waterL: Double? = null,
    val mortalityCount: Int = 0,
    val cullCount: Int = 0,
    val deadCauses: String? = null,
    val litterNote: String? = null,
    val tempC: Double? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = createdAt,
    val deletedAt: Long? = null,
    val syncState: SyncState = SyncState.LOCAL
)

data class BatchWeighing(
    val id: String = UUID.randomUUID().toString(),
    val batchId: String,
    val date: LocalDate,
    val ageDays: Int,
    val sampleCount: Int,
    val totalWeightKg: Double,
    val avgWeightG: Double,
    val uniformityPct: Double? = null,
    val cvPct: Double? = null,
    val fcrSoFar: Double? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = createdAt,
    val deletedAt: Long? = null,
    val syncState: SyncState = SyncState.LOCAL
)

data class EggRecord(
    val id: String = UUID.randomUUID().toString(),
    val batchId: String,
    val date: LocalDate,
    val goodCount: Int,
    val crackedCount: Int = 0,
    val brokenCount: Int = 0,
    val weightAvgG: Double? = null,
    val traysSold: Int? = null,
    val saleAmountMinor: Long? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = createdAt,
    val deletedAt: Long? = null,
    val syncState: SyncState = SyncState.LOCAL,
    val enteredCurrency: String? = null,
    val enteredAmountMinor: Long? = null,
    val fxRateUsed: Double? = null
) {
    val totalCount: Int get() = goodCount + crackedCount + brokenCount
}

data class BatchHealthEvent(
    val id: String = UUID.randomUUID().toString(),
    val batchId: String,
    val date: LocalDate,
    val type: BatchHealthEventType,
    val name: String,
    val withdrawalDays: Int? = null,
    val nextDueDate: LocalDate? = null,
    val costMinor: Long? = null,
    val done: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = createdAt,
    val deletedAt: Long? = null,
    val syncState: SyncState = SyncState.LOCAL,
    val enteredCurrency: String? = null,
    val enteredAmountMinor: Long? = null,
    val fxRateUsed: Double? = null
)

data class StandardCurve(
    val id: String = UUID.randomUUID().toString(),
    val strain: String,
    val birdType: PoultryBatchType,
    val dayOrWeek: Int,
    val targetWeightG: Double,
    val targetMortalityPct: Double,
    val targetFcr: Double,
    val targetHenDayPct: Double? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = createdAt,
    val deletedAt: Long? = null,
    val syncState: SyncState = SyncState.LOCAL,
    val projectId: String? = null
)

data class BatchSnapshot(
    val batch: Batch,
    val ageDays: Int,
    val liveCount: Int,
    val mortalityTotal: Int,
    val livabilityPct: Double?,
    val totalFeedKg: Double,
    val latestWeighing: BatchWeighing?,
    val fcr: Double?,
    val epef: Double?,
    val totalEggs: Int,
    val todayEggs: Int,
    val todayHenDayPct: Double?
)
