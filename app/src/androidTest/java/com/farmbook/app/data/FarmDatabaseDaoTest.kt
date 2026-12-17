package com.farmbook.app.data

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.farmbook.app.core.common.units.AreaUnit
import com.farmbook.app.core.common.units.WeightUnit
import com.farmbook.app.core.designsystem.theme.ProjectModuleType
import com.farmbook.app.data.local.db.FarmBookDatabase
import com.farmbook.app.data.local.entity.toEntity
import com.farmbook.app.data.repository.RoomCowCareRepository
import com.farmbook.app.data.repository.RoomCowRepository
import com.farmbook.app.data.repository.RoomFinanceRepository
import com.farmbook.app.data.seed.SeedDataGenerator
import com.farmbook.app.domain.model.Animal
import com.farmbook.app.domain.model.AnimalWeight
import com.farmbook.app.domain.model.CapitalAsset
import com.farmbook.app.domain.model.Farm
import com.farmbook.app.domain.model.LedgerEntry
import com.farmbook.app.domain.model.LedgerKind
import com.farmbook.app.domain.model.Project
import com.farmbook.app.domain.model.WeightMethod
import java.time.LocalDate
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class FarmDatabaseDaoTest {
    private lateinit var db: FarmBookDatabase
    private lateinit var cowRepo: RoomCowRepository
    private lateinit var cowCareRepo: RoomCowCareRepository
    private lateinit var financeRepo: RoomFinanceRepository

    @Before
    fun setup() {
        db = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext(),
            FarmBookDatabase::class.java
        ).allowMainThreadQueries().build()
        cowRepo = RoomCowRepository(db.animalDao(), db.weightMilkDao(), db.cowEventDao())
        cowCareRepo = RoomCowCareRepository(db.weightMilkDao(), db.cowEventDao())
        financeRepo = RoomFinanceRepository(db.ledgerDao())
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun weightHistoryLatestTwoWeightsAndAdgSeriesMatchHandCalculations() = runBlocking {
        val farm =
            Farm(
                id = "f1",
                name = "F",
                ownerName = "O",
                defaultAreaUnit = AreaUnit.ACRE,
                defaultWeightUnit = WeightUnit.KG
            )
        val proj =
            Project(
                id = "p1",
                farmId = "f1",
                type = ProjectModuleType.COW,
                name = "Cow",
                startDate = LocalDate.of(2026, 1, 1)
            )
        val cow = Animal(id = "a1", projectId = "p1", tag = "C-01", breed = "HF")
        db.farmDao().upsertFarm(farm.toEntity())
        db.farmDao().upsertProject(proj.toEntity())
        db.animalDao().upsertAnimal(cow.toEntity())

        val w1 = AnimalWeight("w1", "a1", LocalDate.of(2026, 1, 1), 1000L, WeightMethod.SCALE, 200.0)
        val w2 = AnimalWeight("w2", "a1", LocalDate.of(2026, 1, 11), 2000L, WeightMethod.SCALE, 210.0)
        val w3 = AnimalWeight("w3", "a1", LocalDate.of(2026, 1, 31), 3000L, WeightMethod.TAPE, 226.0)
        db.weightMilkDao().upsertWeights(listOf(w3, w1, w2).map { it.toEntity() })

        val history = cowRepo.observeWeightHistory("a1").first()
        assertEquals(listOf("w1", "w2", "w3"), history.map { it.id })

        val latestTwo = cowRepo.observeLatestTwoWeights("a1").first()
        assertEquals("w3", latestTwo.latest?.id)
        assertEquals("w2", latestTwo.previous?.id)
        assertEquals(16.0, latestTwo.deltaKg!!, 1e-6)
        assertEquals(20, latestTwo.daysBetween)
        assertEquals(0.8, latestTwo.adgKgPerDay!!, 1e-6) // (226 - 210) / 20 = 0.8

        val adgSeries = cowRepo.observeAdgSeries("a1").first()
        assertEquals(3, adgSeries.size)
        assertEquals(null, adgSeries[0].adgKgPerDay)
        assertEquals(1.0, adgSeries[1].adgKgPerDay!!, 1e-6) // (210 - 200) / 10 = 1.0
        assertEquals(0.8, adgSeries[2].adgKgPerDay!!, 1e-6)
    }

    @Test
    fun projectPnLComputesIncomeCostsDepreciationAndRoi() = runBlocking {
        val farm = Farm(id = "f1", name = "F", ownerName = "O")
        val proj =
            Project(
                id = "p1",
                farmId = "f1",
                type = ProjectModuleType.COW,
                name = "Cow",
                startDate = LocalDate.of(2026, 1, 1)
            )
        db.farmDao().upsertFarm(farm.toEntity())
        db.farmDao().upsertProject(proj.toEntity())

        val d = LocalDate.of(2026, 2, 15)
        db.ledgerDao().upsertEntries(
            listOf(
                LedgerEntry(
                    id = "e1",
                    projectId = "p1",
                    kind = LedgerKind.INCOME,
                    category = "Milk",
                    amountMinor = 150_000L,
                    date = d
                ).toEntity(),
                LedgerEntry(
                    id = "e2",
                    projectId = "p1",
                    kind = LedgerKind.EXPENSE,
                    category = "Feed",
                    amountMinor = 50_000L,
                    date = d
                ).toEntity(),
                LedgerEntry(
                    id = "e3",
                    projectId = "p1",
                    kind = LedgerKind.LABOUR,
                    category = "Wages",
                    amountMinor = 20_000L,
                    date = d
                ).toEntity(),
                LedgerEntry(
                    id = "e4",
                    projectId = "p1",
                    kind = LedgerKind.INVESTMENT,
                    category = "Stock",
                    amountMinor = 100_000L,
                    date = d
                ).toEntity()
            )
        )
        // Asset cost 60_000, salvage 0, life 12 months => 5_000/month. Over Jan-Mar (3 months) = 15_000.
        db.ledgerDao().upsertCapitalAsset(
            CapitalAsset(
                id = "cap1",
                projectId = "p1",
                name = "Chaff cutter",
                costMinor = 60_000L,
                purchaseDate = LocalDate.of(2026, 1, 1),
                salvageValueMinor = 0L,
                lifeMonths = 12,
                assetClass = "Equipment"
            ).toEntity()
        )

        val pnl = financeRepo.observeProjectPnL(
            projectId = "p1",
            from = LocalDate.of(2026, 1, 1),
            to = LocalDate.of(2026, 3, 31)
        ).first()

        assertEquals(150_000L, pnl.incomeMinor)
        assertEquals(50_000L, pnl.expenseMinor)
        assertEquals(20_000L, pnl.labourMinor)
        assertEquals(15_000L, pnl.depreciationMinor)
        assertEquals(160_000L, pnl.investmentMinor)
        assertEquals(65_000L, pnl.netProfitMinor) // 150k - (50k + 20k + 15k)
        assertEquals(65_000.0 / 160_000.0 * 100.0, pnl.roiPct!!, 0.01)
    }

    @Test
    fun debugSeedDataGeneratorCreatesFarmFourProjectsAndTwentyAnimalsWithHistory() = runBlocking {
        val generator = SeedDataGenerator(db)
        val farmId = generator.seedDemoData()

        val farm = db.farmDao().getPrimaryFarm()
        assertNotNull(farm)
        assertEquals(farmId, farm?.id)

        val projects = db.farmDao().observeProjects(farmId).first()
        assertEquals(4, projects.size)

        val cowProject = projects.first { it.type == ProjectModuleType.COW }
        val animals = cowRepo.observeAnimals(cowProject.id).first()
        assertEquals(20, animals.size)

        val firstAnimalWeights = cowRepo.observeWeightHistory(animals.first().id).first()
        assertTrue("Expected 13 monthly weight records (12+ months)", firstAnimalWeights.size >= 13)

        val cowMilk = cowCareRepo.observeProjectMilkRecords(cowProject.id).first()
        assertTrue("Expected rich milk history", cowMilk.size > 100)
    }
}
