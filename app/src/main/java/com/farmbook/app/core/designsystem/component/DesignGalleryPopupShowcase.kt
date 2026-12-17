package com.farmbook.app.core.designsystem.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Pets
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.farmbook.app.R
import com.farmbook.app.core.common.format.AppFormatter
import com.farmbook.app.core.common.format.DateStyle
import com.farmbook.app.core.designsystem.theme.FarmTheme
import com.farmbook.app.core.designsystem.theme.ProjectModuleType
import java.time.LocalDate
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

internal enum class GalleryPopupKind {
    NONE,
    SHEET,
    DIALOG,
    CHOICE,
    DATE_PICKER,
    TIME_PICKER,
    ACTION,
    INFO,
    PERMISSION,
    PROGRESS
}

/**
 * Interactive showcase demonstrating every redesigned pop-up component in Step 3 across
 * English/Bangla, Dark, High-Sun, and 200% font scale.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun PopupSystemGallerySection(snackbarState: FarmSnackbarState) {
    var activePopup by remember { mutableStateOf(GalleryPopupKind.NONE) }
    var selectedSpecies by remember { mutableStateOf("rohu") }
    var pickedDate by remember { mutableStateOf(LocalDate.of(2026, 12, 17)) }
    var pickedHour by remember { mutableStateOf(19) }
    var pickedMinute by remember { mutableStateOf(0) }
    var showCoachMark by remember { mutableStateOf(true) }

    val cfg = FarmTheme.formatConfig
    val savedMsg = stringResource(R.string.cow_weight_saved)
    val undoLabel = stringResource(R.string.action_undo)

    Column(verticalArrangement = Arrangement.spacedBy(FarmTheme.spacing.sm)) {
        AlertBanner(
            title = stringResource(R.string.fish_water_alert_title),
            message = stringResource(R.string.fish_water_chart_insight),
            tone = AlertBannerTone.WARN,
            actionLabel = stringResource(R.string.qa_water_test),
            onAction = { snackbarState.show(savedMsg, FarmSnackbarTone.SUCCESS) },
            onSnooze = {}
        )
        if (showCoachMark) {
            CoachMarkTip(
                stepNumber = 1,
                totalSteps = 3,
                title = stringResource(R.string.popup_gallery_title),
                message = stringResource(R.string.gallery_sheet_body),
                onGotIt = { showCoachMark = false },
                onSkip = { showCoachMark = false }
            )
        }
        FarmCard {
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SecondaryButton("FarmSheet", onClick = { activePopup = GalleryPopupKind.SHEET })
                SecondaryButton("FarmDialog", onClick = { activePopup = GalleryPopupKind.DIALOG })
                SecondaryButton("ChoiceSheet", onClick = { activePopup = GalleryPopupKind.CHOICE })
                SecondaryButton(
                    text = "${stringResource(R.string.picker_pick_date)}: ${
                        AppFormatter.formatDate(pickedDate, cfg, DateStyle.SHORT)
                    }",
                    onClick = { activePopup = GalleryPopupKind.DATE_PICKER }
                )
                SecondaryButton("TimePicker", onClick = { activePopup = GalleryPopupKind.TIME_PICKER })
                SecondaryButton("ActionSheet", onClick = { activePopup = GalleryPopupKind.ACTION })
                SecondaryButton("InfoSheet", onClick = { activePopup = GalleryPopupKind.INFO })
                SecondaryButton("Permission", onClick = { activePopup = GalleryPopupKind.PERMISSION })
                SecondaryButton("Progress", onClick = { activePopup = GalleryPopupKind.PROGRESS })
                SecondaryButton(
                    text = "FarmSnackbar",
                    onClick = {
                        snackbarState.show(
                            message = savedMsg,
                            tone = FarmSnackbarTone.SUCCESS,
                            actionLabel = undoLabel,
                            onAction = {}
                        )
                    }
                )
            }
        }
    }

    GalleryPopupOverlayHost(
        activePopup = activePopup,
        selectedSpecies = selectedSpecies,
        pickedDate = pickedDate,
        pickedHour = pickedHour,
        pickedMinute = pickedMinute,
        onDismiss = { activePopup = GalleryPopupKind.NONE },
        onSelectSpecies = {
            selectedSpecies = it
            activePopup = GalleryPopupKind.NONE
        },
        onPickDate = {
            pickedDate = it
            activePopup = GalleryPopupKind.NONE
        },
        onPickTime = { h, m ->
            pickedHour = h
            pickedMinute = m
            activePopup = GalleryPopupKind.NONE
        },
        snackbarState = snackbarState
    )
}

@Composable
private fun GalleryPopupOverlayHost(
    activePopup: GalleryPopupKind,
    selectedSpecies: String,
    pickedDate: LocalDate,
    pickedHour: Int,
    pickedMinute: Int,
    onDismiss: () -> Unit,
    onSelectSpecies: (String) -> Unit,
    onPickDate: (LocalDate) -> Unit,
    onPickTime: (Int, Int) -> Unit,
    snackbarState: FarmSnackbarState
) {
    val scope = rememberCoroutineScope()
    val savedMsg = stringResource(R.string.cow_weight_saved)
    val undoLabel = stringResource(R.string.action_undo)

    when (activePopup) {
        GalleryPopupKind.NONE -> Unit

        GalleryPopupKind.SHEET -> {
            var note by remember { mutableStateOf("") }
            var savedMorph by remember { mutableStateOf(false) }
            FarmSheet(
                title = stringResource(R.string.gallery_sheet_title),
                subtitle = stringResource(R.string.offline_chip_label),
                projectType = ProjectModuleType.COW,
                detent = FarmSheetDetent.HALF,
                isDirty = note.isNotBlank(),
                primaryLabel = stringResource(R.string.gallery_sample_primary),
                primarySuccess = savedMorph,
                onPrimaryClick = {
                    savedMorph = true
                    scope.launch {
                        delay(420)
                        onDismiss()
                        snackbarState.show(savedMsg, FarmSnackbarTone.SUCCESS, undoLabel) {}
                    }
                },
                secondaryLabel = stringResource(R.string.action_cancel),
                onSecondaryClick = onDismiss,
                onDismissRequest = onDismiss
            ) {
                Text(text = stringResource(R.string.gallery_sheet_body), style = FarmTheme.typography.body)
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text(stringResource(R.string.qa_note_label)) },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        GalleryPopupKind.DIALOG -> FarmDialog(
            title = stringResource(R.string.popup_delete_animal_title),
            message = stringResource(R.string.popup_delete_animal_msg),
            confirmLabel = stringResource(R.string.popup_delete_animal_cta),
            dismissLabel = stringResource(R.string.popup_keep_cta),
            tone = FarmDialogTone.DANGER,
            onConfirm = onDismiss,
            onDismiss = onDismiss
        )

        GalleryPopupKind.CHOICE -> {
            val fishOptions = listOf(
                ChoiceOption(
                    "rohu",
                    stringResource(R.string.species_rohu),
                    recent = true,
                    leadingIcon = Icons.Rounded.Pets
                ),
                ChoiceOption("catla", stringResource(R.string.species_catla), recent = true),
                ChoiceOption("mrigal", stringResource(R.string.species_mrigal)),
                ChoiceOption("silver_carp", stringResource(R.string.species_silver_carp)),
                ChoiceOption("tilapia", stringResource(R.string.species_tilapia)),
                ChoiceOption("pangas", stringResource(R.string.species_pangas)),
                ChoiceOption("shing", stringResource(R.string.species_shing)),
                ChoiceOption("magur", stringResource(R.string.species_magur)),
                ChoiceOption("koi", stringResource(R.string.species_koi)),
                ChoiceOption("golda", stringResource(R.string.species_golda))
            )
            ChoiceSheet(
                title = stringResource(R.string.fish_species_label),
                projectType = ProjectModuleType.FISH,
                options = fishOptions,
                selectedValue = selectedSpecies,
                onSelect = onSelectSpecies,
                onAddNew = onDismiss,
                onDismiss = onDismiss
            )
        }

        GalleryPopupKind.DATE_PICKER -> DatePickerSheet(
            title = stringResource(R.string.picker_pick_date),
            initialDate = pickedDate,
            onDateSelected = onPickDate,
            onDismiss = onDismiss
        )

        GalleryPopupKind.TIME_PICKER -> TimePickerSheet(
            title = stringResource(R.string.picker_time_label),
            initialHour = pickedHour,
            initialMinute = pickedMinute,
            onTimeSelected = onPickTime,
            onDismiss = onDismiss
        )

        GalleryPopupKind.ACTION -> ActionSheet(
            title = "C-101 · ${stringResource(R.string.breed_local)}",
            projectType = ProjectModuleType.COW,
            actions = listOf(
                FarmActionItem("edit", stringResource(R.string.money_edit_entry), Icons.Rounded.Edit) { onDismiss() },
                FarmActionItem(
                    id = "del",
                    label = stringResource(R.string.popup_delete_animal_cta),
                    icon = Icons.Rounded.Delete,
                    destructive = true
                ) { onDismiss() }
            ),
            onDismiss = onDismiss
        )

        GalleryPopupKind.INFO -> InfoSheet(
            title = stringResource(R.string.poultry_fcr_label),
            explanation = stringResource(R.string.poultry_growth_chart_insight, "Cobb 500"),
            formulaText = "FCR = Total Feed (kg) / Live Weight Gain (kg)",
            exampleTitle = stringResource(R.string.today_insight_heading),
            exampleBody = AppFormatter.formatNumber(1.62, 2, FarmTheme.formatConfig),
            projectType = ProjectModuleType.POULTRY,
            onDismiss = onDismiss
        )

        GalleryPopupKind.PERMISSION -> PermissionSheet(
            title = stringResource(R.string.popup_permission_camera_title),
            reasonBody = stringResource(R.string.popup_permission_camera_body),
            benefitSummary = stringResource(R.string.offline_chip_label),
            icon = Icons.Rounded.CameraAlt,
            onAllow = onDismiss,
            onDismiss = onDismiss
        )

        GalleryPopupKind.PROGRESS -> {
            var state by remember { mutableStateOf(ProgressSheetState.RUNNING) }
            LaunchedEffect(Unit) {
                delay(700)
                state = ProgressSheetState.SUCCESS
            }
            ProgressSheet(
                title = stringResource(R.string.backup_title),
                stepText = if (state == ProgressSheetState.RUNNING) {
                    stringResource(R.string.backup_now_button)
                } else {
                    stringResource(R.string.backup_export_success)
                },
                state = state,
                progressFraction = if (state == ProgressSheetState.RUNNING) 0.55f else 1f,
                etaOrHintText = stringResource(R.string.offline_chip_label),
                onCancel = onDismiss,
                actionLabel = stringResource(R.string.popup_got_it),
                onActionClick = onDismiss,
                onDismissFinished = onDismiss
            )
        }
    }
}
