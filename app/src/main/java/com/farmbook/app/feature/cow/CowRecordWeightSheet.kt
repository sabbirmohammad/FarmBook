package com.farmbook.app.feature.cow

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.farmbook.app.R
import com.farmbook.app.core.common.format.AppFormatter
import com.farmbook.app.core.common.format.FormatConfig
import com.farmbook.app.core.common.format.filterDecimalInput
import com.farmbook.app.core.common.format.formatSignedWeightDelta
import com.farmbook.app.core.common.units.LengthUnit
import com.farmbook.app.core.common.units.UnitConversions
import com.farmbook.app.core.common.units.WeightUnit
import com.farmbook.app.core.designsystem.component.DeltaDirection
import com.farmbook.app.core.designsystem.component.DeltaPill
import com.farmbook.app.core.designsystem.component.FarmCard
import com.farmbook.app.core.designsystem.component.FarmDialog
import com.farmbook.app.core.designsystem.component.FarmDialogTone
import com.farmbook.app.core.designsystem.component.FarmSheet
import com.farmbook.app.core.designsystem.component.FarmSheetDetent
import com.farmbook.app.core.designsystem.component.SecondaryButton
import com.farmbook.app.core.designsystem.component.TapeDial
import com.farmbook.app.core.designsystem.component.TapeUnit
import com.farmbook.app.core.designsystem.theme.FarmTheme
import com.farmbook.app.core.designsystem.theme.ProjectModuleType
import com.farmbook.app.domain.formulas.CowFormulas
import com.farmbook.app.domain.formulas.FarmFormulas
import com.farmbook.app.domain.model.AnimalWeight
import com.farmbook.app.domain.model.WeightMethod
import java.time.LocalDate
import kotlin.math.abs

private val bcsOptions = listOf(1.5, 2.0, 2.5, 3.0, 3.5, 4.0, 4.5)

private class RecordWeightFormState(
    initialAnimalId: String?,
    initialWeightKg: Double,
    initialHgCm: Double,
    initialBlCm: Double,
    initialBcs: Double?,
    initialWeightUnit: WeightUnit,
    initialLengthUnit: LengthUnit
) {
    var selectedAnimalId by mutableStateOf(initialAnimalId)
    var method by mutableStateOf(WeightMethod.SCALE)
    var tapeStep by mutableIntStateOf(1)
    var activeWeightUnit by mutableStateOf(initialWeightUnit)
    var activeLengthUnit by mutableStateOf(initialLengthUnit)
    var scaleWeightKg by mutableDoubleStateOf(initialWeightKg)
    var heartGirthCm by mutableDoubleStateOf(initialHgCm)
    var bodyLengthCm by mutableDoubleStateOf(initialBlCm)
    var selectedBcs by mutableStateOf(initialBcs)
    var photoUri by mutableStateOf<String?>(null)
    var hasScaleAlso by mutableStateOf(false)
    var dualScaleText by mutableStateOf("")
    var pendingBigChangeSave by mutableStateOf<Pair<AnimalWeight, Double?>?>(null)
}

@Composable
private fun rememberRecordWeightFormState(
    animals: List<AnimalSummaryRow>,
    preselectedAnimalId: String?,
    weightUnit: WeightUnit,
    lengthUnit: LengthUnit
): RecordWeightFormState {
    val firstId = preselectedAnimalId ?: animals.firstOrNull()?.animal?.id
    val prev = animals.firstOrNull { it.animal.id == firstId }?.latestWeight
    return remember(preselectedAnimalId, animals) {
        RecordWeightFormState(
            initialAnimalId = firstId,
            initialWeightKg = (prev?.weightKg ?: 280.0).coerceIn(20.0, 1100.0),
            initialHgCm = (prev?.heartGirthCm ?: 155.0).coerceIn(45.0, 270.0),
            initialBlCm = (prev?.bodyLengthCm ?: 135.0).coerceIn(45.0, 240.0),
            initialBcs = prev?.bcs,
            initialWeightUnit = weightUnit,
            initialLengthUnit = lengthUnit
        )
    }
}

@Composable
fun RecordWeightBottomSheet(
    animals: List<AnimalSummaryRow>,
    preselectedAnimalId: String?,
    weightUnit: WeightUnit,
    lengthUnit: LengthUnit,
    hapticsEnabled: Boolean,
    onDismiss: () -> Unit,
    onSave: (AnimalWeight, Double?) -> Unit
) {
    val context = LocalContext.current
    val cfg = FarmTheme.formatConfig
    val form = rememberRecordWeightFormState(animals, preselectedAnimalId, weightUnit, lengthUnit)
    val activeRow = animals.firstOrNull { it.animal.id == form.selectedAnimalId }
    val prevWeight = activeRow?.latestWeight

    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            form.photoUri = uri.toString()
        }
    }

    val dualScaleKg = resolveDualScaleKg(form, cfg)
    val tapeEstKg = FarmFormulas.tapeWeightKg(
        form.heartGirthCm,
        form.bodyLengthCm,
        activeRow?.calibrationFactor ?: 1.0
    ) ?: 0.0

    val submitReading: (AnimalWeight, Double?) -> Unit = { candidate, dualKg ->
        val effectiveNewKg = dualKg ?: candidate.weightKg
        if (CowFormulas.shouldWarnLargeWeightChange(prevWeight?.weightKg, effectiveNewKg)) {
            form.pendingBigChangeSave = candidate to dualKg
        } else {
            onSave(candidate, dualKg)
            onDismiss()
        }
    }

    val btn = resolveRecordWeightButtons(form, tapeEstKg, dualScaleKg)

    val subtitle = activeRow?.animal?.let { "${it.tag}${it.name?.let { n -> " · $n" }.orEmpty()}" }
    FarmSheet(
        title = stringResource(R.string.cow_record_weight_title),
        subtitle = subtitle,
        detent = FarmSheetDetent.EXPANDED,
        primaryLabel = btn.primaryLabel,
        primaryEnabled = btn.primaryEnabled,
        onPrimaryClick = {
            handleRecordWeightPrimaryClick(form, activeRow, tapeEstKg, dualScaleKg, submitReading)
        },
        secondaryLabel = btn.secondaryLabel,
        onSecondaryClick = {
            if (form.method == WeightMethod.TAPE && form.tapeStep > 1) {
                form.tapeStep--
            } else {
                onDismiss()
            }
        },
        onDismissRequest = onDismiss
    ) {
        RecordWeightSheetBody(
            animals = animals,
            preselectedAnimalId = preselectedAnimalId,
            form = form,
            activeRow = activeRow,
            prevWeight = prevWeight,
            dualScaleKg = dualScaleKg,
            cfg = cfg,
            hapticsEnabled = hapticsEnabled,
            onPickPhoto = {
                photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
            }
        )
    }

    form.pendingBigChangeSave?.let { (candidate, dualKg) ->
        LargeChangeConfirmDialog(
            prevWeightKg = prevWeight?.weightKg,
            newWeightKg = dualKg ?: candidate.weightKg,
            weightUnit = form.activeWeightUnit,
            cfg = cfg,
            onDismiss = { form.pendingBigChangeSave = null },
            onConfirm = {
                form.pendingBigChangeSave = null
                onSave(candidate, dualKg)
                onDismiss()
            }
        )
    }
}

private data class RecordWeightButtonSpec(
    val primaryLabel: String,
    val primaryEnabled: Boolean,
    val secondaryLabel: String
)

@Composable
private fun resolveRecordWeightButtons(
    form: RecordWeightFormState,
    tapeEstKg: Double,
    dualScaleKg: Double?
): RecordWeightButtonSpec {
    val primaryLabel = when {
        form.method == WeightMethod.SCALE -> stringResource(R.string.cow_save_weight)
        form.tapeStep < 3 -> stringResource(R.string.cow_step_next)
        else -> stringResource(R.string.cow_save_estimate)
    }
    val secondaryLabel = if (form.method == WeightMethod.TAPE && form.tapeStep > 1) {
        stringResource(R.string.cow_step_back)
    } else {
        stringResource(R.string.action_cancel)
    }
    val primaryEnabled = when {
        form.method == WeightMethod.SCALE -> form.selectedAnimalId != null
        form.tapeStep < 3 -> true
        else -> form.selectedAnimalId != null && tapeEstKg > 0.0 && (!form.hasScaleAlso || dualScaleKg != null)
    }
    return RecordWeightButtonSpec(primaryLabel, primaryEnabled, secondaryLabel)
}

private fun resolveDualScaleKg(form: RecordWeightFormState, cfg: FormatConfig): Double? {
    if (!form.hasScaleAlso) return null
    return AppFormatter.parseNumber(form.dualScaleText)
        ?.takeIf { it > 0.0 }
        ?.let { UnitConversions.weightToKg(it, form.activeWeightUnit, cfg.maundKg) }
}

private fun handleRecordWeightPrimaryClick(
    form: RecordWeightFormState,
    activeRow: AnimalSummaryRow?,
    tapeEstKg: Double,
    dualScaleKg: Double?,
    onSubmit: (AnimalWeight, Double?) -> Unit
) {
    if (form.method == WeightMethod.SCALE) {
        val animalId = form.selectedAnimalId ?: return
        onSubmit(
            AnimalWeight(
                animalId = animalId,
                date = LocalDate.now(),
                method = WeightMethod.SCALE,
                weightKg = form.scaleWeightKg,
                bcs = form.selectedBcs,
                photoUri = form.photoUri
            ),
            null
        )
    } else if (form.tapeStep < 3) {
        form.tapeStep++
    } else {
        val animalId = form.selectedAnimalId ?: return
        onSubmit(
            AnimalWeight(
                animalId = animalId,
                date = LocalDate.now(),
                method = WeightMethod.TAPE,
                weightKg = tapeEstKg,
                heartGirthCm = form.heartGirthCm,
                bodyLengthCm = form.bodyLengthCm,
                bcs = form.selectedBcs,
                estimatedWeightKg = tapeEstKg,
                calibrationFactor = activeRow?.calibrationFactor,
                photoUri = form.photoUri
            ),
            dualScaleKg
        )
    }
}

@Composable
private fun RecordWeightSheetBody(
    animals: List<AnimalSummaryRow>,
    preselectedAnimalId: String?,
    form: RecordWeightFormState,
    activeRow: AnimalSummaryRow?,
    prevWeight: AnimalWeight?,
    dualScaleKg: Double?,
    cfg: FormatConfig,
    hapticsEnabled: Boolean,
    onPickPhoto: () -> Unit
) {
    if (preselectedAnimalId == null && animals.isNotEmpty()) {
        AnimalSelectionChips(animals = animals, selectedAnimalId = form.selectedAnimalId) { newId ->
            form.selectedAnimalId = newId
            val rowPrev = animals.firstOrNull { it.animal.id == newId }?.latestWeight
            form.scaleWeightKg = (rowPrev?.weightKg ?: 280.0).coerceIn(20.0, 1100.0)
            form.heartGirthCm = (rowPrev?.heartGirthCm ?: 155.0).coerceIn(45.0, 270.0)
            form.bodyLengthCm = (rowPrev?.bodyLengthCm ?: 135.0).coerceIn(45.0, 240.0)
        }
    }
    MethodToggleRow(method = form.method, onSelect = {
        form.method = it
        if (it == WeightMethod.TAPE) form.tapeStep = 1
    })
    if (form.method == WeightMethod.SCALE) {
        ScaleWeightSection(
            scaleWeightKg = form.scaleWeightKg,
            onWeightChange = { form.scaleWeightKg = it },
            prevWeightKg = prevWeight?.weightKg,
            activeWeightUnit = form.activeWeightUnit,
            onUnitChange = { form.activeWeightUnit = it },
            selectedBcs = form.selectedBcs,
            onBcsSelect = { form.selectedBcs = if (form.selectedBcs == it) null else it },
            hasPhoto = form.photoUri != null,
            cfg = cfg,
            hapticsEnabled = hapticsEnabled,
            onPickPhoto = onPickPhoto
        )
    } else {
        TapeWizardContent(
            tapeStep = form.tapeStep,
            heartGirthCm = form.heartGirthCm,
            onHeartGirthChange = { form.heartGirthCm = it },
            bodyLengthCm = form.bodyLengthCm,
            onBodyLengthChange = { form.bodyLengthCm = it },
            prevWeight = prevWeight,
            calibrationFactor = activeRow?.calibrationFactor,
            activeLengthUnit = form.activeLengthUnit,
            onLengthUnitChange = { form.activeLengthUnit = it },
            activeWeightUnit = form.activeWeightUnit,
            selectedBcs = form.selectedBcs,
            onBcsSelect = { form.selectedBcs = if (form.selectedBcs == it) null else it },
            hasScaleAlso = form.hasScaleAlso,
            onHasScaleAlsoChange = { form.hasScaleAlso = it },
            dualScaleText = form.dualScaleText,
            onDualScaleTextChange = { form.dualScaleText = filterDecimalInput(it) },
            dualScaleKg = dualScaleKg,
            cfg = cfg,
            hapticsEnabled = hapticsEnabled
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AnimalSelectionChips(
    animals: List<AnimalSummaryRow>,
    selectedAnimalId: String?,
    onSelect: (String) -> Unit
) {
    Text(
        stringResource(R.string.cow_select_animal),
        style = FarmTheme.typography.label,
        color = FarmTheme.colors.inkMuted
    )
    FlowRow(horizontalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs)) {
        animals.forEach { row ->
            FilterChip(
                selected = row.animal.id == selectedAnimalId,
                onClick = { onSelect(row.animal.id) },
                label = { Text(row.animal.tag) }
            )
        }
    }
}

@Composable
private fun MethodToggleRow(method: WeightMethod, onSelect: (WeightMethod) -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs)) {
        FilterChip(
            selected = method == WeightMethod.SCALE,
            onClick = { onSelect(WeightMethod.SCALE) },
            label = { Text(stringResource(R.string.cow_method_scale)) }
        )
        FilterChip(
            selected = method == WeightMethod.TAPE,
            onClick = { onSelect(WeightMethod.TAPE) },
            label = { Text(stringResource(R.string.cow_method_tape)) }
        )
    }
}

@Composable
private fun ScaleWeightSection(
    scaleWeightKg: Double,
    onWeightChange: (Double) -> Unit,
    prevWeightKg: Double?,
    activeWeightUnit: WeightUnit,
    onUnitChange: (WeightUnit) -> Unit,
    selectedBcs: Double?,
    onBcsSelect: (Double) -> Unit,
    hasPhoto: Boolean,
    cfg: FormatConfig,
    hapticsEnabled: Boolean,
    onPickPhoto: () -> Unit
) {
    val cowAccent = FarmTheme.projectAccent(ProjectModuleType.COW).accent
    TapeDial(
        label = stringResource(R.string.gallery_tape_weight_label),
        valueCanonical = scaleWeightKg,
        onValueCanonicalChange = onWeightChange,
        minCanonical = 10.0,
        maxCanonical = 1200.0,
        stepDisplay = 0.5,
        previousCanonical = prevWeightKg,
        unit = if (activeWeightUnit == WeightUnit.KG) TapeUnit.Kg else TapeUnit.Lb,
        onUnitChange = { u -> onUnitChange(if (u == TapeUnit.Lb) WeightUnit.LB else WeightUnit.KG) },
        accentColor = cowAccent,
        hapticsEnabled = hapticsEnabled
    )
    BcsChipRow(selectedBcs = selectedBcs, cfg = cfg, onSelect = onBcsSelect)
    SecondaryButton(
        text = stringResource(if (hasPhoto) R.string.cow_photo_attached else R.string.cow_photo_pick),
        onClick = onPickPhoto,
        modifier = Modifier.fillMaxWidth()
    )
}

@Composable
private fun LargeChangeConfirmDialog(
    prevWeightKg: Double?,
    newWeightKg: Double,
    weightUnit: WeightUnit,
    cfg: FormatConfig,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    val pct = prevWeightKg?.let { FarmFormulas.weightDeltaPct(it, newWeightKg) }?.let { abs(it) } ?: 0.0
    FarmDialog(
        title = stringResource(R.string.cow_big_change_title),
        message = stringResource(
            R.string.cow_big_change_message,
            AppFormatter.formatNumber(pct, 0, cfg),
            AppFormatter.formatWeight(prevWeightKg, weightUnit, cfg)
        ),
        tone = FarmDialogTone.CAUTION,
        confirmLabel = stringResource(R.string.cow_action_save_anyway),
        dismissLabel = stringResource(R.string.action_cancel),
        onConfirm = onConfirm,
        onDismiss = onDismiss
    )
}

@Composable
private fun TapeWizardContent(
    tapeStep: Int,
    heartGirthCm: Double,
    onHeartGirthChange: (Double) -> Unit,
    bodyLengthCm: Double,
    onBodyLengthChange: (Double) -> Unit,
    prevWeight: AnimalWeight?,
    calibrationFactor: Double?,
    activeLengthUnit: LengthUnit,
    onLengthUnitChange: (LengthUnit) -> Unit,
    activeWeightUnit: WeightUnit,
    selectedBcs: Double?,
    onBcsSelect: (Double) -> Unit,
    hasScaleAlso: Boolean,
    onHasScaleAlsoChange: (Boolean) -> Unit,
    dualScaleText: String,
    onDualScaleTextChange: (String) -> Unit,
    dualScaleKg: Double?,
    cfg: FormatConfig,
    hapticsEnabled: Boolean
) {
    when (tapeStep) {
        1 -> TapeStepHeartGirth(
            heartGirthCm = heartGirthCm,
            prevHgCm = prevWeight?.heartGirthCm,
            activeLengthUnit = activeLengthUnit,
            hapticsEnabled = hapticsEnabled,
            onHeartGirthChange = onHeartGirthChange,
            onLengthUnitChange = onLengthUnitChange
        )

        2 -> TapeStepBodyLength(
            bodyLengthCm = bodyLengthCm,
            prevBlCm = prevWeight?.bodyLengthCm,
            activeLengthUnit = activeLengthUnit,
            hapticsEnabled = hapticsEnabled,
            onBodyLengthChange = onBodyLengthChange,
            onLengthUnitChange = onLengthUnitChange
        )

        else -> TapeStepEstimate(
            heartGirthCm = heartGirthCm,
            bodyLengthCm = bodyLengthCm,
            prevWeight = prevWeight,
            calibrationFactor = calibrationFactor,
            activeWeightUnit = activeWeightUnit,
            selectedBcs = selectedBcs,
            onBcsSelect = onBcsSelect,
            hasScaleAlso = hasScaleAlso,
            onHasScaleAlsoChange = onHasScaleAlsoChange,
            dualScaleText = dualScaleText,
            onDualScaleTextChange = onDualScaleTextChange,
            dualScaleKg = dualScaleKg,
            cfg = cfg
        )
    }
}

@Composable
private fun TapeStepHeartGirth(
    heartGirthCm: Double,
    prevHgCm: Double?,
    activeLengthUnit: LengthUnit,
    hapticsEnabled: Boolean,
    onHeartGirthChange: (Double) -> Unit,
    onLengthUnitChange: (LengthUnit) -> Unit
) {
    val lenUnit = if (activeLengthUnit == LengthUnit.CM) TapeUnit.Cm else TapeUnit.Inch
    val cowAccent = FarmTheme.projectAccent(ProjectModuleType.COW).accent
    Text(
        stringResource(R.string.cow_tape_step_hg_title),
        style = FarmTheme.typography.sectionTitle,
        color = FarmTheme.colors.ink
    )
    Text(
        stringResource(R.string.cow_tape_step_hg_guide),
        style = FarmTheme.typography.body,
        color = FarmTheme.colors.inkMuted
    )
    CowTapeGuideDiagram(isHeartGirth = true)
    TapeDial(
        label = stringResource(R.string.cow_tape_girth_label),
        valueCanonical = heartGirthCm,
        onValueCanonicalChange = onHeartGirthChange,
        minCanonical = 40.0,
        maxCanonical = 280.0,
        stepDisplay = 0.5,
        previousCanonical = prevHgCm,
        unit = lenUnit,
        onUnitChange = { u -> onLengthUnitChange(if (u == TapeUnit.Inch) LengthUnit.IN else LengthUnit.CM) },
        accentColor = cowAccent,
        hapticsEnabled = hapticsEnabled
    )
}

@Composable
private fun TapeStepBodyLength(
    bodyLengthCm: Double,
    prevBlCm: Double?,
    activeLengthUnit: LengthUnit,
    hapticsEnabled: Boolean,
    onBodyLengthChange: (Double) -> Unit,
    onLengthUnitChange: (LengthUnit) -> Unit
) {
    val lenUnit = if (activeLengthUnit == LengthUnit.CM) TapeUnit.Cm else TapeUnit.Inch
    val cowAccent = FarmTheme.projectAccent(ProjectModuleType.COW).accent
    Text(
        stringResource(R.string.cow_tape_step_bl_title),
        style = FarmTheme.typography.sectionTitle,
        color = FarmTheme.colors.ink
    )
    Text(
        stringResource(R.string.cow_tape_step_bl_guide),
        style = FarmTheme.typography.body,
        color = FarmTheme.colors.inkMuted
    )
    CowTapeGuideDiagram(isHeartGirth = false)
    TapeDial(
        label = stringResource(R.string.cow_tape_length_label),
        valueCanonical = bodyLengthCm,
        onValueCanonicalChange = onBodyLengthChange,
        minCanonical = 40.0,
        maxCanonical = 250.0,
        stepDisplay = 0.5,
        previousCanonical = prevBlCm,
        unit = lenUnit,
        onUnitChange = { u -> onLengthUnitChange(if (u == TapeUnit.Inch) LengthUnit.IN else LengthUnit.CM) },
        accentColor = cowAccent,
        hapticsEnabled = hapticsEnabled
    )
}

@Composable
private fun TapeStepEstimate(
    heartGirthCm: Double,
    bodyLengthCm: Double,
    prevWeight: AnimalWeight?,
    calibrationFactor: Double?,
    activeWeightUnit: WeightUnit,
    selectedBcs: Double?,
    onBcsSelect: (Double) -> Unit,
    hasScaleAlso: Boolean,
    onHasScaleAlsoChange: (Boolean) -> Unit,
    dualScaleText: String,
    onDualScaleTextChange: (String) -> Unit,
    dualScaleKg: Double?,
    cfg: FormatConfig
) {
    val estKg = FarmFormulas.tapeWeightKg(heartGirthCm, bodyLengthCm, calibrationFactor ?: 1.0) ?: 0.0
    val rawKg = FarmFormulas.tapeWeightKg(heartGirthCm, bodyLengthCm, 1.0) ?: estKg
    Text(
        stringResource(R.string.cow_tape_step_result_title),
        style = FarmTheme.typography.sectionTitle,
        color = FarmTheme.colors.ink
    )
    FarmCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = AppFormatter.formatWeight(estKg, activeWeightUnit, cfg),
                    style = FarmTheme.typography.heroNumber,
                    color = FarmTheme.colors.ink
                )
                Box(
                    modifier = Modifier
                        .clip(FarmTheme.shapes.chip)
                        .background(FarmTheme.colors.warnSoft)
                        .padding(horizontal = 8.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = stringResource(R.string.cow_tape_estimate_badge),
                        style = FarmTheme.typography.caption,
                        color = FarmTheme.colors.warn
                    )
                }
            }
            prevWeight?.weightKg?.let { prev ->
                val delta = estKg - prev
                DeltaPill(
                    text = formatSignedWeightDelta(delta, activeWeightUnit, cfg).orEmpty(),
                    direction = if (delta >= 0) DeltaDirection.GAIN else DeltaDirection.LOSS
                )
            }
        }
    }
    BcsChipRow(selectedBcs = selectedBcs, cfg = cfg, onSelect = onBcsSelect)
    Row(verticalAlignment = Alignment.CenterVertically) {
        Checkbox(checked = hasScaleAlso, onCheckedChange = onHasScaleAlsoChange)
        Text(
            stringResource(R.string.cow_tape_has_scale),
            style = FarmTheme.typography.body,
            color = FarmTheme.colors.ink
        )
    }
    if (hasScaleAlso) {
        OutlinedTextField(
            value = dualScaleText,
            onValueChange = onDualScaleTextChange,
            label = { Text(stringResource(R.string.cow_tape_scale_input_label, activeWeightUnit.symbol)) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        dualScaleKg?.let { FarmFormulas.calibrationFactor(it, rawKg) }?.let { factor ->
            Text(
                text = stringResource(
                    R.string.cow_tape_calibration_note,
                    AppFormatter.formatNumber(factor, 2, cfg)
                ),
                style = FarmTheme.typography.label,
                color = FarmTheme.colors.gain
            )
        }
    }
}

@Composable
private fun CowTapeGuideDiagram(isHeartGirth: Boolean) {
    val accent = FarmTheme.projectAccent(ProjectModuleType.COW).accent
    val highlight = FarmTheme.colors.warn
    val ink = FarmTheme.colors.inkMuted
    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(92.dp)
            .clip(FarmTheme.shapes.card)
            .background(FarmTheme.colors.surfaceAlt)
    ) {
        val w = size.width
        val h = size.height
        val body = Path().apply {
            moveTo(w * 0.25f, h * 0.34f)
            lineTo(w * 0.72f, h * 0.32f)
            lineTo(w * 0.76f, h * 0.62f)
            lineTo(w * 0.68f, h * 0.62f)
            lineTo(w * 0.68f, h * 0.85f)
            lineTo(w * 0.63f, h * 0.85f)
            lineTo(w * 0.63f, h * 0.62f)
            lineTo(w * 0.37f, h * 0.62f)
            lineTo(w * 0.37f, h * 0.85f)
            lineTo(w * 0.32f, h * 0.85f)
            lineTo(w * 0.32f, h * 0.60f)
            lineTo(w * 0.22f, h * 0.48f)
            lineTo(w * 0.16f, h * 0.34f)
            close()
        }
        drawPath(body, color = accent.copy(alpha = 0.20f))
        drawPath(body, color = ink, style = Stroke(width = 2.dp.toPx()))
        if (isHeartGirth) {
            val x = w * 0.40f
            drawLine(
                color = highlight,
                start = Offset(x, h * 0.31f),
                end = Offset(x, h * 0.64f),
                strokeWidth = 4.dp.toPx(),
                cap = StrokeCap.Round
            )
        } else {
            drawLine(
                color = highlight,
                start = Offset(w * 0.28f, h * 0.44f),
                end = Offset(w * 0.74f, h * 0.34f),
                strokeWidth = 3.5.dp.toPx(),
                cap = StrokeCap.Round,
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 6f), 0f)
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun BcsChipRow(selectedBcs: Double?, cfg: FormatConfig, onSelect: (Double) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            stringResource(R.string.cow_bcs_label),
            style = FarmTheme.typography.label,
            color = FarmTheme.colors.inkMuted
        )
        FlowRow(horizontalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs)) {
            bcsOptions.forEach { score ->
                FilterChip(
                    selected = selectedBcs == score,
                    onClick = { onSelect(score) },
                    label = { Text(AppFormatter.formatNumber(score, 1, cfg)) }
                )
            }
        }
    }
}

@Composable
fun WeighGroupBottomSheet(
    animals: List<AnimalSummaryRow>,
    weightUnit: WeightUnit,
    hapticsEnabled: Boolean,
    onDismiss: () -> Unit,
    onSaveWeight: (AnimalWeight) -> Unit,
    onComplete: (Int) -> Unit
) {
    if (animals.isEmpty()) {
        onDismiss()
        return
    }
    val cfg = FarmTheme.formatConfig
    var idx by remember { mutableIntStateOf(0) }
    var recordedCount by remember { mutableIntStateOf(0) }
    val current = animals[idx]
    var weightKg by remember(idx) {
        mutableDoubleStateOf((current.latestWeight?.weightKg ?: 260.0).coerceIn(20.0, 1100.0))
    }

    FarmSheet(
        title = stringResource(
            R.string.cow_weigh_group_title,
            AppFormatter.formatNumber(idx + 1, 0, cfg),
            AppFormatter.formatNumber(animals.size, 0, cfg)
        ),
        subtitle = "${current.animal.tag}${current.animal.name?.let { " · $it" }.orEmpty()}",
        detent = FarmSheetDetent.HALF,
        primaryLabel = stringResource(R.string.cow_weigh_group_save_next),
        onPrimaryClick = {
            onSaveWeight(
                AnimalWeight(
                    animalId = current.animal.id,
                    date = LocalDate.now(),
                    method = WeightMethod.SCALE,
                    weightKg = weightKg
                )
            )
            recordedCount++
            if (idx < animals.lastIndex) {
                idx++
            } else {
                onComplete(recordedCount)
                onDismiss()
            }
        },
        secondaryLabel = stringResource(R.string.cow_weigh_group_skip),
        onSecondaryClick = {
            if (idx < animals.lastIndex) {
                idx++
            } else {
                onComplete(recordedCount)
                onDismiss()
            }
        },
        onDismissRequest = onDismiss
    ) {
        TapeDial(
            label = stringResource(R.string.gallery_tape_weight_label),
            valueCanonical = weightKg,
            onValueCanonicalChange = { weightKg = it },
            minCanonical = 10.0,
            maxCanonical = 1200.0,
            stepDisplay = 0.5,
            previousCanonical = current.latestWeight?.weightKg,
            unit = if (weightUnit == WeightUnit.KG) TapeUnit.Kg else TapeUnit.Lb,
            accentColor = FarmTheme.projectAccent(ProjectModuleType.COW).accent,
            hapticsEnabled = hapticsEnabled
        )
    }
}
