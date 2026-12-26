package com.farmbook.app.feature.home

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.farmbook.app.R
import com.farmbook.app.core.common.format.AppFormatter
import com.farmbook.app.core.common.format.FormatConfig
import com.farmbook.app.core.common.units.LengthUnit
import com.farmbook.app.core.common.units.WeightUnit
import com.farmbook.app.core.designsystem.theme.ProjectModuleType
import com.farmbook.app.domain.formulas.CareRoutineEvaluator
import com.farmbook.app.domain.formulas.CowFormulas
import com.farmbook.app.domain.formulas.FarmFormulas
import com.farmbook.app.domain.formulas.FishFormulas
import com.farmbook.app.domain.formulas.PoultryFormulas
import com.farmbook.app.domain.model.Animal
import com.farmbook.app.domain.model.AnimalStatus
import com.farmbook.app.domain.model.AnimalWeight
import com.farmbook.app.domain.model.Batch
import com.farmbook.app.domain.model.BatchDaily
import com.farmbook.app.domain.model.BatchWeighing
import com.farmbook.app.domain.model.CareRoutine
import com.farmbook.app.domain.model.CropActivity
import com.farmbook.app.domain.model.CropCycle
import com.farmbook.app.domain.model.Cycle
import com.farmbook.app.domain.model.EggRecord
import com.farmbook.app.domain.model.FishFeedLog
import com.farmbook.app.domain.model.FishSampling
import com.farmbook.app.domain.model.InventoryBalance
import com.farmbook.app.domain.model.InventoryCategory
import com.farmbook.app.domain.model.LedgerEntry
import com.farmbook.app.domain.model.LedgerKind
import com.farmbook.app.domain.model.MilkRecord
import com.farmbook.app.domain.model.Plot
import com.farmbook.app.domain.model.Pond
import com.farmbook.app.domain.model.Project
import com.farmbook.app.domain.model.Scouting
import com.farmbook.app.domain.model.TaskItem
import com.farmbook.app.domain.model.TaskSource
import com.farmbook.app.domain.model.UnitType
import com.farmbook.app.domain.model.WaterQuality
import com.farmbook.app.domain.module.ProjectModuleRegistry
import com.farmbook.app.domain.module.QuickAction
import com.farmbook.app.domain.repository.CareRoutineRepository
import com.farmbook.app.domain.repository.FarmModuleRepositories
import com.farmbook.app.domain.repository.FarmRepository
import com.farmbook.app.domain.repository.FinanceRepository
import com.farmbook.app.domain.repository.LabourInventoryRepository
import com.farmbook.app.domain.repository.UserPreferencesRepository
import com.farmbook.app.feature.common.labelRes
import com.farmbook.app.feature.cow.AnimalSummaryRow
import com.farmbook.app.feature.crop.CropStockCoordinator
import com.farmbook.app.feature.routines.RoutineDraft
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import javax.inject.Inject
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class QuickAddUiState(
    val projects: List<Project> = emptyList(),
    val activeProject: Project? = null,
    val currencyCode: String = "USD",
    val weightUnit: WeightUnit = WeightUnit.KG,
    val lengthUnit: LengthUnit = LengthUnit.CM,
    val hapticsEnabled: Boolean = true,
    val cowProjectId: String? = null,
    val cowRows: List<AnimalSummaryRow> = emptyList(),
    val milkingCandidates: List<Animal> = emptyList(),
    val milkWithdrawals: Map<String, LocalDate> = emptyMap(),
    val poultryBatches: List<Batch> = emptyList(),
    val poultryDailies: List<BatchDaily> = emptyList(),
    val poultryFeedInventory: List<InventoryBalance> = emptyList(),
    val fishPonds: List<Pond> = emptyList(),
    val fishCycles: List<Cycle> = emptyList(),
    val fishFeedInventory: List<InventoryBalance> = emptyList(),
    val fishProjectId: String? = null,
    val cropPlots: List<Plot> = emptyList(),
    val cropCycles: List<CropCycle> = emptyList(),
    val cropStockInventory: List<InventoryBalance> = emptyList(),
    val cropProjectId: String? = null,
    val prioritizedActions: List<QuickAction> = emptyList()
)

private data class QuickAddCowData(
    val projectId: String? = null,
    val rows: List<AnimalSummaryRow> = emptyList(),
    val candidates: List<Animal> = emptyList(),
    val withdrawals: Map<String, LocalDate> = emptyMap()
)

private data class QuickAddPoultryData(
    val batches: List<Batch> = emptyList(),
    val dailies: List<BatchDaily> = emptyList(),
    val feedInventory: List<InventoryBalance> = emptyList()
)

private data class QuickAddFishData(
    val projectId: String? = null,
    val ponds: List<Pond> = emptyList(),
    val cycles: List<Cycle> = emptyList(),
    val feedInventory: List<InventoryBalance> = emptyList()
)

private data class QuickAddCropData(
    val projectId: String? = null,
    val plots: List<Plot> = emptyList(),
    val cycles: List<CropCycle> = emptyList(),
    val stockInventory: List<InventoryBalance> = emptyList()
)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class QuickAddViewModel @Inject constructor(
    private val farmRepository: FarmRepository,
    private val financeRepository: FinanceRepository,
    private val modules: FarmModuleRepositories,
    private val labourInventoryRepository: LabourInventoryRepository,
    private val careRoutineRepository: CareRoutineRepository,
    private val cropStockCoordinator: CropStockCoordinator,
    private val moduleRegistry: ProjectModuleRegistry,
    preferencesRepository: UserPreferencesRepository,
    @ApplicationContext private val appContext: Context
) : ViewModel() {

    private val activeProjectIdFlow = MutableStateFlow<String?>(null)

    private val baseProjectsFlow = combine(
        farmRepository.observeAllProjects(),
        preferencesRepository.preferences,
        activeProjectIdFlow
    ) { projects, prefs, activeId ->
        Triple(projects, prefs, activeId)
    }

    val uiState: StateFlow<QuickAddUiState> = baseProjectsFlow.flatMapLatest { (projects, prefs, activeId) ->
        val activeProject = projects.firstOrNull { it.id == activeId }
        val cowProj = selectModuleProject(projects, activeProject, ProjectModuleType.COW)
        val poultryProj = selectModuleProject(projects, activeProject, ProjectModuleType.POULTRY)
        val fishProj = selectModuleProject(projects, activeProject, ProjectModuleType.FISH)
        val cropProj = selectModuleProject(projects, activeProject, ProjectModuleType.CROP)
        val actions = buildPrioritizedActions(projects, activeProject)

        combine(
            observeCowContext(cowProj?.id),
            observePoultryContext(poultryProj?.id),
            observeFishContext(fishProj?.id),
            observeCropContext(cropProj?.id)
        ) { cowData, poultryData, fishData, cropData ->
            QuickAddUiState(
                projects = projects,
                activeProject = activeProject,
                currencyCode = prefs.currencyCode,
                weightUnit = prefs.weightUnit,
                lengthUnit = prefs.lengthUnit,
                hapticsEnabled = prefs.hapticsEnabled,
                cowProjectId = cowData.projectId,
                cowRows = cowData.rows,
                milkingCandidates = cowData.candidates,
                milkWithdrawals = cowData.withdrawals,
                poultryBatches = poultryData.batches,
                poultryDailies = poultryData.dailies,
                poultryFeedInventory = poultryData.feedInventory,
                fishPonds = fishData.ponds,
                fishCycles = fishData.cycles,
                fishFeedInventory = fishData.feedInventory,
                fishProjectId = fishData.projectId,
                cropPlots = cropData.plots,
                cropCycles = cropData.cycles,
                cropStockInventory = cropData.stockInventory,
                cropProjectId = cropData.projectId,
                prioritizedActions = actions
            )
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = QuickAddUiState()
    )

    private fun selectModuleProject(projects: List<Project>, active: Project?, type: ProjectModuleType): Project? =
        if (active?.type == type) active else projects.firstOrNull { it.type == type }

    private fun buildPrioritizedActions(projects: List<Project>, activeProject: Project?): List<QuickAction> {
        val commonActions = listOf(
            QuickAction("add_expense", R.string.qa_add_expense, null),
            QuickAction("add_income", R.string.qa_add_income, null),
            QuickAction("add_task", R.string.qa_add_task, null),
            QuickAction("add_routine", R.string.routine_add_cta, null)
        )
        val projectActions = if (activeProject != null) {
            moduleRegistry.moduleFor(activeProject.type).quickActions
        } else {
            projects.map { it.type }.distinct().flatMap { moduleRegistry.moduleFor(it).quickActions.take(2) }
        }
        return projectActions + commonActions
    }

    private fun observeCowContext(projectId: String?) = if (projectId == null) {
        flowOf(QuickAddCowData())
    } else {
        combine(
            modules.cow.observeAnimals(projectId),
            modules.cow.observeProjectWeights(projectId),
            modules.cowCare.observeProjectHealthEvents(projectId)
        ) { animals, weights, health ->
            val today = LocalDate.now()
            val byAnimal = weights.groupBy { it.animalId }
            val rows = animals.filter { it.status == AnimalStatus.ACTIVE }.map { animal ->
                val list = byAnimal[animal.id].orEmpty().sortedBy { it.date }
                val latest = list.lastOrNull()
                val prev = list.getOrNull(list.size - 2)
                AnimalSummaryRow(
                    animal = animal,
                    latestWeight = latest,
                    previousWeight = prev,
                    deltaKg = if (latest != null && prev != null) latest.weightKg - prev.weightKg else null,
                    adgKgPerDay = null,
                    daysSinceLastWeighing = latest?.let { ChronoUnit.DAYS.between(it.date, today).toInt() },
                    isOverdueWeighing = false,
                    calibrationFactor = list.lastOrNull { it.calibrationFactor != null }?.calibrationFactor
                )
            }
            val wds = health.groupBy { it.animalId }.mapNotNull { (id, ev) ->
                CowFormulas.activeMilkWithdrawalEndDate(ev, today)?.let { id to it }
            }.toMap()
            QuickAddCowData(projectId, rows, animals.filter { CowFormulas.isDairyMilkingCandidate(it) }, wds)
        }
    }

    private fun observePoultryContext(projectId: String?) = if (projectId == null) {
        flowOf(QuickAddPoultryData())
    } else {
        combine(
            modules.poultry.observeBatches(projectId),
            modules.poultry.observeProjectDailies(projectId),
            labourInventoryRepository.observeInventoryBalances(projectId)
        ) { batches, dailies, inv ->
            QuickAddPoultryData(batches, dailies, inv.filter { it.item.category == InventoryCategory.FEED })
        }
    }

    private fun observeFishContext(projectId: String?) = if (projectId == null) {
        flowOf(QuickAddFishData())
    } else {
        combine(
            modules.fish.observePonds(projectId),
            modules.fish.observeProjectCycles(projectId),
            labourInventoryRepository.observeInventoryBalances(projectId)
        ) { ponds, cycles, inv ->
            QuickAddFishData(
                projectId = projectId,
                ponds = ponds,
                cycles = cycles,
                feedInventory = inv.filter { it.item.category == InventoryCategory.FEED }
            )
        }
    }

    private fun observeCropContext(projectId: String?) = if (projectId == null) {
        flowOf(QuickAddCropData())
    } else {
        combine(
            modules.crop.observePlots(projectId),
            modules.crop.observeProjectCycles(projectId),
            labourInventoryRepository.observeInventoryBalances(projectId)
        ) { plots, cycles, inv -> QuickAddCropData(projectId, plots, cycles, inv) }
    }

    fun setContextProject(projectId: String?) {
        activeProjectIdFlow.value = projectId
    }

    fun saveLedgerEntry(
        projectId: String,
        kind: LedgerKind,
        category: String,
        amountText: String,
        note: String,
        config: FormatConfig,
        onSaved: () -> Unit
    ) {
        val parsed = AppFormatter.parseMoneyToPoisha(amountText, config) ?: return
        val minor = parsed.first.poisha
        if (minor <= 0L) return
        val defaultCat = appContext.getString(
            if (kind == LedgerKind.INCOME) R.string.qa_default_cat_sale else R.string.ledger_default_category_feed
        )
        viewModelScope.launch {
            financeRepository.saveEntry(
                LedgerEntry(
                    projectId = projectId,
                    kind = kind,
                    category = category.ifBlank { defaultCat },
                    amountMinor = minor,
                    date = LocalDate.now(),
                    note = note.ifBlank { null },
                    enteredCurrency = parsed.second.enteredCurrency,
                    enteredAmountMinor = parsed.second.enteredAmountMinor,
                    fxRateUsed = parsed.second.fxRateUsed
                )
            )
            onSaved()
        }
    }

    fun saveTask(projectId: String?, title: String, onSaved: () -> Unit) {
        if (title.isBlank()) return
        viewModelScope.launch {
            farmRepository.saveTask(
                TaskItem(
                    projectId = projectId,
                    title = title.trim(),
                    dueAt = LocalDate.now()
                )
            )
            onSaved()
        }
    }

    fun saveCowWeight(weight: AnimalWeight, dualScaleKg: Double?, onSaved: () -> Unit) {
        viewModelScope.launch {
            modules.cow.saveWeight(CowFormulas.applyCalibratedScaleReading(weight, dualScaleKg))
            onSaved()
        }
    }

    fun saveCowAnimal(animal: Animal, onSaved: () -> Unit) {
        viewModelScope.launch {
            modules.cow.saveAnimal(animal)
            onSaved()
        }
    }

    fun saveMilkBatch(date: LocalDate, entries: Map<String, Pair<Double, Double>>, onSaved: () -> Unit) {
        viewModelScope.launch {
            val records = entries.mapNotNull { (animalId, amPm) ->
                val (am, pm) = amPm
                if (am <= 0.0 && pm <= 0.0) return@mapNotNull null
                MilkRecord(animalId = animalId, date = date, amLitres = am, pmLitres = pm)
            }
            if (records.isNotEmpty()) modules.cowCare.saveMilkRecords(records)
            onSaved()
        }
    }

    fun savePoultryDaily(daily: BatchDaily, feedItemId: String? = null, onSaved: () -> Unit) {
        viewModelScope.launch {
            val existing = modules.poultry.getDailyForDate(daily.batchId, daily.date)
            val merged = if (existing != null) daily.copy(id = existing.id) else daily
            modules.poultry.saveDaily(merged)
            if (feedItemId != null && daily.feedKg > 0.0) {
                val projId = uiState.value.poultryBatches.firstOrNull { it.id == daily.batchId }?.projectId
                labourInventoryRepository.syncUsageMovementForLog(
                    itemId = feedItemId,
                    projectId = projId,
                    linkedLogId = merged.id,
                    newQty = daily.feedKg,
                    date = daily.date
                )
            }
            onSaved()
        }
    }

    fun savePoultryWeighing(
        batchId: String,
        sampleCount: Int,
        totalWeightKg: Double,
        individualWeightsG: List<Double>,
        onSaved: () -> Unit
    ) {
        viewModelScope.launch {
            val batch = uiState.value.poultryBatches.firstOrNull { it.id == batchId } ?: return@launch
            val date = LocalDate.now()
            val ageDays = ChronoUnit.DAYS.between(batch.placementDate, date).toInt().coerceAtLeast(1)
            val stats = PoultryFormulas.analyzeIndividualWeightsG(individualWeightsG)
            val count = stats?.sampleCount ?: sampleCount
            val kg = stats?.totalWeightKg ?: totalWeightKg
            val avgG = stats?.avgWeightG ?: PoultryFormulas.sampleAvgWeightG(kg, count) ?: return@launch
            modules.poultry.saveWeighing(
                BatchWeighing(
                    batchId = batchId,
                    date = date,
                    ageDays = ageDays,
                    sampleCount = count,
                    totalWeightKg = kg,
                    avgWeightG = avgG,
                    uniformityPct = stats?.uniformityPct,
                    cvPct = stats?.cvPct
                )
            )
            onSaved()
        }
    }

    fun savePoultryEggs(record: EggRecord, onSaved: () -> Unit) {
        viewModelScope.launch {
            modules.poultryCare.saveEggRecord(record)
            val sale = record.saleAmountMinor
            val projId = uiState.value.poultryBatches.firstOrNull { it.id == record.batchId }?.projectId
            if (sale != null && sale > 0L && projId != null) {
                financeRepository.saveEntry(
                    LedgerEntry(
                        projectId = projId,
                        unitType = UnitType.BATCH,
                        unitId = record.batchId,
                        kind = LedgerKind.INCOME,
                        category = appContext.getString(R.string.poultry_cat_egg_sales),
                        amountMinor = sale,
                        date = record.date,
                        enteredCurrency = record.enteredCurrency,
                        enteredAmountMinor = record.enteredAmountMinor,
                        fxRateUsed = record.fxRateUsed
                    )
                )
            }
            onSaved()
        }
    }

    fun saveFishWater(water: WaterQuality, onSaved: () -> Unit) {
        viewModelScope.launch {
            modules.fishCare.saveWaterQuality(water)
            val vitals = FishFormulas.evaluateWaterVitals(water)
            if (FishFormulas.hasCriticalOrWarningWaterAlert(vitals)) {
                val projId = uiState.value.fishProjectId
                val pondName = uiState.value.fishPonds.firstOrNull { it.id == water.pondId }?.name
                    ?: appContext.getString(R.string.fish_pond_default_name)
                farmRepository.saveTask(
                    TaskItem(
                        projectId = projId,
                        unitType = UnitType.POND,
                        unitId = water.pondId,
                        title = appContext.getString(R.string.fish_water_alert_task_fmt, pondName),
                        dueAt = LocalDate.now(),
                        source = TaskSource.AUTO,
                        ruleKey = "water_alert_${water.pondId}"
                    )
                )
            }
            onSaved()
        }
    }

    fun saveFishSampling(
        cycleId: String,
        sampleCount: Int,
        totalWeightKg: Double,
        survivorsEst: Int,
        onSaved: () -> Unit
    ) {
        viewModelScope.launch {
            val avgG = if (sampleCount > 0) totalWeightKg * 1000.0 / sampleCount.toDouble() else 0.0
            val biomass = FarmFormulas.biomassKg(survivorsEst.coerceAtLeast(0), avgG) ?: 0.0
            modules.fish.saveSampling(
                FishSampling(
                    cycleId = cycleId,
                    date = LocalDate.now(),
                    sampleCount = sampleCount,
                    totalWeightG = totalWeightKg * 1000.0,
                    avgWeightG = avgG,
                    estimatedSurvivors = survivorsEst,
                    biomassKg = biomass
                )
            )
            onSaved()
        }
    }

    fun saveFishFeed(log: FishFeedLog, createExpenseIfCustom: Boolean = true, onSaved: () -> Unit) {
        viewModelScope.launch {
            val projId = uiState.value.fishProjectId
            val usedCost = if (log.itemId != null && log.qtyKg > 0.0) {
                labourInventoryRepository.consumeStockForActivity(
                    itemId = log.itemId,
                    projectId = projId,
                    qty = log.qtyKg,
                    date = log.date,
                    linkedLogId = log.id
                )
            } else {
                0L
            }
            val resolvedCost = if (log.itemId != null && log.costMinor <= 0L && usedCost > 0L) {
                usedCost
            } else {
                log.costMinor
            }
            val finalLog = log.copy(costMinor = resolvedCost)
            modules.fishCare.saveFeedLog(finalLog)
            recordCustomFishFeedExpense(finalLog, createExpenseIfCustom, projId)
            onSaved()
        }
    }

    private suspend fun recordCustomFishFeedExpense(
        log: FishFeedLog,
        createExpenseIfCustom: Boolean,
        projectId: String?
    ) {
        if (log.itemId != null || !createExpenseIfCustom || log.costMinor <= 0L) return
        val projId = projectId ?: return
        financeRepository.saveEntry(
            LedgerEntry(
                projectId = projId,
                kind = LedgerKind.EXPENSE,
                category = appContext.getString(R.string.fish_cat_feed),
                amountMinor = log.costMinor,
                date = log.date,
                qty = log.qtyKg,
                unitName = appContext.getString(R.string.unit_weight_kg),
                note = log.feedName,
                enteredCurrency = log.enteredCurrency,
                enteredAmountMinor = log.enteredAmountMinor,
                fxRateUsed = log.fxRateUsed
            )
        )
    }

    fun saveCropActivity(activity: CropActivity, stockItemId: String? = null, onSaved: () -> Unit) {
        val projId = uiState.value.cropProjectId
        val plotId = uiState.value.cropCycles.firstOrNull { it.id == activity.cycleId }?.plotId
        viewModelScope.launch {
            if (projId != null) {
                cropStockCoordinator.saveActivity(projId, plotId, activity, stockItemId)
            } else {
                modules.crop.saveActivity(activity)
            }
            onSaved()
        }
    }

    fun saveCropScouting(scouting: Scouting, onSaved: () -> Unit) {
        viewModelScope.launch {
            modules.cropCare.saveScouting(scouting)
            onSaved()
        }
    }

    fun saveCareRoutine(draft: RoutineDraft, onSaved: () -> Unit) {
        val trimmedTitle = draft.title.trim()
        if (trimmedTitle.isEmpty()) return
        val normalizedSlots = draft.timeSlots
            .ifEmpty { listOf(8 to 0) }
            .map { (h, m) -> h.coerceIn(0, 23) to m.coerceIn(0, 59) }
            .distinct()
            .sortedWith(compareBy({ it.first }, { it.second }))
        val primary = normalizedSlots.first()
        val extraCsv = CareRoutineEvaluator.formatExtraTimesCsv(normalizedSlots.drop(1))
        val safeInterval = draft.intervalAmount.coerceAtLeast(1)
        val nowMillis = System.currentTimeMillis()
        val nextDue = CareRoutineEvaluator.computeInitialDueAtMillis(
            startDate = draft.startDate,
            reminderHour = primary.first,
            reminderMinute = primary.second,
            extraTimesCsv = extraCsv,
            intervalAmount = safeInterval,
            intervalUnit = draft.intervalUnit,
            nowMillis = nowMillis
        )
        viewModelScope.launch {
            careRoutineRepository.saveRoutine(
                CareRoutine(
                    projectId = draft.projectId?.takeIf { it.isNotBlank() },
                    sector = draft.sector,
                    category = draft.category,
                    title = trimmedTitle,
                    doseOrQty = draft.doseOrQty.trim().takeIf { it.isNotEmpty() },
                    doctorOrAdvisor = draft.doctorOrAdvisor.trim().takeIf { it.isNotEmpty() },
                    startDate = draft.startDate,
                    intervalAmount = safeInterval,
                    intervalUnit = draft.intervalUnit,
                    reminderHour = primary.first,
                    reminderMinute = primary.second,
                    extraTimesCsv = extraCsv,
                    nextDueAtMillis = nextDue,
                    note = draft.note.trim().takeIf { it.isNotEmpty() },
                    createdAt = nowMillis,
                    updatedAt = nowMillis
                )
            )
            onSaved()
        }
    }
}
