package com.farmbook.app.feature.routines

import androidx.annotation.StringRes
import com.farmbook.app.R
import com.farmbook.app.core.designsystem.theme.ProjectModuleType
import com.farmbook.app.domain.model.CareRoutineCategory
import com.farmbook.app.domain.model.RoutineIntervalUnit

data class CareRoutinePreset(
    val id: String,
    val sector: ProjectModuleType,
    val category: CareRoutineCategory,
    @param:StringRes val titleRes: Int,
    @param:StringRes val doseRes: Int? = null,
    @param:StringRes val advisorRes: Int? = null,
    val intervalAmount: Int,
    val intervalUnit: RoutineIntervalUnit,
    val reminderHour: Int,
    val reminderMinute: Int,
    val extraTimesCsv: String? = null
)

object CareRoutinePresets {
    val all: List<CareRoutinePreset> = listOf(
        CareRoutinePreset(
            id = "cow_feed_3x",
            sector = ProjectModuleType.COW,
            category = CareRoutineCategory.FEEDING,
            titleRes = R.string.routine_preset_cow_feed_title,
            doseRes = R.string.routine_preset_cow_feed_dose,
            intervalAmount = 1,
            intervalUnit = RoutineIntervalUnit.DAYS,
            reminderHour = 7,
            reminderMinute = 0,
            extraTimesCsv = "13:00,19:00"
        ),
        CareRoutinePreset(
            id = "cow_fmd",
            sector = ProjectModuleType.COW,
            category = CareRoutineCategory.VACCINE,
            titleRes = R.string.routine_preset_cow_fmd_title,
            doseRes = R.string.routine_preset_cow_fmd_dose,
            advisorRes = R.string.routine_preset_advisor_vet,
            intervalAmount = 6,
            intervalUnit = RoutineIntervalUnit.MONTHS,
            reminderHour = 8,
            reminderMinute = 0
        ),
        CareRoutinePreset(
            id = "cow_anthrax",
            sector = ProjectModuleType.COW,
            category = CareRoutineCategory.VACCINE,
            titleRes = R.string.routine_preset_cow_anthrax_title,
            doseRes = R.string.routine_preset_cow_anthrax_dose,
            advisorRes = R.string.routine_preset_advisor_vet,
            intervalAmount = 12,
            intervalUnit = RoutineIntervalUnit.MONTHS,
            reminderHour = 8,
            reminderMinute = 0
        ),
        CareRoutinePreset(
            id = "cow_bq_hs",
            sector = ProjectModuleType.COW,
            category = CareRoutineCategory.VACCINE,
            titleRes = R.string.routine_preset_cow_bq_title,
            advisorRes = R.string.routine_preset_advisor_vet,
            intervalAmount = 6,
            intervalUnit = RoutineIntervalUnit.MONTHS,
            reminderHour = 8,
            reminderMinute = 0
        ),
        CareRoutinePreset(
            id = "cow_deworm",
            sector = ProjectModuleType.COW,
            category = CareRoutineCategory.DEWORMING,
            titleRes = R.string.routine_preset_cow_deworm_title,
            doseRes = R.string.routine_preset_cow_deworm_dose,
            advisorRes = R.string.routine_preset_advisor_vet,
            intervalAmount = 3,
            intervalUnit = RoutineIntervalUnit.MONTHS,
            reminderHour = 8,
            reminderMinute = 0
        ),
        CareRoutinePreset(
            id = "cow_vet_rx",
            sector = ProjectModuleType.COW,
            category = CareRoutineCategory.VET_PRESCRIPTION,
            titleRes = R.string.routine_preset_cow_rx_title,
            advisorRes = R.string.routine_preset_advisor_vet,
            intervalAmount = 12,
            intervalUnit = RoutineIntervalUnit.HOURS,
            reminderHour = 8,
            reminderMinute = 0
        ),
        CareRoutinePreset(
            id = "poultry_feed_3x",
            sector = ProjectModuleType.POULTRY,
            category = CareRoutineCategory.FEEDING,
            titleRes = R.string.routine_preset_poultry_feed_title,
            intervalAmount = 1,
            intervalUnit = RoutineIntervalUnit.DAYS,
            reminderHour = 6,
            reminderMinute = 30,
            extraTimesCsv = "12:30,18:30"
        ),
        CareRoutinePreset(
            id = "poultry_ndv",
            sector = ProjectModuleType.POULTRY,
            category = CareRoutineCategory.VACCINE,
            titleRes = R.string.routine_preset_poultry_ndv_title,
            advisorRes = R.string.routine_preset_advisor_vet,
            intervalAmount = 21,
            intervalUnit = RoutineIntervalUnit.DAYS,
            reminderHour = 8,
            reminderMinute = 0
        ),
        CareRoutinePreset(
            id = "poultry_gumboro",
            sector = ProjectModuleType.POULTRY,
            category = CareRoutineCategory.VACCINE,
            titleRes = R.string.routine_preset_poultry_gumboro_title,
            advisorRes = R.string.routine_preset_advisor_vet,
            intervalAmount = 14,
            intervalUnit = RoutineIntervalUnit.DAYS,
            reminderHour = 8,
            reminderMinute = 0
        ),
        CareRoutinePreset(
            id = "poultry_duck",
            sector = ProjectModuleType.POULTRY,
            category = CareRoutineCategory.VACCINE,
            titleRes = R.string.routine_preset_poultry_duck_title,
            advisorRes = R.string.routine_preset_advisor_vet,
            intervalAmount = 6,
            intervalUnit = RoutineIntervalUnit.MONTHS,
            reminderHour = 8,
            reminderMinute = 0
        ),
        CareRoutinePreset(
            id = "poultry_rx",
            sector = ProjectModuleType.POULTRY,
            category = CareRoutineCategory.VET_PRESCRIPTION,
            titleRes = R.string.routine_preset_poultry_rx_title,
            advisorRes = R.string.routine_preset_advisor_vet,
            intervalAmount = 1,
            intervalUnit = RoutineIntervalUnit.DAYS,
            reminderHour = 8,
            reminderMinute = 0
        ),
        CareRoutinePreset(
            id = "fish_feed_2x",
            sector = ProjectModuleType.FISH,
            category = CareRoutineCategory.FEEDING,
            titleRes = R.string.routine_preset_fish_feed_title,
            intervalAmount = 1,
            intervalUnit = RoutineIntervalUnit.DAYS,
            reminderHour = 8,
            reminderMinute = 0,
            extraTimesCsv = "16:30"
        ),
        CareRoutinePreset(
            id = "fish_med",
            sector = ProjectModuleType.FISH,
            category = CareRoutineCategory.MEDICINE,
            titleRes = R.string.routine_preset_fish_med_title,
            advisorRes = R.string.routine_preset_advisor_agri,
            intervalAmount = 15,
            intervalUnit = RoutineIntervalUnit.DAYS,
            reminderHour = 9,
            reminderMinute = 0
        ),
        CareRoutinePreset(
            id = "crop_pest",
            sector = ProjectModuleType.CROP,
            category = CareRoutineCategory.CROP_MEDICINE,
            titleRes = R.string.routine_preset_crop_pest_title,
            advisorRes = R.string.routine_preset_advisor_agri,
            intervalAmount = 10,
            intervalUnit = RoutineIntervalUnit.DAYS,
            reminderHour = 7,
            reminderMinute = 30
        ),
        CareRoutinePreset(
            id = "crop_fungus",
            sector = ProjectModuleType.CROP,
            category = CareRoutineCategory.CROP_MEDICINE,
            titleRes = R.string.routine_preset_crop_fungus_title,
            advisorRes = R.string.routine_preset_advisor_agri,
            intervalAmount = 10,
            intervalUnit = RoutineIntervalUnit.DAYS,
            reminderHour = 7,
            reminderMinute = 30
        ),
        CareRoutinePreset(
            id = "crop_nutrient",
            sector = ProjectModuleType.CROP,
            category = CareRoutineCategory.FERTILIZER_SPRAY,
            titleRes = R.string.routine_preset_crop_nutrient_title,
            advisorRes = R.string.routine_preset_advisor_agri,
            intervalAmount = 14,
            intervalUnit = RoutineIntervalUnit.DAYS,
            reminderHour = 8,
            reminderMinute = 0
        )
    )

    fun forSector(sector: ProjectModuleType?): List<CareRoutinePreset> =
        if (sector == null) all else all.filter { it.sector == sector }
}

@StringRes
fun CareRoutineCategory.labelRes(): Int = when (this) {
    CareRoutineCategory.VACCINE -> R.string.routine_cat_vaccine
    CareRoutineCategory.MEDICINE -> R.string.routine_cat_medicine
    CareRoutineCategory.VET_PRESCRIPTION -> R.string.routine_cat_vet_rx
    CareRoutineCategory.DEWORMING -> R.string.routine_cat_deworming
    CareRoutineCategory.FEEDING -> R.string.routine_cat_feeding
    CareRoutineCategory.CROP_MEDICINE -> R.string.routine_cat_crop_med
    CareRoutineCategory.FERTILIZER_SPRAY -> R.string.routine_cat_fertilizer
}

@StringRes
fun RoutineIntervalUnit.labelRes(): Int = when (this) {
    RoutineIntervalUnit.HOURS -> R.string.routine_unit_hours
    RoutineIntervalUnit.DAYS -> R.string.routine_unit_days
    RoutineIntervalUnit.WEEKS -> R.string.routine_unit_weeks
    RoutineIntervalUnit.MONTHS -> R.string.routine_unit_months
}

@StringRes
fun ProjectModuleType.sectorLabelRes(): Int = when (this) {
    ProjectModuleType.COW -> R.string.onboarding_cow_title
    ProjectModuleType.POULTRY -> R.string.onboarding_poultry_title
    ProjectModuleType.FISH -> R.string.onboarding_fish_title
    ProjectModuleType.CROP -> R.string.onboarding_crop_title
}

fun categoriesForSector(sector: ProjectModuleType): List<CareRoutineCategory> = when (sector) {
    ProjectModuleType.COW, ProjectModuleType.POULTRY -> listOf(
        CareRoutineCategory.VACCINE,
        CareRoutineCategory.MEDICINE,
        CareRoutineCategory.VET_PRESCRIPTION,
        CareRoutineCategory.DEWORMING,
        CareRoutineCategory.FEEDING
    )

    ProjectModuleType.FISH -> listOf(
        CareRoutineCategory.FEEDING,
        CareRoutineCategory.MEDICINE,
        CareRoutineCategory.VET_PRESCRIPTION
    )

    ProjectModuleType.CROP -> listOf(
        CareRoutineCategory.CROP_MEDICINE,
        CareRoutineCategory.FERTILIZER_SPRAY
    )
}
