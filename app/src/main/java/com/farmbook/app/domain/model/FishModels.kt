package com.farmbook.app.domain.model

import com.farmbook.app.core.common.units.AreaUnit
import com.farmbook.app.core.designsystem.component.VitalReading
import java.time.LocalDate
import java.util.UUID

data class Pond(
    val id: String = UUID.randomUUID().toString(),
    val projectId: String,
    val name: String,
    val areaSqm: Double,
    val areaDisplayUnit: AreaUnit = AreaUnit.DECIMAL,
    val avgDepthM: Double = 1.5,
    val waterSource: WaterSourceType = WaterSourceType.TUBEWELL,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = createdAt,
    val deletedAt: Long? = null,
    val syncState: SyncState = SyncState.LOCAL
)

data class Cycle(
    val id: String = UUID.randomUUID().toString(),
    val pondId: String,
    val code: String,
    val startDate: LocalDate,
    val prepDone: Boolean = true,
    val status: PondCycleStatus = PondCycleStatus.ACTIVE,
    val harvestedDate: LocalDate? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = createdAt,
    val deletedAt: Long? = null,
    val syncState: SyncState = SyncState.LOCAL
)

data class Stocking(
    val id: String = UUID.randomUUID().toString(),
    val cycleId: String,
    val species: String,
    val count: Int,
    val avgWeightG: Double,
    val totalBiomassKg: Double,
    val costMinor: Long,
    val source: String? = null,
    val date: LocalDate,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = createdAt,
    val deletedAt: Long? = null,
    val syncState: SyncState = SyncState.LOCAL,
    val enteredCurrency: String? = null,
    val enteredAmountMinor: Long? = null,
    val fxRateUsed: Double? = null
)

data class WaterQuality(
    val id: String = UUID.randomUUID().toString(),
    val pondId: String,
    val cycleId: String? = null,
    val dateTimeMillis: Long = System.currentTimeMillis(),
    val doMgL: Double? = null,
    val ph: Double? = null,
    val tempC: Double? = null,
    val ammoniaMgL: Double? = null,
    val nitriteMgL: Double? = null,
    val salinityPpt: Double? = null,
    val turbidityCm: Double? = null,
    val alkalinityMgL: Double? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = createdAt,
    val deletedAt: Long? = null,
    val syncState: SyncState = SyncState.LOCAL
)

data class SafeRange(
    val id: String = UUID.randomUUID().toString(),
    val species: String,
    val parameter: String,
    val minOk: Double,
    val maxOk: Double,
    val warnLow: Double? = null,
    val warnHigh: Double? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = createdAt,
    val deletedAt: Long? = null,
    val syncState: SyncState = SyncState.LOCAL
)

data class FishSampling(
    val id: String = UUID.randomUUID().toString(),
    val cycleId: String,
    val date: LocalDate,
    val sampleCount: Int,
    val totalWeightG: Double,
    val avgWeightG: Double,
    val adgGPerDay: Double? = null,
    val sgrPct: Double? = null,
    val estimatedSurvivors: Int,
    val biomassKg: Double,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = createdAt,
    val deletedAt: Long? = null,
    val syncState: SyncState = SyncState.LOCAL
)

data class FishFeedLog(
    val id: String = UUID.randomUUID().toString(),
    val cycleId: String,
    val date: LocalDate,
    val itemId: String? = null,
    val feedName: String,
    val qtyKg: Double,
    val proteinPct: Double? = null,
    val feedingRatePctBiomass: Double? = null,
    val costMinor: Long,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = createdAt,
    val deletedAt: Long? = null,
    val syncState: SyncState = SyncState.LOCAL,
    val enteredCurrency: String? = null,
    val enteredAmountMinor: Long? = null,
    val fxRateUsed: Double? = null
)

data class PondEvent(
    val id: String = UUID.randomUUID().toString(),
    val cycleId: String,
    val date: LocalDate,
    val type: PondEventType,
    val productOrAction: String,
    val qtyText: String? = null,
    val costMinor: Long? = null,
    val note: String? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = createdAt,
    val deletedAt: Long? = null,
    val syncState: SyncState = SyncState.LOCAL,
    val enteredCurrency: String? = null,
    val enteredAmountMinor: Long? = null,
    val fxRateUsed: Double? = null
)

data class FishHarvest(
    val id: String = UUID.randomUUID().toString(),
    val cycleId: String,
    val date: LocalDate,
    val partialOrFinal: String,
    val species: String,
    val kgHarvested: Double,
    val avgWeightG: Double? = null,
    val pricePerKgMinor: Long,
    val totalAmountMinor: Long,
    val buyer: String? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = createdAt,
    val deletedAt: Long? = null,
    val syncState: SyncState = SyncState.LOCAL,
    val enteredCurrency: String? = null,
    val enteredAmountMinor: Long? = null,
    val fxRateUsed: Double? = null
)

data class PondSnapshot(
    val pond: Pond,
    val activeCycle: Cycle?,
    val stockedCount: Int,
    val speciesSummary: String,
    val latestSampling: FishSampling?,
    val estimatedSurvivors: Int,
    val survivalPct: Double?,
    val biomassKg: Double,
    val totalFeedKg: Double,
    val fcr: Double?,
    val latestWater: WaterQuality?,
    val waterVitals: List<VitalReading>,
    val hasWaterAlert: Boolean,
    val totalHarvestKg: Double
)

data class FishCycleEconomics(
    val pond: Pond,
    val cycle: Cycle,
    val stockedCount: Int,
    val survivalPct: Double?,
    val biomassKg: Double,
    val harvestedKg: Double,
    val totalFeedKg: Double,
    val fcr: Double?,
    val sgrPct: Double?,
    val costMinor: Long,
    val revenueMinor: Long,
    val netProfitMinor: Long,
    val costPerKgMinor: Long?
)

data class FishCycleComparison(
    val current: FishCycleEconomics,
    val previous: FishCycleEconomics,
    val survivalDeltaPct: Double?,
    val fcrDelta: Double?,
    val costPerKgDeltaMinor: Long?,
    val profitDeltaMinor: Long
)
