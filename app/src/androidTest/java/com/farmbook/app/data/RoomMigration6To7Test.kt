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

class RoomMigration6To7Test {
    private val testDbName = "migration-test-db-6-7"

    @get:Rule
    val helper: MigrationTestHelper = MigrationTestHelper(
        InstrumentationRegistry.getInstrumentation(),
        FarmBookDatabase::class.java,
        emptyList(),
        FrameworkSQLiteOpenHelperFactory()
    )

    @Test
    fun migrate6To7BackfillsInventoryProjectIdAndAddsCurveScopeColumn() {
        helper.createDatabase(testDbName, 6).apply {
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
            execSQL(
                "INSERT INTO inventory_items (id, farmId, name, category, unit, minStock, createdAt, updatedAt, " +
                    "deletedAt, syncState) VALUES " +
                    "('inv-1', 'f1', 'Dairy Feed', 'FEED', 'kg', 50.0, 1, 1, NULL, 'LOCAL')"
            )
            execSQL(
                "INSERT INTO stock_movements (id, itemId, projectId, qtyDelta, unitCostMinor, dateEpochDay, " +
                    "reason, linkedLogId, createdAt, updatedAt, deletedAt, syncState) VALUES " +
                    "('mov-1', 'inv-1', 'p1', 100.0, 5000, 20100, 'PURCHASE', NULL, 1, 1, NULL, 'LOCAL')"
            )
            execSQL(
                "INSERT INTO standard_curves (id, strain, birdType, dayOrWeek, targetWeightG, " +
                    "targetMortalityPct, targetFcr, targetHenDayPct, createdAt, updatedAt, deletedAt, syncState) " +
                    "VALUES ('std-cobb-7', 'Cobb 500', 'BROILER', 7, 195.0, 0.8, 0.88, NULL, 1, 1, NULL, 'LOCAL')"
            )
            close()
        }

        val migrated = helper.runMigrationsAndValidate(
            testDbName,
            7,
            true,
            DatabaseMigrations.MIGRATION_6_7
        )

        migrated.query("SELECT projectId FROM inventory_items WHERE id = 'inv-1'").use { cursor ->
            assertTrue(cursor.moveToFirst())
            assertEquals("p1", cursor.getString(0))
        }

        migrated.query("SELECT projectId, targetWeightG FROM standard_curves WHERE id = 'std-cobb-7'")
            .use { cursor ->
                assertTrue(cursor.moveToFirst())
                assertTrue(cursor.isNull(0))
                assertEquals(195.0, cursor.getDouble(1), 0.01)
            }
        migrated.close()
    }
}
