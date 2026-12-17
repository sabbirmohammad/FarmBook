package com.farmbook.app.data

import androidx.room.testing.MigrationTestHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.platform.app.InstrumentationRegistry
import com.farmbook.app.data.local.db.DatabaseMigrations
import com.farmbook.app.data.local.db.FarmBookDatabase
import org.junit.Rule
import org.junit.Test

class RoomMigration3To4Test {
    private val testDbName = "migration-test-db-3-4"

    @get:Rule
    val helper: MigrationTestHelper = MigrationTestHelper(
        InstrumentationRegistry.getInstrumentation(),
        FarmBookDatabase::class.java,
        emptyList(),
        FrameworkSQLiteOpenHelperFactory()
    )

    @Test
    fun migrate3To4PreservesExistingDataAndCreatesCropTables() {
        helper.createDatabase(testDbName, 3).apply {
            execSQL(
                "INSERT INTO farms (id, name, ownerName, currency, defaultAreaUnit, defaultWeightUnit, " +
                    "logoUri, createdAt, updatedAt, deletedAt, syncState) " +
                    "VALUES ('f1', 'Farm 1', 'Owner', 'USD', 'DECIMAL', 'KG', NULL, 1, 1, NULL, 'LOCAL')"
            )
            execSQL(
                "INSERT INTO projects (id, farmId, type, name, status, startDateEpochDay, endDateEpochDay, " +
                    "colorKey, budgetTotalMinor, notes, createdAt, updatedAt, deletedAt, syncState) " +
                    "VALUES ('p1', 'f1', 'CROP', 'West Field', 'ACTIVE', 20000, NULL, 'crop', NULL, " +
                    "NULL, 1, 1, NULL, 'LOCAL')"
            )
            close()
        }

        val migrated = helper.runMigrationsAndValidate(
            testDbName,
            4,
            true,
            DatabaseMigrations.MIGRATION_3_4
        )
        migrated.query("SELECT id, name FROM projects WHERE id = 'p1'").use { cursor ->
            assert(cursor.moveToFirst())
            assert(cursor.getString(1) == "West Field")
        }
        migrated.close()
    }
}
