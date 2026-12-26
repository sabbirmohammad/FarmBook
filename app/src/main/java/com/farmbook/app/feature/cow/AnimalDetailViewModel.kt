package com.farmbook.app.feature.cow

import android.content.Context
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.farmbook.app.R
import com.farmbook.app.core.common.format.MoneyAudit
import com.farmbook.app.core.common.units.LengthUnit
import com.farmbook.app.core.common.units.WeightUnit
import com.farmbook.app.core.navigation.FarmBookRoute
import com.farmbook.app.domain.formulas.CowFormulas
import com.farmbook.app.domain.formulas.FarmFormulas
import com.farmbook.app.domain.formulas.WeightComparison
import com.farmbook.app.domain.model.AdgPoint
import com.farmbook.app.domain.model.Animal
import com.farmbook.app.domain.model.AnimalMode
import com.farmbook.app.domain.model.AnimalSex
import com.farmbook.app.domain.model.AnimalSource
import com.farmbook.app.domain.model.AnimalStatus
import com.farmbook.app.domain.model.AnimalWeight
import com.farmbook.app.domain.model.BreedingEvent
import com.farmbook.app.domain.model.BreedingEventType
import com.farmbook.app.domain.model.HealthEvent
import com.farmbook.app.domain.model.LatestTwoWeights
import com.farmbook.app.domain.model.LedgerEntry
import com.farmbook.app.domain.model.LedgerKind
import com.farmbook.app.domain.model.MilkRecord
import com.farmbook.app.domain.model.TargetCurve
import com.farmbook.app.domain.model.UnitProfit
import com.farmbook.app.domain.model.UnitType
import com.farmbook.app.domain.model.WeightMethod
import com.farmbook.app.domain.repository.CowCareRepository
import com.farmbook.app.domain.repository.CowRepository
import com.farmbook.app.domain.repository.FinanceRepository
import com.farmbook.app.domain.repository.UserPreferencesRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class AnimalSaleRequest(
    val saleDate: LocalDate = LocalDate.now(),
    val salePriceMinor: Long,
    val paidMinor: Long,
    val buyerName: String = "",
    val paymentMethod: String = "Cash",
    val note: String = "",
    val audit: MoneyAudit? = null
)

data class AnimalDetailUiState(
    val isLoading: Boolean = true,
    val projectId: String = "",
    val animal: Animal? = null,
    val allAnimals: List<Animal> = emptyList(),
    val dam: Animal? = null,
    val sire: Animal? = null,
    val offspring: List<Animal> = emptyList(),
    val weights: List<AnimalWeight> = emptyList(),
    val latestTwo: LatestTwoWeights = LatestTwoWeights(null, null, null, null, null, null),
    val adgSeries: List<AdgPoint> = emptyList(),
    val herdMedianAdg: Double? = null,
    val projectedTargetDate: LocalDate? = null,
    val daysSinceLastWeighing: Int? = null,
    val calibrationFactor: Double? = null,
    val targetCurves: List<TargetCurve> = emptyList(),
    val compareFirstId: String? = null,
    val compareSecondId: String? = null,
    val comparison: WeightComparison? = null,
    val milkRecords: List<MilkRecord> = emptyList(),
    val breedingEvents: List<BreedingEvent> = emptyList(),
    val healthEvents: List<HealthEvent> = emptyList(),
    val activeMilkSafeDate: LocalDate? = null,
    val activeMeatSafeDate: LocalDate? = null,
    val unitProfit: UnitProfit? = null,
    val weightUnit: WeightUnit = WeightUnit.KG,
    val lengthUnit: LengthUnit = LengthUnit.CM,
    val currencyCode: String = "USD",
    val hapticsEnabled: Boolean = true
)

private data class AnimalCoreData(
    val animal: Animal?,
    val allAnimals: List<Animal>,
    val offspring: List<Animal>,
    val weights: List<AnimalWeight>,
    val latestTwo: LatestTwoWeights
)

private data class AnimalExtraData(
    val adgSeries: List<AdgPoint>,
    val curves: List<TargetCurve>,
    val rankingAdg: List<Double>,
    val milk: List<MilkRecord>,
    val breeding: List<BreedingEvent>
)

@HiltViewModel
class AnimalDetailViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val cowRepository: CowRepository,
    private val cowCareRepository: CowCareRepository,
    private val financeRepository: FinanceRepository,
    preferencesRepository: UserPreferencesRepository,
    @ApplicationContext private val appContext: Context
) : ViewModel() {

    private val route = savedStateHandle.toRoute<FarmBookRoute.AnimalDetail>()
    private val projectId: String = route.projectId
    private val animalId: String = route.animalId
    private val compareSelection = MutableStateFlow<Pair<String?, String?>>(null to null)

    private val coreDataFlow: Flow<AnimalCoreData> = combine(
        cowRepository.observeAnimal(animalId),
        cowRepository.observeAnimals(projectId),
        cowRepository.observeOffspring(animalId),
        cowRepository.observeWeightHistory(animalId),
        cowRepository.observeLatestTwoWeights(animalId)
    ) { animal, allAnimals, offspring, weights, latestTwo ->
        AnimalCoreData(animal, allAnimals, offspring, weights, latestTwo)
    }

    private val extraDataFlow: Flow<AnimalExtraData> = combine(
        cowRepository.observeAdgSeries(animalId),
        cowRepository.observeTargetCurves(projectId),
        cowRepository.observeHerdAdgRanking(projectId),
        cowCareRepository.observeAnimalMilkRecords(animalId),
        cowCareRepository.observeAnimalBreedingEvents(animalId)
    ) { adgSeries, curves, ranking, milk, breeding ->
        val validAdgs = ranking.mapNotNull { it.adgKgPerDay }
        AnimalExtraData(adgSeries, curves, validAdgs, milk, breeding)
    }

    val uiState: StateFlow<AnimalDetailUiState> = combine(
        coreDataFlow,
        extraDataFlow,
        cowCareRepository.observeAnimalHealthEvents(animalId),
        financeRepository.observeUnitProfit(UnitType.ANIMAL, animalId),
        combine(preferencesRepository.preferences, compareSelection) { p, c -> p to c }
    ) { core, extra, health, unitProfit, (prefs, comparePair) ->
        buildDetailState(
            core = core,
            extra = extra,
            health = health,
            unitProfit = unitProfit,
            weightUnit = prefs.weightUnit,
            lengthUnit = prefs.lengthUnit,
            currencyCode = prefs.currencyCode,
            hapticsEnabled = prefs.hapticsEnabled,
            comparePair = comparePair
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = AnimalDetailUiState(projectId = projectId)
    )

    private fun buildDetailState(
        core: AnimalCoreData,
        extra: AnimalExtraData,
        health: List<HealthEvent>,
        unitProfit: UnitProfit,
        weightUnit: WeightUnit,
        lengthUnit: LengthUnit,
        currencyCode: String,
        hapticsEnabled: Boolean,
        comparePair: Pair<String?, String?>
    ): AnimalDetailUiState {
        val today = LocalDate.now()
        val sortedWeights = core.weights.sortedBy { it.date }
        val animal = core.animal
        val dam = animal?.damId?.let { id -> core.allAnimals.firstOrNull { it.id == id } }
        val sire = animal?.sireId?.let { id -> core.allAnimals.firstOrNull { it.id == id } }
        val firstWeight = comparePair.first?.let { id -> sortedWeights.firstOrNull { it.id == id } }
            ?: sortedWeights.firstOrNull()
        val secondWeight = comparePair.second?.let { id -> sortedWeights.firstOrNull { it.id == id } }
            ?: sortedWeights.lastOrNull()
        val comparison = if (firstWeight != null && secondWeight != null && firstWeight.id != secondWeight.id) {
            CowFormulas.compareWeights(firstWeight, secondWeight)
        } else {
            null
        }
        val latest = core.latestTwo.latest
        val projected = if (latest != null && animal != null) {
            CowFormulas.projectedTargetDate(
                currentWeightKg = latest.weightKg,
                targetWeightKg = animal.targetWeightKg,
                recentAdgKgPerDay = core.latestTwo.adgKgPerDay,
                fromDate = latest.date
            )
        } else {
            null
        }
        return AnimalDetailUiState(
            isLoading = false,
            projectId = projectId,
            animal = animal,
            allAnimals = core.allAnimals,
            dam = dam,
            sire = sire,
            offspring = core.offspring,
            weights = sortedWeights,
            latestTwo = core.latestTwo,
            adgSeries = extra.adgSeries,
            herdMedianAdg = CowFormulas.medianOrNull(extra.rankingAdg),
            projectedTargetDate = projected,
            daysSinceLastWeighing = latest?.let { ChronoUnit.DAYS.between(it.date, today).toInt() },
            calibrationFactor = sortedWeights.lastOrNull { it.calibrationFactor != null }?.calibrationFactor,
            targetCurves = defaultCowTargetCurves(extra.curves, projectId),
            compareFirstId = firstWeight?.id,
            compareSecondId = secondWeight?.id,
            comparison = comparison,
            milkRecords = extra.milk.sortedByDescending { it.date },
            breedingEvents = extra.breeding.sortedByDescending { it.date },
            healthEvents = health.sortedByDescending { it.date },
            activeMilkSafeDate = CowFormulas.activeMilkWithdrawalEndDate(health, today),
            activeMeatSafeDate = CowFormulas.activeMeatWithdrawalEndDate(health, today),
            unitProfit = unitProfit,
            weightUnit = weightUnit,
            lengthUnit = lengthUnit,
            currencyCode = currencyCode,
            hapticsEnabled = hapticsEnabled
        )
    }

    fun selectComparisonRecords(firstId: String, secondId: String) {
        compareSelection.value = firstId to secondId
    }

    fun saveWeight(weight: AnimalWeight, calibratedScaleKg: Double? = null) {
        viewModelScope.launch {
            cowRepository.saveWeight(CowFormulas.applyCalibratedScaleReading(weight, calibratedScaleKg))
        }
    }

    fun deleteWeight(weightId: String) {
        viewModelScope.launch { cowRepository.deleteWeight(weightId) }
    }

    fun restoreWeight(weightId: String) {
        viewModelScope.launch { cowRepository.restoreWeight(weightId) }
    }

    fun saveMilkRecord(amLitres: Double, pmLitres: Double, date: LocalDate = LocalDate.now()) {
        viewModelScope.launch {
            cowCareRepository.saveMilkRecord(
                MilkRecord(animalId = animalId, date = date, amLitres = amLitres, pmLitres = pmLitres)
            )
        }
    }

    fun saveHealthOrBreeding(
        healthEvent: HealthEvent? = null,
        breedingEvent: BreedingEvent? = null,
        calfTag: String? = null,
        calfName: String? = null,
        calfSex: AnimalSex = AnimalSex.FEMALE
    ) {
        viewModelScope.launch {
            if (healthEvent != null) {
                cowCareRepository.saveHealthEvent(healthEvent)
                val cost = healthEvent.costMinor
                if (cost != null && cost > 0L) {
                    financeRepository.saveEntry(
                        LedgerEntry(
                            projectId = projectId,
                            unitType = UnitType.ANIMAL,
                            unitId = animalId,
                            kind = LedgerKind.EXPENSE,
                            category = appContext.getString(R.string.cow_vet_category),
                            amountMinor = cost,
                            date = healthEvent.date,
                            note = healthEvent.name,
                            enteredCurrency = healthEvent.enteredCurrency,
                            enteredAmountMinor = healthEvent.enteredAmountMinor,
                            fxRateUsed = healthEvent.fxRateUsed
                        )
                    )
                }
            }
            if (breedingEvent != null) {
                var toSave = breedingEvent
                if ((breedingEvent.type == BreedingEventType.AI || breedingEvent.type == BreedingEventType.NATURAL) &&
                    breedingEvent.expectedCalvingDate == null
                ) {
                    toSave = breedingEvent.copy(expectedCalvingDate = FarmFormulas.expectedCalving(breedingEvent.date))
                }
                if (breedingEvent.type == BreedingEventType.CALVING && !calfTag.isNullOrBlank()) {
                    val dam = uiState.value.animal
                    val calf = Animal(
                        projectId = projectId,
                        tag = calfTag.trim(),
                        name = calfName?.trim()?.ifBlank { null },
                        breed = dam?.breed ?: "breed.holstein_cross",
                        sex = calfSex,
                        dob = breedingEvent.date,
                        mode = AnimalMode.CALF,
                        source = AnimalSource.BORN,
                        damId = animalId
                    )
                    cowRepository.saveAnimal(calf)
                    toSave = toSave.copy(calfAnimalId = calf.id)
                }
                cowCareRepository.saveBreedingEvent(toSave)
            }
        }
    }

    fun saveAnimalExpense(category: String, amountMinor: Long, note: String, audit: MoneyAudit? = null) {
        if (amountMinor <= 0L) return
        val defaultCat = appContext.getString(R.string.cow_care_category)
        viewModelScope.launch {
            financeRepository.saveEntry(
                LedgerEntry(
                    projectId = projectId,
                    unitType = UnitType.ANIMAL,
                    unitId = animalId,
                    kind = LedgerKind.EXPENSE,
                    category = category.ifBlank { defaultCat },
                    amountMinor = amountMinor,
                    date = LocalDate.now(),
                    note = note.ifBlank { null },
                    enteredCurrency = audit?.enteredCurrency,
                    enteredAmountMinor = audit?.enteredAmountMinor,
                    fxRateUsed = audit?.fxRateUsed
                )
            )
        }
    }

    fun attachPhoto(uriString: String) {
        val current = uiState.value.animal ?: return
        viewModelScope.launch {
            cowRepository.saveAnimal(current.copy(photoUri = uriString))
        }
    }

    fun sellAnimal(request: AnimalSaleRequest) {
        val current = uiState.value.animal ?: return
        if (request.salePriceMinor <= 0L) return
        viewModelScope.launch {
            cowRepository.saveAnimal(current.copy(status = AnimalStatus.SOLD, statusDate = request.saleDate))
            financeRepository.saveEntry(
                LedgerEntry(
                    projectId = projectId,
                    unitType = UnitType.ANIMAL,
                    unitId = animalId,
                    kind = LedgerKind.INCOME,
                    category = appContext.getString(R.string.cow_cat_animal_sale),
                    amountMinor = request.salePriceMinor,
                    paidAmountMinor = request.paidMinor.coerceIn(0L, request.salePriceMinor),
                    paymentMethod = request.paymentMethod,
                    date = request.saleDate,
                    partyName = request.buyerName.trim().ifBlank { null },
                    note = request.note.trim().ifBlank { current.tag },
                    enteredCurrency = request.audit?.enteredCurrency,
                    enteredAmountMinor = request.audit?.enteredAmountMinor,
                    fxRateUsed = request.audit?.fxRateUsed
                )
            )
        }
    }

    fun updateAnimalStatus(newStatus: AnimalStatus, statusDate: LocalDate) {
        val current = uiState.value.animal ?: return
        viewModelScope.launch {
            cowRepository.saveAnimal(current.copy(status = newStatus, statusDate = statusDate))
        }
    }
}
