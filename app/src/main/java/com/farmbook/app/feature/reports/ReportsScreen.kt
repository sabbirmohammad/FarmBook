package com.farmbook.app.feature.reports

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.DateRange
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.farmbook.app.R
import com.farmbook.app.core.common.format.DisplayCurrency
import com.farmbook.app.core.designsystem.component.ChartPeriod
import com.farmbook.app.core.designsystem.component.ChoiceOption
import com.farmbook.app.core.designsystem.component.ChoiceSheet
import com.farmbook.app.core.designsystem.component.FarmCard
import com.farmbook.app.core.designsystem.component.FarmSnackbarHost
import com.farmbook.app.core.designsystem.component.FarmSnackbarTone
import com.farmbook.app.core.designsystem.component.FilterDropdownPill
import com.farmbook.app.core.designsystem.component.FxRateSheet
import com.farmbook.app.core.designsystem.component.PrimaryButton
import com.farmbook.app.core.designsystem.component.SecondaryButton
import com.farmbook.app.core.designsystem.component.UsdRateBanner
import com.farmbook.app.core.designsystem.component.rememberFarmSnackbarState
import com.farmbook.app.core.designsystem.theme.FarmTheme
import com.farmbook.app.domain.model.ReportDocument
import com.farmbook.app.domain.model.ReportTemplate
import kotlinx.coroutines.launch

private enum class ReportFilterPicker {
    NONE,
    TEMPLATE,
    PROJECT,
    PERIOD
}

private fun templateLabelRes(template: ReportTemplate): Int = when (template) {
    ReportTemplate.PROJECT_PNL -> R.string.reports_tpl_pnl
    ReportTemplate.ANIMAL_GROWTH -> R.string.reports_tpl_animal
    ReportTemplate.BATCH_CLOSING -> R.string.reports_tpl_batch
    ReportTemplate.POND_CYCLE -> R.string.reports_tpl_pond
    ReportTemplate.CROP_SEASON -> R.string.reports_tpl_crop
    ReportTemplate.LABOUR_SHEET -> R.string.reports_tpl_labour
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReportsRoute(
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: ReportsViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    val snackbarState = rememberFarmSnackbarState()
    val context = LocalContext.current
    val resources = LocalResources.current
    val shareTitle = stringResource(R.string.reports_share)
    var showFxSheet by remember { mutableStateOf(false) }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = FarmTheme.colors.bg,
        snackbarHost = { FarmSnackbarHost(snackbarState) },
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.reports_title), style = FarmTheme.typography.screenTitle) },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(
                            Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(R.string.action_back)
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = FarmTheme.colors.surface)
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .background(FarmTheme.colors.bg)
                .padding(innerPadding),
            contentPadding = PaddingValues(FarmTheme.spacing.screenPadding),
            verticalArrangement = Arrangement.spacedBy(FarmTheme.spacing.sm)
        ) {
            if (state.displayCurrency == DisplayCurrency.USD) {
                item(key = "report_usd_banner") {
                    UsdRateBanner(
                        usdToBdtRate = state.usdToBdtRate,
                        updatedAtMillis = state.usdRateUpdatedAtMillis,
                        onEditClick = { showFxSheet = true }
                    )
                }
            }
            item(key = "report_filters") {
                ReportFiltersCard(state = state, viewModel = viewModel)
            }
            item(key = "report_actions") {
                Row(horizontalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs)) {
                    PrimaryButton(
                        text = stringResource(R.string.reports_export_pdf),
                        onClick = {
                            viewModel.exportPdf { name ->
                                scope.launch {
                                    snackbarState.show(
                                        resources.getString(R.string.reports_exported_fmt, name),
                                        FarmSnackbarTone.SUCCESS
                                    )
                                }
                            }
                        },
                        modifier = Modifier.weight(1f)
                    )
                    SecondaryButton(
                        text = stringResource(R.string.reports_export_csv),
                        onClick = {
                            viewModel.exportCsv { name ->
                                scope.launch {
                                    snackbarState.show(
                                        resources.getString(R.string.reports_exported_fmt, name),
                                        FarmSnackbarTone.SUCCESS
                                    )
                                }
                            }
                        },
                        modifier = Modifier.weight(1f)
                    )
                }
                if (state.lastExportedFile != null) {
                    Spacer(modifier = Modifier.height(FarmTheme.spacing.xs))
                    SecondaryButton(
                        text = shareTitle,
                        onClick = {
                            viewModel.createShareIntent(shareTitle)?.let { context.startActivity(it) }
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
            state.document?.let { doc ->
                item(key = "report_preview_header") {
                    ReportPreviewHeaderCard(doc = doc)
                }
                items(doc.rows.take(50)) { row ->
                    FarmCard {
                        Text(
                            text = row.joinToString(" · "),
                            style = FarmTheme.typography.numericLabel,
                            color = FarmTheme.colors.ink,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }

    if (showFxSheet) {
        FxRateSheet(
            currentRate = state.usdToBdtRate,
            onSaveRate = { rate -> viewModel.updateUsdRate(rate) },
            onDismiss = { showFxSheet = false }
        )
    }
}

@Composable
private fun ReportFiltersCard(state: ReportsUiState, viewModel: ReportsViewModel) {
    var activePicker by remember { mutableStateOf(ReportFilterPicker.NONE) }
    val selectedProjName = state.projects.firstOrNull { it.id == state.selectedProjectId }?.name
        ?: stringResource(R.string.missing_value_dash)
    val templateName = stringResource(templateLabelRes(state.selectedTemplate))
    val periodName = stringResource(state.selectedPeriod.labelRes)

    LazyRow(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("report_filter_pills"),
        horizontalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs)
    ) {
        item(key = "pill_template") {
            FilterDropdownPill(
                label = stringResource(R.string.reports_filter_template_fmt, templateName),
                active = true,
                onClick = { activePicker = ReportFilterPicker.TEMPLATE },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Rounded.Description,
                        contentDescription = null,
                        tint = FarmTheme.colors.brand,
                        modifier = Modifier.sizeIn(maxWidth = 16.dp, maxHeight = 16.dp)
                    )
                }
            )
        }
        if (state.projects.isNotEmpty()) {
            item(key = "pill_project") {
                FilterDropdownPill(
                    label = stringResource(R.string.filter_project_fmt, selectedProjName),
                    active = true,
                    onClick = { activePicker = ReportFilterPicker.PROJECT },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.Folder,
                            contentDescription = null,
                            tint = FarmTheme.colors.brand,
                            modifier = Modifier.sizeIn(maxWidth = 16.dp, maxHeight = 16.dp)
                        )
                    }
                )
            }
        }
        item(key = "pill_period") {
            FilterDropdownPill(
                label = stringResource(R.string.filter_period_fmt, periodName),
                active = state.selectedPeriod != ChartPeriod.D30,
                onClick = { activePicker = ReportFilterPicker.PERIOD },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Rounded.DateRange,
                        contentDescription = null,
                        tint = if (state.selectedPeriod != ChartPeriod.D30) {
                            FarmTheme.colors.brand
                        } else {
                            FarmTheme.colors.inkMuted
                        },
                        modifier = Modifier.sizeIn(maxWidth = 16.dp, maxHeight = 16.dp)
                    )
                }
            )
        }
    }

    ReportFilterPickerHost(
        activePicker = activePicker,
        state = state,
        onSelectTemplate = viewModel::selectTemplate,
        onSelectProject = viewModel::selectProject,
        onSelectPeriod = viewModel::selectPeriod,
        onDismiss = { activePicker = ReportFilterPicker.NONE }
    )
}

@Composable
private fun ReportFilterPickerHost(
    activePicker: ReportFilterPicker,
    state: ReportsUiState,
    onSelectTemplate: (ReportTemplate) -> Unit,
    onSelectProject: (String) -> Unit,
    onSelectPeriod: (ChartPeriod) -> Unit,
    onDismiss: () -> Unit
) {
    when (activePicker) {
        ReportFilterPicker.NONE -> Unit

        ReportFilterPicker.TEMPLATE -> ChoiceSheet(
            title = stringResource(R.string.reports_select_template_title),
            options = ReportTemplate.entries.map { tpl ->
                ChoiceOption(value = tpl, title = stringResource(templateLabelRes(tpl)))
            },
            selectedValue = state.selectedTemplate,
            onSelect = {
                onSelectTemplate(it)
                onDismiss()
            },
            onDismiss = onDismiss
        )

        ReportFilterPicker.PROJECT -> ChoiceSheet(
            title = stringResource(R.string.money_select_project_title),
            options = state.projects.map { proj -> ChoiceOption(value = proj.id, title = proj.name) },
            selectedValue = state.selectedProjectId,
            onSelect = { id ->
                onSelectProject(id)
                onDismiss()
            },
            onDismiss = onDismiss
        )

        ReportFilterPicker.PERIOD -> ChoiceSheet(
            title = stringResource(R.string.money_select_period_title),
            options = ChartPeriod.entries.map { period ->
                ChoiceOption(value = period, title = stringResource(period.labelRes))
            },
            selectedValue = state.selectedPeriod,
            onSelect = {
                onSelectPeriod(it)
                onDismiss()
            },
            onDismiss = onDismiss
        )
    }
}

@Composable
private fun ReportPreviewHeaderCard(doc: ReportDocument) {
    FarmCard {
        Text(doc.title, style = FarmTheme.typography.sectionTitle)
        Text(doc.subtitle, style = FarmTheme.typography.label, color = FarmTheme.colors.inkMuted)
        doc.fxRateNote?.let { note ->
            Text(note, style = FarmTheme.typography.caption, color = FarmTheme.colors.brand)
        }
        Spacer(modifier = Modifier.height(FarmTheme.spacing.xs))
        Text(
            doc.headers.joinToString(" · "),
            style = FarmTheme.typography.caption,
            color = FarmTheme.colors.brand
        )
        if (doc.rows.isEmpty()) {
            Spacer(modifier = Modifier.height(FarmTheme.spacing.xs))
            Text(
                stringResource(R.string.reports_empty_rows),
                style = FarmTheme.typography.body,
                color = FarmTheme.colors.inkMuted
            )
        }
        if (doc.summaryLines.isNotEmpty()) {
            Spacer(modifier = Modifier.height(FarmTheme.spacing.xs))
            HorizontalDivider(color = FarmTheme.colors.line)
            Spacer(modifier = Modifier.height(FarmTheme.spacing.xs))
            doc.summaryLines.forEach { line ->
                Text(line, style = FarmTheme.typography.numericBody, color = FarmTheme.colors.ink)
            }
        }
    }
}
