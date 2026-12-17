package com.farmbook.app

import android.os.SystemClock
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.room.Room
import androidx.room.testing.MigrationTestHelper
import androidx.room.withTransaction
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.platform.app.InstrumentationRegistry
import com.farmbook.app.core.designsystem.component.DesignGalleryScreen
import com.farmbook.app.core.designsystem.theme.FarmBookTheme
import com.farmbook.app.core.designsystem.theme.ProjectModuleType
import com.farmbook.app.data.local.db.DatabaseMigrations
import com.farmbook.app.data.local.db.FarmBookDatabase
import com.farmbook.app.data.local.entity.toEntity
import com.farmbook.app.domain.model.Animal
import com.farmbook.app.domain.model.AnimalMode
import com.farmbook.app.domain.model.AnimalSex
import com.farmbook.app.domain.model.AnimalSource
import com.farmbook.app.domain.model.AnimalWeight
import com.farmbook.app.domain.model.Farm
import com.farmbook.app.domain.model.LedgerEntry
import com.farmbook.app.domain.model.LedgerKind
import com.farmbook.app.domain.model.MilkRecord
import com.farmbook.app.domain.model.Project
import com.farmbook.app.domain.model.WeightMethod
import java.time.LocalDate
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class Phase11HardeningAndBenchmarkTest {

    @get:Rule
    val composeRule = createComposeRule()

    @get:Rule
    val migrationHelper = MigrationTestHelper(
        InstrumentationRegistry.getInstrumentation(),
        FarmBookDatabase::class.java,
        emptyList(),
        FrameworkSQLiteOpenHelperFactory()
    )

    @Test
    fun fullMigrationChain1To4PreservesUserRecords() {
        val dbName = "migration-chain-1-4"
        migrationHelper.createDatabase(dbName, 1).apply {
            execSQL(
                "INSERT INTO farms (id, name, ownerName, currency, defaultAreaUnit, defaultWeightUnit, " +
                    "logoUri, createdAt, updatedAt, deletedAt, syncState) " +
                    "VALUES ('f1', 'Legacy Farm', 'Owner', 'USD', 'ACRE', 'KG', NULL, 1, 1, NULL, 'LOCAL')"
            )
            execSQL(
                "INSERT INTO projects (id, farmId, type, name, status, startDateEpochDay, endDateEpochDay, " +
                    "colorKey, budgetTotalMinor, notes, createdAt, updatedAt, deletedAt, syncState) " +
                    "VALUES ('p1', 'f1', 'COW', 'Legacy Dairy', 'ACTIVE', 20000, NULL, 'cow', NULL, " +
                    "NULL, 1, 1, NULL, 'LOCAL')"
            )
            close()
        }

        val v4 = migrationHelper.runMigrationsAndValidate(
            dbName,
            4,
            true,
            DatabaseMigrations.MIGRATION_1_2,
            DatabaseMigrations.MIGRATION_2_3,
            DatabaseMigrations.MIGRATION_3_4
        )
        v4.query("SELECT id, name FROM projects WHERE id = 'p1'").use { cursor ->
            assertTrue(cursor.moveToFirst())
            assertEquals("Legacy Dairy", cursor.getString(1))
        }
        v4.close()
    }

    @Test
    fun stressBenchmark1000AnimalsAnd2YearsDataCompletesUnderBudget() {
        val ctx = InstrumentationRegistry.getInstrumentation().targetContext
        val dbFile = ctx.getDatabasePath("stress_1000_test.db")
        dbFile.delete()
        val db = Room.databaseBuilder(ctx, FarmBookDatabase::class.java, "stress_1000_test.db")
            .build()
        try {
            val today = LocalDate.of(2026, 12, 17)
            val farm = Farm(id = "sf1", name = "Scale Farm", ownerName = "Owner", currency = "USD")
            val proj = Project(
                id = "sp1",
                farmId = "sf1",
                type = ProjectModuleType.COW,
                name = "Big Herd",
                startDate = today.minusDays(730)
            )
            val animals = (1..1000).map { i ->
                Animal(
                    id = "sa_$i",
                    projectId = "sp1",
                    tag = "TAG-${i.toString().padStart(4, '0')}",
                    breed = "Holstein",
                    sex = AnimalSex.FEMALE,
                    mode = AnimalMode.DAIRY,
                    source = AnimalSource.BORN
                ).toEntity()
            }
            val weights = animals.flatMapIndexed { idx, animal ->
                (0..3).map { q ->
                    AnimalWeight(
                        id = "sw_${idx}_$q",
                        animalId = animal.id,
                        date = today.minusDays((3 - q) * 180L),
                        method = WeightMethod.SCALE,
                        weightKg = 180.0 + q * 45.0
                    ).toEntity()
                }
            }
            val milks = (1..1000).map { i ->
                MilkRecord(
                    id = "sm_$i",
                    animalId = "sa_$i",
                    date = today.minusDays((i % 30).toLong()),
                    amLitres = 6.5,
                    pmLitres = 5.5
                ).toEntity()
            }
            val ledger = (0 until 730).map { d ->
                LedgerEntry(
                    id = "sl_$d",
                    projectId = "sp1",
                    kind = if (d % 3 == 0) LedgerKind.INCOME else LedgerKind.EXPENSE,
                    category = if (d % 3 == 0) "Milk" else "Feed",
                    amountMinor = 2_500L,
                    date = today.minusDays(d.toLong())
                ).toEntity()
            }

            runBlocking {
                db.farmDao().upsertFarm(farm.toEntity())
                db.farmDao().upsertProject(proj.toEntity())
                db.withTransaction {
                    db.animalDao().upsertAnimals(animals)
                    db.weightMilkDao().upsertWeights(weights)
                    db.weightMilkDao().upsertMilkRecords(milks)
                    db.ledgerDao().upsertEntries(ledger)
                }

                val t0 = SystemClock.elapsedRealtime()
                val loadedAnimals = db.animalDao().observeAnimals("sp1").first()
                val loadedWeights = db.weightMilkDao().observeProjectWeights("sp1").first()
                val overdue = db.animalDao().observeOverdueAnimals("sp1", today.toEpochDay()).first()
                val pnlSums = db.ledgerDao().observeProjectKindSums(
                    "sp1",
                    today.minusDays(730).toEpochDay(),
                    today.toEpochDay()
                ).first()
                val elapsedMs = SystemClock.elapsedRealtime() - t0

                assertEquals(1000, loadedAnimals.size)
                assertEquals(4000, loadedWeights.size)
                assertTrue(overdue.isEmpty())
                assertTrue(pnlSums.isNotEmpty())
                assertTrue("Expected < 3000ms query latency, took ${elapsedMs}ms", elapsedMs < 3000L)
            }
        } finally {
            db.close()
            dbFile.delete()
        }
    }

    @Test
    fun highSunDarkAnd200PctFontScaleRenderCleanlyWithoutClipping() {
        composeRule.setContent {
            val baseDensity = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(baseDensity.density, fontScale = 2.0f)) {
                FarmBookTheme(darkTheme = true, highSunMode = true) {
                    DesignGalleryScreen(onBackClick = {})
                }
            }
        }
        composeRule.onNodeWithText("Design gallery").assertIsDisplayed()
        composeRule.onNodeWithTag("gallery_list").performScrollToNode(hasText("Save weight"))
        composeRule.onNodeWithText("Save weight")
            .assertIsDisplayed()
            .assertHeightIsAtLeast(56.dp)
    }
}
