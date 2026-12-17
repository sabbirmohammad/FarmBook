package com.farmbook.app.data

import androidx.room.testing.MigrationTestHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.platform.app.InstrumentationRegistry
import com.farmbook.app.data.local.db.DatabaseMigrations
import com.farmbook.app.data.local.db.FarmBookDatabase
import org.junit.Rule
import org.junit.Test

class RoomMigration1To2Test {
    private val testDbName = "migration-test-db"

    @get:Rule
    val helper: MigrationTestHelper = MigrationTestHelper(
        InstrumentationRegistry.getInstrumentation(),
        FarmBookDatabase::class.java,
        emptyList(),
        FrameworkSQLiteOpenHelperFactory()
    )

    @Test
    fun migrate1To2PreservesProjectsAndCreatesPoultryTables() {
        helper.createDatabase(testDbName, 1).apply {
            execSQL(
                "INSERT INTO farms (id, name, ownerName, currency, defaultAreaUnit, defaultWeightUnit, " +
                    "logoUri, createdAt, updatedAt, deletedAt, syncState) " +
                    "VALUES ('f1', 'Farm 1', 'Owner', 'USD', 'ACRE', 'KG', NULL, 1, 1, NULL, 'LOCAL')"
            )
            execSQL(
                "INSERT INTO projects (id, farmId, type, name, status, startDateEpochDay, endDateEpochDay, " +
                    "colorKey, budgetTotalMinor, notes, createdAt, updatedAt, deletedAt, syncState) " +
                    "VALUES ('p1', 'f1', 'POULTRY', 'Broilers', 'ACTIVE', 20000, NULL, 'poultry', NULL, " +
                    "NULL, 1, 1, NULL, 'LOCAL')"
            )
            close()
        }

        val migrated = helper.runMigrationsAndValidate(
            testDbName,
            2,
            true,
            DatabaseMigrations.MIGRATION_1_2
        )
        migrated.query("SELECT id, name FROM projects WHERE id = 'p1'").use { cursor ->
            assert(cursor.moveToFirst())
            assert(cursor.getString(1) == "Broilers")
        }
        migrated.close()
    }
}
