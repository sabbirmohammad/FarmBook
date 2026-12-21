package com.farmbook.app.feature.common

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.farmbook.app.R
import com.farmbook.app.domain.model.CropActivityType
import com.farmbook.app.domain.model.CropStage
import com.farmbook.app.domain.model.PondEventType
import com.farmbook.app.domain.model.ScoutingKind
import com.farmbook.app.domain.model.WaterSourceType

@StringRes
fun WaterSourceType.labelRes(): Int = when (this) {
    WaterSourceType.RAIN -> R.string.fish_water_src_rain
    WaterSourceType.TUBEWELL -> R.string.fish_water_src_tubewell
    WaterSourceType.CANAL -> R.string.fish_water_src_canal
    WaterSourceType.RIVER -> R.string.fish_water_src_river
    WaterSourceType.MIXED -> R.string.fish_water_src_mixed
}

@StringRes
fun PondEventType.labelRes(): Int = when (this) {
    PondEventType.LIMING -> R.string.fish_event_liming
    PondEventType.FERTILIZING -> R.string.fish_event_fertilizing
    PondEventType.WATER_EXCHANGE -> R.string.fish_event_water_exchange
    PondEventType.NETTING -> R.string.fish_event_netting
    PondEventType.DISEASE -> R.string.fish_event_disease
    PondEventType.MORTALITY -> R.string.fish_event_mortality
}

val FISH_SPECIES_PRESETS: List<Pair<String, Int>> = listOf(
    "species.tilapia" to R.string.species_tilapia,
    "species.rohu" to R.string.species_rohu,
    "species.catla" to R.string.species_catla,
    "species.mrigal" to R.string.species_mrigal,
    "species.silver_carp" to R.string.species_silver_carp,
    "species.pangas" to R.string.species_pangas,
    "species.shing" to R.string.species_shing,
    "species.magur" to R.string.species_magur,
    "species.koi" to R.string.species_koi,
    "species.golda" to R.string.species_golda,
    "species.bagda" to R.string.species_bagda
)

fun matchFishSpeciesRes(raw: String): Int? {
    val clean = raw.trim()
    return FISH_SPECIES_PRESETS.firstOrNull { (key, _) -> clean.equals(key, ignoreCase = true) }?.second
        ?: legacySpeciesRes(clean.lowercase())
}

@Composable
fun resolveFishSpeciesLabel(raw: String): String {
    val preset = matchFishSpeciesRes(raw)
    return if (preset != null) stringResource(preset) else raw
}

@Composable
fun resolveFishSpeciesSummary(summary: String): String {
    if (summary.isBlank()) return ""
    return summary.split(",").map { part -> resolveFishSpeciesLabel(part.trim()) }.joinToString(", ")
}

private fun legacySpeciesRes(lower: String): Int? = when (lower) {
    "tilapia" -> R.string.species_tilapia
    "rohu", "rui" -> R.string.species_rohu
    "catla", "katla" -> R.string.species_catla
    "mrigal" -> R.string.species_mrigal
    "silver carp" -> R.string.species_silver_carp
    "pangas", "pangasius" -> R.string.species_pangas
    "shing" -> R.string.species_shing
    "magur" -> R.string.species_magur
    "koi" -> R.string.species_koi
    "golda" -> R.string.species_golda
    "bagda" -> R.string.species_bagda
    else -> null
}

@Composable
fun localizeWaterVitalLabel(rawLabel: String): String = when (rawLabel) {
    "DO" -> stringResource(R.string.fish_vital_do)
    "pH" -> stringResource(R.string.fish_vital_ph)
    "Temp" -> stringResource(R.string.fish_vital_temp)
    "NH₃" -> stringResource(R.string.fish_vital_ammonia)
    else -> rawLabel
}

@StringRes
fun CropStage.labelRes(): Int = when (this) {
    CropStage.GERMINATION -> R.string.crop_stage_germination
    CropStage.VEGETATIVE -> R.string.crop_stage_vegetative
    CropStage.FLOWERING -> R.string.crop_stage_flowering
    CropStage.GRAIN_FILL -> R.string.crop_stage_grain_fill
    CropStage.MATURITY -> R.string.crop_stage_maturity
}

@StringRes
fun CropActivityType.labelRes(): Int = when (this) {
    CropActivityType.LAND_PREP -> R.string.crop_type_land_prep
    CropActivityType.SOWING -> R.string.crop_type_sowing
    CropActivityType.IRRIGATION -> R.string.crop_type_irrigation
    CropActivityType.FERTILIZER -> R.string.crop_type_fertilizer
    CropActivityType.PESTICIDE -> R.string.crop_type_pesticide
    CropActivityType.FUNGICIDE -> R.string.crop_type_fungicide
    CropActivityType.HERBICIDE -> R.string.crop_type_herbicide
    CropActivityType.WEEDING -> R.string.crop_type_weeding
    CropActivityType.PRUNING -> R.string.crop_type_pruning
    CropActivityType.OTHER -> R.string.crop_type_other
}

@StringRes
fun ScoutingKind.labelRes(): Int = when (this) {
    ScoutingKind.PEST -> R.string.crop_scout_pest
    ScoutingKind.DISEASE -> R.string.crop_scout_disease
    ScoutingKind.WEED -> R.string.crop_scout_weed
    ScoutingKind.NUTRIENT -> R.string.crop_scout_nutrient
    ScoutingKind.OTHER -> R.string.crop_scout_other
}

val CROP_SEASON_PRESETS: List<Pair<String, Int>> = listOf(
    "season.aus" to R.string.season_aus,
    "season.aman" to R.string.season_aman,
    "season.boro" to R.string.season_boro,
    "season.rabi" to R.string.season_rabi,
    "season.kharif_1" to R.string.season_kharif_1,
    "season.kharif_2" to R.string.season_kharif_2
)

fun matchCropSeasonRes(raw: String): Int? {
    val clean = raw.trim()
    return CROP_SEASON_PRESETS.firstOrNull { (key, _) -> clean.equals(key, ignoreCase = true) }?.second
        ?: when (clean.lowercase()) {
            "aus" -> R.string.season_aus
            "aman" -> R.string.season_aman
            "boro" -> R.string.season_boro
            "rabi" -> R.string.season_rabi
            "kharif-1", "kharif 1" -> R.string.season_kharif_1
            "kharif-2", "kharif 2" -> R.string.season_kharif_2
            else -> null
        }
}

@Composable
fun resolveCropSeasonLabel(raw: String): String {
    val preset = matchCropSeasonRes(raw)
    return if (preset != null) stringResource(preset) else raw
}
