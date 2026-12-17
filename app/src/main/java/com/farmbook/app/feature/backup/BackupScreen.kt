package com.farmbook.app.feature.backup

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHostState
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.farmbook.app.R
import com.farmbook.app.core.designsystem.component.EmptyState
import com.farmbook.app.core.designsystem.component.FarmCard
import com.farmbook.app.core.designsystem.component.PrimaryButton
import com.farmbook.app.core.designsystem.component.SecondaryButton
import com.farmbook.app.core.designsystem.theme.FarmTheme
import com.farmbook.app.domain.backup.BackupFailureReason
import com.farmbook.app.domain.backup.BackupInfo
import com.farmbook.app.domain.repository.BackupSchedule
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BackupRoute(
    snackbarHostState: SnackbarHostState,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: BackupViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    var passphrase by remember { mutableStateOf("") }
    val exportedMsg = stringResource(R.string.backup_export_success)
    val restoreSuccessFmt = stringResource(R.string.backup_restore_success_fmt)

    val createFileLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/octet-stream")
    ) { uri ->
        if (uri != null) {
            viewModel.exportToDeviceUri(uri, passphrase.ifBlank { null }) {
                scope.launch { snackbarHostState.showSnackbar(exportedMsg) }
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
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .background(FarmTheme.colors.bg)
                .padding(innerPadding),
            contentPadding = PaddingValues(FarmTheme.spacing.screenPadding),
            verticalArrangement = Arrangement.spacedBy(FarmTheme.spacing.sm)
        ) {
            state.errorReason?.let { reason ->
                item(key = "backup_error") { BackupErrorBanner(reason = reason, onDismiss = viewModel::clearError) }
            }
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
                        onDelete = { viewModel.deleteCloudBackup(item.id) }
                    )
                }
            }
        }
    }

    state.pendingRestorePreview?.let { preview ->
        val m = preview.manifest
        AlertDialog(
            onDismissRequest = viewModel::dismissRestoreConfirm,
            title = { Text(stringResource(R.string.backup_restore_confirm_title)) },
            text = {
                Text(
                    stringResource(
                        R.string.backup_restore_summary_fmt,
                        m.farmCount,
                        m.projectCount,
                        m.recordCount,
                        m.tableCounts.size
                    )
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.confirmRestore(passphrase.ifBlank { null }) { restored ->
                            val msg = String.format(restoreSuccessFmt, restored.projectCount, restored.recordCount)
                            scope.launch { snackbarHostState.showSnackbar(msg) }
                        }
                    }
                ) {
                    Text(stringResource(R.string.backup_restore_confirm_cta))
                }
            },
            dismissButton = {
                TextButton(onClick = viewModel::dismissRestoreConfirm) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        )
    }
}

@Composable
private fun DriveAccountSection(state: BackupUiState, viewModel: BackupViewModel, passphrase: String) {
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
            Text(email, style = FarmTheme.typography.sectionTitle)
            TextButton(onClick = viewModel::disconnectDrive) {
                Text(stringResource(R.string.backup_switch_account))
            }
        }
        val lastAt = state.backupPrefs.lastBackupAtMillis
        val statusText = if (lastAt != null) {
            val dt = Instant.ofEpochMilli(lastAt)
                .atZone(ZoneId.systemDefault())
                .format(DateTimeFormatter.ofPattern("d MMM h:mm a"))
            "Last backup: $dt · ${formatBytes(state.backupPrefs.lastBackupSizeBytes ?: 0L)}"
        } else {
            stringResource(R.string.backup_status_none)
        }
        Text(statusText, style = FarmTheme.typography.label, color = FarmTheme.colors.inkMuted)
        Spacer(modifier = Modifier.height(FarmTheme.spacing.xs))
        if (state.inProgress) {
            LinearProgressIndicator(progress = { state.progress }, modifier = Modifier.fillMaxWidth())
            Spacer(modifier = Modifier.height(FarmTheme.spacing.xs))
            SecondaryButton(
                text = stringResource(R.string.action_cancel),
                onClick = viewModel::cancelActiveBackup,
                modifier = Modifier.fillMaxWidth()
            )
        } else {
            PrimaryButton(
                text = stringResource(R.string.backup_now_button),
                onClick = { viewModel.backUpNow(passphrase.ifBlank { null }) },
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun BackupSettingsCard(
    state: BackupUiState,
    passphrase: String,
    onPassphraseChange: (String) -> Unit,
    viewModel: BackupViewModel
) {
    val bp = state.backupPrefs
    FarmCard {
        Text(stringResource(R.string.backup_schedule_label), style = FarmTheme.typography.sectionTitle)
        Row(horizontalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs)) {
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
                stringResource(R.string.backup_estimated_size_fmt, formatBytes(state.estimatedSizeBytes))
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
        Row(horizontalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs)) {
            PrimaryButton(
                text = stringResource(R.string.backup_export_file),
                onClick = onExportClick,
                modifier = Modifier.weight(1f)
            )
            SecondaryButton(
                text = stringResource(R.string.backup_import_file),
                onClick = onImportClick,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun CloudBackupRow(info: BackupInfo, onRestore: () -> Unit, onDelete: () -> Unit) {
    FarmCard {
        val dt = Instant.ofEpochMilli(info.createdAtMillis)
            .atZone(ZoneId.systemDefault())
            .format(DateTimeFormatter.ofPattern("d MMM yyyy · h:mm a"))
        Text(dt, style = FarmTheme.typography.sectionTitle)
        Text(
            "${info.deviceName} · ${formatBytes(info.sizeBytes)} · ${info.recordCount} records",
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
    FarmCard(containerColor = FarmTheme.colors.lossSoft, borderColor = FarmTheme.colors.loss) {
        Text(stringResource(msgRes), style = FarmTheme.typography.body, color = FarmTheme.colors.loss)
        TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_close)) }
    }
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

private fun formatBytes(bytes: Long): String = when {
    bytes >= 1_048_576L -> String.format(Locale.US, "%.1f MB", bytes / 1_048_576.0)
    bytes >= 1_024L -> String.format(Locale.US, "%.0f KB", bytes / 1_024.0)
    else -> "$bytes B"
}
