package com.farmbook.app.data.repository

import com.farmbook.app.data.local.dao.LedgerDao
import com.farmbook.app.data.local.entity.toDomain
import com.farmbook.app.data.local.entity.toEntity
import com.farmbook.app.domain.formulas.FarmFormulas
import com.farmbook.app.domain.model.CapitalAsset
import com.farmbook.app.domain.model.Category
import com.farmbook.app.domain.model.CategoryTotal
import com.farmbook.app.domain.model.LedgerEntry
import com.farmbook.app.domain.model.LedgerKind
import com.farmbook.app.domain.model.MonthlyCashPoint
import com.farmbook.app.domain.model.ProjectPnL
import com.farmbook.app.domain.model.UnitProfit
import com.farmbook.app.domain.model.UnitType
import com.farmbook.app.domain.repository.FinanceRepository
import java.time.LocalDate
import java.time.YearMonth
import java.time.temporal.ChronoUnit
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.roundToLong
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map

@Singleton
class RoomFinanceRepository @Inject constructor(private val ledgerDao: LedgerDao) : FinanceRepository {

    override fun observeAllEntries(): Flow<List<LedgerEntry>> =
        ledgerDao.observeAllEntries().map { list -> list.map { it.toDomain() } }

    override fun observeProjectEntries(projectId: String): Flow<List<LedgerEntry>> =
        ledgerDao.observeProjectEntries(projectId).map { list -> list.map { it.toDomain() } }

    override suspend fun saveEntry(entry: LedgerEntry) {
        ledgerDao.upsertEntry(entry.copy(updatedAt = System.currentTimeMillis()).toEntity())
    }

    override suspend fun deleteEntry(entryId: String) {
        ledgerDao.softDeleteEntry(entryId, System.currentTimeMillis())
    }

    override suspend fun restoreEntry(entryId: String) {
        ledgerDao.restoreEntry(entryId, System.currentTimeMillis())
    }

    override fun observeProjectPnL(projectId: String, from: LocalDate, to: LocalDate): Flow<ProjectPnL> {
        val sumsFlow = ledgerDao.observeProjectKindSums(projectId, from.toEpochDay(), to.toEpochDay())
        val assetsFlow = ledgerDao.observeProjectAssets(projectId)
        return combine(sumsFlow, assetsFlow) { kindRows, assets ->
            val byKind = kindRows.associate { it.kind to it.totalMinor }
            val income = byKind[LedgerKind.INCOME] ?: 0L
            val expense = byKind[LedgerKind.EXPENSE] ?: 0L
            val labour = byKind[LedgerKind.LABOUR] ?: 0L
            val investment = byKind[LedgerKind.INVESTMENT] ?: 0L
            val depreciation = assets.sumOf { computeAssetDepreciationMinor(it.toDomain(), from, to) }
            val netProfit = income - (expense + labour + depreciation)
            val totalInvested = investment + assets.sumOf { it.costMinor }
            val roi = FarmFormulas.roiPct(netProfit.toDouble(), totalInvested.toDouble())
            ProjectPnL(
                projectId = projectId,
                incomeMinor = income,
                expenseMinor = expense,
                labourMinor = labour,
                depreciationMinor = depreciation,
                investmentMinor = totalInvested,
                netProfitMinor = netProfit,
                roiPct = roi
            )
        }
    }

    override fun observeCostBreakdown(projectId: String, from: LocalDate, to: LocalDate): Flow<List<CategoryTotal>> =
        ledgerDao.observeCostBreakdown(projectId, from.toEpochDay(), to.toEpochDay()).map { rows ->
            rows.filter { it.kind == LedgerKind.EXPENSE || it.kind == LedgerKind.LABOUR }
                .map { CategoryTotal(it.category, it.kind, it.totalMinor) }
                .sortedByDescending { it.totalMinor }
        }

    override fun observeMonthlyTrend(projectId: String?, months: Int): Flow<List<MonthlyCashPoint>> {
        val entriesFlow = if (projectId == null) observeAllEntries() else observeProjectEntries(projectId)
        return entriesFlow.map { entries ->
            val endMonth = YearMonth.now()
            val monthWindow = (months - 1 downTo 0).map { offset -> endMonth.minusMonths(offset.toLong()) }
            val grouped = entries.groupBy { YearMonth.from(it.date) }
            monthWindow.map { ym ->
                val monthEntries = grouped[ym].orEmpty()
                val income = monthEntries.filter { it.kind == LedgerKind.INCOME }.sumOf { it.amountMinor }
                val cost = monthEntries
                    .filter { it.kind == LedgerKind.EXPENSE || it.kind == LedgerKind.LABOUR }
                    .sumOf { it.amountMinor }
                MonthlyCashPoint(yearMonth = ym.toString(), incomeMinor = income, costMinor = cost)
            }
        }
    }

    override fun observeUnitProfit(unitType: UnitType, unitId: String): Flow<UnitProfit> =
        ledgerDao.observeUnitSums(unitId).map { rows ->
            val byKind = rows.associate { it.kind to it.totalMinor }
            val income = byKind[LedgerKind.INCOME] ?: 0L
            val cost = (byKind[LedgerKind.EXPENSE] ?: 0L) + (byKind[LedgerKind.LABOUR] ?: 0L)
            UnitProfit(unitType, unitId, income, cost, income - cost)
        }

    override fun observeCategories(): Flow<List<Category>> =
        ledgerDao.observeCategories().map { list -> list.map { it.toDomain() } }

    override suspend fun saveCategory(category: Category) {
        ledgerDao.upsertCategory(category.copy(updatedAt = System.currentTimeMillis()).toEntity())
    }

    override fun observeProjectAssets(projectId: String): Flow<List<CapitalAsset>> =
        ledgerDao.observeProjectAssets(projectId).map { list -> list.map { it.toDomain() } }

    override fun observeAllAssets(): Flow<List<CapitalAsset>> =
        ledgerDao.observeAllAssets().map { list -> list.map { it.toDomain() } }

    override suspend fun saveAsset(asset: CapitalAsset) {
        ledgerDao.upsertCapitalAsset(asset.copy(updatedAt = System.currentTimeMillis()).toEntity())
    }

    override suspend fun deleteAsset(assetId: String) {
        ledgerDao.softDeleteAsset(assetId, System.currentTimeMillis())
    }

    private fun computeAssetDepreciationMinor(asset: CapitalAsset, from: LocalDate, to: LocalDate): Long {
        if (asset.lifeMonths <= 0 || asset.purchaseDate.isAfter(to)) return 0L
        val monthly = FarmFormulas.monthlyDepreciation(
            cost = asset.costMinor.toDouble(),
            salvage = asset.salvageValueMinor.toDouble(),
            lifeMonths = asset.lifeMonths
        ) ?: return 0L

        val startMonth = YearMonth.from(if (from.isAfter(asset.purchaseDate)) from else asset.purchaseDate)
        val lifeEndMonth = YearMonth.from(asset.purchaseDate).plusMonths(asset.lifeMonths.toLong() - 1L)
        val requestedEndMonth = YearMonth.from(to)
        val effectiveEnd = if (requestedEndMonth.isBefore(lifeEndMonth)) requestedEndMonth else lifeEndMonth
        if (effectiveEnd.isBefore(startMonth)) return 0L

        val monthsActive = ChronoUnit.MONTHS.between(startMonth, effectiveEnd).toInt() + 1
        return (monthly * monthsActive).roundToLong().coerceAtLeast(0L)
    }
}
