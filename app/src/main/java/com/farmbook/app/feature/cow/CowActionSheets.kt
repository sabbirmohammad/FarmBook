package com.farmbook.app.feature.cow

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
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
import com.farmbook.app.core.common.money.MoneyFormatter
import com.farmbook.app.core.designsystem.component.FarmBottomSheet
import com.farmbook.app.core.designsystem.component.FarmCard
import com.farmbook.app.core.designsystem.component.PrimaryButton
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
import java.time.LocalDate

@Composable
fun AddAnimalBottomSheet(
    projectId: String,
    existingAnimals: List<Animal>,
    currencyCode: String,
    onDismiss: () -> Unit,
    onSave: (Animal) -> Unit
) {
    val context = LocalContext.current
    var tag by remember { mutableStateOf("") }
    var name by remember { mutableStateOf("") }
    var breed by remember { mutableStateOf("Holstein Cross") }
    var mode by remember { mutableStateOf(AnimalMode.DAIRY) }
    var sex by remember { mutableStateOf(AnimalSex.FEMALE) }
    var source by remember { mutableStateOf(AnimalSource.PURCHASED) }
    var ageMonthsText by remember { mutableStateOf("18") }
    var groupName by remember { mutableStateOf("") }
    var targetWeightText by remember { mutableStateOf("450") }
    var purchasePriceText by remember { mutableStateOf("") }
    var damId by remember { mutableStateOf<String?>(null) }
    var photoUri by remember { mutableStateOf<String?>(null) }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            photoUri = uri.toString()
        }
    }

    FarmBottomSheet(
        title = stringResource(R.string.cow_add_animal),
        onDismissRequest = onDismiss
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs)
        ) {
            OutlinedTextField(
                value = tag,
                onValueChange = { tag = it },
                label = { Text(stringResource(R.string.cow_tag_label)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text(stringResource(R.string.cow_name_label)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = breed,
                onValueChange = { breed = it },
                label = { Text(stringResource(R.string.cow_breed_label)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            ModeAndSexSelectors(mode = mode, onModeChange = { mode = it }, sex = sex, onSexChange = { sex = it })

            Row(horizontalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs)) {
                FilterChip(
                    selected = source == AnimalSource.BORN,
                    onClick = { source = AnimalSource.BORN },
                    label = { Text(stringResource(R.string.cow_source_born)) }
                )
                FilterChip(
                    selected = source == AnimalSource.PURCHASED,
                    onClick = { source = AnimalSource.PURCHASED },
                    label = { Text(stringResource(R.string.cow_source_purchased)) }
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs)) {
                OutlinedTextField(
                    value = ageMonthsText,
                    onValueChange = { ageMonthsText = it },
                    label = { Text(stringResource(R.string.cow_age_months_label)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = targetWeightText,
                    onValueChange = { targetWeightText = it },
                    label = { Text(stringResource(R.string.cow_target_weight_label)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }

            OutlinedTextField(
                value = groupName,
                onValueChange = { groupName = it },
                label = { Text(stringResource(R.string.cow_group_label)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            if (source == AnimalSource.PURCHASED) {
                OutlinedTextField(
                    value = purchasePriceText,
                    onValueChange = { purchasePriceText = it },
                    label = { Text(stringResource(R.string.cow_purchase_price_label)) },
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
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs)
                ) {
                    femaleParents.take(8).forEach { parent ->
                        FilterChip(
                            selected = damId == parent.id,
                            onClick = { damId = if (damId == parent.id) null else parent.id },
                            label = { Text(parent.tag) }
                        )
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs)) {
                SecondaryButton(
                    text = if (photoUri != null) {
                        stringResource(R.string.cow_photo_attached)
                    } else {
                        stringResource(R.string.cow_photo_pick)
                    },
                    onClick = {
                        picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    },
                    modifier = Modifier.weight(1f)
                )
                PrimaryButton(
                    text = stringResource(R.string.cow_add_animal),
                    enabled = tag.isNotBlank() && breed.isNotBlank(),
                    onClick = {
                        val today = LocalDate.now()
                        val months = ageMonthsText.toLongOrNull()?.coerceIn(0L, 240L)
                        val price = if (source == AnimalSource.PURCHASED) {
                            MoneyFormatter.fromMajorString(purchasePriceText, currencyCode)
                        } else {
                            null
                        }
                        onSave(
                            Animal(
                                projectId = projectId,
                                tag = tag.trim(),
                                name = name.trim().ifBlank { null },
                                photoUri = photoUri,
                                breed = breed.trim(),
                                sex = sex,
                                dob = months?.let { today.minusMonths(it) },
                                dobEstimated = true,
                                mode = mode,
                                source = source,
                                purchaseDate = if (source == AnimalSource.PURCHASED) today else null,
                                purchasePriceMinor = price,
                                damId = damId,
                                groupName = groupName.trim().ifBlank { null },
                                targetWeightKg = targetWeightText.toDoubleOrNull()?.takeIf { it > 0.0 }
                            )
                        )
                        onDismiss()
                    },
                    modifier = Modifier.weight(1f)
                )
            }
            Spacer(modifier = Modifier.height(FarmTheme.spacing.sm))
        }
    }
}

@Composable
private fun ModeAndSexSelectors(
    mode: AnimalMode,
    onModeChange: (AnimalMode) -> Unit,
    sex: AnimalSex,
    onSexChange: (AnimalSex) -> Unit
) {
    Text(stringResource(R.string.cow_mode_label), style = FarmTheme.typography.label, color = FarmTheme.colors.inkMuted)
    Row(
        modifier = Modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs)
    ) {
        AnimalMode.entries.forEach { item ->
            FilterChip(
                selected = mode == item,
                onClick = { onModeChange(item) },
                label = { Text(stringResource(CowFormatters.modeLabelRes(item))) }
            )
        }
    }
    Text(stringResource(R.string.cow_sex_label), style = FarmTheme.typography.label, color = FarmTheme.colors.inkMuted)
    Row(horizontalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs)) {
        AnimalSex.entries.forEach { item ->
            FilterChip(
                selected = sex == item,
                onClick = { onSexChange(item) },
                label = { Text(stringResource(CowFormatters.sexLabelRes(item))) }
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
    val amValues = remember(candidates) { mutableStateMapOf<String, String>() }
    val pmValues = remember(candidates) { mutableStateMapOf<String, String>() }

    FarmBottomSheet(
        title = stringResource(R.string.qa_log_milk),
        subtitle = CowFormatters.formatFullDate(LocalDate.now()),
        onDismissRequest = onDismiss
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs)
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
                                    CowFormatters.formatShortDate(wdDate)
                                ),
                                style = FarmTheme.typography.caption,
                                color = FarmTheme.colors.warn
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs)) {
                            OutlinedTextField(
                                value = amValues[cow.id].orEmpty(),
                                onValueChange = { amValues[cow.id] = it },
                                label = { Text(stringResource(R.string.cow_milk_am)) },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = pmValues[cow.id].orEmpty(),
                                onValueChange = { pmValues[cow.id] = it },
                                label = { Text(stringResource(R.string.cow_milk_pm)) },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(FarmTheme.spacing.xs))
            PrimaryButton(
                text = stringResource(R.string.cow_milk_save_all),
                enabled = candidates.isNotEmpty(),
                onClick = {
                    val map = candidates.associate { cow ->
                        val am = amValues[cow.id]?.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
                        val pm = pmValues[cow.id]?.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
                        cow.id to (am to pm)
                    }
                    onSaveBatch(LocalDate.now(), map)
                    onDismiss()
                },
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(FarmTheme.spacing.sm))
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

    FarmBottomSheet(title = stringResource(R.string.cow_breeding_add), onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs)
        ) {
            if (preselectedAnimalId == null && eligible.isNotEmpty()) {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs)
                ) {
                    eligible.forEach { cow ->
                        FilterChip(
                            selected = cow.id == selectedAnimalId,
                            onClick = { selectedAnimalId = cow.id },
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
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs)
            ) {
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
                        onClick = { type = ev },
                        label = { Text(ev.name.replace("_", " ")) }
                    )
                }
            }
            if (type == BreedingEventType.AI || type == BreedingEventType.NATURAL) {
                Text(
                    text = stringResource(
                        R.string.cow_breeding_expected_calving,
                        CowFormatters.formatFullDate(FarmFormulas.expectedCalving(today))
                    ),
                    style = FarmTheme.typography.label,
                    color = FarmTheme.colors.gain
                )
                OutlinedTextField(
                    value = bullId,
                    onValueChange = { bullId = it },
                    label = { Text(stringResource(R.string.cow_breeding_bull_label)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
            if (type == BreedingEventType.CALVING) {
                OutlinedTextField(
                    value = calfTag,
                    onValueChange = { calfTag = it },
                    label = { Text(stringResource(R.string.cow_breeding_calf_tag)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = calfName,
                    onValueChange = { calfName = it },
                    label = { Text(stringResource(R.string.cow_breeding_calf_name)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs)) {
                    AnimalSex.entries.forEach { s ->
                        FilterChip(
                            selected = calfSex == s,
                            onClick = { calfSex = s },
                            label = { Text(stringResource(CowFormatters.sexLabelRes(s))) }
                        )
                    }
                }
            } else {
                OutlinedTextField(
                    value = resultNote,
                    onValueChange = { resultNote = it },
                    label = { Text(stringResource(R.string.cow_breeding_result_label)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
            PrimaryButton(
                text = stringResource(R.string.cow_breeding_add),
                enabled = selectedAnimalId != null,
                onClick = {
                    val animalId = selectedAnimalId ?: return@PrimaryButton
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
                            expectedCalvingDate = expected,
                            note = resultNote.trim().ifBlank { null }
                        ),
                        calfTag.ifBlank { null },
                        calfName.ifBlank { null },
                        calfSex
                    )
                    onDismiss()
                },
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(FarmTheme.spacing.sm))
        }
    }
}

@Composable
fun AddHealthBottomSheet(
    animals: List<Animal>,
    preselectedAnimalId: String?,
    currencyCode: String,
    onDismiss: () -> Unit,
    onSave: (HealthEvent) -> Unit
) {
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

    FarmBottomSheet(title = stringResource(R.string.cow_health_add), onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs)
        ) {
            if (preselectedAnimalId == null && animals.isNotEmpty()) {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs)
                ) {
                    animals.forEach { animal ->
                        FilterChip(
                            selected = animal.id == selectedAnimalId,
                            onClick = { selectedAnimalId = animal.id },
                            label = { Text(animal.tag) }
                        )
                    }
                }
            }
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs)
            ) {
                HealthEventType.entries.forEach { item ->
                    FilterChip(
                        selected = type == item,
                        onClick = { type = item },
                        label = { Text(stringResource(CowFormatters.healthTypeLabelRes(item))) }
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
                    onValueChange = { costText = it },
                    label = { Text(stringResource(R.string.cow_health_cost_label)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs)) {
                OutlinedTextField(
                    value = milkWdDaysText,
                    onValueChange = { milkWdDaysText = it },
                    label = { Text(stringResource(R.string.cow_health_milk_wd_days)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = meatWdDaysText,
                    onValueChange = { meatWdDaysText = it },
                    label = { Text(stringResource(R.string.cow_health_meat_wd_days)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }
            milkWdDaysText.toIntOrNull()?.let { ScheduleFormulas.safeAfterDays(today, it) }?.let { safe ->
                Text(
                    text = stringResource(R.string.cow_health_milk_safe_from, CowFormatters.formatFullDate(safe)),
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
                    onValueChange = { nextDueDaysText = it },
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
            PrimaryButton(
                text = stringResource(R.string.cow_health_add),
                enabled = selectedAnimalId != null && name.isNotBlank(),
                onClick = {
                    val animalId = selectedAnimalId ?: return@PrimaryButton
                    val nextDue = nextDueDaysText.toLongOrNull()?.takeIf { it > 0 }?.let { today.plusDays(it) }
                    onSave(
                        HealthEvent(
                            animalId = animalId,
                            date = today,
                            type = type,
                            name = name.trim(),
                            dose = dose.trim().ifBlank { null },
                            vet = vet.trim().ifBlank { null },
                            costMinor = MoneyFormatter.fromMajorString(costText, currencyCode),
                            nextDueDate = nextDue,
                            withdrawalMilkDays = milkWdDaysText.toIntOrNull()?.takeIf { it > 0 },
                            withdrawalMeatDays = meatWdDaysText.toIntOrNull()?.takeIf { it > 0 }
                        )
                    )
                    onDismiss()
                },
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(FarmTheme.spacing.sm))
        }
    }
}

@Composable
fun AddFeedLogBottomSheet(
    projectId: String,
    feedInventory: List<InventoryBalance>,
    currencyCode: String,
    onDismiss: () -> Unit,
    onSave: (FeedLog, Boolean) -> Unit
) {
    var selectedItemId by remember { mutableStateOf<String?>(null) }
    var feedName by remember { mutableStateOf("") }
    var qtyText by remember { mutableStateOf("") }
    var costText by remember { mutableStateOf("") }

    FarmBottomSheet(title = stringResource(R.string.cow_feed_add), onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs)
        ) {
            if (feedInventory.isNotEmpty()) {
                Text(
                    text = stringResource(R.string.cow_feed_inventory_source),
                    style = FarmTheme.typography.label,
                    color = FarmTheme.colors.inkMuted
                )
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs)
                ) {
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
                    onValueChange = { qtyText = it },
                    label = { Text(stringResource(R.string.cow_feed_qty_label)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = costText,
                    onValueChange = { costText = it },
                    label = { Text(stringResource(R.string.cow_feed_cost_label)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }
            val qtyKg = qtyText.toDoubleOrNull()?.takeIf { it > 0.0 }
            PrimaryButton(
                text = stringResource(R.string.cow_feed_add),
                enabled = feedName.isNotBlank() && qtyKg != null,
                onClick = {
                    val q = qtyKg ?: return@PrimaryButton
                    val cost = MoneyFormatter.fromMajorString(costText, currencyCode) ?: 0L
                    onSave(
                        FeedLog(
                            projectId = projectId,
                            date = LocalDate.now(),
                            itemId = selectedItemId,
                            feedName = feedName.trim(),
                            qtyKg = q,
                            costMinor = cost
                        ),
                        selectedItemId == null
                    )
                    onDismiss()
                },
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(FarmTheme.spacing.sm))
        }
    }
}
