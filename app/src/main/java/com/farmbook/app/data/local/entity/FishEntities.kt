package com.farmbook.app.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.farmbook.app.core.common.units.AreaUnit
import com.farmbook.app.domain.model.Cycle
import com.farmbook.app.domain.model.FishFeedLog
import com.farmbook.app.domain.model.FishHarvest
import com.farmbook.app.domain.model.FishSampling
import com.farmbook.app.domain.model.Pond
import com.farmbook.app.domain.model.PondCycleStatus
import com.farmbook.app.domain.model.PondEvent
import com.farmbook.app.domain.model.PondEventType
import com.farmbook.app.domain.model.SafeRange
import com.farmbook.app.domain.model.Stocking
import com.farmbook.app.domain.model.SyncState
import com.farmbook.app.domain.model.WaterQuality
import com.farmbook.app.domain.model.WaterSourceType
import java.time.LocalDate

@Entity(
    tableName = "ponds",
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
data class PondEntity(
    @PrimaryKey val id: String,
    val projectId: String,
    val name: String,
    val areaSqm: Double,
    val areaDisplayUnit: AreaUnit,
    val avgDepthM: Double,
    val waterSource: WaterSourceType,
    val createdAt: Long,
    val updatedAt: Long,
    val deletedAt: Long?,
    val syncState: SyncState
)

@Entity(
    tableName = "cycles",
    foreignKeys = [
        ForeignKey(
            entity = PondEntity::class,
            parentColumns = ["id"],
            childColumns = ["pondId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("pondId"), Index("status"), Index("deletedAt")]
)
data class CycleEntity(
    @PrimaryKey val id: String,
    val pondId: String,
    val code: String,
    val startDateEpochDay: Long,
    val prepDone: Boolean,
    val status: PondCycleStatus,
    val harvestedDateEpochDay: Long?,
    val createdAt: Long,
    val updatedAt: Long,
    val deletedAt: Long?,
    val syncState: SyncState
)

@Entity(
    tableName = "stockings",
    foreignKeys = [
        ForeignKey(
            entity = CycleEntity::class,
            parentColumns = ["id"],
            childColumns = ["cycleId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("cycleId"), Index("deletedAt")]
)
data class StockingEntity(
    @PrimaryKey val id: String,
    val cycleId: String,
    val species: String,
    val count: Int,
    val avgWeightG: Double,
    val totalBiomassKg: Double,
    val costMinor: Long,
    val source: String?,
    val dateEpochDay: Long,
    val createdAt: Long,
    val updatedAt: Long,
    val deletedAt: Long?,
    val syncState: SyncState,
    val enteredCurrency: String? = null,
    val enteredAmountMinor: Long? = null,
    val fxRateUsed: Double? = null
)

@Entity(
    tableName = "water_qualities",
    foreignKeys = [
        ForeignKey(
            entity = PondEntity::class,
            parentColumns = ["id"],
            childColumns = ["pondId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("pondId"), Index("cycleId"), Index("dateTimeMillis"), Index("deletedAt")]
)
data class WaterQualityEntity(
    @PrimaryKey val id: String,
    val pondId: String,
    val cycleId: String?,
    val dateTimeMillis: Long,
    val doMgL: Double?,
    val ph: Double?,
    val tempC: Double?,
    val ammoniaMgL: Double?,
    val nitriteMgL: Double?,
    val salinityPpt: Double?,
    val turbidityCm: Double?,
    val alkalinityMgL: Double?,
    val createdAt: Long,
    val updatedAt: Long,
    val deletedAt: Long?,
    val syncState: SyncState
)

@Entity(
    tableName = "safe_ranges",
    indices = [Index("parameter"), Index("deletedAt")]
)
data class SafeRangeEntity(
    @PrimaryKey val id: String,
    val species: String,
    val parameter: String,
    val minOk: Double,
    val maxOk: Double,
    val warnLow: Double?,
    val warnHigh: Double?,
    val createdAt: Long,
    val updatedAt: Long,
    val deletedAt: Long?,
    val syncState: SyncState
)

@Entity(
    tableName = "fish_samplings",
    foreignKeys = [
        ForeignKey(
            entity = CycleEntity::class,
            parentColumns = ["id"],
            childColumns = ["cycleId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("cycleId"), Index("dateEpochDay"), Index("deletedAt")]
)
data class FishSamplingEntity(
    @PrimaryKey val id: String,
    val cycleId: String,
    val dateEpochDay: Long,
    val sampleCount: Int,
    val totalWeightG: Double,
    val avgWeightG: Double,
    val adgGPerDay: Double?,
    val sgrPct: Double?,
    val estimatedSurvivors: Int,
    val biomassKg: Double,
    val createdAt: Long,
    val updatedAt: Long,
    val deletedAt: Long?,
    val syncState: SyncState
)

@Entity(
    tableName = "fish_feed_logs",
    foreignKeys = [
        ForeignKey(
            entity = CycleEntity::class,
            parentColumns = ["id"],
            childColumns = ["cycleId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("cycleId"), Index("dateEpochDay"), Index("deletedAt")]
)
data class FishFeedLogEntity(
    @PrimaryKey val id: String,
    val cycleId: String,
    val dateEpochDay: Long,
    val itemId: String?,
    val feedName: String,
    val qtyKg: Double,
    val proteinPct: Double?,
    val feedingRatePctBiomass: Double?,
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
    tableName = "pond_events",
    foreignKeys = [
        ForeignKey(
            entity = CycleEntity::class,
            parentColumns = ["id"],
            childColumns = ["cycleId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("cycleId"), Index("dateEpochDay"), Index("deletedAt")]
)
data class PondEventEntity(
    @PrimaryKey val id: String,
    val cycleId: String,
    val dateEpochDay: Long,
    val type: PondEventType,
    val productOrAction: String,
    val qtyText: String?,
    val costMinor: Long?,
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
    tableName = "fish_harvests",
    foreignKeys = [
        ForeignKey(
            entity = CycleEntity::class,
            parentColumns = ["id"],
            childColumns = ["cycleId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("cycleId"), Index("dateEpochDay"), Index("deletedAt")]
)
data class FishHarvestEntity(
    @PrimaryKey val id: String,
    val cycleId: String,
    val dateEpochDay: Long,
    val partialOrFinal: String,
    val species: String,
    val kgHarvested: Double,
    val avgWeightG: Double?,
    val pricePerKgMinor: Long,
    val totalAmountMinor: Long,
    val buyer: String?,
    val createdAt: Long,
    val updatedAt: Long,
    val deletedAt: Long?,
    val syncState: SyncState,
    val enteredCurrency: String? = null,
    val enteredAmountMinor: Long? = null,
    val fxRateUsed: Double? = null
)

fun PondEntity.toDomain() = Pond(
    id = id,
    projectId = projectId,
    name = name,
    areaSqm = areaSqm,
    areaDisplayUnit = areaDisplayUnit,
    avgDepthM = avgDepthM,
    waterSource = waterSource,
    createdAt = createdAt,
    updatedAt = updatedAt,
    deletedAt = deletedAt,
    syncState = syncState
)

fun Pond.toEntity() = PondEntity(
    id = id,
    projectId = projectId,
    name = name,
    areaSqm = areaSqm,
    areaDisplayUnit = areaDisplayUnit,
    avgDepthM = avgDepthM,
    waterSource = waterSource,
    createdAt = createdAt,
    updatedAt = updatedAt,
    deletedAt = deletedAt,
    syncState = syncState
)

fun CycleEntity.toDomain() = Cycle(
    id = id,
    pondId = pondId,
    code = code,
    startDate = LocalDate.ofEpochDay(startDateEpochDay),
    prepDone = prepDone,
    status = status,
    harvestedDate = harvestedDateEpochDay?.let(LocalDate::ofEpochDay),
    createdAt = createdAt,
    updatedAt = updatedAt,
    deletedAt = deletedAt,
    syncState = syncState
)

fun Cycle.toEntity() = CycleEntity(
    id = id,
    pondId = pondId,
    code = code,
    startDateEpochDay = startDate.toEpochDay(),
    prepDone = prepDone,
    status = status,
    harvestedDateEpochDay = harvestedDate?.toEpochDay(),
    createdAt = createdAt,
    updatedAt = updatedAt,
    deletedAt = deletedAt,
    syncState = syncState
)

fun StockingEntity.toDomain() = Stocking(
    id = id,
    cycleId = cycleId,
    species = species,
    count = count,
    avgWeightG = avgWeightG,
    totalBiomassKg = totalBiomassKg,
    costMinor = costMinor,
    source = source,
    date = LocalDate.ofEpochDay(dateEpochDay),
    createdAt = createdAt,
    updatedAt = updatedAt,
    deletedAt = deletedAt,
    syncState = syncState,
    enteredCurrency = enteredCurrency,
    enteredAmountMinor = enteredAmountMinor,
    fxRateUsed = fxRateUsed
)

fun Stocking.toEntity() = StockingEntity(
    id = id,
    cycleId = cycleId,
    species = species,
    count = count,
    avgWeightG = avgWeightG,
    totalBiomassKg = totalBiomassKg,
    costMinor = costMinor,
    source = source,
    dateEpochDay = date.toEpochDay(),
    createdAt = createdAt,
    updatedAt = updatedAt,
    deletedAt = deletedAt,
    syncState = syncState,
    enteredCurrency = enteredCurrency,
    enteredAmountMinor = enteredAmountMinor,
    fxRateUsed = fxRateUsed
)

fun WaterQualityEntity.toDomain() = WaterQuality(
    id = id,
    pondId = pondId,
    cycleId = cycleId,
    dateTimeMillis = dateTimeMillis,
    doMgL = doMgL,
    ph = ph,
    tempC = tempC,
    ammoniaMgL = ammoniaMgL,
    nitriteMgL = nitriteMgL,
    salinityPpt = salinityPpt,
    turbidityCm = turbidityCm,
    alkalinityMgL = alkalinityMgL,
    createdAt = createdAt,
    updatedAt = updatedAt,
    deletedAt = deletedAt,
    syncState = syncState
)

fun WaterQuality.toEntity() = WaterQualityEntity(
    id = id,
    pondId = pondId,
    cycleId = cycleId,
    dateTimeMillis = dateTimeMillis,
    doMgL = doMgL,
    ph = ph,
    tempC = tempC,
    ammoniaMgL = ammoniaMgL,
    nitriteMgL = nitriteMgL,
    salinityPpt = salinityPpt,
    turbidityCm = turbidityCm,
    alkalinityMgL = alkalinityMgL,
    createdAt = createdAt,
    updatedAt = updatedAt,
    deletedAt = deletedAt,
    syncState = syncState
)

fun SafeRangeEntity.toDomain() = SafeRange(
    id = id,
    species = species,
    parameter = parameter,
    minOk = minOk,
    maxOk = maxOk,
    warnLow = warnLow,
    warnHigh = warnHigh,
    createdAt = createdAt,
    updatedAt = updatedAt,
    deletedAt = deletedAt,
    syncState = syncState
)

fun SafeRange.toEntity() = SafeRangeEntity(
    id = id,
    species = species,
    parameter = parameter,
    minOk = minOk,
    maxOk = maxOk,
    warnLow = warnLow,
    warnHigh = warnHigh,
    createdAt = createdAt,
    updatedAt = updatedAt,
    deletedAt = deletedAt,
    syncState = syncState
)

fun FishSamplingEntity.toDomain() = FishSampling(
    id = id,
    cycleId = cycleId,
    date = LocalDate.ofEpochDay(dateEpochDay),
    sampleCount = sampleCount,
    totalWeightG = totalWeightG,
    avgWeightG = avgWeightG,
    adgGPerDay = adgGPerDay,
    sgrPct = sgrPct,
    estimatedSurvivors = estimatedSurvivors,
    biomassKg = biomassKg,
    createdAt = createdAt,
    updatedAt = updatedAt,
    deletedAt = deletedAt,
    syncState = syncState
)

fun FishSampling.toEntity() = FishSamplingEntity(
    id = id,
    cycleId = cycleId,
    dateEpochDay = date.toEpochDay(),
    sampleCount = sampleCount,
    totalWeightG = totalWeightG,
    avgWeightG = avgWeightG,
    adgGPerDay = adgGPerDay,
    sgrPct = sgrPct,
    estimatedSurvivors = estimatedSurvivors,
    biomassKg = biomassKg,
    createdAt = createdAt,
    updatedAt = updatedAt,
    deletedAt = deletedAt,
    syncState = syncState
)

fun FishFeedLogEntity.toDomain() = FishFeedLog(
    id = id,
    cycleId = cycleId,
    date = LocalDate.ofEpochDay(dateEpochDay),
    itemId = itemId,
    feedName = feedName,
    qtyKg = qtyKg,
    proteinPct = proteinPct,
    feedingRatePctBiomass = feedingRatePctBiomass,
    costMinor = costMinor,
    createdAt = createdAt,
    updatedAt = updatedAt,
    deletedAt = deletedAt,
    syncState = syncState,
    enteredCurrency = enteredCurrency,
    enteredAmountMinor = enteredAmountMinor,
    fxRateUsed = fxRateUsed
)

fun FishFeedLog.toEntity() = FishFeedLogEntity(
    id = id,
    cycleId = cycleId,
    dateEpochDay = date.toEpochDay(),
    itemId = itemId,
    feedName = feedName,
    qtyKg = qtyKg,
    proteinPct = proteinPct,
    feedingRatePctBiomass = feedingRatePctBiomass,
    costMinor = costMinor,
    createdAt = createdAt,
    updatedAt = updatedAt,
    deletedAt = deletedAt,
    syncState = syncState,
    enteredCurrency = enteredCurrency,
    enteredAmountMinor = enteredAmountMinor,
    fxRateUsed = fxRateUsed
)

fun PondEventEntity.toDomain() = PondEvent(
    id = id,
    cycleId = cycleId,
    date = LocalDate.ofEpochDay(dateEpochDay),
    type = type,
    productOrAction = productOrAction,
    qtyText = qtyText,
    costMinor = costMinor,
    note = note,
    createdAt = createdAt,
    updatedAt = updatedAt,
    deletedAt = deletedAt,
    syncState = syncState,
    enteredCurrency = enteredCurrency,
    enteredAmountMinor = enteredAmountMinor,
    fxRateUsed = fxRateUsed
)

fun PondEvent.toEntity() = PondEventEntity(
    id = id,
    cycleId = cycleId,
    dateEpochDay = date.toEpochDay(),
    type = type,
    productOrAction = productOrAction,
    qtyText = qtyText,
    costMinor = costMinor,
    note = note,
    createdAt = createdAt,
    updatedAt = updatedAt,
    deletedAt = deletedAt,
    syncState = syncState,
    enteredCurrency = enteredCurrency,
    enteredAmountMinor = enteredAmountMinor,
    fxRateUsed = fxRateUsed
)

fun FishHarvestEntity.toDomain() = FishHarvest(
    id = id,
    cycleId = cycleId,
    date = LocalDate.ofEpochDay(dateEpochDay),
    partialOrFinal = partialOrFinal,
    species = species,
    kgHarvested = kgHarvested,
    avgWeightG = avgWeightG,
    pricePerKgMinor = pricePerKgMinor,
    totalAmountMinor = totalAmountMinor,
    buyer = buyer,
    createdAt = createdAt,
    updatedAt = updatedAt,
    deletedAt = deletedAt,
    syncState = syncState,
    enteredCurrency = enteredCurrency,
    enteredAmountMinor = enteredAmountMinor,
    fxRateUsed = fxRateUsed
)

fun FishHarvest.toEntity() = FishHarvestEntity(
    id = id,
    cycleId = cycleId,
    dateEpochDay = date.toEpochDay(),
    partialOrFinal = partialOrFinal,
    species = species,
    kgHarvested = kgHarvested,
    avgWeightG = avgWeightG,
    pricePerKgMinor = pricePerKgMinor,
    totalAmountMinor = totalAmountMinor,
    buyer = buyer,
    createdAt = createdAt,
    updatedAt = updatedAt,
    deletedAt = deletedAt,
    syncState = syncState,
    enteredCurrency = enteredCurrency,
    enteredAmountMinor = enteredAmountMinor,
    fxRateUsed = fxRateUsed
)
