package com.karuhundeveloper.splitaudio.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Headset
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.SystemUpdateAlt
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.karuhundeveloper.splitaudio.BuildConfig
import com.karuhundeveloper.splitaudio.R
import com.karuhundeveloper.splitaudio.core.UpdateUiState
import com.karuhundeveloper.splitaudio.engine.AdbCommandBuilder
import com.karuhundeveloper.splitaudio.engine.CapabilityReport
import com.karuhundeveloper.splitaudio.engine.PrivilegeMode
import com.karuhundeveloper.splitaudio.ui.theme.SplitAudioThemeTokens
import com.karuhundeveloper.splitaudio.util.Formatters

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MenuSheet(
    autoApplyOnStart: Boolean,
    onToggleAutoApply: (Boolean) -> Unit,
    onOpenApps: () -> Unit,
    onOpenDevices: () -> Unit,
    onOpenLogs: () -> Unit,
    onOpenCapabilities: () -> Unit,
    onOpenUpdates: () -> Unit,
    onOpenBatterySettings: () -> Unit,
    onOpenGitHub: () -> Unit,
    onDismiss: () -> Unit,
) {
    val palette = SplitAudioThemeTokens.palette
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = palette.surface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
        ) {
            Text(
                text = stringResource(R.string.menu_title),
                style = MaterialTheme.typography.titleLarge,
                color = palette.text,
            )
            Text(
                text = stringResource(R.string.menu_version, BuildConfig.VERSION_NAME),
                style = MaterialTheme.typography.labelSmall,
                color = palette.muted,
            )
            Spacer(modifier = Modifier.height(14.dp))

            MenuActionRow(Icons.Rounded.Apps, stringResource(R.string.apps_title)) {
                onDismiss(); onOpenApps()
            }
            MenuActionRow(Icons.Rounded.Headset, stringResource(R.string.devices_title)) {
                onDismiss(); onOpenDevices()
            }
            MenuActionRow(Icons.Rounded.History, stringResource(R.string.logs_title)) {
                onDismiss(); onOpenLogs()
            }
            MenuActionRow(Icons.Rounded.Info, stringResource(R.string.capabilities_title)) {
                onDismiss(); onOpenCapabilities()
            }
            MenuActionRow(Icons.Rounded.SystemUpdateAlt, stringResource(R.string.updates_title)) {
                onDismiss(); onOpenUpdates()
            }
            MenuActionRow(Icons.Rounded.BatteryChargingFull, stringResource(R.string.action_battery_settings)) {
                onDismiss(); onOpenBatterySettings()
            }

            HorizontalDivider(color = palette.divider, modifier = Modifier.padding(vertical = 10.dp))

            Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                    Text(
                        text = stringResource(R.string.updates_auto_apply_label),
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.text,
                    )
                    Text(
                        text = stringResource(R.string.updates_auto_apply_desc),
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.muted,
                    )
                }
                Switch(
                    checked = autoApplyOnStart,
                    onCheckedChange = onToggleAutoApply,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = palette.onAccent,
                        checkedTrackColor = palette.accent,
                    ),
                )
            }

            HorizontalDivider(color = palette.divider, modifier = Modifier.padding(vertical = 10.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onDismiss(); onOpenGitHub() }
                    .padding(vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_github),
                    contentDescription = null,
                    tint = palette.text,
                    modifier = Modifier.size(20.dp),
                )
                Spacer(modifier = Modifier.width(14.dp))
                Text(
                    text = stringResource(R.string.menu_source),
                    style = MaterialTheme.typography.bodyLarge,
                    color = palette.text,
                )
            }
        }
    }
}

@Composable
private fun MenuActionRow(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
) {
    val palette = SplitAudioThemeTokens.palette
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, contentDescription = null, tint = palette.accent, modifier = Modifier.size(20.dp))
        Spacer(modifier = Modifier.width(14.dp))
        Text(label, style = MaterialTheme.typography.bodyLarge, color = palette.text)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CapabilitiesSheet(
    capabilities: CapabilityReport,
    onRequestShizuku: () -> Unit,
    onOpenShizukuPlay: () -> Unit,
    onOpenShizukuApk: () -> Unit,
    onOpenBatterySettings: () -> Unit,
    onRefresh: () -> Unit,
    onDismiss: () -> Unit,
) {
    val palette = SplitAudioThemeTokens.palette
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = palette.surface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
        ) {
            Text(
                text = stringResource(R.string.capabilities_title),
                style = MaterialTheme.typography.titleLarge,
                color = palette.text,
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = stringResource(R.string.capabilities_intro),
                style = MaterialTheme.typography.bodyMedium,
                color = palette.muted,
            )
            Spacer(modifier = Modifier.height(16.dp))

            CapRow(stringResource(R.string.cap_device), "${capabilities.manufacturer} ${capabilities.model}".trim())
            CapRow(stringResource(R.string.cap_android), "API ${capabilities.sdkInt}")
            CapRow(
                stringResource(R.string.cap_mode),
                when (capabilities.privilegeMode) {
                    PrivilegeMode.ROOT -> stringResource(R.string.card_privilege_root)
                    PrivilegeMode.SHIZUKU -> stringResource(R.string.card_privilege_shizuku)
                    PrivilegeMode.STANDARD -> stringResource(R.string.card_privilege_standard)
                },
            )
            CapRow(
                stringResource(R.string.cap_appops),
                stringResource(if (capabilities.canModifyAppOpsFocus) R.string.cap_yes else R.string.cap_no),
                highlightPositive = capabilities.canModifyAppOpsFocus,
            )
            CapRow(
                stringResource(R.string.cap_routing),
                stringResource(if (capabilities.canModifyAudioRouting) R.string.cap_yes else R.string.cap_no),
                highlightPositive = capabilities.canModifyAudioRouting,
            )
            CapRow(
                stringResource(R.string.cap_shizuku),
                when {
                    capabilities.shizukuPermissionGranted && capabilities.shizukuRunning -> stringResource(R.string.cap_yes)
                    capabilities.shizukuRunning -> stringResource(R.string.cap_shizuku_no_perm)
                    capabilities.shizukuInstalled -> stringResource(R.string.cap_shizuku_stopped)
                    else -> stringResource(R.string.cap_shizuku_not_installed)
                },
                highlightPositive = capabilities.shizukuRunning && capabilities.shizukuPermissionGranted,
            )
            CapRow(
                stringResource(R.string.cap_root),
                stringResource(if (capabilities.rootAvailable) R.string.cap_yes else R.string.cap_no),
                highlightPositive = capabilities.rootAvailable,
            )

            Spacer(modifier = Modifier.height(14.dp))
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = palette.warningBackground,
            ) {
                Text(
                    text = stringResource(R.string.cap_miui_tip),
                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.5.sp),
                    color = palette.warningText,
                    modifier = Modifier.padding(14.dp),
                )
            }

            Spacer(modifier = Modifier.height(16.dp))
            if (!capabilities.shizukuInstalled) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Button(
                        onClick = onOpenShizukuPlay,
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = palette.text,
                            contentColor = palette.surface,
                        ),
                        shape = RoundedCornerShape(10.dp),
                    ) {
                        Text(stringResource(R.string.action_open_shizuku_site), fontSize = 12.sp)
                    }
                    OutlinedButton(
                        onClick = onOpenShizukuApk,
                        modifier = Modifier.weight(1f),
                        border = BorderStroke(1.dp, palette.border),
                        shape = RoundedCornerShape(10.dp),
                    ) {
                        Text(stringResource(R.string.action_download_shizuku_apk), fontSize = 12.sp, color = palette.text)
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (capabilities.shizukuRunning && !capabilities.shizukuPermissionGranted) {
                    Button(
                        onClick = onRequestShizuku,
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = palette.onAccent),
                    ) {
                        Text(stringResource(R.string.action_request_shizuku))
                    }
                } else {
                    OutlinedButton(
                        onClick = onRefresh,
                        modifier = Modifier.weight(1f),
                        border = BorderStroke(1.dp, palette.border),
                    ) {
                        Text(stringResource(R.string.action_refresh))
                    }
                }
                OutlinedButton(
                    onClick = onOpenBatterySettings,
                    modifier = Modifier.weight(1f),
                    border = BorderStroke(1.dp, palette.border),
                ) {
                    Text(stringResource(R.string.action_battery_settings))
                }
            }
        }
    }
}

@Composable
private fun CapRow(
    label: String,
    value: String,
    highlightPositive: Boolean? = null,
) {
    val palette = SplitAudioThemeTokens.palette
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = palette.muted)
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
            color = when (highlightPositive) {
                true -> palette.success
                false -> palette.warningText
                null -> palette.text
            },
        )
    }
    HorizontalDivider(color = palette.divider)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdbCommandsSheet(
    lockedPackages: List<String>,
    onCopy: (String) -> Unit,
    onOpenShizukuPlay: () -> Unit,
    onOpenShizukuApk: () -> Unit,
    onOpenDevOptions: () -> Unit,
    onDismiss: () -> Unit,
) {
    val palette = SplitAudioThemeTokens.palette
    val applyScript = AdbCommandBuilder.batchApply(lockedPackages)
    val restoreScript = AdbCommandBuilder.batchRestore(lockedPackages)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = palette.surface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
        ) {
            Text(
                text = stringResource(R.string.adb_sheet_title),
                style = MaterialTheme.typography.titleLarge,
                color = palette.text,
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = stringResource(R.string.adb_sheet_desc),
                style = MaterialTheme.typography.bodyMedium,
                color = palette.muted,
            )
            Spacer(modifier = Modifier.height(14.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Button(
                    onClick = onOpenShizukuPlay,
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = palette.text,
                        contentColor = palette.surface,
                    ),
                    shape = RoundedCornerShape(10.dp),
                ) {
                    Text(stringResource(R.string.action_open_shizuku_site), fontSize = 12.sp)
                }
                OutlinedButton(
                    onClick = onOpenShizukuApk,
                    modifier = Modifier.weight(1f),
                    border = BorderStroke(1.dp, palette.border),
                    shape = RoundedCornerShape(10.dp),
                ) {
                    Text(stringResource(R.string.action_download_shizuku_apk), fontSize = 12.sp, color = palette.text)
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedButton(
                onClick = onOpenDevOptions,
                modifier = Modifier.fillMaxWidth(),
                border = BorderStroke(1.dp, palette.border),
                shape = RoundedCornerShape(10.dp),
            ) {
                Text(stringResource(R.string.action_open_dev_options), fontSize = 12.sp, color = palette.text)
            }
            Spacer(modifier = Modifier.height(16.dp))

            if (lockedPackages.isEmpty()) {
                Text(
                    text = stringResource(R.string.adb_empty_apps),
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.warningText,
                )
            } else {
                CommandBlock(
                    title = stringResource(R.string.adb_apply_label),
                    command = applyScript,
                    onCopy = { onCopy(applyScript) },
                )
                Spacer(modifier = Modifier.height(14.dp))
                CommandBlock(
                    title = stringResource(R.string.adb_restore_label),
                    command = restoreScript,
                    onCopy = { onCopy(restoreScript) },
                )
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = stringResource(R.string.adb_verify_note),
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.muted,
                )
            }
        }
    }
}

@Composable
private fun CommandBlock(
    title: String,
    command: String,
    onCopy: () -> Unit,
) {
    val palette = SplitAudioThemeTokens.palette
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(title, style = MaterialTheme.typography.labelLarge, color = palette.text)
            OutlinedButton(
                onClick = onCopy,
                border = BorderStroke(1.dp, palette.border),
                shape = RoundedCornerShape(8.dp),
            ) {
                Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(14.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(stringResource(R.string.action_copy))
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = command,
            style = MaterialTheme.typography.labelSmall.copy(
                fontFamily = FontFamily.Monospace,
                fontSize = 11.5.sp,
                lineHeight = 16.sp,
            ),
            color = palette.text,
            modifier = Modifier
                .fillMaxWidth()
                .background(palette.surfaceMuted, RoundedCornerShape(10.dp))
                .horizontalScroll(rememberScrollState())
                .padding(12.dp),
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UpdatesSheet(
    state: UpdateUiState,
    canInstallPackages: Boolean,
    onCheck: () -> Unit,
    onDownload: () -> Unit,
    onInstall: (String) -> Unit,
    onGrantInstall: () -> Unit,
    onDismiss: () -> Unit,
) {
    val palette = SplitAudioThemeTokens.palette
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = palette.surface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
        ) {
            Text(
                text = stringResource(R.string.updates_title),
                style = MaterialTheme.typography.titleLarge,
                color = palette.text,
            )
            Text(
                text = stringResource(R.string.updates_current, BuildConfig.VERSION_NAME),
                style = MaterialTheme.typography.labelSmall,
                color = palette.muted,
            )
            Spacer(modifier = Modifier.height(16.dp))

            when (state) {
                UpdateUiState.Idle -> {
                    Text(
                        text = stringResource(R.string.updates_idle_hint),
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.muted,
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Button(
                        onClick = onCheck,
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = palette.onAccent),
                    ) {
                        Text(stringResource(R.string.action_check_updates))
                    }
                }
                UpdateUiState.Checking -> {
                    Text(
                        text = stringResource(R.string.updates_checking),
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.muted,
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth(), color = palette.accent)
                }
                is UpdateUiState.UpToDate -> {
                    Text(
                        text = stringResource(R.string.updates_up_to_date, state.version),
                        style = MaterialTheme.typography.bodyLarge,
                        color = palette.success,
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    OutlinedButton(onClick = onCheck, modifier = Modifier.fillMaxWidth()) {
                        Text(stringResource(R.string.action_check_updates))
                    }
                }
                is UpdateUiState.Available -> {
                    Text(
                        text = stringResource(R.string.updates_available, state.release.tag),
                        style = MaterialTheme.typography.titleMedium,
                        color = palette.accent,
                    )
                    val apk = state.release.apk
                    if (apk != null) {
                        Text(
                            text = "${apk.name} (${Formatters.formatBytes(apk.size)})",
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.muted,
                        )
                    }
                    if (state.release.notes.isNotBlank()) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = state.release.notes,
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.text,
                        )
                    }
                    Spacer(modifier = Modifier.height(16.dp))
                    Button(
                        onClick = onDownload,
                        enabled = apk != null,
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = palette.onAccent),
                    ) {
                        Text(stringResource(R.string.action_download_update))
                    }
                }
                is UpdateUiState.Downloading -> {
                    val pct = (state.progress * 100).toInt().coerceIn(0, 100)
                    Text(
                        text = stringResource(R.string.updates_downloading, pct),
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.text,
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    LinearProgressIndicator(
                        progress = { state.progress },
                        modifier = Modifier.fillMaxWidth(),
                        color = palette.accent,
                    )
                }
                is UpdateUiState.ReadyToInstall -> {
                    Text(
                        text = stringResource(R.string.updates_ready),
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.success,
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    if (!canInstallPackages) {
                        Button(
                            onClick = onGrantInstall,
                            modifier = Modifier.fillMaxWidth(),
                            colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = palette.onAccent),
                        ) {
                            Text(stringResource(R.string.action_grant_install))
                        }
                    } else {
                        Button(
                            onClick = { onInstall(state.filePath) },
                            modifier = Modifier.fillMaxWidth(),
                            colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = palette.onAccent),
                        ) {
                            Text(stringResource(R.string.action_install_update))
                        }
                    }
                }
                is UpdateUiState.Error -> {
                    Text(
                        text = "${stringResource(R.string.updates_error_prefix)} ${state.message}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.error,
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    OutlinedButton(onClick = onCheck, modifier = Modifier.fillMaxWidth()) {
                        Text(stringResource(R.string.action_check_updates))
                    }
                }
            }
        }
    }
}
