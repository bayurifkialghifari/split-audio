package com.karuhundeveloper.splitaudio.privilege

import com.karuhundeveloper.splitaudio.core.LogCategory
import com.karuhundeveloper.splitaudio.core.RuntimeState
import com.karuhundeveloper.splitaudio.core.SessionLog
import com.karuhundeveloper.splitaudio.engine.AdbCommandBuilder
import com.karuhundeveloper.splitaudio.engine.AppRule
import com.karuhundeveloper.splitaudio.engine.FocusAction
import com.karuhundeveloper.splitaudio.engine.PrivilegeMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import rikka.shizuku.Shizuku
import java.io.InputStream

data class ShellResult(val exitCode: Int, val output: String)

data class FocusApplyResult(
    val applied: Int,
    val failed: Int,
    val message: String,
)

/**
 * Applies and verifies TAKE_AUDIO_FOCUS AppOps rules using Root or Shizuku when available.
 * Falls back cleanly to explicit failure status in Standard mode so UI never fakes success.
 */
object FocusGuardApplier {

    suspend fun runCommand(command: String, mode: PrivilegeMode): ShellResult =
        withContext(Dispatchers.IO) {
            when (mode) {
                PrivilegeMode.ROOT -> runRoot(command)
                PrivilegeMode.SHIZUKU -> runShizuku(command)
                PrivilegeMode.STANDARD -> ShellResult(-1, "No elevated privilege available")
            }
        }

    suspend fun applyRules(
        rules: Map<String, AppRule>,
        mode: PrivilegeMode,
    ): FocusApplyResult {
        if (mode == PrivilegeMode.STANDARD) {
            return FocusApplyResult(
                applied = 0,
                failed = rules.values.count { it.focusAction == FocusAction.BLOCK_FOCUS_STEAL },
                message = "Standard mode: use Shizuku or ADB command",
            )
        }

        val locked = rules.values
            .filter { it.focusAction == FocusAction.BLOCK_FOCUS_STEAL && AdbCommandBuilder.isSafePackage(it.packageName) }
            .sortedBy { it.packageName }

        if (locked.isEmpty()) {
            return FocusApplyResult(0, 0, "No focus-locked apps configured")
        }

        var applied = 0
        var failed = 0
        val verifiedMap = RuntimeState.focusVerifiedState.value.toMutableMap()

        for (rule in locked) {
            val setCmd = AdbCommandBuilder.setFocusIgnore(rule.packageName, withAdbPrefix = false)
            val getCmd = AdbCommandBuilder.getFocusOp(rule.packageName, withAdbPrefix = false)
            val setRes = runCommand(setCmd, mode)
            val checkRes = runCommand(getCmd, mode)
            val ok = setRes.exitCode == 0 && AdbCommandBuilder.parseAppOpsIsIgnored(checkRes.output)
            verifiedMap[rule.packageName] = ok
            if (ok) {
                applied++
                SessionLog.add(LogCategory.FOCUS, "Focus locked: ${rule.packageName}")
            } else {
                failed++
                SessionLog.add(
                    LogCategory.FOCUS,
                    "Failed locking ${rule.packageName}: ${setRes.output.ifBlank { checkRes.output }}",
                    isError = true,
                )
            }
        }

        RuntimeState.setFocusVerifiedState(verifiedMap)
        return FocusApplyResult(
            applied = applied,
            failed = failed,
            message = "Applied $applied, failed $failed",
        )
    }

    suspend fun restoreApp(packageName: String, mode: PrivilegeMode): Boolean {
        if (!AdbCommandBuilder.isSafePackage(packageName) || mode == PrivilegeMode.STANDARD) return false
        val cmd = AdbCommandBuilder.setFocusDefault(packageName, withAdbPrefix = false)
        val res = runCommand(cmd, mode)
        val ok = res.exitCode == 0
        if (ok) {
            RuntimeState.updateFocusVerified(packageName, false)
            SessionLog.add(LogCategory.FOCUS, "Focus restored: $packageName")
        }
        return ok
    }

    suspend fun verifyPackage(packageName: String, mode: PrivilegeMode): Boolean? {
        if (!AdbCommandBuilder.isSafePackage(packageName) || mode == PrivilegeMode.STANDARD) return null
        val res = runCommand(AdbCommandBuilder.getFocusOp(packageName, withAdbPrefix = false), mode)
        if (res.exitCode != 0) return null
        val ignored = AdbCommandBuilder.parseAppOpsIsIgnored(res.output)
        RuntimeState.updateFocusVerified(packageName, ignored)
        return ignored
    }

    private fun runRoot(command: String): ShellResult = runCatching {
        val process = ProcessBuilder("su", "-c", command).redirectErrorStream(true).start()
        val output = process.inputStream.use(InputStream::readBytes).toString(Charsets.UTF_8).trim()
        ShellResult(process.waitFor(), output)
    }.getOrElse { ShellResult(-1, it.message ?: "Root exec failed") }

    private fun runShizuku(command: String): ShellResult = runCatching {
        // Shizuku.newProcess is marked private in newer API stubs; invoke safely via reflection
        // with graceful fallback if unavailable on the Shizuku server version.
        val method = Shizuku::class.java.getDeclaredMethod(
            "newProcess",
            Array<String>::class.java,
            Array<String>::class.java,
            String::class.java,
        ).apply { isAccessible = true }
        val process = method.invoke(null, arrayOf("sh", "-c", command), null, null) as Process
        val out = process.inputStream.use(InputStream::readBytes).toString(Charsets.UTF_8)
        val err = process.errorStream.use(InputStream::readBytes).toString(Charsets.UTF_8)
        val exit = process.waitFor()
        ShellResult(exit, (out + "\n" + err).trim())
    }.getOrElse { ShellResult(-1, it.message ?: "Shizuku exec failed") }
}
