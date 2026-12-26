package com.karuhundeveloper.splitaudio.engine

/**
 * Generates validated shell/ADB commands for per-app TAKE_AUDIO_FOCUS control.
 * Rejects any package name outside [a-zA-Z0-9._] so commands cannot inject shell tokens.
 */
object AdbCommandBuilder {
    private val PACKAGE_REGEX = Regex("^[a-zA-Z][a-zA-Z0-9._]{1,254}$")

    fun isSafePackage(packageName: String): Boolean = PACKAGE_REGEX.matches(packageName)

    fun setFocusIgnore(packageName: String, withAdbPrefix: Boolean = true): String {
        require(isSafePackage(packageName)) { "Unsafe package name: $packageName" }
        val cmd = "appops set $packageName TAKE_AUDIO_FOCUS ignore"
        return if (withAdbPrefix) "adb shell $cmd" else cmd
    }

    fun setFocusDefault(packageName: String, withAdbPrefix: Boolean = true): String {
        require(isSafePackage(packageName)) { "Unsafe package name: $packageName" }
        val cmd = "appops set $packageName TAKE_AUDIO_FOCUS default"
        return if (withAdbPrefix) "adb shell $cmd" else cmd
    }

    fun getFocusOp(packageName: String, withAdbPrefix: Boolean = true): String {
        require(isSafePackage(packageName)) { "Unsafe package name: $packageName" }
        val cmd = "appops get $packageName TAKE_AUDIO_FOCUS"
        return if (withAdbPrefix) "adb shell $cmd" else cmd
    }

    fun batchApply(packages: Collection<String>, withAdbPrefix: Boolean = true): String =
        packages
            .filter { isSafePackage(it) }
            .distinct()
            .sorted()
            .joinToString(separator = "\n") { pkg ->
                setFocusIgnore(pkg, withAdbPrefix = withAdbPrefix)
            }

    fun batchRestore(packages: Collection<String>, withAdbPrefix: Boolean = true): String =
        packages
            .filter { isSafePackage(it) }
            .distinct()
            .sorted()
            .joinToString(separator = "\n") { pkg ->
                setFocusDefault(pkg, withAdbPrefix = withAdbPrefix)
            }

    fun parseAppOpsIsIgnored(output: String): Boolean {
        val lower = output.lowercase()
        return lower.contains("take_audio_focus: ignore") ||
            lower.contains("take_audio_focus=ignore")
    }
}
