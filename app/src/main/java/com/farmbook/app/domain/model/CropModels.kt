package com.farmbook.app.domain.model

import com.farmbook.app.core.common.units.AreaUnit
import java.time.LocalDate
import java.util.UUID

data class Plot(
    val id: String = UUID.randomUUID().toString(),
    val projectId: String,
    val name: String,
    val areaSqm: Double,
    val areaDisplayUnit: AreaUnit = AreaUnit.DECIMAL,
    val soilType: String? = null,
    val irrigationSource: String? = null,
    val ownership: PlotOwnership = PlotOwnership.OWN,
    val leaseCostMinor: Long? = null,
    val lat: Double? = null,
    val lng: Double? = null,
    val boundaryJson: String? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val deletedAt: Long? = null,
    val syncState: SyncState = SyncState.LOCAL,
    val enteredCurrency: String? = null,
    val enteredAmountMinor: Long? = null,
    val fxRateUsed: Double? = null
)

data class CropCycle(
    val id: String = UUID.randomUUID().toString(),
    val plotId: String,
    val crop: String,
    val variety: String? = null,
    val season: String,
    val sowDate: LocalDate? = null,
    val expectedHarvestDate: LocalDate? = null,
    val seedQtyKg: Double? = null,
    val seedCostMinor: Long? = null,
    val stage: CropStage = CropStage.GERMINATION,
    val status: CropCycleStatus = CropCycleStatus.GROWING,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val deletedAt: Long? = null,
    val syncState: SyncState = SyncState.LOCAL,
    val enteredCurrency: String? = null,
    val enteredAmountMinor: Long? = null,
    val fxRateUsed: Double? = null
)

data class CropActivity(
    val id: String = UUID.randomUUID().toString(),
    val cycleId: String,
    val date: LocalDate,
    val type: CropActivityType,
    val product: String? = null,
    val dose: String? = null,
    val qty: Double? = null,
    val unit: String? = null,
    val nPct: Double? = null,
    val pPct: Double? = null,
    val kPct: Double? = null,
    val hours: Double? = null,
    val costMinor: Long? = null,
    val phiDays: Int? = null,
    val note: String? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val deletedAt: Long? = null,
    val syncState: SyncState = SyncState.LOCAL,
    val enteredCurrency: String? = null,
    val enteredAmountMinor: Long? = null,
    val fxRateUsed: Double? = null
)

data class Scouting(
    val id: String = UUID.randomUUID().toString(),
    val cycleId: String,
    val date: LocalDate,
    val kind: ScoutingKind,
    val severity1to5: Int,
    val lat: Double? = null,
    val lng: Double? = null,
    val photoUri: String? = null,
    val note: String? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val deletedAt: Long? = null,
    val syncState: SyncState = SyncState.LOCAL
)

data class Rainfall(
    val id: String = UUID.randomUUID().toString(),
    val projectId: String,
    val plotId: String? = null,
    val date: LocalDate,
    val mm: Double,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val deletedAt: Long? = null,
    val syncState: SyncState = SyncState.LOCAL
)

data class SoilTest(
    val id: String = UUID.randomUUID().toString(),
    val plotId: String,
    val date: LocalDate,
    val ph: Double,
    val nKgHa: Double? = null,
    val pKgHa: Double? = null,
    val kKgHa: Double? = null,
    val organicCarbonPct: Double? = null,
    val ecDsM: Double? = null,
    val lab: String? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val deletedAt: Long? = null,
    val syncState: SyncState = SyncState.LOCAL
)

data class CropHarvest(
    val id: String = UUID.randomUUID().toString(),
    val cycleId: String,
    val date: LocalDate,
    val qtyKg: Double,
    val moisturePct: Double? = null,
    val grade: String? = null,
    val storageLocation: String? = null,
    val soldQtyKg: Double? = null,
    val pricePerKgMinor: Long? = null,
    val totalRevenueMinor: Long = 0L,
    val buyer: String? = null,
    val lossQtyKg: Double? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val deletedAt: Long? = null,
    val syncState: SyncState = SyncState.LOCAL,
    val enteredCurrency: String? = null,
    val enteredAmountMinor: Long? = null,
    val fxRateUsed: Double? = null
)

data class NpkTotals(val nKg: Double, val pKg: Double, val kKg: Double)

data class PhiWarning(val product: String, val safeHarvestDate: LocalDate, val daysRemaining: Int)

data class CycleSummary(
    val cycle: CropCycle,
    val plot: Plot,
    val daysSinceSowing: Int?,
    val totalYieldKg: Double,
    val yieldPerDisplayArea: Double?,
    val costMinor: Long,
    val revenueMinor: Long,
    val netProfitMinor: Long,
    val benefitCostRatio: Double?,
    val breakEvenPricePerKgMinor: Long?,
    val costPerKgMinor: Long?,
    val costPerDisplayAreaMinor: Long?,
    val npkTotals: NpkTotals,
    val phiWarnings: List<PhiWarning>
)

data class SeasonComparison(
    val current: CycleSummary,
    val previous: CycleSummary?,
    val yieldDeltaPct: Double?,
    val bcDelta: Double?
)

data class PlotSnapshot(
    val plot: Plot,
    val activeCycle: CropCycle?,
    val latestCycle: CropCycle?,
    val summary: CycleSummary?,
    val latestSoilTest: SoilTest?,
    val scoutingCount: Int,
    val maxScoutingSeverity: Int?
)
