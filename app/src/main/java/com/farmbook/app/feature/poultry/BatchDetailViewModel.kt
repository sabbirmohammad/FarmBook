package com.farmbook.app.feature.poultry

import android.content.Context
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.farmbook.app.R
import com.farmbook.app.core.common.format.MoneyAudit
import com.farmbook.app.core.common.units.FeedUnit
import com.farmbook.app.core.common.units.TemperatureUnit
import com.farmbook.app.core.navigation.FarmBookRoute
import com.farmbook.app.domain.formulas.BatchClosingReport
import com.farmbook.app.domain.formulas.InventoryValuationFormulas
import com.farmbook.app.domain.formulas.PoultryFormulas
import com.farmbook.app.domain.model.Batch
import com.farmbook.app.domain.model.BatchDaily
import com.farmbook.app.domain.model.BatchHealthEvent
import com.farmbook.app.domain.model.BatchSnapshot
import com.farmbook.app.domain.model.BatchStatus
import com.farmbook.app.domain.model.BatchWeighing
import com.farmbook.app.domain.model.EggRecord
import com.farmbook.app.domain.model.InventoryBalance
import com.farmbook.app.domain.model.InventoryCategory
import com.farmbook.app.domain.model.LedgerEntry
import com.farmbook.app.domain.model.LedgerKind
import com.farmbook.app.domain.model.StandardCurve
import com.farmbook.app.domain.model.StockMovement
import com.farmbook.app.domain.model.UnitProfit
import com.farmbook.app.domain.model.UnitType
import com.farmbook.app.domain.repository.FinanceRepository
import com.farmbook.app.domain.repository.LabourInventoryRepository
import com.farmbook.app.domain.repository.PoultryCareRepository
import com.farmbook.app.domain.repository.PoultryRepository
import com.farmbook.app.domain.repository.UserPreferencesRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class BatchDetailUiState(
    val isLoading: Boolean = true,
    val projectId: String = "",
    val snapshot: BatchSnapshot? = null,
    val dailies: List<BatchDaily> = emptyList(),
    val weighings: List<BatchWeighing> = emptyList(),
    val eggRecords: List<EggRecord> = emptyList(),
    val healthEvents: List<BatchHealthEvent> = emptyList(),
    val strainCurves: List<StandardCurve> = emptyList(),
    val feedInventory: List<InventoryBalance> = emptyList(),
    val consumedFeedCostMinor: Long = 0L,
    val totalBatchCostMinor: Long = 0L,
    val closingReport: BatchClosingReport? = null,
    val unitProfit: UnitProfit? = null,
    val feedUnit: FeedUnit = FeedUnit.KG,
    val temperatureUnit: TemperatureUnit = TemperatureUnit.CELSIUS
)

data class BatchCloseSaleRequest(
    val closedDate: LocalDate = LocalDate.now(),
    val soldBirdsCount: Int? = null,
    val soldWeightKg: Double? = null,
    val revenueMinor: Long = 0L,
    val paidMinor: Long = 0L,
    val buyerName: String = "",
    val paymentMethod: String = "Cash",
    val note: String = "",
    val audit: MoneyAudit? = null
)

private data class BatchRecordsBundle(
    val batch: Batch?,
    val dailies: List<BatchDaily>,
    val weighings: List<BatchWeighing>,
    val eggs: List<EggRecord>,
    val health: List<BatchHealthEvent>
)

private data class BatchOpsBundle(
    val curves: List<StandardCurve>,
    val profit: UnitProfit,
    val feedInventory: List<InventoryBalance>,
    val movements: List<StockMovement>
)

@HiltViewModel
class BatchDetailViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val poultryRepository: PoultryRepository,
    private val poultryCareRepository: PoultryCareRepository,
    private val financeRepository: FinanceRepository,
    private val labourInventoryRepository: LabourInventoryRepository,
    preferencesRepository: UserPreferencesRepository,
    @ApplicationContext private val appContext: Context
) : ViewModel() {

    private val route = savedStateHandle.toRoute<FarmBookRoute.BatchDetail>()
    private val projectId: String = route.projectId
    private val batchId: String = route.batchId

    private val recordsFlow: Flow<BatchRecordsBundle> = combine(
        poultryRepository.observeBatch(batchId),
        poultryRepository.observeBatchDailies(batchId),
        poultryRepository.observeBatchWeighings(batchId),
        poultryCareRepository.observeBatchEggRecords(batchId),
        poultryCareRepository.observeBatchHealthEvents(batchId)
    ) { batch, dailies, weighings, eggs, health ->
        BatchRecordsBundle(batch, dailies, weighings, eggs, health)
    }

    private val opsFlow: Flow<BatchOpsBundle> = combine(
        poultryRepository.observeStandardCurvesForProject(projectId),
        financeRepository.observeUnitProfit(UnitType.BATCH, batchId),
        labourInventoryRepository.observeInventoryBalances(projectId),
        labourInventoryRepository.observeProjectStockMovements(projectId)
    ) { curves, profit, inventory, movements ->
        BatchOpsBundle(
            curves = curves,
            profit = profit,
            feedInventory = inventory.filter { it.item.category == InventoryCategory.FEED },
            movements = movements
        )
    }

    val uiState: StateFlow<BatchDetailUiState> = combine(
        recordsFlow,
        opsFlow,
        preferencesRepository.preferences
    ) { records, ops, prefs ->
        val today = LocalDate.now()
        val batch = records.batch
        if (batch == null) {
            BatchDetailUiState(isLoading = false, projectId = projectId)
        } else {
            val snap = PoultryFormulas.computeBatchSnapshot(
                batch = batch,
                dailies = records.dailies,
                weighings = records.weighings,
                eggs = records.eggs,
                today = today
            )
            val allCurves = ops.curves.ifEmpty { PoultryFormulas.defaultStandardCurves() }
            val matchingCurves = allCurves.filter {
                it.strain.equals(batch.strain, ignoreCase = true) ||
                    it.birdType == batch.batchType
            }
            val dailyIds = records.dailies.map { it.id }.toSet()
            val feedCostMinor = InventoryValuationFormulas.linkedConsumptionCostMinor(dailyIds, ops.movements)
            val directCost = maxOf(ops.profit.costMinor, batch.chickCostMinor)
            val totalCost = directCost + feedCostMinor
            val effectiveUnitProfit = ops.profit.copy(
                costMinor = totalCost,
                netMinor = ops.profit.incomeMinor - totalCost
            )
            BatchDetailUiState(
                isLoading = false,
                projectId = projectId,
                snapshot = snap,
                dailies = records.dailies.sortedByDescending { it.date },
                weighings = records.weighings.sortedBy { it.ageDays },
                eggRecords = records.eggs.sortedBy { it.date },
                healthEvents = records.health.sortedBy { it.date },
                strainCurves = matchingCurves.ifEmpty { allCurves }.sortedBy { it.dayOrWeek },
                feedInventory = ops.feedInventory,
                consumedFeedCostMinor = feedCostMinor,
                totalBatchCostMinor = totalCost,
                closingReport = PoultryFormulas.computeClosingReport(snap, totalCost),
                unitProfit = effectiveUnitProfit,
                feedUnit = prefs.feedUnit,
                temperatureUnit = prefs.temperatureUnit
            )
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = BatchDetailUiState(projectId = projectId)
    )

    fun saveDaily(daily: BatchDaily, feedItemId: String? = null) {
        viewModelScope.launch {
            val existing = poultryRepository.getDailyForDate(daily.batchId, daily.date)
            val merged = if (existing != null) daily.copy(id = existing.id) else daily
            poultryRepository.saveDaily(merged)
            if (feedItemId != null && daily.feedKg > 0.0) {
                labourInventoryRepository.syncUsageMovementForLog(
                    itemId = feedItemId,
                    projectId = projectId,
                    linkedLogId = merged.id,
                    newQty = daily.feedKg,
                    date = daily.date
                )
            }
        }
    }

    fun saveWeighing(sampleCount: Int, totalWeightKg: Double, individualWeightsG: List<Double>) {
        val snap = uiState.value.snapshot ?: return
        viewModelScope.launch {
            val date = LocalDate.now()
            val ageDays = ChronoUnit.DAYS.between(snap.batch.placementDate, date).toInt().coerceAtLeast(1)
            val stats = PoultryFormulas.analyzeIndividualWeightsG(individualWeightsG)
            val count = stats?.sampleCount ?: sampleCount
            val kg = stats?.totalWeightKg ?: totalWeightKg
            val avgG = stats?.avgWeightG ?: PoultryFormulas.sampleAvgWeightG(kg, count) ?: return@launch
            val fcr = PoultryFormulas.cumulativeFcr(snap.totalFeedKg, snap.liveCount, avgG)
            poultryRepository.saveWeighing(
                BatchWeighing(
                    batchId = batchId,
                    date = date,
                    ageDays = ageDays,
                    sampleCount = count,
                    totalWeightKg = kg,
                    avgWeightG = avgG,
                    uniformityPct = stats?.uniformityPct,
                    cvPct = stats?.cvPct,
                    fcrSoFar = fcr
                )
            )
        }
    }

    fun loadStandardVaccines() {
        val batch = uiState.value.snapshot?.batch ?: return
        viewModelScope.launch {
            poultryCareRepository.saveHealthEvents(PoultryFormulas.defaultVaccinationSchedule(batch))
        }
    }

    fun toggleHealthDone(event: BatchHealthEvent) {
        viewModelScope.launch {
            poultryCareRepository.saveHealthEvents(listOf(event.copy(done = !event.done)))
        }
    }

    fun closeBatch(request: BatchCloseSaleRequest = BatchCloseSaleRequest()) {
        val batch = uiState.value.snapshot?.batch ?: return
        viewModelScope.launch {
            poultryRepository.saveBatch(batch.copy(status = BatchStatus.CLOSED, closedDate = request.closedDate))
            if (request.revenueMinor > 0L) {
                val soldQty = request.soldWeightKg ?: request.soldBirdsCount?.toDouble()
                val unitRes = if (request.soldWeightKg != null) {
                    R.string.unit_weight_kg
                } else {
                    R.string.poultry_unit_bird
                }
                val rateMinor = soldQty?.takeIf { it > 0.0 }?.let { (request.revenueMinor / it).toLong() }
                financeRepository.saveEntry(
                    LedgerEntry(
                        projectId = projectId,
                        unitType = UnitType.BATCH,
                        unitId = batchId,
                        kind = LedgerKind.INCOME,
                        category = appContext.getString(R.string.poultry_cat_batch_sale),
                        amountMinor = request.revenueMinor,
                        paidAmountMinor = request.paidMinor.coerceIn(0L, request.revenueMinor),
                        paymentMethod = request.paymentMethod,
                        date = request.closedDate,
                        qty = soldQty,
                        unitName = appContext.getString(unitRes),
                        ratePerUnitMinor = rateMinor,
                        partyName = request.buyerName.trim().ifBlank { null },
                        note = request.note.trim().ifBlank { batch.batchCode },
                        enteredCurrency = request.audit?.enteredCurrency,
                        enteredAmountMinor = request.audit?.enteredAmountMinor,
                        fxRateUsed = request.audit?.fxRateUsed
                    )
                )
            }
        }
    }
}
