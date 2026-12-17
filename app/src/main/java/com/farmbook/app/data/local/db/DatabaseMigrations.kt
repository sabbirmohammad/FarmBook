package com.farmbook.app.data.local.db

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

/**
 * Schema migrations for FarmBookDatabase. Every table addition preserves all user data cleanly.
 */
object DatabaseMigrations {

    val MIGRATION_1_2: Migration = object : Migration(1, 2) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL(
                "CREATE TABLE IF NOT EXISTS `houses` (" +
                    "`id` TEXT NOT NULL, `projectId` TEXT NOT NULL, `name` TEXT NOT NULL, " +
                    "`capacity` INTEGER NOT NULL, `houseType` TEXT NOT NULL, " +
                    "`createdAt` INTEGER NOT NULL, `updatedAt` INTEGER NOT NULL, `deletedAt` INTEGER, " +
                    "`syncState` TEXT NOT NULL, PRIMARY KEY(`id`), " +
                    "FOREIGN KEY(`projectId`) REFERENCES `projects`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE)"
            )
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_houses_projectId` ON `houses` (`projectId`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_houses_deletedAt` ON `houses` (`deletedAt`)")

            db.execSQL(
                "CREATE TABLE IF NOT EXISTS `batches` (" +
                    "`id` TEXT NOT NULL, `projectId` TEXT NOT NULL, `houseId` TEXT, `batchCode` TEXT NOT NULL, " +
                    "`batchType` TEXT NOT NULL, `strain` TEXT NOT NULL, `placementDateEpochDay` INTEGER NOT NULL, " +
                    "`initialCount` INTEGER NOT NULL, `chickCostMinor` INTEGER NOT NULL, `status` TEXT NOT NULL, " +
                    "`closedDateEpochDay` INTEGER, `note` TEXT, `createdAt` INTEGER NOT NULL, " +
                    "`updatedAt` INTEGER NOT NULL, `deletedAt` INTEGER, `syncState` TEXT NOT NULL, " +
                    "PRIMARY KEY(`id`), " +
                    "FOREIGN KEY(`projectId`) REFERENCES `projects`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE)"
            )
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_batches_projectId` ON `batches` (`projectId`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_batches_status` ON `batches` (`status`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_batches_deletedAt` ON `batches` (`deletedAt`)")

            db.execSQL(
                "CREATE TABLE IF NOT EXISTS `batch_dailies` (" +
                    "`id` TEXT NOT NULL, `batchId` TEXT NOT NULL, `dateEpochDay` INTEGER NOT NULL, " +
                    "`feedKg` REAL NOT NULL, `feedName` TEXT, `waterL` REAL, `mortalityCount` INTEGER NOT NULL, " +
                    "`cullCount` INTEGER NOT NULL, `deadCauses` TEXT, `litterNote` TEXT, `tempC` REAL, " +
                    "`createdAt` INTEGER NOT NULL, `updatedAt` INTEGER NOT NULL, `deletedAt` INTEGER, " +
                    "`syncState` TEXT NOT NULL, PRIMARY KEY(`id`), " +
                    "FOREIGN KEY(`batchId`) REFERENCES `batches`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE)"
            )
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_batch_dailies_batchId` ON `batch_dailies` (`batchId`)")
            db.execSQL(
                "CREATE INDEX IF NOT EXISTS `index_batch_dailies_dateEpochDay` ON `batch_dailies` (`dateEpochDay`)"
            )
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_batch_dailies_deletedAt` ON `batch_dailies` (`deletedAt`)")

            db.execSQL(
                "CREATE TABLE IF NOT EXISTS `batch_weighings` (" +
                    "`id` TEXT NOT NULL, `batchId` TEXT NOT NULL, `dateEpochDay` INTEGER NOT NULL, " +
                    "`ageDays` INTEGER NOT NULL, `sampleCount` INTEGER NOT NULL, `totalWeightKg` REAL NOT NULL, " +
                    "`avgWeightG` REAL NOT NULL, `uniformityPct` REAL, `cvPct` REAL, `fcrSoFar` REAL, " +
                    "`createdAt` INTEGER NOT NULL, `updatedAt` INTEGER NOT NULL, `deletedAt` INTEGER, " +
                    "`syncState` TEXT NOT NULL, PRIMARY KEY(`id`), " +
                    "FOREIGN KEY(`batchId`) REFERENCES `batches`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE)"
            )
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_batch_weighings_batchId` ON `batch_weighings` (`batchId`)")
            db.execSQL(
                "CREATE INDEX IF NOT EXISTS `index_batch_weighings_dateEpochDay` ON `batch_weighings` (`dateEpochDay`)"
            )
            db.execSQL(
                "CREATE INDEX IF NOT EXISTS `index_batch_weighings_deletedAt` ON `batch_weighings` (`deletedAt`)"
            )

            db.execSQL(
                "CREATE TABLE IF NOT EXISTS `egg_records` (" +
                    "`id` TEXT NOT NULL, `batchId` TEXT NOT NULL, `dateEpochDay` INTEGER NOT NULL, " +
                    "`goodCount` INTEGER NOT NULL, `crackedCount` INTEGER NOT NULL, `brokenCount` INTEGER NOT NULL, " +
                    "`weightAvgG` REAL, `traysSold` INTEGER, `saleAmountMinor` INTEGER, " +
                    "`createdAt` INTEGER NOT NULL, `updatedAt` INTEGER NOT NULL, `deletedAt` INTEGER, " +
                    "`syncState` TEXT NOT NULL, PRIMARY KEY(`id`), " +
                    "FOREIGN KEY(`batchId`) REFERENCES `batches`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE)"
            )
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_egg_records_batchId` ON `egg_records` (`batchId`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_egg_records_dateEpochDay` ON `egg_records` (`dateEpochDay`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_egg_records_deletedAt` ON `egg_records` (`deletedAt`)")

            db.execSQL(
                "CREATE TABLE IF NOT EXISTS `batch_health_events` (" +
                    "`id` TEXT NOT NULL, `batchId` TEXT NOT NULL, `dateEpochDay` INTEGER NOT NULL, " +
                    "`type` TEXT NOT NULL, `name` TEXT NOT NULL, `withdrawalDays` INTEGER, " +
                    "`nextDueDateEpochDay` INTEGER, `costMinor` INTEGER, `done` INTEGER NOT NULL, " +
                    "`createdAt` INTEGER NOT NULL, `updatedAt` INTEGER NOT NULL, `deletedAt` INTEGER, " +
                    "`syncState` TEXT NOT NULL, PRIMARY KEY(`id`), " +
                    "FOREIGN KEY(`batchId`) REFERENCES `batches`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE)"
            )
            db.execSQL(
                "CREATE INDEX IF NOT EXISTS `index_batch_health_events_batchId` ON `batch_health_events` (`batchId`)"
            )
            db.execSQL(
                "CREATE INDEX IF NOT EXISTS `index_batch_health_events_dateEpochDay` " +
                    "ON `batch_health_events` (`dateEpochDay`)"
            )
            db.execSQL(
                "CREATE INDEX IF NOT EXISTS `index_batch_health_events_deletedAt` " +
                    "ON `batch_health_events` (`deletedAt`)"
            )

            db.execSQL(
                "CREATE TABLE IF NOT EXISTS `standard_curves` (" +
                    "`id` TEXT NOT NULL, `strain` TEXT NOT NULL, `birdType` TEXT NOT NULL, " +
                    "`dayOrWeek` INTEGER NOT NULL, `targetWeightG` REAL NOT NULL, " +
                    "`targetMortalityPct` REAL NOT NULL, `targetFcr` REAL NOT NULL, `targetHenDayPct` REAL, " +
                    "`createdAt` INTEGER NOT NULL, `updatedAt` INTEGER NOT NULL, `deletedAt` INTEGER, " +
                    "`syncState` TEXT NOT NULL, PRIMARY KEY(`id`))"
            )
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_standard_curves_strain` ON `standard_curves` (`strain`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_standard_curves_birdType` ON `standard_curves` (`birdType`)")
            db.execSQL(
                "CREATE INDEX IF NOT EXISTS `index_standard_curves_deletedAt` ON `standard_curves` (`deletedAt`)"
            )
        }
    }
}
