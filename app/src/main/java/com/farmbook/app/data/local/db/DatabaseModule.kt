package com.farmbook.app.data.local.db

import android.content.Context
import androidx.room.Room
import com.farmbook.app.data.local.dao.AnimalDao
import com.farmbook.app.data.local.dao.CareRoutineDao
import com.farmbook.app.data.local.dao.CowEventDao
import com.farmbook.app.data.local.dao.CropCareDao
import com.farmbook.app.data.local.dao.CropDao
import com.farmbook.app.data.local.dao.FarmDao
import com.farmbook.app.data.local.dao.FishCareDao
import com.farmbook.app.data.local.dao.FishDao
import com.farmbook.app.data.local.dao.LabourInventoryDao
import com.farmbook.app.data.local.dao.LedgerDao
import com.farmbook.app.data.local.dao.PoultryCareDao
import com.farmbook.app.data.local.dao.PoultryDao
import com.farmbook.app.data.local.dao.TaskNoteDao
import com.farmbook.app.data.local.dao.WeightMilkDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): FarmBookDatabase = Room.databaseBuilder(
        context,
        FarmBookDatabase::class.java,
        FarmBookDatabase.DB_NAME
    )
        .addMigrations(
            DatabaseMigrations.MIGRATION_1_2,
            DatabaseMigrations.MIGRATION_2_3,
            DatabaseMigrations.MIGRATION_3_4,
            DatabaseMigrations.MIGRATION_4_5,
            DatabaseMigrations.MIGRATION_5_6,
            DatabaseMigrations.MIGRATION_6_7
        )
        .build()

    @Provides fun provideFarmDao(db: FarmBookDatabase): FarmDao = db.farmDao()

    @Provides fun provideLedgerDao(db: FarmBookDatabase): LedgerDao = db.ledgerDao()

    @Provides fun provideLabourInventoryDao(db: FarmBookDatabase): LabourInventoryDao = db.labourInventoryDao()

    @Provides fun provideTaskNoteDao(db: FarmBookDatabase): TaskNoteDao = db.taskNoteDao()

    @Provides fun provideAnimalDao(db: FarmBookDatabase): AnimalDao = db.animalDao()

    @Provides fun provideWeightMilkDao(db: FarmBookDatabase): WeightMilkDao = db.weightMilkDao()

    @Provides fun provideCowEventDao(db: FarmBookDatabase): CowEventDao = db.cowEventDao()

    @Provides fun providePoultryDao(db: FarmBookDatabase): PoultryDao = db.poultryDao()

    @Provides fun providePoultryCareDao(db: FarmBookDatabase): PoultryCareDao = db.poultryCareDao()

    @Provides fun provideFishDao(db: FarmBookDatabase): FishDao = db.fishDao()

    @Provides fun provideFishCareDao(db: FarmBookDatabase): FishCareDao = db.fishCareDao()

    @Provides fun provideCropDao(db: FarmBookDatabase): CropDao = db.cropDao()

    @Provides fun provideCropCareDao(db: FarmBookDatabase): CropCareDao = db.cropCareDao()

    @Provides fun provideCareRoutineDao(db: FarmBookDatabase): CareRoutineDao = db.careRoutineDao()
}
