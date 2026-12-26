package com.karuhundeveloper.splitaudio.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.BluetoothAudio
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Headset
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Speaker
import androidx.compose.material.icons.rounded.Usb
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.karuhundeveloper.splitaudio.R
import com.karuhundeveloper.splitaudio.engine.AudioDeviceClassifier
import com.karuhundeveloper.splitaudio.engine.AudioDeviceSnapshot
import com.karuhundeveloper.splitaudio.engine.AudioSinkKind
import com.karuhundeveloper.splitaudio.engine.AudioSourceKind
import com.karuhundeveloper.splitaudio.engine.InputTarget
import com.karuhundeveloper.splitaudio.engine.OutputTarget
import com.karuhundeveloper.splitaudio.engine.PcmLevel
import com.karuhundeveloper.splitaudio.ui.theme.SplitAudioThemeTokens
import com.karuhundeveloper.splitaudio.util.Formatters

@Composable
fun DevicesScreen(
    outputs: List<AudioDeviceSnapshot>,
    inputs: List<AudioDeviceSnapshot>,
    selectedInput: InputTarget,
    captureOutput: OutputTarget,
    captureRunning: Boolean,
    captureStatus: String,
    micTesting: Boolean,
    micMonitorLoopback: Boolean,
    micLevel: PcmLevel,
    micError: String?,
    onBack: () -> Unit,
    onRefresh: () -> Unit,
    onSelectInput: (InputTarget) -> Unit,
    onSelectCaptureOutput: (OutputTarget) -> Unit,
    onToggleMicMonitor: (Boolean) -> Unit,
    onToggleMicTest: () -> Unit,
    onToggleCaptureReroute: () -> Unit,
) {
    val palette = SplitAudioThemeTokens.palette
    val bestOut = AudioDeviceClassifier.pickBestOutput(outputs, OutputTarget.SYSTEM)
    val bestIn = AudioDeviceClassifier.pickBestInput(inputs, selectedInput)
    var showExperimentalCapture by remember { mutableStateOf(captureRunning) }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onBack) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = stringResource(R.string.back),
                    tint = palette.text,
                )
            }
            Text(
                text = stringResource(R.string.devices_title),
                style = MaterialTheme.typography.titleLarge,
                color = palette.text,
                modifier = Modifier.weight(1f),
            )
            IconButton(onClick = onRefresh) {
                Icon(
                    imageVector = Icons.Rounded.Refresh,
                    contentDescription = stringResource(R.string.action_refresh),
                    tint = palette.text,
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // Mic selector + Live Tester card (focal hardware card)
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = palette.surface,
                border = BorderStroke(1.dp, palette.border),
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = stringResource(R.string.mic_test_title),
                            style = MaterialTheme.typography.titleMedium,
                            color = palette.text,
                        )
                        Text(
                            text = Formatters.formatDbfs(micLevel.dbfs),
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontFeatureSettings = "tnum",
                            ),
                            color = if (micTesting) palette.accent else palette.muted,
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = stringResource(R.string.mic_test_desc),
                        style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.sp),
                        color = palette.muted,
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    InputSegmentedPill(selected = selectedInput, onSelect = onSelectInput)
                    Spacer(modifier = Modifier.height(14.dp))
                    RmsMeterBar(normalizedLevel = micLevel.normalized)
                    if (micError != null) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = micError,
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.error,
                        )
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = stringResource(R.string.mic_monitor_label),
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.text,
                        )
                        Switch(
                            checked = micMonitorLoopback,
                            onCheckedChange = onToggleMicMonitor,
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = palette.onAccent,
                                checkedTrackColor = palette.accent,
                            ),
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Button(
                        onClick = onToggleMicTest,
                        modifier = Modifier.fillMaxWidth().height(48.dp),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (micTesting) palette.accent else palette.text,
                            contentColor = if (micTesting) palette.onAccent else palette.surface,
                        ),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Mic,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            stringResource(if (micTesting) R.string.mic_test_stop else R.string.mic_test_start),
                        )
                    }
                }
            }

            // Outputs list
            Text(
                text = stringResource(R.string.outputs_section),
                style = MaterialTheme.typography.titleMedium,
                color = palette.text,
                modifier = Modifier.padding(top = 4.dp),
            )
            DeviceListCard(
                devices = outputs,
                activeId = bestOut?.id,
            )

            // Inputs list
            Text(
                text = stringResource(R.string.inputs_section),
                style = MaterialTheme.typography.titleMedium,
                color = palette.text,
                modifier = Modifier.padding(top = 4.dp),
            )
            DeviceListCard(
                devices = inputs,
                activeId = bestIn?.id,
            )

            // Collapsed Experimental Audio Mirror / Reroute (Beta)
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = palette.surface,
                border = BorderStroke(1.dp, palette.border),
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { showExperimentalCapture = !showExperimentalCapture }
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.GraphicEq,
                            contentDescription = null,
                            tint = if (captureRunning) palette.accent else palette.muted,
                            modifier = Modifier.size(20.dp),
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.capture_section_title),
                                style = MaterialTheme.typography.titleMedium.copy(fontSize = 15.sp),
                                color = palette.text,
                            )
                            Text(
                                text = stringResource(R.string.capture_collapsed_hint),
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.muted,
                            )
                        }
                        Icon(
                            imageVector = if (showExperimentalCapture) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                            contentDescription = null,
                            tint = palette.muted,
                        )
                    }

                    if (showExperimentalCapture) {
                        HorizontalDivider(color = palette.divider)
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(
                                text = stringResource(R.string.capture_section_desc),
                                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.sp),
                                color = palette.muted,
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = stringResource(R.string.capture_all_apps),
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.muted,
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                listOf(
                                    OutputTarget.SPEAKER,
                                    OutputTarget.BLUETOOTH,
                                    OutputTarget.WIRED_USB,
                                ).forEach { target ->
                                    FilterChip(
                                        selected = captureOutput == target,
                                        onClick = { onSelectCaptureOutput(target) },
                                        label = { Text(outputTargetLabel(target)) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = palette.surfaceMuted,
                                            selectedLabelColor = palette.text,
                                        ),
                                    )
                                }
                            }
                            if (captureRunning && captureStatus.isNotBlank()) {
                                Spacer(modifier = Modifier.height(8.dp))
                                StatusTag(
                                    text = stringResource(R.string.capture_active_status, captureStatus),
                                    backgroundColor = palette.successSoft,
                                    contentColor = palette.success,
                                )
                            }
                            Spacer(modifier = Modifier.height(12.dp))
                            OutlinedButton(
                                onClick = onToggleCaptureReroute,
                                modifier = Modifier.fillMaxWidth().height(46.dp),
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(
                                    1.dp,
                                    if (captureRunning) palette.accent else palette.border,
                                ),
                            ) {
                                Text(
                                    text = stringResource(
                                        if (captureRunning) R.string.capture_stop else R.string.capture_start,
                                    ),
                                    color = if (captureRunning) palette.accent else palette.text,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DeviceListCard(
    devices: List<AudioDeviceSnapshot>,
    activeId: Int?,
) {
    val palette = SplitAudioThemeTokens.palette
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = palette.surface,
        border = BorderStroke(1.dp, palette.border),
    ) {
        if (devices.isEmpty()) {
            Text(
                text = stringResource(R.string.no_devices),
                style = MaterialTheme.typography.bodyMedium,
                color = palette.muted,
                modifier = Modifier.padding(16.dp),
            )
        } else {
            Column {
                devices.forEachIndexed { idx, device ->
                    val isActive = device.id == activeId
                    val icon = when {
                        device.isOutput && AudioDeviceClassifier.isBluetoothSink(device.sinkKind) ->
                            Icons.Rounded.BluetoothAudio
                        device.isOutput && device.sinkKind == AudioSinkKind.WIRED_HEADSET ->
                            Icons.Rounded.Headset
                        device.isOutput && device.sinkKind == AudioSinkKind.USB ->
                            Icons.Rounded.Usb
                        device.isOutput -> Icons.Rounded.Speaker
                        device.sourceKind == AudioSourceKind.BLUETOOTH_SCO_MIC ||
                            device.sourceKind == AudioSourceKind.BLUETOOTH_BLE_MIC ->
                            Icons.Rounded.BluetoothAudio
                        device.sourceKind == AudioSourceKind.USB_MIC -> Icons.Rounded.Usb
                        device.sourceKind == AudioSourceKind.WIRED_HEADSET_MIC -> Icons.Rounded.Headset
                        else -> Icons.Rounded.Mic
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = if (isActive) palette.text else palette.muted,
                            modifier = Modifier.size(22.dp),
                        )
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = device.name,
                                style = MaterialTheme.typography.bodyLarge.copy(
                                    fontWeight = if (isActive) FontWeight.SemiBold else FontWeight.Normal,
                                ),
                                color = palette.text,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            val rateText = Formatters.formatSampleRates(device.sampleRates)
                            if (rateText.isNotBlank()) {
                                Text(
                                    text = rateText,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.muted,
                                )
                            }
                        }
                        if (isActive) {
                            StatusTag(
                                text = stringResource(R.string.tile_on),
                                backgroundColor = palette.accentSoft,
                                contentColor = palette.accent,
                            )
                        }
                    }
                    if (idx < devices.lastIndex) {
                        HorizontalDivider(
                            color = palette.divider,
                            modifier = Modifier.padding(start = 52.dp, end = 16.dp),
                        )
                    }
                }
            }
        }
    }
}
