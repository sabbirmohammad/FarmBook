package com.farmbook.app.feature.fish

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
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import com.farmbook.app.R
import com.farmbook.app.core.common.money.MoneyFormatter
import com.farmbook.app.core.common.units.AreaUnit
import com.farmbook.app.core.common.units.UnitConversions
import com.farmbook.app.core.designsystem.component.FarmBottomSheet
import com.farmbook.app.core.designsystem.component.PrimaryButton
import com.farmbook.app.core.designsystem.theme.FarmTheme
import com.farmbook.app.domain.formulas.FishFormulas
import com.farmbook.app.domain.model.Cycle
import com.farmbook.app.domain.model.FishFeedLog
import com.farmbook.app.domain.model.FishHarvest
import com.farmbook.app.domain.model.InventoryBalance
import com.farmbook.app.domain.model.Pond
import com.farmbook.app.domain.model.PondCycleStatus
import com.farmbook.app.domain.model.PondEvent
import com.farmbook.app.domain.model.PondEventType
import com.farmbook.app.domain.model.Stocking
import com.farmbook.app.domain.model.WaterQuality
import com.farmbook.app.domain.model.WaterSourceType
import java.time.LocalDate

@Composable
fun AddPondBottomSheet(projectId: String, defaultAreaUnit: AreaUnit, onDismiss: () -> Unit, onSave: (Pond) -> Unit) {
    var name by remember { mutableStateOf("") }
    var areaText by remember { mutableStateOf("50") }
    var areaUnit by remember { mutableStateOf(defaultAreaUnit) }
    var depthText by remember { mutableStateOf("1.5") }
    var source by remember { mutableStateOf(WaterSourceType.TUBEWELL) }

    FarmBottomSheet(title = stringResource(R.string.fish_add_pond), onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs)
        ) {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text(stringResource(R.string.fish_pond_name_label)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = areaText,
                onValueChange = { areaText = it },
                label = { Text("${stringResource(R.string.fish_area_label)} (${areaUnit.symbol})") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs)
            ) {
                AreaUnit.entries.forEach { u ->
                    FilterChip(selected = areaUnit == u, onClick = { areaUnit = u }, label = { Text(u.symbol) })
                }
            }
            OutlinedTextField(
                value = depthText,
                onValueChange = { depthText = it },
                label = { Text(stringResource(R.string.fish_depth_label)) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs)
            ) {
                WaterSourceType.entries.forEach { ws ->
                    FilterChip(selected = source == ws, onClick = { source = ws }, label = { Text(ws.name) })
                }
            }
            val areaVal = areaText.toDoubleOrNull()?.takeIf { it > 0.0 }
            PrimaryButton(
                text = stringResource(R.string.fish_add_pond),
                enabled = name.isNotBlank() && areaVal != null,
                onClick = {
                    val sqm = UnitConversions.areaToSqm(areaVal ?: return@PrimaryButton, areaUnit)
                    onSave(
                        Pond(
                            projectId = projectId,
                            name = name.trim(),
                            areaSqm = sqm,
                            areaDisplayUnit = areaUnit,
                            avgDepthM = depthText.toDoubleOrNull()?.coerceAtLeast(0.3) ?: 1.5,
                            waterSource = source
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
fun NewCycleBottomSheet(
    ponds: List<Pond>,
    preselectedPondId: String?,
    currencyCode: String,
    onDismiss: () -> Unit,
    onSave: (Cycle, Stocking) -> Unit
) {
    var selectedPondId by remember(preselectedPondId, ponds) {
        mutableStateOf(preselectedPondId ?: ponds.firstOrNull()?.id)
    }
    var code by remember { mutableStateOf("CY-${LocalDate.now().monthValue}") }
    var prepDone by remember { mutableStateOf(true) }
    var species by remember { mutableStateOf("Tilapia") }
    var countText by remember { mutableStateOf("2000") }
    var avgWeightText by remember { mutableStateOf("10") }
    var costText by remember { mutableStateOf("") }

    FarmBottomSheet(title = stringResource(R.string.fish_new_cycle), onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs)
        ) {
            if (preselectedPondId == null && ponds.isNotEmpty()) {
                PondChipRow(ponds = ponds, selectedPondId = selectedPondId) { selectedPondId = it }
            }
            OutlinedTextField(
                value = code,
                onValueChange = { code = it },
                label = { Text(stringResource(R.string.fish_cycle_code_label)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                Checkbox(checked = prepDone, onCheckedChange = { prepDone = it })
                Text(stringResource(R.string.fish_cycle_prep_done), style = FarmTheme.typography.label)
            }
            OutlinedTextField(
                value = species,
                onValueChange = { species = it },
                label = { Text(stringResource(R.string.fish_species_label)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Row(horizontalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs)) {
                OutlinedTextField(
                    value = countText,
                    onValueChange = { countText = it.filter { c -> c.isDigit() } },
                    label = { Text(stringResource(R.string.fish_stock_count_label)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = avgWeightText,
                    onValueChange = { avgWeightText = it },
                    label = { Text(stringResource(R.string.fish_stock_avg_g_label)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }
            OutlinedTextField(
                value = costText,
                onValueChange = { costText = it },
                label = { Text(stringResource(R.string.fish_stock_cost_label)) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            val cnt = countText.toIntOrNull() ?: 0
            DensityPreviewBanner(pond = ponds.firstOrNull { it.id == selectedPondId }, count = cnt)
            PrimaryButton(
                text = stringResource(R.string.fish_new_cycle),
                enabled = selectedPondId != null && code.isNotBlank() && species.isNotBlank() && cnt > 0,
                onClick = {
                    val pId = selectedPondId ?: return@PrimaryButton
                    val (cycle, stocking) = buildCycleAndStocking(
                        pondId = pId,
                        code = code,
                        prepDone = prepDone,
                        species = species,
                        count = cnt,
                        avgWeightText = avgWeightText,
                        costText = costText,
                        currencyCode = currencyCode
                    )
                    onSave(cycle, stocking)
                    onDismiss()
                },
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(FarmTheme.spacing.sm))
        }
    }
}

@Composable
private fun DensityPreviewBanner(pond: Pond?, count: Int) {
    if (pond == null || count <= 0) return
    val perDec = FishFormulas.stockingDensityPerDecimal(count, pond.areaSqm) ?: 0.0
    val perSqm = FishFormulas.stockingDensityPerSqm(count, pond.areaSqm) ?: 0.0
    Text(
        text = stringResource(R.string.fish_density_preview, perDec, perSqm),
        style = FarmTheme.typography.numericLabel,
        color = FarmTheme.colors.brand
    )
}

private fun buildCycleAndStocking(
    pondId: String,
    code: String,
    prepDone: Boolean,
    species: String,
    count: Int,
    avgWeightText: String,
    costText: String,
    currencyCode: String
): Pair<Cycle, Stocking> {
    val today = LocalDate.now()
    val avgG = avgWeightText.toDoubleOrNull()?.takeIf { it > 0.0 } ?: 10.0
    val cycle = Cycle(
        pondId = pondId,
        code = code.trim(),
        startDate = today,
        prepDone = prepDone,
        status = PondCycleStatus.ACTIVE
    )
    val stocking = Stocking(
        cycleId = cycle.id,
        species = species.trim(),
        count = count,
        avgWeightG = avgG,
        totalBiomassKg = count.toDouble() * avgG / 1000.0,
        costMinor = MoneyFormatter.fromMajorString(costText, currencyCode) ?: 0L,
        date = today
    )
    return cycle to stocking
}

@Composable
fun AddWaterTestBottomSheet(
    ponds: List<Pond>,
    preselectedPondId: String?,
    onDismiss: () -> Unit,
    onSave: (WaterQuality) -> Unit
) {
    var selectedPondId by remember(preselectedPondId, ponds) {
        mutableStateOf(preselectedPondId ?: ponds.firstOrNull()?.id)
    }
    var doText by remember { mutableStateOf("") }
    var phText by remember { mutableStateOf("") }
    var tempText by remember { mutableStateOf("") }
    var ammoniaText by remember { mutableStateOf("") }

    FarmBottomSheet(title = stringResource(R.string.fish_water_test_add), onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs)
        ) {
            if (preselectedPondId == null && ponds.isNotEmpty()) {
                PondChipRow(ponds = ponds, selectedPondId = selectedPondId) { selectedPondId = it }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs)) {
                OutlinedTextField(
                    value = doText,
                    onValueChange = { doText = it },
                    label = { Text(stringResource(R.string.fish_water_do)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = phText,
                    onValueChange = { phText = it },
                    label = { Text(stringResource(R.string.fish_water_ph)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs)) {
                OutlinedTextField(
                    value = tempText,
                    onValueChange = { tempText = it },
                    label = { Text(stringResource(R.string.fish_water_temp)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = ammoniaText,
                    onValueChange = { ammoniaText = it },
                    label = { Text(stringResource(R.string.fish_water_ammonia)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }
            val doVal = doText.toDoubleOrNull()
            val phVal = phText.toDoubleOrNull()
            val tempVal = tempText.toDoubleOrNull()
            val nh3Val = ammoniaText.toDoubleOrNull()
            val hasAny = listOfNotNull(doVal, phVal, tempVal, nh3Val).isNotEmpty()
            PrimaryButton(
                text = stringResource(R.string.qa_save),
                enabled = selectedPondId != null && hasAny,
                onClick = {
                    val pId = selectedPondId ?: return@PrimaryButton
                    onSave(
                        WaterQuality(
                            pondId = pId,
                            doMgL = doVal,
                            ph = phVal,
                            tempC = tempVal,
                            ammoniaMgL = nh3Val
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
fun AddSamplingBottomSheet(
    cycles: List<Cycle>,
    preselectedCycleId: String?,
    onDismiss: () -> Unit,
    onSave: (String, Int, Double, Int) -> Unit
) {
    var selectedCycleId by remember(preselectedCycleId, cycles) {
        mutableStateOf(preselectedCycleId ?: cycles.firstOrNull()?.id)
    }
    var countText by remember { mutableStateOf("30") }
    var totalKgText by remember { mutableStateOf("") }
    var survText by remember { mutableStateOf("") }

    FarmBottomSheet(title = stringResource(R.string.fish_sample_add), onDismissRequest = onDismiss) {
        Column(verticalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs)) {
            if (preselectedCycleId == null && cycles.isNotEmpty()) {
                CycleChipRow(cycles = cycles, selectedCycleId = selectedCycleId) { selectedCycleId = it }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs)) {
                OutlinedTextField(
                    value = countText,
                    onValueChange = { countText = it.filter { c -> c.isDigit() } },
                    label = { Text(stringResource(R.string.fish_sample_count)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = totalKgText,
                    onValueChange = { totalKgText = it },
                    label = { Text(stringResource(R.string.fish_sample_total_kg)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }
            OutlinedTextField(
                value = survText,
                onValueChange = { survText = it.filter { c -> c.isDigit() } },
                label = { Text("${stringResource(R.string.fish_stock_count_label)} (est. live)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            val cnt = countText.toIntOrNull() ?: 0
            val kg = totalKgText.toDoubleOrNull() ?: 0.0
            PrimaryButton(
                text = stringResource(R.string.qa_save),
                enabled = selectedCycleId != null && cnt > 0 && kg > 0.0,
                onClick = {
                    selectedCycleId?.let { onSave(it, cnt, kg, survText.toIntOrNull() ?: 0) }
                    onDismiss()
                },
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(FarmTheme.spacing.sm))
        }
    }
}

@Composable
fun AddFishFeedBottomSheet(
    cycles: List<Cycle>,
    feedInventory: List<InventoryBalance>,
    currencyCode: String,
    onDismiss: () -> Unit,
    onSave: (FishFeedLog, Boolean) -> Unit
) {
    var selectedCycleId by remember(cycles) { mutableStateOf(cycles.firstOrNull()?.id) }
    var selectedItemId by remember { mutableStateOf<String?>(null) }
    var feedName by remember { mutableStateOf("Floating 30% pellet") }
    var qtyText by remember { mutableStateOf("") }
    var proteinText by remember { mutableStateOf("30") }
    var costText by remember { mutableStateOf("") }

    FarmBottomSheet(title = stringResource(R.string.fish_feed_add), onDismissRequest = onDismiss) {
        Column(verticalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs)) {
            if (cycles.isNotEmpty()) {
                CycleChipRow(cycles = cycles, selectedCycleId = selectedCycleId) { selectedCycleId = it }
            }
            if (feedInventory.isNotEmpty()) {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs)
                ) {
                    feedInventory.forEach { bal ->
                        FilterChip(
                            selected = selectedItemId == bal.item.id,
                            onClick = {
                                selectedItemId = if (selectedItemId == bal.item.id) null else bal.item.id
                                if (selectedItemId != null) feedName = bal.item.name
                            },
                            label = { Text(bal.item.name) }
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
                    value = proteinText,
                    onValueChange = { proteinText = it },
                    label = { Text(stringResource(R.string.fish_feed_protein_pct)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }
            OutlinedTextField(
                value = costText,
                onValueChange = { costText = it },
                label = { Text(stringResource(R.string.cow_feed_cost_label)) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            val qty = qtyText.toDoubleOrNull()?.takeIf { it > 0.0 }
            PrimaryButton(
                text = stringResource(R.string.qa_save),
                enabled = selectedCycleId != null && feedName.isNotBlank() && qty != null,
                onClick = {
                    val cId = selectedCycleId ?: return@PrimaryButton
                    onSave(
                        FishFeedLog(
                            cycleId = cId,
                            date = LocalDate.now(),
                            itemId = selectedItemId,
                            feedName = feedName.trim(),
                            qtyKg = qty ?: 0.0,
                            proteinPct = proteinText.toDoubleOrNull(),
                            costMinor = MoneyFormatter.fromMajorString(costText, currencyCode) ?: 0L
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

@Composable
fun AddPondEventBottomSheet(
    cycles: List<Cycle>,
    currencyCode: String,
    onDismiss: () -> Unit,
    onSave: (PondEvent) -> Unit
) {
    var selectedCycleId by remember(cycles) { mutableStateOf(cycles.firstOrNull()?.id) }
    var type by remember { mutableStateOf(PondEventType.LIMING) }
    var actionText by remember { mutableStateOf("") }
    var costText by remember { mutableStateOf("") }

    FarmBottomSheet(title = stringResource(R.string.fish_event_add), onDismissRequest = onDismiss) {
        Column(verticalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs)) {
            if (cycles.isNotEmpty()) {
                CycleChipRow(cycles = cycles, selectedCycleId = selectedCycleId) { selectedCycleId = it }
            }
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs)
            ) {
                PondEventType.entries.forEach { t ->
                    FilterChip(
                        selected = type == t,
                        onClick = { type = t },
                        label = { Text(t.name.replace("_", " ")) }
                    )
                }
            }
            OutlinedTextField(
                value = actionText,
                onValueChange = { actionText = it },
                label = { Text(stringResource(R.string.fish_event_action_label)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = costText,
                onValueChange = { costText = it },
                label = { Text(stringResource(R.string.cow_health_cost_label)) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            PrimaryButton(
                text = stringResource(R.string.qa_save),
                enabled = selectedCycleId != null && actionText.isNotBlank(),
                onClick = {
                    val cId = selectedCycleId ?: return@PrimaryButton
                    onSave(
                        PondEvent(
                            cycleId = cId,
                            date = LocalDate.now(),
                            type = type,
                            productOrAction = actionText.trim(),
                            costMinor = MoneyFormatter.fromMajorString(costText, currencyCode)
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
fun AddHarvestBottomSheet(
    cycles: List<Cycle>,
    currencyCode: String,
    onDismiss: () -> Unit,
    onSave: (FishHarvest, Boolean) -> Unit
) {
    var selectedCycleId by remember(cycles) { mutableStateOf(cycles.firstOrNull()?.id) }
    var species by remember { mutableStateOf("Tilapia") }
    var kgText by remember { mutableStateOf("") }
    var priceText by remember { mutableStateOf("") }
    var buyer by remember { mutableStateOf("") }
    var isFinal by remember { mutableStateOf(false) }

    FarmBottomSheet(title = stringResource(R.string.fish_harvest_add), onDismissRequest = onDismiss) {
        Column(verticalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs)) {
            if (cycles.isNotEmpty()) {
                CycleChipRow(cycles = cycles, selectedCycleId = selectedCycleId) { selectedCycleId = it }
            }
            OutlinedTextField(
                value = species,
                onValueChange = { species = it },
                label = { Text(stringResource(R.string.fish_species_label)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Row(horizontalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs)) {
                OutlinedTextField(
                    value = kgText,
                    onValueChange = { kgText = it },
                    label = { Text(stringResource(R.string.fish_harvest_kg)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = priceText,
                    onValueChange = { priceText = it },
                    label = { Text(stringResource(R.string.fish_harvest_price_kg)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }
            OutlinedTextField(
                value = buyer,
                onValueChange = { buyer = it },
                label = { Text(stringResource(R.string.fish_harvest_buyer)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                Checkbox(checked = isFinal, onCheckedChange = { isFinal = it })
                Text(stringResource(R.string.fish_harvest_final), style = FarmTheme.typography.label)
            }
            val kg = kgText.toDoubleOrNull()?.takeIf { it > 0.0 }
            val priceMinor = MoneyFormatter.fromMajorString(priceText, currencyCode) ?: 0L
            PrimaryButton(
                text = stringResource(R.string.qa_save),
                enabled = selectedCycleId != null && species.isNotBlank() && kg != null,
                onClick = {
                    val cId = selectedCycleId ?: return@PrimaryButton
                    val k = kg ?: return@PrimaryButton
                    onSave(
                        FishHarvest(
                            cycleId = cId,
                            date = LocalDate.now(),
                            partialOrFinal = if (isFinal) "Final" else "Partial",
                            species = species.trim(),
                            kgHarvested = k,
                            pricePerKgMinor = priceMinor,
                            totalAmountMinor = (k * priceMinor).toLong(),
                            buyer = buyer.trim().ifBlank { null }
                        ),
                        isFinal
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
private fun PondChipRow(ponds: List<Pond>, selectedPondId: String?, onSelect: (String) -> Unit) {
    Row(
        modifier = Modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs)
    ) {
        ponds.forEach { pond ->
            FilterChip(selected = pond.id == selectedPondId, onClick = {
                onSelect(pond.id)
            }, label = { Text(pond.name) })
        }
    }
}

@Composable
private fun CycleChipRow(cycles: List<Cycle>, selectedCycleId: String?, onSelect: (String) -> Unit) {
    Row(
        modifier = Modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs)
    ) {
        cycles.forEach { cycle ->
            FilterChip(
                selected = cycle.id == selectedCycleId,
                onClick = { onSelect(cycle.id) },
                label = { Text(cycle.code) }
            )
        }
    }
}
