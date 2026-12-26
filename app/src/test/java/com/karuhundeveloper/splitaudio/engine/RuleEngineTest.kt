package com.karuhundeveloper.splitaudio.engine

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RuleEngineTest {

    @Test
    fun categorizesMusicSocialAndCalls() {
        assertEquals(AppCategory.MUSIC, RuleEngine.categorize("com.spotify.music", "Spotify"))
        assertEquals(AppCategory.SOCIAL, RuleEngine.categorize("com.facebook.katana", "Facebook"))
        assertEquals(AppCategory.SOCIAL, RuleEngine.categorize("com.ss.android.ugc.trill", "TikTok"))
        assertEquals(AppCategory.CALLS, RuleEngine.categorize("com.whatsapp", "WhatsApp"))
        assertEquals(AppCategory.MUSIC, RuleEngine.categorize("id.custom.player", "Pemutar Musik"))
        assertEquals(AppCategory.OTHER, RuleEngine.categorize("com.example.notes", "Notes"))
    }

    @Test
    fun summarizesWarningsHonestlyBasedOnCapabilities() {
        val rules = mapOf(
            "com.facebook.katana" to AppRule(
                packageName = "com.facebook.katana",
                focusAction = FocusAction.BLOCK_FOCUS_STEAL,
                outputTarget = OutputTarget.SPEAKER,
                captureReroute = true,
            ),
            "com.spotify.music" to AppRule(
                packageName = "com.spotify.music",
                outputTarget = OutputTarget.BLUETOOTH,
            ),
        )

        val restricted = RuleEngine.summarize(rules, CapabilityReport(canModifyAppOpsFocus = false, canModifyAudioRouting = false))
        assertEquals(1, restricted.focusLockedCount)
        assertEquals(1, restricted.bluetoothPreferredCount)
        assertEquals(1, restricted.speakerTargetCount)
        assertEquals(1, restricted.captureRerouteCount)
        assertTrue(RoutingWarning.FOCUS_LOCK_NEEDS_PRIVILEGE in restricted.warnings)
        assertTrue(RoutingWarning.PER_APP_OUTPUT_OS_LIMITED in restricted.warnings)
        assertTrue(RoutingWarning.CAPTURE_BETA_ACTIVE_LIMIT in restricted.warnings)

        val shizuku = RuleEngine.summarize(rules, CapabilityReport(privilegeMode = PrivilegeMode.SHIZUKU, canModifyAppOpsFocus = true, canModifyAudioRouting = false))
        assertFalse(RoutingWarning.FOCUS_LOCK_NEEDS_PRIVILEGE in shizuku.warnings)
        assertTrue(RoutingWarning.PER_APP_OUTPUT_OS_LIMITED in shizuku.warnings)
    }

    @Test
    fun sortsCustomRulesFirstThenCategoryThenLabel() {
        val pkgs = listOf("com.other", "com.social", "com.music", "com.locked")
        val cats = mapOf(
            "com.other" to AppCategory.OTHER,
            "com.social" to AppCategory.SOCIAL,
            "com.music" to AppCategory.MUSIC,
            "com.locked" to AppCategory.OTHER,
        )
        val rules = mapOf("com.locked" to AppRule("com.locked", focusAction = FocusAction.BLOCK_FOCUS_STEAL))
        val labels = mapOf("com.other" to "Zeta", "com.social" to "Instagram", "com.music" to "Spotify", "com.locked" to "Browser")

        assertEquals(listOf("com.locked", "com.music", "com.social", "com.other"), RuleEngine.sortForDisplay(pkgs, cats, rules, labels))
    }
}
