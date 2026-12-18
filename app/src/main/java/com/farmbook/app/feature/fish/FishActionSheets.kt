package com.farmbook.app.feature.fish

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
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
import com.farmbook.app.core.common.format.AppFormatter
import com.farmbook.app.core.common.format.FormatConfig
import com.farmbook.app.core.common.format.filterDecimalInput
import com.farmbook.app.core.common.format.filterIntInput
import com.farmbook.app.core.common.format.temperatureToC
import com.farmbook.app.core.common.units.AreaUnit
import com.farmbook.app.core.common.units.TemperatureUnit
import com.farmbook.app.core.common.units.UnitConversions
import com.farmbook.app.core.designsystem.component.FarmSheet
import com.farmbook.app.core.designsystem.component.FarmSheetDetent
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
import com.farmbook.app.feature.common.FISH_SPECIES_PRESETS
import com.farmbook.app.feature.common.labelRes
import java.time.LocalDate

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AddPondBottomSheet(projectId: String, defaultAreaUnit: AreaUnit, onDismiss: () -> Unit, onSave: (Pond) -> Unit) {
    val cfg = FarmTheme.formatConfig
    val initArea = remember(cfg) { AppFormatter.formatNumber(50, 0, cfg, southAsianGrouping = false) }
    val initDepth = remember(cfg) { AppFormatter.formatNumber(1.5, 1, cfg, southAsianGrouping = false) }
    var name by remember { mutableStateOf("") }
    var areaText by remember(initArea) { mutableStateOf(initArea) }
    var areaUnit by remember { mutableStateOf(defaultAreaUnit) }
    var depthText by remember(initDepth) { mutableStateOf(initDepth) }
    var source by remember { mutableStateOf(WaterSourceType.TUBEWELL) }

    val areaVal = AppFormatter.parseNumber(areaText)?.takeIf { it > 0.0 }
    val isDirty = name.isNotBlank() || areaText != initArea || depthText != initDepth

    FarmSheet(
        title = stringResource(R.string.fish_add_pond),
        detent = FarmSheetDetent.HALF,
        isDirty = isDirty,
        primaryLabel = stringResource(R.string.fish_add_pond),
        primaryEnabled = name.isNotBlank() && areaVal != null,
        onPrimaryClick = {
            val validArea = areaVal ?: return@FarmSheet
            val sqm = UnitConversions.areaToSqm(validArea, areaUnit, cfg.bighaDecimals)
            onSave(
                Pond(
                    projectId = projectId,
                    name = name.trim(),
                    areaSqm = sqm,
                    areaDisplayUnit = areaUnit,
                    avgDepthM = AppFormatter.parseNumber(depthText)?.coerceAtLeast(0.3) ?: 1.5,
                    waterSource = source
                )
            )
            onDismiss()
        },
        secondaryLabel = stringResource(R.string.action_cancel),
        onSecondaryClick = onDismiss,
        onDismissRequest = onDismiss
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
            onValueChange = { areaText = filterDecimalInput(it) },
            label = {
                Text(
                    stringResource(
                        R.string.fish_area_unit_hint,
                        stringResource(R.string.fish_area_label),
                        stringResource(areaUnit.labelRes())
                    )
                )
            },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs),
            verticalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs)
        ) {
            AreaUnit.entries.forEach { u ->
                FilterChip(
                    selected = areaUnit == u,
                    onClick = { areaUnit = u },
                    label = { Text(stringResource(u.labelRes())) }
                )
            }
        }
        OutlinedTextField(
            value = depthText,
            onValueChange = { depthText = filterDecimalInput(it) },
            label = { Text(stringResource(R.string.fish_depth_label)) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs),
            verticalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs)
        ) {
            WaterSourceType.entries.forEach { ws ->
                FilterChip(
                    selected = source == ws,
                    onClick = { source = ws },
                    label = { Text(stringResource(ws.labelRes())) }
                )
            }
        }
    }
}

@Composable
fun NewCycleBottomSheet(
    ponds: List<Pond>,
    preselectedPondId: String?,
    onDismiss: () -> Unit,
    onSave: (Cycle, Stocking) -> Unit
) {
    val cfg = FarmTheme.formatConfig
    val defaultSpecies = stringResource(R.string.species_tilapia)
    val initCount = remember(cfg) { AppFormatter.formatNumber(2000, 0, cfg, southAsianGrouping = false) }
    val initAvg = remember(cfg) { AppFormatter.formatNumber(10, 0, cfg, southAsianGrouping = false) }
    var selectedPondId by remember(preselectedPondId, ponds) {
        mutableStateOf(preselectedPondId ?: ponds.firstOrNull()?.id)
    }
    var code by remember { mutableStateOf("CY-${LocalDate.now().monthValue}") }
    var prepDone by remember { mutableStateOf(true) }
    var species by remember(defaultSpecies) { mutableStateOf(defaultSpecies) }
    var countText by remember(initCount) { mutableStateOf(initCount) }
    var avgWeightText by remember(initAvg) { mutableStateOf(initAvg) }
    var costText by remember { mutableStateOf("") }
    val cnt = AppFormatter.parseLong(countText)?.toInt() ?: 0

    FarmSheet(
        title = stringResource(R.string.fish_new_cycle),
        detent = FarmSheetDetent.EXPANDED,
        isDirty = costText.isNotBlank() || countText != initCount,
        primaryLabel = stringResource(R.string.fish_new_cycle),
        primaryEnabled = selectedPondId != null && code.isNotBlank() && species.isNotBlank() && cnt > 0,
        onPrimaryClick = {
            val pId = selectedPondId ?: return@FarmSheet
            val (cycle, stocking) = buildCycleAndStocking(
                pondId = pId,
                code = code,
                prepDone = prepDone,
                species = species,
                count = cnt,
                avgWeightText = avgWeightText,
                costText = costText,
                cfg = cfg
            )
            onSave(cycle, stocking)
            onDismiss()
        },
        secondaryLabel = stringResource(R.string.action_cancel),
        onSecondaryClick = onDismiss,
        onDismissRequest = onDismiss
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
        SpeciesPresetChips(selectedSpecies = species, onSelect = { species = it })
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
                onValueChange = { countText = filterIntInput(it) },
                label = { Text(stringResource(R.string.fish_stock_count_label)) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
            OutlinedTextField(
                value = avgWeightText,
                onValueChange = { avgWeightText = filterDecimalInput(it) },
                label = { Text(stringResource(R.string.fish_stock_avg_g_label)) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
        }
        OutlinedTextField(
            value = costText,
            onValueChange = { costText = filterDecimalInput(it) },
            label = { Text(stringResource(R.string.fish_stock_cost_label)) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        DensityPreviewBanner(pond = ponds.firstOrNull { it.id == selectedPondId }, count = cnt, cfg = cfg)
    }
}

@Composable
private fun DensityPreviewBanner(pond: Pond?, count: Int, cfg: FormatConfig) {
    if (pond == null || count <= 0) return
    val perDec = FishFormulas.stockingDensityPerDecimal(count, pond.areaSqm) ?: 0.0
    val perSqm = FishFormulas.stockingDensityPerSqm(count, pond.areaSqm) ?: 0.0
    val decStr = AppFormatter.formatNumber(perDec, decimals = 0, config = cfg)
    val sqmStr = AppFormatter.formatNumber(perSqm, decimals = 1, config = cfg)
    Text(
        text = stringResource(R.string.fish_density_preview, decStr, sqmStr),
        style = FarmTheme.typography.numericLabel,
        color = FarmTheme.colors.brand
    )
}

@Suppress("LongParameterList")
private fun buildCycleAndStocking(
    pondId: String,
    code: String,
    prepDone: Boolean,
    species: String,
    count: Int,
    avgWeightText: String,
    costText: String,
    cfg: FormatConfig
): Pair<Cycle, Stocking> {
    val today = LocalDate.now()
    val avgG = AppFormatter.parseNumber(avgWeightText)?.takeIf { it > 0.0 } ?: 10.0
    val costParsed = AppFormatter.parseMoneyToPoisha(costText, cfg)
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
        costMinor = costParsed?.first?.poisha ?: 0L,
        date = today,
        enteredCurrency = costParsed?.second?.enteredCurrency,
        enteredAmountMinor = costParsed?.second?.enteredAmountMinor,
        fxRateUsed = costParsed?.second?.fxRateUsed
    )
    return cycle to stocking
}

@Composable
fun AddWaterTestBottomSheet(
    ponds: List<Pond>,
    preselectedPondId: String?,
    tempUnit: TemperatureUnit = TemperatureUnit.CELSIUS,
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

    val doVal = AppFormatter.parseNumber(doText)
    val phVal = AppFormatter.parseNumber(phText)
    val rawTemp = AppFormatter.parseNumber(tempText)
    val tempC = rawTemp?.let { temperatureToC(it, tempUnit) }
    val nh3Val = AppFormatter.parseNumber(ammoniaText)
    val hasAny = listOfNotNull(doVal, phVal, tempC, nh3Val).isNotEmpty()

    FarmSheet(
        title = stringResource(R.string.fish_water_test_add),
        detent = FarmSheetDetent.HALF,
        isDirty = hasAny,
        primaryLabel = stringResource(R.string.qa_save),
        primaryEnabled = selectedPondId != null && hasAny,
        onPrimaryClick = {
            val pId = selectedPondId ?: return@FarmSheet
            onSave(WaterQuality(pondId = pId, doMgL = doVal, ph = phVal, tempC = tempC, ammoniaMgL = nh3Val))
            onDismiss()
        },
        secondaryLabel = stringResource(R.string.action_cancel),
        onSecondaryClick = onDismiss,
        onDismissRequest = onDismiss
    ) {
        if (preselectedPondId == null && ponds.isNotEmpty()) {
            PondChipRow(ponds = ponds, selectedPondId = selectedPondId) { selectedPondId = it }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs)) {
            OutlinedTextField(
                value = doText,
                onValueChange = { doText = filterDecimalInput(it) },
                label = { Text(stringResource(R.string.fish_water_do)) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
            OutlinedTextField(
                value = phText,
                onValueChange = { phText = filterDecimalInput(it) },
                label = { Text(stringResource(R.string.fish_water_ph)) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs)) {
            OutlinedTextField(
                value = tempText,
                onValueChange = { tempText = filterDecimalInput(it) },
                label = { Text(stringResource(R.string.fish_water_temp_unit, tempUnit.symbol)) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
            OutlinedTextField(
                value = ammoniaText,
                onValueChange = { ammoniaText = filterDecimalInput(it) },
                label = { Text(stringResource(R.string.fish_water_ammonia)) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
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
    val cfg = FarmTheme.formatConfig
    val initCount = remember(cfg) { AppFormatter.formatNumber(30, 0, cfg, southAsianGrouping = false) }
    var selectedCycleId by remember(preselectedCycleId, cycles) {
        mutableStateOf(preselectedCycleId ?: cycles.firstOrNull()?.id)
    }
    var countText by remember(initCount) { mutableStateOf(initCount) }
    var totalKgText by remember { mutableStateOf("") }
    var survText by remember { mutableStateOf("") }

    val cnt = AppFormatter.parseLong(countText)?.toInt() ?: 0
    val kg = AppFormatter.parseNumber(totalKgText) ?: 0.0

    FarmSheet(
        title = stringResource(R.string.fish_sample_add),
        detent = FarmSheetDetent.HALF,
        isDirty = totalKgText.isNotBlank() || survText.isNotBlank() || countText != initCount,
        primaryLabel = stringResource(R.string.qa_save),
        primaryEnabled = selectedCycleId != null && cnt > 0 && kg > 0.0,
        onPrimaryClick = {
            selectedCycleId?.let { onSave(it, cnt, kg, AppFormatter.parseLong(survText)?.toInt() ?: 0) }
            onDismiss()
        },
        secondaryLabel = stringResource(R.string.action_cancel),
        onSecondaryClick = onDismiss,
        onDismissRequest = onDismiss
    ) {
        if (preselectedCycleId == null && cycles.isNotEmpty()) {
            CycleChipRow(cycles = cycles, selectedCycleId = selectedCycleId) { selectedCycleId = it }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs)) {
            OutlinedTextField(
                value = countText,
                onValueChange = { countText = filterIntInput(it) },
                label = { Text(stringResource(R.string.fish_sample_count)) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
            OutlinedTextField(
                value = totalKgText,
                onValueChange = { totalKgText = filterDecimalInput(it) },
                label = { Text(stringResource(R.string.fish_sample_total_kg)) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
        }
        OutlinedTextField(
            value = survText,
            onValueChange = { survText = filterIntInput(it) },
            label = {
                Text(stringResource(R.string.fish_est_live_hint, stringResource(R.string.fish_stock_count_label)))
            },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AddFishFeedBottomSheet(
    cycles: List<Cycle>,
    feedInventory: List<InventoryBalance>,
    onDismiss: () -> Unit,
    onSave: (FishFeedLog, Boolean) -> Unit
) {
    val cfg = FarmTheme.formatConfig
    val defaultFeed = stringResource(R.string.fish_default_feed_name)
    val initProtein = remember(cfg) { AppFormatter.formatNumber(30, 0, cfg, southAsianGrouping = false) }
    var selectedCycleId by remember(cycles) { mutableStateOf(cycles.firstOrNull()?.id) }
    var selectedItemId by remember { mutableStateOf<String?>(null) }
    var feedName by remember(defaultFeed) { mutableStateOf(defaultFeed) }
    var qtyText by remember { mutableStateOf("") }
    var proteinText by remember(initProtein) { mutableStateOf(initProtein) }
    var costText by remember { mutableStateOf("") }

    val qty = AppFormatter.parseNumber(qtyText)?.takeIf { it > 0.0 }

    FarmSheet(
        title = stringResource(R.string.fish_feed_add),
        detent = FarmSheetDetent.EXPANDED,
        isDirty = qtyText.isNotBlank() || costText.isNotBlank(),
        primaryLabel = stringResource(R.string.qa_save),
        primaryEnabled = selectedCycleId != null && feedName.isNotBlank() && qty != null,
        onPrimaryClick = {
            val cId = selectedCycleId ?: return@FarmSheet
            val costParsed = AppFormatter.parseMoneyToPoisha(costText, cfg)
            onSave(
                FishFeedLog(
                    cycleId = cId,
                    date = LocalDate.now(),
                    itemId = selectedItemId,
                    feedName = feedName.trim(),
                    qtyKg = qty ?: 0.0,
                    proteinPct = AppFormatter.parseNumber(proteinText),
                    costMinor = costParsed?.first?.poisha ?: 0L,
                    enteredCurrency = costParsed?.second?.enteredCurrency,
                    enteredAmountMinor = costParsed?.second?.enteredAmountMinor,
                    fxRateUsed = costParsed?.second?.fxRateUsed
                ),
                selectedItemId == null
            )
            onDismiss()
        },
        secondaryLabel = stringResource(R.string.action_cancel),
        onSecondaryClick = onDismiss,
        onDismissRequest = onDismiss
    ) {
        if (cycles.isNotEmpty()) {
            CycleChipRow(cycles = cycles, selectedCycleId = selectedCycleId) { selectedCycleId = it }
        }
        if (feedInventory.isNotEmpty()) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs),
                verticalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs)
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
                onValueChange = { qtyText = filterDecimalInput(it) },
                label = { Text(stringResource(R.string.cow_feed_qty_label)) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
            OutlinedTextField(
                value = proteinText,
                onValueChange = { proteinText = filterDecimalInput(it) },
                label = { Text(stringResource(R.string.fish_feed_protein_pct)) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
        }
        OutlinedTextField(
            value = costText,
            onValueChange = { costText = filterDecimalInput(it) },
            label = { Text(stringResource(R.string.cow_feed_cost_label)) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AddPondEventBottomSheet(cycles: List<Cycle>, onDismiss: () -> Unit, onSave: (PondEvent) -> Unit) {
    val cfg = FarmTheme.formatConfig
    var selectedCycleId by remember(cycles) { mutableStateOf(cycles.firstOrNull()?.id) }
    var type by remember { mutableStateOf(PondEventType.LIMING) }
    var actionText by remember { mutableStateOf("") }
    var costText by remember { mutableStateOf("") }

    FarmSheet(
        title = stringResource(R.string.fish_event_add),
        detent = FarmSheetDetent.HALF,
        isDirty = actionText.isNotBlank() || costText.isNotBlank(),
        primaryLabel = stringResource(R.string.qa_save),
        primaryEnabled = selectedCycleId != null && actionText.isNotBlank(),
        onPrimaryClick = {
            val cId = selectedCycleId ?: return@FarmSheet
            val costParsed = AppFormatter.parseMoneyToPoisha(costText, cfg)
            onSave(
                PondEvent(
                    cycleId = cId,
                    date = LocalDate.now(),
                    type = type,
                    productOrAction = actionText.trim(),
                    costMinor = costParsed?.first?.poisha,
                    enteredCurrency = costParsed?.second?.enteredCurrency,
                    enteredAmountMinor = costParsed?.second?.enteredAmountMinor,
                    fxRateUsed = costParsed?.second?.fxRateUsed
                )
            )
            onDismiss()
        },
        secondaryLabel = stringResource(R.string.action_cancel),
        onSecondaryClick = onDismiss,
        onDismissRequest = onDismiss
    ) {
        if (cycles.isNotEmpty()) {
            CycleChipRow(cycles = cycles, selectedCycleId = selectedCycleId) { selectedCycleId = it }
        }
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs),
            verticalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs)
        ) {
            PondEventType.entries.forEach { t ->
                FilterChip(
                    selected = type == t,
                    onClick = { type = t },
                    label = { Text(stringResource(t.labelRes())) }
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
            onValueChange = { costText = filterDecimalInput(it) },
            label = { Text(stringResource(R.string.cow_health_cost_label)) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
fun AddHarvestBottomSheet(cycles: List<Cycle>, onDismiss: () -> Unit, onSave: (FishHarvest, Boolean) -> Unit) {
    val cfg = FarmTheme.formatConfig
    val defaultSpecies = stringResource(R.string.species_tilapia)
    var selectedCycleId by remember(cycles) { mutableStateOf(cycles.firstOrNull()?.id) }
    var species by remember(defaultSpecies) { mutableStateOf(defaultSpecies) }
    var kgText by remember { mutableStateOf("") }
    var priceText by remember { mutableStateOf("") }
    var buyer by remember { mutableStateOf("") }
    var isFinal by remember { mutableStateOf(false) }

    val kg = AppFormatter.parseNumber(kgText)?.takeIf { it > 0.0 }
    val priceParsed = AppFormatter.parseMoneyToPoisha(priceText, cfg)
    val priceMinor = priceParsed?.first?.poisha ?: 0L

    FarmSheet(
        title = stringResource(R.string.fish_harvest_add),
        detent = FarmSheetDetent.EXPANDED,
        isDirty = kgText.isNotBlank() || priceText.isNotBlank() || buyer.isNotBlank(),
        primaryLabel = stringResource(R.string.qa_save),
        primaryEnabled = selectedCycleId != null && species.isNotBlank() && kg != null,
        onPrimaryClick = {
            val cId = selectedCycleId ?: return@FarmSheet
            val k = kg ?: return@FarmSheet
            val totalEnteredMinor = priceParsed?.second?.enteredAmountMinor?.let { (k * it).toLong() }
            onSave(
                FishHarvest(
                    cycleId = cId,
                    date = LocalDate.now(),
                    partialOrFinal = if (isFinal) "Final" else "Partial",
                    species = species.trim(),
                    kgHarvested = k,
                    pricePerKgMinor = priceMinor,
                    totalAmountMinor = (k * priceMinor).toLong(),
                    buyer = buyer.trim().ifBlank { null },
                    enteredCurrency = priceParsed?.second?.enteredCurrency,
                    enteredAmountMinor = totalEnteredMinor,
                    fxRateUsed = priceParsed?.second?.fxRateUsed
                ),
                isFinal
            )
            onDismiss()
        },
        secondaryLabel = stringResource(R.string.action_cancel),
        onSecondaryClick = onDismiss,
        onDismissRequest = onDismiss
    ) {
        if (cycles.isNotEmpty()) {
            CycleChipRow(cycles = cycles, selectedCycleId = selectedCycleId) { selectedCycleId = it }
        }
        SpeciesPresetChips(selectedSpecies = species, onSelect = { species = it })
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
                onValueChange = { kgText = filterDecimalInput(it) },
                label = { Text(stringResource(R.string.fish_harvest_kg)) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
            OutlinedTextField(
                value = priceText,
                onValueChange = { priceText = filterDecimalInput(it) },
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
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SpeciesPresetChips(selectedSpecies: String, onSelect: (String) -> Unit) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs),
        verticalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs)
    ) {
        FISH_SPECIES_PRESETS.take(6).forEach { (_, resId) ->
            val label = stringResource(resId)
            FilterChip(
                selected = selectedSpecies.equals(label, ignoreCase = true),
                onClick = { onSelect(label) },
                label = { Text(label) }
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PondChipRow(ponds: List<Pond>, selectedPondId: String?, onSelect: (String) -> Unit) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs),
        verticalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs)
    ) {
        ponds.forEach { pond ->
            FilterChip(
                selected = pond.id == selectedPondId,
                onClick = { onSelect(pond.id) },
                label = { Text(pond.name) }
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CycleChipRow(cycles: List<Cycle>, selectedCycleId: String?, onSelect: (String) -> Unit) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs),
        verticalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs)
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
