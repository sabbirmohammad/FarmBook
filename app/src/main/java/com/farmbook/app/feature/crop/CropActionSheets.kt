package com.farmbook.app.feature.crop

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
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
import androidx.compose.material3.Checkbox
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import com.farmbook.app.R
import com.farmbook.app.core.common.money.MoneyFormatter
import com.farmbook.app.core.common.units.AreaUnit
import com.farmbook.app.core.common.units.UnitConversions
import com.farmbook.app.core.designsystem.component.FarmBottomSheet
import com.farmbook.app.core.designsystem.component.PrimaryButton
import com.farmbook.app.core.designsystem.component.SecondaryButton
import com.farmbook.app.core.designsystem.theme.FarmTheme
import com.farmbook.app.domain.formulas.CropFormulas
import com.farmbook.app.domain.model.CropActivity
import com.farmbook.app.domain.model.CropActivityType
import com.farmbook.app.domain.model.CropCycle
import com.farmbook.app.domain.model.CropCycleStatus
import com.farmbook.app.domain.model.CropHarvest
import com.farmbook.app.domain.model.CropStage
import com.farmbook.app.domain.model.Plot
import com.farmbook.app.domain.model.PlotOwnership
import com.farmbook.app.domain.model.Rainfall
import com.farmbook.app.domain.model.Scouting
import com.farmbook.app.domain.model.ScoutingKind
import com.farmbook.app.domain.model.SoilTest
import java.time.LocalDate
import java.time.format.DateTimeFormatter

@Composable
fun PlotChipRow(plots: List<Plot>, selectedPlotId: String?, onSelect: (String) -> Unit) {
    Row(
        modifier = Modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs)
    ) {
        plots.forEach { plot ->
            FilterChip(
                selected = plot.id == selectedPlotId,
                onClick = { onSelect(plot.id) },
                label = { Text(plot.name) }
            )
        }
    }
}

@Composable
fun CropCycleChipRow(cycles: List<CropCycle>, plots: List<Plot>, selectedCycleId: String?, onSelect: (String) -> Unit) {
    val plotNames = remember(plots) { plots.associateBy { it.id } }
    Row(
        modifier = Modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs)
    ) {
        cycles.forEach { c ->
            val pName = plotNames[c.plotId]?.name
            val label = if (pName != null) "$pName · ${c.crop}" else c.crop
            FilterChip(
                selected = c.id == selectedCycleId,
                onClick = { onSelect(c.id) },
                label = { Text(label) }
            )
        }
    }
}

@Composable
fun AddPlotBottomSheet(
    projectId: String,
    defaultAreaUnit: AreaUnit,
    currencyCode: String,
    onDismiss: () -> Unit,
    onSave: (Plot) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var areaText by remember { mutableStateOf("50") }
    var areaUnit by remember { mutableStateOf(defaultAreaUnit) }
    var soilType by remember { mutableStateOf("") }
    var irrigationSource by remember { mutableStateOf("") }
    var ownership by remember { mutableStateOf(PlotOwnership.OWN) }
    var leaseCostText by remember { mutableStateOf("") }

    FarmBottomSheet(title = stringResource(R.string.crop_add_plot), onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs)
        ) {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text(stringResource(R.string.crop_plot_name_label)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = areaText,
                onValueChange = { areaText = it },
                label = { Text("${stringResource(R.string.crop_area_label)} (${areaUnit.symbol})") },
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
                value = soilType,
                onValueChange = { soilType = it },
                label = { Text(stringResource(R.string.crop_soil_type_label)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = irrigationSource,
                onValueChange = { irrigationSource = it },
                label = { Text(stringResource(R.string.crop_irrigation_source_label)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Row(horizontalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs)) {
                FilterChip(
                    selected = ownership == PlotOwnership.OWN,
                    onClick = { ownership = PlotOwnership.OWN },
                    label = { Text(stringResource(R.string.crop_own_label)) }
                )
                FilterChip(
                    selected = ownership == PlotOwnership.LEASED,
                    onClick = { ownership = PlotOwnership.LEASED },
                    label = { Text(stringResource(R.string.crop_leased_label)) }
                )
            }
            if (ownership == PlotOwnership.LEASED) {
                OutlinedTextField(
                    value = leaseCostText,
                    onValueChange = { leaseCostText = it },
                    label = { Text(stringResource(R.string.crop_lease_cost_label)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
            val areaVal = areaText.toDoubleOrNull()
            PrimaryButton(
                text = stringResource(R.string.crop_add_plot),
                enabled = name.isNotBlank() && areaVal != null && areaVal > 0.0,
                onClick = {
                    val sqm = UnitConversions.areaToSqm(areaVal ?: 0.0, areaUnit)
                    onSave(
                        Plot(
                            projectId = projectId,
                            name = name.trim(),
                            areaSqm = sqm,
                            areaDisplayUnit = areaUnit,
                            soilType = soilType.trim().ifBlank { null },
                            irrigationSource = irrigationSource.trim().ifBlank { null },
                            ownership = ownership,
                            leaseCostMinor = if (ownership == PlotOwnership.LEASED) {
                                MoneyFormatter.fromMajorString(leaseCostText, currencyCode)
                            } else {
                                null
                            }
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
fun NewCropCycleBottomSheet(
    plots: List<Plot>,
    preselectedPlotId: String?,
    currencyCode: String,
    onDismiss: () -> Unit,
    onSave: (CropCycle) -> Unit
) {
    var selectedPlotId by remember(preselectedPlotId, plots) {
        mutableStateOf(preselectedPlotId ?: plots.firstOrNull()?.id)
    }
    var crop by remember { mutableStateOf("") }
    var variety by remember { mutableStateOf("") }
    var season by remember { mutableStateOf("Season ${LocalDate.now().year}") }
    var seedQtyText by remember { mutableStateOf("") }
    var seedCostText by remember { mutableStateOf("") }

    FarmBottomSheet(title = stringResource(R.string.crop_new_cycle), onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs)
        ) {
            if (preselectedPlotId == null && plots.isNotEmpty()) {
                PlotChipRow(plots = plots, selectedPlotId = selectedPlotId) { selectedPlotId = it }
            }
            OutlinedTextField(
                value = crop,
                onValueChange = { crop = it },
                label = { Text(stringResource(R.string.crop_name_label)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = variety,
                onValueChange = { variety = it },
                label = { Text(stringResource(R.string.crop_variety_label)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = season,
                onValueChange = { season = it },
                label = { Text(stringResource(R.string.crop_season_label)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Row(horizontalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs)) {
                OutlinedTextField(
                    value = seedQtyText,
                    onValueChange = { seedQtyText = it },
                    label = { Text(stringResource(R.string.crop_seed_qty_label)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = seedCostText,
                    onValueChange = { seedCostText = it },
                    label = { Text(stringResource(R.string.crop_seed_cost_label)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }
            PrimaryButton(
                text = stringResource(R.string.crop_new_cycle),
                enabled = selectedPlotId != null && crop.isNotBlank() && season.isNotBlank(),
                onClick = {
                    val pId = selectedPlotId ?: return@PrimaryButton
                    onSave(
                        CropCycle(
                            plotId = pId,
                            crop = crop.trim(),
                            variety = variety.trim().ifBlank { null },
                            season = season.trim(),
                            sowDate = LocalDate.now(),
                            seedQtyKg = seedQtyText.toDoubleOrNull(),
                            seedCostMinor = MoneyFormatter.fromMajorString(seedCostText, currencyCode),
                            stage = CropStage.GERMINATION,
                            status = CropCycleStatus.GROWING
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
fun AddCropActivityBottomSheet(
    cycles: List<CropCycle>,
    plots: List<Plot>,
    preselectedCycleId: String?,
    currencyCode: String,
    onDismiss: () -> Unit,
    onSave: (CropActivity) -> Unit
) {
    var cycleId by remember(preselectedCycleId, cycles) {
        mutableStateOf(preselectedCycleId ?: cycles.firstOrNull()?.id)
    }
    var type by remember { mutableStateOf(CropActivityType.IRRIGATION) }
    var product by remember { mutableStateOf("") }
    var qtyText by remember { mutableStateOf("") }
    var unit by remember { mutableStateOf("kg") }
    var nText by remember { mutableStateOf("") }
    var pText by remember { mutableStateOf("") }
    var kText by remember { mutableStateOf("") }
    var phiText by remember { mutableStateOf("") }
    var hoursText by remember { mutableStateOf("") }
    var costText by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }

    FarmBottomSheet(title = stringResource(R.string.crop_log_activity), onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs)
        ) {
            if (preselectedCycleId == null && cycles.isNotEmpty()) {
                CropCycleChipRow(cycles, plots, cycleId) { cycleId = it }
            }
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs)
            ) {
                CropActivityType.entries.forEach { t ->
                    FilterChip(
                        selected = type == t,
                        onClick = { type = t },
                        label = { Text(stringResource(cropActivityLabelRes(t))) }
                    )
                }
            }
            OutlinedTextField(
                value = product,
                onValueChange = { product = it },
                label = { Text(stringResource(R.string.crop_activity_product_label)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Row(horizontalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs)) {
                OutlinedTextField(
                    value = qtyText,
                    onValueChange = { qtyText = it },
                    label = { Text(stringResource(R.string.crop_activity_qty_label)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = unit,
                    onValueChange = { unit = it },
                    label = { Text(stringResource(R.string.crop_activity_unit_label)) },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }
            if (type == CropActivityType.FERTILIZER) {
                FertilizerNpkFields(
                    nText = nText,
                    pText = pText,
                    kText = kText,
                    qtyText = qtyText,
                    onNChange = { nText = it },
                    onPChange = { pText = it },
                    onKChange = { kText = it }
                )
            }
            if (type == CropActivityType.PESTICIDE || type == CropActivityType.HERBICIDE) {
                PhiDaysInput(phiText = phiText, onPhiChange = { phiText = it.filter(Char::isDigit) })
            }
            Row(horizontalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs)) {
                OutlinedTextField(
                    value = hoursText,
                    onValueChange = { hoursText = it },
                    label = { Text(stringResource(R.string.crop_activity_hours_label)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = costText,
                    onValueChange = { costText = it },
                    label = { Text(stringResource(R.string.crop_activity_cost_label)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }
            OutlinedTextField(
                value = note,
                onValueChange = { note = it },
                label = { Text(stringResource(R.string.crop_activity_note_label)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            PrimaryButton(
                text = stringResource(R.string.qa_save),
                enabled = cycleId != null,
                onClick = {
                    val cId = cycleId ?: return@PrimaryButton
                    onSave(
                        CropActivity(
                            cycleId = cId,
                            date = LocalDate.now(),
                            type = type,
                            product = product.trim().ifBlank { null },
                            qty = qtyText.toDoubleOrNull(),
                            unit = unit.trim().ifBlank { null },
                            nPct = if (type == CropActivityType.FERTILIZER) nText.toDoubleOrNull() else null,
                            pPct = if (type == CropActivityType.FERTILIZER) pText.toDoubleOrNull() else null,
                            kPct = if (type == CropActivityType.FERTILIZER) kText.toDoubleOrNull() else null,
                            hours = hoursText.toDoubleOrNull(),
                            costMinor = MoneyFormatter.fromMajorString(costText, currencyCode),
                            phiDays = phiText.toIntOrNull(),
                            note = note.trim().ifBlank { null }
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
private fun FertilizerNpkFields(
    nText: String,
    pText: String,
    kText: String,
    qtyText: String,
    onNChange: (String) -> Unit,
    onPChange: (String) -> Unit,
    onKChange: (String) -> Unit
) {
    Row(horizontalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs)) {
        OutlinedTextField(
            value = nText,
            onValueChange = onNChange,
            label = { Text(stringResource(R.string.crop_n_pct_label)) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            singleLine = true,
            modifier = Modifier.weight(1f)
        )
        OutlinedTextField(
            value = pText,
            onValueChange = onPChange,
            label = { Text(stringResource(R.string.crop_p_pct_label)) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            singleLine = true,
            modifier = Modifier.weight(1f)
        )
        OutlinedTextField(
            value = kText,
            onValueChange = onKChange,
            label = { Text(stringResource(R.string.crop_k_pct_label)) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            singleLine = true,
            modifier = Modifier.weight(1f)
        )
    }
    val qty = qtyText.toDoubleOrNull() ?: 0.0
    if (qty > 0.0) {
        val nKg = qty * (nText.toDoubleOrNull() ?: 0.0) / 100.0
        val pKg = qty * (pText.toDoubleOrNull() ?: 0.0) / 100.0
        val kKg = qty * (kText.toDoubleOrNull() ?: 0.0) / 100.0
        Text(
            text = stringResource(R.string.crop_npk_preview_fmt, nKg, pKg, kKg),
            style = FarmTheme.typography.numericLabel,
            color = FarmTheme.colors.brand
        )
    }
}

@Composable
private fun PhiDaysInput(phiText: String, onPhiChange: (String) -> Unit) {
    OutlinedTextField(
        value = phiText,
        onValueChange = onPhiChange,
        label = { Text(stringResource(R.string.crop_phi_days_label)) },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        singleLine = true,
        modifier = Modifier.fillMaxWidth()
    )
    val phi = phiText.toIntOrNull()
    if (phi != null && phi > 0) {
        val safeDate = LocalDate.now().plusDays(phi.toLong()).format(DateTimeFormatter.ofPattern("d MMM yyyy"))
        Text(
            text = stringResource(R.string.crop_phi_preview_fmt, phi, safeDate),
            style = FarmTheme.typography.label,
            color = FarmTheme.colors.loss
        )
    }
}

@Composable
fun AddScoutingBottomSheet(
    cycles: List<CropCycle>,
    plots: List<Plot>,
    preselectedCycleId: String?,
    onDismiss: () -> Unit,
    onSave: (Scouting) -> Unit
) {
    var cycleId by remember(preselectedCycleId, cycles) {
        mutableStateOf(preselectedCycleId ?: cycles.firstOrNull()?.id)
    }
    var kind by remember { mutableStateOf(ScoutingKind.PEST) }
    var severity by remember { mutableIntStateOf(2) }
    var note by remember { mutableStateOf("") }
    var photoUri by remember { mutableStateOf<String?>(null) }
    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        photoUri = uri?.toString()
    }

    FarmBottomSheet(title = stringResource(R.string.crop_log_scouting), onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs)
        ) {
            if (preselectedCycleId == null && cycles.isNotEmpty()) {
                CropCycleChipRow(cycles, plots, cycleId) { cycleId = it }
            }
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs)
            ) {
                ScoutingKind.entries.forEach { k ->
                    FilterChip(
                        selected = kind == k,
                        onClick = { kind = k },
                        label = { Text(stringResource(scoutingKindLabelRes(k))) }
                    )
                }
            }
            Text(stringResource(R.string.crop_scouting_severity_label), style = FarmTheme.typography.label)
            Row(horizontalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs)) {
                for (level in 1..5) {
                    FilterChip(
                        selected = severity == level,
                        onClick = { severity = level },
                        label = { Text("$level") }
                    )
                }
            }
            OutlinedTextField(
                value = note,
                onValueChange = { note = it },
                label = { Text(stringResource(R.string.crop_scouting_note_label)) },
                singleLine = false,
                modifier = Modifier.fillMaxWidth()
            )
            SecondaryButton(
                text = if (photoUri == null) {
                    stringResource(R.string.crop_scouting_photo_attach)
                } else {
                    stringResource(R.string.crop_scouting_photo_attached)
                },
                onClick = { photoPicker.launch("image/*") },
                modifier = Modifier.fillMaxWidth()
            )
            PrimaryButton(
                text = stringResource(R.string.qa_save),
                enabled = cycleId != null,
                onClick = {
                    val cId = cycleId ?: return@PrimaryButton
                    onSave(
                        Scouting(
                            cycleId = cId,
                            date = LocalDate.now(),
                            kind = kind,
                            severity1to5 = severity,
                            photoUri = photoUri,
                            note = note.trim().ifBlank { null }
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
fun AddRainfallBottomSheet(projectId: String, plots: List<Plot>, onDismiss: () -> Unit, onSave: (Rainfall) -> Unit) {
    var selectedPlotId by remember { mutableStateOf<String?>(null) }
    var mmText by remember { mutableStateOf("") }

    FarmBottomSheet(title = stringResource(R.string.crop_log_rainfall), onDismissRequest = onDismiss) {
        Column(verticalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs)) {
            if (plots.isNotEmpty()) {
                PlotChipRow(plots, selectedPlotId) {
                    selectedPlotId = if (selectedPlotId == it) null else it
                }
            }
            OutlinedTextField(
                value = mmText,
                onValueChange = { mmText = it },
                label = { Text(stringResource(R.string.crop_rainfall_mm_label)) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            val mm = mmText.toDoubleOrNull()
            PrimaryButton(
                text = stringResource(R.string.qa_save),
                enabled = mm != null && mm >= 0.0,
                onClick = {
                    onSave(
                        Rainfall(
                            projectId = projectId,
                            plotId = selectedPlotId,
                            date = LocalDate.now(),
                            mm = mm ?: 0.0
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
fun AddSoilTestBottomSheet(
    plots: List<Plot>,
    preselectedPlotId: String?,
    onDismiss: () -> Unit,
    onSave: (SoilTest) -> Unit
) {
    var plotId by remember(preselectedPlotId, plots) {
        mutableStateOf(preselectedPlotId ?: plots.firstOrNull()?.id)
    }
    var phText by remember { mutableStateOf("6.5") }
    var nText by remember { mutableStateOf("") }
    var pText by remember { mutableStateOf("") }
    var kText by remember { mutableStateOf("") }
    var ocText by remember { mutableStateOf("") }
    var ecText by remember { mutableStateOf("") }
    var lab by remember { mutableStateOf("") }

    FarmBottomSheet(title = stringResource(R.string.crop_add_soil_test), onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs)
        ) {
            if (preselectedPlotId == null && plots.isNotEmpty()) {
                PlotChipRow(plots, plotId) { plotId = it }
            }
            OutlinedTextField(
                value = phText,
                onValueChange = { phText = it },
                label = { Text(stringResource(R.string.crop_soil_ph_label)) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Row(horizontalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs)) {
                OutlinedTextField(
                    value = nText,
                    onValueChange = { nText = it },
                    label = { Text(stringResource(R.string.crop_soil_n_label)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = pText,
                    onValueChange = { pText = it },
                    label = { Text(stringResource(R.string.crop_soil_p_label)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = kText,
                    onValueChange = { kText = it },
                    label = { Text(stringResource(R.string.crop_soil_k_label)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs)) {
                OutlinedTextField(
                    value = ocText,
                    onValueChange = { ocText = it },
                    label = { Text(stringResource(R.string.crop_soil_oc_label)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = ecText,
                    onValueChange = { ecText = it },
                    label = { Text(stringResource(R.string.crop_soil_ec_label)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }
            OutlinedTextField(
                value = lab,
                onValueChange = { lab = it },
                label = { Text(stringResource(R.string.crop_soil_lab_label)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            val phVal = phText.toDoubleOrNull()
            PrimaryButton(
                text = stringResource(R.string.qa_save),
                enabled = plotId != null && phVal != null && phVal > 0.0,
                onClick = {
                    val pId = plotId ?: return@PrimaryButton
                    onSave(
                        SoilTest(
                            plotId = pId,
                            date = LocalDate.now(),
                            ph = phVal ?: 6.5,
                            nKgHa = nText.toDoubleOrNull(),
                            pKgHa = pText.toDoubleOrNull(),
                            kKgHa = kText.toDoubleOrNull(),
                            organicCarbonPct = ocText.toDoubleOrNull(),
                            ecDsM = ecText.toDoubleOrNull(),
                            lab = lab.trim().ifBlank { null }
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
fun AddCropHarvestBottomSheet(
    cycles: List<CropCycle>,
    plots: List<Plot>,
    preselectedCycleId: String?,
    currencyCode: String,
    onDismiss: () -> Unit,
    onSave: (CropHarvest, Boolean) -> Unit
) {
    var cycleId by remember(preselectedCycleId, cycles) {
        mutableStateOf(preselectedCycleId ?: cycles.firstOrNull()?.id)
    }
    var qtyText by remember { mutableStateOf("") }
    var moistureText by remember { mutableStateOf("") }
    var soldQtyText by remember { mutableStateOf("") }
    var priceText by remember { mutableStateOf("") }
    var grade by remember { mutableStateOf("") }
    var storage by remember { mutableStateOf("") }
    var buyer by remember { mutableStateOf("") }
    var lossText by remember { mutableStateOf("") }
    var markHarvested by remember { mutableStateOf(true) }

    FarmBottomSheet(title = stringResource(R.string.crop_record_harvest), onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs)
        ) {
            if (preselectedCycleId == null && cycles.isNotEmpty()) {
                CropCycleChipRow(cycles, plots, cycleId) { cycleId = it }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs)) {
                OutlinedTextField(
                    value = qtyText,
                    onValueChange = { qtyText = it },
                    label = { Text(stringResource(R.string.crop_harvest_qty_label)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = moistureText,
                    onValueChange = { moistureText = it },
                    label = { Text(stringResource(R.string.crop_harvest_moisture_label)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs)) {
                OutlinedTextField(
                    value = soldQtyText,
                    onValueChange = { soldQtyText = it },
                    label = { Text(stringResource(R.string.crop_harvest_sold_qty_label)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = priceText,
                    onValueChange = { priceText = it },
                    label = { Text(stringResource(R.string.crop_harvest_price_kg_label)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }
            HarvestOptionalFields(
                grade = grade,
                storage = storage,
                buyer = buyer,
                lossText = lossText,
                onGrade = { grade = it },
                onStorage = { storage = it },
                onBuyer = { buyer = it },
                onLoss = { lossText = it }
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                Checkbox(checked = markHarvested, onCheckedChange = { markHarvested = it })
                Text(stringResource(R.string.crop_harvest_complete_cycle), style = FarmTheme.typography.label)
            }
            val qtyKg = qtyText.toDoubleOrNull()
            val soldKg = soldQtyText.toDoubleOrNull() ?: qtyKg
            val priceMinor = MoneyFormatter.fromMajorString(priceText, currencyCode)
            val totalRevenue = CropFormulas.harvestRevenueMinor(soldKg, priceMinor)
            if (totalRevenue > 0L) {
                Text(
                    text = "${stringResource(R.string.today_income_label)}: " +
                        MoneyFormatter.format(totalRevenue, currencyCode),
                    style = FarmTheme.typography.numericLabel,
                    color = FarmTheme.colors.gain
                )
            }
            PrimaryButton(
                text = stringResource(R.string.qa_save),
                enabled = cycleId != null && qtyKg != null && qtyKg > 0.0,
                onClick = {
                    val cId = cycleId ?: return@PrimaryButton
                    onSave(
                        CropHarvest(
                            cycleId = cId,
                            date = LocalDate.now(),
                            qtyKg = qtyKg ?: 0.0,
                            moisturePct = moistureText.toDoubleOrNull(),
                            grade = grade.trim().ifBlank { null },
                            storageLocation = storage.trim().ifBlank { null },
                            soldQtyKg = soldKg,
                            pricePerKgMinor = priceMinor,
                            totalRevenueMinor = totalRevenue,
                            buyer = buyer.trim().ifBlank { null },
                            lossQtyKg = lossText.toDoubleOrNull()
                        ),
                        markHarvested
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
private fun HarvestOptionalFields(
    grade: String,
    storage: String,
    buyer: String,
    lossText: String,
    onGrade: (String) -> Unit,
    onStorage: (String) -> Unit,
    onBuyer: (String) -> Unit,
    onLoss: (String) -> Unit
) {
    Row(horizontalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs)) {
        OutlinedTextField(
            value = grade,
            onValueChange = onGrade,
            label = { Text(stringResource(R.string.crop_harvest_grade_label)) },
            singleLine = true,
            modifier = Modifier.weight(1f)
        )
        OutlinedTextField(
            value = storage,
            onValueChange = onStorage,
            label = { Text(stringResource(R.string.crop_harvest_storage_label)) },
            singleLine = true,
            modifier = Modifier.weight(1f)
        )
    }
    Row(horizontalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs)) {
        OutlinedTextField(
            value = buyer,
            onValueChange = onBuyer,
            label = { Text(stringResource(R.string.crop_harvest_buyer_label)) },
            singleLine = true,
            modifier = Modifier.weight(1f)
        )
        OutlinedTextField(
            value = lossText,
            onValueChange = onLoss,
            label = { Text(stringResource(R.string.crop_harvest_loss_qty_label)) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            singleLine = true,
            modifier = Modifier.weight(1f)
        )
    }
}
