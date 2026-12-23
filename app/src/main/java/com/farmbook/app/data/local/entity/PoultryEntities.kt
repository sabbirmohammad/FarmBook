package com.farmbook.app.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.farmbook.app.domain.model.Batch
import com.farmbook.app.domain.model.BatchDaily
import com.farmbook.app.domain.model.BatchHealthEvent
import com.farmbook.app.domain.model.BatchHealthEventType
import com.farmbook.app.domain.model.BatchStatus
import com.farmbook.app.domain.model.BatchWeighing
import com.farmbook.app.domain.model.EggRecord
import com.farmbook.app.domain.model.House
import com.farmbook.app.domain.model.PoultryBatchType
import com.farmbook.app.domain.model.StandardCurve
import com.farmbook.app.domain.model.SyncState
import java.time.LocalDate

@Entity(
    tableName = "houses",
    foreignKeys = [
        ForeignKey(
            entity = ProjectEntity::class,
            parentColumns = ["id"],
            childColumns = ["projectId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("projectId"), Index("deletedAt")]
)
data class HouseEntity(
    @PrimaryKey val id: String,
    val projectId: String,
    val name: String,
    val capacity: Int,
    val houseType: String,
    val createdAt: Long,
    val updatedAt: Long,
    val deletedAt: Long?,
    val syncState: SyncState
)

@Entity(
    tableName = "batches",
    foreignKeys = [
        ForeignKey(
            entity = ProjectEntity::class,
            parentColumns = ["id"],
            childColumns = ["projectId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("projectId"), Index("status"), Index("deletedAt")]
)
data class BatchEntity(
    @PrimaryKey val id: String,
    val projectId: String,
    val houseId: String?,
    val batchCode: String,
    val batchType: PoultryBatchType,
    val strain: String,
    val placementDateEpochDay: Long,
    val initialCount: Int,
    val chickCostMinor: Long,
    val status: BatchStatus,
    val closedDateEpochDay: Long?,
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
    tableName = "batch_dailies",
    foreignKeys = [
        ForeignKey(
            entity = BatchEntity::class,
            parentColumns = ["id"],
            childColumns = ["batchId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("batchId"), Index("dateEpochDay"), Index("deletedAt")]
)
data class BatchDailyEntity(
    @PrimaryKey val id: String,
    val batchId: String,
    val dateEpochDay: Long,
    val feedKg: Double,
    val feedName: String?,
    val waterL: Double?,
    val mortalityCount: Int,
    val cullCount: Int,
    val deadCauses: String?,
    val litterNote: String?,
    val tempC: Double?,
    val createdAt: Long,
    val updatedAt: Long,
    val deletedAt: Long?,
    val syncState: SyncState
)

@Entity(
    tableName = "batch_weighings",
    foreignKeys = [
        ForeignKey(
            entity = BatchEntity::class,
            parentColumns = ["id"],
            childColumns = ["batchId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("batchId"), Index("dateEpochDay"), Index("deletedAt")]
)
data class BatchWeighingEntity(
    @PrimaryKey val id: String,
    val batchId: String,
    val dateEpochDay: Long,
    val ageDays: Int,
    val sampleCount: Int,
    val totalWeightKg: Double,
    val avgWeightG: Double,
    val uniformityPct: Double?,
    val cvPct: Double?,
    val fcrSoFar: Double?,
    val createdAt: Long,
    val updatedAt: Long,
    val deletedAt: Long?,
    val syncState: SyncState
)

@Entity(
    tableName = "egg_records",
    foreignKeys = [
        ForeignKey(
            entity = BatchEntity::class,
            parentColumns = ["id"],
            childColumns = ["batchId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("batchId"), Index("dateEpochDay"), Index("deletedAt")]
)
data class EggRecordEntity(
    @PrimaryKey val id: String,
    val batchId: String,
    val dateEpochDay: Long,
    val goodCount: Int,
    val crackedCount: Int,
    val brokenCount: Int,
    val weightAvgG: Double?,
    val traysSold: Int?,
    val saleAmountMinor: Long?,
    val createdAt: Long,
    val updatedAt: Long,
    val deletedAt: Long?,
    val syncState: SyncState,
    val enteredCurrency: String? = null,
    val enteredAmountMinor: Long? = null,
    val fxRateUsed: Double? = null
)

@Entity(
    tableName = "batch_health_events",
    foreignKeys = [
        ForeignKey(
            entity = BatchEntity::class,
            parentColumns = ["id"],
            childColumns = ["batchId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("batchId"), Index("dateEpochDay"), Index("deletedAt")]
)
data class BatchHealthEventEntity(
    @PrimaryKey val id: String,
    val batchId: String,
    val dateEpochDay: Long,
    val type: BatchHealthEventType,
    val name: String,
    val withdrawalDays: Int?,
    val nextDueDateEpochDay: Long?,
    val costMinor: Long?,
    val done: Boolean,
    val createdAt: Long,
    val updatedAt: Long,
    val deletedAt: Long?,
    val syncState: SyncState,
    val enteredCurrency: String? = null,
    val enteredAmountMinor: Long? = null,
    val fxRateUsed: Double? = null
)

@Entity(
    tableName = "standard_curves",
    indices = [Index("strain"), Index("birdType"), Index("projectId"), Index("deletedAt")]
)
data class StandardCurveEntity(
    @PrimaryKey val id: String,
    val strain: String,
    val birdType: PoultryBatchType,
    val dayOrWeek: Int,
    val targetWeightG: Double,
    val targetMortalityPct: Double,
    val targetFcr: Double,
    val targetHenDayPct: Double?,
    val createdAt: Long,
    val updatedAt: Long,
    val deletedAt: Long?,
    val syncState: SyncState,
    val projectId: String? = null
)

fun HouseEntity.toDomain() = House(
    id = id,
    projectId = projectId,
    name = name,
    capacity = capacity,
    houseType = houseType,
    createdAt = createdAt,
    updatedAt = updatedAt,
    deletedAt = deletedAt,
    syncState = syncState
)

fun House.toEntity() = HouseEntity(
    id = id,
    projectId = projectId,
    name = name,
    capacity = capacity,
    houseType = houseType,
    createdAt = createdAt,
    updatedAt = updatedAt,
    deletedAt = deletedAt,
    syncState = syncState
)

fun BatchEntity.toDomain() = Batch(
    id = id,
    projectId = projectId,
    houseId = houseId,
    batchCode = batchCode,
    batchType = batchType,
    strain = strain,
    placementDate = LocalDate.ofEpochDay(placementDateEpochDay),
    initialCount = initialCount,
    chickCostMinor = chickCostMinor,
    status = status,
    closedDate = closedDateEpochDay?.let(LocalDate::ofEpochDay),
    note = note,
    createdAt = createdAt,
    updatedAt = updatedAt,
    deletedAt = deletedAt,
    syncState = syncState,
    enteredCurrency = enteredCurrency,
    enteredAmountMinor = enteredAmountMinor,
    fxRateUsed = fxRateUsed
)

fun Batch.toEntity() = BatchEntity(
    id = id,
    projectId = projectId,
    houseId = houseId,
    batchCode = batchCode,
    batchType = batchType,
    strain = strain,
    placementDateEpochDay = placementDate.toEpochDay(),
    initialCount = initialCount,
    chickCostMinor = chickCostMinor,
    status = status,
    closedDateEpochDay = closedDate?.toEpochDay(),
    note = note,
    createdAt = createdAt,
    updatedAt = updatedAt,
    deletedAt = deletedAt,
    syncState = syncState,
    enteredCurrency = enteredCurrency,
    enteredAmountMinor = enteredAmountMinor,
    fxRateUsed = fxRateUsed
)

fun BatchDailyEntity.toDomain() = BatchDaily(
    id = id,
    batchId = batchId,
    date = LocalDate.ofEpochDay(dateEpochDay),
    feedKg = feedKg,
    feedName = feedName,
    waterL = waterL,
    mortalityCount = mortalityCount,
    cullCount = cullCount,
    deadCauses = deadCauses,
    litterNote = litterNote,
    tempC = tempC,
    createdAt = createdAt,
    updatedAt = updatedAt,
    deletedAt = deletedAt,
    syncState = syncState
)

fun BatchDaily.toEntity() = BatchDailyEntity(
    id = id,
    batchId = batchId,
    dateEpochDay = date.toEpochDay(),
    feedKg = feedKg,
    feedName = feedName,
    waterL = waterL,
    mortalityCount = mortalityCount,
    cullCount = cullCount,
    deadCauses = deadCauses,
    litterNote = litterNote,
    tempC = tempC,
    createdAt = createdAt,
    updatedAt = updatedAt,
    deletedAt = deletedAt,
    syncState = syncState
)

fun BatchWeighingEntity.toDomain() = BatchWeighing(
    id = id,
    batchId = batchId,
    date = LocalDate.ofEpochDay(dateEpochDay),
    ageDays = ageDays,
    sampleCount = sampleCount,
    totalWeightKg = totalWeightKg,
    avgWeightG = avgWeightG,
    uniformityPct = uniformityPct,
    cvPct = cvPct,
    fcrSoFar = fcrSoFar,
    createdAt = createdAt,
    updatedAt = updatedAt,
    deletedAt = deletedAt,
    syncState = syncState
)

fun BatchWeighing.toEntity() = BatchWeighingEntity(
    id = id,
    batchId = batchId,
    dateEpochDay = date.toEpochDay(),
    ageDays = ageDays,
    sampleCount = sampleCount,
    totalWeightKg = totalWeightKg,
    avgWeightG = avgWeightG,
    uniformityPct = uniformityPct,
    cvPct = cvPct,
    fcrSoFar = fcrSoFar,
    createdAt = createdAt,
    updatedAt = updatedAt,
    deletedAt = deletedAt,
    syncState = syncState
)

fun EggRecordEntity.toDomain() = EggRecord(
    id = id,
    batchId = batchId,
    date = LocalDate.ofEpochDay(dateEpochDay),
    goodCount = goodCount,
    crackedCount = crackedCount,
    brokenCount = brokenCount,
    weightAvgG = weightAvgG,
    traysSold = traysSold,
    saleAmountMinor = saleAmountMinor,
    createdAt = createdAt,
    updatedAt = updatedAt,
    deletedAt = deletedAt,
    syncState = syncState,
    enteredCurrency = enteredCurrency,
    enteredAmountMinor = enteredAmountMinor,
    fxRateUsed = fxRateUsed
)

fun EggRecord.toEntity() = EggRecordEntity(
    id = id,
    batchId = batchId,
    dateEpochDay = date.toEpochDay(),
    goodCount = goodCount,
    crackedCount = crackedCount,
    brokenCount = brokenCount,
    weightAvgG = weightAvgG,
    traysSold = traysSold,
    saleAmountMinor = saleAmountMinor,
    createdAt = createdAt,
    updatedAt = updatedAt,
    deletedAt = deletedAt,
    syncState = syncState,
    enteredCurrency = enteredCurrency,
    enteredAmountMinor = enteredAmountMinor,
    fxRateUsed = fxRateUsed
)

fun BatchHealthEventEntity.toDomain() = BatchHealthEvent(
    id = id,
    batchId = batchId,
    date = LocalDate.ofEpochDay(dateEpochDay),
    type = type,
    name = name,
    withdrawalDays = withdrawalDays,
    nextDueDate = nextDueDateEpochDay?.let(LocalDate::ofEpochDay),
    costMinor = costMinor,
    done = done,
    createdAt = createdAt,
    updatedAt = updatedAt,
    deletedAt = deletedAt,
    syncState = syncState,
    enteredCurrency = enteredCurrency,
    enteredAmountMinor = enteredAmountMinor,
    fxRateUsed = fxRateUsed
)

fun BatchHealthEvent.toEntity() = BatchHealthEventEntity(
    id = id,
    batchId = batchId,
    dateEpochDay = date.toEpochDay(),
    type = type,
    name = name,
    withdrawalDays = withdrawalDays,
    nextDueDateEpochDay = nextDueDate?.toEpochDay(),
    costMinor = costMinor,
    done = done,
    createdAt = createdAt,
    updatedAt = updatedAt,
    deletedAt = deletedAt,
    syncState = syncState,
    enteredCurrency = enteredCurrency,
    enteredAmountMinor = enteredAmountMinor,
    fxRateUsed = fxRateUsed
)

fun StandardCurveEntity.toDomain() = StandardCurve(
    id = id,
    strain = strain,
    birdType = birdType,
    dayOrWeek = dayOrWeek,
    targetWeightG = targetWeightG,
    targetMortalityPct = targetMortalityPct,
    targetFcr = targetFcr,
    targetHenDayPct = targetHenDayPct,
    createdAt = createdAt,
    updatedAt = updatedAt,
    deletedAt = deletedAt,
    syncState = syncState,
    projectId = projectId
)

fun StandardCurve.toEntity() = StandardCurveEntity(
    id = id,
    strain = strain,
    birdType = birdType,
    dayOrWeek = dayOrWeek,
    targetWeightG = targetWeightG,
    targetMortalityPct = targetMortalityPct,
    targetFcr = targetFcr,
    targetHenDayPct = targetHenDayPct,
    createdAt = createdAt,
    updatedAt = updatedAt,
    deletedAt = deletedAt,
    syncState = syncState,
    projectId = projectId
)
