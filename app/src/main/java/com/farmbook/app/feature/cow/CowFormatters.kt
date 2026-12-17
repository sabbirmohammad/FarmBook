package com.farmbook.app.feature.cow

import com.farmbook.app.R
import com.farmbook.app.core.common.money.MoneyFormatter
import com.farmbook.app.core.common.units.LengthUnit
import com.farmbook.app.core.common.units.UnitConversions
import com.farmbook.app.core.common.units.WeightUnit
import com.farmbook.app.domain.formulas.BreedingStage
import com.farmbook.app.domain.model.AnimalMode
import com.farmbook.app.domain.model.AnimalSex
import com.farmbook.app.domain.model.AnimalStatus
import com.farmbook.app.domain.model.HealthEventType
import com.farmbook.app.domain.model.TargetCurve
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

internal object CowFormatters {
    private val shortDateFormatter = DateTimeFormatter.ofPattern("d MMM", Locale.US)
    private val fullDateFormatter = DateTimeFormatter.ofPattern("d MMM yyyy", Locale.US)

    fun formatWeight(kg: Double?, unit: WeightUnit): String {
        if (kg == null) return MoneyFormatter.EM_DASH
        val converted = UnitConversions.weightFromKg(kg, unit)
        return String.format(Locale.US, "%.1f %s", converted, unit.symbol)
    }

    fun formatSignedWeightDelta(deltaKg: Double?, unit: WeightUnit): String? {
        if (deltaKg == null) return null
        val converted = UnitConversions.weightFromKg(deltaKg, unit)
        val sign = if (converted >= 0) "+" else ""
        return String.format(Locale.US, "%s%.1f %s", sign, converted, unit.symbol)
    }

    fun formatLength(cm: Double?, unit: LengthUnit): String {
        if (cm == null) return MoneyFormatter.EM_DASH
        val converted = UnitConversions.lengthFromCm(cm, unit)
        return String.format(Locale.US, "%.1f %s", converted, unit.symbol)
    }

    fun formatShortDate(date: LocalDate?): String = date?.format(shortDateFormatter) ?: MoneyFormatter.EM_DASH

    fun formatFullDate(date: LocalDate?): String = date?.format(fullDateFormatter) ?: MoneyFormatter.EM_DASH

    fun modeLabelRes(mode: AnimalMode): Int = when (mode) {
        AnimalMode.DAIRY -> R.string.cow_mode_dairy
        AnimalMode.BEEF -> R.string.cow_mode_beef
        AnimalMode.BREEDING -> R.string.cow_mode_breeding
        AnimalMode.CALF -> R.string.cow_mode_calf
    }

    fun statusLabelRes(status: AnimalStatus): Int = when (status) {
        AnimalStatus.ACTIVE -> R.string.cow_status_active
        AnimalStatus.SOLD -> R.string.cow_status_sold
        AnimalStatus.DEAD -> R.string.cow_status_dead
        AnimalStatus.TRANSFERRED -> R.string.cow_status_transferred
    }

    fun sexLabelRes(sex: AnimalSex): Int = when (sex) {
        AnimalSex.FEMALE -> R.string.cow_sex_female
        AnimalSex.MALE -> R.string.cow_sex_male
    }

    fun breedingStageLabelRes(stage: BreedingStage): Int = when (stage) {
        BreedingStage.HEAT -> R.string.cow_breeding_stage_heat
        BreedingStage.SERVED -> R.string.cow_breeding_stage_served
        BreedingStage.PREGNANT -> R.string.cow_breeding_stage_pregnant
        BreedingStage.DRY -> R.string.cow_breeding_stage_dry
        BreedingStage.CALVING_SOON -> R.string.cow_breeding_stage_calving_soon
        BreedingStage.OPEN -> R.string.cow_breeding_stage_open
    }

    fun healthTypeLabelRes(type: HealthEventType): Int = when (type) {
        HealthEventType.VACCINE -> R.string.cow_health_type_vaccine
        HealthEventType.DEWORM -> R.string.cow_health_type_deworm
        HealthEventType.TREATMENT -> R.string.cow_health_type_treatment
        HealthEventType.VET_VISIT -> R.string.cow_health_type_vet
        HealthEventType.DEATH -> R.string.cow_health_type_death
    }

    fun defaultCurvesIfEmpty(curves: List<TargetCurve>, projectId: String): List<TargetCurve> {
        if (curves.isNotEmpty()) return curves
        val dairyPoints = listOf(0 to 38.0, 3 to 95.0, 6 to 155.0, 12 to 260.0, 18 to 360.0, 24 to 450.0, 36 to 520.0)
        val beefPoints = listOf(0 to 40.0, 6 to 165.0, 12 to 290.0, 18 to 410.0, 24 to 490.0)
        return dairyPoints.map { (m, kg) ->
            TargetCurve(projectId = projectId, breedOrMode = "DAIRY", ageMonths = m, targetKg = kg)
        } + beefPoints.map { (m, kg) ->
            TargetCurve(projectId = projectId, breedOrMode = "BEEF", ageMonths = m, targetKg = kg)
        }
    }
}
