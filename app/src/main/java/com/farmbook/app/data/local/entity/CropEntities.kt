package com.farmbook.app.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.farmbook.app.core.common.units.AreaUnit
import com.farmbook.app.domain.model.CropActivity
import com.farmbook.app.domain.model.CropActivityType
import com.farmbook.app.domain.model.CropCycle
import com.farmbook.app.domain.model.CropCycleStatus
import com.farmbook.app.domain.model.CropHarvest
import com.farmbook.app.domain.model.CropStage
import com.farmbook.app.domain.model.Plot
import com.farmbook.app.domain.model.PlotOwnership
import com.farmbook.app.domain.model.Rainfall
import com.farmbook.app.domain.model.Scouting
import com.farmbook.app.domain.model.ScoutingKind
import com.farmbook.app.domain.model.SoilTest
import com.farmbook.app.domain.model.SyncState
import java.time.LocalDate

@Entity(
    tableName = "plots",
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
data class PlotEntity(
    @PrimaryKey val id: String,
    val projectId: String,
    val name: String,
    val areaSqm: Double,
    val areaDisplayUnit: AreaUnit,
    val soilType: String?,
    val irrigationSource: String?,
    val ownership: PlotOwnership,
    val leaseCostMinor: Long?,
    val lat: Double?,
    val lng: Double?,
    val boundaryJson: String?,
    val createdAt: Long,
    val updatedAt: Long,
    val deletedAt: Long?,
    val syncState: SyncState,
    val enteredCurrency: String? = null,
    val enteredAmountMinor: Long? = null,
    val fxRateUsed: Double? = null
)

@Entity(
    tableName = "crop_cycles",
    foreignKeys = [
        ForeignKey(
            entity = PlotEntity::class,
            parentColumns = ["id"],
            childColumns = ["plotId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("plotId"), Index("status"), Index("deletedAt")]
)
data class CropCycleEntity(
    @PrimaryKey val id: String,
    val plotId: String,
    val crop: String,
    val variety: String?,
    val season: String,
    val sowDateEpochDay: Long?,
    val expectedHarvestDateEpochDay: Long?,
    val seedQtyKg: Double?,
    val seedCostMinor: Long?,
    val stage: CropStage,
    val status: CropCycleStatus,
    val createdAt: Long,
    val updatedAt: Long,
    val deletedAt: Long?,
    val syncState: SyncState,
    val enteredCurrency: String? = null,
    val enteredAmountMinor: Long? = null,
    val fxRateUsed: Double? = null
)

@Entity(
    tableName = "crop_activities",
    foreignKeys = [
        ForeignKey(
            entity = CropCycleEntity::class,
            parentColumns = ["id"],
            childColumns = ["cycleId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("cycleId"), Index("dateEpochDay"), Index("deletedAt")]
)
data class CropActivityEntity(
    @PrimaryKey val id: String,
    val cycleId: String,
    val dateEpochDay: Long,
    val type: CropActivityType,
    val product: String?,
    val dose: String?,
    val qty: Double?,
    val unit: String?,
    val nPct: Double?,
    val pPct: Double?,
    val kPct: Double?,
    val hours: Double?,
    val costMinor: Long?,
    val phiDays: Int?,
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
    tableName = "scoutings",
    foreignKeys = [
        ForeignKey(
            entity = CropCycleEntity::class,
            parentColumns = ["id"],
            childColumns = ["cycleId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("cycleId"), Index("dateEpochDay"), Index("deletedAt")]
)
data class ScoutingEntity(
    @PrimaryKey val id: String,
    val cycleId: String,
    val dateEpochDay: Long,
    val kind: ScoutingKind,
    val severity1to5: Int,
    val lat: Double?,
    val lng: Double?,
    val photoUri: String?,
    val note: String?,
    val createdAt: Long,
    val updatedAt: Long,
    val deletedAt: Long?,
    val syncState: SyncState
)

@Entity(
    tableName = "rainfalls",
    foreignKeys = [
        ForeignKey(
            entity = ProjectEntity::class,
            parentColumns = ["id"],
            childColumns = ["projectId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("projectId"), Index("dateEpochDay"), Index("deletedAt")]
)
data class RainfallEntity(
    @PrimaryKey val id: String,
    val projectId: String,
    val plotId: String?,
    val dateEpochDay: Long,
    val mm: Double,
    val createdAt: Long,
    val updatedAt: Long,
    val deletedAt: Long?,
    val syncState: SyncState
)

@Entity(
    tableName = "soil_tests",
    foreignKeys = [
        ForeignKey(
            entity = PlotEntity::class,
            parentColumns = ["id"],
            childColumns = ["plotId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("plotId"), Index("dateEpochDay"), Index("deletedAt")]
)
data class SoilTestEntity(
    @PrimaryKey val id: String,
    val plotId: String,
    val dateEpochDay: Long,
    val ph: Double,
    val nKgHa: Double?,
    val pKgHa: Double?,
    val kKgHa: Double?,
    val organicCarbonPct: Double?,
    val ecDsM: Double?,
    val lab: String?,
    val createdAt: Long,
    val updatedAt: Long,
    val deletedAt: Long?,
    val syncState: SyncState
)

@Entity(
    tableName = "crop_harvests",
    foreignKeys = [
        ForeignKey(
            entity = CropCycleEntity::class,
            parentColumns = ["id"],
            childColumns = ["cycleId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("cycleId"), Index("dateEpochDay"), Index("deletedAt")]
)
data class CropHarvestEntity(
    @PrimaryKey val id: String,
    val cycleId: String,
    val dateEpochDay: Long,
    val qtyKg: Double,
    val moisturePct: Double?,
    val grade: String?,
    val storageLocation: String?,
    val soldQtyKg: Double?,
    val pricePerKgMinor: Long?,
    val totalRevenueMinor: Long,
    val buyer: String?,
    val lossQtyKg: Double?,
    val createdAt: Long,
    val updatedAt: Long,
    val deletedAt: Long?,
    val syncState: SyncState,
    val enteredCurrency: String? = null,
    val enteredAmountMinor: Long? = null,
    val fxRateUsed: Double? = null
)

fun PlotEntity.toDomain() = Plot(
    id = id,
    projectId = projectId,
    name = name,
    areaSqm = areaSqm,
    areaDisplayUnit = areaDisplayUnit,
    soilType = soilType,
    irrigationSource = irrigationSource,
    ownership = ownership,
    leaseCostMinor = leaseCostMinor,
    lat = lat,
    lng = lng,
    boundaryJson = boundaryJson,
    createdAt = createdAt,
    updatedAt = updatedAt,
    deletedAt = deletedAt,
    syncState = syncState,
    enteredCurrency = enteredCurrency,
    enteredAmountMinor = enteredAmountMinor,
    fxRateUsed = fxRateUsed
)

fun Plot.toEntity() = PlotEntity(
    id = id,
    projectId = projectId,
    name = name,
    areaSqm = areaSqm,
    areaDisplayUnit = areaDisplayUnit,
    soilType = soilType,
    irrigationSource = irrigationSource,
    ownership = ownership,
    leaseCostMinor = leaseCostMinor,
    lat = lat,
    lng = lng,
    boundaryJson = boundaryJson,
    createdAt = createdAt,
    updatedAt = updatedAt,
    deletedAt = deletedAt,
    syncState = syncState,
    enteredCurrency = enteredCurrency,
    enteredAmountMinor = enteredAmountMinor,
    fxRateUsed = fxRateUsed
)

fun CropCycleEntity.toDomain() = CropCycle(
    id = id,
    plotId = plotId,
    crop = crop,
    variety = variety,
    season = season,
    sowDate = sowDateEpochDay?.let(LocalDate::ofEpochDay),
    expectedHarvestDate = expectedHarvestDateEpochDay?.let(LocalDate::ofEpochDay),
    seedQtyKg = seedQtyKg,
    seedCostMinor = seedCostMinor,
    stage = stage,
    status = status,
    createdAt = createdAt,
    updatedAt = updatedAt,
    deletedAt = deletedAt,
    syncState = syncState,
    enteredCurrency = enteredCurrency,
    enteredAmountMinor = enteredAmountMinor,
    fxRateUsed = fxRateUsed
)

fun CropCycle.toEntity() = CropCycleEntity(
    id = id,
    plotId = plotId,
    crop = crop,
    variety = variety,
    season = season,
    sowDateEpochDay = sowDate?.toEpochDay(),
    expectedHarvestDateEpochDay = expectedHarvestDate?.toEpochDay(),
    seedQtyKg = seedQtyKg,
    seedCostMinor = seedCostMinor,
    stage = stage,
    status = status,
    createdAt = createdAt,
    updatedAt = updatedAt,
    deletedAt = deletedAt,
    syncState = syncState,
    enteredCurrency = enteredCurrency,
    enteredAmountMinor = enteredAmountMinor,
    fxRateUsed = fxRateUsed
)

fun CropActivityEntity.toDomain() = CropActivity(
    id = id,
    cycleId = cycleId,
    date = LocalDate.ofEpochDay(dateEpochDay),
    type = type,
    product = product,
    dose = dose,
    qty = qty,
    unit = unit,
    nPct = nPct,
    pPct = pPct,
    kPct = kPct,
    hours = hours,
    costMinor = costMinor,
    phiDays = phiDays,
    note = note,
    createdAt = createdAt,
    updatedAt = updatedAt,
    deletedAt = deletedAt,
    syncState = syncState,
    enteredCurrency = enteredCurrency,
    enteredAmountMinor = enteredAmountMinor,
    fxRateUsed = fxRateUsed
)

fun CropActivity.toEntity() = CropActivityEntity(
    id = id,
    cycleId = cycleId,
    dateEpochDay = date.toEpochDay(),
    type = type,
    product = product,
    dose = dose,
    qty = qty,
    unit = unit,
    nPct = nPct,
    pPct = pPct,
    kPct = kPct,
    hours = hours,
    costMinor = costMinor,
    phiDays = phiDays,
    note = note,
    createdAt = createdAt,
    updatedAt = updatedAt,
    deletedAt = deletedAt,
    syncState = syncState,
    enteredCurrency = enteredCurrency,
    enteredAmountMinor = enteredAmountMinor,
    fxRateUsed = fxRateUsed
)

fun ScoutingEntity.toDomain() = Scouting(
    id = id,
    cycleId = cycleId,
    date = LocalDate.ofEpochDay(dateEpochDay),
    kind = kind,
    severity1to5 = severity1to5,
    lat = lat,
    lng = lng,
    photoUri = photoUri,
    note = note,
    createdAt = createdAt,
    updatedAt = updatedAt,
    deletedAt = deletedAt,
    syncState = syncState
)

fun Scouting.toEntity() = ScoutingEntity(
    id = id,
    cycleId = cycleId,
    dateEpochDay = date.toEpochDay(),
    kind = kind,
    severity1to5 = severity1to5,
    lat = lat,
    lng = lng,
    photoUri = photoUri,
    note = note,
    createdAt = createdAt,
    updatedAt = updatedAt,
    deletedAt = deletedAt,
    syncState = syncState
)

fun RainfallEntity.toDomain() = Rainfall(
    id = id,
    projectId = projectId,
    plotId = plotId,
    date = LocalDate.ofEpochDay(dateEpochDay),
    mm = mm,
    createdAt = createdAt,
    updatedAt = updatedAt,
    deletedAt = deletedAt,
    syncState = syncState
)

fun Rainfall.toEntity() = RainfallEntity(
    id = id,
    projectId = projectId,
    plotId = plotId,
    dateEpochDay = date.toEpochDay(),
    mm = mm,
    createdAt = createdAt,
    updatedAt = updatedAt,
    deletedAt = deletedAt,
    syncState = syncState
)

fun SoilTestEntity.toDomain() = SoilTest(
    id = id,
    plotId = plotId,
    date = LocalDate.ofEpochDay(dateEpochDay),
    ph = ph,
    nKgHa = nKgHa,
    pKgHa = pKgHa,
    kKgHa = kKgHa,
    organicCarbonPct = organicCarbonPct,
    ecDsM = ecDsM,
    lab = lab,
    createdAt = createdAt,
    updatedAt = updatedAt,
    deletedAt = deletedAt,
    syncState = syncState
)

fun SoilTest.toEntity() = SoilTestEntity(
    id = id,
    plotId = plotId,
    dateEpochDay = date.toEpochDay(),
    ph = ph,
    nKgHa = nKgHa,
    pKgHa = pKgHa,
    kKgHa = kKgHa,
    organicCarbonPct = organicCarbonPct,
    ecDsM = ecDsM,
    lab = lab,
    createdAt = createdAt,
    updatedAt = updatedAt,
    deletedAt = deletedAt,
    syncState = syncState
)

fun CropHarvestEntity.toDomain() = CropHarvest(
    id = id,
    cycleId = cycleId,
    date = LocalDate.ofEpochDay(dateEpochDay),
    qtyKg = qtyKg,
    moisturePct = moisturePct,
    grade = grade,
    storageLocation = storageLocation,
    soldQtyKg = soldQtyKg,
    pricePerKgMinor = pricePerKgMinor,
    totalRevenueMinor = totalRevenueMinor,
    buyer = buyer,
    lossQtyKg = lossQtyKg,
    createdAt = createdAt,
    updatedAt = updatedAt,
    deletedAt = deletedAt,
    syncState = syncState,
    enteredCurrency = enteredCurrency,
    enteredAmountMinor = enteredAmountMinor,
    fxRateUsed = fxRateUsed
)

fun CropHarvest.toEntity() = CropHarvestEntity(
    id = id,
    cycleId = cycleId,
    dateEpochDay = date.toEpochDay(),
    qtyKg = qtyKg,
    moisturePct = moisturePct,
    grade = grade,
    storageLocation = storageLocation,
    soldQtyKg = soldQtyKg,
    pricePerKgMinor = pricePerKgMinor,
    totalRevenueMinor = totalRevenueMinor,
    buyer = buyer,
    lossQtyKg = lossQtyKg,
    createdAt = createdAt,
    updatedAt = updatedAt,
    deletedAt = deletedAt,
    syncState = syncState,
    enteredCurrency = enteredCurrency,
    enteredAmountMinor = enteredAmountMinor,
    fxRateUsed = fxRateUsed
)
