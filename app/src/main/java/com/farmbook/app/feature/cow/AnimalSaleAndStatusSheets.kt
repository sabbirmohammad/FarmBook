package com.farmbook.app.feature.cow

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import com.farmbook.app.R
import com.farmbook.app.core.common.format.AppFormatter
import com.farmbook.app.core.common.format.DateStyle
import com.farmbook.app.core.common.format.FormatConfig
import com.farmbook.app.core.common.format.filterDecimalInput
import com.farmbook.app.core.designsystem.component.DatePickerSheet
import com.farmbook.app.core.designsystem.component.FarmSheet
import com.farmbook.app.core.designsystem.component.FarmSheetDetent
import com.farmbook.app.core.designsystem.theme.FarmTheme
import com.farmbook.app.domain.model.Animal
import com.farmbook.app.domain.model.AnimalStatus
import com.farmbook.app.domain.model.UnitProfit
import com.farmbook.app.feature.common.DueAndPaymentMethodSection
import com.farmbook.app.feature.common.PaymentMethodOption
import com.farmbook.app.feature.common.computePaidAndDueMinor
import com.farmbook.app.feature.common.labelRes
import java.time.LocalDate

@Composable
internal fun SellAnimalSheet(
    animal: Animal,
    unitProfit: UnitProfit?,
    cfg: FormatConfig,
    onDismiss: () -> Unit,
    onConfirmSell: (AnimalSaleRequest) -> Unit
) {
    var saleDate by remember { mutableStateOf(LocalDate.now()) }
    var priceText by remember { mutableStateOf("") }
    var buyerName by remember { mutableStateOf("") }
    var isFullPaid by remember { mutableStateOf(true) }
    var paidText by remember { mutableStateOf("") }
    var paymentMethod by remember { mutableStateOf(PaymentMethodOption.CASH.storageKey) }
    var note by remember { mutableStateOf("") }
    var showDatePicker by remember { mutableStateOf(false) }

    val parsedPrice = AppFormatter.parseMoneyToPoisha(priceText, cfg)
    val saleMinor = parsedPrice?.first?.poisha ?: 0L
    val knownCost = (animal.purchasePriceMinor ?: 0L) + (unitProfit?.costMinor ?: 0L)
    val subtitleText = if (knownCost > 0L) {
        stringResource(R.string.cow_sell_cost_context_fmt, AppFormatter.formatMoney(knownCost, cfg))
    } else {
        animal.name?.let { "${animal.tag} · $it" } ?: animal.tag
    }

    FarmSheet(
        title = "${stringResource(R.string.cow_action_sell)} · ${animal.tag}",
        subtitle = subtitleText,
        detent = FarmSheetDetent.EXPANDED,
        isDirty = priceText.isNotBlank() || buyerName.isNotBlank() || note.isNotBlank(),
        primaryLabel = stringResource(R.string.cow_sell_confirm_btn),
        primaryEnabled = parsedPrice != null && saleMinor > 0L,
        onPrimaryClick = {
            val (paidMinor, _) = computePaidAndDueMinor(
                totalMinor = saleMinor,
                isFullPaid = isFullPaid,
                paidText = paidText,
                cfg = cfg
            )
            onConfirmSell(
                AnimalSaleRequest(
                    saleDate = saleDate,
                    salePriceMinor = saleMinor,
                    paidMinor = paidMinor,
                    buyerName = buyerName,
                    paymentMethod = paymentMethod,
                    note = note,
                    audit = parsedPrice?.second
                )
            )
            onDismiss()
        },
        secondaryLabel = stringResource(R.string.action_cancel),
        onSecondaryClick = onDismiss,
        onDismissRequest = onDismiss
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(FarmTheme.shapes.input)
                .clickable { showDatePicker = true }
                .padding(vertical = FarmTheme.spacing.xs),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs)
        ) {
            Icon(Icons.Rounded.CalendarToday, contentDescription = null, tint = FarmTheme.colors.brand)
            Text(
                text = AppFormatter.formatDate(saleDate, cfg, DateStyle.MEDIUM),
                style = FarmTheme.typography.body,
                color = FarmTheme.colors.ink
            )
        }
        OutlinedTextField(
            value = priceText,
            onValueChange = { priceText = filterDecimalInput(it) },
            label = { Text(stringResource(R.string.cow_sell_price_label)) },
            suffix = { Text(cfg.displayCurrency.symbol) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = buyerName,
            onValueChange = { buyerName = it },
            label = { Text(stringResource(R.string.money_party_label)) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        DueAndPaymentMethodSection(
            cfg = cfg,
            totalMinor = saleMinor.takeIf { it > 0L },
            isFullPaid = isFullPaid,
            onFullPaidChange = { isFullPaid = it },
            paidText = paidText,
            onPaidTextChange = { paidText = it },
            paymentMethod = paymentMethod,
            onPaymentMethodChange = { paymentMethod = it }
        )
        OutlinedTextField(
            value = note,
            onValueChange = { note = it },
            label = { Text(stringResource(R.string.qa_note_label)) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
    }

    if (showDatePicker) {
        DatePickerSheet(
            title = stringResource(R.string.picker_pick_date),
            initialDate = saleDate,
            onDateSelected = {
                saleDate = it
                showDatePicker = false
            },
            onDismiss = { showDatePicker = false },
            config = cfg
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun AnimalStatusSheet(
    animal: Animal,
    cfg: FormatConfig,
    onDismiss: () -> Unit,
    onConfirmStatus: (AnimalStatus, LocalDate) -> Unit
) {
    var selectedStatus by remember(animal.status) { mutableStateOf(animal.status) }
    var statusDate by remember(animal.statusDate) { mutableStateOf(animal.statusDate ?: LocalDate.now()) }
    var showDatePicker by remember { mutableStateOf(false) }

    FarmSheet(
        title = "${stringResource(R.string.cow_action_status)} · ${animal.tag}",
        subtitle = stringResource(R.string.cow_status_sheet_hint),
        detent = FarmSheetDetent.COMPACT,
        isDirty = selectedStatus != animal.status || statusDate != (animal.statusDate ?: LocalDate.now()),
        primaryLabel = stringResource(R.string.qa_save),
        onPrimaryClick = {
            onConfirmStatus(selectedStatus, statusDate)
            onDismiss()
        },
        secondaryLabel = stringResource(R.string.action_cancel),
        onSecondaryClick = onDismiss,
        onDismissRequest = onDismiss
    ) {
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs),
            verticalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs)
        ) {
            AnimalStatus.entries.forEach { st ->
                FilterChip(
                    selected = selectedStatus == st,
                    onClick = { selectedStatus = st },
                    label = { Text(stringResource(st.labelRes())) }
                )
            }
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(FarmTheme.shapes.input)
                .clickable { showDatePicker = true }
                .padding(vertical = FarmTheme.spacing.xs),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs)
        ) {
            Icon(Icons.Rounded.CalendarToday, contentDescription = null, tint = FarmTheme.colors.brand)
            Text(
                text = AppFormatter.formatDate(statusDate, cfg, DateStyle.MEDIUM),
                style = FarmTheme.typography.body,
                color = FarmTheme.colors.ink
            )
        }
    }

    if (showDatePicker) {
        DatePickerSheet(
            title = stringResource(R.string.picker_pick_date),
            initialDate = statusDate,
            onDateSelected = {
                statusDate = it
                showDatePicker = false
            },
            onDismiss = { showDatePicker = false },
            config = cfg
        )
    }
}
