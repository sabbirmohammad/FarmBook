package com.farmbook.app.feature.backup

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.farmbook.app.R
import com.farmbook.app.core.common.format.AppFormatter
import com.farmbook.app.core.common.format.DateStyle
import com.farmbook.app.core.common.format.FormatConfig
import com.farmbook.app.core.designsystem.component.AlertBanner
import com.farmbook.app.core.designsystem.component.AlertBannerTone
import com.farmbook.app.core.designsystem.component.EmptyState
import com.farmbook.app.core.designsystem.component.FarmCard
import com.farmbook.app.core.designsystem.component.FarmDialog
import com.farmbook.app.core.designsystem.component.FarmDialogTone
import com.farmbook.app.core.designsystem.component.FarmSnackbarHost
import com.farmbook.app.core.designsystem.component.FarmSnackbarTone
import com.farmbook.app.core.designsystem.component.PrimaryButton
import com.farmbook.app.core.designsystem.component.ProgressSheet
import com.farmbook.app.core.designsystem.component.ProgressSheetState
import com.farmbook.app.core.designsystem.component.SecondaryButton
import com.farmbook.app.core.designsystem.component.rememberFarmSnackbarState
import com.farmbook.app.core.designsystem.theme.FarmTheme
import com.farmbook.app.domain.backup.BackupFailureReason
import com.farmbook.app.domain.backup.BackupInfo
import com.farmbook.app.domain.repository.BackupSchedule
import com.farmbook.app.feature.common.formatFileSizeText
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BackupRoute(onBackClick: () -> Unit, modifier: Modifier = Modifier, viewModel: BackupViewModel = hiltViewModel()) {
    val cfg = FarmTheme.formatConfig
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    val snackbarState = rememberFarmSnackbarState()
    val resources = LocalResources.current
    var passphrase by remember { mutableStateOf("") }
    var deleteCandidate by remember { mutableStateOf<BackupInfo?>(null) }
    val exportedMsg = stringResource(R.string.backup_export_success)

    val createFileLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/octet-stream")
    ) { uri ->
        if (uri != null) {
            viewModel.exportToDeviceUri(uri, passphrase.ifBlank { null }) {
                scope.launch { snackbarState.show(exportedMsg, FarmSnackbarTone.SUCCESS) }
            }
        }
    }

    val openFileLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            viewModel.prepareRestoreFromUri(uri, passphrase.ifBlank { null })
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = FarmTheme.colors.bg,
        snackbarHost = { FarmSnackbarHost(snackbarState) },
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.backup_title), style = FarmTheme.typography.screenTitle) },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(
                            Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(R.string.action_back)
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = FarmTheme.colors.surface)
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(FarmTheme.colors.bg)
                .padding(innerPadding)
        ) {
            state.errorReason?.let { reason ->
                Box(
                    modifier = Modifier.padding(
                        start = FarmTheme.spacing.screenPadding,
                        end = FarmTheme.spacing.screenPadding,
                        top = FarmTheme.spacing.sm
                    )
                ) {
                    BackupErrorBanner(reason = reason, onDismiss = viewModel::clearError)
                }
            }
            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(FarmTheme.spacing.screenPadding),
                verticalArrangement = Arrangement.spacedBy(FarmTheme.spacing.sm)
            ) {
                item(key = "drive_account_card") {
                    DriveAccountSection(state = state, viewModel = viewModel, passphrase = passphrase)
                }
                item(key = "backup_settings_card") {
                    BackupSettingsCard(
                        state = state,
                        passphrase = passphrase,
                        onPassphraseChange = { passphrase = it },
                        viewModel = viewModel
                    )
                }
                item(key = "device_backup_card") {
                    DeviceFileBackupCard(
                        onExportClick = {
                            createFileLauncher.launch("farmbook_backup_${System.currentTimeMillis()}.farmbook")
                        },
                        onImportClick = { openFileLauncher.launch(arrayOf("*/*")) }
                    )
                }
                if (state.cloudBackups.isNotEmpty()) {
                    item(key = "cloud_backups_title") {
                        Text(stringResource(R.string.backup_list_title), style = FarmTheme.typography.sectionTitle)
                    }
                    items(state.cloudBackups, key = { "cb_${it.id}" }) { item ->
                        CloudBackupRow(
                            info = item,
                            onRestore = { viewModel.prepareRestoreFromCloud(item.id, passphrase.ifBlank { null }) },
                            onDelete = { deleteCandidate = item }
                        )
                    }
                }
            }
        }
    }

    if (state.inProgress) {
        val pctStr = AppFormatter.formatPercent((state.progress * 100f).toDouble(), decimals = 0, config = cfg)
        ProgressSheet(
            title = stringResource(R.string.backup_progress_title),
            stepText = stringResource(R.string.backup_progress_step),
            state = ProgressSheetState.RUNNING,
            progressFraction = state.progress.takeIf { it > 0f },
            etaOrHintText = stringResource(R.string.backup_progress_hint_pct, pctStr),
            onCancel = viewModel::cancelActiveBackup
        )
    }

    state.pendingRestorePreview?.let { preview ->
        val m = preview.manifest
        FarmDialog(
            title = stringResource(R.string.backup_restore_confirm_title),
            message = stringResource(
                R.string.backup_restore_summary_fmt,
                AppFormatter.formatNumber(m.farmCount, decimals = 0, config = cfg),
                AppFormatter.formatNumber(m.projectCount, decimals = 0, config = cfg),
                AppFormatter.formatNumber(m.recordCount, decimals = 0, config = cfg),
                AppFormatter.formatNumber(m.tableCounts.size, decimals = 0, config = cfg)
            ),
            confirmLabel = stringResource(R.string.backup_restore_confirm_cta),
            dismissLabel = stringResource(R.string.action_cancel),
            tone = FarmDialogTone.DANGER,
            onConfirm = {
                viewModel.confirmRestore(passphrase.ifBlank { null }) { restored ->
                    val projStr = AppFormatter.formatNumber(restored.projectCount, decimals = 0, config = cfg)
                    val recStr = AppFormatter.formatNumber(restored.recordCount, decimals = 0, config = cfg)
                    val msg = resources.getString(R.string.backup_restore_success_fmt, projStr, recStr)
                    scope.launch { snackbarState.show(msg, FarmSnackbarTone.SUCCESS) }
                }
            },
            onDismiss = viewModel::dismissRestoreConfirm
        )
    }

    deleteCandidate?.let { info ->
        FarmDialog(
            title = stringResource(R.string.backup_delete_confirm_title),
            message = stringResource(R.string.backup_delete_confirm_msg),
            confirmLabel = stringResource(R.string.backup_delete_confirm_cta),
            dismissLabel = stringResource(R.string.backup_keep_cta),
            tone = FarmDialogTone.DANGER,
            onConfirm = {
                viewModel.deleteCloudBackup(info.id)
                deleteCandidate = null
            },
            onDismiss = { deleteCandidate = null }
        )
    }
}

@Composable
private fun DriveAccountSection(state: BackupUiState, viewModel: BackupViewModel, passphrase: String) {
    val cfg = FarmTheme.formatConfig
    val email = state.backupPrefs.accountEmail
    if (email.isNullOrBlank()) {
        FarmCard {
            EmptyState(
                title = stringResource(R.string.backup_title),
                message = stringResource(R.string.backup_not_connected_message),
                ctaText = stringResource(R.string.backup_connect_drive),
                onCtaClick = viewModel::connectDrive
            )
            Text(
                stringResource(R.string.backup_drive_privacy_note),
                style = FarmTheme.typography.caption,
                color = FarmTheme.colors.inkMuted
            )
        }
        return
    }

    FarmCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(email, style = FarmTheme.typography.sectionTitle, modifier = Modifier.weight(1f))
            TextButton(onClick = viewModel::disconnectDrive) {
                Text(stringResource(R.string.backup_switch_account))
            }
        }
        val lastAt = state.backupPrefs.lastBackupAtMillis
        val statusText = if (lastAt != null) {
            val dt = AppFormatter.formatDateMillis(lastAt, cfg, DateStyle.MEDIUM)
            val sizeStr = formatFileSizeText(state.backupPrefs.lastBackupSizeBytes ?: 0L, cfg)
            stringResource(R.string.backup_last_status_fmt, dt, sizeStr)
        } else {
            stringResource(R.string.backup_status_none)
        }
        Text(statusText, style = FarmTheme.typography.label, color = FarmTheme.colors.inkMuted)
        Spacer(modifier = Modifier.height(FarmTheme.spacing.xs))
        PrimaryButton(
            text = stringResource(R.string.backup_now_button),
            enabled = !state.inProgress,
            onClick = { viewModel.backUpNow(passphrase.ifBlank { null }) },
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun BackupSettingsCard(
    state: BackupUiState,
    passphrase: String,
    onPassphraseChange: (String) -> Unit,
    viewModel: BackupViewModel
) {
    val cfg = FarmTheme.formatConfig
    val bp = state.backupPrefs
    FarmCard {
        Text(stringResource(R.string.backup_schedule_label), style = FarmTheme.typography.sectionTitle)
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs),
            verticalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs)
        ) {
            listOf(
                BackupSchedule.OFF to R.string.backup_schedule_off,
                BackupSchedule.DAILY to R.string.backup_schedule_daily,
                BackupSchedule.WEEKLY to R.string.backup_schedule_weekly
            ).forEach { (sch, res) ->
                FilterChip(
                    selected = bp.schedule == sch,
                    onClick = { viewModel.updateSettings(schedule = sch) },
                    label = { Text(stringResource(res)) }
                )
            }
        }
        ToggleLine(
            label = stringResource(R.string.backup_wifi_only),
            checked = bp.wifiOnly,
            onCheckedChange = { viewModel.updateSettings(wifiOnly = it) }
        )
        ToggleLine(
            label = "${stringResource(R.string.backup_include_photos)} (${
                stringResource(
                    R.string.backup_estimated_size_fmt,
                    formatFileSizeText(state.estimatedSizeBytes, cfg)
                )
            })",
            checked = bp.includePhotos,
            onCheckedChange = { viewModel.updateSettings(includePhotos = it) }
        )
        ToggleLine(
            label = stringResource(R.string.backup_protect_passphrase),
            checked = bp.passphraseEnabled,
            onCheckedChange = { viewModel.updateSettings(passphraseEnabled = it) }
        )
        if (bp.passphraseEnabled) {
            Text(
                stringResource(R.string.backup_passphrase_warning),
                style = FarmTheme.typography.caption,
                color = FarmTheme.colors.loss
            )
            OutlinedTextField(
                value = passphrase,
                onValueChange = onPassphraseChange,
                label = { Text(stringResource(R.string.backup_passphrase_label)) },
                visualTransformation = PasswordVisualTransformation(),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun DeviceFileBackupCard(onExportClick: () -> Unit, onImportClick: () -> Unit) {
    FarmCard {
        Text(stringResource(R.string.backup_device_section), style = FarmTheme.typography.sectionTitle)
        Spacer(modifier = Modifier.height(FarmTheme.spacing.xs))
        Column(verticalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs)) {
            PrimaryButton(
                text = stringResource(R.string.backup_export_file),
                onClick = onExportClick,
                modifier = Modifier.fillMaxWidth()
            )
            SecondaryButton(
                text = stringResource(R.string.backup_import_file),
                onClick = onImportClick,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun CloudBackupRow(info: BackupInfo, onRestore: () -> Unit, onDelete: () -> Unit) {
    val cfg = FarmTheme.formatConfig
    FarmCard {
        val dt = AppFormatter.formatDateMillis(info.createdAtMillis, cfg, DateStyle.MEDIUM)
        val countStr = AppFormatter.formatNumber(info.recordCount, decimals = 0, config = cfg)
        val recordsLabel = pluralStringResource(R.plurals.plural_records_count, info.recordCount, countStr)
        Text(dt, style = FarmTheme.typography.sectionTitle)
        Text(
            stringResource(
                R.string.backup_cloud_row_meta_fmt,
                info.deviceName,
                formatFileSizeText(info.sizeBytes, cfg),
                recordsLabel
            ),
            style = FarmTheme.typography.label,
            color = FarmTheme.colors.inkMuted
        )
        Spacer(modifier = Modifier.height(FarmTheme.spacing.xs))
        Row(horizontalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs)) {
            PrimaryButton(
                text = stringResource(R.string.backup_restore_action),
                onClick = onRestore,
                modifier = Modifier.weight(1f)
            )
            SecondaryButton(
                text = stringResource(R.string.backup_delete_action),
                onClick = onDelete,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun BackupErrorBanner(reason: BackupFailureReason, onDismiss: () -> Unit) {
    val msgRes = when (reason) {
        BackupFailureReason.NO_NETWORK -> R.string.backup_error_no_network
        BackupFailureReason.WRONG_PASSPHRASE -> R.string.backup_error_wrong_passphrase
        BackupFailureReason.NEWER_SCHEMA_VERSION -> R.string.backup_error_newer_schema
        BackupFailureReason.DAMAGED_FILE -> R.string.backup_error_damaged
        BackupFailureReason.DRIVE_OAUTH_NOT_CONFIGURED -> R.string.backup_error_drive_setup
        else -> R.string.backup_error_damaged
    }
    AlertBanner(
        title = stringResource(R.string.backup_title),
        message = stringResource(msgRes),
        tone = AlertBannerTone.LOSS,
        actionLabel = stringResource(R.string.action_close),
        onAction = onDismiss
    )
}

@Composable
private fun ToggleLine(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = FarmTheme.typography.body, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
