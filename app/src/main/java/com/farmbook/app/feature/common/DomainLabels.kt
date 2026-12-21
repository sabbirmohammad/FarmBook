package com.farmbook.app.feature.common

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.farmbook.app.R
import com.farmbook.app.core.common.format.AppFormatter
import com.farmbook.app.core.common.format.FormatConfig
import com.farmbook.app.core.common.units.AreaUnit
import com.farmbook.app.domain.formulas.BreedingStage
import com.farmbook.app.domain.model.AnimalMode
import com.farmbook.app.domain.model.AnimalSex
import com.farmbook.app.domain.model.AnimalStatus
import com.farmbook.app.domain.model.BatchHealthEventType
import com.farmbook.app.domain.model.BreedingEventType
import com.farmbook.app.domain.model.HealthEventType
import com.farmbook.app.domain.model.InventoryCategory
import com.farmbook.app.domain.model.LedgerKind
import com.farmbook.app.domain.model.PayType
import com.farmbook.app.domain.model.PoultryBatchType
import com.farmbook.app.domain.model.StockReason
import com.farmbook.app.domain.model.WagePaymentType

val BREED_PRESETS: List<Pair<String, Int>> = listOf(
    "breed.local" to R.string.breed_local,
    "breed.sahiwal" to R.string.breed_sahiwal,
    "breed.red_chittagong" to R.string.breed_red_chittagong,
    "breed.holstein_cross" to R.string.breed_holstein_cross,
    "breed.jersey_cross" to R.string.breed_jersey_cross
)

fun matchBreedRes(raw: String): Int? = BREED_PRESETS.firstOrNull { (key, _) ->
    raw.equals(key, ignoreCase = true)
}?.second ?: when (raw.trim().lowercase()) {
    "local" -> R.string.breed_local
    "sahiwal" -> R.string.breed_sahiwal
    "red chittagong" -> R.string.breed_red_chittagong
    "holstein cross", "holstein-friesian cross" -> R.string.breed_holstein_cross
    "jersey cross" -> R.string.breed_jersey_cross
    else -> null
}

@Composable
fun resolveBreedLabel(raw: String): String {
    val preset = matchBreedRes(raw)
    return if (preset != null) stringResource(preset) else raw
}

@StringRes
fun LedgerKind.labelRes(): Int = when (this) {
    LedgerKind.INVESTMENT -> R.string.money_kind_investment
    LedgerKind.EXPENSE -> R.string.money_kind_expense
    LedgerKind.LABOUR -> R.string.money_kind_labour
    LedgerKind.INCOME -> R.string.money_kind_income
}

@StringRes
fun PayType.labelRes(): Int = when (this) {
    PayType.DAILY -> R.string.labour_pay_type_daily
    PayType.MONTHLY -> R.string.labour_pay_type_monthly
    PayType.PIECE -> R.string.labour_pay_type_piece
}

@StringRes
fun WagePaymentType.labelRes(): Int = when (this) {
    WagePaymentType.SALARY -> R.string.wage_type_salary
    WagePaymentType.ADVANCE -> R.string.wage_type_advance
    WagePaymentType.BONUS -> R.string.wage_type_bonus
}

@StringRes
fun InventoryCategory.labelRes(): Int = when (this) {
    InventoryCategory.FEED -> R.string.inv_cat_feed
    InventoryCategory.MEDICINE -> R.string.inv_cat_medicine
    InventoryCategory.SEED -> R.string.inv_cat_seed
    InventoryCategory.FERTILIZER -> R.string.inv_cat_fertilizer
    InventoryCategory.PESTICIDE -> R.string.inv_cat_pesticide
    InventoryCategory.OTHER -> R.string.inv_cat_other
}

@StringRes
fun StockReason.labelRes(): Int = when (this) {
    StockReason.PURCHASE -> R.string.inv_reason_purchase
    StockReason.USAGE -> R.string.inv_reason_usage
    StockReason.ADJUST -> R.string.inv_reason_adjust
    StockReason.WASTE -> R.string.inv_reason_waste
}

@StringRes
fun AnimalMode.labelRes(): Int = when (this) {
    AnimalMode.DAIRY -> R.string.cow_mode_dairy
    AnimalMode.BEEF -> R.string.cow_mode_beef
    AnimalMode.BREEDING -> R.string.cow_mode_breeding
    AnimalMode.CALF -> R.string.cow_mode_calf
}

@StringRes
fun AnimalStatus.labelRes(): Int = when (this) {
    AnimalStatus.ACTIVE -> R.string.cow_status_active
    AnimalStatus.SOLD -> R.string.cow_status_sold
    AnimalStatus.DEAD -> R.string.cow_status_dead
    AnimalStatus.TRANSFERRED -> R.string.cow_status_transferred
}

@StringRes
fun AnimalSex.labelRes(): Int = when (this) {
    AnimalSex.FEMALE -> R.string.cow_sex_female
    AnimalSex.MALE -> R.string.cow_sex_male
}

@StringRes
fun BreedingStage.labelRes(): Int = when (this) {
    BreedingStage.HEAT -> R.string.cow_breeding_stage_heat
    BreedingStage.SERVED -> R.string.cow_breeding_stage_served
    BreedingStage.PREGNANT -> R.string.cow_breeding_stage_pregnant
    BreedingStage.DRY -> R.string.cow_breeding_stage_dry
    BreedingStage.CALVING_SOON -> R.string.cow_breeding_stage_calving_soon
    BreedingStage.OPEN -> R.string.cow_breeding_stage_open
}

@StringRes
fun HealthEventType.labelRes(): Int = when (this) {
    HealthEventType.VACCINE -> R.string.cow_health_type_vaccine
    HealthEventType.DEWORM -> R.string.cow_health_type_deworm
    HealthEventType.TREATMENT -> R.string.cow_health_type_treatment
    HealthEventType.VET_VISIT -> R.string.cow_health_type_vet
    HealthEventType.DEATH -> R.string.cow_health_type_death
}

@StringRes
fun BreedingEventType.labelRes(): Int = when (this) {
    BreedingEventType.HEAT -> R.string.cow_breeding_event_heat
    BreedingEventType.AI -> R.string.cow_breeding_event_ai
    BreedingEventType.NATURAL -> R.string.cow_breeding_event_natural
    BreedingEventType.PREG_CHECK -> R.string.cow_breeding_event_preg_check
    BreedingEventType.CALVING -> R.string.cow_breeding_event_calving
    BreedingEventType.ABORTION -> R.string.cow_breeding_event_abortion
    BreedingEventType.DRY_OFF -> R.string.cow_breeding_event_dry_off
}

@StringRes
fun PoultryBatchType.labelRes(): Int = when (this) {
    PoultryBatchType.BROILER -> R.string.poultry_type_broiler
    PoultryBatchType.LAYER -> R.string.poultry_type_layer
    PoultryBatchType.DUCK -> R.string.poultry_type_duck
}

@StringRes
fun BatchHealthEventType.labelRes(): Int = when (this) {
    BatchHealthEventType.VACCINE -> R.string.poultry_health_vaccine
    BatchHealthEventType.MEDICINE -> R.string.poultry_health_medicine
    BatchHealthEventType.BIOSECURITY -> R.string.poultry_health_biosecurity
}

@StringRes
fun AreaUnit.labelRes(): Int = when (this) {
    AreaUnit.SQM -> R.string.unit_area_sqm
    AreaUnit.DECIMAL -> R.string.unit_area_decimal
    AreaUnit.ACRE -> R.string.unit_area_acre
    AreaUnit.HECTARE -> R.string.unit_area_hectare
    AreaUnit.BIGHA -> R.string.unit_area_bigha
}

@Composable
fun formatFileSizeText(bytes: Long, cfg: FormatConfig): String = when {
    bytes >= 1_048_576L -> stringResource(
        R.string.backup_bytes_mb,
        AppFormatter.formatNumber(bytes / 1_048_576.0, decimals = 1, config = cfg)
    )

    bytes >= 1_024L -> stringResource(
        R.string.backup_bytes_kb,
        AppFormatter.formatNumber(bytes / 1_024.0, decimals = 0, config = cfg)
    )

    else -> stringResource(
        R.string.backup_bytes_b,
        AppFormatter.formatNumber(bytes, decimals = 0, config = cfg)
    )
}
