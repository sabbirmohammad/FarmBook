package com.farmbook.app.data

import androidx.room.testing.MigrationTestHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.platform.app.InstrumentationRegistry
import com.farmbook.app.data.local.db.DatabaseMigrations
import com.farmbook.app.data.local.db.FarmBookDatabase
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class RoomMigration4To5Test {
    private val testDbName = "migration-test-db-4-5"

    @get:Rule
    val helper: MigrationTestHelper = MigrationTestHelper(
        InstrumentationRegistry.getInstrumentation(),
        FarmBookDatabase::class.java,
        emptyList(),
        FrameworkSQLiteOpenHelperFactory()
    )

    @Test
    fun migrate4To5PreservesMoneyRowsAddsFxAuditColumnsAndNormalizesCurrency() {
        helper.createDatabase(testDbName, 4).apply {
            execSQL(
                "INSERT INTO farms (id, name, ownerName, currency, defaultAreaUnit, defaultWeightUnit, " +
                    "logoUri, createdAt, updatedAt, deletedAt, syncState) " +
                    "VALUES ('f1', 'Sonar Bangla Farm', 'Rahim', 'USD', 'DECIMAL', 'KG', NULL, 1, 1, NULL, 'LOCAL')"
            )
            execSQL(
                "INSERT INTO projects (id, farmId, type, name, status, startDateEpochDay, endDateEpochDay, " +
                    "colorKey, budgetTotalMinor, notes, createdAt, updatedAt, deletedAt, syncState) " +
                    "VALUES ('p1', 'f1', 'COW', 'Dairy Shed', 'ACTIVE', 20000, NULL, 'cow', 500000, NULL, " +
                    "1, 1, NULL, 'LOCAL')"
            )
            execSQL(
                "INSERT INTO ledger_entries (id, projectId, unitType, unitId, kind, category, amountMinor, " +
                    "dateEpochDay, qty, unitName, ratePerUnitMinor, partyName, paidAmountMinor, paymentMethod, " +
                    "receiptUri, note, createdAt, updatedAt, deletedAt, syncState) " +
                    "VALUES ('l1', 'p1', NULL, NULL, 'EXPENSE', 'Feed', 245000, 20000, 50.0, 'kg', 4900, " +
                    "'Local Mill', 245000, 'Cash', NULL, 'Dairy feed', 1, 1, NULL, 'LOCAL')"
            )
            execSQL(
                "INSERT INTO plots (id, projectId, name, areaSqm, areaDisplayUnit, soilType, irrigationSource, " +
                    "ownership, leaseCostMinor, lat, lng, boundaryJson, createdAt, updatedAt, deletedAt, syncState) " +
                    "VALUES ('pl1', 'p1', 'South Plot', 1337.8, 'DECIMAL', NULL, NULL, 'LEASED', 1500000, " +
                    "NULL, NULL, NULL, 1, 1, NULL, 'LOCAL')"
            )
            close()
        }

        val migrated = helper.runMigrationsAndValidate(
            testDbName,
            5,
            true,
            DatabaseMigrations.MIGRATION_4_5
        )

        migrated.query("SELECT currency FROM farms WHERE id = 'f1'").use { cursor ->
            assertTrue(cursor.moveToFirst())
            assertEquals("BDT", cursor.getString(0))
        }

        migrated.query(
            "SELECT amountMinor, enteredCurrency, enteredAmountMinor, fxRateUsed FROM ledger_entries WHERE id = 'l1'"
        ).use { cursor ->
            assertTrue(cursor.moveToFirst())
            assertEquals(245_000L, cursor.getLong(0))
            assertTrue(cursor.isNull(1))
            assertTrue(cursor.isNull(2))
            assertTrue(cursor.isNull(3))
        }

        migrated.query("SELECT leaseCostMinor, enteredCurrency FROM plots WHERE id = 'pl1'").use { cursor ->
            assertTrue(cursor.moveToFirst())
            assertEquals(1_500_000L, cursor.getLong(0))
            assertNull(cursor.getString(1))
        }

        migrated.execSQL(
            "INSERT INTO ledger_entries (id, projectId, unitType, unitId, kind, category, amountMinor, " +
                "dateEpochDay, qty, unitName, ratePerUnitMinor, partyName, paidAmountMinor, paymentMethod, " +
                "receiptUri, note, createdAt, updatedAt, deletedAt, syncState, " +
                "enteredCurrency, enteredAmountMinor, fxRateUsed) " +
                "VALUES ('l2', 'p1', NULL, NULL, 'INCOME', 'Sale', 120000, 20001, NULL, NULL, NULL, NULL, " +
                "120000, 'Cash', NULL, NULL, 2, 2, NULL, 'LOCAL', 'USD', 1000, 120.0)"
        )

        migrated.query(
            "SELECT amountMinor, enteredCurrency, enteredAmountMinor, fxRateUsed FROM ledger_entries WHERE id = 'l2'"
        ).use { cursor ->
            assertTrue(cursor.moveToFirst())
            assertEquals(120_000L, cursor.getLong(0))
            assertEquals("USD", cursor.getString(1))
            assertEquals(1000L, cursor.getLong(2))
            assertEquals(120.0, cursor.getDouble(3), 1e-6)
        }
        migrated.close()
    }

    @Test
    fun fullMigrationChain1To5PreservesLegacyData() {
        val dbName = "migration-chain-1-5"
        helper.createDatabase(dbName, 1).apply {
            execSQL(
                "INSERT INTO farms (id, name, ownerName, currency, defaultAreaUnit, defaultWeightUnit, " +
                    "logoUri, createdAt, updatedAt, deletedAt, syncState) " +
                    "VALUES ('f1', 'Legacy Farm', 'Owner', 'USD', 'ACRE', 'KG', NULL, 1, 1, NULL, 'LOCAL')"
            )
            execSQL(
                "INSERT INTO projects (id, farmId, type, name, status, startDateEpochDay, endDateEpochDay, " +
                    "colorKey, budgetTotalMinor, notes, createdAt, updatedAt, deletedAt, syncState) " +
                    "VALUES ('p1', 'f1', 'COW', 'Dairy 1', 'ACTIVE', 20000, NULL, 'cow', 300000, NULL, " +
                    "1, 1, NULL, 'LOCAL')"
            )
            close()
        }

        val v5 = helper.runMigrationsAndValidate(
            dbName,
            5,
            true,
            DatabaseMigrations.MIGRATION_1_2,
            DatabaseMigrations.MIGRATION_2_3,
            DatabaseMigrations.MIGRATION_3_4,
            DatabaseMigrations.MIGRATION_4_5
        )
        v5.query("SELECT currency FROM farms WHERE id = 'f1'").use { c ->
            assertTrue(c.moveToFirst())
            assertEquals("BDT", c.getString(0))
        }
        v5.query("SELECT budgetTotalMinor FROM projects WHERE id = 'p1'").use { c ->
            assertTrue(c.moveToFirst())
            assertEquals(300_000L, c.getLong(0))
        }
        v5.close()
    }
}
