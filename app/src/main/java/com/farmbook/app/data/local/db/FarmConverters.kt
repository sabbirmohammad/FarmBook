package com.farmbook.app.data.local.db

import androidx.room.TypeConverter
import com.farmbook.app.core.common.units.AreaUnit
import com.farmbook.app.core.common.units.WeightUnit
import com.farmbook.app.core.designsystem.theme.ProjectModuleType
import com.farmbook.app.domain.model.AnimalMode
import com.farmbook.app.domain.model.AnimalSex
import com.farmbook.app.domain.model.AnimalSource
import com.farmbook.app.domain.model.AnimalStatus
import com.farmbook.app.domain.model.AttachmentKind
import com.farmbook.app.domain.model.AttendanceStatus
import com.farmbook.app.domain.model.BatchHealthEventType
import com.farmbook.app.domain.model.BatchStatus
import com.farmbook.app.domain.model.BreedingEventType
import com.farmbook.app.domain.model.CareRoutineCategory
import com.farmbook.app.domain.model.CropActivityType
import com.farmbook.app.domain.model.CropCycleStatus
import com.farmbook.app.domain.model.CropStage
import com.farmbook.app.domain.model.HealthEventType
import com.farmbook.app.domain.model.InventoryCategory
import com.farmbook.app.domain.model.LedgerKind
import com.farmbook.app.domain.model.OwnerType
import com.farmbook.app.domain.model.PayType
import com.farmbook.app.domain.model.PlotOwnership
import com.farmbook.app.domain.model.PondCycleStatus
import com.farmbook.app.domain.model.PondEventType
import com.farmbook.app.domain.model.PoultryBatchType
import com.farmbook.app.domain.model.ProjectStatus
import com.farmbook.app.domain.model.RoutineIntervalUnit
import com.farmbook.app.domain.model.ScoutingKind
import com.farmbook.app.domain.model.StockReason
import com.farmbook.app.domain.model.SyncState
import com.farmbook.app.domain.model.TaskSource
import com.farmbook.app.domain.model.TaskStatus
import com.farmbook.app.domain.model.UnitType
import com.farmbook.app.domain.model.WagePaymentType
import com.farmbook.app.domain.model.WaterSourceType
import com.farmbook.app.domain.model.WeightMethod

class CoreConverters {
    @TypeConverter fun fromSyncState(v: SyncState): String = v.name

    @TypeConverter fun toSyncState(v: String): SyncState = SyncState.valueOf(v)

    @TypeConverter fun fromAreaUnit(v: AreaUnit): String = v.name

    @TypeConverter fun toAreaUnit(v: String): AreaUnit = AreaUnit.valueOf(v)

    @TypeConverter fun fromWeightUnit(v: WeightUnit): String = v.name

    @TypeConverter fun toWeightUnit(v: String): WeightUnit = WeightUnit.valueOf(v)

    @TypeConverter fun fromProjectType(v: ProjectModuleType): String = v.name

    @TypeConverter fun toProjectType(v: String): ProjectModuleType = ProjectModuleType.valueOf(v)

    @TypeConverter fun fromProjectStatus(v: ProjectStatus): String = v.name

    @TypeConverter fun toProjectStatus(v: String): ProjectStatus = ProjectStatus.valueOf(v)

    @TypeConverter fun fromLedgerKind(v: LedgerKind): String = v.name

    @TypeConverter fun toLedgerKind(v: String): LedgerKind = LedgerKind.valueOf(v)

    @TypeConverter fun fromUnitType(v: UnitType?): String? = v?.name

    @TypeConverter fun toUnitType(v: String?): UnitType? = v?.let(UnitType::valueOf)

    @TypeConverter fun fromPayType(v: PayType): String = v.name

    @TypeConverter fun toPayType(v: String): PayType = PayType.valueOf(v)

    @TypeConverter fun fromAttendanceStatus(v: AttendanceStatus): String = v.name

    @TypeConverter fun toAttendanceStatus(v: String): AttendanceStatus = AttendanceStatus.valueOf(v)

    @TypeConverter fun fromWagePaymentType(v: WagePaymentType): String = v.name

    @TypeConverter fun toWagePaymentType(v: String): WagePaymentType = WagePaymentType.valueOf(v)
}

class OpsConverters {
    @TypeConverter fun fromInventoryCategory(v: InventoryCategory): String = v.name

    @TypeConverter fun toInventoryCategory(v: String): InventoryCategory = InventoryCategory.valueOf(v)

    @TypeConverter fun fromStockReason(v: StockReason): String = v.name

    @TypeConverter fun toStockReason(v: String): StockReason = StockReason.valueOf(v)

    @TypeConverter fun fromTaskStatus(v: TaskStatus): String = v.name

    @TypeConverter fun toTaskStatus(v: String): TaskStatus = TaskStatus.valueOf(v)

    @TypeConverter fun fromTaskSource(v: TaskSource): String = v.name

    @TypeConverter fun toTaskSource(v: String): TaskSource = TaskSource.valueOf(v)

    @TypeConverter fun fromAttachmentKind(v: AttachmentKind): String = v.name

    @TypeConverter fun toAttachmentKind(v: String): AttachmentKind = AttachmentKind.valueOf(v)

    @TypeConverter fun fromOwnerType(v: OwnerType): String = v.name

    @TypeConverter fun toOwnerType(v: String): OwnerType = OwnerType.valueOf(v)
}

class CowConverters {
    @TypeConverter fun fromAnimalMode(v: AnimalMode): String = v.name

    @TypeConverter fun toAnimalMode(v: String): AnimalMode = AnimalMode.valueOf(v)

    @TypeConverter fun fromAnimalSource(v: AnimalSource): String = v.name

    @TypeConverter fun toAnimalSource(v: String): AnimalSource = AnimalSource.valueOf(v)

    @TypeConverter fun fromAnimalSex(v: AnimalSex): String = v.name

    @TypeConverter fun toAnimalSex(v: String): AnimalSex = AnimalSex.valueOf(v)

    @TypeConverter fun fromAnimalStatus(v: AnimalStatus): String = v.name

    @TypeConverter fun toAnimalStatus(v: String): AnimalStatus = AnimalStatus.valueOf(v)

    @TypeConverter fun fromWeightMethod(v: WeightMethod): String = v.name

    @TypeConverter fun toWeightMethod(v: String): WeightMethod = WeightMethod.valueOf(v)

    @TypeConverter fun fromBreedingEventType(v: BreedingEventType): String = v.name

    @TypeConverter fun toBreedingEventType(v: String): BreedingEventType = BreedingEventType.valueOf(v)

    @TypeConverter fun fromHealthEventType(v: HealthEventType): String = v.name

    @TypeConverter fun toHealthEventType(v: String): HealthEventType = HealthEventType.valueOf(v)
}

class PoultryConverters {
    @TypeConverter fun fromPoultryBatchType(v: PoultryBatchType): String = v.name

    @TypeConverter fun toPoultryBatchType(v: String): PoultryBatchType = PoultryBatchType.valueOf(v)

    @TypeConverter fun fromBatchStatus(v: BatchStatus): String = v.name

    @TypeConverter fun toBatchStatus(v: String): BatchStatus = BatchStatus.valueOf(v)

    @TypeConverter fun fromBatchHealthEventType(v: BatchHealthEventType): String = v.name

    @TypeConverter fun toBatchHealthEventType(v: String): BatchHealthEventType = BatchHealthEventType.valueOf(v)
}

class FishConverters {
    @TypeConverter fun fromPondCycleStatus(v: PondCycleStatus): String = v.name

    @TypeConverter fun toPondCycleStatus(v: String): PondCycleStatus = PondCycleStatus.valueOf(v)

    @TypeConverter fun fromWaterSourceType(v: WaterSourceType): String = v.name

    @TypeConverter fun toWaterSourceType(v: String): WaterSourceType = WaterSourceType.valueOf(v)

    @TypeConverter fun fromPondEventType(v: PondEventType): String = v.name

    @TypeConverter fun toPondEventType(v: String): PondEventType = PondEventType.valueOf(v)
}

class CropConverters {
    @TypeConverter fun fromPlotOwnership(v: PlotOwnership): String = v.name

    @TypeConverter fun toPlotOwnership(v: String): PlotOwnership = PlotOwnership.valueOf(v)

    @TypeConverter fun fromCropStage(v: CropStage): String = v.name

    @TypeConverter fun toCropStage(v: String): CropStage = CropStage.valueOf(v)

    @TypeConverter fun fromCropCycleStatus(v: CropCycleStatus): String = v.name

    @TypeConverter fun toCropCycleStatus(v: String): CropCycleStatus = CropCycleStatus.valueOf(v)

    @TypeConverter fun fromCropActivityType(v: CropActivityType): String = v.name

    @TypeConverter fun toCropActivityType(v: String): CropActivityType = CropActivityType.valueOf(v)

    @TypeConverter fun fromScoutingKind(v: ScoutingKind): String = v.name

    @TypeConverter fun toScoutingKind(v: String): ScoutingKind = ScoutingKind.valueOf(v)

    @TypeConverter fun fromCareRoutineCategory(v: CareRoutineCategory): String = v.name

    @TypeConverter fun toCareRoutineCategory(v: String): CareRoutineCategory = CareRoutineCategory.valueOf(v)

    @TypeConverter fun fromRoutineIntervalUnit(v: RoutineIntervalUnit): String = v.name

    @TypeConverter fun toRoutineIntervalUnit(v: String): RoutineIntervalUnit = RoutineIntervalUnit.valueOf(v)
}
