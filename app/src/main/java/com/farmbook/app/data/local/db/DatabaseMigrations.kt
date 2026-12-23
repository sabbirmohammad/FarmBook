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

    val MIGRATION_2_3: Migration = object : Migration(2, 3) {
        override fun migrate(db: SupportSQLiteDatabase) {
            createFishInfrastructureTables(db)
            createFishProductionTables(db)
        }
    }

    private fun createFishInfrastructureTables(db: SupportSQLiteDatabase) {
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `ponds` (" +
                "`id` TEXT NOT NULL, `projectId` TEXT NOT NULL, `name` TEXT NOT NULL, " +
                "`areaSqm` REAL NOT NULL, `areaDisplayUnit` TEXT NOT NULL, " +
                "`avgDepthM` REAL NOT NULL, `waterSource` TEXT NOT NULL, " +
                "`createdAt` INTEGER NOT NULL, `updatedAt` INTEGER NOT NULL, `deletedAt` INTEGER, " +
                "`syncState` TEXT NOT NULL, PRIMARY KEY(`id`), " +
                "FOREIGN KEY(`projectId`) REFERENCES `projects`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE)"
        )
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_ponds_projectId` ON `ponds` (`projectId`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_ponds_deletedAt` ON `ponds` (`deletedAt`)")

        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `cycles` (" +
                "`id` TEXT NOT NULL, `pondId` TEXT NOT NULL, `code` TEXT NOT NULL, " +
                "`startDateEpochDay` INTEGER NOT NULL, `prepDone` INTEGER NOT NULL, `status` TEXT NOT NULL, " +
                "`harvestedDateEpochDay` INTEGER, `createdAt` INTEGER NOT NULL, `updatedAt` INTEGER NOT NULL, " +
                "`deletedAt` INTEGER, `syncState` TEXT NOT NULL, PRIMARY KEY(`id`), " +
                "FOREIGN KEY(`pondId`) REFERENCES `ponds`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE)"
        )
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_cycles_pondId` ON `cycles` (`pondId`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_cycles_status` ON `cycles` (`status`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_cycles_deletedAt` ON `cycles` (`deletedAt`)")

        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `stockings` (" +
                "`id` TEXT NOT NULL, `cycleId` TEXT NOT NULL, `species` TEXT NOT NULL, " +
                "`count` INTEGER NOT NULL, `avgWeightG` REAL NOT NULL, `totalBiomassKg` REAL NOT NULL, " +
                "`costMinor` INTEGER NOT NULL, `source` TEXT, `dateEpochDay` INTEGER NOT NULL, " +
                "`createdAt` INTEGER NOT NULL, `updatedAt` INTEGER NOT NULL, `deletedAt` INTEGER, " +
                "`syncState` TEXT NOT NULL, PRIMARY KEY(`id`), " +
                "FOREIGN KEY(`cycleId`) REFERENCES `cycles`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE)"
        )
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_stockings_cycleId` ON `stockings` (`cycleId`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_stockings_deletedAt` ON `stockings` (`deletedAt`)")

        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `water_qualities` (" +
                "`id` TEXT NOT NULL, `pondId` TEXT NOT NULL, `cycleId` TEXT, " +
                "`dateTimeMillis` INTEGER NOT NULL, `doMgL` REAL, `ph` REAL, `tempC` REAL, " +
                "`ammoniaMgL` REAL, `nitriteMgL` REAL, `salinityPpt` REAL, `turbidityCm` REAL, " +
                "`alkalinityMgL` REAL, `createdAt` INTEGER NOT NULL, `updatedAt` INTEGER NOT NULL, " +
                "`deletedAt` INTEGER, `syncState` TEXT NOT NULL, PRIMARY KEY(`id`), " +
                "FOREIGN KEY(`pondId`) REFERENCES `ponds`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE)"
        )
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_water_qualities_pondId` ON `water_qualities` (`pondId`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_water_qualities_cycleId` ON `water_qualities` (`cycleId`)")
        db.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_water_qualities_dateTimeMillis` " +
                "ON `water_qualities` (`dateTimeMillis`)"
        )
        db.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_water_qualities_deletedAt` ON `water_qualities` (`deletedAt`)"
        )

        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `safe_ranges` (" +
                "`id` TEXT NOT NULL, `species` TEXT NOT NULL, `parameter` TEXT NOT NULL, " +
                "`minOk` REAL NOT NULL, `maxOk` REAL NOT NULL, `warnLow` REAL, `warnHigh` REAL, " +
                "`createdAt` INTEGER NOT NULL, `updatedAt` INTEGER NOT NULL, `deletedAt` INTEGER, " +
                "`syncState` TEXT NOT NULL, PRIMARY KEY(`id`))"
        )
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_safe_ranges_parameter` ON `safe_ranges` (`parameter`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_safe_ranges_deletedAt` ON `safe_ranges` (`deletedAt`)")
    }

    private fun createFishProductionTables(db: SupportSQLiteDatabase) {
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `fish_samplings` (" +
                "`id` TEXT NOT NULL, `cycleId` TEXT NOT NULL, `dateEpochDay` INTEGER NOT NULL, " +
                "`sampleCount` INTEGER NOT NULL, `totalWeightG` REAL NOT NULL, `avgWeightG` REAL NOT NULL, " +
                "`adgGPerDay` REAL, `sgrPct` REAL, `estimatedSurvivors` INTEGER NOT NULL, " +
                "`biomassKg` REAL NOT NULL, `createdAt` INTEGER NOT NULL, `updatedAt` INTEGER NOT NULL, " +
                "`deletedAt` INTEGER, `syncState` TEXT NOT NULL, PRIMARY KEY(`id`), " +
                "FOREIGN KEY(`cycleId`) REFERENCES `cycles`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE)"
        )
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_fish_samplings_cycleId` ON `fish_samplings` (`cycleId`)")
        db.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_fish_samplings_dateEpochDay` ON `fish_samplings` (`dateEpochDay`)"
        )
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_fish_samplings_deletedAt` ON `fish_samplings` (`deletedAt`)")

        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `fish_feed_logs` (" +
                "`id` TEXT NOT NULL, `cycleId` TEXT NOT NULL, `dateEpochDay` INTEGER NOT NULL, " +
                "`itemId` TEXT, `feedName` TEXT NOT NULL, `qtyKg` REAL NOT NULL, `proteinPct` REAL, " +
                "`feedingRatePctBiomass` REAL, `costMinor` INTEGER NOT NULL, " +
                "`createdAt` INTEGER NOT NULL, `updatedAt` INTEGER NOT NULL, `deletedAt` INTEGER, " +
                "`syncState` TEXT NOT NULL, PRIMARY KEY(`id`), " +
                "FOREIGN KEY(`cycleId`) REFERENCES `cycles`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE)"
        )
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_fish_feed_logs_cycleId` ON `fish_feed_logs` (`cycleId`)")
        db.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_fish_feed_logs_dateEpochDay` ON `fish_feed_logs` (`dateEpochDay`)"
        )
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_fish_feed_logs_deletedAt` ON `fish_feed_logs` (`deletedAt`)")

        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `pond_events` (" +
                "`id` TEXT NOT NULL, `cycleId` TEXT NOT NULL, `dateEpochDay` INTEGER NOT NULL, " +
                "`type` TEXT NOT NULL, `productOrAction` TEXT NOT NULL, `qtyText` TEXT, " +
                "`costMinor` INTEGER, `note` TEXT, `createdAt` INTEGER NOT NULL, `updatedAt` INTEGER NOT NULL, " +
                "`deletedAt` INTEGER, `syncState` TEXT NOT NULL, PRIMARY KEY(`id`), " +
                "FOREIGN KEY(`cycleId`) REFERENCES `cycles`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE)"
        )
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_pond_events_cycleId` ON `pond_events` (`cycleId`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_pond_events_dateEpochDay` ON `pond_events` (`dateEpochDay`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_pond_events_deletedAt` ON `pond_events` (`deletedAt`)")

        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `fish_harvests` (" +
                "`id` TEXT NOT NULL, `cycleId` TEXT NOT NULL, `dateEpochDay` INTEGER NOT NULL, " +
                "`partialOrFinal` TEXT NOT NULL, `species` TEXT NOT NULL, `kgHarvested` REAL NOT NULL, " +
                "`avgWeightG` REAL, `pricePerKgMinor` INTEGER NOT NULL, `totalAmountMinor` INTEGER NOT NULL, " +
                "`buyer` TEXT, `createdAt` INTEGER NOT NULL, `updatedAt` INTEGER NOT NULL, " +
                "`deletedAt` INTEGER, `syncState` TEXT NOT NULL, PRIMARY KEY(`id`), " +
                "FOREIGN KEY(`cycleId`) REFERENCES `cycles`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE)"
        )
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_fish_harvests_cycleId` ON `fish_harvests` (`cycleId`)")
        db.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_fish_harvests_dateEpochDay` ON `fish_harvests` (`dateEpochDay`)"
        )
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_fish_harvests_deletedAt` ON `fish_harvests` (`deletedAt`)")
    }

    val MIGRATION_3_4: Migration = object : Migration(3, 4) {
        override fun migrate(db: SupportSQLiteDatabase) {
            createCropBaseTables(db)
            createCropCareTables(db)
        }
    }

    private fun createCropBaseTables(db: SupportSQLiteDatabase) {
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `plots` (" +
                "`id` TEXT NOT NULL, `projectId` TEXT NOT NULL, `name` TEXT NOT NULL, " +
                "`areaSqm` REAL NOT NULL, `areaDisplayUnit` TEXT NOT NULL, `soilType` TEXT, " +
                "`irrigationSource` TEXT, `ownership` TEXT NOT NULL, `leaseCostMinor` INTEGER, " +
                "`lat` REAL, `lng` REAL, `boundaryJson` TEXT, " +
                "`createdAt` INTEGER NOT NULL, `updatedAt` INTEGER NOT NULL, `deletedAt` INTEGER, " +
                "`syncState` TEXT NOT NULL, PRIMARY KEY(`id`), " +
                "FOREIGN KEY(`projectId`) REFERENCES `projects`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE)"
        )
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_plots_projectId` ON `plots` (`projectId`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_plots_deletedAt` ON `plots` (`deletedAt`)")

        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `crop_cycles` (" +
                "`id` TEXT NOT NULL, `plotId` TEXT NOT NULL, `crop` TEXT NOT NULL, " +
                "`variety` TEXT, `season` TEXT NOT NULL, `sowDateEpochDay` INTEGER, " +
                "`expectedHarvestDateEpochDay` INTEGER, `seedQtyKg` REAL, `seedCostMinor` INTEGER, " +
                "`stage` TEXT NOT NULL, `status` TEXT NOT NULL, " +
                "`createdAt` INTEGER NOT NULL, `updatedAt` INTEGER NOT NULL, `deletedAt` INTEGER, " +
                "`syncState` TEXT NOT NULL, PRIMARY KEY(`id`), " +
                "FOREIGN KEY(`plotId`) REFERENCES `plots`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE)"
        )
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_crop_cycles_plotId` ON `crop_cycles` (`plotId`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_crop_cycles_status` ON `crop_cycles` (`status`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_crop_cycles_deletedAt` ON `crop_cycles` (`deletedAt`)")

        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `crop_activities` (" +
                "`id` TEXT NOT NULL, `cycleId` TEXT NOT NULL, `dateEpochDay` INTEGER NOT NULL, " +
                "`type` TEXT NOT NULL, `product` TEXT, `dose` TEXT, `qty` REAL, `unit` TEXT, " +
                "`nPct` REAL, `pPct` REAL, `kPct` REAL, `hours` REAL, `costMinor` INTEGER, " +
                "`phiDays` INTEGER, `note` TEXT, " +
                "`createdAt` INTEGER NOT NULL, `updatedAt` INTEGER NOT NULL, `deletedAt` INTEGER, " +
                "`syncState` TEXT NOT NULL, PRIMARY KEY(`id`), " +
                "FOREIGN KEY(`cycleId`) REFERENCES `crop_cycles`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE)"
        )
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_crop_activities_cycleId` ON `crop_activities` (`cycleId`)")
        db.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_crop_activities_dateEpochDay` ON `crop_activities` (`dateEpochDay`)"
        )
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_crop_activities_deletedAt` ON `crop_activities` (`deletedAt`)")
    }

    private fun createCropCareTables(db: SupportSQLiteDatabase) {
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `scoutings` (" +
                "`id` TEXT NOT NULL, `cycleId` TEXT NOT NULL, `dateEpochDay` INTEGER NOT NULL, " +
                "`kind` TEXT NOT NULL, `severity1to5` INTEGER NOT NULL, `lat` REAL, `lng` REAL, " +
                "`photoUri` TEXT, `note` TEXT, " +
                "`createdAt` INTEGER NOT NULL, `updatedAt` INTEGER NOT NULL, `deletedAt` INTEGER, " +
                "`syncState` TEXT NOT NULL, PRIMARY KEY(`id`), " +
                "FOREIGN KEY(`cycleId`) REFERENCES `crop_cycles`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE)"
        )
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_scoutings_cycleId` ON `scoutings` (`cycleId`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_scoutings_dateEpochDay` ON `scoutings` (`dateEpochDay`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_scoutings_deletedAt` ON `scoutings` (`deletedAt`)")

        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `rainfalls` (" +
                "`id` TEXT NOT NULL, `projectId` TEXT NOT NULL, `plotId` TEXT, " +
                "`dateEpochDay` INTEGER NOT NULL, `mm` REAL NOT NULL, " +
                "`createdAt` INTEGER NOT NULL, `updatedAt` INTEGER NOT NULL, `deletedAt` INTEGER, " +
                "`syncState` TEXT NOT NULL, PRIMARY KEY(`id`), " +
                "FOREIGN KEY(`projectId`) REFERENCES `projects`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE)"
        )
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_rainfalls_projectId` ON `rainfalls` (`projectId`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_rainfalls_dateEpochDay` ON `rainfalls` (`dateEpochDay`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_rainfalls_deletedAt` ON `rainfalls` (`deletedAt`)")

        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `soil_tests` (" +
                "`id` TEXT NOT NULL, `plotId` TEXT NOT NULL, `dateEpochDay` INTEGER NOT NULL, " +
                "`ph` REAL NOT NULL, `nKgHa` REAL, `pKgHa` REAL, `kKgHa` REAL, " +
                "`organicCarbonPct` REAL, `ecDsM` REAL, `lab` TEXT, " +
                "`createdAt` INTEGER NOT NULL, `updatedAt` INTEGER NOT NULL, `deletedAt` INTEGER, " +
                "`syncState` TEXT NOT NULL, PRIMARY KEY(`id`), " +
                "FOREIGN KEY(`plotId`) REFERENCES `plots`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE)"
        )
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_soil_tests_plotId` ON `soil_tests` (`plotId`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_soil_tests_dateEpochDay` ON `soil_tests` (`dateEpochDay`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_soil_tests_deletedAt` ON `soil_tests` (`deletedAt`)")

        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `crop_harvests` (" +
                "`id` TEXT NOT NULL, `cycleId` TEXT NOT NULL, `dateEpochDay` INTEGER NOT NULL, " +
                "`qtyKg` REAL NOT NULL, `moisturePct` REAL, `grade` TEXT, `storageLocation` TEXT, " +
                "`soldQtyKg` REAL, `pricePerKgMinor` INTEGER, `totalRevenueMinor` INTEGER NOT NULL, " +
                "`buyer` TEXT, `lossQtyKg` REAL, " +
                "`createdAt` INTEGER NOT NULL, `updatedAt` INTEGER NOT NULL, `deletedAt` INTEGER, " +
                "`syncState` TEXT NOT NULL, PRIMARY KEY(`id`), " +
                "FOREIGN KEY(`cycleId`) REFERENCES `crop_cycles`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE)"
        )
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_crop_harvests_cycleId` ON `crop_harvests` (`cycleId`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_crop_harvests_dateEpochDay` ON `crop_harvests` (`dateEpochDay`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_crop_harvests_deletedAt` ON `crop_harvests` (`deletedAt`)")
    }

    val MIGRATION_4_5: Migration = object : Migration(4, 5) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL("UPDATE `farms` SET `currency` = 'BDT'")
            MONEY_AUDIT_TABLES.forEach { table ->
                db.execSQL("ALTER TABLE `$table` ADD COLUMN `enteredCurrency` TEXT")
                db.execSQL("ALTER TABLE `$table` ADD COLUMN `enteredAmountMinor` INTEGER")
                db.execSQL("ALTER TABLE `$table` ADD COLUMN `fxRateUsed` REAL")
            }
        }
    }

    val MIGRATION_5_6: Migration = object : Migration(5, 6) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL(
                "CREATE TABLE IF NOT EXISTS `care_routines` (`id` TEXT NOT NULL, `projectId` TEXT, " +
                    "`sector` TEXT NOT NULL, `targetUnitId` TEXT, `targetUnitLabel` TEXT, " +
                    "`category` TEXT NOT NULL, `title` TEXT NOT NULL, `doseOrQty` TEXT, " +
                    "`doctorOrAdvisor` TEXT, `startDateEpochDay` INTEGER NOT NULL, " +
                    "`intervalAmount` INTEGER NOT NULL, `intervalUnit` TEXT NOT NULL, " +
                    "`reminderHour` INTEGER NOT NULL, `reminderMinute` INTEGER NOT NULL, " +
                    "`extraTimesCsv` TEXT, `nextDueAtMillis` INTEGER NOT NULL, " +
                    "`lastCompletedAtMillis` INTEGER, `lastNotifiedAtMillis` INTEGER, " +
                    "`active` INTEGER NOT NULL, `note` TEXT, `createdAt` INTEGER NOT NULL, " +
                    "`updatedAt` INTEGER NOT NULL, `deletedAt` INTEGER, `syncState` TEXT NOT NULL, " +
                    "PRIMARY KEY(`id`))"
            )
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_care_routines_projectId` ON `care_routines` (`projectId`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_care_routines_sector` ON `care_routines` (`sector`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_care_routines_active` ON `care_routines` (`active`)")
            db.execSQL(
                "CREATE INDEX IF NOT EXISTS `index_care_routines_nextDueAtMillis` " +
                    "ON `care_routines` (`nextDueAtMillis`)"
            )
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_care_routines_deletedAt` ON `care_routines` (`deletedAt`)")
        }
    }

    val MIGRATION_6_7: Migration = object : Migration(6, 7) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL("ALTER TABLE `inventory_items` ADD COLUMN `projectId` TEXT")
            db.execSQL(
                "CREATE INDEX IF NOT EXISTS `index_inventory_items_projectId` " +
                    "ON `inventory_items` (`projectId`)"
            )
            db.execSQL(
                "UPDATE `inventory_items` SET `projectId` = (" +
                    "SELECT sm.projectId FROM `stock_movements` sm " +
                    "WHERE sm.itemId = `inventory_items`.id AND sm.projectId IS NOT NULL AND sm.deletedAt IS NULL " +
                    "ORDER BY sm.dateEpochDay DESC LIMIT 1" +
                    ") WHERE `projectId` IS NULL"
            )
            db.execSQL("ALTER TABLE `standard_curves` ADD COLUMN `projectId` TEXT")
            db.execSQL(
                "CREATE INDEX IF NOT EXISTS `index_standard_curves_projectId` " +
                    "ON `standard_curves` (`projectId`)"
            )
        }
    }

    private val MONEY_AUDIT_TABLES = listOf(
        "projects",
        "ledger_entries",
        "capital_assets",
        "workers",
        "wage_payments",
        "stock_movements",
        "animals",
        "health_events",
        "feed_logs",
        "batches",
        "egg_records",
        "batch_health_events",
        "stockings",
        "fish_feed_logs",
        "pond_events",
        "fish_harvests",
        "plots",
        "crop_cycles",
        "crop_activities",
        "crop_harvests"
    )
}
