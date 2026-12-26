package com.karuhundeveloper.splitaudio.engine

/**
 * Maps raw Android AudioDeviceInfo.TYPE_* integers without importing Android classes.
 * Constants match android.media.AudioDeviceInfo from API 26 through API 36.
 */
object AudioDeviceClassifier {
    const val TYPE_BUILTIN_EARPIECE = 1
    const val TYPE_BUILTIN_SPEAKER = 2
    const val TYPE_WIRED_HEADSET = 3
    const val TYPE_WIRED_HEADPHONES = 4
    const val TYPE_BLUETOOTH_SCO = 7
    const val TYPE_BLUETOOTH_A2DP = 8
    const val TYPE_HDMI = 9
    const val TYPE_HDMI_ARC = 10
    const val TYPE_USB_DEVICE = 11
    const val TYPE_USB_ACCESSORY = 12
    const val TYPE_DOCK = 13
    const val TYPE_BUILTIN_MIC = 15
    const val TYPE_TELEPHONY = 18
    const val TYPE_LINE_ANALOG = 5
    const val TYPE_LINE_DIGITAL = 6
    const val TYPE_USB_HEADSET = 22
    const val TYPE_HEARING_AID = 23
    const val TYPE_BUILTIN_SPEAKER_SAFE = 24
    const val TYPE_BLE_HEADSET = 26
    const val TYPE_BLE_SPEAKER = 27
    const val TYPE_BLE_BROADCAST = 30

    fun classifySink(typeCode: Int): AudioSinkKind = when (typeCode) {
        TYPE_BUILTIN_SPEAKER, TYPE_BUILTIN_SPEAKER_SAFE -> AudioSinkKind.SPEAKER
        TYPE_BUILTIN_EARPIECE -> AudioSinkKind.EARPIECE
        TYPE_WIRED_HEADSET, TYPE_WIRED_HEADPHONES, TYPE_LINE_ANALOG, TYPE_LINE_DIGITAL ->
            AudioSinkKind.WIRED_HEADSET
        TYPE_USB_DEVICE, TYPE_USB_ACCESSORY, TYPE_USB_HEADSET -> AudioSinkKind.USB
        TYPE_BLUETOOTH_A2DP -> AudioSinkKind.BLUETOOTH_A2DP
        TYPE_BLUETOOTH_SCO -> AudioSinkKind.BLUETOOTH_SCO
        TYPE_BLE_HEADSET, TYPE_BLE_SPEAKER, TYPE_BLE_BROADCAST -> AudioSinkKind.BLUETOOTH_BLE
        TYPE_HDMI, TYPE_HDMI_ARC -> AudioSinkKind.HDMI
        else -> AudioSinkKind.OTHER
    }

    fun classifySource(typeCode: Int): AudioSourceKind = when (typeCode) {
        TYPE_BUILTIN_MIC -> AudioSourceKind.PHONE_MIC
        TYPE_WIRED_HEADSET -> AudioSourceKind.WIRED_HEADSET_MIC
        TYPE_USB_DEVICE, TYPE_USB_ACCESSORY, TYPE_USB_HEADSET -> AudioSourceKind.USB_MIC
        TYPE_BLUETOOTH_SCO -> AudioSourceKind.BLUETOOTH_SCO_MIC
        TYPE_BLE_HEADSET -> AudioSourceKind.BLUETOOTH_BLE_MIC
        else -> AudioSourceKind.OTHER
    }

    fun isBluetoothSink(kind: AudioSinkKind?): Boolean =
        kind == AudioSinkKind.BLUETOOTH_A2DP ||
            kind == AudioSinkKind.BLUETOOTH_SCO ||
            kind == AudioSinkKind.BLUETOOTH_BLE

    fun isWiredOrUsbSink(kind: AudioSinkKind?): Boolean =
        kind == AudioSinkKind.WIRED_HEADSET || kind == AudioSinkKind.USB

    fun matchesOutputTarget(device: AudioDeviceSnapshot, target: OutputTarget): Boolean {
        if (!device.isOutput) return false
        return when (target) {
            OutputTarget.SYSTEM -> true
            OutputTarget.BLUETOOTH -> isBluetoothSink(device.sinkKind)
            OutputTarget.SPEAKER -> device.sinkKind == AudioSinkKind.SPEAKER
            OutputTarget.WIRED_USB -> isWiredOrUsbSink(device.sinkKind)
        }
    }

    fun matchesInputTarget(device: AudioDeviceSnapshot, target: InputTarget): Boolean {
        if (device.isOutput) return false
        return when (target) {
            InputTarget.AUTO -> true
            InputTarget.PHONE_MIC -> device.sourceKind == AudioSourceKind.PHONE_MIC
            InputTarget.WIRED_HEADSET ->
                device.sourceKind == AudioSourceKind.WIRED_HEADSET_MIC ||
                    device.sourceKind == AudioSourceKind.USB_MIC
            InputTarget.BLUETOOTH_SCO ->
                device.sourceKind == AudioSourceKind.BLUETOOTH_SCO_MIC ||
                    device.sourceKind == AudioSourceKind.BLUETOOTH_BLE_MIC
        }
    }

    fun pickBestOutput(
        outputs: List<AudioDeviceSnapshot>,
        target: OutputTarget,
    ): AudioDeviceSnapshot? {
        if (outputs.isEmpty()) return null
        return when (target) {
            OutputTarget.BLUETOOTH ->
                outputs.firstOrNull { it.sinkKind == AudioSinkKind.BLUETOOTH_A2DP }
                    ?: outputs.firstOrNull { it.sinkKind == AudioSinkKind.BLUETOOTH_BLE }
                    ?: outputs.firstOrNull { it.sinkKind == AudioSinkKind.BLUETOOTH_SCO }
            OutputTarget.SPEAKER ->
                outputs.firstOrNull { it.typeCode == TYPE_BUILTIN_SPEAKER }
                    ?: outputs.firstOrNull { it.sinkKind == AudioSinkKind.SPEAKER }
            OutputTarget.WIRED_USB ->
                outputs.firstOrNull { it.sinkKind == AudioSinkKind.WIRED_HEADSET }
                    ?: outputs.firstOrNull { it.sinkKind == AudioSinkKind.USB }
            OutputTarget.SYSTEM ->
                outputs.firstOrNull { it.sinkKind == AudioSinkKind.BLUETOOTH_A2DP }
                    ?: outputs.firstOrNull { isWiredOrUsbSink(it.sinkKind) }
                    ?: outputs.firstOrNull { it.sinkKind == AudioSinkKind.SPEAKER }
                    ?: outputs.firstOrNull()
        }
    }

    fun pickBestInput(
        inputs: List<AudioDeviceSnapshot>,
        target: InputTarget,
    ): AudioDeviceSnapshot? {
        if (inputs.isEmpty()) return null
        return when (target) {
            InputTarget.PHONE_MIC ->
                inputs.firstOrNull { it.sourceKind == AudioSourceKind.PHONE_MIC }
            InputTarget.WIRED_HEADSET ->
                inputs.firstOrNull { it.sourceKind == AudioSourceKind.WIRED_HEADSET_MIC }
                    ?: inputs.firstOrNull { it.sourceKind == AudioSourceKind.USB_MIC }
            InputTarget.BLUETOOTH_SCO ->
                inputs.firstOrNull { it.sourceKind == AudioSourceKind.BLUETOOTH_SCO_MIC }
                    ?: inputs.firstOrNull { it.sourceKind == AudioSourceKind.BLUETOOTH_BLE_MIC }
            InputTarget.AUTO ->
                inputs.firstOrNull { it.sourceKind == AudioSourceKind.BLUETOOTH_SCO_MIC }
                    ?: inputs.firstOrNull { it.sourceKind == AudioSourceKind.WIRED_HEADSET_MIC }
                    ?: inputs.firstOrNull { it.sourceKind == AudioSourceKind.USB_MIC }
                    ?: inputs.firstOrNull { it.sourceKind == AudioSourceKind.PHONE_MIC }
                    ?: inputs.firstOrNull()
        }
    }
}
