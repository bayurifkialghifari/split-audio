package com.karuhundeveloper.splitaudio

import android.app.Application
import com.karuhundeveloper.splitaudio.core.Prefs
import com.karuhundeveloper.splitaudio.core.RuntimeState
import com.karuhundeveloper.splitaudio.util.Notifications

class SplitAudioApp : Application() {
    lateinit var prefs: Prefs
        private set

    override fun onCreate() {
        super.onCreate()
        prefs = Prefs(this)
        Notifications.ensureChannels(this)
        RuntimeState.setSelectedInput(prefs.loadInputTarget())
        RuntimeState.setPreferredOutput(prefs.loadPreferredOutput())
        RuntimeState.setCaptureOutput(prefs.loadCaptureOutput())
        RuntimeState.setAutoApplyOnStart(prefs.loadAutoApplyOnStart())
        RuntimeState.setRules(prefs.loadRules())
    }
}
