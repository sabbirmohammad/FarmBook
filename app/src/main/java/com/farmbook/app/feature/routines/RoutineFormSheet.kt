package com.farmbook.app.feature.routines

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.AssistChip
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedCard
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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.farmbook.app.R
import com.farmbook.app.core.common.format.AppFormatter
import com.farmbook.app.core.common.format.DateStyle
import com.farmbook.app.core.common.format.FormatConfig
import com.farmbook.app.core.common.format.filterIntInput
import com.farmbook.app.core.designsystem.component.ChoiceOption
import com.farmbook.app.core.designsystem.component.ChoiceSheet
import com.farmbook.app.core.designsystem.component.DatePickerSheet
import com.farmbook.app.core.designsystem.component.FarmSheet
import com.farmbook.app.core.designsystem.component.FarmSheetDetent
import com.farmbook.app.core.designsystem.component.TimePickerSheet
import com.farmbook.app.core.designsystem.icon.ProjectGlyph
import com.farmbook.app.core.designsystem.theme.FarmTheme
import com.farmbook.app.core.designsystem.theme.ProjectModuleType
import com.farmbook.app.domain.model.CareRoutineCategory
import com.farmbook.app.domain.model.Project
import com.farmbook.app.domain.model.RoutineIntervalUnit
import java.time.LocalDate

private const val MAX_DAILY_TIME_SLOTS = 6

private enum class RoutineFormPicker {
    NONE,
    CATEGORY,
    PROJECT
}

@Composable
fun RoutineFormSheet(
    initialDraft: RoutineDraft,
    projects: List<Project>,
    onDismiss: () -> Unit,
    onSave: (RoutineDraft) -> Unit,
    lockedProject: Project? = null
) {
    val cfg = FarmTheme.formatConfig
    var sector by remember(initialDraft, lockedProject) {
        mutableStateOf(lockedProject?.type ?: initialDraft.sector)
    }
    var projectId by remember(initialDraft, lockedProject) {
        mutableStateOf(lockedProject?.id ?: initialDraft.projectId)
    }
    var category by remember(initialDraft) { mutableStateOf(initialDraft.category) }
    var title by remember(initialDraft) { mutableStateOf(initialDraft.title) }
    var doseOrQty by remember(initialDraft) { mutableStateOf(initialDraft.doseOrQty) }
    var advisor by remember(initialDraft) { mutableStateOf(initialDraft.doctorOrAdvisor) }
    var startDate by remember(initialDraft) { mutableStateOf(initialDraft.startDate) }
    var intervalText by remember(initialDraft) {
        mutableStateOf(AppFormatter.formatNumber(initialDraft.intervalAmount.coerceAtLeast(1), 0, cfg, false))
    }
    var intervalUnit by remember(initialDraft) { mutableStateOf(initialDraft.intervalUnit) }
    var timeSlots by remember(initialDraft) {
        mutableStateOf(initialDraft.timeSlots.ifEmpty { listOf(8 to 0) })
    }
    var note by remember(initialDraft) { mutableStateOf(initialDraft.note) }

    var activePicker by remember { mutableStateOf(RoutineFormPicker.NONE) }
    var showDatePicker by remember { mutableStateOf(false) }
    var editingTimeIndex by remember { mutableStateOf<Int?>(null) }
    var addingNewTime by remember { mutableStateOf(false) }

    val parsedInterval = AppFormatter.parseLong(intervalText)?.toInt()
    val canSave = title.isNotBlank() && parsedInterval != null && parsedInterval > 0 && timeSlots.isNotEmpty()
    val sectorProjects = remember(projects, sector) { projects.filter { it.type == sector } }
    val availableCategories = remember(sector, category) {
        val base = categoriesForSector(sector)
        if (category in base) base else base + category
    }
    val selectedProjectName = sectorProjects.firstOrNull { it.id == projectId }?.name

    FarmSheet(
        title = stringResource(
            if (initialDraft.existingId == null) R.string.routine_add_cta else R.string.routine_edit_title
        ),
        projectType = sector,
        detent = FarmSheetDetent.EXPANDED,
        primaryLabel = stringResource(R.string.routine_save_cta),
        primaryEnabled = canSave,
        onPrimaryClick = {
            onSave(
                initialDraft.copy(
                    sector = sector,
                    projectId = projectId,
                    category = category,
                    title = title.trim(),
                    doseOrQty = doseOrQty.trim(),
                    doctorOrAdvisor = advisor.trim(),
                    startDate = startDate,
                    intervalAmount = (parsedInterval ?: 1).coerceAtLeast(1),
                    intervalUnit = intervalUnit,
                    timeSlots = timeSlots,
                    note = note.trim()
                )
            )
        },
        secondaryLabel = stringResource(R.string.action_cancel),
        onSecondaryClick = onDismiss,
        onDismissRequest = onDismiss
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(FarmTheme.spacing.sm)) {
            RoutineScopeSelectors(
                lockedProject = lockedProject,
                sector = sector,
                category = category,
                hasProjects = sectorProjects.isNotEmpty(),
                selectedProjectName = selectedProjectName,
                onSelectSector = { mod ->
                    sector = mod
                    if (projects.firstOrNull { it.id == projectId }?.type != mod) {
                        projectId = projects.firstOrNull { it.type == mod }?.id
                    }
                    val modCats = categoriesForSector(mod)
                    if (category !in modCats) category = modCats.first()
                },
                onOpenCategoryPicker = { activePicker = RoutineFormPicker.CATEGORY },
                onOpenProjectPicker = { activePicker = RoutineFormPicker.PROJECT }
            )
            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text(stringResource(R.string.routine_field_title)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = doseOrQty,
                onValueChange = { doseOrQty = it },
                label = { Text(stringResource(R.string.routine_field_dose)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = advisor,
                onValueChange = { advisor = it },
                label = { Text(stringResource(R.string.routine_field_advisor)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            RoutineIntervalSection(
                intervalText = intervalText,
                isIntervalError = parsedInterval == null || parsedInterval <= 0,
                intervalUnit = intervalUnit,
                onIntervalChange = { raw -> intervalText = filterIntInput(raw).take(4) },
                onUnitSelect = { intervalUnit = it }
            )
            RoutineTimeSlotsSection(
                timeSlots = timeSlots,
                cfg = cfg,
                onEditSlot = { index ->
                    addingNewTime = false
                    editingTimeIndex = index
                },
                onRemoveSlot = { index ->
                    if (timeSlots.size > 1) {
                        timeSlots = timeSlots.filterIndexed { i, _ -> i != index }
                    }
                },
                onAddSlot = {
                    if (timeSlots.size < MAX_DAILY_TIME_SLOTS) {
                        addingNewTime = true
                        editingTimeIndex = null
                    }
                }
            )
            RoutineDateSelectorRow(
                startDate = startDate,
                cfg = cfg,
                onOpenPicker = { showDatePicker = true }
            )
            OutlinedTextField(
                value = note,
                onValueChange = { note = it },
                label = { Text(stringResource(R.string.routine_field_note)) },
                minLines = 2,
                maxLines = 4,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }

    RoutineFormChoicePickers(
        activePicker = activePicker,
        availableCategories = availableCategories,
        selectedCategory = category,
        sectorProjects = sectorProjects,
        selectedProjectId = projectId,
        onSelectCategory = { category = it },
        onSelectProject = { projectId = it },
        onDismiss = { activePicker = RoutineFormPicker.NONE }
    )

    RoutineFormPickersHost(
        showDatePicker = showDatePicker,
        startDate = startDate,
        addingNewTime = addingNewTime,
        editingTimeIndex = editingTimeIndex,
        timeSlots = timeSlots,
        cfg = cfg,
        onDateSelected = { picked ->
            startDate = picked
            showDatePicker = false
        },
        onDismissDatePicker = { showDatePicker = false },
        onTimePicked = { updatedSlots ->
            timeSlots = updatedSlots
            addingNewTime = false
            editingTimeIndex = null
        },
        onDismissTimePicker = {
            addingNewTime = false
            editingTimeIndex = null
        }
    )
}

@Composable
private fun RoutineScopeSelectors(
    lockedProject: Project?,
    sector: ProjectModuleType,
    category: CareRoutineCategory,
    hasProjects: Boolean,
    selectedProjectName: String?,
    onSelectSector: (ProjectModuleType) -> Unit,
    onOpenCategoryPicker: () -> Unit,
    onOpenProjectPicker: () -> Unit
) {
    if (lockedProject == null) {
        RoutineSectorStrip(selectedSector = sector, onSelect = onSelectSector)
    }
    RoutinePickerFieldRow(
        label = stringResource(R.string.routine_field_category),
        value = stringResource(category.labelRes()),
        icon = Icons.Rounded.Category,
        onClick = onOpenCategoryPicker
    )
    if (lockedProject == null && hasProjects) {
        RoutinePickerFieldRow(
            label = stringResource(R.string.routine_field_project),
            value = selectedProjectName ?: stringResource(R.string.routine_project_all),
            icon = Icons.Rounded.Folder,
            onClick = onOpenProjectPicker
        )
    }
}

@Composable
private fun RoutineSectionLabel(text: String) {
    Text(
        text = text,
        style = FarmTheme.typography.label,
        color = FarmTheme.colors.inkMuted
    )
}

@Composable
private fun RoutineSectorStrip(selectedSector: ProjectModuleType, onSelect: (ProjectModuleType) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs)) {
        RoutineSectionLabel(stringResource(R.string.routine_field_sector))
        LazyRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs)
        ) {
            items(ProjectModuleType.entries, key = { it.name }) { mod ->
                val accent = FarmTheme.projectAccent(mod)
                FilterChip(
                    selected = mod == selectedSector,
                    onClick = { onSelect(mod) },
                    leadingIcon = { ProjectGlyph(type = mod, size = 16.dp) },
                    label = { Text(stringResource(mod.sectorLabelRes())) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = accent.accentSoft,
                        selectedLabelColor = accent.accentStrong
                    ),
                    border = BorderStroke(
                        FarmTheme.spacing.hairline,
                        if (mod == selectedSector) accent.accent else FarmTheme.colors.line
                    )
                )
            }
        }
    }
}

@Composable
private fun RoutinePickerFieldRow(
    label: String,
    value: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit
) {
    OutlinedCard(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = FarmTheme.spacing.minTouchTarget)
            .clickable(role = Role.Button, onClick = onClick),
        shape = FarmTheme.shapes.input,
        border = BorderStroke(1.dp, FarmTheme.colors.line)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = FarmTheme.spacing.md, vertical = FarmTheme.spacing.sm),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(FarmTheme.spacing.sm)
        ) {
            Icon(imageVector = icon, contentDescription = null, tint = FarmTheme.colors.brand)
            Column(modifier = Modifier.weight(1f)) {
                Text(text = label, style = FarmTheme.typography.caption, color = FarmTheme.colors.inkMuted)
                Text(text = value, style = FarmTheme.typography.body, color = FarmTheme.colors.ink)
            }
            Icon(
                imageVector = Icons.Rounded.KeyboardArrowDown,
                contentDescription = null,
                tint = FarmTheme.colors.inkMuted
            )
        }
    }
}

@Composable
private fun RoutineIntervalSection(
    intervalText: String,
    isIntervalError: Boolean,
    intervalUnit: RoutineIntervalUnit,
    onIntervalChange: (String) -> Unit,
    onUnitSelect: (RoutineIntervalUnit) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs)) {
        RoutineSectionLabel(stringResource(R.string.routine_field_interval_every))
        OutlinedTextField(
            value = intervalText,
            onValueChange = onIntervalChange,
            label = { Text(stringResource(R.string.routine_field_interval_num)) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true,
            isError = isIntervalError,
            modifier = Modifier.fillMaxWidth()
        )
        LazyRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs)
        ) {
            items(RoutineIntervalUnit.entries, key = { it.name }) { unit ->
                FilterChip(
                    selected = unit == intervalUnit,
                    onClick = { onUnitSelect(unit) },
                    label = { Text(stringResource(unit.labelRes())) },
                    border = BorderStroke(FarmTheme.spacing.hairline, FarmTheme.colors.line)
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RoutineTimeSlotsSection(
    timeSlots: List<Pair<Int, Int>>,
    cfg: FormatConfig,
    onEditSlot: (Int) -> Unit,
    onRemoveSlot: (Int) -> Unit,
    onAddSlot: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs)) {
        RoutineSectionLabel(stringResource(R.string.routine_field_times))
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs),
            verticalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs)
        ) {
            timeSlots.forEachIndexed { index, (h, m) ->
                FilterChip(
                    selected = true,
                    onClick = { onEditSlot(index) },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.Schedule,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    label = { Text(AppFormatter.formatTime(h, m, cfg)) },
                    trailingIcon = if (timeSlots.size > 1) {
                        {
                            IconButton(
                                onClick = { onRemoveSlot(index) },
                                modifier = Modifier.size(20.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = stringResource(R.string.action_delete),
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        }
                    } else {
                        null
                    },
                    border = BorderStroke(FarmTheme.spacing.hairline, FarmTheme.colors.brand)
                )
            }
            if (timeSlots.size < MAX_DAILY_TIME_SLOTS) {
                AssistChip(
                    onClick = onAddSlot,
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    label = { Text(stringResource(R.string.routine_add_time_cta)) }
                )
            }
        }
    }
}

@Composable
private fun RoutineDateSelectorRow(startDate: LocalDate, cfg: FormatConfig, onOpenPicker: () -> Unit) {
    val label = stringResource(
        R.string.routine_start_date_fmt,
        AppFormatter.formatDate(startDate, cfg, DateStyle.MEDIUM)
    )
    OutlinedCard(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = FarmTheme.spacing.minTouchTarget)
            .clickable(role = Role.Button, onClick = onOpenPicker),
        shape = FarmTheme.shapes.input,
        border = BorderStroke(1.dp, FarmTheme.colors.line)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = FarmTheme.spacing.md, vertical = FarmTheme.spacing.sm),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(FarmTheme.spacing.sm)
        ) {
            Icon(
                imageVector = Icons.Rounded.CalendarToday,
                contentDescription = null,
                tint = FarmTheme.colors.brand
            )
            Text(
                text = label,
                style = FarmTheme.typography.body,
                color = FarmTheme.colors.ink
            )
        }
    }
}

@Composable
private fun RoutineFormChoicePickers(
    activePicker: RoutineFormPicker,
    availableCategories: List<CareRoutineCategory>,
    selectedCategory: CareRoutineCategory,
    sectorProjects: List<Project>,
    selectedProjectId: String?,
    onSelectCategory: (CareRoutineCategory) -> Unit,
    onSelectProject: (String?) -> Unit,
    onDismiss: () -> Unit
) {
    when (activePicker) {
        RoutineFormPicker.NONE -> Unit

        RoutineFormPicker.CATEGORY -> ChoiceSheet(
            title = stringResource(R.string.routine_field_category),
            options = availableCategories.map { cat ->
                ChoiceOption(value = cat, title = stringResource(cat.labelRes()))
            },
            selectedValue = selectedCategory,
            onSelect = {
                onSelectCategory(it)
                onDismiss()
            },
            onDismiss = onDismiss
        )

        RoutineFormPicker.PROJECT -> {
            val allOption = ChoiceOption<String?>(
                value = null,
                title = stringResource(R.string.routine_project_all)
            )
            val options = sectorProjects.map { proj ->
                ChoiceOption<String?>(value = proj.id, title = proj.name)
            }
            ChoiceSheet(
                title = stringResource(R.string.routine_field_project),
                options = listOf(allOption) + options,
                selectedValue = selectedProjectId,
                onSelect = {
                    onSelectProject(it)
                    onDismiss()
                },
                onDismiss = onDismiss
            )
        }
    }
}

@Composable
private fun RoutineFormPickersHost(
    showDatePicker: Boolean,
    startDate: LocalDate,
    addingNewTime: Boolean,
    editingTimeIndex: Int?,
    timeSlots: List<Pair<Int, Int>>,
    cfg: FormatConfig,
    onDateSelected: (LocalDate) -> Unit,
    onDismissDatePicker: () -> Unit,
    onTimePicked: (List<Pair<Int, Int>>) -> Unit,
    onDismissTimePicker: () -> Unit
) {
    if (showDatePicker) {
        DatePickerSheet(
            title = stringResource(R.string.routine_pick_start_date),
            initialDate = startDate,
            onDateSelected = onDateSelected,
            onDismiss = onDismissDatePicker,
            config = cfg
        )
    }

    if (addingNewTime || editingTimeIndex != null) {
        val currentSlot = editingTimeIndex?.let { timeSlots.getOrNull(it) } ?: (14 to 0)
        TimePickerSheet(
            title = stringResource(R.string.routine_pick_time_title),
            initialHour = currentSlot.first,
            initialMinute = currentSlot.second,
            config = cfg,
            onTimeSelected = { h, m ->
                val updated = if (editingTimeIndex != null) {
                    timeSlots.mapIndexed { idx, old -> if (idx == editingTimeIndex) h to m else old }
                } else {
                    timeSlots + (h to m)
                }
                onTimePicked(updated.distinct().sortedWith(compareBy({ it.first }, { it.second })))
            },
            onDismiss = onDismissTimePicker
        )
    }
}
