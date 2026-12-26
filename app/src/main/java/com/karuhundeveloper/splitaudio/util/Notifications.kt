package com.karuhundeveloper.splitaudio.util

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import com.karuhundeveloper.splitaudio.R

object Notifications {
    const val CHANNEL_STATUS = "splitaudio_status"
    const val CHANNEL_CAPTURE = "splitaudio_capture"
    const val NOTIFICATION_ID_STATUS = 1001
    const val NOTIFICATION_ID_CAPTURE = 1002

    fun ensureChannels(context: Context) {
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        val statusChannel = NotificationChannel(
            CHANNEL_STATUS,
            context.getString(R.string.notification_channel_status),
            NotificationManager.IMPORTANCE_LOW,
        ).apply {
            description = context.getString(R.string.notification_channel_status_desc)
            setShowBadge(false)
            setSound(null, null)
        }
        val captureChannel = NotificationChannel(
            CHANNEL_CAPTURE,
            context.getString(R.string.notification_channel_capture),
            NotificationManager.IMPORTANCE_LOW,
        ).apply {
            description = context.getString(R.string.notification_channel_capture_desc)
            setShowBadge(false)
            setSound(null, null)
        }
        manager.createNotificationChannel(statusChannel)
        manager.createNotificationChannel(captureChannel)
    }
}
