package com.farmbook.app.feature.finance

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.farmbook.app.R
import com.farmbook.app.core.common.money.MoneyFormatter
import com.farmbook.app.core.designsystem.component.CollapsingAccentTopBar
import com.farmbook.app.core.designsystem.component.EmptyState
import com.farmbook.app.core.designsystem.component.FarmCard
import com.farmbook.app.core.designsystem.component.KpiTile
import com.farmbook.app.core.designsystem.theme.FarmTheme
import com.farmbook.app.domain.model.LedgerEntry
import com.farmbook.app.domain.model.LedgerKind
import com.farmbook.app.domain.repository.FinanceRepository
import com.farmbook.app.domain.repository.UserPreferencesRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

data class MoneyShellUiState(
    val entries: List<LedgerEntry> = emptyList(),
    val incomeMinor: Long = 0L,
    val costMinor: Long = 0L,
    val currencyCode: String = "USD"
)

@HiltViewModel
class MoneyShellViewModel @Inject constructor(
    financeRepository: FinanceRepository,
    preferencesRepository: UserPreferencesRepository
) : ViewModel() {
    val uiState: StateFlow<MoneyShellUiState> = combine(
        financeRepository.observeAllEntries(),
        preferencesRepository.preferences
    ) { entries, prefs ->
        MoneyShellUiState(
            entries = entries,
            incomeMinor = entries.filter { it.kind == LedgerKind.INCOME }.sumOf { it.amountMinor },
            costMinor = entries.filter { it.kind == LedgerKind.EXPENSE || it.kind == LedgerKind.LABOUR }
                .sumOf { it.amountMinor },
            currencyCode = prefs.currencyCode
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = MoneyShellUiState()
    )
}

@Composable
fun MoneyShellRoute(
    onAddEntryClick: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: MoneyShellViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(FarmTheme.colors.bg)
    ) {
        CollapsingAccentTopBar(title = stringResource(R.string.nav_money)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs)
            ) {
                KpiTile(
                    label = stringResource(R.string.today_income_label),
                    value = MoneyFormatter.format(state.incomeMinor, state.currencyCode),
                    accentColor = FarmTheme.colors.gain,
                    modifier = Modifier.weight(1f)
                )
                KpiTile(
                    label = stringResource(R.string.today_cost_label),
                    value = MoneyFormatter.format(state.costMinor, state.currencyCode),
                    accentColor = FarmTheme.colors.loss,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        if (state.entries.isEmpty()) {
            EmptyState(
                title = stringResource(R.string.nav_money),
                message = stringResource(R.string.today_insight_empty),
                ctaText = stringResource(R.string.qa_add_expense),
                onCtaClick = onAddEntryClick,
                modifier = Modifier.padding(top = FarmTheme.spacing.xl)
            )
        } else {
            LazyColumn(
                contentPadding = PaddingValues(
                    start = FarmTheme.spacing.screenPadding,
                    end = FarmTheme.spacing.screenPadding,
                    top = FarmTheme.spacing.md,
                    bottom = 96.dp
                ),
                verticalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs)
            ) {
                items(state.entries.take(30), key = { it.id }) { entry ->
                    FarmCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    entry.category,
                                    style = FarmTheme.typography.sectionTitle,
                                    color = FarmTheme.colors.ink
                                )
                                Text(
                                    entry.date.toString(),
                                    style = FarmTheme.typography.caption,
                                    color = FarmTheme.colors.inkMuted
                                )
                            }
                            val signed = if (entry.kind == LedgerKind.INCOME) entry.amountMinor else -entry.amountMinor
                            Text(
                                text = MoneyFormatter.format(signed, state.currencyCode, showSign = true),
                                style = FarmTheme.typography.numericBody,
                                color = if (signed >= 0) FarmTheme.colors.gain else FarmTheme.colors.loss
                            )
                        }
                    }
                }
            }
        }
    }
}
