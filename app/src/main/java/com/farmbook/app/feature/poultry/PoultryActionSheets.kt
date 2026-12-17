package com.farmbook.app.feature.poultry

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.farmbook.app.R
import com.farmbook.app.core.common.money.MoneyFormatter
import com.farmbook.app.core.designsystem.component.FarmBottomSheet
import com.farmbook.app.core.designsystem.component.PrimaryButton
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
import java.time.LocalDate
import java.util.Locale

internal fun batchTypeLabelRes(type: PoultryBatchType): Int = when (type) {
    PoultryBatchType.BROILER -> R.string.poultry_type_broiler
    PoultryBatchType.LAYER -> R.string.poultry_type_layer
    PoultryBatchType.DUCK -> R.string.poultry_type_duck
}

private val strainPresets = mapOf(
    PoultryBatchType.BROILER to listOf("Cobb 500", "Ross 308"),
    PoultryBatchType.LAYER to listOf("ISA Brown", "Lohmann"),
    PoultryBatchType.DUCK to listOf("Khaki Campbell", "Pekin")
)

@Composable
fun StartBatchBottomSheet(projectId: String, currencyCode: String, onDismiss: () -> Unit, onSave: (Batch) -> Unit) {
    var code by remember { mutableStateOf("B-${LocalDate.now().dayOfMonth}") }
    var type by remember { mutableStateOf(PoultryBatchType.BROILER) }
    var strain by remember { mutableStateOf("Cobb 500") }
    var initialCountText by remember { mutableStateOf("1000") }
    var chickCostText by remember { mutableStateOf("") }

    FarmBottomSheet(title = stringResource(R.string.poultry_start_batch), onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs)
        ) {
            OutlinedTextField(
                value = code,
                onValueChange = { code = it },
                label = { Text(stringResource(R.string.poultry_batch_code_label)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Row(horizontalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs)) {
                PoultryBatchType.entries.forEach { t ->
                    FilterChip(
                        selected = type == t,
                        onClick = {
                            type = t
                            strain = strainPresets[t]?.firstOrNull() ?: "Cobb 500"
                        },
                        label = { Text(stringResource(batchTypeLabelRes(t))) }
                    )
                }
            }
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs)
            ) {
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
                    onValueChange = { initialCountText = it.filter { c -> c.isDigit() } },
                    label = { Text(stringResource(R.string.poultry_initial_count_label)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = chickCostText,
                    onValueChange = { chickCostText = it },
                    label = { Text(stringResource(R.string.poultry_chick_cost_label)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }
            val count = initialCountText.toIntOrNull()?.takeIf { it > 0 }
            PrimaryButton(
                text = stringResource(R.string.poultry_start_batch),
                enabled = code.isNotBlank() && strain.isNotBlank() && count != null,
                onClick = {
                    val cost = MoneyFormatter.fromMajorString(chickCostText, currencyCode) ?: 0L
                    onSave(
                        Batch(
                            projectId = projectId,
                            batchCode = code.trim(),
                            batchType = type,
                            strain = strain.trim(),
                            placementDate = LocalDate.now(),
                            initialCount = count ?: 0,
                            chickCostMinor = cost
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
fun FastDailyLogBottomSheet(
    batches: List<Batch>,
    existingDailies: List<BatchDaily>,
    feedInventory: List<InventoryBalance>,
    preselectedBatchId: String?,
    onDismiss: () -> Unit,
    onSave: (BatchDaily, String?) -> Unit
) {
    val today = LocalDate.now()
    var selectedBatchId by remember(preselectedBatchId, batches) {
        mutableStateOf(preselectedBatchId ?: batches.firstOrNull()?.id)
    }
    val batchDailies = remember(selectedBatchId, existingDailies) {
        existingDailies.filter { it.batchId == selectedBatchId }.sortedByDescending { it.date }
    }
    val existingToday = batchDailies.firstOrNull { it.date == today }
    val yesterdayFeed = batchDailies.firstOrNull { it.date != today }?.feedKg

    FarmBottomSheet(title = stringResource(R.string.poultry_daily_log_add), onDismissRequest = onDismiss) {
        FastDailyLogForm(
            batches = batches,
            preselectedBatchId = preselectedBatchId,
            selectedBatchId = selectedBatchId,
            onSelectBatch = { selectedBatchId = it },
            existingToday = existingToday,
            yesterdayFeed = yesterdayFeed,
            feedInventory = feedInventory,
            today = today,
            onDismiss = onDismiss,
            onSave = onSave
        )
    }
}

@Composable
private fun FastDailyLogForm(
    batches: List<Batch>,
    preselectedBatchId: String?,
    selectedBatchId: String?,
    onSelectBatch: (String) -> Unit,
    existingToday: BatchDaily?,
    yesterdayFeed: Double?,
    feedInventory: List<InventoryBalance>,
    today: LocalDate,
    onDismiss: () -> Unit,
    onSave: (BatchDaily, String?) -> Unit
) {
    var feedText by remember(selectedBatchId) {
        val defaultFeed = existingToday?.feedKg ?: yesterdayFeed
        mutableStateOf(defaultFeed?.let { String.format(Locale.US, "%.1f", it) }.orEmpty())
    }
    var mortality by remember(selectedBatchId) { mutableIntStateOf(existingToday?.mortalityCount ?: 0) }
    var culls by remember(selectedBatchId) { mutableIntStateOf(existingToday?.cullCount ?: 0) }
    var tempText by remember(selectedBatchId) { mutableStateOf(existingToday?.tempC?.toString().orEmpty()) }
    var selectedFeedItemId by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs)
    ) {
        if (preselectedBatchId == null && batches.isNotEmpty()) {
            BatchSelectorRow(batches = batches, selectedId = selectedBatchId, onSelect = onSelectBatch)
        }
        if (existingToday != null) {
            Text(
                text = stringResource(R.string.poultry_daily_duplicate_note),
                style = FarmTheme.typography.caption,
                color = FarmTheme.colors.warn
            )
        }
        FeedInventoryChips(
            feedInventory = feedInventory,
            selectedFeedItemId = selectedFeedItemId,
            onSelectFeedItem = { id -> selectedFeedItemId = if (selectedFeedItemId == id) null else id }
        )
        OutlinedTextField(
            value = feedText,
            onValueChange = { feedText = it },
            label = { Text(stringResource(R.string.poultry_daily_feed_kg)) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        StepperRow(
            label = stringResource(R.string.poultry_daily_mortality),
            value = mortality,
            onValueChange = { mortality = it }
        )
        StepperRow(
            label = stringResource(R.string.poultry_daily_culls),
            value = culls,
            onValueChange = { culls = it }
        )
        OutlinedTextField(
            value = tempText,
            onValueChange = { tempText = it },
            label = { Text(stringResource(R.string.poultry_daily_temp_c)) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        val feedKg = feedText.toDoubleOrNull()?.coerceAtLeast(0.0)
        PrimaryButton(
            text = stringResource(R.string.qa_save),
            enabled = selectedBatchId != null && feedKg != null,
            onClick = {
                selectedBatchId?.let { bId ->
                    onSave(
                        BatchDaily(
                            batchId = bId,
                            date = today,
                            feedKg = feedKg ?: 0.0,
                            mortalityCount = mortality,
                            cullCount = culls,
                            tempC = tempText.toDoubleOrNull()
                        ),
                        selectedFeedItemId
                    )
                    onDismiss()
                }
            },
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(modifier = Modifier.height(FarmTheme.spacing.sm))
    }
}

@Composable
private fun FeedInventoryChips(
    feedInventory: List<InventoryBalance>,
    selectedFeedItemId: String?,
    onSelectFeedItem: (String) -> Unit
) {
    if (feedInventory.isEmpty()) return
    Row(
        modifier = Modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs)
    ) {
        feedInventory.forEach { bal ->
            FilterChip(
                selected = selectedFeedItemId == bal.item.id,
                onClick = { onSelectFeedItem(bal.item.id) },
                label = { Text(bal.item.name) }
            )
        }
    }
}

@Composable
fun SampleWeighBottomSheet(
    batches: List<Batch>,
    preselectedBatchId: String?,
    onDismiss: () -> Unit,
    onSave: (String, Int, Double, List<Double>) -> Unit
) {
    var selectedBatchId by remember(preselectedBatchId, batches) {
        mutableStateOf(preselectedBatchId ?: batches.firstOrNull()?.id)
    }
    var bulkMode by remember { mutableStateOf(true) }

    FarmBottomSheet(title = stringResource(R.string.poultry_sample_weigh_add), onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs)
        ) {
            if (preselectedBatchId == null && batches.isNotEmpty()) {
                BatchSelectorRow(batches = batches, selectedId = selectedBatchId) { selectedBatchId = it }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs)) {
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
                BulkSampleSection(
                    selectedBatchId = selectedBatchId,
                    onDismiss = onDismiss,
                    onSave = onSave
                )
            } else {
                IndividualSampleSection(
                    selectedBatchId = selectedBatchId,
                    onDismiss = onDismiss,
                    onSave = onSave
                )
            }
            Spacer(modifier = Modifier.height(FarmTheme.spacing.sm))
        }
    }
}

@Composable
private fun BulkSampleSection(
    selectedBatchId: String?,
    onDismiss: () -> Unit,
    onSave: (String, Int, Double, List<Double>) -> Unit
) {
    var countText by remember { mutableStateOf("25") }
    var totalKgText by remember { mutableStateOf("") }
    Row(horizontalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs)) {
        OutlinedTextField(
            value = countText,
            onValueChange = { countText = it.filter { c -> c.isDigit() } },
            label = { Text(stringResource(R.string.poultry_sample_count)) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true,
            modifier = Modifier.weight(1f)
        )
        OutlinedTextField(
            value = totalKgText,
            onValueChange = { totalKgText = it },
            label = { Text(stringResource(R.string.poultry_sample_total_kg)) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            singleLine = true,
            modifier = Modifier.weight(1f)
        )
    }
    val cnt = countText.toIntOrNull() ?: 0
    val kg = totalKgText.toDoubleOrNull() ?: 0.0
    PoultryFormulas.sampleAvgWeightG(kg, cnt)?.let { avgG ->
        Text(
            text = "${stringResource(R.string.poultry_avg_weight_g)}: ${String.format(Locale.US, "%.0f g", avgG)}",
            style = FarmTheme.typography.numericBody,
            color = FarmTheme.colors.gain
        )
    }
    PrimaryButton(
        text = stringResource(R.string.qa_save),
        enabled = selectedBatchId != null && cnt > 0 && kg > 0.0,
        onClick = {
            selectedBatchId?.let { onSave(it, cnt, kg, emptyList()) }
            onDismiss()
        },
        modifier = Modifier.fillMaxWidth()
    )
}

@Composable
private fun IndividualSampleSection(
    selectedBatchId: String?,
    onDismiss: () -> Unit,
    onSave: (String, Int, Double, List<Double>) -> Unit
) {
    var individualText by remember { mutableStateOf("") }
    OutlinedTextField(
        value = individualText,
        onValueChange = { individualText = it },
        label = { Text(stringResource(R.string.poultry_individual_weights_hint)) },
        modifier = Modifier.fillMaxWidth()
    )
    val parsed = remember(individualText) {
        individualText.split(",", " ", "\n")
            .mapNotNull { it.trim().toDoubleOrNull()?.takeIf { g -> g > 0.0 } }
    }
    PoultryFormulas.analyzeIndividualWeightsG(parsed)?.let { stats ->
        val avgLabel = stringResource(R.string.poultry_avg_weight_g)
        val avgStr = String.format(Locale.US, "%.0f g", stats.avgWeightG)
        val unifStr = stats.uniformityPct?.let {
            " · Unif ${String.format(Locale.US, "%.0f%%", it)}"
        }.orEmpty()
        Text(
            text = "$avgLabel $avgStr$unifStr",
            style = FarmTheme.typography.numericBody,
            color = FarmTheme.colors.gain
        )
    }
    PrimaryButton(
        text = stringResource(R.string.qa_save),
        enabled = selectedBatchId != null && parsed.isNotEmpty(),
        onClick = {
            selectedBatchId?.let { onSave(it, parsed.size, parsed.sum() / 1000.0, parsed) }
            onDismiss()
        },
        modifier = Modifier.fillMaxWidth()
    )
}

@Composable
fun LogEggsBottomSheet(batches: List<Batch>, currencyCode: String, onDismiss: () -> Unit, onSave: (EggRecord) -> Unit) {
    var selectedBatchId by remember(batches) { mutableStateOf(batches.firstOrNull()?.id) }
    var goodText by remember { mutableStateOf("") }
    var crackedText by remember { mutableStateOf("0") }
    var brokenText by remember { mutableStateOf("0") }
    var traysText by remember { mutableStateOf("") }
    var saleText by remember { mutableStateOf("") }

    FarmBottomSheet(title = stringResource(R.string.poultry_eggs_log_add), onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs)
        ) {
            if (batches.isNotEmpty()) {
                BatchSelectorRow(batches = batches, selectedId = selectedBatchId) { selectedBatchId = it }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs)) {
                OutlinedTextField(
                    value = goodText,
                    onValueChange = { goodText = it.filter { c -> c.isDigit() } },
                    label = { Text(stringResource(R.string.poultry_eggs_good)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = crackedText,
                    onValueChange = { crackedText = it.filter { c -> c.isDigit() } },
                    label = { Text(stringResource(R.string.poultry_eggs_cracked)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = brokenText,
                    onValueChange = { brokenText = it.filter { c -> c.isDigit() } },
                    label = { Text(stringResource(R.string.poultry_eggs_broken)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs)) {
                OutlinedTextField(
                    value = traysText,
                    onValueChange = { traysText = it.filter { c -> c.isDigit() } },
                    label = { Text(stringResource(R.string.poultry_eggs_trays_sold)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = saleText,
                    onValueChange = { saleText = it },
                    label = { Text(stringResource(R.string.poultry_eggs_sale_amount)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }
            val good = goodText.toIntOrNull() ?: 0
            PrimaryButton(
                text = stringResource(R.string.qa_save),
                enabled = selectedBatchId != null && good > 0,
                onClick = {
                    val bId = selectedBatchId ?: return@PrimaryButton
                    onSave(
                        EggRecord(
                            batchId = bId,
                            date = LocalDate.now(),
                            goodCount = good,
                            crackedCount = crackedText.toIntOrNull() ?: 0,
                            brokenCount = brokenText.toIntOrNull() ?: 0,
                            traysSold = traysText.toIntOrNull(),
                            saleAmountMinor = MoneyFormatter.fromMajorString(saleText, currencyCode)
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
fun AddBatchHealthBottomSheet(
    batches: List<Batch>,
    currencyCode: String,
    onDismiss: () -> Unit,
    onSave: (BatchHealthEvent) -> Unit
) {
    var selectedBatchId by remember(batches) { mutableStateOf(batches.firstOrNull()?.id) }
    var type by remember { mutableStateOf(BatchHealthEventType.VACCINE) }
    var name by remember { mutableStateOf("") }
    var withdrawalDaysText by remember { mutableStateOf("") }
    var costText by remember { mutableStateOf("") }

    FarmBottomSheet(title = stringResource(R.string.poultry_health_add), onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs)
        ) {
            if (batches.isNotEmpty()) {
                BatchSelectorRow(batches = batches, selectedId = selectedBatchId) { selectedBatchId = it }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs)) {
                BatchHealthEventType.entries.forEach { ev ->
                    FilterChip(
                        selected = type == ev,
                        onClick = { type = ev },
                        label = { Text(ev.name) }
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
                    onValueChange = { withdrawalDaysText = it.filter { c -> c.isDigit() } },
                    label = { Text(stringResource(R.string.cow_health_meat_wd_days)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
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
            Text(
                text = stringResource(R.string.poultry_health_disclaimer),
                style = FarmTheme.typography.caption,
                color = FarmTheme.colors.inkMuted
            )
            PrimaryButton(
                text = stringResource(R.string.qa_save),
                enabled = selectedBatchId != null && name.isNotBlank(),
                onClick = {
                    val bId = selectedBatchId ?: return@PrimaryButton
                    onSave(
                        BatchHealthEvent(
                            batchId = bId,
                            date = LocalDate.now(),
                            type = type,
                            name = name.trim(),
                            withdrawalDays = withdrawalDaysText.toIntOrNull(),
                            costMinor = MoneyFormatter.fromMajorString(costText, currencyCode),
                            done = true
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
private fun BatchSelectorRow(batches: List<Batch>, selectedId: String?, onSelect: (String) -> Unit) {
    Row(
        modifier = Modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs)
    ) {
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
            Text("%.0fg".format(maxWeight), style = FarmTheme.typography.caption, color = FarmTheme.colors.inkMuted)
            Text("%.0fg".format(maxWeight / 2), style = FarmTheme.typography.caption, color = FarmTheme.colors.inkMuted)
            Text("0g", style = FarmTheme.typography.caption, color = FarmTheme.colors.inkMuted)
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

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawPoultryGrowthLines(
    weighings: List<BatchWeighing>,
    curves: List<StandardCurve>,
    maxDay: Int,
    maxWeight: Double,
    accent: androidx.compose.ui.graphics.Color,
    stdColor: androidx.compose.ui.graphics.Color,
    gridColor: androidx.compose.ui.graphics.Color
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
