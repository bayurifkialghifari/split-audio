package com.karuhundeveloper.splitaudio.privilege

import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import com.karuhundeveloper.splitaudio.engine.CapabilityReport
import com.karuhundeveloper.splitaudio.engine.PrivilegeMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import rikka.shizuku.Shizuku
import java.io.File

/**
 * Probes real privilege availability on the device without exaggerating capabilities.
 * Non-root Android 12+ shell does NOT grant MODIFY_AUDIO_ROUTING, so we report false honestly.
 */
object PrivilegeDetector {
    private const val SHIZUKU_PACKAGE = "moe.shizuku.privileged.api"

    suspend fun detect(context: Context): CapabilityReport = withContext(Dispatchers.IO) {
        val shizukuInstalled = isPackageInstalled(context, SHIZUKU_PACKAGE)
        val shizukuRunning = runCatching { Shizuku.pingBinder() }.getOrDefault(false)
        val shizukuGranted = if (shizukuRunning) {
            runCatching {
                Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED
            }.getOrDefault(false)
        } else {
            false
        }

        val rootAvailable = checkRootAccess()
        val privilegeMode = when {
            rootAvailable -> PrivilegeMode.ROOT
            shizukuRunning && shizukuGranted -> PrivilegeMode.SHIZUKU
            else -> PrivilegeMode.STANDARD
        }

        val hasModifyAudioRouting = context.checkSelfPermission("android.permission.MODIFY_AUDIO_ROUTING") ==
            PackageManager.PERMISSION_GRANTED || rootAvailable

        CapabilityReport(
            privilegeMode = privilegeMode,
            shizukuInstalled = shizukuInstalled,
            shizukuRunning = shizukuRunning,
            shizukuPermissionGranted = shizukuGranted,
            rootAvailable = rootAvailable,
            canModifyAppOpsFocus = rootAvailable || (shizukuRunning && shizukuGranted),
            canModifyAudioRouting = hasModifyAudioRouting,
            sdkInt = Build.VERSION.SDK_INT,
            manufacturer = Build.MANUFACTURER.orEmpty(),
            model = Build.MODEL.orEmpty(),
        )
    }

    private fun isPackageInstalled(context: Context, pkg: String): Boolean =
        runCatching {
            context.packageManager.getPackageInfo(pkg, 0)
            true
        }.getOrDefault(false)

    private fun checkRootAccess(): Boolean {
        val commonPaths = listOf(
            "/system/bin/su",
            "/system/xbin/su",
            "/sbin/su",
            "/vendor/bin/su",
        )
        if (commonPaths.none { File(it).exists() }) return false
        return runCatching {
            val proc = ProcessBuilder("su", "-c", "id").redirectErrorStream(true).start()
            val out = proc.inputStream.bufferedReader().readText()
            proc.waitFor() == 0 && out.contains("uid=0")
        }.getOrDefault(false)
    }
}
