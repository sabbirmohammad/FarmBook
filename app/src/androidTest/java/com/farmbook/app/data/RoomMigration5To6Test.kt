package com.farmbook.app.data

import androidx.room.testing.MigrationTestHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.platform.app.InstrumentationRegistry
import com.farmbook.app.data.local.db.DatabaseMigrations
import com.farmbook.app.data.local.db.FarmBookDatabase
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class RoomMigration5To6Test {
    private val testDbName = "migration-test-db-5-6"

    @get:Rule
    val helper: MigrationTestHelper = MigrationTestHelper(
        InstrumentationRegistry.getInstrumentation(),
        FarmBookDatabase::class.java,
        emptyList(),
        FrameworkSQLiteOpenHelperFactory()
    )

    @Test
    fun migrate5To6PreservesExistingFarmDataAndCreatesCareRoutinesTable() {
        helper.createDatabase(testDbName, 5).apply {
            execSQL(
                "INSERT INTO farms (id, name, ownerName, currency, defaultAreaUnit, defaultWeightUnit, " +
                    "logoUri, createdAt, updatedAt, deletedAt, syncState) " +
                    "VALUES ('f1', 'Sonar Farm', 'Karim', 'BDT', 'DECIMAL', 'KG', NULL, 1, 1, NULL, 'LOCAL')"
            )
            execSQL(
                "INSERT INTO projects (id, farmId, type, name, status, startDateEpochDay, endDateEpochDay, " +
                    "colorKey, budgetTotalMinor, notes, createdAt, updatedAt, deletedAt, syncState) " +
                    "VALUES ('p1', 'f1', 'COW', 'Dairy Herd', 'ACTIVE', 20100, NULL, 'cow', 800000, NULL, " +
                    "1, 1, NULL, 'LOCAL')"
            )
            close()
        }

        val migrated = helper.runMigrationsAndValidate(
            testDbName,
            6,
            true,
            DatabaseMigrations.MIGRATION_5_6
        )

        migrated.query("SELECT name FROM projects WHERE id = 'p1'").use { cursor ->
            assertTrue(cursor.moveToFirst())
            assertEquals("Dairy Herd", cursor.getString(0))
        }

        migrated.execSQL(
            "INSERT INTO care_routines (id, projectId, sector, targetUnitId, targetUnitLabel, category, title, " +
                "doseOrQty, doctorOrAdvisor, startDateEpochDay, intervalAmount, intervalUnit, reminderHour, " +
                "reminderMinute, extraTimesCsv, nextDueAtMillis, lastCompletedAtMillis, lastNotifiedAtMillis, " +
                "active, note, createdAt, updatedAt, deletedAt, syncState) VALUES " +
                "('r1', 'p1', 'COW', NULL, NULL, 'VACCINE', 'FMD Vaccine', '2 ml', 'Dr. Hasan', 20100, 6, " +
                "'MONTHS', 9, 0, NULL, 1735000000000, NULL, NULL, 1, NULL, 1, 1, NULL, 'LOCAL')"
        )
        migrated.query("SELECT title, doctorOrAdvisor, intervalAmount, intervalUnit FROM care_routines WHERE id = 'r1'")
            .use { cursor ->
                assertTrue(cursor.moveToFirst())
                assertEquals("FMD Vaccine", cursor.getString(0))
                assertEquals("Dr. Hasan", cursor.getString(1))
                assertEquals(6, cursor.getInt(2))
                assertEquals("MONTHS", cursor.getString(3))
            }
        migrated.close()
    }
}
