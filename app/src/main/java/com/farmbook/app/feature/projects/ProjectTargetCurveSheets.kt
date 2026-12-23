package com.farmbook.app.feature.projects

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.farmbook.app.R
import com.farmbook.app.core.common.format.AppFormatter
import com.farmbook.app.core.common.format.FormatConfig
import com.farmbook.app.core.common.units.UnitConversions
import com.farmbook.app.core.common.units.WeightUnit
import com.farmbook.app.core.designsystem.component.NumberInputSheet
import com.farmbook.app.domain.model.AnimalMode
import com.farmbook.app.domain.model.StandardCurve
import com.farmbook.app.domain.model.TargetCurve
import com.farmbook.app.feature.common.labelRes

@Composable
internal fun ProjectTargetCurveSheetsHost(
    editingCowCurve: TargetCurve?,
    cowWeightUnit: WeightUnit,
    editingPoultryCurve: StandardCurve?,
    cfg: FormatConfig,
    onDismissCow: () -> Unit,
    onSaveCowCurve: (TargetCurve, Double) -> Unit,
    onDismissPoultry: () -> Unit,
    onSavePoultryCurve: (StandardCurve, Double) -> Unit
) {
    editingCowCurve?.let { curve ->
        val modeLabel = if (curve.breedOrMode.equals("BEEF", ignoreCase = true)) {
            stringResource(AnimalMode.BEEF.labelRes())
        } else {
            stringResource(AnimalMode.DAIRY.labelRes())
        }
        val ageStr = AppFormatter.formatNumber(curve.ageMonths, 0, cfg, southAsianGrouping = false)
        val displayValue = UnitConversions.weightFromKg(curve.targetKg, cowWeightUnit, cfg.maundKg)
        val unitLabel = stringResource(weightUnitShortRes(cowWeightUnit))
        NumberInputSheet(
            title = stringResource(R.string.cow_target_curve_row_title_fmt, modeLabel, ageStr),
            initialText = AppFormatter.formatNumber(displayValue, 1, cfg, trimTrailingZeros = true),
            unitSymbol = unitLabel,
            allowDecimal = true,
            isValidNumber = { it > 0.0 },
            onConfirm = { value ->
                val newKg = UnitConversions.weightToKg(value, cowWeightUnit, cfg.maundKg)
                onSaveCowCurve(curve, newKg)
                onDismissCow()
            },
            onDismiss = onDismissCow
        )
    }

    editingPoultryCurve?.let { curve ->
        val dayStr = AppFormatter.formatNumber(curve.dayOrWeek, 0, cfg, southAsianGrouping = false)
        NumberInputSheet(
            title = stringResource(R.string.poultry_curve_checkpoint_fmt, curve.strain, dayStr),
            initialText = AppFormatter.formatNumber(curve.targetWeightG, 0, cfg),
            unitSymbol = stringResource(R.string.unit_gram_short),
            allowDecimal = true,
            isValidNumber = { it > 0.0 },
            onConfirm = { newG ->
                onSavePoultryCurve(curve, newG)
                onDismissPoultry()
            },
            onDismiss = onDismissPoultry
        )
    }
}

private fun weightUnitShortRes(unit: WeightUnit): Int = when (unit) {
    WeightUnit.KG -> R.string.unit_weight_kg
    WeightUnit.G -> R.string.unit_gram_short
    WeightUnit.MAUND -> R.string.unit_weight_maund
    WeightUnit.LB -> R.string.unit_weight_lb
}
