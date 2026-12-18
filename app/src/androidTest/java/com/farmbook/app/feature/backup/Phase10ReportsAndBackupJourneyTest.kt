package com.farmbook.app.feature.backup

import android.app.NotificationManager
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.room.Room
import androidx.test.platform.app.InstrumentationRegistry
import com.farmbook.app.MainActivity
import com.farmbook.app.core.designsystem.theme.ProjectModuleType
import com.farmbook.app.data.backup.FarmbookArchiveManager
import com.farmbook.app.data.local.db.DatabaseMigrations
import com.farmbook.app.data.local.db.FarmBookDatabase
import com.farmbook.app.data.local.entity.toEntity
import com.farmbook.app.data.worker.FarmNotificationHelper
import com.farmbook.app.domain.backup.BackupException
import com.farmbook.app.domain.backup.BackupFailureReason
import com.farmbook.app.domain.model.Animal
import com.farmbook.app.domain.model.AnimalMode
import com.farmbook.app.domain.model.AnimalSex
import com.farmbook.app.domain.model.AnimalSource
import com.farmbook.app.domain.model.AnimalStatus
import com.farmbook.app.domain.model.Farm
import com.farmbook.app.domain.model.Project
import com.farmbook.app.domain.model.ProjectStatus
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
                DatabaseMigrations.MIGRATION_4_5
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
}
