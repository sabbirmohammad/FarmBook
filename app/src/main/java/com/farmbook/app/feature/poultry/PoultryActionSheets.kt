package com.farmbook.app.feature.poultry

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.FilterChip
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.farmbook.app.R
import com.farmbook.app.core.common.format.AppFormatter
import com.farmbook.app.core.common.format.FormatConfig
import com.farmbook.app.core.common.format.filterDecimalInput
import com.farmbook.app.core.common.format.filterIntInput
import com.farmbook.app.core.common.units.WeightUnit
import com.farmbook.app.core.designsystem.component.FarmSheet
import com.farmbook.app.core.designsystem.component.FarmSheetDetent
import com.farmbook.app.core.designsystem.component.StepperRow
import com.farmbook.app.core.designsystem.theme.FarmTheme
import com.farmbook.app.core.designsystem.theme.ProjectModuleType
import com.farmbook.app.domain.formulas.PoultryFormulas
import com.farmbook.app.domain.model.Batch
import com.farmbook.app.domain.model.BatchDaily
import com.farmbook.app.domain.model.BatchHealthEvent
import com.farmbook.app.domain.model.BatchHealthEventType
import com.farmbook.app.domain.model.BatchWeighing
import com.farmbook.app.domain.model.EggRecord
import com.farmbook.app.domain.model.InventoryBalance
import com.farmbook.app.domain.model.PoultryBatchType
import com.farmbook.app.domain.model.StandardCurve
import com.farmbook.app.feature.common.EstimatedStockCostText
import com.farmbook.app.feature.common.labelRes
import java.time.LocalDate

private val strainPresets = mapOf(
    PoultryBatchType.BROILER to listOf("Cobb 500", "Ross 308"),
    PoultryBatchType.LAYER to listOf("ISA Brown", "Lohmann"),
    PoultryBatchType.DUCK to listOf("Khaki Campbell", "Pekin")
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun StartBatchBottomSheet(projectId: String, onDismiss: () -> Unit, onSave: (Batch) -> Unit) {
    val cfg = FarmTheme.formatConfig
    val defaultCode = remember { "B-${LocalDate.now().dayOfMonth}" }
    val defaultCount = remember(cfg) { AppFormatter.formatNumber(1000, 0, cfg) }

    var code by remember(defaultCode) { mutableStateOf(defaultCode) }
    var type by remember { mutableStateOf(PoultryBatchType.BROILER) }
    var strain by remember { mutableStateOf("Cobb 500") }
    var initialCountText by remember(defaultCount) { mutableStateOf(defaultCount) }
    var chickCostText by remember { mutableStateOf("") }
    val count = AppFormatter.parseLong(initialCountText)?.toInt()?.takeIf { it > 0 }
    val isDirty = code != defaultCode || chickCostText.isNotBlank() || initialCountText != defaultCount

    FarmSheet(
        title = stringResource(R.string.poultry_start_batch),
        detent = FarmSheetDetent.EXPANDED,
        isDirty = isDirty,
        primaryLabel = stringResource(R.string.poultry_start_batch),
        primaryEnabled = code.isNotBlank() && strain.isNotBlank() && count != null,
        onPrimaryClick = {
            val parsedCost = AppFormatter.parseMoneyToPoisha(chickCostText, cfg)
            onSave(
                Batch(
                    projectId = projectId,
                    batchCode = code.trim(),
                    batchType = type,
                    strain = strain.trim(),
                    placementDate = LocalDate.now(),
                    initialCount = count ?: 0,
                    chickCostMinor = parsedCost?.first?.poisha ?: 0L,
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
        OutlinedTextField(
            value = code,
            onValueChange = { code = it },
            label = { Text(stringResource(R.string.poultry_batch_code_label)) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        FlowRow(horizontalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs)) {
            PoultryBatchType.entries.forEach { t ->
                FilterChip(
                    selected = type == t,
                    onClick = {
                        type = t
                        strain = strainPresets[t]?.firstOrNull() ?: "Cobb 500"
                    },
                    label = { Text(stringResource(t.labelRes())) }
                )
            }
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs)) {
            strainPresets[type].orEmpty().forEach { preset ->
                FilterChip(
                    selected = strain == preset,
                    onClick = { strain = preset },
                    label = { Text(preset) }
                )
            }
        }
        OutlinedTextField(
            value = strain,
            onValueChange = { strain = it },
            label = { Text(stringResource(R.string.poultry_strain_label)) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        Row(horizontalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs)) {
            OutlinedTextField(
                value = initialCountText,
                onValueChange = { initialCountText = filterIntInput(it) },
                label = { Text(stringResource(R.string.poultry_initial_count_label)) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
            OutlinedTextField(
                value = chickCostText,
                onValueChange = { chickCostText = filterDecimalInput(it) },
                label = { Text(stringResource(R.string.poultry_chick_cost_label)) },
                suffix = { Text(cfg.displayCurrency.symbol) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

private data class DailyDefaults(val existingToday: BatchDaily?, val feedText: String, val tempText: String)

private fun resolveDailyDefaults(batchDailies: List<BatchDaily>, today: LocalDate, cfg: FormatConfig): DailyDefaults {
    val existingToday = batchDailies.firstOrNull { it.date == today }
    val yesterdayFeed = batchDailies.firstOrNull { it.date != today }?.feedKg
    val defaultFeed = existingToday?.feedKg ?: yesterdayFeed
    val feedText = defaultFeed?.let { AppFormatter.formatNumber(it, 1, cfg, southAsianGrouping = false) }.orEmpty()
    val tempText = existingToday?.tempC?.let {
        AppFormatter.formatNumber(it, 1, cfg, southAsianGrouping = false, trimTrailingZeros = true)
    }.orEmpty()
    return DailyDefaults(existingToday, feedText, tempText)
}

private fun isDailyDirty(
    feedText: String,
    tempText: String,
    mortality: Int,
    culls: Int,
    defaults: DailyDefaults
): Boolean = feedText != defaults.feedText || tempText != defaults.tempText ||
    mortality != (defaults.existingToday?.mortalityCount ?: 0) ||
    culls != (defaults.existingToday?.cullCount ?: 0)

@Composable
fun FastDailyLogBottomSheet(
    batches: List<Batch>,
    existingDailies: List<BatchDaily>,
    feedInventory: List<InventoryBalance>,
    preselectedBatchId: String?,
    onDismiss: () -> Unit,
    onSave: (BatchDaily, String?) -> Unit
) {
    val cfg = FarmTheme.formatConfig
    val today = LocalDate.now()
    var selectedBatchId by remember(preselectedBatchId, batches) {
        mutableStateOf(preselectedBatchId ?: batches.firstOrNull()?.id)
    }
    val batchDailies = remember(selectedBatchId, existingDailies) {
        existingDailies.filter { it.batchId == selectedBatchId }.sortedByDescending { it.date }
    }
    val defaults = remember(selectedBatchId, cfg, batchDailies) {
        resolveDailyDefaults(batchDailies, today, cfg)
    }
    var feedText by remember(defaults.feedText) { mutableStateOf(defaults.feedText) }
    var mortality by remember(selectedBatchId) { mutableIntStateOf(defaults.existingToday?.mortalityCount ?: 0) }
    var culls by remember(selectedBatchId) { mutableIntStateOf(defaults.existingToday?.cullCount ?: 0) }
    var tempText by remember(defaults.tempText) { mutableStateOf(defaults.tempText) }
    var selectedFeedItemId by remember { mutableStateOf<String?>(null) }

    val feedKg = AppFormatter.parseNumber(feedText)?.coerceAtLeast(0.0)
    FarmSheet(
        title = stringResource(R.string.poultry_daily_log_add),
        detent = FarmSheetDetent.EXPANDED,
        isDirty = isDailyDirty(feedText, tempText, mortality, culls, defaults),
        primaryLabel = stringResource(R.string.qa_save),
        primaryEnabled = selectedBatchId != null && feedKg != null,
        onPrimaryClick = {
            val bId = selectedBatchId ?: return@FarmSheet
            val daily = BatchDaily(
                batchId = bId,
                date = today,
                feedKg = feedKg ?: 0.0,
                mortalityCount = mortality,
                cullCount = culls,
                tempC = AppFormatter.parseNumber(tempText)
            )
            onSave(daily, selectedFeedItemId)
            onDismiss()
        },
        secondaryLabel = stringResource(R.string.action_cancel),
        onSecondaryClick = onDismiss,
        onDismissRequest = onDismiss
    ) {
        FastDailyLogBody(
            batches = batches,
            preselectedBatchId = preselectedBatchId,
            selectedBatchId = selectedBatchId,
            onSelectBatch = { selectedBatchId = it },
            hasExistingToday = defaults.existingToday != null,
            feedInventory = feedInventory,
            selectedFeedItemId = selectedFeedItemId,
            onToggleFeedItem = { id -> selectedFeedItemId = if (selectedFeedItemId == id) null else id },
            feedText = feedText,
            onFeedTextChange = { feedText = filterDecimalInput(it) },
            mortality = mortality,
            onMortalityChange = { mortality = it },
            culls = culls,
            onCullsChange = { culls = it },
            tempText = tempText,
            onTempTextChange = { tempText = filterDecimalInput(it) }
        )
    }
}

@Composable
private fun FastDailyLogBody(
    batches: List<Batch>,
    preselectedBatchId: String?,
    selectedBatchId: String?,
    onSelectBatch: (String) -> Unit,
    hasExistingToday: Boolean,
    feedInventory: List<InventoryBalance>,
    selectedFeedItemId: String?,
    onToggleFeedItem: (String) -> Unit,
    feedText: String,
    onFeedTextChange: (String) -> Unit,
    mortality: Int,
    onMortalityChange: (Int) -> Unit,
    culls: Int,
    onCullsChange: (Int) -> Unit,
    tempText: String,
    onTempTextChange: (String) -> Unit
) {
    if (preselectedBatchId == null && batches.isNotEmpty()) {
        BatchSelectorRow(batches = batches, selectedId = selectedBatchId, onSelect = onSelectBatch)
    }
    if (hasExistingToday) {
        Text(
            text = stringResource(R.string.poultry_daily_duplicate_note),
            style = FarmTheme.typography.caption,
            color = FarmTheme.colors.warn
        )
    }
    FeedInventoryChips(
        feedInventory = feedInventory,
        selectedFeedItemId = selectedFeedItemId,
        onSelectFeedItem = onToggleFeedItem
    )
    OutlinedTextField(
        value = feedText,
        onValueChange = onFeedTextChange,
        label = { Text(stringResource(R.string.poultry_daily_feed_kg)) },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        singleLine = true,
        modifier = Modifier.fillMaxWidth()
    )
    val selectedBalance = feedInventory.firstOrNull { it.item.id == selectedFeedItemId }
    EstimatedStockCostText(
        selectedBalance = selectedBalance,
        qty = AppFormatter.parseNumber(feedText)
    )
    StepperRow(
        label = stringResource(R.string.poultry_daily_mortality),
        value = mortality,
        onValueChange = onMortalityChange
    )
    StepperRow(
        label = stringResource(R.string.poultry_daily_culls),
        value = culls,
        onValueChange = onCullsChange
    )
    OutlinedTextField(
        value = tempText,
        onValueChange = onTempTextChange,
        label = { Text(stringResource(R.string.poultry_daily_temp_c)) },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        singleLine = true,
        modifier = Modifier.fillMaxWidth()
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FeedInventoryChips(
    feedInventory: List<InventoryBalance>,
    selectedFeedItemId: String?,
    onSelectFeedItem: (String) -> Unit
) {
    if (feedInventory.isEmpty()) return
    val cfg = FarmTheme.formatConfig
    FlowRow(horizontalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs)) {
        feedInventory.forEach { bal ->
            val qtyStr = AppFormatter.formatNumber(bal.onHandQty, 0, cfg)
            val labelText = if (bal.avgUnitCostMinor > 0L) {
                "${bal.item.name} ($qtyStr ${bal.item.unit})"
            } else {
                bal.item.name
            }
            FilterChip(
                selected = selectedFeedItemId == bal.item.id,
                onClick = { onSelectFeedItem(bal.item.id) },
                label = { Text(labelText) }
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SampleWeighBottomSheet(
    batches: List<Batch>,
    preselectedBatchId: String?,
    onDismiss: () -> Unit,
    onSave: (String, Int, Double, List<Double>) -> Unit
) {
    val cfg = FarmTheme.formatConfig
    val initialCount = remember(cfg) { AppFormatter.formatNumber(25, 0, cfg) }
    var selectedBatchId by remember(preselectedBatchId, batches) {
        mutableStateOf(preselectedBatchId ?: batches.firstOrNull()?.id)
    }
    var bulkMode by remember { mutableStateOf(true) }
    var countText by remember(initialCount) { mutableStateOf(initialCount) }
    var totalKgText by remember { mutableStateOf("") }
    var individualText by remember { mutableStateOf("") }

    val cnt = AppFormatter.parseLong(countText)?.toInt() ?: 0
    val kg = AppFormatter.parseNumber(totalKgText) ?: 0.0
    val parsedIndividual = remember(individualText) {
        individualText.split(",", " ", "\n")
            .mapNotNull { AppFormatter.parseNumber(it.trim())?.takeIf { g -> g > 0.0 } }
    }
    val canSave = selectedBatchId != null && if (bulkMode) cnt > 0 && kg > 0.0 else parsedIndividual.isNotEmpty()

    FarmSheet(
        title = stringResource(R.string.poultry_sample_weigh_add),
        detent = FarmSheetDetent.HALF,
        isDirty = totalKgText.isNotBlank() || individualText.isNotBlank(),
        primaryLabel = stringResource(R.string.qa_save),
        primaryEnabled = canSave,
        onPrimaryClick = {
            val bId = selectedBatchId ?: return@FarmSheet
            if (bulkMode) {
                onSave(bId, cnt, kg, emptyList())
            } else {
                onSave(bId, parsedIndividual.size, parsedIndividual.sum() / 1000.0, parsedIndividual)
            }
            onDismiss()
        },
        secondaryLabel = stringResource(R.string.action_cancel),
        onSecondaryClick = onDismiss,
        onDismissRequest = onDismiss
    ) {
        if (preselectedBatchId == null && batches.isNotEmpty()) {
            BatchSelectorRow(batches = batches, selectedId = selectedBatchId) { selectedBatchId = it }
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs)) {
            FilterChip(
                selected = bulkMode,
                onClick = { bulkMode = true },
                label = { Text(stringResource(R.string.poultry_weigh_mode_bulk)) }
            )
            FilterChip(
                selected = !bulkMode,
                onClick = { bulkMode = false },
                label = { Text(stringResource(R.string.poultry_weigh_mode_individual)) }
            )
        }
        if (bulkMode) {
            BulkSampleFields(
                countText = countText,
                onCountChange = { countText = filterIntInput(it) },
                totalKgText = totalKgText,
                onTotalKgChange = { totalKgText = filterDecimalInput(it) },
                count = cnt,
                totalKg = kg,
                cfg = cfg
            )
        } else {
            IndividualSampleFields(
                individualText = individualText,
                onTextChange = { individualText = it },
                parsedIndividual = parsedIndividual,
                cfg = cfg
            )
        }
    }
}

@Composable
private fun BulkSampleFields(
    countText: String,
    onCountChange: (String) -> Unit,
    totalKgText: String,
    onTotalKgChange: (String) -> Unit,
    count: Int,
    totalKg: Double,
    cfg: FormatConfig
) {
    Row(horizontalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs)) {
        OutlinedTextField(
            value = countText,
            onValueChange = onCountChange,
            label = { Text(stringResource(R.string.poultry_sample_count)) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true,
            modifier = Modifier.weight(1f)
        )
        OutlinedTextField(
            value = totalKgText,
            onValueChange = onTotalKgChange,
            label = { Text(stringResource(R.string.poultry_sample_total_kg)) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            singleLine = true,
            modifier = Modifier.weight(1f)
        )
    }
    PoultryFormulas.sampleAvgWeightG(totalKg, count)?.let { avgG ->
        Text(
            text = "${stringResource(R.string.poultry_avg_weight_g)}: ${
                AppFormatter.formatWeight(avgG / 1000.0, WeightUnit.G, cfg)
            }",
            style = FarmTheme.typography.numericBody,
            color = FarmTheme.colors.gain
        )
    }
}

@Composable
private fun IndividualSampleFields(
    individualText: String,
    onTextChange: (String) -> Unit,
    parsedIndividual: List<Double>,
    cfg: FormatConfig
) {
    OutlinedTextField(
        value = individualText,
        onValueChange = onTextChange,
        label = { Text(stringResource(R.string.poultry_individual_weights_hint)) },
        modifier = Modifier.fillMaxWidth()
    )
    PoultryFormulas.analyzeIndividualWeightsG(parsedIndividual)?.let { stats ->
        val avgLabel = stringResource(R.string.poultry_avg_weight_g)
        val avgStr = AppFormatter.formatWeight(stats.avgWeightG / 1000.0, WeightUnit.G, cfg)
        val unifStr = stats.uniformityPct?.let {
            " · ${stringResource(R.string.poultry_unif_short, AppFormatter.formatPercent(it, 0, cfg))}"
        }.orEmpty()
        Text(
            text = "$avgLabel $avgStr$unifStr",
            style = FarmTheme.typography.numericBody,
            color = FarmTheme.colors.gain
        )
    }
}

@Composable
fun LogEggsBottomSheet(batches: List<Batch>, onDismiss: () -> Unit, onSave: (EggRecord) -> Unit) {
    val cfg = FarmTheme.formatConfig
    val zeroText = remember(cfg) { AppFormatter.formatNumber(0, 0, cfg) }
    var selectedBatchId by remember(batches) { mutableStateOf(batches.firstOrNull()?.id) }
    var goodText by remember { mutableStateOf("") }
    var crackedText by remember(zeroText) { mutableStateOf(zeroText) }
    var brokenText by remember(zeroText) { mutableStateOf(zeroText) }
    var traysText by remember { mutableStateOf("") }
    var saleText by remember { mutableStateOf("") }
    val good = AppFormatter.parseLong(goodText)?.toInt() ?: 0

    FarmSheet(
        title = stringResource(R.string.poultry_eggs_log_add),
        detent = FarmSheetDetent.HALF,
        isDirty = goodText.isNotBlank() || saleText.isNotBlank() || traysText.isNotBlank(),
        primaryLabel = stringResource(R.string.qa_save),
        primaryEnabled = selectedBatchId != null && good > 0,
        onPrimaryClick = {
            val bId = selectedBatchId ?: return@FarmSheet
            val parsedSale = AppFormatter.parseMoneyToPoisha(saleText, cfg)
            onSave(
                EggRecord(
                    batchId = bId,
                    date = LocalDate.now(),
                    goodCount = good,
                    crackedCount = AppFormatter.parseLong(crackedText)?.toInt() ?: 0,
                    brokenCount = AppFormatter.parseLong(brokenText)?.toInt() ?: 0,
                    traysSold = AppFormatter.parseLong(traysText)?.toInt(),
                    saleAmountMinor = parsedSale?.first?.poisha,
                    enteredCurrency = parsedSale?.second?.enteredCurrency,
                    enteredAmountMinor = parsedSale?.second?.enteredAmountMinor,
                    fxRateUsed = parsedSale?.second?.fxRateUsed
                )
            )
            onDismiss()
        },
        secondaryLabel = stringResource(R.string.action_cancel),
        onSecondaryClick = onDismiss,
        onDismissRequest = onDismiss
    ) {
        if (batches.isNotEmpty()) {
            BatchSelectorRow(batches = batches, selectedId = selectedBatchId) { selectedBatchId = it }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs)) {
            OutlinedTextField(
                value = goodText,
                onValueChange = { goodText = filterIntInput(it) },
                label = { Text(stringResource(R.string.poultry_eggs_good)) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
            OutlinedTextField(
                value = crackedText,
                onValueChange = { crackedText = filterIntInput(it) },
                label = { Text(stringResource(R.string.poultry_eggs_cracked)) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
            OutlinedTextField(
                value = brokenText,
                onValueChange = { brokenText = filterIntInput(it) },
                label = { Text(stringResource(R.string.poultry_eggs_broken)) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs)) {
            OutlinedTextField(
                value = traysText,
                onValueChange = { traysText = filterIntInput(it) },
                label = { Text(stringResource(R.string.poultry_eggs_trays_sold)) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
            OutlinedTextField(
                value = saleText,
                onValueChange = { saleText = filterDecimalInput(it) },
                label = { Text(stringResource(R.string.poultry_eggs_sale_amount)) },
                suffix = { Text(cfg.displayCurrency.symbol) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AddBatchHealthBottomSheet(batches: List<Batch>, onDismiss: () -> Unit, onSave: (BatchHealthEvent) -> Unit) {
    val cfg = FarmTheme.formatConfig
    var selectedBatchId by remember(batches) { mutableStateOf(batches.firstOrNull()?.id) }
    var type by remember { mutableStateOf(BatchHealthEventType.VACCINE) }
    var name by remember { mutableStateOf("") }
    var withdrawalDaysText by remember { mutableStateOf("") }
    var costText by remember { mutableStateOf("") }

    FarmSheet(
        title = stringResource(R.string.poultry_health_add),
        detent = FarmSheetDetent.HALF,
        isDirty = name.isNotBlank() || costText.isNotBlank() || withdrawalDaysText.isNotBlank(),
        primaryLabel = stringResource(R.string.qa_save),
        primaryEnabled = selectedBatchId != null && name.isNotBlank(),
        onPrimaryClick = {
            val bId = selectedBatchId ?: return@FarmSheet
            val parsedCost = AppFormatter.parseMoneyToPoisha(costText, cfg)
            onSave(
                BatchHealthEvent(
                    batchId = bId,
                    date = LocalDate.now(),
                    type = type,
                    name = name.trim(),
                    withdrawalDays = AppFormatter.parseLong(withdrawalDaysText)?.toInt(),
                    costMinor = parsedCost?.first?.poisha,
                    done = true,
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
        if (batches.isNotEmpty()) {
            BatchSelectorRow(batches = batches, selectedId = selectedBatchId) { selectedBatchId = it }
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs)) {
            BatchHealthEventType.entries.forEach { ev ->
                FilterChip(
                    selected = type == ev,
                    onClick = { type = ev },
                    label = { Text(stringResource(ev.labelRes())) }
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
                value = withdrawalDaysText,
                onValueChange = { withdrawalDaysText = filterIntInput(it) },
                label = { Text(stringResource(R.string.cow_health_meat_wd_days)) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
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
        Text(
            text = stringResource(R.string.poultry_health_disclaimer),
            style = FarmTheme.typography.caption,
            color = FarmTheme.colors.inkMuted
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun BatchSelectorRow(batches: List<Batch>, selectedId: String?, onSelect: (String) -> Unit) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs)) {
        batches.forEach { b ->
            FilterChip(selected = b.id == selectedId, onClick = { onSelect(b.id) }, label = { Text(b.batchCode) })
        }
    }
}

@Composable
fun PoultryWeightVsStandardChart(
    weighings: List<BatchWeighing>,
    curves: List<StandardCurve>,
    modifier: Modifier = Modifier
) {
    if (weighings.isEmpty() && curves.isEmpty()) return
    val cfg = FarmTheme.formatConfig
    val accent = FarmTheme.projectAccent(ProjectModuleType.POULTRY).accent
    val stdColor = FarmTheme.colors.inkMuted
    val gridColor = FarmTheme.colors.line
    val maxDay = maxOf(
        weighings.maxOfOrNull { it.ageDays } ?: 42,
        curves.maxOfOrNull { it.dayOrWeek } ?: 42
    ).coerceAtLeast(7)
    val maxWeight = maxOf(
        weighings.maxOfOrNull { it.avgWeightG } ?: 0.0,
        curves.maxOfOrNull { it.targetWeightG } ?: 500.0
    ).coerceAtLeast(200.0) * 1.08

    Row(modifier = modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Column(
            modifier = Modifier
                .height(170.dp)
                .padding(end = 6.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                AppFormatter.formatWeight(maxWeight / 1000.0, WeightUnit.G, cfg),
                style = FarmTheme.typography.caption,
                color = FarmTheme.colors.inkMuted
            )
            Text(
                AppFormatter.formatWeight(maxWeight / 2000.0, WeightUnit.G, cfg),
                style = FarmTheme.typography.caption,
                color = FarmTheme.colors.inkMuted
            )
            Text(
                AppFormatter.formatWeight(0.0, WeightUnit.G, cfg),
                style = FarmTheme.typography.caption,
                color = FarmTheme.colors.inkMuted
            )
        }
        Canvas(
            modifier = Modifier
                .weight(1f)
                .height(170.dp)
        ) {
            drawPoultryGrowthLines(weighings, curves, maxDay, maxWeight, accent, stdColor, gridColor)
        }
    }
}

private fun DrawScope.drawPoultryGrowthLines(
    weighings: List<BatchWeighing>,
    curves: List<StandardCurve>,
    maxDay: Int,
    maxWeight: Double,
    accent: Color,
    stdColor: Color,
    gridColor: Color
) {
    val pad = 10.dp.toPx()
    val w = (size.width - pad * 2).coerceAtLeast(1f)
    val h = (size.height - pad * 2).coerceAtLeast(1f)
    fun xFor(day: Int): Float = pad + (day.toFloat() / maxDay.toFloat()) * w
    fun yFor(g: Double): Float = pad + (1f - (g / maxWeight).toFloat()) * h

    drawLine(gridColor.copy(alpha = 0.45f), Offset(pad, pad + h), Offset(size.width - pad, pad + h), 1.dp.toPx())
    if (curves.size >= 2) {
        val dash = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)
        val stdPath = Path().apply {
            moveTo(xFor(curves.first().dayOrWeek), yFor(curves.first().targetWeightG))
            curves.drop(1).forEach { lineTo(xFor(it.dayOrWeek), yFor(it.targetWeightG)) }
        }
        drawPath(stdPath, color = stdColor, style = Stroke(width = 2.dp.toPx(), pathEffect = dash))
    }
    if (weighings.isEmpty()) return
    val pts = weighings.map { Offset(xFor(it.ageDays), yFor(it.avgWeightG)) }
    if (pts.size >= 2) {
        val actualPath = Path().apply {
            moveTo(pts.first().x, pts.first().y)
            pts.drop(1).forEach { lineTo(it.x, it.y) }
        }
        drawPath(
            actualPath,
            color = accent,
            style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
    }
    pts.forEach { drawCircle(color = accent, radius = 4.5.dp.toPx(), center = it) }
}
