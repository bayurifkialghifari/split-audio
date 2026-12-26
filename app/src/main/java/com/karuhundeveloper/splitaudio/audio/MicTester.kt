package com.karuhundeveloper.splitaudio.audio

import android.annotation.SuppressLint
import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.AudioTrack
import android.media.MediaRecorder
import com.karuhundeveloper.splitaudio.core.LogCategory
import com.karuhundeveloper.splitaudio.core.RuntimeState
import com.karuhundeveloper.splitaudio.core.SessionLog
import com.karuhundeveloper.splitaudio.engine.AudioDeviceClassifier
import com.karuhundeveloper.splitaudio.engine.InputTarget
import com.karuhundeveloper.splitaudio.engine.OutputTarget
import com.karuhundeveloper.splitaudio.engine.PcmLevel
import com.karuhundeveloper.splitaudio.engine.PcmMeter
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * Real microphone tester using AudioRecord + setPreferredDevice().
 * Feeds genuine RMS/dBFS readings to PcmMeter and supports optional live loopback
 * to a chosen output device.
 */
class MicTester(
    private val context: Context,
    private val deviceMonitor: AudioDeviceMonitor,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var job: Job? = null

    @SuppressLint("MissingPermission")
    fun start(
        inputTarget: InputTarget,
        monitorOutput: Boolean,
        outputTarget: OutputTarget,
    ) {
        stop()
        RuntimeState.setMicError(null)
        deviceMonitor.refreshDevices()

        val chosenInputSnap = AudioDeviceClassifier.pickBestInput(RuntimeState.inputs.value, inputTarget)
        val inputDeviceInfo = chosenInputSnap?.let { deviceMonitor.findInputDevice(it) }

        if (inputTarget != InputTarget.AUTO && inputDeviceInfo == null) {
            val msg = "Requested mic (${inputTarget.name}) is not connected."
            RuntimeState.setMicError(msg)
            SessionLog.add(LogCategory.DEVICES, msg, isError = true)
            return
        }

        val sampleRate = 48000
        val minBuf = AudioRecord.getMinBufferSize(
            sampleRate,
            AudioFormat.CHANNEL_IN_MONO,
            AudioFormat.ENCODING_PCM_16BIT,
        )
        if (minBuf <= 0) {
            val msg = "AudioRecord unavailable on this device."
            RuntimeState.setMicError(msg)
            SessionLog.add(LogCategory.DEVICES, msg, isError = true)
            return
        }

        val bufferSize = maxOf(minBuf * 2, 4096)
        val record = runCatching {
            AudioRecord(
                MediaRecorder.AudioSource.MIC,
                sampleRate,
                AudioFormat.CHANNEL_IN_MONO,
                AudioFormat.ENCODING_PCM_16BIT,
                bufferSize,
            )
        }.getOrElse { err ->
            val msg = err.message ?: "Could not open microphone"
            RuntimeState.setMicError(msg)
            SessionLog.add(LogCategory.DEVICES, "Mic open failed: $msg", isError = true)
            return
        }

        if (record.state != AudioRecord.STATE_INITIALIZED) {
            record.release()
            val msg = "Microphone failed to initialize."
            RuntimeState.setMicError(msg)
            SessionLog.add(LogCategory.DEVICES, msg, isError = true)
            return
        }

        if (inputDeviceInfo != null) {
            record.setPreferredDevice(inputDeviceInfo)
        }

        var track: AudioTrack? = null
        if (monitorOutput) {
            val chosenOutSnap = AudioDeviceClassifier.pickBestOutput(RuntimeState.outputs.value, outputTarget)
            val outDeviceInfo = chosenOutSnap?.let { deviceMonitor.findOutputDevice(it) }
            val outMin = AudioTrack.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT,
            )
            if (outMin > 0) {
                track = AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_MEDIA)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                            .build(),
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setSampleRate(sampleRate)
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build(),
                    )
                    .setBufferSizeInBytes(maxOf(outMin * 2, 4096))
                    .setTransferMode(AudioTrack.MODE_STREAM)
                    .build()
                if (outDeviceInfo != null) {
                    track.setPreferredDevice(outDeviceInfo)
                }
                track.play()
            }
        }

        record.startRecording()
        RuntimeState.setMicTesting(true)
        SessionLog.add(
            LogCategory.DEVICES,
            "Mic test started (${chosenInputSnap?.name ?: "Auto"})",
        )

        job = scope.launch {
            val samples = ShortArray(1024)
            try {
                while (isActive) {
                    val read = record.read(samples, 0, samples.size)
                    if (read > 0) {
                        val level = PcmMeter.measure(samples, read)
                        RuntimeState.setMicLevel(level)
                        track?.write(samples, 0, read)
                    } else if (read < 0) {
                        RuntimeState.setMicError("Audio read error ($read)")
                        break
                    }
                }
            } finally {
                runCatching { record.stop() }
                runCatching { record.release() }
                runCatching { track?.stop() }
                runCatching { track?.release() }
                RuntimeState.setMicTesting(false)
                RuntimeState.setMicLevel(PcmLevel(0f, PcmMeter.MIN_DBFS))
            }
        }
    }

    fun stop() {
        val hadJob = job != null
        job?.cancel()
        job = null
        RuntimeState.setMicTesting(false)
        RuntimeState.setMicLevel(PcmLevel(0f, PcmMeter.MIN_DBFS))
        if (hadJob) {
            SessionLog.add(LogCategory.DEVICES, "Mic test stopped")
        }
    }
}
