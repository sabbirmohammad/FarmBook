package com.farmbook.app.feature.reports

import android.content.Intent
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.farmbook.app.core.designsystem.component.ChartPeriod
import com.farmbook.app.data.reports.FarmReportExporter
import com.farmbook.app.domain.formulas.CropFormulas
import com.farmbook.app.domain.formulas.FishFormulas
import com.farmbook.app.domain.formulas.PoultryFormulas
import com.farmbook.app.domain.formulas.ReportBuilder
import com.farmbook.app.domain.model.PondCycleStatus
import com.farmbook.app.domain.model.Project
import com.farmbook.app.domain.model.ReportDocument
import com.farmbook.app.domain.model.ReportTemplate
import com.farmbook.app.domain.repository.FarmModuleRepositories
import com.farmbook.app.domain.repository.FarmRepository
import com.farmbook.app.domain.repository.FinanceRepository
import com.farmbook.app.domain.repository.LabourInventoryRepository
import com.farmbook.app.domain.repository.UserPreferencesRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import java.io.File
import java.time.LocalDate
import javax.inject.Inject
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class ReportsUiState(
    val isLoading: Boolean = true,
    val selectedTemplate: ReportTemplate = ReportTemplate.PROJECT_PNL,
    val projects: List<Project> = emptyList(),
    val selectedProjectId: String? = null,
    val selectedPeriod: ChartPeriod = ChartPeriod.D30,
    val document: ReportDocument? = null,
    val lastExportedFile: File? = null,
    val lastMimeType: String = "application/pdf"
)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class ReportsViewModel @Inject constructor(
    private val farmRepository: FarmRepository,
    private val financeRepository: FinanceRepository,
    private val labourInventoryRepository: LabourInventoryRepository,
    private val modules: FarmModuleRepositories,
    private val preferencesRepository: UserPreferencesRepository,
    private val exporter: FarmReportExporter
) : ViewModel() {

    private val templateFlow = MutableStateFlow(ReportTemplate.PROJECT_PNL)
    private val projectIdFlow = MutableStateFlow<String?>(null)
    private val periodFlow = MutableStateFlow(ChartPeriod.D30)
    private val exportStateFlow = MutableStateFlow<Pair<File?, String>>(null to "application/pdf")

    val uiState: StateFlow<ReportsUiState> = combine(
        templateFlow,
        projectIdFlow,
        periodFlow,
        farmRepository.observeAllProjects(),
        exportStateFlow
    ) { template, projectId, period, projects, exportInfo ->
        val resolvedProject = projects.firstOrNull { it.id == projectId } ?: projects.firstOrNull()
        val doc = buildReport(template, resolvedProject, period)
        ReportsUiState(
            isLoading = false,
            selectedTemplate = template,
            projects = projects,
            selectedProjectId = projectId ?: resolvedProject?.id,
            selectedPeriod = period,
            document = doc,
            lastExportedFile = exportInfo.first,
            lastMimeType = exportInfo.second
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = ReportsUiState(isLoading = true)
    )

    fun selectTemplate(template: ReportTemplate) {
        templateFlow.value = template
    }

    fun selectProject(projectId: String?) {
        projectIdFlow.value = projectId
    }

    fun selectPeriod(period: ChartPeriod) {
        periodFlow.value = period
    }

    fun exportPdf(onComplete: (String) -> Unit) {
        val doc = uiState.value.document ?: return
        viewModelScope.launch {
            val file = exporter.exportPdf(doc)
            exportStateFlow.value = file to "application/pdf"
            onComplete(file.name)
        }
    }

    fun exportCsv(onComplete: (String) -> Unit) {
        val doc = uiState.value.document ?: return
        viewModelScope.launch {
            val file = exporter.exportCsv(doc)
            exportStateFlow.value = file to "text/csv"
            onComplete(file.name)
        }
    }

    fun createShareIntent(chooserTitle: String): Intent? {
        val file = uiState.value.lastExportedFile ?: return null
        return exporter.buildShareIntent(file, uiState.value.lastMimeType, chooserTitle)
    }

    private suspend fun buildReport(template: ReportTemplate, project: Project?, period: ChartPeriod): ReportDocument {
        val today = LocalDate.now()
        val from = startDateForPeriod(period, today)
        val periodLabel = "$from – $today"
        val prefs = preferencesRepository.preferences.first()
        val projId = project?.id.orEmpty()
        val projName = project?.name ?: "All farm"

        return when (template) {
            ReportTemplate.PROJECT_PNL -> buildPnlReport(
                project,
                projId,
                projName,
                periodLabel,
                from,
                today,
                prefs.currencyCode
            )

            ReportTemplate.ANIMAL_GROWTH -> buildAnimalReport(projId, projName, periodLabel)

            ReportTemplate.BATCH_CLOSING -> buildBatchReport(projId, projName, periodLabel, today)

            ReportTemplate.POND_CYCLE -> buildPondReport(projId, projName, periodLabel)

            ReportTemplate.CROP_SEASON -> buildCropReport(
                projId,
                projName,
                periodLabel,
                today,
                prefs.areaUnit,
                prefs.currencyCode
            )

            ReportTemplate.LABOUR_SHEET -> buildLabourReport(periodLabel, from, today, prefs.currencyCode)
        }
    }

    private fun startDateForPeriod(period: ChartPeriod, today: LocalDate): LocalDate = when (period) {
        ChartPeriod.D7 -> today.minusDays(7)
        ChartPeriod.D30 -> today.minusDays(30)
        ChartPeriod.D90 -> today.minusDays(90)
        ChartPeriod.Y1 -> today.minusYears(1)
        ChartPeriod.ALL -> LocalDate.of(2000, 1, 1)
    }

    private suspend fun buildPnlReport(
        project: Project?,
        projId: String,
        projName: String,
        periodLabel: String,
        from: LocalDate,
        today: LocalDate,
        currency: String
    ): ReportDocument {
        val entries = if (project == null) {
            financeRepository.observeAllEntries().first()
        } else {
            financeRepository.observeProjectEntries(projId).first()
        }.filter { !it.date.isBefore(from) && !it.date.isAfter(today) }
        return ReportBuilder.buildProjectPnlReport(projName, periodLabel, entries, currency)
    }

    private suspend fun buildAnimalReport(projId: String, projName: String, periodLabel: String): ReportDocument {
        val animals = modules.cow.observeAnimals(projId).first()
        val weights = modules.cow.observeProjectWeights(projId).first()
        return ReportBuilder.buildAnimalGrowthReport(projName, periodLabel, animals, weights)
    }

    private suspend fun buildLabourReport(
        periodLabel: String,
        from: LocalDate,
        today: LocalDate,
        currency: String
    ): ReportDocument = ReportBuilder.buildLabourSheetReport(
        periodLabel = periodLabel,
        from = from,
        to = today,
        workers = labourInventoryRepository.observeAllWorkers().first(),
        attendances = labourInventoryRepository.observeAllAttendance().first(),
        payments = labourInventoryRepository.observeAllWagePayments().first(),
        currencyCode = currency
    )

    private suspend fun buildBatchReport(
        projId: String,
        projName: String,
        periodLabel: String,
        today: LocalDate
    ): ReportDocument {
        val batches = modules.poultry.observeBatches(projId).first()
        val dailies = modules.poultry.observeProjectDailies(projId).first().groupBy { it.batchId }
        val weighings = modules.poultry.observeProjectWeighings(projId).first().groupBy { it.batchId }
        val eggs = modules.poultryCare.observeProjectEggRecords(projId).first().groupBy { it.batchId }
        val snaps = batches.map { b ->
            PoultryFormulas.computeBatchSnapshot(
                b,
                dailies[b.id].orEmpty(),
                weighings[b.id].orEmpty(),
                eggs[b.id].orEmpty(),
                today
            )
        }
        return ReportBuilder.buildBatchClosingReport(projName, periodLabel, snaps)
    }

    private suspend fun buildPondReport(projId: String, projName: String, periodLabel: String): ReportDocument {
        val ponds = modules.fish.observePonds(projId).first()
        val cycles = modules.fish.observeProjectCycles(projId).first()
        val stockings = modules.fish.observeProjectStockings(projId).first()
        val samplings = modules.fish.observeProjectSamplings(projId).first()
        val feeds = modules.fishCare.observeProjectFeedLogs(projId).first()
        val harvests = modules.fishCare.observeProjectHarvests(projId).first()
        val events = modules.fishCare.observeProjectEvents(projId).first()
        val water = modules.fishCare.observeProjectWaterQualities(projId).first()
        val snaps = ponds.map { p ->
            val cy = cycles.firstOrNull { it.pondId == p.id && it.status == PondCycleStatus.ACTIVE }
                ?: cycles.firstOrNull { it.pondId == p.id }
            val cId = cy?.id
            FishFormulas.computePondSnapshot(
                pond = p,
                cycle = cy,
                stockings = stockings.filter { it.cycleId == cId },
                samplings = samplings.filter { it.cycleId == cId },
                feedLogs = feeds.filter { it.cycleId == cId },
                harvests = harvests.filter { it.cycleId == cId },
                events = events.filter { it.cycleId == cId },
                latestWater = water.filter { it.pondId == p.id }.maxByOrNull { it.dateTimeMillis }
            )
        }
        return ReportBuilder.buildPondCycleReport(projName, periodLabel, snaps)
    }

    private suspend fun buildCropReport(
        projId: String,
        projName: String,
        periodLabel: String,
        today: LocalDate,
        areaUnit: com.farmbook.app.core.common.units.AreaUnit,
        currencyCode: String
    ): ReportDocument {
        val plots = modules.crop.observePlots(projId).first().associateBy { it.id }
        val cycles = modules.crop.observeProjectCycles(projId).first()
        val acts = modules.crop.observeProjectActivities(projId).first().groupBy { it.cycleId }
        val harvests = modules.cropCare.observeProjectHarvests(projId).first().groupBy { it.cycleId }
        val summaries = cycles.mapNotNull { cy ->
            val plot = plots[cy.plotId] ?: return@mapNotNull null
            CropFormulas.computeCycleSummary(
                cycle = cy,
                plot = plot,
                activities = acts[cy.id].orEmpty(),
                harvests = harvests[cy.id].orEmpty(),
                asOf = today,
                displayAreaUnit = areaUnit
            )
        }
        return ReportBuilder.buildCropSeasonReport(projName, periodLabel, summaries, areaUnit, currencyCode)
    }
}
