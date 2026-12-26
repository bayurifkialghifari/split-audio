package com.karuhundeveloper.splitaudio.engine

enum class OutputTarget {
    SYSTEM,
    BLUETOOTH,
    SPEAKER,
    WIRED_USB,
}

enum class InputTarget {
    AUTO,
    PHONE_MIC,
    WIRED_HEADSET,
    BLUETOOTH_SCO,
}

enum class AppCategory {
    MUSIC,
    SOCIAL,
    CALLS,
    OTHER,
}

enum class FocusAction {
    ALLOW,
    BLOCK_FOCUS_STEAL,
}

enum class PrivilegeMode {
    STANDARD,
    SHIZUKU,
    ROOT,
}

enum class AudioSinkKind {
    SPEAKER,
    EARPIECE,
    WIRED_HEADSET,
    USB,
    BLUETOOTH_A2DP,
    BLUETOOTH_SCO,
    BLUETOOTH_BLE,
    HDMI,
    OTHER,
}

enum class AudioSourceKind {
    PHONE_MIC,
    WIRED_HEADSET_MIC,
    USB_MIC,
    BLUETOOTH_SCO_MIC,
    BLUETOOTH_BLE_MIC,
    OTHER,
}

data class AudioDeviceSnapshot(
    val id: Int,
    val name: String,
    val isOutput: Boolean,
    val typeCode: Int,
    val sinkKind: AudioSinkKind? = null,
    val sourceKind: AudioSourceKind? = null,
    val sampleRates: List<Int> = emptyList(),
)

data class AppRule(
    val packageName: String,
    val focusAction: FocusAction = FocusAction.ALLOW,
    val outputTarget: OutputTarget = OutputTarget.SYSTEM,
    val captureReroute: Boolean = false,
) {
    val hasCustomRule: Boolean
        get() = focusAction != FocusAction.ALLOW ||
            outputTarget != OutputTarget.SYSTEM ||
            captureReroute
}

data class CapabilityReport(
    val privilegeMode: PrivilegeMode = PrivilegeMode.STANDARD,
    val shizukuInstalled: Boolean = false,
    val shizukuRunning: Boolean = false,
    val shizukuPermissionGranted: Boolean = false,
    val rootAvailable: Boolean = false,
    val canModifyAppOpsFocus: Boolean = false,
    val canModifyAudioRouting: Boolean = false,
    val sdkInt: Int = 0,
    val manufacturer: String = "",
    val model: String = "",
)

data class RuleSummary(
    val focusLockedCount: Int,
    val bluetoothPreferredCount: Int,
    val speakerTargetCount: Int,
    val wiredTargetCount: Int,
    val captureRerouteCount: Int,
    val warnings: List<RoutingWarning>,
)

enum class RoutingWarning {
    FOCUS_LOCK_NEEDS_PRIVILEGE,
    PER_APP_OUTPUT_OS_LIMITED,
    CAPTURE_BETA_ACTIVE_LIMIT,
}
