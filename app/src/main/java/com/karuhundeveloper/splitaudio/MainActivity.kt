package com.karuhundeveloper.splitaudio

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.media.projection.MediaProjectionManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import com.karuhundeveloper.splitaudio.audio.AudioDeviceMonitor
import com.karuhundeveloper.splitaudio.audio.MicTester
import com.karuhundeveloper.splitaudio.core.LogCategory
import com.karuhundeveloper.splitaudio.core.RuntimeState
import com.karuhundeveloper.splitaudio.core.SessionLog
import com.karuhundeveloper.splitaudio.service.CaptureRerouteService
import com.karuhundeveloper.splitaudio.service.SplitAudioService
import com.karuhundeveloper.splitaudio.ui.SplitAudioRoot
import com.karuhundeveloper.splitaudio.ui.theme.SplitAudioTheme
import com.karuhundeveloper.splitaudio.update.Updater
import rikka.shizuku.Shizuku

class MainActivity : ComponentActivity() {
    private lateinit var deviceMonitor: AudioDeviceMonitor
    private lateinit var micTester: MicTester
    private lateinit var updater: Updater

    private var pendingStartServiceAfterPermission = false
    private var pendingMicTestAfterPermission = false
    private var pendingCaptureUids: IntArray = IntArray(0)

    private val startupPermissionsLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions(),
    ) { results ->
        if (results[Manifest.permission.BLUETOOTH_CONNECT] == true) {
            deviceMonitor.refreshDevices()
        }
        if (results[Manifest.permission.RECORD_AUDIO] == false) {
            RuntimeState.setMicError(getString(R.string.mic_permission_denied))
        } else if (results[Manifest.permission.RECORD_AUDIO] == true) {
            RuntimeState.setMicError(null)
        }
        if (pendingStartServiceAfterPermission) {
            pendingStartServiceAfterPermission = false
            SplitAudioService.start(this)
        }
    }

    private val notificationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) {
        if (pendingStartServiceAfterPermission) {
            pendingStartServiceAfterPermission = false
            SplitAudioService.start(this)
        }
    }

    private val micPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted && pendingMicTestAfterPermission) {
            pendingMicTestAfterPermission = false
            startMicTestInternal()
        } else if (!granted) {
            pendingMicTestAfterPermission = false
            RuntimeState.setMicError(getString(R.string.mic_permission_denied))
        }
    }

    private val mediaProjectionLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult(),
    ) { result ->
        val data = result.data
        if (result.resultCode == Activity.RESULT_OK && data != null) {
            CaptureRerouteService.start(
                context = this,
                resultCode = result.resultCode,
                data = data,
                targetUids = pendingCaptureUids,
                outputTarget = RuntimeState.captureOutput.value,
            )
        } else {
            SessionLog.add(LogCategory.CAPTURE, "Capture consent cancelled")
        }
    }

    private val shizukuPermissionListener = Shizuku.OnRequestPermissionResultListener { _, result ->
        val granted = result == PackageManager.PERMISSION_GRANTED
        SessionLog.add(
            LogCategory.SYSTEM,
            if (granted) "Shizuku permission granted" else "Shizuku permission denied",
            isError = !granted,
        )
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val app = application as SplitAudioApp
        deviceMonitor = AudioDeviceMonitor(this)
        micTester = MicTester(this, deviceMonitor)
        updater = Updater(this, app.prefs)

        runCatching { Shizuku.addRequestPermissionResultListener(shizukuPermissionListener) }

        if (intent?.getBooleanExtra(EXTRA_AUTO_START, false) == true) {
            startGuardService()
        }

        val missingStartupPermissions = buildList {
            if (ContextCompat.checkSelfPermission(this@MainActivity, Manifest.permission.RECORD_AUDIO) !=
                PackageManager.PERMISSION_GRANTED
            ) {
                add(Manifest.permission.RECORD_AUDIO)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
                ContextCompat.checkSelfPermission(this@MainActivity, Manifest.permission.BLUETOOTH_CONNECT) !=
                PackageManager.PERMISSION_GRANTED
            ) {
                add(Manifest.permission.BLUETOOTH_CONNECT)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                ContextCompat.checkSelfPermission(this@MainActivity, Manifest.permission.POST_NOTIFICATIONS) !=
                PackageManager.PERMISSION_GRANTED
            ) {
                add(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
        if (missingStartupPermissions.isNotEmpty()) {
            startupPermissionsLauncher.launch(missingStartupPermissions.toTypedArray())
        }

        setContent {
            SplitAudioTheme {
                SplitAudioRoot(
                    prefs = app.prefs,
                    deviceMonitor = deviceMonitor,
                    updater = updater,
                    initialRoute = intent?.getStringExtra(EXTRA_START_ROUTE),
                    onToggleService = {
                        if (RuntimeState.running.value) {
                            SplitAudioService.stop(this)
                        } else {
                            startGuardService()
                        }
                    },
                    onToggleMicTest = {
                        if (RuntimeState.micTesting.value) {
                            micTester.stop()
                        } else {
                            requestAndStartMicTest()
                        }
                    },
                    onRequestCaptureReroute = { targetUids ->
                        if (RuntimeState.captureRunning.value) {
                            CaptureRerouteService.stop(this)
                        } else {
                            requestCaptureReroute(targetUids)
                        }
                    },
                )
            }
        }
    }

    override fun onStart() {
        super.onStart()
        deviceMonitor.start()
    }

    override fun onStop() {
        micTester.stop()
        if (!RuntimeState.running.value) {
            deviceMonitor.stop()
        }
        super.onStop()
    }

    override fun onDestroy() {
        micTester.stop()
        runCatching { Shizuku.removeRequestPermissionResultListener(shizukuPermissionListener) }
        super.onDestroy()
    }

    private fun startGuardService() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            pendingStartServiceAfterPermission = true
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            return
        }
        SplitAudioService.start(this)
    }

    private fun requestAndStartMicTest() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            pendingMicTestAfterPermission = true
            micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
            return
        }
        startMicTestInternal()
    }

    private fun startMicTestInternal() {
        micTester.start(
            inputTarget = RuntimeState.selectedInput.value,
            monitorOutput = RuntimeState.micMonitorLoopback.value,
            outputTarget = RuntimeState.preferredOutput.value,
        )
    }

    private fun requestCaptureReroute(targetUids: IntArray) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return
        pendingCaptureUids = targetUids
        val mpManager = getSystemService(MediaProjectionManager::class.java) ?: return
        mediaProjectionLauncher.launch(mpManager.createScreenCaptureIntent())
    }

    companion object {
        const val EXTRA_AUTO_START = "com.karuhundeveloper.splitaudio.extra.AUTO_START"
        const val EXTRA_START_ROUTE = "com.karuhundeveloper.splitaudio.extra.START_ROUTE"
    }
}
