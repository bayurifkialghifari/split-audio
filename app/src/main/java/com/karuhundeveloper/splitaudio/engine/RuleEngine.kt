package com.karuhundeveloper.splitaudio.engine

/**
 * Categorizes common music/social/call apps and computes honest rule summaries
 * against the device's real capability report.
 */
object RuleEngine {

    private val musicPackages = setOf(
        "com.spotify.music",
        "com.google.android.apps.youtube.music",
        "com.apple.android.music",
        "com.soundcloud.android",
        "com.amazon.mp3",
        "com.deezer.android.app",
        "com.tencent.ibg.joox",
        "com.maxmpz.audioplayer",
        "org.videolan.vlc",
        "com.aspiro.tidal",
        "com.miui.player",
        "com.sec.android.app.music",
        "com.resso.app",
        "com.netease.cloudmusic",
        "in.krosbits.musicolet",
        "com.foobar2000.foobar2000",
    )

    private val socialPackages = setOf(
        "com.facebook.katana",
        "com.facebook.lite",
        "com.instagram.android",
        "com.instagram.barcelona",
        "com.zhiliaoapp.musically",
        "com.ss.android.ugc.trill",
        "com.twitter.android",
        "com.snapchat.android",
        "com.google.android.youtube",
        "com.google.android.apps.youtube.kids",
        "com.reddit.frontpage",
        "com.pinterest",
        "com.android.chrome",
        "org.mozilla.firefox",
        "com.brave.browser",
    )

    private val callPackages = setOf(
        "com.whatsapp",
        "com.whatsapp.w4b",
        "org.telegram.messenger",
        "com.discord",
        "com.facebook.orca",
        "us.zoom.videomeetings",
        "com.google.android.apps.tachyon",
        "com.google.android.apps.meetings",
    )

    fun categorize(packageName: String, appLabel: String = ""): AppCategory {
        if (packageName in musicPackages) return AppCategory.MUSIC
        if (packageName in socialPackages) return AppCategory.SOCIAL
        if (packageName in callPackages) return AppCategory.CALLS

        val lowerPkg = packageName.lowercase()
        val lowerLabel = appLabel.lowercase()
        if (
            lowerPkg.contains("music") ||
            lowerPkg.contains("spotify") ||
            lowerPkg.contains("audioplayer") ||
            lowerPkg.contains("podcast") ||
            lowerLabel.contains("music") ||
            lowerLabel.contains("musik")
        ) {
            return AppCategory.MUSIC
        }
        return AppCategory.OTHER
    }

    fun summarize(
        rules: Map<String, AppRule>,
        capabilities: CapabilityReport,
    ): RuleSummary {
        var focusLocked = 0
        var btPreferred = 0
        var speakerTarget = 0
        var wiredTarget = 0
        var captureCount = 0

        rules.values.forEach { rule ->
            if (rule.focusAction == FocusAction.BLOCK_FOCUS_STEAL) focusLocked++
            when (rule.outputTarget) {
                OutputTarget.BLUETOOTH -> btPreferred++
                OutputTarget.SPEAKER -> speakerTarget++
                OutputTarget.WIRED_USB -> wiredTarget++
                OutputTarget.SYSTEM -> Unit
            }
            if (rule.captureReroute) captureCount++
        }

        val warnings = buildList {
            if (focusLocked > 0 && !capabilities.canModifyAppOpsFocus) {
                add(RoutingWarning.FOCUS_LOCK_NEEDS_PRIVILEGE)
            }
            if ((speakerTarget > 0 || wiredTarget > 0) && !capabilities.canModifyAudioRouting) {
                add(RoutingWarning.PER_APP_OUTPUT_OS_LIMITED)
            }
            if (captureCount > 0 && !capabilities.canModifyAudioRouting) {
                add(RoutingWarning.CAPTURE_BETA_ACTIVE_LIMIT)
            }
        }

        return RuleSummary(
            focusLockedCount = focusLocked,
            bluetoothPreferredCount = btPreferred,
            speakerTargetCount = speakerTarget,
            wiredTargetCount = wiredTarget,
            captureRerouteCount = captureCount,
            warnings = warnings,
        )
    }

    fun sortForDisplay(
        packages: List<String>,
        categories: Map<String, AppCategory>,
        rules: Map<String, AppRule>,
        labels: Map<String, String>,
    ): List<String> = packages.sortedWith(
        compareByDescending<String> { rules[it]?.hasCustomRule == true }
            .thenBy {
                when (categories[it] ?: AppCategory.OTHER) {
                    AppCategory.MUSIC -> 0
                    AppCategory.SOCIAL -> 1
                    AppCategory.CALLS -> 2
                    AppCategory.OTHER -> 3
                }
            }
            .thenBy { (labels[it] ?: it).lowercase() },
    )
}
