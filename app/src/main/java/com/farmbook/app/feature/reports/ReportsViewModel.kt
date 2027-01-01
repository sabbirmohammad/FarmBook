package com.farmbook.app.feature.reports

import android.content.Context
import android.content.Intent
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.farmbook.app.R
import com.farmbook.app.core.common.format.AppFormatter
import com.farmbook.app.core.common.format.DateStyle
import com.farmbook.app.core.common.format.DisplayCurrency
import com.farmbook.app.core.common.format.FormatConfig
import com.farmbook.app.core.common.units.AreaUnit
import com.farmbook.app.core.designsystem.component.ChartPeriod
import com.farmbook.app.data.reports.FarmReportExporter
import com.farmbook.app.domain.formulas.CropFormulas
import com.farmbook.app.domain.formulas.FinanceAnalyticsFormulas
import com.farmbook.app.domain.formulas.FinanceEngineFormulas
import com.farmbook.app.domain.formulas.FishFormulas
import com.farmbook.app.domain.formulas.PoultryFormulas
import com.farmbook.app.domain.formulas.ReportBuilder
import com.farmbook.app.domain.model.PondCycleStatus
import com.farmbook.app.domain.model.Project
import com.farmbook.app.domain.model.ReportDocument
import com.farmbook.app.domain.model.ReportLabels
import com.farmbook.app.domain.model.ReportTemplate
import com.farmbook.app.domain.model.WeightMethod
import com.farmbook.app.domain.repository.FarmModuleRepositories
import com.farmbook.app.domain.repository.FarmRepository
import com.farmbook.app.domain.repository.FinanceRepository
import com.farmbook.app.domain.repository.LabourInventoryRepository
import com.farmbook.app.domain.repository.UserPreferences
import com.farmbook.app.domain.repository.UserPreferencesRepository
import com.farmbook.app.feature.common.labelRes
import com.farmbook.app.feature.common.matchBreedRes
import com.farmbook.app.feature.common.matchCropSeasonRes
import com.farmbook.app.feature.common.matchFishSpeciesRes
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import java.time.LocalDate
import javax.inject.Inject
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
    val lastMimeType: String = "application/pdf",
    val displayCurrency: DisplayCurrency = DisplayCurrency.BDT,
    val usdToBdtRate: Double? = null,
    val usdRateUpdatedAtMillis: Long? = null
)

private data class ReportFilterBundle(val template: ReportTemplate, val projectId: String?, val period: ChartPeriod)

@HiltViewModel
class ReportsViewModel @Inject constructor(
    private val farmRepository: FarmRepository,
    private val financeRepository: FinanceRepository,
    private val labourInventoryRepository: LabourInventoryRepository,
    private val modules: FarmModuleRepositories,
    private val preferencesRepository: UserPreferencesRepository,
    private val exporter: FarmReportExporter,
    @ApplicationContext private val appContext: Context
) : ViewModel() {

    private val templateFlow = MutableStateFlow(ReportTemplate.PROJECT_PNL)
    private val projectIdFlow = MutableStateFlow<String?>(null)
    private val periodFlow = MutableStateFlow(ChartPeriod.D30)
    private val exportStateFlow = MutableStateFlow<Pair<File?, String>>(null to "application/pdf")

    private val filtersFlow = combine(templateFlow, projectIdFlow, periodFlow) { template, projectId, period ->
        ReportFilterBundle(template, projectId, period)
    }

    val uiState: StateFlow<ReportsUiState> = combine(
        filtersFlow,
        farmRepository.observeAllProjects(),
        exportStateFlow,
        preferencesRepository.preferences
    ) { filters, projects, exportInfo, prefs ->
        val resolvedProject = projects.firstOrNull { it.id == filters.projectId } ?: projects.firstOrNull()
        val doc = buildReport(filters.template, resolvedProject, filters.period, prefs)
        ReportsUiState(
            isLoading = false,
            selectedTemplate = filters.template,
            projects = projects,
            selectedProjectId = filters.projectId ?: resolvedProject?.id,
            selectedPeriod = filters.period,
            document = doc,
            lastExportedFile = exportInfo.first,
            lastMimeType = exportInfo.second,
            displayCurrency = prefs.displayCurrency,
            usdToBdtRate = prefs.usdToBdtRate,
            usdRateUpdatedAtMillis = prefs.usdRateUpdatedAtMillis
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

    fun updateUsdRate(rate: Double) {
        viewModelScope.launch {
            preferencesRepository.setDisplayCurrencyAndRate(
                currency = DisplayCurrency.USD,
                usdToBdtRate = rate,
                updatedAtMillis = System.currentTimeMillis()
            )
        }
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

    private suspend fun buildReport(
        template: ReportTemplate,
        project: Project?,
        period: ChartPeriod,
        prefs: UserPreferences
    ): ReportDocument {
        val today = LocalDate.now()
        val from = startDateForPeriod(period, today)
        val isBangla = appContext.resources.configuration.locales[0]?.language == "bn"
        val fmtCfg = prefs.toFormatConfig(isBangla)
        val periodLabel = "${AppFormatter.formatDate(from, fmtCfg)} – ${AppFormatter.formatDate(today, fmtCfg)}"
        val projId = project?.id.orEmpty()
        val projName = project?.name ?: appContext.getString(R.string.reports_all_projects)
        val labels = buildReportLabels(prefs, fmtCfg)

        return when (template) {
            ReportTemplate.PROJECT_PNL -> buildPnlReport(
                project,
                projId,
                projName,
                periodLabel,
                from,
                today,
                fmtCfg,
                labels
            )

            ReportTemplate.ANIMAL_GROWTH -> buildAnimalReport(projId, projName, periodLabel, prefs, fmtCfg, labels)

            ReportTemplate.BATCH_CLOSING -> buildBatchReport(projId, projName, periodLabel, today, fmtCfg, labels)

            ReportTemplate.POND_CYCLE -> buildPondReport(projId, projName, periodLabel, prefs, fmtCfg, labels)

            ReportTemplate.CROP_SEASON -> buildCropReport(projId, projName, periodLabel, today, prefs, fmtCfg, labels)

            ReportTemplate.LABOUR_SHEET -> buildLabourReport(periodLabel, from, today, fmtCfg, labels)
        }
    }

    private fun buildReportLabels(prefs: UserPreferences, cfg: FormatConfig): ReportLabels {
        val fxNote = when {
            prefs.displayCurrency == DisplayCurrency.BDT ->
                appContext.getString(R.string.reports_currency_bdt_note)

            prefs.usdToBdtRate != null && prefs.usdToBdtRate > 0.0 -> {
                val rateStr = AppFormatter.formatNumber(prefs.usdToBdtRate, decimals = 2, config = cfg)
                val dateStr = AppFormatter.formatDateMillis(prefs.usdRateUpdatedAtMillis, cfg, DateStyle.MEDIUM)
                appContext.getString(R.string.fx_rate_banner_fmt, rateStr, dateStr)
            }

            else -> appContext.getString(R.string.reports_currency_usd_unset_note)
        }
        return ReportLabels(
            titlePnlTemplate = { appContext.getString(R.string.reports_title_pnl_fmt, it) },
            titleAnimalTemplate = { appContext.getString(R.string.reports_title_animal_fmt, it) },
            titleBatchTemplate = { appContext.getString(R.string.reports_title_batch_fmt, it) },
            titlePondTemplate = { appContext.getString(R.string.reports_title_pond_fmt, it) },
            titleCropTemplate = { appContext.getString(R.string.reports_title_crop_fmt, it) },
            titleLabour = appContext.getString(R.string.reports_title_labour),
            pnlHeaders = headers(
                R.string.reports_hdr_date,
                R.string.reports_hdr_kind,
                R.string.reports_hdr_category,
                R.string.reports_hdr_note,
                R.string.reports_hdr_amount
            ),
            animalHeaders = headers(
                R.string.reports_hdr_tag,
                R.string.reports_hdr_name_breed,
                R.string.reports_hdr_mode,
                R.string.reports_hdr_latest_weight,
                R.string.reports_hdr_method,
                R.string.reports_hdr_adg
            ),
            batchHeaders = headers(
                R.string.reports_hdr_batch,
                R.string.reports_hdr_strain,
                R.string.reports_hdr_age,
                R.string.reports_hdr_alive_placed,
                R.string.reports_hdr_livability,
                R.string.reports_hdr_fcr,
                R.string.reports_hdr_epef
            ),
            pondHeaders = headers(
                R.string.reports_hdr_pond,
                R.string.reports_hdr_cycle,
                R.string.reports_hdr_species,
                R.string.reports_hdr_biomass,
                R.string.reports_hdr_survival,
                R.string.reports_hdr_fcr,
                R.string.reports_hdr_harvested
            ),
            cropHeaders = headers(
                R.string.reports_hdr_plot,
                R.string.reports_hdr_crop_season,
                R.string.reports_hdr_yield_area,
                R.string.reports_hdr_cost,
                R.string.reports_hdr_revenue,
                R.string.reports_hdr_bc,
                R.string.reports_hdr_breakeven_kg
            ),
            labourHeaders = headers(
                R.string.reports_hdr_worker,
                R.string.reports_hdr_pay_type,
                R.string.reports_hdr_rate,
                R.string.reports_hdr_days,
                R.string.reports_hdr_est_earned,
                R.string.reports_hdr_paid
            ),
            sumIncome = { appContext.getString(R.string.reports_sum_income_fmt, it) },
            sumExpense = { appContext.getString(R.string.reports_sum_expense_fmt, it) },
            sumLabour = { appContext.getString(R.string.reports_sum_labour_fmt, it) },
            sumNetProfit = { appContext.getString(R.string.reports_sum_net_profit_fmt, it) },
            sumStockValue = { appContext.getString(R.string.reports_sum_stock_fmt, it) },
            sumUnpaidWages = { appContext.getString(R.string.reports_sum_unpaid_wages_fmt, it) },
            sumTrueAdjustedProfit = { appContext.getString(R.string.reports_sum_true_profit_fmt, it) },
            sumDues = { rec, pay -> appContext.getString(R.string.reports_sum_dues_fmt, rec, pay) },
            sumAnimals = { appContext.getString(R.string.reports_sum_animals_fmt, it) },
            sumBatches = { appContext.getString(R.string.reports_sum_batches_fmt, it) },
            sumPonds = { appContext.getString(R.string.reports_sum_ponds_fmt, it) },
            sumCrops = { appContext.getString(R.string.reports_sum_crops_fmt, it) },
            sumWages = { appContext.getString(R.string.reports_sum_wages_fmt, it) },
            kgPerDaySuffix = appContext.getString(R.string.reports_kg_per_day_suffix),
            daysSuffix = appContext.getString(R.string.crop_days_short_fmt, ""),
            areaUnitLabel = appContext.getString(prefs.areaUnit.labelRes()),
            resolveLedgerKind = { appContext.getString(it.labelRes()) },
            resolveAnimalMode = { appContext.getString(it.labelRes()) },
            resolveWeightMethod = { method ->
                val res = if (method == WeightMethod.SCALE) {
                    R.string.reports_method_scale
                } else {
                    R.string.reports_method_tape
                }
                appContext.getString(res)
            },
            resolvePayType = { appContext.getString(it.labelRes()) },
            resolveBreed = { raw -> matchBreedRes(raw)?.let(appContext::getString) ?: raw },
            resolveSpecies = { raw -> matchFishSpeciesRes(raw)?.let(appContext::getString) ?: raw },
            resolveSeason = { raw -> matchCropSeasonRes(raw)?.let(appContext::getString) ?: raw },
            fxRateNote = fxNote
        )
    }

    private fun headers(vararg resIds: Int): List<String> = resIds.map(appContext::getString)

    private fun startDateForPeriod(period: ChartPeriod, today: LocalDate): LocalDate = when (period) {
        ChartPeriod.D7 -> today.minusDays(7)
        ChartPeriod.D30 -> today.minusDays(30)
        ChartPeriod.D90 -> today.minusDays(90)
        ChartPeriod.Y1 -> today.minusYears(1)
        ChartPeriod.ALL -> LocalDate.of(2000, 1, 1)
    }

    @Suppress("LongParameterList")
    private suspend fun buildPnlReport(
        project: Project?,
        projId: String,
        projName: String,
        periodLabel: String,
        from: LocalDate,
        today: LocalDate,
        cfg: FormatConfig,
        labels: ReportLabels
    ): ReportDocument {
        val allScopedEntries = if (project == null) {
            financeRepository.observeAllEntries().first()
        } else {
            financeRepository.observeProjectEntries(projId).first()
        }
        val entries = allScopedEntries.filter { !it.date.isBefore(from) && !it.date.isAfter(today) }
        val stockValueMinor = labourInventoryRepository.observeInventoryBalances().first()
            .filter { project == null || it.item.projectId == projId }
            .sumOf { it.stockValueMinor }
        val wageAccruals = FinanceAnalyticsFormulas.computeWageAccruals(
            workers = labourInventoryRepository.observeAllWorkers().first(),
            attendance = labourInventoryRepository.observeAllAttendance().first(),
            payments = labourInventoryRepository.observeAllWagePayments().first(),
            scopedProjectId = project?.id
        )
        val dueTotals = FinanceEngineFormulas.computeDueSummary(
            entries = allScopedEntries,
            unnamedPartyLabel = appContext.getString(R.string.money_due_unnamed_party)
        )
        return ReportBuilder.buildProjectPnlReport(
            projectName = projName,
            periodLabel = periodLabel,
            entries = entries,
            formatConfig = cfg,
            labels = labels,
            stockOnHandValueMinor = stockValueMinor,
            unpaidWagesMinor = wageAccruals.totalUnpaidDueMinor,
            receivablesMinor = dueTotals.totalReceivableMinor,
            payablesMinor = dueTotals.totalPayableMinor
        )
    }

    @Suppress("LongParameterList")
    private suspend fun buildAnimalReport(
        projId: String,
        projName: String,
        periodLabel: String,
        prefs: UserPreferences,
        cfg: FormatConfig,
        labels: ReportLabels
    ): ReportDocument {
        val animals = modules.cow.observeAnimals(projId).first()
        val weights = modules.cow.observeProjectWeights(projId).first()
        return ReportBuilder.buildAnimalGrowthReport(
            projName,
            periodLabel,
            animals,
            weights,
            prefs.weightUnit,
            cfg,
            labels
        )
    }

    private suspend fun buildLabourReport(
        periodLabel: String,
        from: LocalDate,
        today: LocalDate,
        cfg: FormatConfig,
        labels: ReportLabels
    ): ReportDocument = ReportBuilder.buildLabourSheetReport(
        periodLabel = periodLabel,
        from = from,
        to = today,
        workers = labourInventoryRepository.observeAllWorkers().first(),
        attendances = labourInventoryRepository.observeAllAttendance().first(),
        payments = labourInventoryRepository.observeAllWagePayments().first(),
        formatConfig = cfg,
        labels = labels
    )

    @Suppress("LongParameterList")
    private suspend fun buildBatchReport(
        projId: String,
        projName: String,
        periodLabel: String,
        today: LocalDate,
        cfg: FormatConfig,
        labels: ReportLabels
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
        return ReportBuilder.buildBatchClosingReport(projName, periodLabel, snaps, cfg, labels)
    }

    @Suppress("LongParameterList")
    private suspend fun buildPondReport(
        projId: String,
        projName: String,
        periodLabel: String,
        prefs: UserPreferences,
        cfg: FormatConfig,
        labels: ReportLabels
    ): ReportDocument {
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
                latestWater = water.filter { it.pondId == p.id }.maxByOrNull { it.dateTimeMillis },
                formatConfig = cfg,
                tempUnit = prefs.temperatureUnit
            )
        }
        return ReportBuilder.buildPondCycleReport(projName, periodLabel, snaps, cfg, labels)
    }

    @Suppress("LongParameterList")
    private suspend fun buildCropReport(
        projId: String,
        projName: String,
        periodLabel: String,
        today: LocalDate,
        prefs: UserPreferences,
        cfg: FormatConfig,
        labels: ReportLabels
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
                displayAreaUnit = prefs.areaUnit,
                bighaDecimals = prefs.bighaDecimals
            )
        }
        return ReportBuilder.buildCropSeasonReport(projName, periodLabel, summaries, prefs.areaUnit, cfg, labels)
    }
}
