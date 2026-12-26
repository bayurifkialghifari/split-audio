package com.karuhundeveloper.splitaudio.audio

import android.content.Context
import android.media.AudioManager
import android.media.AudioPlaybackConfiguration
import android.os.Handler
import android.os.Looper
import com.karuhundeveloper.splitaudio.core.RuntimeState

/** Watches active audio playback sessions on Android 8+ (API 26+). */
class PlaybackMonitor(context: Context) {
    private val audioManager = context.getSystemService(AudioManager::class.java)
    private val handler = Handler(Looper.getMainLooper())
    private var registered = false

    private val callback = object : AudioManager.AudioPlaybackCallback() {
        override fun onPlaybackConfigChanged(configs: MutableList<AudioPlaybackConfiguration>) {
            RuntimeState.setActivePlaybackCount(configs.size)
        }
    }

    fun start() {
        if (registered || audioManager == null) return
        audioManager.registerAudioPlaybackCallback(callback, handler)
        registered = true
        runCatching {
            RuntimeState.setActivePlaybackCount(audioManager.activePlaybackConfigurations.size)
        }
    }

    fun stop() {
        if (!registered || audioManager == null) return
        runCatching { audioManager.unregisterAudioPlaybackCallback(callback) }
        registered = false
        RuntimeState.setActivePlaybackCount(0)
    }
}
