package com.karuhundeveloper.splitaudio.service

import android.app.Notification
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.karuhundeveloper.splitaudio.MainActivity
import com.karuhundeveloper.splitaudio.R
import com.karuhundeveloper.splitaudio.audio.AudioDeviceMonitor
import com.karuhundeveloper.splitaudio.audio.PlaybackMonitor
import com.karuhundeveloper.splitaudio.core.LogCategory
import com.karuhundeveloper.splitaudio.core.RuntimeState
import com.karuhundeveloper.splitaudio.core.SessionLog
import com.karuhundeveloper.splitaudio.engine.AudioDeviceClassifier
import com.karuhundeveloper.splitaudio.engine.FocusAction
import com.karuhundeveloper.splitaudio.engine.PrivilegeMode
import com.karuhundeveloper.splitaudio.privilege.FocusGuardApplier
import com.karuhundeveloper.splitaudio.privilege.PrivilegeDetector
import com.karuhundeveloper.splitaudio.util.Notifications
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch

/**
 * Always-on foreground service keeping audio device monitoring, playback watching,
 * and optional Shizuku/Root focus-lock enforcement active in the background.
 */
class SplitAudioService : Service() {
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private lateinit var deviceMonitor: AudioDeviceMonitor
    private lateinit var playbackMonitor: PlaybackMonitor
    private var observerJob: Job? = null

    override fun onCreate() {
        super.onCreate()
        Notifications.ensureChannels(this)
        deviceMonitor = AudioDeviceMonitor(this)
        playbackMonitor = PlaybackMonitor(this)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            stopSelfCleanly()
            return START_NOT_STICKY
        }

        val notification = buildNotification()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(
                Notifications.NOTIFICATION_ID_STATUS,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_CONNECTED_DEVICE or
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK,
            )
        } else {
            startForeground(Notifications.NOTIFICATION_ID_STATUS, notification)
        }

        if (!RuntimeState.running.value) {
            RuntimeState.setRunning(true)
            deviceMonitor.start()
            playbackMonitor.start()
            SessionLog.add(LogCategory.SYSTEM, "Background guard started")
            startObservers()

            serviceScope.launch {
                val report = PrivilegeDetector.detect(applicationContext)
                RuntimeState.setCapabilities(report)
                if (RuntimeState.autoApplyOnStart.value && report.privilegeMode != PrivilegeMode.STANDARD) {
                    FocusGuardApplier.applyRules(RuntimeState.rules.value, report.privilegeMode)
                }
            }
        }

        return START_STICKY
    }

    private fun startObservers() {
        observerJob?.cancel()
        observerJob = serviceScope.launch {
            combine(
                RuntimeState.outputs,
                RuntimeState.rules,
                RuntimeState.selectedInput,
            ) { _, _, _ -> Unit }.collect {
                updateNotification()
            }
        }
    }

    private fun updateNotification() {
        val manager = getSystemService(android.app.NotificationManager::class.java) ?: return
        manager.notify(Notifications.NOTIFICATION_ID_STATUS, buildNotification())
    }

    private fun buildNotification(): Notification {
        val openIntent = PendingIntent.getActivity(
            this,
            1,
            Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val stopIntent = PendingIntent.getService(
            this,
            2,
            Intent(this, SplitAudioService::class.java).setAction(ACTION_STOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val bt = RuntimeState.outputs.value.firstOrNull {
            AudioDeviceClassifier.isBluetoothSink(it.sinkKind)
        }
        val lockedCount = RuntimeState.rules.value.values.count {
            it.focusAction == FocusAction.BLOCK_FOCUS_STEAL
        }
        val outputLabel = bt?.name ?: getString(R.string.output_speaker)
        val content = getString(R.string.notification_status_text, outputLabel, lockedCount)

        return NotificationCompat.Builder(this, Notifications.CHANNEL_STATUS)
            .setSmallIcon(R.drawable.ic_tile)
            .setContentTitle(getString(R.string.notification_status_title))
            .setContentText(content)
            .setOngoing(true)
            .setSilent(true)
            .setContentIntent(openIntent)
            .addAction(0, getString(R.string.action_stop), stopIntent)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()
    }

    private fun stopSelfCleanly() {
        observerJob?.cancel()
        deviceMonitor.stop()
        playbackMonitor.stop()
        RuntimeState.setRunning(false)
        SessionLog.add(LogCategory.SYSTEM, "Background guard stopped")
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    override fun onDestroy() {
        observerJob?.cancel()
        deviceMonitor.stop()
        playbackMonitor.stop()
        RuntimeState.setRunning(false)
        serviceScope.cancel()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        const val ACTION_START = "com.karuhundeveloper.splitaudio.action.START"
        const val ACTION_STOP = "com.karuhundeveloper.splitaudio.action.STOP"

        fun start(context: Context) {
            val intent = Intent(context, SplitAudioService::class.java).setAction(ACTION_START)
            ContextCompat.startForegroundService(context, intent)
        }

        fun stop(context: Context) {
            val intent = Intent(context, SplitAudioService::class.java).setAction(ACTION_STOP)
            context.startService(intent)
        }
    }
}
