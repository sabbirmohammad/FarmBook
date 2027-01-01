package com.farmbook.app.feature.cow

import android.content.Context
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.farmbook.app.R
import com.farmbook.app.core.common.units.LengthUnit
import com.farmbook.app.core.common.units.WeightUnit
import com.farmbook.app.core.navigation.FarmBookRoute
import com.farmbook.app.domain.formulas.BreedingStage
import com.farmbook.app.domain.formulas.CowFormulas
import com.farmbook.app.domain.formulas.FarmFormulas
import com.farmbook.app.domain.model.Animal
import com.farmbook.app.domain.model.AnimalAdgRank
import com.farmbook.app.domain.model.AnimalMode
import com.farmbook.app.domain.model.AnimalSex
import com.farmbook.app.domain.model.AnimalSource
import com.farmbook.app.domain.model.AnimalStatus
import com.farmbook.app.domain.model.AnimalWeight
import com.farmbook.app.domain.model.BreedingEvent
import com.farmbook.app.domain.model.BreedingEventType
import com.farmbook.app.domain.model.CategoryTotal
import com.farmbook.app.domain.model.FeedLog
import com.farmbook.app.domain.model.HealthEvent
import com.farmbook.app.domain.model.InventoryBalance
import com.farmbook.app.domain.model.InventoryCategory
import com.farmbook.app.domain.model.LedgerEntry
import com.farmbook.app.domain.model.LedgerKind
import com.farmbook.app.domain.model.MilkRecord
import com.farmbook.app.domain.model.MonthlyCashPoint
import com.farmbook.app.domain.model.OverdueAnimal
import com.farmbook.app.domain.model.ProjectPnL
import com.farmbook.app.domain.model.TargetCurve
import com.farmbook.app.domain.model.TaskItem
import com.farmbook.app.domain.model.TaskSource
import com.farmbook.app.domain.model.UnitType
import com.farmbook.app.domain.model.WeightMethod
import com.farmbook.app.domain.repository.CowCareRepository
import com.farmbook.app.domain.repository.CowRepository
import com.farmbook.app.domain.repository.FarmRepository
import com.farmbook.app.domain.repository.FinanceRepository
import com.farmbook.app.domain.repository.LabourInventoryRepository
import com.farmbook.app.domain.repository.UserPreferencesRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import java.time.LocalDate
import java.time.YearMonth
import java.time.temporal.ChronoUnit
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class HerdSortOption {
    TAG,
    ADG,
    LAST_WEIGHED
}

data class AnimalSummaryRow(
    val animal: Animal,
    val latestWeight: AnimalWeight?,
    val previousWeight: AnimalWeight?,
    val deltaKg: Double?,
    val adgKgPerDay: Double?,
    val daysSinceLastWeighing: Int?,
    val isOverdueWeighing: Boolean,
    val calibrationFactor: Double?
)

data class DailyMilkTotal(val date: LocalDate, val totalLitres: Double)

data class CowHubUiState(
    val isLoading: Boolean = true,
    val projectId: String = "",
    val animals: List<Animal> = emptyList(),
    val filteredRows: List<AnimalSummaryRow> = emptyList(),
    val overdueWeighingCount: Int = 0,
    val milkingCandidates: List<Animal> = emptyList(),
    val milkRecords: List<MilkRecord> = emptyList(),
    val todayMilkLitres: Double = 0.0,
    val dailyMilkTotals: List<DailyMilkTotal> = emptyList(),
    val activeMilkWithdrawals: Map<String, LocalDate> = emptyMap(),
    val activeMeatWithdrawals: Map<String, LocalDate> = emptyMap(),
    val breedingEvents: List<BreedingEvent> = emptyList(),
    val breedingStageCounts: Map<BreedingStage, Int> = emptyMap(),
    val healthEvents: List<HealthEvent> = emptyList(),
    val feedLogs: List<FeedLog> = emptyList(),
    val feedInventory: List<InventoryBalance> = emptyList(),
    val feedCostPerDayMinor: Long? = null,
    val feedCostPerLitreMinor: Long? = null,
    val beefFeedPerKgGain: Double? = null,
    val projectEntries: List<LedgerEntry> = emptyList(),
    val projectPnl: ProjectPnL? = null,
    val costBreakdown: List<CategoryTotal> = emptyList(),
    val monthlyTrend: List<MonthlyCashPoint> = emptyList(),
    val adgRanking: List<AnimalAdgRank> = emptyList(),
    val animalProfits: List<com.farmbook.app.domain.model.AnimalProfitSummary> = emptyList(),
    val unitEconomics: com.farmbook.app.domain.model.CowUnitEconomicsSummary =
        com.farmbook.app.domain.model.CowUnitEconomicsSummary(),
    val targetCurves: List<TargetCurve> = emptyList(),
    val searchQuery: String = "",
    val modeFilter: AnimalMode? = null,
    val statusFilter: AnimalStatus? = AnimalStatus.ACTIVE,
    val sortOption: HerdSortOption = HerdSortOption.TAG,
    val weightUnit: WeightUnit = WeightUnit.KG,
    val lengthUnit: LengthUnit = LengthUnit.CM,
    val currencyCode: String = "USD",
    val hapticsEnabled: Boolean = true
)

private data class HerdCoreBundle(
    val animals: List<Animal>,
    val weights: List<AnimalWeight>,
    val overdue: List<OverdueAnimal>,
    val adgRanking: List<AnimalAdgRank>,
    val curves: List<TargetCurve>
)

private data class HerdCareBundle(
    val milk: List<MilkRecord>,
    val breeding: List<BreedingEvent>,
    val health: List<HealthEvent>,
    val feed: List<FeedLog>,
    val inventory: List<InventoryBalance>
)

private data class HerdFinanceBundle(
    val entries: List<LedgerEntry>,
    val pnl: ProjectPnL,
    val breakdown: List<CategoryTotal>,
    val trend: List<MonthlyCashPoint>
)

private data class HerdFilterState(
    val query: String = "",
    val mode: AnimalMode? = null,
    val status: AnimalStatus? = AnimalStatus.ACTIVE,
    val sort: HerdSortOption = HerdSortOption.TAG
)

@HiltViewModel
class CowHubViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val cowRepository: CowRepository,
    private val cowCareRepository: CowCareRepository,
    private val financeRepository: FinanceRepository,
    private val labourInventoryRepository: LabourInventoryRepository,
    private val farmRepository: FarmRepository,
    preferencesRepository: UserPreferencesRepository,
    @ApplicationContext private val appContext: Context
) : ViewModel() {

    private val projectId: String = savedStateHandle.toRoute<FarmBookRoute.ProjectHub>().projectId
    private val filterFlow = MutableStateFlow(HerdFilterState())
    private val today = LocalDate.now()
    private val monthStart = YearMonth.from(today).atDay(1)

    private val coreBundleFlow: Flow<HerdCoreBundle> = combine(
        cowRepository.observeAnimals(projectId),
        cowRepository.observeProjectWeights(projectId),
        cowRepository.observeOverdueWeighing(projectId, 14, today),
        cowRepository.observeHerdAdgRanking(projectId),
        cowRepository.observeTargetCurves(projectId)
    ) { animals, weights, overdue, ranking, curves ->
        HerdCoreBundle(animals, weights, overdue, ranking, curves)
    }

    private val careBundleFlow: Flow<HerdCareBundle> = combine(
        cowCareRepository.observeProjectMilkRecords(projectId),
        cowCareRepository.observeProjectBreedingEvents(projectId),
        cowCareRepository.observeProjectHealthEvents(projectId),
        cowCareRepository.observeProjectFeedLogs(projectId),
        labourInventoryRepository.observeInventoryBalances(projectId)
    ) { milk, breeding, health, feed, inventory ->
        HerdCareBundle(milk, breeding, health, feed, inventory)
    }

    private val financeBundleFlow: Flow<HerdFinanceBundle> = combine(
        financeRepository.observeProjectEntries(projectId),
        financeRepository.observeProjectPnL(projectId, monthStart, today),
        financeRepository.observeCostBreakdown(projectId, monthStart, today),
        financeRepository.observeMonthlyTrend(projectId, 6)
    ) { entries, pnl, breakdown, trend ->
        HerdFinanceBundle(entries, pnl, breakdown, trend)
    }

    val uiState: StateFlow<CowHubUiState> = combine(
        coreBundleFlow,
        careBundleFlow,
        financeBundleFlow,
        preferencesRepository.preferences,
        filterFlow
    ) { core, care, finance, prefs, filters ->
        buildState(
            core,
            care,
            finance,
            prefs.weightUnit,
            prefs.lengthUnit,
            prefs.currencyCode,
            prefs.hapticsEnabled,
            filters
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = CowHubUiState(projectId = projectId)
    )

    private fun buildState(
        core: HerdCoreBundle,
        care: HerdCareBundle,
        finance: HerdFinanceBundle,
        weightUnit: WeightUnit,
        lengthUnit: LengthUnit,
        currencyCode: String,
        hapticsEnabled: Boolean,
        filters: HerdFilterState
    ): CowHubUiState {
        val weightsByAnimal = core.weights.groupBy { it.animalId }
        val overdueIds = core.overdue.map { it.animal.id }.toSet()
        val rows = buildSummaryRows(core.animals, weightsByAnimal, overdueIds, filters)
        val milkDaily = care.milk.groupBy { it.date }
            .entries.sortedBy { it.key }
            .map { (d, list) -> DailyMilkTotal(d, list.sumOf { it.totalLitres }) }
        val healthByAnimal = care.health.groupBy { it.animalId }
        val milkWds = healthByAnimal.mapNotNull { (id, ev) ->
            CowFormulas.activeMilkWithdrawalEndDate(ev, today)?.let { id to it }
        }.toMap()
        val meatWds = healthByAnimal.mapNotNull { (id, ev) ->
            CowFormulas.activeMeatWithdrawalEndDate(ev, today)?.let { id to it }
        }.toMap()
        val breedingByAnimal = care.breeding.groupBy { it.animalId }
        val stageCounts = core.animals
            .filter { it.status == AnimalStatus.ACTIVE && it.sex == AnimalSex.FEMALE }
            .groupingBy { CowFormulas.classifyBreedingStage(breedingByAnimal[it.id].orEmpty(), today) }
            .eachCount()

        val feedMetrics = computeFeedEconomics(care.feed, care.milk, core.animals, weightsByAnimal)
        val windowStart = today.minusDays(29)
        val recentFeed30d = care.feed.filter { !it.date.isBefore(windowStart) }
        val recentMilk30dLitres = care.milk.filter { !it.date.isBefore(windowStart) }.sumOf { it.totalLitres }
        val milkKeywords = setOf("milk", "দুধ", appContext.getString(R.string.project_tab_milk))
        val recentMilkIncome = finance.entries
            .filter { !it.date.isBefore(windowStart) && CowFormulas.isMilkIncomeEntry(it, milkKeywords) }
            .sumOf { it.amountMinor }
        val recentFeedCost = recentFeed30d.sumOf { it.costMinor }
        val unitEcon = com.farmbook.app.domain.model.CowUnitEconomicsSummary(
            feedCostPerDayMinor = feedMetrics.first,
            feedCostPerLitreMinor = feedMetrics.second,
            beefFeedPerKgGain = feedMetrics.third,
            recent30dFeedCostMinor = recentFeedCost,
            recent30dMilkLitres = recentMilk30dLitres,
            recent30dMilkIncomeMinor = recentMilkIncome,
            recent30dMilkMarginMinor = CowFormulas.computeDairyFeedMarginMinor(recentMilkIncome, recentFeedCost)
        )
        val animalProfits = CowFormulas.computeAnimalProfitSummaries(core.animals, care.feed, finance.entries)

        return CowHubUiState(
            isLoading = false,
            projectId = projectId,
            animals = core.animals,
            filteredRows = rows,
            overdueWeighingCount = core.overdue.size,
            milkingCandidates = core.animals.filter { CowFormulas.isDairyMilkingCandidate(it) },
            milkRecords = care.milk,
            todayMilkLitres = care.milk.filter { it.date == today }.sumOf { it.totalLitres },
            dailyMilkTotals = milkDaily,
            activeMilkWithdrawals = milkWds,
            activeMeatWithdrawals = meatWds,
            breedingEvents = care.breeding,
            breedingStageCounts = stageCounts,
            healthEvents = care.health,
            feedLogs = care.feed,
            feedInventory = care.inventory.filter { it.item.category == InventoryCategory.FEED },
            feedCostPerDayMinor = feedMetrics.first,
            feedCostPerLitreMinor = feedMetrics.second,
            beefFeedPerKgGain = feedMetrics.third,
            projectEntries = finance.entries,
            projectPnl = finance.pnl,
            costBreakdown = finance.breakdown,
            monthlyTrend = finance.trend,
            adgRanking = core.adgRanking,
            animalProfits = animalProfits,
            unitEconomics = unitEcon,
            targetCurves = defaultCowTargetCurves(core.curves, projectId),
            searchQuery = filters.query,
            modeFilter = filters.mode,
            statusFilter = filters.status,
            sortOption = filters.sort,
            weightUnit = weightUnit,
            lengthUnit = lengthUnit,
            currencyCode = currencyCode,
            hapticsEnabled = hapticsEnabled
        )
    }

    private fun buildSummaryRows(
        animals: List<Animal>,
        weightsByAnimal: Map<String, List<AnimalWeight>>,
        overdueIds: Set<String>,
        filters: HerdFilterState
    ): List<AnimalSummaryRow> {
        val mapped = animals.asSequence()
            .filter { matchesFilters(it, filters) }
            .map { animal -> toAnimalSummaryRow(animal, weightsByAnimal[animal.id].orEmpty(), animal.id in overdueIds) }
            .toList()
        return when (filters.sort) {
            HerdSortOption.TAG -> mapped.sortedBy { it.animal.tag }
            HerdSortOption.ADG -> mapped.sortedByDescending { it.adgKgPerDay ?: Double.NEGATIVE_INFINITY }
            HerdSortOption.LAST_WEIGHED -> mapped.sortedByDescending { it.daysSinceLastWeighing ?: Int.MAX_VALUE }
        }
    }

    private fun matchesFilters(animal: Animal, filters: HerdFilterState): Boolean {
        val statusOk = filters.status == null || animal.status == filters.status
        val modeOk = filters.mode == null || animal.mode == filters.mode
        val q = filters.query.trim()
        val queryOk = q.isEmpty() ||
            animal.tag.contains(q, true) ||
            animal.name.orEmpty().contains(q, true) ||
            animal.breed.contains(q, true)
        return statusOk && modeOk && queryOk
    }

    private fun toAnimalSummaryRow(
        animal: Animal,
        rawHistory: List<AnimalWeight>,
        isOverdue: Boolean
    ): AnimalSummaryRow {
        val history = rawHistory.sortedBy { it.date }
        val latest = history.lastOrNull()
        val prev = history.getOrNull(history.size - 2)
        val days = if (latest != null && prev != null) {
            ChronoUnit.DAYS.between(prev.date, latest.date).toInt()
        } else {
            null
        }
        val adg = if (latest != null && prev != null && days != null) {
            FarmFormulas.adg(prev.weightKg, latest.weightKg, days)
        } else {
            null
        }
        return AnimalSummaryRow(
            animal = animal,
            latestWeight = latest,
            previousWeight = prev,
            deltaKg = if (latest != null && prev != null) latest.weightKg - prev.weightKg else null,
            adgKgPerDay = adg,
            daysSinceLastWeighing = latest?.let { ChronoUnit.DAYS.between(it.date, today).toInt() },
            isOverdueWeighing = isOverdue,
            calibrationFactor = history.lastOrNull { it.calibrationFactor != null }?.calibrationFactor
        )
    }

    private fun computeFeedEconomics(
        feedLogs: List<FeedLog>,
        milkRecords: List<MilkRecord>,
        animals: List<Animal>,
        weightsByAnimal: Map<String, List<AnimalWeight>>
    ): Triple<Long?, Long?, Double?> {
        val windowStart = today.minusDays(29)
        val recentFeed = feedLogs.filter { !it.date.isBefore(windowStart) }
        val totalFeedCost = recentFeed.sumOf { it.costMinor }
        val distinctDays = recentFeed.map { it.date }.distinct().size
        val costPerDay = if (distinctDays > 0) totalFeedCost / distinctDays else null
        val recentMilkLitres = milkRecords.filter { !it.date.isBefore(windowStart) }.sumOf { it.totalLitres }
        val costPerLitre = CowFormulas.feedCostPerLitreMinor(totalFeedCost, recentMilkLitres)

        val beefGainKg = animals.filter { it.mode == AnimalMode.BEEF }.sumOf { beef ->
            val list = weightsByAnimal[beef.id].orEmpty().sortedBy { it.date }
            val recent = list.filter { !it.date.isBefore(windowStart) }
            val pair = if (recent.size >=
                2
            ) {
                recent.first() to recent.last()
            } else if (list.size >= 2) {
                list[list.size - 2] to list.last()
            } else {
                null
            }
            pair?.let { (a, b) -> (b.weightKg - a.weightKg).coerceAtLeast(0.0) } ?: 0.0
        }
        val beefFeedKg = recentFeed.sumOf { it.qtyKg }
        val fcr = FarmFormulas.fcr(beefFeedKg, beefGainKg)
        return Triple(costPerDay, costPerLitre, fcr)
    }

    fun updateFilters(
        query: String = filterFlow.value.query,
        mode: AnimalMode? = filterFlow.value.mode,
        status: AnimalStatus? = filterFlow.value.status,
        sort: HerdSortOption = filterFlow.value.sort
    ) {
        filterFlow.value = HerdFilterState(query, mode, status, sort)
    }

    fun saveAnimal(animal: Animal) {
        viewModelScope.launch { cowRepository.saveAnimal(animal) }
    }

    fun saveWeight(weight: AnimalWeight, calibratedScaleKg: Double? = null) {
        viewModelScope.launch {
            cowRepository.saveWeight(CowFormulas.applyCalibratedScaleReading(weight, calibratedScaleKg))
        }
    }

    fun saveMilkBatch(date: LocalDate, entries: Map<String, Pair<Double, Double>>) {
        viewModelScope.launch {
            val existingToday = uiState.value.milkRecords
                .filter { it.date == date }
                .associateBy { it.animalId }
            val records = entries.mapNotNull { (animalId, amPm) ->
                val (am, pm) = amPm
                if (am <= 0.0 && pm <= 0.0) return@mapNotNull null
                val prior = existingToday[animalId]
                MilkRecord(
                    id = prior?.id ?: java.util.UUID.randomUUID().toString(),
                    animalId = animalId,
                    date = date,
                    amLitres = am,
                    pmLitres = pm
                )
            }
            if (records.isNotEmpty()) {
                cowCareRepository.saveMilkRecords(records)
            }
        }
    }

    fun saveBreedingEvent(
        event: BreedingEvent,
        calfTag: String? = null,
        calfName: String? = null,
        calfSex: AnimalSex = AnimalSex.FEMALE
    ) {
        viewModelScope.launch {
            var finalEvent = event
            if ((event.type == BreedingEventType.AI || event.type == BreedingEventType.NATURAL) &&
                event.expectedCalvingDate == null
            ) {
                finalEvent = event.copy(expectedCalvingDate = FarmFormulas.expectedCalving(event.date))
            }
            if (event.type == BreedingEventType.CALVING && !calfTag.isNullOrBlank()) {
                val dam = uiState.value.animals.firstOrNull { it.id == event.animalId }
                val calf = Animal(
                    projectId = projectId,
                    tag = calfTag.trim(),
                    name = calfName?.trim()?.ifBlank { null },
                    breed = dam?.breed ?: "breed.holstein_cross",
                    sex = calfSex,
                    dob = event.date,
                    dobEstimated = false,
                    mode = AnimalMode.CALF,
                    source = AnimalSource.BORN,
                    damId = event.animalId,
                    groupName = dam?.groupName
                )
                cowRepository.saveAnimal(calf)
                finalEvent = finalEvent.copy(calfAnimalId = calf.id)
            }
            cowCareRepository.saveBreedingEvent(finalEvent)
        }
    }

    fun saveHealthEvent(event: HealthEvent) {
        viewModelScope.launch {
            cowCareRepository.saveHealthEvent(event)
            val cost = event.costMinor
            if (cost != null && cost > 0L) {
                financeRepository.saveEntry(
                    LedgerEntry(
                        projectId = projectId,
                        unitType = UnitType.ANIMAL,
                        unitId = event.animalId,
                        kind = LedgerKind.EXPENSE,
                        category = appContext.getString(R.string.cow_vet_category),
                        amountMinor = cost,
                        date = event.date,
                        note = event.name,
                        enteredCurrency = event.enteredCurrency,
                        enteredAmountMinor = event.enteredAmountMinor,
                        fxRateUsed = event.fxRateUsed
                    )
                )
            }
            val due = event.nextDueDate
            if (due != null) {
                val tag = uiState.value.animals.firstOrNull { it.id == event.animalId }?.tag
                    ?: appContext.getString(R.string.cow_default_animal_label)
                farmRepository.saveTask(
                    TaskItem(
                        projectId = projectId,
                        unitType = UnitType.ANIMAL,
                        unitId = event.animalId,
                        title = "$tag · ${event.name}",
                        dueAt = due,
                        source = TaskSource.AUTO
                    )
                )
            }
        }
    }

    fun saveFeedLog(log: FeedLog, createExpenseIfCustom: Boolean) {
        viewModelScope.launch {
            val usedCostMinor = if (log.itemId != null && log.qtyKg > 0.0) {
                labourInventoryRepository.consumeStockForActivity(
                    itemId = log.itemId,
                    projectId = projectId,
                    qty = log.qtyKg,
                    date = log.date,
                    linkedLogId = log.id
                )
            } else {
                0L
            }
            val finalLog = if (log.itemId != null && log.costMinor <= 0L && usedCostMinor > 0L) {
                log.copy(costMinor = usedCostMinor)
            } else {
                log
            }
            cowCareRepository.saveFeedLog(finalLog)
            if (log.itemId == null && createExpenseIfCustom && finalLog.costMinor > 0L) {
                financeRepository.saveEntry(
                    LedgerEntry(
                        projectId = projectId,
                        unitType = finalLog.animalId?.let { UnitType.ANIMAL },
                        unitId = finalLog.animalId,
                        kind = LedgerKind.EXPENSE,
                        category = appContext.getString(R.string.cow_feed_category),
                        amountMinor = finalLog.costMinor,
                        date = finalLog.date,
                        qty = finalLog.qtyKg,
                        unitName = appContext.getString(R.string.unit_weight_kg),
                        note = finalLog.feedName,
                        enteredCurrency = finalLog.enteredCurrency,
                        enteredAmountMinor = finalLog.enteredAmountMinor,
                        fxRateUsed = finalLog.fxRateUsed
                    )
                )
            }
        }
    }

    fun saveTargetCurve(curve: TargetCurve, targetKg: Double) {
        if (targetKg <= 0.0) return
        val stableId = curve.id.ifBlank {
            "cow-curve-$projectId-${curve.breedOrMode.lowercase()}-${curve.ageMonths}"
        }
        viewModelScope.launch {
            cowRepository.saveTargetCurves(
                listOf(curve.copy(id = stableId, projectId = projectId, targetKg = targetKg))
            )
        }
    }
}
