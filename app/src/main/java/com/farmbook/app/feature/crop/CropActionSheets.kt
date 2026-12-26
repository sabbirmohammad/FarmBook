package com.farmbook.app.feature.crop

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.runtime.mutableIntStateOf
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
import com.farmbook.app.core.common.units.AreaUnit
import com.farmbook.app.core.common.units.UnitConversions
import com.farmbook.app.core.designsystem.component.FarmSheet
import com.farmbook.app.core.designsystem.component.FarmSheetDetent
import com.farmbook.app.core.designsystem.component.SecondaryButton
import com.farmbook.app.core.designsystem.theme.FarmTheme
import com.farmbook.app.domain.formulas.CropFormulas
import com.farmbook.app.domain.model.CropActivity
import com.farmbook.app.domain.model.CropActivityType
import com.farmbook.app.domain.model.CropCycle
import com.farmbook.app.domain.model.CropCycleStatus
import com.farmbook.app.domain.model.CropHarvest
import com.farmbook.app.domain.model.CropStage
import com.farmbook.app.domain.model.InventoryBalance
import com.farmbook.app.domain.model.InventoryCategory
import com.farmbook.app.domain.model.Plot
import com.farmbook.app.domain.model.PlotOwnership
import com.farmbook.app.domain.model.Rainfall
import com.farmbook.app.domain.model.Scouting
import com.farmbook.app.domain.model.ScoutingKind
import com.farmbook.app.domain.model.SoilTest
import com.farmbook.app.feature.common.CROP_SEASON_PRESETS
import com.farmbook.app.feature.common.EstimatedStockCostText
import com.farmbook.app.feature.common.StockSourceChipRow
import com.farmbook.app.feature.common.labelRes
import java.time.LocalDate

private val PHI_ACTIVITY_TYPES = setOf(
    CropActivityType.PESTICIDE,
    CropActivityType.FUNGICIDE,
    CropActivityType.HERBICIDE
)

private val STOCK_ACTIVITY_TYPES = setOf(
    CropActivityType.SOWING,
    CropActivityType.FERTILIZER,
    CropActivityType.PESTICIDE,
    CropActivityType.FUNGICIDE,
    CropActivityType.HERBICIDE,
    CropActivityType.OTHER
)

private fun filterCropStockForType(type: CropActivityType, stock: List<InventoryBalance>): List<InventoryBalance> =
    when (type) {
        CropActivityType.FERTILIZER ->
            stock.filter {
                it.item.category == InventoryCategory.FERTILIZER ||
                    it.item.category == InventoryCategory.OTHER
            }

        CropActivityType.PESTICIDE,
        CropActivityType.FUNGICIDE,
        CropActivityType.HERBICIDE ->
            stock.filter {
                it.item.category == InventoryCategory.PESTICIDE ||
                    it.item.category == InventoryCategory.OTHER
            }

        CropActivityType.SOWING ->
            stock.filter {
                it.item.category == InventoryCategory.SEED ||
                    it.item.category == InventoryCategory.OTHER
            }

        else -> emptyList()
    }

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PlotChipRow(plots: List<Plot>, selectedPlotId: String?, onSelect: (String) -> Unit) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs),
        verticalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs)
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CropCycleChipRow(cycles: List<CropCycle>, plots: List<Plot>, selectedCycleId: String?, onSelect: (String) -> Unit) {
    val plotNames = remember(plots) { plots.associateBy { it.id } }
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs),
        verticalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs)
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AddPlotBottomSheet(projectId: String, defaultAreaUnit: AreaUnit, onDismiss: () -> Unit, onSave: (Plot) -> Unit) {
    val cfg = FarmTheme.formatConfig
    val initArea = remember(cfg) { AppFormatter.formatNumber(50, 0, cfg, southAsianGrouping = false) }
    var name by remember { mutableStateOf("") }
    var areaText by remember(initArea) { mutableStateOf(initArea) }
    var areaUnit by remember { mutableStateOf(defaultAreaUnit) }
    var soilType by remember { mutableStateOf("") }
    var irrigationSource by remember { mutableStateOf("") }
    var ownership by remember { mutableStateOf(PlotOwnership.OWN) }
    var leaseCostText by remember { mutableStateOf("") }

    val areaVal = AppFormatter.parseNumber(areaText)?.takeIf { it > 0.0 }
    val isDirty = name.isNotBlank() || areaText != initArea || leaseCostText.isNotBlank()

    FarmSheet(
        title = stringResource(R.string.crop_add_plot),
        detent = FarmSheetDetent.EXPANDED,
        isDirty = isDirty,
        primaryLabel = stringResource(R.string.crop_add_plot),
        primaryEnabled = name.isNotBlank() && areaVal != null,
        onPrimaryClick = {
            val validArea = areaVal ?: return@FarmSheet
            val sqm = UnitConversions.areaToSqm(validArea, areaUnit, cfg.bighaDecimals)
            val leaseParsed = if (ownership == PlotOwnership.LEASED) {
                AppFormatter.parseMoneyToPoisha(leaseCostText, cfg)
            } else {
                null
            }
            onSave(
                Plot(
                    projectId = projectId,
                    name = name.trim(),
                    areaSqm = sqm,
                    areaDisplayUnit = areaUnit,
                    soilType = soilType.trim().ifBlank { null },
                    irrigationSource = irrigationSource.trim().ifBlank { null },
                    ownership = ownership,
                    leaseCostMinor = leaseParsed?.first?.poisha,
                    enteredCurrency = leaseParsed?.second?.enteredCurrency,
                    enteredAmountMinor = leaseParsed?.second?.enteredAmountMinor,
                    fxRateUsed = leaseParsed?.second?.fxRateUsed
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
            label = { Text(stringResource(R.string.crop_plot_name_label)) },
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
                        stringResource(R.string.crop_area_label),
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
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs),
            verticalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs)
        ) {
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
                onValueChange = { leaseCostText = filterDecimalInput(it) },
                label = { Text(stringResource(R.string.crop_lease_cost_label)) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun NewCropCycleBottomSheet(
    plots: List<Plot>,
    preselectedPlotId: String?,
    onDismiss: () -> Unit,
    onSave: (CropCycle, String?) -> Unit,
    seedInventory: List<InventoryBalance> = emptyList()
) {
    val cfg = FarmTheme.formatConfig
    val defaultYear = remember(cfg) {
        AppFormatter.formatNumber(LocalDate.now().year, 0, cfg, southAsianGrouping = false)
    }
    val defaultSeason = stringResource(R.string.crop_default_season_fmt, defaultYear)
    var selectedPlotId by remember(preselectedPlotId, plots) {
        mutableStateOf(preselectedPlotId ?: plots.firstOrNull()?.id)
    }
    var selectedSeedItemId by remember { mutableStateOf<String?>(null) }
    var crop by remember { mutableStateOf("") }
    var variety by remember { mutableStateOf("") }
    var season by remember(defaultSeason) { mutableStateOf(defaultSeason) }
    var seedQtyText by remember { mutableStateOf("") }
    var seedCostText by remember { mutableStateOf("") }

    val matchingSeeds = remember(seedInventory) {
        seedInventory.filter {
            it.item.category == InventoryCategory.SEED || it.item.category == InventoryCategory.OTHER
        }
    }
    val selectedSeedBalance = matchingSeeds.firstOrNull { it.item.id == selectedSeedItemId }
    val seedQtyVal = AppFormatter.parseNumber(seedQtyText)

    FarmSheet(
        title = stringResource(R.string.crop_new_cycle),
        detent = FarmSheetDetent.EXPANDED,
        isDirty = crop.isNotBlank() || seedQtyText.isNotBlank() || seedCostText.isNotBlank(),
        primaryLabel = stringResource(R.string.crop_new_cycle),
        primaryEnabled = selectedPlotId != null && crop.isNotBlank() && season.isNotBlank(),
        onPrimaryClick = {
            val pId = selectedPlotId ?: return@FarmSheet
            val seedCostParsed = AppFormatter.parseMoneyToPoisha(seedCostText, cfg)
            onSave(
                CropCycle(
                    plotId = pId,
                    crop = crop.trim(),
                    variety = variety.trim().ifBlank { null },
                    season = season.trim(),
                    sowDate = LocalDate.now(),
                    seedQtyKg = seedQtyVal,
                    seedCostMinor = seedCostParsed?.first?.poisha,
                    stage = CropStage.GERMINATION,
                    status = CropCycleStatus.GROWING,
                    enteredCurrency = seedCostParsed?.second?.enteredCurrency,
                    enteredAmountMinor = seedCostParsed?.second?.enteredAmountMinor,
                    fxRateUsed = seedCostParsed?.second?.fxRateUsed
                ),
                selectedSeedItemId
            )
            onDismiss()
        },
        secondaryLabel = stringResource(R.string.action_cancel),
        onSecondaryClick = onDismiss,
        onDismissRequest = onDismiss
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
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs),
            verticalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs)
        ) {
            CROP_SEASON_PRESETS.forEach { (_, resId) ->
                val label = stringResource(resId)
                FilterChip(
                    selected = season.equals(label, ignoreCase = true),
                    onClick = { season = label },
                    label = { Text(label) }
                )
            }
        }
        OutlinedTextField(
            value = season,
            onValueChange = { season = it },
            label = { Text(stringResource(R.string.crop_season_label)) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        CropSeedInputsRow(
            seedQtyText = seedQtyText,
            seedCostText = seedCostText,
            matchingSeeds = matchingSeeds,
            selectedSeedItemId = selectedSeedItemId,
            selectedSeedBalance = selectedSeedBalance,
            seedQtyVal = seedQtyVal,
            onSeedQtyChange = { seedQtyText = it },
            onSeedCostChange = { seedCostText = it },
            onToggleSeedItem = { bal ->
                selectedSeedItemId = if (selectedSeedItemId == bal.item.id) null else bal.item.id
            }
        )
    }
}

@Composable
private fun CropSeedInputsRow(
    seedQtyText: String,
    seedCostText: String,
    matchingSeeds: List<InventoryBalance>,
    selectedSeedItemId: String?,
    selectedSeedBalance: InventoryBalance?,
    seedQtyVal: Double?,
    onSeedQtyChange: (String) -> Unit,
    onSeedCostChange: (String) -> Unit,
    onToggleSeedItem: (InventoryBalance) -> Unit
) {
    Row(horizontalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs)) {
        OutlinedTextField(
            value = seedQtyText,
            onValueChange = { onSeedQtyChange(filterDecimalInput(it)) },
            label = { Text(stringResource(R.string.crop_seed_qty_label)) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            singleLine = true,
            modifier = Modifier.weight(1f)
        )
        if (selectedSeedItemId == null) {
            OutlinedTextField(
                value = seedCostText,
                onValueChange = { onSeedCostChange(filterDecimalInput(it)) },
                label = { Text(stringResource(R.string.crop_seed_cost_label)) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
        }
    }
    StockSourceChipRow(
        stockItems = matchingSeeds,
        selectedItemId = selectedSeedItemId,
        onToggleItem = onToggleSeedItem
    )
    EstimatedStockCostText(selectedBalance = selectedSeedBalance, qty = seedQtyVal)
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AddCropActivityBottomSheet(
    cycles: List<CropCycle>,
    plots: List<Plot>,
    preselectedCycleId: String?,
    onDismiss: () -> Unit,
    onSave: (CropActivity, String?) -> Unit,
    stockInventory: List<InventoryBalance> = emptyList()
) {
    val cfg = FarmTheme.formatConfig
    val defaultUnit = stringResource(R.string.unit_weight_kg)
    var cycleId by remember(preselectedCycleId, cycles) {
        mutableStateOf(preselectedCycleId ?: cycles.firstOrNull()?.id)
    }
    var type by remember { mutableStateOf(CropActivityType.IRRIGATION) }
    var selectedStockItemId by remember { mutableStateOf<String?>(null) }
    var product by remember { mutableStateOf("") }
    var qtyText by remember { mutableStateOf("") }
    var unit by remember(defaultUnit) { mutableStateOf(defaultUnit) }
    var nText by remember { mutableStateOf("") }
    var pText by remember { mutableStateOf("") }
    var kText by remember { mutableStateOf("") }
    var phiText by remember { mutableStateOf("") }
    var hoursText by remember { mutableStateOf("") }
    var costText by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }

    val matchingStock = remember(type, stockInventory) {
        if (type in STOCK_ACTIVITY_TYPES) filterCropStockForType(type, stockInventory) else emptyList()
    }
    val selectedStockBalance = matchingStock.firstOrNull { it.item.id == selectedStockItemId }
    val parsedQty = AppFormatter.parseNumber(qtyText)

    FarmSheet(
        title = stringResource(R.string.crop_log_activity),
        detent = FarmSheetDetent.EXPANDED,
        isDirty = product.isNotBlank() || qtyText.isNotBlank() || costText.isNotBlank(),
        primaryLabel = stringResource(R.string.qa_save),
        primaryEnabled = cycleId != null,
        onPrimaryClick = {
            val cId = cycleId ?: return@FarmSheet
            val costParsed = AppFormatter.parseMoneyToPoisha(costText, cfg)
            onSave(
                CropActivity(
                    cycleId = cId,
                    date = LocalDate.now(),
                    type = type,
                    product = product.trim().ifBlank { null },
                    qty = parsedQty,
                    unit = unit.trim().ifBlank { null },
                    nPct = if (type == CropActivityType.FERTILIZER) AppFormatter.parseNumber(nText) else null,
                    pPct = if (type == CropActivityType.FERTILIZER) AppFormatter.parseNumber(pText) else null,
                    kPct = if (type == CropActivityType.FERTILIZER) AppFormatter.parseNumber(kText) else null,
                    hours = AppFormatter.parseNumber(hoursText),
                    costMinor = costParsed?.first?.poisha,
                    phiDays = AppFormatter.parseLong(phiText)?.toInt(),
                    note = note.trim().ifBlank { null },
                    enteredCurrency = costParsed?.second?.enteredCurrency,
                    enteredAmountMinor = costParsed?.second?.enteredAmountMinor,
                    fxRateUsed = costParsed?.second?.fxRateUsed
                ),
                selectedStockItemId
            )
            onDismiss()
        },
        secondaryLabel = stringResource(R.string.action_cancel),
        onSecondaryClick = onDismiss,
        onDismissRequest = onDismiss
    ) {
        if (preselectedCycleId == null && cycles.isNotEmpty()) {
            CropCycleChipRow(cycles, plots, cycleId) { cycleId = it }
        }
        CropActivityTypeRow(
            selectedType = type,
            onSelectType = {
                type = it
                selectedStockItemId = null
            }
        )
        StockSourceChipRow(
            stockItems = matchingStock,
            selectedItemId = selectedStockItemId,
            onToggleItem = { bal ->
                if (selectedStockItemId == bal.item.id) {
                    selectedStockItemId = null
                } else {
                    selectedStockItemId = bal.item.id
                    product = bal.item.name
                    unit = bal.item.unit
                }
            }
        )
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
                onValueChange = { qtyText = filterDecimalInput(it) },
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
                onNChange = { nText = filterDecimalInput(it) },
                onPChange = { pText = filterDecimalInput(it) },
                onKChange = { kText = filterDecimalInput(it) },
                cfg = cfg
            )
        }
        if (type in PHI_ACTIVITY_TYPES) {
            PhiDaysInput(phiText = phiText, onPhiChange = { phiText = filterIntInput(it) }, cfg = cfg)
        }
        CropActivityHoursCostRow(
            hoursText = hoursText,
            costText = costText,
            selectedStockBalance = selectedStockBalance,
            parsedQty = parsedQty,
            onHoursChange = { hoursText = it },
            onCostChange = { costText = it }
        )
        OutlinedTextField(
            value = note,
            onValueChange = { note = it },
            label = { Text(stringResource(R.string.crop_activity_note_label)) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CropActivityTypeRow(selectedType: CropActivityType, onSelectType: (CropActivityType) -> Unit) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs),
        verticalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs)
    ) {
        CropActivityType.entries.forEach { t ->
            FilterChip(
                selected = selectedType == t,
                onClick = { onSelectType(t) },
                label = { Text(stringResource(t.labelRes())) }
            )
        }
    }
}

@Composable
private fun CropActivityHoursCostRow(
    hoursText: String,
    costText: String,
    selectedStockBalance: InventoryBalance?,
    parsedQty: Double?,
    onHoursChange: (String) -> Unit,
    onCostChange: (String) -> Unit
) {
    Row(horizontalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs)) {
        OutlinedTextField(
            value = hoursText,
            onValueChange = { onHoursChange(filterDecimalInput(it)) },
            label = { Text(stringResource(R.string.crop_activity_hours_label)) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            singleLine = true,
            modifier = Modifier.weight(1f)
        )
        if (selectedStockBalance == null) {
            OutlinedTextField(
                value = costText,
                onValueChange = { onCostChange(filterDecimalInput(it)) },
                label = { Text(stringResource(R.string.crop_activity_cost_label)) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
        }
    }
    EstimatedStockCostText(selectedBalance = selectedStockBalance, qty = parsedQty)
}

@Composable
private fun FertilizerNpkFields(
    nText: String,
    pText: String,
    kText: String,
    qtyText: String,
    onNChange: (String) -> Unit,
    onPChange: (String) -> Unit,
    onKChange: (String) -> Unit,
    cfg: FormatConfig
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
    val qty = AppFormatter.parseNumber(qtyText) ?: 0.0
    if (qty > 0.0) {
        val nKg = qty * (AppFormatter.parseNumber(nText) ?: 0.0) / 100.0
        val pKg = qty * (AppFormatter.parseNumber(pText) ?: 0.0) / 100.0
        val kKg = qty * (AppFormatter.parseNumber(kText) ?: 0.0) / 100.0
        Text(
            text = stringResource(
                R.string.crop_npk_preview_fmt,
                AppFormatter.formatNumber(nKg, decimals = 1, config = cfg, southAsianGrouping = false),
                AppFormatter.formatNumber(pKg, decimals = 1, config = cfg, southAsianGrouping = false),
                AppFormatter.formatNumber(kKg, decimals = 1, config = cfg, southAsianGrouping = false)
            ),
            style = FarmTheme.typography.numericLabel,
            color = FarmTheme.colors.brand
        )
    }
}

@Composable
private fun PhiDaysInput(phiText: String, onPhiChange: (String) -> Unit, cfg: FormatConfig) {
    OutlinedTextField(
        value = phiText,
        onValueChange = onPhiChange,
        label = { Text(stringResource(R.string.crop_phi_days_label)) },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        singleLine = true,
        modifier = Modifier.fillMaxWidth()
    )
    val phi = AppFormatter.parseLong(phiText)?.toInt()
    if (phi != null && phi > 0) {
        val safeDateStr = AppFormatter.formatDate(LocalDate.now().plusDays(phi.toLong()), cfg)
        val phiStr = AppFormatter.formatNumber(phi, decimals = 0, config = cfg)
        Text(
            text = stringResource(R.string.crop_phi_preview_fmt, phiStr, safeDateStr),
            style = FarmTheme.typography.label,
            color = FarmTheme.colors.loss
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AddScoutingBottomSheet(
    cycles: List<CropCycle>,
    plots: List<Plot>,
    preselectedCycleId: String?,
    onDismiss: () -> Unit,
    onSave: (Scouting) -> Unit
) {
    val cfg = FarmTheme.formatConfig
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

    FarmSheet(
        title = stringResource(R.string.crop_log_scouting),
        detent = FarmSheetDetent.EXPANDED,
        isDirty = note.isNotBlank() || photoUri != null,
        primaryLabel = stringResource(R.string.qa_save),
        primaryEnabled = cycleId != null,
        onPrimaryClick = {
            val cId = cycleId ?: return@FarmSheet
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
        secondaryLabel = stringResource(R.string.action_cancel),
        onSecondaryClick = onDismiss,
        onDismissRequest = onDismiss
    ) {
        if (preselectedCycleId == null && cycles.isNotEmpty()) {
            CropCycleChipRow(cycles, plots, cycleId) { cycleId = it }
        }
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs),
            verticalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs)
        ) {
            ScoutingKind.entries.forEach { k ->
                FilterChip(
                    selected = kind == k,
                    onClick = { kind = k },
                    label = { Text(stringResource(k.labelRes())) }
                )
            }
        }
        Text(stringResource(R.string.crop_scouting_severity_label), style = FarmTheme.typography.label)
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs),
            verticalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs)
        ) {
            for (level in 1..5) {
                FilterChip(
                    selected = severity == level,
                    onClick = { severity = level },
                    label = { Text(AppFormatter.formatNumber(level, decimals = 0, config = cfg)) }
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
    }
}

@Composable
fun AddRainfallBottomSheet(projectId: String, plots: List<Plot>, onDismiss: () -> Unit, onSave: (Rainfall) -> Unit) {
    var selectedPlotId by remember { mutableStateOf<String?>(null) }
    var mmText by remember { mutableStateOf("") }
    val mm = AppFormatter.parseNumber(mmText)

    FarmSheet(
        title = stringResource(R.string.crop_log_rainfall),
        detent = FarmSheetDetent.HALF,
        isDirty = mmText.isNotBlank(),
        primaryLabel = stringResource(R.string.qa_save),
        primaryEnabled = mm != null && mm >= 0.0,
        onPrimaryClick = {
            onSave(Rainfall(projectId = projectId, plotId = selectedPlotId, date = LocalDate.now(), mm = mm ?: 0.0))
            onDismiss()
        },
        secondaryLabel = stringResource(R.string.action_cancel),
        onSecondaryClick = onDismiss,
        onDismissRequest = onDismiss
    ) {
        if (plots.isNotEmpty()) {
            PlotChipRow(plots, selectedPlotId) {
                selectedPlotId = if (selectedPlotId == it) null else it
            }
        }
        OutlinedTextField(
            value = mmText,
            onValueChange = { mmText = filterDecimalInput(it) },
            label = { Text(stringResource(R.string.crop_rainfall_mm_label)) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
fun AddSoilTestBottomSheet(
    plots: List<Plot>,
    preselectedPlotId: String?,
    onDismiss: () -> Unit,
    onSave: (SoilTest) -> Unit
) {
    val cfg = FarmTheme.formatConfig
    val initPh = remember(cfg) { AppFormatter.formatNumber(6.5, 1, cfg, southAsianGrouping = false) }
    var plotId by remember(preselectedPlotId, plots) {
        mutableStateOf(preselectedPlotId ?: plots.firstOrNull()?.id)
    }
    var phText by remember(initPh) { mutableStateOf(initPh) }
    var nText by remember { mutableStateOf("") }
    var pText by remember { mutableStateOf("") }
    var kText by remember { mutableStateOf("") }
    var ocText by remember { mutableStateOf("") }
    var ecText by remember { mutableStateOf("") }
    var lab by remember { mutableStateOf("") }

    val phVal = AppFormatter.parseNumber(phText)
    val isDirty = phText != initPh || nText.isNotBlank() || pText.isNotBlank() || kText.isNotBlank()

    FarmSheet(
        title = stringResource(R.string.crop_add_soil_test),
        detent = FarmSheetDetent.EXPANDED,
        isDirty = isDirty,
        primaryLabel = stringResource(R.string.qa_save),
        primaryEnabled = plotId != null && phVal != null && phVal > 0.0,
        onPrimaryClick = {
            val pId = plotId ?: return@FarmSheet
            onSave(
                SoilTest(
                    plotId = pId,
                    date = LocalDate.now(),
                    ph = phVal ?: 6.5,
                    nKgHa = AppFormatter.parseNumber(nText),
                    pKgHa = AppFormatter.parseNumber(pText),
                    kKgHa = AppFormatter.parseNumber(kText),
                    organicCarbonPct = AppFormatter.parseNumber(ocText),
                    ecDsM = AppFormatter.parseNumber(ecText),
                    lab = lab.trim().ifBlank { null }
                )
            )
            onDismiss()
        },
        secondaryLabel = stringResource(R.string.action_cancel),
        onSecondaryClick = onDismiss,
        onDismissRequest = onDismiss
    ) {
        if (preselectedPlotId == null && plots.isNotEmpty()) {
            PlotChipRow(plots, plotId) { plotId = it }
        }
        OutlinedTextField(
            value = phText,
            onValueChange = { phText = filterDecimalInput(it) },
            label = { Text(stringResource(R.string.crop_soil_ph_label)) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        Row(horizontalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs)) {
            OutlinedTextField(
                value = nText,
                onValueChange = { nText = filterDecimalInput(it) },
                label = { Text(stringResource(R.string.crop_soil_n_label)) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
            OutlinedTextField(
                value = pText,
                onValueChange = { pText = filterDecimalInput(it) },
                label = { Text(stringResource(R.string.crop_soil_p_label)) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
            OutlinedTextField(
                value = kText,
                onValueChange = { kText = filterDecimalInput(it) },
                label = { Text(stringResource(R.string.crop_soil_k_label)) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs)) {
            OutlinedTextField(
                value = ocText,
                onValueChange = { ocText = filterDecimalInput(it) },
                label = { Text(stringResource(R.string.crop_soil_oc_label)) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
            OutlinedTextField(
                value = ecText,
                onValueChange = { ecText = filterDecimalInput(it) },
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
    }
}

@Composable
fun AddCropHarvestBottomSheet(
    cycles: List<CropCycle>,
    plots: List<Plot>,
    preselectedCycleId: String?,
    onDismiss: () -> Unit,
    onSave: (CropHarvest, Boolean) -> Unit
) {
    val cfg = FarmTheme.formatConfig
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

    val qtyKg = AppFormatter.parseNumber(qtyText)
    val soldKg = AppFormatter.parseNumber(soldQtyText) ?: qtyKg
    val priceParsed = AppFormatter.parseMoneyToPoisha(priceText, cfg)
    val priceMinor = priceParsed?.first?.poisha
    val totalRevenue = CropFormulas.harvestRevenueMinor(soldKg, priceMinor)

    FarmSheet(
        title = stringResource(R.string.crop_record_harvest),
        detent = FarmSheetDetent.EXPANDED,
        isDirty = qtyText.isNotBlank() || soldQtyText.isNotBlank() || priceText.isNotBlank(),
        primaryLabel = stringResource(R.string.qa_save),
        primaryEnabled = cycleId != null && qtyKg != null && qtyKg > 0.0,
        onPrimaryClick = {
            val cId = cycleId ?: return@FarmSheet
            val totalEnteredMinor = if (soldKg != null && priceParsed != null) {
                (soldKg * priceParsed.second.enteredAmountMinor).toLong()
            } else {
                null
            }
            onSave(
                CropHarvest(
                    cycleId = cId,
                    date = LocalDate.now(),
                    qtyKg = qtyKg ?: 0.0,
                    moisturePct = AppFormatter.parseNumber(moistureText),
                    grade = grade.trim().ifBlank { null },
                    storageLocation = storage.trim().ifBlank { null },
                    soldQtyKg = soldKg,
                    pricePerKgMinor = priceMinor,
                    totalRevenueMinor = totalRevenue,
                    buyer = buyer.trim().ifBlank { null },
                    lossQtyKg = AppFormatter.parseNumber(lossText),
                    enteredCurrency = priceParsed?.second?.enteredCurrency,
                    enteredAmountMinor = totalEnteredMinor,
                    fxRateUsed = priceParsed?.second?.fxRateUsed
                ),
                markHarvested
            )
            onDismiss()
        },
        secondaryLabel = stringResource(R.string.action_cancel),
        onSecondaryClick = onDismiss,
        onDismissRequest = onDismiss
    ) {
        if (preselectedCycleId == null && cycles.isNotEmpty()) {
            CropCycleChipRow(cycles, plots, cycleId) { cycleId = it }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs)) {
            OutlinedTextField(
                value = qtyText,
                onValueChange = { qtyText = filterDecimalInput(it) },
                label = { Text(stringResource(R.string.crop_harvest_qty_label)) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
            OutlinedTextField(
                value = moistureText,
                onValueChange = { moistureText = filterDecimalInput(it) },
                label = { Text(stringResource(R.string.crop_harvest_moisture_label)) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs)) {
            OutlinedTextField(
                value = soldQtyText,
                onValueChange = { soldQtyText = filterDecimalInput(it) },
                label = { Text(stringResource(R.string.crop_harvest_sold_qty_label)) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
            OutlinedTextField(
                value = priceText,
                onValueChange = { priceText = filterDecimalInput(it) },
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
            onLoss = { lossText = filterDecimalInput(it) }
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            Checkbox(checked = markHarvested, onCheckedChange = { markHarvested = it })
            Text(stringResource(R.string.crop_harvest_complete_cycle), style = FarmTheme.typography.label)
        }
        if (totalRevenue > 0L) {
            Text(
                text = "${stringResource(R.string.today_income_label)}: ${AppFormatter.formatMoney(totalRevenue, cfg)}",
                style = FarmTheme.typography.numericLabel,
                color = FarmTheme.colors.gain
            )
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
