package com.farmbook.app.domain.repository

import com.farmbook.app.domain.model.CapitalAsset
import com.farmbook.app.domain.model.Category
import com.farmbook.app.domain.model.CategoryTotal
import com.farmbook.app.domain.model.LedgerEntry
import com.farmbook.app.domain.model.MonthlyCashPoint
import com.farmbook.app.domain.model.ProjectPnL
import com.farmbook.app.domain.model.UnitProfit
import com.farmbook.app.domain.model.UnitType
import java.time.LocalDate
import kotlinx.coroutines.flow.Flow

interface FinanceRepository {
    fun observeAllEntries(): Flow<List<LedgerEntry>>
    fun observeProjectEntries(projectId: String): Flow<List<LedgerEntry>>
    suspend fun saveEntry(entry: LedgerEntry)
    suspend fun deleteEntry(entryId: String)
    suspend fun restoreEntry(entryId: String)

    fun observeProjectPnL(projectId: String, from: LocalDate, to: LocalDate): Flow<ProjectPnL>
    fun observeCostBreakdown(projectId: String, from: LocalDate, to: LocalDate): Flow<List<CategoryTotal>>
    fun observeMonthlyTrend(projectId: String?, months: Int = 12): Flow<List<MonthlyCashPoint>>
    fun observeUnitProfit(unitType: UnitType, unitId: String): Flow<UnitProfit>

    fun observeCategories(): Flow<List<Category>>
    suspend fun saveCategory(category: Category)

    fun observeProjectAssets(projectId: String): Flow<List<CapitalAsset>>
    fun observeAllAssets(): Flow<List<CapitalAsset>>
    suspend fun saveAsset(asset: CapitalAsset)
    suspend fun deleteAsset(assetId: String)
}
