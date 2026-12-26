package com.farmbook.app.feature.cow

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.FilterChip
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.farmbook.app.R
import com.farmbook.app.core.common.format.AppFormatter
import com.farmbook.app.core.common.format.DateStyle
import com.farmbook.app.core.common.format.filterDecimalInput
import com.farmbook.app.core.common.format.filterIntInput
import com.farmbook.app.core.designsystem.component.FarmCard
import com.farmbook.app.core.designsystem.component.FarmSheet
import com.farmbook.app.core.designsystem.component.FarmSheetDetent
import com.farmbook.app.core.designsystem.component.SecondaryButton
import com.farmbook.app.core.designsystem.theme.FarmTheme
import com.farmbook.app.domain.formulas.FarmFormulas
import com.farmbook.app.domain.formulas.ScheduleFormulas
import com.farmbook.app.domain.model.Animal
import com.farmbook.app.domain.model.AnimalMode
import com.farmbook.app.domain.model.AnimalSex
import com.farmbook.app.domain.model.AnimalSource
import com.farmbook.app.domain.model.BreedingEvent
import com.farmbook.app.domain.model.BreedingEventType
import com.farmbook.app.domain.model.FeedLog
import com.farmbook.app.domain.model.HealthEvent
import com.farmbook.app.domain.model.HealthEventType
import com.farmbook.app.domain.model.InventoryBalance
import com.farmbook.app.feature.common.BREED_PRESETS
import com.farmbook.app.feature.common.labelRes
import java.time.LocalDate

private class AddAnimalFormState(defaultAge: String, defaultTarget: String) {
    var tag by mutableStateOf("")
    var name by mutableStateOf("")
    var selectedBreedKey by mutableStateOf<String?>("breed.holstein_cross")
    var customBreedText by mutableStateOf("")
    var mode by mutableStateOf(AnimalMode.DAIRY)
    var sex by mutableStateOf(AnimalSex.FEMALE)
    var source by mutableStateOf(AnimalSource.PURCHASED)
    var ageMonthsText by mutableStateOf(defaultAge)
    var groupName by mutableStateOf("")
    var targetWeightText by mutableStateOf(defaultTarget)
    var purchasePriceText by mutableStateOf("")
    var damId by mutableStateOf<String?>(null)
    var photoUri by mutableStateOf<String?>(null)

    val effectiveBreed: String get() = selectedBreedKey ?: customBreedText.trim()
    val isDirty: Boolean
        get() = tag.isNotBlank() || name.isNotBlank() || customBreedText.isNotBlank() ||
            purchasePriceText.isNotBlank() || groupName.isNotBlank() || photoUri != null

    fun toAnimal(projectId: String, cfg: com.farmbook.app.core.common.format.FormatConfig): Animal {
        val today = LocalDate.now()
        val months = AppFormatter.parseLong(ageMonthsText)?.coerceIn(0L, 240L)
        val parsedPrice = if (source == AnimalSource.PURCHASED) {
            AppFormatter.parseMoneyToPoisha(purchasePriceText, cfg)
        } else {
            null
        }
        return Animal(
            projectId = projectId,
            tag = tag.trim(),
            name = name.trim().ifBlank { null },
            photoUri = photoUri,
            breed = effectiveBreed,
            sex = sex,
            dob = months?.let { today.minusMonths(it) },
            dobEstimated = true,
            mode = mode,
            source = source,
            purchaseDate = if (source == AnimalSource.PURCHASED) today else null,
            purchasePriceMinor = parsedPrice?.first?.poisha,
            damId = damId,
            groupName = groupName.trim().ifBlank { null },
            targetWeightKg = AppFormatter.parseNumber(targetWeightText)?.takeIf { it > 0.0 },
            enteredCurrency = parsedPrice?.second?.enteredCurrency,
            enteredAmountMinor = parsedPrice?.second?.enteredAmountMinor,
            fxRateUsed = parsedPrice?.second?.fxRateUsed
        )
    }
}

@Composable
fun AddAnimalBottomSheet(
    projectId: String,
    existingAnimals: List<Animal>,
    onDismiss: () -> Unit,
    onSave: (Animal) -> Unit
) {
    val context = LocalContext.current
    val cfg = FarmTheme.formatConfig
    val defaultAge = remember(cfg) { AppFormatter.formatNumber(18, 0, cfg) }
    val defaultTarget = remember(cfg) { AppFormatter.formatNumber(450, 0, cfg) }
    val form = remember(defaultAge, defaultTarget) { AddAnimalFormState(defaultAge, defaultTarget) }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            form.photoUri = uri.toString()
        }
    }

    FarmSheet(
        title = stringResource(R.string.cow_add_animal),
        detent = FarmSheetDetent.EXPANDED,
        isDirty = form.isDirty,
        primaryLabel = stringResource(R.string.cow_add_animal),
        primaryEnabled = form.tag.isNotBlank() && form.effectiveBreed.isNotBlank(),
        onPrimaryClick = {
            onSave(form.toAnimal(projectId, cfg))
            onDismiss()
        },
        secondaryLabel = stringResource(R.string.action_cancel),
        onSecondaryClick = onDismiss,
        onDismissRequest = onDismiss
    ) {
        AddAnimalFormFields(
            form = form,
            existingAnimals = existingAnimals,
            currencySymbol = cfg.displayCurrency.symbol,
            onPickPhoto = {
                picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AddAnimalFormFields(
    form: AddAnimalFormState,
    existingAnimals: List<Animal>,
    currencySymbol: String,
    onPickPhoto: () -> Unit
) {
    OutlinedTextField(
        value = form.tag,
        onValueChange = { form.tag = it },
        label = { Text(stringResource(R.string.cow_tag_label)) },
        singleLine = true,
        modifier = Modifier.fillMaxWidth()
    )
    OutlinedTextField(
        value = form.name,
        onValueChange = { form.name = it },
        label = { Text(stringResource(R.string.cow_name_label)) },
        singleLine = true,
        modifier = Modifier.fillMaxWidth()
    )
    Text(
        stringResource(R.string.cow_breed_label),
        style = FarmTheme.typography.label,
        color = FarmTheme.colors.inkMuted
    )
    FlowRow(horizontalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs)) {
        BREED_PRESETS.forEach { (key, resId) ->
            FilterChip(
                selected = form.selectedBreedKey == key && form.customBreedText.isBlank(),
                onClick = {
                    form.selectedBreedKey = key
                    form.customBreedText = ""
                },
                label = { Text(stringResource(resId)) }
            )
        }
    }
    OutlinedTextField(
        value = form.customBreedText,
        onValueChange = {
            form.customBreedText = it
            form.selectedBreedKey = if (it.isBlank()) "breed.holstein_cross" else null
        },
        label = { Text(stringResource(R.string.cow_breed_label)) },
        singleLine = true,
        modifier = Modifier.fillMaxWidth()
    )
    ModeAndSexSelectors(
        mode = form.mode,
        onModeChange = { form.mode = it },
        sex = form.sex,
        onSexChange = { form.sex = it }
    )
    AddAnimalDetailFields(form, existingAnimals, currencySymbol, onPickPhoto)
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AddAnimalDetailFields(
    form: AddAnimalFormState,
    existingAnimals: List<Animal>,
    currencySymbol: String,
    onPickPhoto: () -> Unit
) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs)) {
        FilterChip(
            selected = form.source == AnimalSource.BORN,
            onClick = { form.source = AnimalSource.BORN },
            label = { Text(stringResource(R.string.cow_source_born)) }
        )
        FilterChip(
            selected = form.source == AnimalSource.PURCHASED,
            onClick = { form.source = AnimalSource.PURCHASED },
            label = { Text(stringResource(R.string.cow_source_purchased)) }
        )
    }
    Row(horizontalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs)) {
        OutlinedTextField(
            value = form.ageMonthsText,
            onValueChange = { form.ageMonthsText = filterIntInput(it) },
            label = { Text(stringResource(R.string.cow_age_months_label)) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true,
            modifier = Modifier.weight(1f)
        )
        OutlinedTextField(
            value = form.targetWeightText,
            onValueChange = { form.targetWeightText = filterDecimalInput(it) },
            label = { Text(stringResource(R.string.cow_target_weight_label)) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            singleLine = true,
            modifier = Modifier.weight(1f)
        )
    }
    OutlinedTextField(
        value = form.groupName,
        onValueChange = { form.groupName = it },
        label = { Text(stringResource(R.string.cow_group_label)) },
        singleLine = true,
        modifier = Modifier.fillMaxWidth()
    )
    if (form.source == AnimalSource.PURCHASED) {
        OutlinedTextField(
            value = form.purchasePriceText,
            onValueChange = { form.purchasePriceText = filterDecimalInput(it) },
            label = { Text(stringResource(R.string.cow_purchase_price_label)) },
            suffix = { Text(currencySymbol) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
    }
    val femaleParents = existingAnimals.filter { it.sex == AnimalSex.FEMALE }
    if (femaleParents.isNotEmpty()) {
        Text(
            stringResource(R.string.cow_dam_label),
            style = FarmTheme.typography.label,
            color = FarmTheme.colors.inkMuted
        )
        FlowRow(horizontalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs)) {
            femaleParents.take(8).forEach { parent ->
                FilterChip(
                    selected = form.damId == parent.id,
                    onClick = { form.damId = if (form.damId == parent.id) null else parent.id },
                    label = { Text(parent.tag) }
                )
            }
        }
    }
    SecondaryButton(
        text = stringResource(if (form.photoUri != null) R.string.cow_photo_attached else R.string.cow_photo_pick),
        onClick = onPickPhoto,
        modifier = Modifier.fillMaxWidth()
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ModeAndSexSelectors(
    mode: AnimalMode,
    onModeChange: (AnimalMode) -> Unit,
    sex: AnimalSex,
    onSexChange: (AnimalSex) -> Unit
) {
    Text(stringResource(R.string.cow_mode_label), style = FarmTheme.typography.label, color = FarmTheme.colors.inkMuted)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs)) {
        AnimalMode.entries.forEach { item ->
            FilterChip(
                selected = mode == item,
                onClick = { onModeChange(item) },
                label = { Text(stringResource(item.labelRes())) }
            )
        }
    }
    Text(stringResource(R.string.cow_sex_label), style = FarmTheme.typography.label, color = FarmTheme.colors.inkMuted)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs)) {
        AnimalSex.entries.forEach { item ->
            FilterChip(
                selected = sex == item,
                onClick = { onSexChange(item) },
                label = { Text(stringResource(item.labelRes())) }
            )
        }
    }
}

@Composable
fun LogMilkBottomSheet(
    candidates: List<Animal>,
    milkWithdrawals: Map<String, LocalDate>,
    onDismiss: () -> Unit,
    onSaveBatch: (LocalDate, Map<String, Pair<Double, Double>>) -> Unit
) {
    val cfg = FarmTheme.formatConfig
    val amValues = remember(candidates) { mutableStateMapOf<String, String>() }
    val pmValues = remember(candidates) { mutableStateMapOf<String, String>() }
    val isDirty = amValues.values.any { it.isNotBlank() } || pmValues.values.any { it.isNotBlank() }

    FarmSheet(
        title = stringResource(R.string.qa_log_milk),
        subtitle = AppFormatter.formatDate(LocalDate.now(), cfg, DateStyle.MEDIUM),
        detent = FarmSheetDetent.EXPANDED,
        isDirty = isDirty,
        primaryLabel = stringResource(R.string.cow_milk_save_all),
        primaryEnabled = candidates.isNotEmpty(),
        onPrimaryClick = {
            val map = candidates.associate { cow ->
                val am = AppFormatter.parseNumber(amValues[cow.id])?.coerceAtLeast(0.0) ?: 0.0
                val pm = AppFormatter.parseNumber(pmValues[cow.id])?.coerceAtLeast(0.0) ?: 0.0
                cow.id to (am to pm)
            }
            onSaveBatch(LocalDate.now(), map)
            onDismiss()
        },
        secondaryLabel = stringResource(R.string.action_cancel),
        onSecondaryClick = onDismiss,
        onDismissRequest = onDismiss
    ) {
        if (candidates.isEmpty()) {
            Text(
                text = stringResource(R.string.cow_milk_empty_message),
                style = FarmTheme.typography.body,
                color = FarmTheme.colors.inkMuted
            )
        } else {
            candidates.forEach { cow ->
                val wdDate = milkWithdrawals[cow.id]
                FarmCard {
                    Text(
                        text = "${cow.tag}${cow.name?.let { " · $it" }.orEmpty()}",
                        style = FarmTheme.typography.sectionTitle,
                        color = FarmTheme.colors.ink
                    )
                    if (wdDate != null) {
                        Text(
                            text = stringResource(
                                R.string.cow_milk_withdrawal_block,
                                AppFormatter.formatDate(wdDate, cfg, DateStyle.SHORT)
                            ),
                            style = FarmTheme.typography.caption,
                            color = FarmTheme.colors.warn
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs)) {
                        OutlinedTextField(
                            value = amValues[cow.id].orEmpty(),
                            onValueChange = { amValues[cow.id] = filterDecimalInput(it) },
                            label = { Text(stringResource(R.string.cow_milk_am)) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = pmValues[cow.id].orEmpty(),
                            onValueChange = { pmValues[cow.id] = filterDecimalInput(it) },
                            label = { Text(stringResource(R.string.cow_milk_pm)) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun AddBreedingBottomSheet(
    animals: List<Animal>,
    preselectedAnimalId: String?,
    onDismiss: () -> Unit,
    onSave: (BreedingEvent, String?, String?, AnimalSex) -> Unit
) {
    val cfg = FarmTheme.formatConfig
    val eligible = animals.filter { it.sex == AnimalSex.FEMALE }
    var selectedAnimalId by remember(preselectedAnimalId, eligible) {
        mutableStateOf(preselectedAnimalId ?: eligible.firstOrNull()?.id)
    }
    var type by remember { mutableStateOf(BreedingEventType.AI) }
    var bullId by remember { mutableStateOf("") }
    var resultNote by remember { mutableStateOf("") }
    var calfTag by remember { mutableStateOf("") }
    var calfName by remember { mutableStateOf("") }
    var calfSex by remember { mutableStateOf(AnimalSex.FEMALE) }
    val today = LocalDate.now()
    val isDirty = bullId.isNotBlank() || resultNote.isNotBlank() || calfTag.isNotBlank() || calfName.isNotBlank()

    FarmSheet(
        title = stringResource(R.string.cow_breeding_add),
        detent = FarmSheetDetent.EXPANDED,
        isDirty = isDirty,
        primaryLabel = stringResource(R.string.cow_breeding_add),
        primaryEnabled = selectedAnimalId != null,
        onPrimaryClick = {
            val animalId = selectedAnimalId ?: return@FarmSheet
            val expected = if (type == BreedingEventType.AI || type == BreedingEventType.NATURAL) {
                FarmFormulas.expectedCalving(today)
            } else {
                null
            }
            onSave(
                BreedingEvent(
                    animalId = animalId,
                    date = today,
                    type = type,
                    bullOrSemenId = bullId.trim().ifBlank { null },
                    result = resultNote.trim().ifBlank { null },
                    expectedCalvingDate = expected
                ),
                calfTag.trim().ifBlank { null },
                calfName.trim().ifBlank { null },
                calfSex
            )
            onDismiss()
        },
        secondaryLabel = stringResource(R.string.action_cancel),
        onSecondaryClick = onDismiss,
        onDismissRequest = onDismiss
    ) {
        AddBreedingFields(
            eligible = eligible,
            showAnimalPicker = preselectedAnimalId == null,
            selectedAnimalId = selectedAnimalId,
            onSelectAnimal = { selectedAnimalId = it },
            type = type,
            onSelectType = { type = it },
            today = today,
            cfg = cfg,
            bullId = bullId,
            onBullChange = { bullId = it },
            resultNote = resultNote,
            onResultChange = { resultNote = it },
            calfTag = calfTag,
            onCalfTagChange = { calfTag = it },
            calfName = calfName,
            onCalfNameChange = { calfName = it },
            calfSex = calfSex,
            onCalfSexChange = { calfSex = it }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AddBreedingFields(
    eligible: List<Animal>,
    showAnimalPicker: Boolean,
    selectedAnimalId: String?,
    onSelectAnimal: (String) -> Unit,
    type: BreedingEventType,
    onSelectType: (BreedingEventType) -> Unit,
    today: LocalDate,
    cfg: com.farmbook.app.core.common.format.FormatConfig,
    bullId: String,
    onBullChange: (String) -> Unit,
    resultNote: String,
    onResultChange: (String) -> Unit,
    calfTag: String,
    onCalfTagChange: (String) -> Unit,
    calfName: String,
    onCalfNameChange: (String) -> Unit,
    calfSex: AnimalSex,
    onCalfSexChange: (AnimalSex) -> Unit
) {
    if (showAnimalPicker && eligible.isNotEmpty()) {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs)) {
            eligible.forEach { cow ->
                FilterChip(
                    selected = cow.id == selectedAnimalId,
                    onClick = { onSelectAnimal(cow.id) },
                    label = { Text(cow.tag) }
                )
            }
        }
    }
    Text(
        stringResource(R.string.cow_breeding_type_label),
        style = FarmTheme.typography.label,
        color = FarmTheme.colors.inkMuted
    )
    FlowRow(horizontalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs)) {
        listOf(
            BreedingEventType.HEAT,
            BreedingEventType.AI,
            BreedingEventType.NATURAL,
            BreedingEventType.PREG_CHECK,
            BreedingEventType.DRY_OFF,
            BreedingEventType.CALVING
        ).forEach { ev ->
            FilterChip(
                selected = type == ev,
                onClick = { onSelectType(ev) },
                label = { Text(stringResource(ev.labelRes())) }
            )
        }
    }
    if (type == BreedingEventType.AI || type == BreedingEventType.NATURAL) {
        Text(
            text = stringResource(
                R.string.cow_breeding_expected_calving,
                AppFormatter.formatDate(FarmFormulas.expectedCalving(today), cfg, DateStyle.MEDIUM)
            ),
            style = FarmTheme.typography.label,
            color = FarmTheme.colors.gain
        )
        OutlinedTextField(
            value = bullId,
            onValueChange = onBullChange,
            label = { Text(stringResource(R.string.cow_breeding_bull_label)) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
    }
    if (type == BreedingEventType.CALVING) {
        OutlinedTextField(
            value = calfTag,
            onValueChange = onCalfTagChange,
            label = { Text(stringResource(R.string.cow_breeding_calf_tag)) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = calfName,
            onValueChange = onCalfNameChange,
            label = { Text(stringResource(R.string.cow_breeding_calf_name)) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        FlowRow(horizontalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs)) {
            AnimalSex.entries.forEach { s ->
                FilterChip(
                    selected = calfSex == s,
                    onClick = { onCalfSexChange(s) },
                    label = { Text(stringResource(s.labelRes())) }
                )
            }
        }
    } else {
        OutlinedTextField(
            value = resultNote,
            onValueChange = onResultChange,
            label = { Text(stringResource(R.string.cow_breeding_result_label)) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AddHealthBottomSheet(
    animals: List<Animal>,
    preselectedAnimalId: String?,
    onDismiss: () -> Unit,
    onSave: (HealthEvent) -> Unit
) {
    val cfg = FarmTheme.formatConfig
    var selectedAnimalId by remember(preselectedAnimalId, animals) {
        mutableStateOf(preselectedAnimalId ?: animals.firstOrNull()?.id)
    }
    var type by remember { mutableStateOf(HealthEventType.VACCINE) }
    var name by remember { mutableStateOf("") }
    var dose by remember { mutableStateOf("") }
    var vet by remember { mutableStateOf("") }
    var costText by remember { mutableStateOf("") }
    var milkWdDaysText by remember { mutableStateOf("") }
    var meatWdDaysText by remember { mutableStateOf("") }
    var nextDueDaysText by remember { mutableStateOf("") }
    val today = LocalDate.now()
    val isDirty = name.isNotBlank() || dose.isNotBlank() || vet.isNotBlank() || costText.isNotBlank()

    FarmSheet(
        title = stringResource(R.string.cow_health_add),
        detent = FarmSheetDetent.EXPANDED,
        isDirty = isDirty,
        primaryLabel = stringResource(R.string.cow_health_add),
        primaryEnabled = selectedAnimalId != null && name.isNotBlank(),
        onPrimaryClick = {
            val animalId = selectedAnimalId ?: return@FarmSheet
            val nextDue = AppFormatter.parseLong(nextDueDaysText)?.takeIf { it > 0L }?.let { today.plusDays(it) }
            val parsedCost = AppFormatter.parseMoneyToPoisha(costText, cfg)
            onSave(
                HealthEvent(
                    animalId = animalId,
                    date = today,
                    type = type,
                    name = name.trim(),
                    dose = dose.trim().ifBlank { null },
                    vet = vet.trim().ifBlank { null },
                    costMinor = parsedCost?.first?.poisha,
                    nextDueDate = nextDue,
                    withdrawalMilkDays = AppFormatter.parseLong(milkWdDaysText)?.toInt()?.takeIf { it > 0 },
                    withdrawalMeatDays = AppFormatter.parseLong(meatWdDaysText)?.toInt()?.takeIf { it > 0 },
                    enteredCurrency = parsedCost?.second?.enteredCurrency,
                    enteredAmountMinor = parsedCost?.second?.enteredAmountMinor,
                    fxRateUsed = parsedCost?.second?.fxRateUsed
                )
            )
            onDismiss()
        },
        secondaryLabel = stringResource(R.string.action_cancel),
        onSecondaryClick = onDismiss,
        onDismissRequest = onDismiss
    ) {
        if (preselectedAnimalId == null && animals.isNotEmpty()) {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs)) {
                animals.forEach { animal ->
                    FilterChip(
                        selected = animal.id == selectedAnimalId,
                        onClick = { selectedAnimalId = animal.id },
                        label = { Text(animal.tag) }
                    )
                }
            }
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs)) {
            HealthEventType.entries.forEach { item ->
                FilterChip(
                    selected = type == item,
                    onClick = { type = item },
                    label = { Text(stringResource(item.labelRes())) }
                )
            }
        }
        OutlinedTextField(
            value = name,
            onValueChange = { name = it },
            label = { Text(stringResource(R.string.cow_health_name_label)) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        Row(horizontalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs)) {
            OutlinedTextField(
                value = dose,
                onValueChange = { dose = it },
                label = { Text(stringResource(R.string.cow_health_dose_label)) },
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
            OutlinedTextField(
                value = costText,
                onValueChange = { costText = filterDecimalInput(it) },
                label = { Text(stringResource(R.string.cow_health_cost_label)) },
                suffix = { Text(cfg.displayCurrency.symbol) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs)) {
            OutlinedTextField(
                value = milkWdDaysText,
                onValueChange = { milkWdDaysText = filterIntInput(it) },
                label = { Text(stringResource(R.string.cow_health_milk_wd_days)) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
            OutlinedTextField(
                value = meatWdDaysText,
                onValueChange = { meatWdDaysText = filterIntInput(it) },
                label = { Text(stringResource(R.string.cow_health_meat_wd_days)) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
        }
        AppFormatter.parseLong(milkWdDaysText)?.toInt()?.let {
            ScheduleFormulas.safeAfterDays(today, it)
        }?.let { safe ->
            Text(
                text = stringResource(
                    R.string.cow_health_milk_safe_from,
                    AppFormatter.formatDate(safe, cfg, DateStyle.MEDIUM)
                ),
                style = FarmTheme.typography.label,
                color = FarmTheme.colors.warn
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs)) {
            OutlinedTextField(
                value = vet,
                onValueChange = { vet = it },
                label = { Text(stringResource(R.string.cow_health_vet_label)) },
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
            OutlinedTextField(
                value = nextDueDaysText,
                onValueChange = { nextDueDaysText = filterIntInput(it) },
                label = { Text(stringResource(R.string.cow_health_next_due_days)) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
        }
        Text(
            text = stringResource(R.string.cow_health_disclaimer),
            style = FarmTheme.typography.caption,
            color = FarmTheme.colors.inkMuted
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AddFeedLogBottomSheet(
    projectId: String,
    feedInventory: List<InventoryBalance>,
    onDismiss: () -> Unit,
    onSave: (FeedLog, Boolean) -> Unit
) {
    val cfg = FarmTheme.formatConfig
    var selectedItemId by remember { mutableStateOf<String?>(null) }
    var feedName by remember { mutableStateOf("") }
    var qtyText by remember { mutableStateOf("") }
    var costText by remember { mutableStateOf("") }
    val qtyKg = AppFormatter.parseNumber(qtyText)?.takeIf { it > 0.0 }

    FarmSheet(
        title = stringResource(R.string.cow_feed_add),
        detent = FarmSheetDetent.HALF,
        isDirty = feedName.isNotBlank() || qtyText.isNotBlank() || costText.isNotBlank(),
        primaryLabel = stringResource(R.string.cow_feed_add),
        primaryEnabled = feedName.isNotBlank() && qtyKg != null,
        onPrimaryClick = {
            val q = qtyKg ?: return@FarmSheet
            val parsedCost = AppFormatter.parseMoneyToPoisha(costText, cfg)
            onSave(
                FeedLog(
                    projectId = projectId,
                    date = LocalDate.now(),
                    itemId = selectedItemId,
                    feedName = feedName.trim(),
                    qtyKg = q,
                    costMinor = parsedCost?.first?.poisha ?: 0L,
                    enteredCurrency = parsedCost?.second?.enteredCurrency,
                    enteredAmountMinor = parsedCost?.second?.enteredAmountMinor,
                    fxRateUsed = parsedCost?.second?.fxRateUsed
                ),
                selectedItemId == null
            )
            onDismiss()
        },
        secondaryLabel = stringResource(R.string.action_cancel),
        onSecondaryClick = onDismiss,
        onDismissRequest = onDismiss
    ) {
        if (feedInventory.isNotEmpty()) {
            Text(
                text = stringResource(R.string.cow_feed_inventory_source),
                style = FarmTheme.typography.label,
                color = FarmTheme.colors.inkMuted
            )
            FlowRow(horizontalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs)) {
                FilterChip(
                    selected = selectedItemId == null,
                    onClick = { selectedItemId = null },
                    label = { Text(stringResource(R.string.cow_feed_none_custom)) }
                )
                feedInventory.forEach { balance ->
                    FilterChip(
                        selected = selectedItemId == balance.item.id,
                        onClick = {
                            selectedItemId = balance.item.id
                            feedName = balance.item.name
                        },
                        label = { Text(balance.item.name) }
                    )
                }
            }
        }
        OutlinedTextField(
            value = feedName,
            onValueChange = { feedName = it },
            label = { Text(stringResource(R.string.cow_feed_name_label)) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        Row(horizontalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs)) {
            OutlinedTextField(
                value = qtyText,
                onValueChange = { qtyText = filterDecimalInput(it) },
                label = { Text(stringResource(R.string.cow_feed_qty_label)) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
            if (selectedItemId == null) {
                OutlinedTextField(
                    value = costText,
                    onValueChange = { costText = filterDecimalInput(it) },
                    label = { Text(stringResource(R.string.cow_feed_cost_label)) },
                    suffix = { Text(cfg.displayCurrency.symbol) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }
        }
        val selectedBalance = feedInventory.firstOrNull { it.item.id == selectedItemId }
        if (selectedBalance != null) {
            val estMinor = qtyKg?.let { (it * selectedBalance.avgUnitCostMinor).toLong() } ?: 0L
            val estText = if (estMinor > 0L) {
                AppFormatter.formatMoney(estMinor, cfg)
            } else {
                AppFormatter.formatMoney(selectedBalance.avgUnitCostMinor.takeIf { it > 0L }, cfg)
            }
            Text(
                text = stringResource(R.string.stock_usage_est_cost_fmt, estText),
                style = FarmTheme.typography.numericLabel,
                color = FarmTheme.colors.brand
            )
        }
    }
}
