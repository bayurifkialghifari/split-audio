package com.karuhundeveloper.splitaudio.service

import android.annotation.SuppressLint
import android.app.Activity
import android.app.Notification
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioPlaybackCaptureConfiguration
import android.media.AudioRecord
import android.media.AudioTrack
import android.media.projection.MediaProjection
import android.media.projection.MediaProjectionManager
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.karuhundeveloper.splitaudio.MainActivity
import com.karuhundeveloper.splitaudio.R
import com.karuhundeveloper.splitaudio.core.LogCategory
import com.karuhundeveloper.splitaudio.core.RuntimeState
import com.karuhundeveloper.splitaudio.core.SessionLog
import com.karuhundeveloper.splitaudio.engine.AudioDeviceClassifier
import com.karuhundeveloper.splitaudio.engine.OutputTarget
import com.karuhundeveloper.splitaudio.util.Notifications
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * Opt-in Beta AudioPlaybackCapture reroute service (API 29+).
 * Captures USAGE_MEDIA audio from selected app UIDs and mirrors it to a chosen
 * output device (e.g., Phone Speaker). Honest limit: on non-root Android, apps
 * that disallow capture cannot be captured and the original stream is not muted.
 */
class CaptureRerouteService : Service() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var projection: MediaProjection? = null
    private var pumpJob: Job? = null

    override fun onCreate() {
        super.onCreate()
        Notifications.ensureChannels(this)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            stopSelfCleanly()
            return START_NOT_STICKY
        }

        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
            SessionLog.add(LogCategory.CAPTURE, "AudioPlaybackCapture requires Android 10+", isError = true)
            stopSelf()
            return START_NOT_STICKY
        }

        val resultCode = intent?.getIntExtra(EXTRA_RESULT_CODE, Activity.RESULT_CANCELED)
            ?: Activity.RESULT_CANCELED
        @Suppress("DEPRECATION")
        val data: Intent? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            intent?.getParcelableExtra(EXTRA_RESULT_DATA, Intent::class.java)
        } else {
            intent?.getParcelableExtra(EXTRA_RESULT_DATA)
        }
        val uids = intent?.getIntArrayExtra(EXTRA_TARGET_UIDS) ?: IntArray(0)
        val targetName = intent?.getStringExtra(EXTRA_OUTPUT_TARGET) ?: OutputTarget.SPEAKER.name
        val target = runCatching { OutputTarget.valueOf(targetName) }.getOrDefault(OutputTarget.SPEAKER)

        if (resultCode != Activity.RESULT_OK || data == null) {
            SessionLog.add(LogCategory.CAPTURE, "MediaProjection consent denied", isError = true)
            stopSelf()
            return START_NOT_STICKY
        }

        startForeground(
            Notifications.NOTIFICATION_ID_CAPTURE,
            buildNotification(target),
            ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION,
        )

        val mpManager = getSystemService(MediaProjectionManager::class.java)
        projection = mpManager?.getMediaProjection(resultCode, data)
        val activeProjection = projection
        if (activeProjection == null) {
            SessionLog.add(LogCategory.CAPTURE, "Could not obtain MediaProjection", isError = true)
            stopSelfCleanly()
            return START_NOT_STICKY
        }

        activeProjection.registerCallback(object : MediaProjection.Callback() {
            override fun onStop() {
                stopSelfCleanly()
            }
        }, null)

        startPump(activeProjection, uids, target)
        return START_NOT_STICKY
    }

    @SuppressLint("MissingPermission")
    private fun startPump(mp: MediaProjection, uids: IntArray, target: OutputTarget) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return
        pumpJob?.cancel()
        pumpJob = scope.launch {
            val sampleRate = 48000
            val configBuilder = AudioPlaybackCaptureConfiguration.Builder(mp)
                .addMatchingUsage(AudioAttributes.USAGE_MEDIA)
                .addMatchingUsage(AudioAttributes.USAGE_GAME)

            if (uids.isNotEmpty()) {
                uids.forEach { uid -> configBuilder.addMatchingUid(uid) }
            }

            val format = AudioFormat.Builder()
                .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                .setSampleRate(sampleRate)
                .setChannelMask(AudioFormat.CHANNEL_IN_STEREO)
                .build()

            val minIn = AudioRecord.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_IN_STEREO,
                AudioFormat.ENCODING_PCM_16BIT,
            )
            val minOut = AudioTrack.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_OUT_STEREO,
                AudioFormat.ENCODING_PCM_16BIT,
            )
            if (minIn <= 0 || minOut <= 0) {
                SessionLog.add(LogCategory.CAPTURE, "Invalid PCM buffer size", isError = true)
                stopSelfCleanly()
                return@launch
            }

            val record = runCatching {
                AudioRecord.Builder()
                    .setAudioPlaybackCaptureConfig(configBuilder.build())
                    .setAudioFormat(format)
                    .setBufferSizeInBytes(maxOf(minIn * 2, 8192))
                    .build()
            }.getOrElse { err ->
                SessionLog.add(LogCategory.CAPTURE, "Capture init failed: ${err.message}", isError = true)
                stopSelfCleanly()
                return@launch
            }

            val outFormat = AudioFormat.Builder()
                .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                .setSampleRate(sampleRate)
                .setChannelMask(AudioFormat.CHANNEL_OUT_STEREO)
                .build()

            val track = AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build(),
                )
                .setAudioFormat(outFormat)
                .setBufferSizeInBytes(maxOf(minOut * 2, 8192))
                .setTransferMode(AudioTrack.MODE_STREAM)
                .build()

            val audioManager = getSystemService(AudioManager::class.java)
            val outputDevices = audioManager?.getDevices(AudioManager.GET_DEVICES_OUTPUTS).orEmpty()
            val desiredSnap = AudioDeviceClassifier.pickBestOutput(RuntimeState.outputs.value, target)
            val desiredInfo = desiredSnap?.let { snap -> outputDevices.firstOrNull { it.id == snap.id } }
            if (desiredInfo != null) {
                track.setPreferredDevice(desiredInfo)
            }

            val statusLabel = "${desiredSnap?.name ?: target.name} (${if (uids.isEmpty()) "All eligible" else "${uids.size} apps"})"
            RuntimeState.setCaptureRunning(true, statusLabel)
            SessionLog.add(LogCategory.CAPTURE, "Beta reroute started -> $statusLabel")

            try {
                record.startRecording()
                track.play()
                val buffer = ByteArray(4096)
                while (isActive) {
                    val read = record.read(buffer, 0, buffer.size)
                    if (read > 0) {
                        track.write(buffer, 0, read)
                    } else if (read < 0) {
                        break
                    }
                }
            } finally {
                runCatching { record.stop() }
                runCatching { record.release() }
                runCatching { track.stop() }
                runCatching { track.release() }
                stopSelfCleanly()
            }
        }
    }

    private fun buildNotification(target: OutputTarget): Notification {
        val openIntent = PendingIntent.getActivity(
            this,
            3,
            Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val stopIntent = PendingIntent.getService(
            this,
            4,
            Intent(this, CaptureRerouteService::class.java).setAction(ACTION_STOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        return NotificationCompat.Builder(this, Notifications.CHANNEL_CAPTURE)
            .setSmallIcon(R.drawable.ic_tile)
            .setContentTitle(getString(R.string.capture_notification_title))
            .setContentText(getString(R.string.capture_notification_text, target.name))
            .setOngoing(true)
            .setSilent(true)
            .setContentIntent(openIntent)
            .addAction(0, getString(R.string.action_stop), stopIntent)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()
    }

    private fun stopSelfCleanly() {
        pumpJob?.cancel()
        pumpJob = null
        runCatching { projection?.stop() }
        projection = null
        if (RuntimeState.captureRunning.value) {
            RuntimeState.setCaptureRunning(false, "")
            SessionLog.add(LogCategory.CAPTURE, "Beta reroute stopped")
        }
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    override fun onDestroy() {
        stopSelfCleanly()
        scope.cancel()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        const val ACTION_START = "com.karuhundeveloper.splitaudio.capture.START"
        const val ACTION_STOP = "com.karuhundeveloper.splitaudio.capture.STOP"
        const val EXTRA_RESULT_CODE = "result_code"
        const val EXTRA_RESULT_DATA = "result_data"
        const val EXTRA_TARGET_UIDS = "target_uids"
        const val EXTRA_OUTPUT_TARGET = "output_target"

        fun start(
            context: Context,
            resultCode: Int,
            data: Intent,
            targetUids: IntArray,
            outputTarget: OutputTarget,
        ) {
            val intent = Intent(context, CaptureRerouteService::class.java)
                .setAction(ACTION_START)
                .putExtra(EXTRA_RESULT_CODE, resultCode)
                .putExtra(EXTRA_RESULT_DATA, data)
                .putExtra(EXTRA_TARGET_UIDS, targetUids)
                .putExtra(EXTRA_OUTPUT_TARGET, outputTarget.name)
            ContextCompat.startForegroundService(context, intent)
        }

        fun stop(context: Context) {
            context.startService(Intent(context, CaptureRerouteService::class.java).setAction(ACTION_STOP))
        }
    }
}
