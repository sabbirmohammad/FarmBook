package com.farmbook.app.data.local.db

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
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
import com.farmbook.app.data.local.entity.AnimalEntity
import com.farmbook.app.data.local.entity.AnimalWeightEntity
import com.farmbook.app.data.local.entity.AttachmentEntity
import com.farmbook.app.data.local.entity.AttendanceEntity
import com.farmbook.app.data.local.entity.BatchDailyEntity
import com.farmbook.app.data.local.entity.BatchEntity
import com.farmbook.app.data.local.entity.BatchHealthEventEntity
import com.farmbook.app.data.local.entity.BatchWeighingEntity
import com.farmbook.app.data.local.entity.BreedingEventEntity
import com.farmbook.app.data.local.entity.CapitalAssetEntity
import com.farmbook.app.data.local.entity.CareRoutineEntity
import com.farmbook.app.data.local.entity.CategoryEntity
import com.farmbook.app.data.local.entity.CropActivityEntity
import com.farmbook.app.data.local.entity.CropCycleEntity
import com.farmbook.app.data.local.entity.CropHarvestEntity
import com.farmbook.app.data.local.entity.CycleEntity
import com.farmbook.app.data.local.entity.EggRecordEntity
import com.farmbook.app.data.local.entity.FarmEntity
import com.farmbook.app.data.local.entity.FeedLogEntity
import com.farmbook.app.data.local.entity.FishFeedLogEntity
import com.farmbook.app.data.local.entity.FishHarvestEntity
import com.farmbook.app.data.local.entity.FishSamplingEntity
import com.farmbook.app.data.local.entity.HealthEventEntity
import com.farmbook.app.data.local.entity.HouseEntity
import com.farmbook.app.data.local.entity.InventoryItemEntity
import com.farmbook.app.data.local.entity.LedgerEntryEntity
import com.farmbook.app.data.local.entity.MilkRecordEntity
import com.farmbook.app.data.local.entity.NoteEntity
import com.farmbook.app.data.local.entity.PlotEntity
import com.farmbook.app.data.local.entity.PondEntity
import com.farmbook.app.data.local.entity.PondEventEntity
import com.farmbook.app.data.local.entity.ProjectEntity
import com.farmbook.app.data.local.entity.RainfallEntity
import com.farmbook.app.data.local.entity.SafeRangeEntity
import com.farmbook.app.data.local.entity.ScoutingEntity
import com.farmbook.app.data.local.entity.SoilTestEntity
import com.farmbook.app.data.local.entity.StandardCurveEntity
import com.farmbook.app.data.local.entity.StockMovementEntity
import com.farmbook.app.data.local.entity.StockingEntity
import com.farmbook.app.data.local.entity.TargetCurveEntity
import com.farmbook.app.data.local.entity.TaskEntity
import com.farmbook.app.data.local.entity.WagePaymentEntity
import com.farmbook.app.data.local.entity.WaterQualityEntity
import com.farmbook.app.data.local.entity.WorkerEntity

@Database(
    entities = [
        FarmEntity::class,
        ProjectEntity::class,
        LedgerEntryEntity::class,
        CategoryEntity::class,
        CapitalAssetEntity::class,
        WorkerEntity::class,
        AttendanceEntity::class,
        WagePaymentEntity::class,
        InventoryItemEntity::class,
        StockMovementEntity::class,
        TaskEntity::class,
        AttachmentEntity::class,
        NoteEntity::class,
        AnimalEntity::class,
        AnimalWeightEntity::class,
        MilkRecordEntity::class,
        BreedingEventEntity::class,
        HealthEventEntity::class,
        FeedLogEntity::class,
        TargetCurveEntity::class,
        HouseEntity::class,
        BatchEntity::class,
        BatchDailyEntity::class,
        BatchWeighingEntity::class,
        EggRecordEntity::class,
        BatchHealthEventEntity::class,
        StandardCurveEntity::class,
        PondEntity::class,
        CycleEntity::class,
        StockingEntity::class,
        WaterQualityEntity::class,
        SafeRangeEntity::class,
        FishSamplingEntity::class,
        FishFeedLogEntity::class,
        PondEventEntity::class,
        FishHarvestEntity::class,
        PlotEntity::class,
        CropCycleEntity::class,
        CropActivityEntity::class,
        ScoutingEntity::class,
        RainfallEntity::class,
        SoilTestEntity::class,
        CropHarvestEntity::class,
        CareRoutineEntity::class
    ],
    version = 7,
    exportSchema = true
)
@TypeConverters(
    CoreConverters::class,
    OpsConverters::class,
    CowConverters::class,
    PoultryConverters::class,
    FishConverters::class,
    CropConverters::class
)
abstract class FarmBookDatabase : RoomDatabase() {
    abstract fun farmDao(): FarmDao
    abstract fun ledgerDao(): LedgerDao
    abstract fun labourInventoryDao(): LabourInventoryDao
    abstract fun taskNoteDao(): TaskNoteDao
    abstract fun animalDao(): AnimalDao
    abstract fun weightMilkDao(): WeightMilkDao
    abstract fun cowEventDao(): CowEventDao
    abstract fun poultryDao(): PoultryDao
    abstract fun poultryCareDao(): PoultryCareDao
    abstract fun fishDao(): FishDao
    abstract fun fishCareDao(): FishCareDao
    abstract fun cropDao(): CropDao
    abstract fun cropCareDao(): CropCareDao
    abstract fun careRoutineDao(): CareRoutineDao

    companion object {
        const val DB_NAME = "farmbook.db"
        const val SCHEMA_VERSION = 7
    }
}
