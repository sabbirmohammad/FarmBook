package com.farmbook.app.domain.model

import com.farmbook.app.core.designsystem.theme.ProjectModuleType

enum class SyncState {
    LOCAL,
    PENDING,
    SYNCED
}

enum class ProjectStatus {
    ACTIVE,
    PAUSED,
    CLOSED
}

enum class LedgerKind {
    INVESTMENT,
    EXPENSE,
    LABOUR,
    INCOME
}

enum class UnitType {
    ANIMAL,
    BATCH,
    POND,
    PLOT
}

enum class PayType {
    DAILY,
    MONTHLY,
    PIECE
}

enum class AttendanceStatus {
    PRESENT,
    HALF,
    ABSENT
}

enum class WagePaymentType {
    SALARY,
    ADVANCE,
    BONUS
}

enum class InventoryCategory {
    FEED,
    MEDICINE,
    SEED,
    FERTILIZER,
    PESTICIDE,
    OTHER
}

enum class StockReason {
    PURCHASE,
    USAGE,
    ADJUST,
    WASTE
}

enum class TaskStatus {
    PENDING,
    DONE,
    SKIPPED
}

enum class TaskSource {
    MANUAL,
    AUTO
}

enum class AttachmentKind {
    PHOTO,
    VOICE,
    FILE
}

enum class OwnerType {
    FARM,
    PROJECT,
    ANIMAL,
    WEIGHT,
    HEALTH,
    LEDGER,
    BATCH,
    POND,
    PLOT,
    SCOUTING
}

enum class AnimalMode {
    DAIRY,
    BEEF,
    BREEDING,
    CALF
}

enum class AnimalSource {
    BORN,
    PURCHASED
}

enum class AnimalSex {
    FEMALE,
    MALE
}

enum class AnimalStatus {
    ACTIVE,
    SOLD,
    DEAD,
    TRANSFERRED
}

enum class WeightMethod {
    SCALE,
    TAPE
}

enum class BreedingEventType {
    HEAT,
    AI,
    NATURAL,
    PREG_CHECK,
    CALVING,
    ABORTION,
    DRY_OFF
}

enum class HealthEventType {
    VACCINE,
    DEWORM,
    TREATMENT,
    VET_VISIT,
    DEATH
}

enum class PoultryBatchType {
    BROILER,
    LAYER,
    DUCK
}

enum class BatchStatus {
    ACTIVE,
    CLOSED
}

enum class BatchHealthEventType {
    VACCINE,
    MEDICINE,
    BIOSECURITY
}

enum class PondCycleStatus {
    PREP,
    ACTIVE,
    HARVESTED,
    CLOSED
}

enum class WaterSourceType {
    RAIN,
    TUBEWELL,
    CANAL,
    RIVER,
    MIXED
}

enum class PondEventType {
    LIMING,
    FERTILIZING,
    WATER_EXCHANGE,
    NETTING,
    DISEASE,
    MORTALITY
}

enum class PlotOwnership {
    OWN,
    LEASED
}

enum class CropStage(val stepIndex: Int) {
    GERMINATION(0),
    VEGETATIVE(1),
    FLOWERING(2),
    GRAIN_FILL(3),
    MATURITY(4)
}

enum class CropCycleStatus {
    PREP,
    GROWING,
    HARVESTED,
    CLOSED
}

enum class CropActivityType {
    LAND_PREP,
    SOWING,
    IRRIGATION,
    FERTILIZER,
    PESTICIDE,
    FUNGICIDE,
    HERBICIDE,
    WEEDING,
    PRUNING,
    OTHER
}

enum class ScoutingKind {
    PEST,
    DISEASE,
    WEED,
    NUTRIENT,
    OTHER
}

fun ProjectModuleType.toColorKey(): String = when (this) {
    ProjectModuleType.COW -> "cow"
    ProjectModuleType.POULTRY -> "poultry"
    ProjectModuleType.FISH -> "fish"
    ProjectModuleType.CROP -> "crop"
}
