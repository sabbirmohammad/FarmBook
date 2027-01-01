package com.farmbook.app.feature.finance

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.farmbook.app.R
import com.farmbook.app.core.common.format.AppFormatter
import com.farmbook.app.core.common.format.DisplayCurrency
import com.farmbook.app.core.common.format.FormatConfig
import com.farmbook.app.core.common.format.Money
import com.farmbook.app.core.designsystem.component.ChartPeriod
import com.farmbook.app.domain.formulas.DueTotalsSummary
import com.farmbook.app.domain.formulas.FarmFormulas
import com.farmbook.app.domain.formulas.FarmNetWorthSummary
import com.farmbook.app.domain.formulas.FinanceAnalyticsFormulas
import com.farmbook.app.domain.formulas.FinanceEngineFormulas
import com.farmbook.app.domain.model.Attendance
import com.farmbook.app.domain.model.CapitalAsset
import com.farmbook.app.domain.model.CategoryTotal
import com.farmbook.app.domain.model.InventoryBalance
import com.farmbook.app.domain.model.LedgerEntry
import com.farmbook.app.domain.model.LedgerKind
import com.farmbook.app.domain.model.MonthlyCashPoint
import com.farmbook.app.domain.model.Project
import com.farmbook.app.domain.model.WagePayment
import com.farmbook.app.domain.model.Worker
import com.farmbook.app.domain.repository.FarmRepository
import com.farmbook.app.domain.repository.FinanceRepository
import com.farmbook.app.domain.repository.LabourInventoryRepository
import com.farmbook.app.domain.repository.UserPreferencesRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import java.time.LocalDate
import java.time.YearMonth
import java.time.temporal.ChronoUnit
import javax.inject.Inject
import kotlin.math.roundToLong
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class BudgetProgressItem(
    val projectName: String,
    val actualMinor: Long,
    val budgetMinor: Long,
    val ratio: Float,
    val varianceMinor: Long,
    val projectedMinor: Long? = null,
    val projectedRatio: Float? = null
)

data class CapitalAssetRow(
    val asset: CapitalAsset,
    val monthlyDepMinor: Long,
    val accumulatedDepMinor: Long,
    val bookValueMinor: Long
)

data class PnlStatement(
    val incomeMinor: Long = 0L,
    val expenseMinor: Long = 0L,
    val labourMinor: Long = 0L,
    val depreciationMinor: Long = 0L,
    val investedMinor: Long = 0L,
    val netProfitMinor: Long = 0L,
    val roiPct: Double? = null,
    val paybackMonths: Double? = null,
    val breakEvenPerUnitMinor: Long? = null
)

data class MoneyUiState(
    val usdToBdtRate: Double? = null,
    val usdRateUpdatedAtMillis: Long? = null,
    val projects: List<Project> = emptyList(),
    val selectedProjectId: String? = null,
    val selectedKind: LedgerKind? = null,
    val selectedPeriod: ChartPeriod = ChartPeriod.D30,
    val dueOnly: Boolean = false,
    val searchQuery: String = "",
    val allEntries: List<LedgerEntry> = emptyList(),
    val filteredEntries: List<LedgerEntry> = emptyList(),
    val filteredIncomeMinor: Long = 0L,
    val filteredCostMinor: Long = 0L,
    val filteredNetMinor: Long = 0L,
    val dueTotals: DueTotalsSummary = DueTotalsSummary(),
    val pnl: PnlStatement = PnlStatement(),
    val costBreakdown: List<CategoryTotal> = emptyList(),
    val topDrivers: List<CategoryTotal> = emptyList(),
    val monthlyTrend: List<MonthlyCashPoint> = emptyList(),
    val budgetProgress: List<BudgetProgressItem> = emptyList(),
    val assets: List<CapitalAssetRow> = emptyList(),
    val totalInvestedMinor: Long = 0L,
    val totalBookValueMinor: Long = 0L,
    val stockOnHandValueMinor: Long = 0L,
    val unpaidWagesMinor: Long = 0L,
    val unpaidWageWorkersCount: Int = 0,
    val farmNetWorth: FarmNetWorthSummary = FarmNetWorthSummary()
)

@HiltViewModel
class MoneyViewModel @Inject constructor(
    farmRepository: FarmRepository,
    private val financeRepository: FinanceRepository,
    private val labourInventoryRepository: LabourInventoryRepository,
    private val preferencesRepository: UserPreferencesRepository,
    @ApplicationContext private val appContext: Context
) : ViewModel() {

    private val projectFilterFlow = MutableStateFlow<String?>(null)
    private val kindFilterFlow = MutableStateFlow<LedgerKind?>(null)
    private val periodFilterFlow = MutableStateFlow(ChartPeriod.D30)
    private val dueOnlyFilterFlow = MutableStateFlow(false)
    private val searchFlow = MutableStateFlow("")

    private val filtersFlow = combine(
        projectFilterFlow,
        kindFilterFlow,
        periodFilterFlow,
        searchFlow,
        dueOnlyFilterFlow
    ) { projectId, kind, period, query, dueOnly ->
        FilterSpec(projectId, kind, period, query, dueOnly)
    }

    private val orgBundleFlow = combine(
        farmRepository.observeAllProjects(),
        labourInventoryRepository.observeInventoryBalances(),
        labourInventoryRepository.observeAllWorkers(),
        labourInventoryRepository.observeAllAttendance(),
        labourInventoryRepository.observeAllWagePayments()
    ) { projects, balances, workers, attendance, payments ->
        OrgLabourBundle(projects, balances, workers, attendance, payments)
    }

    val uiState: StateFlow<MoneyUiState> = combine(
        orgBundleFlow,
        financeRepository.observeAllEntries(),
        financeRepository.observeAllAssets(),
        preferencesRepository.preferences,
        filtersFlow
    ) { org, entries, assets, prefs, filters ->
        val projects = org.projects
        val today = LocalDate.now()
        val fromDate = periodStartDate(filters.period, today)
        val scopedStockValueMinor = org.balances
            .filter { filters.projectId == null || it.item.projectId == filters.projectId }
            .sumOf { it.stockValueMinor }
        val wageAccruals = FinanceAnalyticsFormulas.computeWageAccruals(
            workers = org.workers,
            attendance = org.attendance,
            payments = org.payments,
            scopedProjectId = filters.projectId
        )

        val projectEntries = entries.filter { filters.projectId == null || it.projectId == filters.projectId }
        val dueTotals = FinanceEngineFormulas.computeDueSummary(
            entries = projectEntries,
            unnamedPartyLabel = appContext.getString(R.string.money_due_unnamed_party)
        )
        val scopedEntries = projectEntries.filter { entry ->
            !entry.date.isBefore(fromDate) && !entry.date.isAfter(today)
        }

        val ledgerSource = if (filters.dueOnly) projectEntries else scopedEntries
        val filteredEntries = ledgerSource.filter { entry ->
            val matchKind = filters.kind == null || entry.kind == filters.kind
            val matchDue = !filters.dueOnly || FinanceEngineFormulas.entryDueMinor(entry) > 0L
            val q = filters.query.trim()
            val matchQuery = q.isEmpty() ||
                entry.category.contains(q, ignoreCase = true) ||
                entry.partyName?.contains(q, ignoreCase = true) == true ||
                entry.note?.contains(q, ignoreCase = true) == true
            matchKind && matchDue && matchQuery
        }

        val filteredIncome = filteredEntries.filter { it.kind == LedgerKind.INCOME }.sumOf { it.amountMinor }
        val filteredCost = filteredEntries
            .filter { it.kind == LedgerKind.EXPENSE || it.kind == LedgerKind.LABOUR }
            .sumOf { it.amountMinor }

        val scopedAssets = assets.filter { filters.projectId == null || it.projectId == filters.projectId }
        val pnl = computePnl(scopedEntries, scopedAssets, fromDate, today)

        val breakdown = scopedEntries
            .filter { it.kind == LedgerKind.EXPENSE || it.kind == LedgerKind.LABOUR }
            .groupBy { it.category to it.kind }
            .map { (key, list) -> CategoryTotal(key.first, key.second, list.sumOf { it.amountMinor }) }
            .sortedByDescending { it.totalMinor }

        val trend = buildMonthlyTrend(
            entries = entries.filter { filters.projectId == null || it.projectId == filters.projectId },
            months = 6,
            today = today
        )

        val currentYm = YearMonth.from(today)
        val daysInMonth = currentYm.lengthOfMonth()
        val budgets = projects.mapNotNull { proj ->
            val budget = proj.budgetTotalMinor ?: return@mapNotNull null
            val actual = entries
                .filter { it.projectId == proj.id && YearMonth.from(it.date) == currentYm }
                .filter { it.kind == LedgerKind.EXPENSE || it.kind == LedgerKind.LABOUR }
                .sumOf { it.amountMinor }
            val ratio = FinanceEngineFormulas.budgetUsageRatio(actual, budget) ?: 0f
            val variance = FinanceEngineFormulas.budgetVarianceMinor(actual, budget) ?: 0L
            val projected = FinanceAnalyticsFormulas.projectedMonthSpendMinor(
                actualThisMonthMinor = actual,
                dayOfMonth = today.dayOfMonth,
                daysInMonth = daysInMonth
            )
            val projectedRatio = projected?.let { FinanceEngineFormulas.budgetUsageRatio(it, budget) }
            BudgetProgressItem(proj.name, actual, budget, ratio, variance, projected, projectedRatio)
        }

        val assetRows = scopedAssets.map { asset ->
            val monthly = FarmFormulas.monthlyDepreciation(
                asset.costMinor.toDouble(),
                asset.salvageValueMinor.toDouble(),
                asset.lifeMonths
            )?.roundToLong() ?: 0L
            val acc = FinanceEngineFormulas.assetAccumulatedDepreciationMinor(asset, today)
            val book = FinanceEngineFormulas.assetBookValueMinor(asset, today)
            CapitalAssetRow(asset, monthly, acc, book)
        }
        val bookTotal = assetRows.sumOf { it.bookValueMinor }
        val netWorth = FinanceAnalyticsFormulas.computeFarmNetWorth(
            assetBookValueMinor = bookTotal,
            stockValueMinor = scopedStockValueMinor,
            receivablesMinor = dueTotals.totalReceivableMinor,
            payablesMinor = dueTotals.totalPayableMinor,
            unpaidWagesMinor = wageAccruals.totalUnpaidDueMinor
        )

        MoneyUiState(
            usdToBdtRate = prefs.usdToBdtRate,
            usdRateUpdatedAtMillis = prefs.usdRateUpdatedAtMillis,
            projects = projects,
            selectedProjectId = filters.projectId,
            selectedKind = filters.kind,
            selectedPeriod = filters.period,
            dueOnly = filters.dueOnly,
            searchQuery = filters.query,
            allEntries = projectEntries,
            filteredEntries = filteredEntries,
            filteredIncomeMinor = filteredIncome,
            filteredCostMinor = filteredCost,
            filteredNetMinor = filteredIncome - filteredCost,
            dueTotals = dueTotals,
            pnl = pnl,
            costBreakdown = breakdown,
            topDrivers = FinanceEngineFormulas.topCostDrivers(breakdown, 5),
            monthlyTrend = trend,
            budgetProgress = budgets,
            assets = assetRows,
            totalInvestedMinor = pnl.investedMinor,
            totalBookValueMinor = bookTotal,
            stockOnHandValueMinor = scopedStockValueMinor,
            unpaidWagesMinor = wageAccruals.totalUnpaidDueMinor,
            unpaidWageWorkersCount = wageAccruals.workersWithDueCount,
            farmNetWorth = netWorth
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = MoneyUiState()
    )

    fun setProjectFilter(projectId: String?) {
        projectFilterFlow.value = projectId
    }

    fun setKindFilter(kind: LedgerKind?) {
        kindFilterFlow.value = kind
    }

    fun setPeriod(period: ChartPeriod) {
        periodFilterFlow.value = period
    }

    fun setDueOnlyFilter(dueOnly: Boolean) {
        dueOnlyFilterFlow.value = dueOnly
    }

    fun setSearchQuery(query: String) {
        searchFlow.value = query
    }

    fun settleDue(entry: LedgerEntry, paymentMinor: Long) {
        if (paymentMinor <= 0L) return
        viewModelScope.launch {
            financeRepository.saveEntry(FinanceEngineFormulas.applyDuePayment(entry, paymentMinor))
        }
    }

    fun saveUsdRate(rate: Double) {
        viewModelScope.launch {
            preferencesRepository.setDisplayCurrencyAndRate(
                currency = DisplayCurrency.USD,
                usdToBdtRate = rate,
                updatedAtMillis = System.currentTimeMillis()
            )
        }
    }

    fun saveEntry(entry: LedgerEntry) {
        viewModelScope.launch { financeRepository.saveEntry(entry) }
    }

    fun deleteEntry(entryId: String) {
        viewModelScope.launch { financeRepository.deleteEntry(entryId) }
    }

    fun restoreEntry(entryId: String) {
        viewModelScope.launch { financeRepository.restoreEntry(entryId) }
    }

    fun saveAsset(
        projectId: String,
        name: String,
        costText: String,
        salvageText: String,
        lifeMonthsText: String,
        assetClass: String,
        formatConfig: FormatConfig
    ) {
        val (costMoney, costAudit) = AppFormatter.parseMoneyToPoisha(costText, formatConfig) ?: return
        val salvageMinor =
            AppFormatter.parseMoneyToPoisha(salvageText, formatConfig)?.first?.poisha ?: Money.ZERO.poisha
        val life = AppFormatter.parseLong(lifeMonthsText)?.toInt()?.coerceAtLeast(1) ?: 36
        if (name.isBlank() || !costMoney.isPositive) return
        val defaultClass = appContext.getString(R.string.assets_default_class_equipment)
        viewModelScope.launch {
            financeRepository.saveAsset(
                CapitalAsset(
                    projectId = projectId,
                    name = name.trim(),
                    costMinor = costMoney.poisha,
                    purchaseDate = LocalDate.now(),
                    salvageValueMinor = salvageMinor.coerceAtMost(costMoney.poisha),
                    lifeMonths = life,
                    assetClass = assetClass.ifBlank { defaultClass },
                    enteredCurrency = costAudit.enteredCurrency,
                    enteredAmountMinor = costAudit.enteredAmountMinor,
                    fxRateUsed = costAudit.fxRateUsed
                )
            )
        }
    }

    fun deleteAsset(assetId: String) {
        viewModelScope.launch { financeRepository.deleteAsset(assetId) }
    }

    private fun computePnl(
        entries: List<LedgerEntry>,
        assets: List<CapitalAsset>,
        from: LocalDate,
        to: LocalDate
    ): PnlStatement {
        val income = entries.filter { it.kind == LedgerKind.INCOME }.sumOf { it.amountMinor }
        val expense = entries.filter { it.kind == LedgerKind.EXPENSE }.sumOf { it.amountMinor }
        val labour = entries.filter { it.kind == LedgerKind.LABOUR }.sumOf { it.amountMinor }
        val inv = entries.filter { it.kind == LedgerKind.INVESTMENT }.sumOf { it.amountMinor }
        val dep = assets.sumOf { asset ->
            FinanceEngineFormulas.assetPeriodDepreciationMinor(asset, from, to)
        }
        val net = income - (expense + labour + dep)
        val totalInvested = inv + assets.sumOf { it.costMinor }
        val roi = FarmFormulas.roiPct(net.toDouble(), totalInvested.toDouble())
        val periodMonths = ChronoUnit.MONTHS.between(YearMonth.from(from), YearMonth.from(to)).toInt().coerceAtLeast(1)
        val avgMonthlyNet = net.toDouble() / periodMonths
        val payback = FarmFormulas.paybackMonths(totalInvested.toDouble(), avgMonthlyNet)
        val totalSoldUnits = entries.filter { it.kind == LedgerKind.INCOME }.sumOf { it.qty ?: 0.0 }
        val breakEven = FarmFormulas.breakEvenPrice((expense + labour + dep).toDouble(), totalSoldUnits)?.roundToLong()

        return PnlStatement(income, expense, labour, dep, totalInvested, net, roi, payback, breakEven)
    }

    private fun buildMonthlyTrend(entries: List<LedgerEntry>, months: Int, today: LocalDate): List<MonthlyCashPoint> {
        val endMonth = YearMonth.from(today)
        val window = (months - 1 downTo 0).map { endMonth.minusMonths(it.toLong()) }
        val grouped = entries.groupBy { YearMonth.from(it.date) }
        return window.map { ym ->
            val monthList = grouped[ym].orEmpty()
            val inc = monthList.filter { it.kind == LedgerKind.INCOME }.sumOf { it.amountMinor }
            val cost = monthList
                .filter { it.kind == LedgerKind.EXPENSE || it.kind == LedgerKind.LABOUR }
                .sumOf { it.amountMinor }
            MonthlyCashPoint(ym.toString(), inc, cost)
        }
    }

    private fun periodStartDate(period: ChartPeriod, today: LocalDate): LocalDate = when (period) {
        ChartPeriod.D7 -> today.minusDays(6)
        ChartPeriod.D30 -> today.minusDays(29)
        ChartPeriod.D90 -> today.minusDays(89)
        ChartPeriod.Y1 -> today.minusYears(1).plusDays(1)
        ChartPeriod.ALL -> LocalDate.of(2000, 1, 1)
    }

    private data class FilterSpec(
        val projectId: String?,
        val kind: LedgerKind?,
        val period: ChartPeriod,
        val query: String,
        val dueOnly: Boolean
    )

    private data class OrgLabourBundle(
        val projects: List<Project>,
        val balances: List<InventoryBalance>,
        val workers: List<Worker>,
        val attendance: List<Attendance>,
        val payments: List<WagePayment>
    )
}
