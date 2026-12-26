package com.karuhundeveloper.splitaudio.audio

import android.content.Context
import android.media.AudioDeviceCallback
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import com.karuhundeveloper.splitaudio.core.LogCategory
import com.karuhundeveloper.splitaudio.core.RuntimeState
import com.karuhundeveloper.splitaudio.core.SessionLog
import com.karuhundeveloper.splitaudio.engine.AudioDeviceClassifier
import com.karuhundeveloper.splitaudio.engine.AudioDeviceSnapshot
import com.karuhundeveloper.splitaudio.engine.InputTarget

/**
 * Watches real output and input audio devices via AudioDeviceCallback and handles
 * communication/SCO mic selection safely across Android 8 through 16.
 */
class AudioDeviceMonitor(private val context: Context) {
    private val audioManager = context.getSystemService(AudioManager::class.java)
    private val mainHandler = Handler(Looper.getMainLooper())
    private var registered = false
    private var initialSnapshotComplete = false

    private val callback = object : AudioDeviceCallback() {
        override fun onAudioDevicesAdded(addedDevices: Array<out AudioDeviceInfo>) {
            val shouldLog = initialSnapshotComplete
            refreshDevices()
            initialSnapshotComplete = true
            if (!shouldLog) return
            val names = addedDevices
                .filter(::isUserFacingDevice)
                .map(::readableName)
                .distinct()
                .joinToString(", ")
            if (names.isNotBlank()) {
                SessionLog.add(LogCategory.DEVICES, "Connected: $names")
            }
        }

        override fun onAudioDevicesRemoved(removedDevices: Array<out AudioDeviceInfo>) {
            refreshDevices()
            val names = removedDevices
                .filter(::isUserFacingDevice)
                .map(::readableName)
                .distinct()
                .joinToString(", ")
            if (names.isNotBlank()) {
                SessionLog.add(LogCategory.DEVICES, "Disconnected: $names")
            }
        }
    }

    fun start() {
        if (registered || audioManager == null) return
        initialSnapshotComplete = false
        audioManager.registerAudioDeviceCallback(callback, mainHandler)
        registered = true
        refreshDevices()
        mainHandler.postDelayed({ initialSnapshotComplete = true }, 400L)
    }

    fun stop() {
        if (!registered || audioManager == null) return
        runCatching { audioManager.unregisterAudioDeviceCallback(callback) }
        registered = false
        initialSnapshotComplete = false
    }

    fun refreshDevices() {
        val manager = audioManager ?: return
        val outputs = manager.getDevices(AudioManager.GET_DEVICES_OUTPUTS)
            .filter(::isUserFacingDevice)
            .map { info -> toSnapshot(info, isOutput = true) }
            .distinctBy { "${it.typeCode}:${it.name}" }
        val inputs = manager.getDevices(AudioManager.GET_DEVICES_INPUTS)
            .filter(::isUserFacingDevice)
            .map { info -> toSnapshot(info, isOutput = false) }
            .distinctBy { "${it.typeCode}:${it.name}" }
        RuntimeState.setDevices(outputs = outputs, inputs = inputs)
    }

    private fun isUserFacingDevice(info: AudioDeviceInfo): Boolean = when (info.type) {
        AudioDeviceInfo.TYPE_UNKNOWN,
        AudioDeviceInfo.TYPE_FM,
        AudioDeviceInfo.TYPE_FM_TUNER,
        AudioDeviceInfo.TYPE_TELEPHONY,
        AudioDeviceInfo.TYPE_REMOTE_SUBMIX,
        AudioDeviceInfo.TYPE_BUILTIN_SPEAKER_SAFE,
        AudioDeviceInfo.TYPE_BUS,
        -> false
        else -> true
    }

    fun findOutputDevice(snapshot: AudioDeviceSnapshot): AudioDeviceInfo? =
        audioManager?.getDevices(AudioManager.GET_DEVICES_OUTPUTS)
            ?.firstOrNull { it.id == snapshot.id }

    fun findInputDevice(snapshot: AudioDeviceSnapshot): AudioDeviceInfo? =
        audioManager?.getDevices(AudioManager.GET_DEVICES_INPUTS)
            ?.firstOrNull { it.id == snapshot.id }

    fun applyCommunicationInput(target: InputTarget): Result<String> {
        val manager = audioManager ?: return Result.failure(IllegalStateException("AudioManager unavailable"))
        return runCatching {
            val inputs = RuntimeState.inputs.value
            val chosen = AudioDeviceClassifier.pickBestInput(inputs, target)

            if (target == InputTarget.AUTO) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    manager.clearCommunicationDevice()
                } else {
                    @Suppress("DEPRECATION")
                    if (manager.isBluetoothScoOn) {
                        manager.stopBluetoothSco()
                        manager.isBluetoothScoOn = false
                    }
                }
                val msg = "Input route reset to system auto"
                SessionLog.add(LogCategory.DEVICES, msg)
                return@runCatching msg
            }

            if (chosen == null) {
                error("Selected mic is not connected")
            }

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val commDevice = manager.availableCommunicationDevices.firstOrNull {
                    AudioDeviceClassifier.matchesInputTarget(
                        toSnapshot(it, isOutput = false),
                        target,
                    ) || it.id == chosen.id
                }
                if (commDevice != null) {
                    val ok = manager.setCommunicationDevice(commDevice)
                    if (!ok) error("System refused communication device ${chosen.name}")
                }
            } else {
                @Suppress("DEPRECATION")
                when (target) {
                    InputTarget.BLUETOOTH_SCO -> {
                        manager.startBluetoothSco()
                        manager.isBluetoothScoOn = true
                    }
                    InputTarget.PHONE_MIC, InputTarget.WIRED_HEADSET -> {
                        if (manager.isBluetoothScoOn) {
                            manager.stopBluetoothSco()
                            manager.isBluetoothScoOn = false
                        }
                    }
                    InputTarget.AUTO -> Unit
                }
            }

            val msg = "Input target set to ${chosen.name}"
            SessionLog.add(LogCategory.DEVICES, msg)
            msg
        }.onFailure { err ->
            SessionLog.add(
                LogCategory.DEVICES,
                "Input route error: ${err.message ?: "unknown"}",
                isError = true,
            )
        }
    }

    private fun toSnapshot(info: AudioDeviceInfo, isOutput: Boolean): AudioDeviceSnapshot =
        AudioDeviceSnapshot(
            id = info.id,
            name = readableName(info),
            isOutput = isOutput,
            typeCode = info.type,
            sinkKind = if (isOutput) AudioDeviceClassifier.classifySink(info.type) else null,
            sourceKind = if (!isOutput) AudioDeviceClassifier.classifySource(info.type) else null,
            sampleRates = info.sampleRates.toList(),
        )

    private fun readableName(info: AudioDeviceInfo): String {
        val product = info.productName?.toString()?.trim().orEmpty()
        val fallback = when (info.type) {
            AudioDeviceInfo.TYPE_BUILTIN_SPEAKER -> "Phone Speaker"
            AudioDeviceInfo.TYPE_BUILTIN_SPEAKER_SAFE -> "Phone Speaker"
            AudioDeviceInfo.TYPE_BUILTIN_EARPIECE -> "Earpiece"
            AudioDeviceInfo.TYPE_BUILTIN_MIC -> "Phone Mic"
            AudioDeviceInfo.TYPE_WIRED_HEADSET -> "Wired Headset"
            AudioDeviceInfo.TYPE_WIRED_HEADPHONES -> "Wired Headphones"
            AudioDeviceInfo.TYPE_USB_HEADSET, AudioDeviceInfo.TYPE_USB_DEVICE -> "USB Audio"
            AudioDeviceInfo.TYPE_BLUETOOTH_A2DP -> "Bluetooth Media"
            AudioDeviceInfo.TYPE_BLUETOOTH_SCO -> "Bluetooth Headset"
            AudioDeviceInfo.TYPE_BLE_HEADSET -> "BLE Headset"
            AudioDeviceInfo.TYPE_BLE_SPEAKER -> "BLE Speaker"
            AudioDeviceInfo.TYPE_HDMI, AudioDeviceInfo.TYPE_HDMI_ARC -> "HDMI Audio"
            AudioDeviceInfo.TYPE_TV_TUNER -> "TV Tuner"
            AudioDeviceInfo.TYPE_DOCK -> "Dock Audio"
            AudioDeviceInfo.TYPE_HEARING_AID -> "Hearing Aid"
            AudioDeviceInfo.TYPE_LINE_ANALOG -> "Line Out"
            AudioDeviceInfo.TYPE_LINE_DIGITAL -> "Digital Audio"
            AudioDeviceInfo.TYPE_IP -> "Network Audio"
            else -> "Audio Device"
        }
        return if (product.isNotBlank() && !product.equals("M2007J20CG", ignoreCase = true) && product.length > 2) {
            product
        } else {
            fallback
        }
    }
}
