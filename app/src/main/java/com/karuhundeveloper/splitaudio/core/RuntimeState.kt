package com.karuhundeveloper.splitaudio.core

import android.graphics.drawable.Drawable
import com.karuhundeveloper.splitaudio.engine.AppCategory
import com.karuhundeveloper.splitaudio.engine.AppRule
import com.karuhundeveloper.splitaudio.engine.AudioDeviceSnapshot
import com.karuhundeveloper.splitaudio.engine.CapabilityReport
import com.karuhundeveloper.splitaudio.engine.InputTarget
import com.karuhundeveloper.splitaudio.engine.OutputTarget
import com.karuhundeveloper.splitaudio.engine.PcmLevel
import com.karuhundeveloper.splitaudio.update.AppRelease
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class LogCategory {
    FOCUS,
    DEVICES,
    SYSTEM,
    CAPTURE,
    UPDATE,
}

data class LogEntry(
    val id: Long,
    val timestampMs: Long,
    val category: LogCategory,
    val message: String,
    val isError: Boolean = false,
)

data class InstalledAppItem(
    val packageName: String,
    val label: String,
    val uid: Int,
    val category: AppCategory,
    val icon: Drawable?,
    val isSystem: Boolean,
)

sealed interface UpdateUiState {
    data object Idle : UpdateUiState
    data object Checking : UpdateUiState
    data class UpToDate(val version: String) : UpdateUiState
    data class Available(val release: AppRelease) : UpdateUiState
    data class Downloading(val release: AppRelease, val progress: Float) : UpdateUiState
    data class ReadyToInstall(val release: AppRelease, val filePath: String) : UpdateUiState
    data class Error(val message: String) : UpdateUiState
}

/**
 * Single process-global source of truth shared between the UI, background services,
 * Quick Settings tile, and device monitors.
 */
object RuntimeState {
    private val _running = MutableStateFlow(false)
    val running: StateFlow<Boolean> = _running.asStateFlow()

    private val _captureRunning = MutableStateFlow(false)
    val captureRunning: StateFlow<Boolean> = _captureRunning.asStateFlow()

    private val _captureStatus = MutableStateFlow("")
    val captureStatus: StateFlow<String> = _captureStatus.asStateFlow()

    private val _selectedInput = MutableStateFlow(InputTarget.AUTO)
    val selectedInput: StateFlow<InputTarget> = _selectedInput.asStateFlow()

    private val _preferredOutput = MutableStateFlow(OutputTarget.BLUETOOTH)
    val preferredOutput: StateFlow<OutputTarget> = _preferredOutput.asStateFlow()

    private val _captureOutput = MutableStateFlow(OutputTarget.SPEAKER)
    val captureOutput: StateFlow<OutputTarget> = _captureOutput.asStateFlow()

    private val _outputs = MutableStateFlow<List<AudioDeviceSnapshot>>(emptyList())
    val outputs: StateFlow<List<AudioDeviceSnapshot>> = _outputs.asStateFlow()

    private val _inputs = MutableStateFlow<List<AudioDeviceSnapshot>>(emptyList())
    val inputs: StateFlow<List<AudioDeviceSnapshot>> = _inputs.asStateFlow()

    private val _activePlaybackCount = MutableStateFlow(0)
    val activePlaybackCount: StateFlow<Int> = _activePlaybackCount.asStateFlow()

    private val _rules = MutableStateFlow<Map<String, AppRule>>(emptyMap())
    val rules: StateFlow<Map<String, AppRule>> = _rules.asStateFlow()

    private val _focusVerifiedState = MutableStateFlow<Map<String, Boolean>>(emptyMap())
    val focusVerifiedState: StateFlow<Map<String, Boolean>> = _focusVerifiedState.asStateFlow()

    private val _capabilities = MutableStateFlow(CapabilityReport())
    val capabilities: StateFlow<CapabilityReport> = _capabilities.asStateFlow()

    private val _micTesting = MutableStateFlow(false)
    val micTesting: StateFlow<Boolean> = _micTesting.asStateFlow()

    private val _micMonitorLoopback = MutableStateFlow(false)
    val micMonitorLoopback: StateFlow<Boolean> = _micMonitorLoopback.asStateFlow()

    private val _micLevel = MutableStateFlow(PcmLevel(0f, -60f))
    val micLevel: StateFlow<PcmLevel> = _micLevel.asStateFlow()

    private val _micError = MutableStateFlow<String?>(null)
    val micError: StateFlow<String?> = _micError.asStateFlow()

    private val _updateState = MutableStateFlow<UpdateUiState>(UpdateUiState.Idle)
    val updateState: StateFlow<UpdateUiState> = _updateState.asStateFlow()

    private val _latestRelease = MutableStateFlow<AppRelease?>(null)
    val latestRelease: StateFlow<AppRelease?> = _latestRelease.asStateFlow()

    private val _autoApplyOnStart = MutableStateFlow(true)
    val autoApplyOnStart: StateFlow<Boolean> = _autoApplyOnStart.asStateFlow()

    fun setRunning(value: Boolean) { _running.value = value }
    fun setCaptureRunning(value: Boolean, status: String = "") {
        _captureRunning.value = value
        _captureStatus.value = status
    }
    fun setSelectedInput(target: InputTarget) { _selectedInput.value = target }
    fun setPreferredOutput(target: OutputTarget) { _preferredOutput.value = target }
    fun setCaptureOutput(target: OutputTarget) { _captureOutput.value = target }
    fun setDevices(outputs: List<AudioDeviceSnapshot>, inputs: List<AudioDeviceSnapshot>) {
        _outputs.value = outputs
        _inputs.value = inputs
    }
    fun setActivePlaybackCount(count: Int) { _activePlaybackCount.value = count }
    fun setRules(rules: Map<String, AppRule>) { _rules.value = rules }
    fun setFocusVerifiedState(state: Map<String, Boolean>) { _focusVerifiedState.value = state }
    fun updateFocusVerified(packageName: String, ignored: Boolean) {
        _focusVerifiedState.value = _focusVerifiedState.value + (packageName to ignored)
    }
    fun setCapabilities(report: CapabilityReport) { _capabilities.value = report }
    fun setMicTesting(testing: Boolean) { _micTesting.value = testing }
    fun setMicMonitorLoopback(enabled: Boolean) { _micMonitorLoopback.value = enabled }
    fun setMicLevel(level: PcmLevel) { _micLevel.value = level }
    fun setMicError(error: String?) { _micError.value = error }
    fun setUpdateState(state: UpdateUiState) { _updateState.value = state }
    fun setLatestRelease(release: AppRelease?) { _latestRelease.value = release }
    fun setAutoApplyOnStart(value: Boolean) { _autoApplyOnStart.value = value }
}
