package com.farmbook.app.feature.backup

import android.app.NotificationManager
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.room.Room
import androidx.test.platform.app.InstrumentationRegistry
import com.farmbook.app.MainActivity
import com.farmbook.app.core.common.format.DigitStylePreference
import com.farmbook.app.core.common.format.DisplayCurrency
import com.farmbook.app.core.common.format.FormatConfig
import com.farmbook.app.core.common.units.AreaUnit
import com.farmbook.app.core.common.units.EggUnit
import com.farmbook.app.core.common.units.FeedUnit
import com.farmbook.app.core.common.units.LengthUnit
import com.farmbook.app.core.common.units.TemperatureUnit
import com.farmbook.app.core.common.units.WeightUnit
import com.farmbook.app.core.designsystem.theme.ProjectModuleType
import com.farmbook.app.data.backup.FarmbookArchiveManager
import com.farmbook.app.data.local.db.DatabaseMigrations
import com.farmbook.app.data.local.db.FarmBookDatabase
import com.farmbook.app.data.local.entity.toEntity
import com.farmbook.app.data.reports.FarmReportExporter
import com.farmbook.app.data.repository.DataStoreUserPreferencesRepository
import com.farmbook.app.data.worker.FarmNotificationHelper
import com.farmbook.app.domain.backup.BackupException
import com.farmbook.app.domain.backup.BackupFailureReason
import com.farmbook.app.domain.formulas.ReportBuilder
import com.farmbook.app.domain.model.Animal
import com.farmbook.app.domain.model.AnimalMode
import com.farmbook.app.domain.model.AnimalSex
import com.farmbook.app.domain.model.AnimalSource
import com.farmbook.app.domain.model.AnimalStatus
import com.farmbook.app.domain.model.Farm
import com.farmbook.app.domain.model.LedgerEntry
import com.farmbook.app.domain.model.LedgerKind
import com.farmbook.app.domain.model.Project
import com.farmbook.app.domain.model.ProjectStatus
import com.farmbook.app.domain.model.ReportLabels
import com.farmbook.app.domain.repository.UserPreferences
import java.io.File
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class Phase10ReportsAndBackupJourneyTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun reportsExportAndEncryptedBackupRestoreJourneyMatchesRecords() {
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithText("বাংলা").fetchSemanticsNodes().isNotEmpty() ||
                composeRule.onAllNodesWithText("Your projects").fetchSemanticsNodes().isNotEmpty()
        }
        if (composeRule.onAllNodesWithText("বাংলা").fetchSemanticsNodes().isNotEmpty()) {
            composeRule.onNodeWithText("English").performClick()
            composeRule.onNodeWithText("Continue").performClick()
            composeRule.onNodeWithText("Continue").performClick()
            composeRule.onNodeWithText("Start FarmBook").performClick()
        }

        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithText("More").fetchSemanticsNodes().isNotEmpty()
        }

        // Open Reports screen and export both PDF and CSV files
        composeRule.onNodeWithText("More").performClick()
        composeRule.onNodeWithText("Reports (PDF & Excel)").performClick()
        composeRule.waitUntil(timeoutMillis = 3_000) {
            composeRule.onAllNodesWithText("Export PDF").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Export PDF").performClick()
        composeRule.waitUntil(timeoutMillis = 3_000) {
            composeRule.onAllNodesWithText("Share file").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Export CSV (Excel)").performClick()
        composeRule.onNodeWithText("Share file").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Navigate back").performClick()

        // Open Settings screen cleanly
        composeRule.onNodeWithText("Settings").performClick()
        composeRule.onNodeWithText("Currency & units").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Navigate back").performClick()

        // Open Backup & restore screen and verify empty Drive state
        composeRule.onNodeWithText("Google Drive backup").performClick()
        composeRule.onNodeWithText("Connect Google Drive").assertIsDisplayed()
        composeRule.onNodeWithText("Only FarmBook can see these backups.").assertIsDisplayed()

        // Verify notification channels registered on app launch
        val ctx = InstrumentationRegistry.getInstrumentation().targetContext
        val notifMgr = ctx.getSystemService(NotificationManager::class.java)
        assertNotNull(notifMgr?.getNotificationChannel(FarmNotificationHelper.CHANNEL_REMINDERS))
        assertNotNull(notifMgr?.getNotificationChannel(FarmNotificationHelper.CHANNEL_BACKUP))

        // Journey M6 archive roundtrip: create records -> encrypted export -> delete records -> restore
        val db = Room.databaseBuilder(ctx, FarmBookDatabase::class.java, FarmBookDatabase.DB_NAME)
            .addMigrations(
                DatabaseMigrations.MIGRATION_1_2,
                DatabaseMigrations.MIGRATION_2_3,
                DatabaseMigrations.MIGRATION_3_4,
                DatabaseMigrations.MIGRATION_4_5,
                DatabaseMigrations.MIGRATION_5_6,
                DatabaseMigrations.MIGRATION_6_7
            )
            .build()
        val archiveManager = FarmbookArchiveManager(ctx, db)
        val archiveFile = File(ctx.cacheDir, "m6_test_backup.farmbook")
        try {
            runBlocking {
                val now = System.currentTimeMillis()
                db.farmDao().upsertFarm(
                    Farm(
                        id = "m6_farm",
                        name = "Backup Farm M6",
                        ownerName = "Tester",
                        currency = "USD",
                        createdAt = now,
                        updatedAt = now
                    ).toEntity()
                )
                db.farmDao().upsertProject(
                    Project(
                        id = "m6_proj",
                        farmId = "m6_farm",
                        type = ProjectModuleType.COW,
                        name = "M6 Dairy",
                        status = ProjectStatus.ACTIVE,
                        startDate = java.time.LocalDate.ofEpochDay(20_000L),
                        createdAt = now,
                        updatedAt = now
                    ).toEntity()
                )
                db.animalDao().upsertAnimal(
                    Animal(
                        id = "m6_cow",
                        projectId = "m6_proj",
                        tag = "M6-007",
                        name = "Star",
                        breed = "Holstein",
                        sex = AnimalSex.FEMALE,
                        mode = AnimalMode.DAIRY,
                        source = AnimalSource.PURCHASED,
                        status = AnimalStatus.ACTIVE,
                        createdAt = now,
                        updatedAt = now
                    ).toEntity()
                )

                val expRes = archiveManager.exportArchive(archiveFile, includePhotos = false, passphrase = "farm-pass")
                assertTrue(expRes.isSuccess)

                // Verify wrong passphrase rejected cleanly
                val badInspect = archiveManager.inspectArchive(archiveFile, "wrong-pass")
                assertTrue(badInspect.isFailure)
                assertEquals(
                    BackupFailureReason.WRONG_PASSPHRASE,
                    (badInspect.exceptionOrNull() as? BackupException)?.reason
                )

                // Cascade-delete the M6 project (removes animals & project before restore)
                db.openHelper.writableDatabase.execSQL("DELETE FROM projects WHERE id = 'm6_proj'")
                assertNull(db.farmDao().getProject("m6_proj"))
                assertTrue(db.animalDao().observeAnimals("m6_proj").first().isEmpty())

                // Restore backup and verify all records return accurately
                val restoreRes = archiveManager.restoreFromArchive(archiveFile, "farm-pass")
                assertTrue(restoreRes.isSuccess)
                assertEquals("M6 Dairy", db.farmDao().getProject("m6_proj")?.name)
                val restoredAnimals = db.animalDao().observeAnimals("m6_proj").first()
                assertEquals(1, restoredAnimals.size)
                assertEquals("M6-007", restoredAnimals.first().tag)
            }
        } finally {
            archiveFile.delete()
            db.close()
        }
    }

    @Test
    fun banglaReportExportsAndBackupRestorePreservesSettings() {
        val ctx = InstrumentationRegistry.getInstrumentation().targetContext.applicationContext
        val db = Room.databaseBuilder(ctx, FarmBookDatabase::class.java, FarmBookDatabase.DB_NAME)
            .addMigrations(
                DatabaseMigrations.MIGRATION_1_2,
                DatabaseMigrations.MIGRATION_2_3,
                DatabaseMigrations.MIGRATION_3_4,
                DatabaseMigrations.MIGRATION_4_5,
                DatabaseMigrations.MIGRATION_5_6,
                DatabaseMigrations.MIGRATION_6_7
            )
            .build()
        val prefsRepo = DataStoreUserPreferencesRepository(ctx)
        val archiveFile = File(ctx.cacheDir, "settings_roundtrip_test.farmbook")
        var snapshot: UserPreferences? = null
        try {
            runBlocking {
                snapshot = prefsRepo.preferences.first()
                verifyBanglaReportExports(ctx)
                verifyBackupPreservesSettings(ctx, db, prefsRepo, archiveFile)
            }
        } finally {
            snapshot?.let { orig -> runBlocking { restorePreferencesSnapshot(prefsRepo, orig) } }
            archiveFile.delete()
            db.close()
        }
    }

    private suspend fun verifyBanglaReportExports(ctx: android.content.Context) {
        val exporter = FarmReportExporter(ctx)
        val cfg = FormatConfig(
            isBangla = true,
            useBengaliDigits = true,
            displayCurrency = DisplayCurrency.USD,
            usdToBdtRate = 120.0
        )
        val labels = ReportLabels(
            titlePnlTemplate = { "প্রকল্পের লাভ-ক্ষতি · $it" },
            pnlHeaders = listOf("তারিখ", "ধরন", "খাত", "নোট", "পরিমাণ"),
            sumIncome = { "মোট আয়: $it" },
            sumExpense = { "পরিচালন ব্যয়: $it" },
            sumLabour = { "মজুরি: $it" },
            sumNetProfit = { "নিট লাভ: $it" },
            fxRateNote = "বিনিময় হার: ১ ডলার = ৳১২০",
            resolveLedgerKind = { kind -> if (kind == LedgerKind.INCOME) "আয়" else "ব্যয়" }
        )
        val doc = ReportBuilder.buildProjectPnlReport(
            projectName = "দুগ্ধ খামার",
            periodLabel = "ডিসেম্বর ২০২৬",
            entries = listOf(
                LedgerEntry(
                    projectId = "r_p1",
                    kind = LedgerKind.INCOME,
                    category = "দুধ বিক্রি",
                    amountMinor = 1_200_000L,
                    date = java.time.LocalDate.of(2026, 12, 18)
                )
            ),
            formatConfig = cfg,
            labels = labels
        )
        val csv = exporter.exportCsv(doc)
        val pdf = exporter.exportPdf(doc)
        try {
            val csvText = csv.readText(Charsets.UTF_8)
            assertTrue("CSV must start with UTF-8 BOM", csvText.startsWith("\uFEFF"))
            assertTrue("CSV must contain Bangla title", csvText.contains("প্রকল্পের লাভ-ক্ষতি · দুগ্ধ খামার"))
            assertTrue("CSV must contain FX rate note", csvText.contains("বিনিময় হার: ১ ডলার = ৳১২০"))
            assertTrue("CSV must contain USD amount", csvText.contains("$১০০.০০"))

            assertPdfHasRenderedInk(pdf)
        } finally {
            csv.delete()
            pdf.delete()
        }
    }

    private fun assertPdfHasRenderedInk(pdf: File) {
        ParcelFileDescriptor.open(pdf, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
            PdfRenderer(pfd).use { renderer ->
                assertTrue(renderer.pageCount >= 1)
                renderer.openPage(0).use { page ->
                    assertTrue("Bangla PDF must render visible ink", renderPageHasInk(page))
                }
            }
        }
    }

    private fun renderPageHasInk(page: PdfRenderer.Page): Boolean {
        val bmp = Bitmap.createBitmap(page.width, page.height, Bitmap.Config.ARGB_8888)
        return try {
            bmp.eraseColor(Color.WHITE)
            page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
            hasNonWhitePixel(bmp)
        } finally {
            bmp.recycle()
        }
    }

    private fun hasNonWhitePixel(bmp: Bitmap): Boolean {
        for (y in 0 until bmp.height step 4) {
            for (x in 0 until bmp.width step 4) {
                if (bmp.getPixel(x, y) != Color.WHITE) return true
            }
        }
        return false
    }

    private suspend fun verifyBackupPreservesSettings(
        ctx: android.content.Context,
        db: FarmBookDatabase,
        prefsRepo: DataStoreUserPreferencesRepository,
        archiveFile: File
    ) {
        prefsRepo.setLanguageTag("bn")
        prefsRepo.setDigitStyle(DigitStylePreference.BENGALI)
        prefsRepo.setDisplayCurrencyAndRate(DisplayCurrency.USD, 125.0, 1_700_000_000_000L)
        prefsRepo.setUnitsAndCurrency(
            currencyCode = "USD",
            weightUnit = WeightUnit.MAUND,
            areaUnit = AreaUnit.BIGHA,
            lengthUnit = LengthUnit.IN,
            temperatureUnit = TemperatureUnit.FAHRENHEIT
        )
        prefsRepo.setLocalConversionSettings(
            eggUnit = EggUnit.HALI,
            feedUnit = FeedUnit.BAG,
            maundKg = 42.0,
            bighaDecimals = 33.5,
            eggTrayCount = 24,
            feedBagKg = 25.0
        )

        val archiveManager = FarmbookArchiveManager(ctx, db, prefsRepo)
        assertTrue(archiveManager.exportArchive(archiveFile, includePhotos = false, passphrase = "s-ok").isSuccess)

        prefsRepo.setLanguageTag("en")
        prefsRepo.setDigitStyle(DigitStylePreference.ENGLISH)
        prefsRepo.setDisplayCurrencyAndRate(DisplayCurrency.BDT, null, null)
        prefsRepo.setUnitsAndCurrency("BDT", WeightUnit.KG, AreaUnit.DECIMAL, LengthUnit.CM, TemperatureUnit.CELSIUS)
        prefsRepo.setLocalConversionSettings(EggUnit.PIECE, FeedUnit.KG, 40.0, 33.0, 30, 50.0)

        assertTrue(archiveManager.restoreFromArchive(archiveFile, "s-ok").isSuccess)
        val restored = prefsRepo.preferences.first()
        assertEquals("bn", restored.languageTag)
        assertEquals(DigitStylePreference.BENGALI, restored.digitStyle)
        assertEquals(DisplayCurrency.USD, restored.displayCurrency)
        assertEquals(125.0, restored.usdToBdtRate ?: 0.0, 1e-6)
        assertEquals(AreaUnit.BIGHA, restored.areaUnit)
        assertEquals(WeightUnit.MAUND, restored.weightUnit)
        assertEquals(EggUnit.HALI, restored.eggUnit)
        assertEquals(FeedUnit.BAG, restored.feedUnit)
        assertEquals(42.0, restored.maundKg, 1e-6)
        assertEquals(33.5, restored.bighaDecimals, 1e-6)
        assertEquals(24, restored.eggTrayCount)
        assertEquals(25.0, restored.feedBagKg, 1e-6)
    }

    private suspend fun restorePreferencesSnapshot(repo: DataStoreUserPreferencesRepository, orig: UserPreferences) {
        repo.setLanguageTag(orig.languageTag)
        repo.setDigitStyle(orig.digitStyle)
        repo.setDisplayCurrencyAndRate(orig.displayCurrency, orig.usdToBdtRate, orig.usdRateUpdatedAtMillis)
        repo.setUnitsAndCurrency(
            currencyCode = orig.currencyCode,
            weightUnit = orig.weightUnit,
            areaUnit = orig.areaUnit,
            lengthUnit = orig.lengthUnit,
            temperatureUnit = orig.temperatureUnit
        )
        repo.setLocalConversionSettings(
            eggUnit = orig.eggUnit,
            feedUnit = orig.feedUnit,
            maundKg = orig.maundKg,
            bighaDecimals = orig.bighaDecimals,
            eggTrayCount = orig.eggTrayCount,
            feedBagKg = orig.feedBagKg
        )
    }
}
