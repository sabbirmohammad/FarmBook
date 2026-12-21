package com.farmbook.app.feature.update

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.farmbook.app.R
import com.farmbook.app.core.common.format.AppFormatter
import com.farmbook.app.core.common.format.DateStyle
import com.farmbook.app.core.common.format.FormatConfig
import com.farmbook.app.core.designsystem.component.FarmCard
import com.farmbook.app.core.designsystem.component.FarmSheet
import com.farmbook.app.core.designsystem.component.FarmSheetDetent
import com.farmbook.app.core.designsystem.component.FarmSnackbarTone
import com.farmbook.app.core.designsystem.component.LocalFarmSnackbar
import com.farmbook.app.core.designsystem.component.PermissionSheet
import com.farmbook.app.core.designsystem.component.PrimaryButton
import com.farmbook.app.core.designsystem.component.ProgressSheet
import com.farmbook.app.core.designsystem.component.ProgressSheetState
import com.farmbook.app.core.designsystem.theme.FarmTheme
import com.farmbook.app.domain.model.AppUpdateDownloadState
import com.farmbook.app.domain.model.AppUpdateErrorReason
import com.farmbook.app.domain.model.AppUpdateInfo
import com.farmbook.app.feature.common.formatFileSizeText
import kotlin.math.roundToInt

@Composable
fun AppUpdateSettingsCard(
    state: AppUpdateUiState,
    cfg: FormatConfig,
    onToggleAutoCheck: (Boolean) -> Unit,
    onToggleAnyNetwork: (Boolean) -> Unit,
    onActionClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val buildStr = AppFormatter.formatNumber(state.installedVersionCode, decimals = 0, config = cfg)
    val avail = state.availableUpdate
    val checkedLabel = if (state.prefs.lastCheckAtMillis != null) {
        stringResource(
            R.string.update_last_checked_fmt,
            AppFormatter.formatDateMillis(state.prefs.lastCheckAtMillis, cfg, DateStyle.MEDIUM)
        )
    } else {
        stringResource(R.string.update_never_checked)
    }

    FarmCard(modifier = modifier) {
        Text(stringResource(R.string.update_section_title), style = FarmTheme.typography.sectionTitle)
        Text(
            text = stringResource(R.string.update_current_version_fmt, state.installedVersionName, buildStr),
            style = FarmTheme.typography.body,
            color = FarmTheme.colors.ink
        )
        Text(
            text = if (avail != null) {
                stringResource(R.string.update_status_available_fmt, avail.versionName)
            } else {
                stringResource(R.string.update_status_up_to_date)
            },
            style = FarmTheme.typography.label,
            color = if (avail != null) FarmTheme.colors.gain else FarmTheme.colors.inkMuted
        )
        Text(text = checkedLabel, style = FarmTheme.typography.caption, color = FarmTheme.colors.inkMuted)
        HorizontalDivider(thickness = FarmTheme.spacing.hairline, color = FarmTheme.colors.line)
        UpdateToggleRow(
            label = stringResource(R.string.update_auto_check_label),
            checked = state.prefs.autoCheckEnabled,
            onCheckedChange = onToggleAutoCheck
        )
        UpdateToggleRow(
            label = stringResource(R.string.update_any_network_label),
            checked = state.prefs.anyNetworkEnabled,
            onCheckedChange = onToggleAnyNetwork
        )
        Text(
            text = stringResource(R.string.update_any_network_hint),
            style = FarmTheme.typography.caption,
            color = FarmTheme.colors.inkMuted
        )
        Spacer(modifier = Modifier.height(FarmTheme.spacing.xxs))
        PrimaryButton(
            text = if (avail != null) {
                stringResource(R.string.update_install_available_cta, avail.versionName)
            } else {
                stringResource(R.string.update_check_cta)
            },
            onClick = onActionClick,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun UpdateToggleRow(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .toggleable(value = checked, role = Role.Switch, onValueChange = onCheckedChange),
        horizontalArrangement = Arrangement.spacedBy(FarmTheme.spacing.sm),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = FarmTheme.typography.body,
            color = FarmTheme.colors.ink,
            modifier = Modifier.weight(1f)
        )
        Switch(checked = checked, onCheckedChange = null)
    }
}

@Composable
fun AppUpdateFlowHost(state: AppUpdateUiState, cfg: FormatConfig, viewModel: AppUpdateViewModel) {
    val snackbar = LocalFarmSnackbar.current
    val upToDateMsg = stringResource(R.string.update_up_to_date_snackbar, state.installedVersionName)
    val avail = state.availableUpdate

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        viewModel.resumePendingInstallIfPermitted()
    }

    if (state.showPromptSheet && avail != null) {
        AppUpdatePromptSheet(
            installedVersionName = state.installedVersionName,
            info = avail,
            cfg = cfg,
            onDownloadInstall = { viewModel.downloadAndInstall(avail) },
            onLater = { viewModel.dismissPromptSheet(avail) }
        )
    }

    if (state.showProgressSheet) {
        AppUpdateProgressDialogSheet(
            downloadState = state.downloadState,
            cfg = cfg,
            onActionClose = {
                viewModel.dismissProgressSheet()
                if (state.downloadState is AppUpdateDownloadState.UpToDate) {
                    snackbar?.show(upToDateMsg, FarmSnackbarTone.SUCCESS)
                }
            }
        )
    }

    if (state.showPermissionSheet) {
        PermissionSheet(
            title = stringResource(R.string.update_perm_title),
            reasonBody = stringResource(R.string.update_perm_body),
            benefitSummary = stringResource(R.string.update_perm_benefit),
            icon = Icons.Rounded.SystemUpdate,
            onAllow = { viewModel.openUnknownSourcesSettings() },
            onDismiss = { viewModel.dismissPermissionSheet() },
            permanentlyDenied = true,
            onOpenSettings = { viewModel.openUnknownSourcesSettings() }
        )
    }
}

@Composable
private fun AppUpdatePromptSheet(
    installedVersionName: String,
    info: AppUpdateInfo,
    cfg: FormatConfig,
    onDownloadInstall: () -> Unit,
    onLater: () -> Unit
) {
    val changelog = info.changelog.ifBlank { stringResource(R.string.update_default_changelog) }
    FarmSheet(
        title = stringResource(R.string.update_sheet_title_fmt, info.versionName),
        subtitle = stringResource(R.string.update_sheet_subtitle_fmt, installedVersionName, info.versionName),
        detent = FarmSheetDetent.HALF,
        primaryLabel = stringResource(R.string.update_download_install_cta),
        onPrimaryClick = onDownloadInstall,
        secondaryLabel = stringResource(R.string.update_later_cta),
        onSecondaryClick = onLater,
        onDismissRequest = onLater
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(FarmTheme.spacing.sm)) {
            Text(stringResource(R.string.update_whats_new_label), style = FarmTheme.typography.sectionTitle)
            Text(changelog, style = FarmTheme.typography.body, color = FarmTheme.colors.ink)
            info.sizeBytes?.let { bytes ->
                Text(
                    text = stringResource(R.string.update_size_fmt, formatFileSizeText(bytes, cfg)),
                    style = FarmTheme.typography.label,
                    color = FarmTheme.colors.inkMuted
                )
            }
            Text(
                text = stringResource(R.string.update_any_network_hint),
                style = FarmTheme.typography.caption,
                color = FarmTheme.colors.inkMuted
            )
        }
    }
}

@Composable
private fun AppUpdateProgressDialogSheet(
    downloadState: AppUpdateDownloadState,
    cfg: FormatConfig,
    onActionClose: () -> Unit
) {
    when (downloadState) {
        is AppUpdateDownloadState.Downloading -> {
            val pct = AppFormatter.formatPercent(downloadState.progress.toDouble(), config = cfg)
            val hint = if (downloadState.totalBytes > 0L) {
                stringResource(
                    R.string.update_downloading_bytes_fmt,
                    formatFileSizeText(downloadState.downloadedBytes, cfg),
                    formatFileSizeText(downloadState.totalBytes, cfg)
                )
            } else {
                formatFileSizeText(downloadState.downloadedBytes, cfg)
            }
            ProgressSheet(
                title = stringResource(R.string.update_downloading_title),
                stepText = stringResource(R.string.update_downloading_step_fmt, pct),
                state = ProgressSheetState.RUNNING,
                progressFraction = if (downloadState.totalBytes > 0L) {
                    (downloadState.progress * 100f).roundToInt() / 100f
                } else {
                    null
                },
                etaOrHintText = hint,
                onCancel = onActionClose
            )
        }

        is AppUpdateDownloadState.ReadyToInstall -> {
            ProgressSheet(
                title = stringResource(R.string.update_ready_title),
                stepText = stringResource(R.string.update_ready_step),
                state = ProgressSheetState.SUCCESS,
                actionLabel = stringResource(R.string.action_close),
                onActionClick = onActionClose
            )
        }

        is AppUpdateDownloadState.Error -> {
            ProgressSheet(
                title = stringResource(R.string.update_section_title),
                stepText = errorMessageFor(downloadState.reason),
                state = ProgressSheetState.ERROR,
                actionLabel = stringResource(R.string.action_close),
                onActionClick = onActionClose
            )
        }

        else -> {
            ProgressSheet(
                title = stringResource(R.string.update_checking_title),
                stepText = stringResource(R.string.update_checking_step),
                state = ProgressSheetState.RUNNING,
                onCancel = onActionClose
            )
        }
    }
}

@Composable
private fun errorMessageFor(reason: AppUpdateErrorReason): String = stringResource(
    when (reason) {
        AppUpdateErrorReason.NO_NETWORK -> R.string.update_err_no_network
        AppUpdateErrorReason.RATE_LIMITED -> R.string.update_err_rate_limited
        AppUpdateErrorReason.SERVER_UNREACHABLE -> R.string.update_err_unreachable
        AppUpdateErrorReason.INVALID_MANIFEST -> R.string.update_err_manifest
        AppUpdateErrorReason.UNTRUSTED_URL -> R.string.update_err_untrusted
        AppUpdateErrorReason.CHECKSUM_MISMATCH -> R.string.update_err_checksum
        AppUpdateErrorReason.DOWNLOAD_FAILED -> R.string.update_err_download
        AppUpdateErrorReason.CORRUPT_APK -> R.string.update_err_corrupt
        AppUpdateErrorReason.INSTALL_FAILED -> R.string.update_err_install
    }
)
