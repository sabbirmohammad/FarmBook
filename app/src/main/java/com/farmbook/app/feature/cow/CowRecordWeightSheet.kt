package com.farmbook.app.feature.cow

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import com.farmbook.app.core.common.units.LengthUnit
import com.farmbook.app.core.common.units.UnitConversions
import com.farmbook.app.core.common.units.WeightUnit
import com.farmbook.app.core.designsystem.component.DeltaDirection
import com.farmbook.app.core.designsystem.component.DeltaPill
import com.farmbook.app.core.designsystem.component.FarmBottomSheet
import com.farmbook.app.core.designsystem.component.FarmCard
import com.farmbook.app.core.designsystem.component.PrimaryButton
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
import java.util.Locale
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

    val subtitle = activeRow?.animal?.let { "${it.tag}${it.name?.let { n -> " · $n" }.orEmpty()}" }
    FarmBottomSheet(
        title = stringResource(R.string.cow_record_weight_title),
        subtitle = subtitle,
        onDismissRequest = onDismiss
    ) {
        RecordWeightSheetBody(
            animals = animals,
            preselectedAnimalId = preselectedAnimalId,
            form = form,
            activeRow = activeRow,
            prevWeight = prevWeight,
            hapticsEnabled = hapticsEnabled,
            onPickPhoto = {
                photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
            },
            onSubmit = { candidate, dualScaleKg ->
                val effectiveNewKg = dualScaleKg ?: candidate.weightKg
                if (CowFormulas.shouldWarnLargeWeightChange(prevWeight?.weightKg, effectiveNewKg)) {
                    form.pendingBigChangeSave = candidate to dualScaleKg
                } else {
                    onSave(candidate, dualScaleKg)
                    onDismiss()
                }
            }
        )
    }

    form.pendingBigChangeSave?.let { (candidate, dualKg) ->
        LargeChangeConfirmDialog(
            prevWeightKg = prevWeight?.weightKg,
            newWeightKg = dualKg ?: candidate.weightKg,
            weightUnit = form.activeWeightUnit,
            onDismiss = { form.pendingBigChangeSave = null },
            onConfirm = {
                form.pendingBigChangeSave = null
                onSave(candidate, dualKg)
                onDismiss()
            }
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
    hapticsEnabled: Boolean,
    onPickPhoto: () -> Unit,
    onSubmit: (AnimalWeight, Double?) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(FarmTheme.spacing.sm)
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
                canSave = form.selectedAnimalId != null,
                hapticsEnabled = hapticsEnabled,
                onPickPhoto = onPickPhoto,
                onSave = {
                    val animalId = form.selectedAnimalId ?: return@ScaleWeightSection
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
                }
            )
        } else {
            TapeWizardContent(
                tapeStep = form.tapeStep,
                onStepChange = { form.tapeStep = it },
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
                onDualScaleTextChange = { form.dualScaleText = it },
                hapticsEnabled = hapticsEnabled,
                onSaveEstimate = { estKg, dualKg ->
                    val animalId = form.selectedAnimalId ?: return@TapeWizardContent
                    onSubmit(
                        AnimalWeight(
                            animalId = animalId,
                            date = LocalDate.now(),
                            method = WeightMethod.TAPE,
                            weightKg = estKg,
                            heartGirthCm = form.heartGirthCm,
                            bodyLengthCm = form.bodyLengthCm,
                            bcs = form.selectedBcs,
                            estimatedWeightKg = estKg,
                            calibrationFactor = activeRow?.calibrationFactor,
                            photoUri = form.photoUri
                        ),
                        dualKg
                    )
                }
            )
        }
        Spacer(modifier = Modifier.height(FarmTheme.spacing.sm))
    }
}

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
    Row(
        modifier = Modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs)
    ) {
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
    canSave: Boolean,
    hapticsEnabled: Boolean,
    onPickPhoto: () -> Unit,
    onSave: () -> Unit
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
    BcsChipRow(selectedBcs = selectedBcs, onSelect = onBcsSelect)
    Row(horizontalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs)) {
        SecondaryButton(
            text = stringResource(if (hasPhoto) R.string.cow_photo_attached else R.string.cow_photo_pick),
            onClick = onPickPhoto,
            modifier = Modifier.weight(1f)
        )
        PrimaryButton(
            text = stringResource(R.string.cow_save_weight),
            enabled = canSave,
            onClick = onSave,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun LargeChangeConfirmDialog(
    prevWeightKg: Double?,
    newWeightKg: Double,
    weightUnit: WeightUnit,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    val pct = prevWeightKg?.let { FarmFormulas.weightDeltaPct(it, newWeightKg) }?.let { abs(it) } ?: 0.0
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.cow_big_change_title)) },
        text = {
            Text(
                stringResource(
                    R.string.cow_big_change_message,
                    pct,
                    CowFormatters.formatWeight(prevWeightKg, weightUnit)
                )
            )
        },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text(stringResource(R.string.cow_action_save_anyway))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_cancel))
            }
        }
    )
}

@Composable
private fun TapeWizardContent(
    tapeStep: Int,
    onStepChange: (Int) -> Unit,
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
    hapticsEnabled: Boolean,
    onSaveEstimate: (Double, Double?) -> Unit
) {
    when (tapeStep) {
        1 -> TapeStepHeartGirth(
            heartGirthCm = heartGirthCm,
            prevHgCm = prevWeight?.heartGirthCm,
            activeLengthUnit = activeLengthUnit,
            hapticsEnabled = hapticsEnabled,
            onHeartGirthChange = onHeartGirthChange,
            onLengthUnitChange = onLengthUnitChange,
            onNext = { onStepChange(2) }
        )

        2 -> TapeStepBodyLength(
            bodyLengthCm = bodyLengthCm,
            prevBlCm = prevWeight?.bodyLengthCm,
            activeLengthUnit = activeLengthUnit,
            hapticsEnabled = hapticsEnabled,
            onBodyLengthChange = onBodyLengthChange,
            onLengthUnitChange = onLengthUnitChange,
            onBack = { onStepChange(1) },
            onNext = { onStepChange(3) }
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
            onBack = { onStepChange(2) },
            onSaveEstimate = onSaveEstimate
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
    onLengthUnitChange: (LengthUnit) -> Unit,
    onNext: () -> Unit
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
    PrimaryButton(
        text = stringResource(R.string.cow_step_next),
        onClick = onNext,
        modifier = Modifier.fillMaxWidth()
    )
}

@Composable
private fun TapeStepBodyLength(
    bodyLengthCm: Double,
    prevBlCm: Double?,
    activeLengthUnit: LengthUnit,
    hapticsEnabled: Boolean,
    onBodyLengthChange: (Double) -> Unit,
    onLengthUnitChange: (LengthUnit) -> Unit,
    onBack: () -> Unit,
    onNext: () -> Unit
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
    Row(horizontalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs)) {
        SecondaryButton(text = stringResource(R.string.cow_step_back), onClick = onBack, modifier = Modifier.weight(1f))
        PrimaryButton(text = stringResource(R.string.cow_step_next), onClick = onNext, modifier = Modifier.weight(1f))
    }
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
    onBack: () -> Unit,
    onSaveEstimate: (Double, Double?) -> Unit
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
                    text = CowFormatters.formatWeight(estKg, activeWeightUnit),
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
                    text = CowFormatters.formatSignedWeightDelta(delta, activeWeightUnit).orEmpty(),
                    direction = if (delta >= 0) DeltaDirection.GAIN else DeltaDirection.LOSS
                )
            }
        }
    }
    BcsChipRow(selectedBcs = selectedBcs, onSelect = onBcsSelect)

    Row(verticalAlignment = Alignment.CenterVertically) {
        Checkbox(checked = hasScaleAlso, onCheckedChange = onHasScaleAlsoChange)
        Text(
            stringResource(R.string.cow_tape_has_scale),
            style = FarmTheme.typography.body,
            color = FarmTheme.colors.ink
        )
    }
    val dualScaleKg = if (hasScaleAlso) {
        dualScaleText.toDoubleOrNull()?.takeIf { it > 0.0 }?.let { UnitConversions.weightToKg(it, activeWeightUnit) }
    } else {
        null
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
                text = stringResource(R.string.cow_tape_calibration_note, factor),
                style = FarmTheme.typography.label,
                color = FarmTheme.colors.gain
            )
        }
    }
    Row(horizontalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs)) {
        SecondaryButton(text = stringResource(R.string.cow_step_back), onClick = onBack, modifier = Modifier.weight(1f))
        PrimaryButton(
            text = stringResource(R.string.cow_save_estimate),
            enabled = estKg > 0.0 && (!hasScaleAlso || dualScaleKg != null),
            onClick = { onSaveEstimate(estKg, dualScaleKg) },
            modifier = Modifier.weight(1f)
        )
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

@Composable
private fun BcsChipRow(selectedBcs: Double?, onSelect: (Double) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            stringResource(R.string.cow_bcs_label),
            style = FarmTheme.typography.label,
            color = FarmTheme.colors.inkMuted
        )
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs)
        ) {
            bcsOptions.forEach { score ->
                FilterChip(
                    selected = selectedBcs == score,
                    onClick = { onSelect(score) },
                    label = { Text(String.format(Locale.US, "%.1f", score)) }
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
    var idx by remember { mutableIntStateOf(0) }
    var recordedCount by remember { mutableIntStateOf(0) }
    val current = animals[idx]
    var weightKg by remember(idx) {
        mutableDoubleStateOf((current.latestWeight?.weightKg ?: 260.0).coerceIn(20.0, 1100.0))
    }

    FarmBottomSheet(
        title = stringResource(R.string.cow_weigh_group_title, idx + 1, animals.size),
        subtitle = "${current.animal.tag}${current.animal.name?.let { " · $it" }.orEmpty()}",
        onDismissRequest = onDismiss
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(FarmTheme.spacing.sm)) {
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
            Row(horizontalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs)) {
                SecondaryButton(
                    text = stringResource(R.string.cow_weigh_group_skip),
                    onClick = {
                        if (idx < animals.lastIndex) {
                            idx++
                        } else {
                            onComplete(recordedCount)
                            onDismiss()
                        }
                    },
                    modifier = Modifier.weight(1f)
                )
                PrimaryButton(
                    text = stringResource(R.string.cow_weigh_group_save_next),
                    onClick = {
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
                    modifier = Modifier.weight(1f)
                )
            }
            Spacer(modifier = Modifier.height(FarmTheme.spacing.sm))
        }
    }
}
