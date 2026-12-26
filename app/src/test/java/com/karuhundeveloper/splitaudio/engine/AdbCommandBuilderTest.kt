package com.karuhundeveloper.splitaudio.engine

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AdbCommandBuilderTest {

    @Test
    fun buildsSingleAndBatchCommands() {
        assertEquals(
            "adb shell appops set com.facebook.katana TAKE_AUDIO_FOCUS ignore",
            AdbCommandBuilder.setFocusIgnore("com.facebook.katana"),
        )
        assertEquals(
            "appops set com.instagram.android TAKE_AUDIO_FOCUS default",
            AdbCommandBuilder.setFocusDefault("com.instagram.android", withAdbPrefix = false),
        )
        assertEquals(
            "adb shell appops get com.facebook.katana TAKE_AUDIO_FOCUS",
            AdbCommandBuilder.getFocusOp("com.facebook.katana"),
        )
        val batch = AdbCommandBuilder.batchApply(listOf("com.b", "com.a", "com.a", "bad;rm -rf /"))
        assertEquals(
            "adb shell appops set com.a TAKE_AUDIO_FOCUS ignore\nadb shell appops set com.b TAKE_AUDIO_FOCUS ignore",
            batch,
        )
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsUnsafePackageNames() {
        AdbCommandBuilder.setFocusIgnore("com.example;reboot")
    }

    @Test
    fun parsesAppOpsIgnoredState() {
        assertTrue(AdbCommandBuilder.parseAppOpsIsIgnored("TAKE_AUDIO_FOCUS: ignore; time=+2s ago"))
        assertTrue(AdbCommandBuilder.parseAppOpsIsIgnored("Uid mode: TAKE_AUDIO_FOCUS=ignore"))
        assertFalse(AdbCommandBuilder.parseAppOpsIsIgnored("TAKE_AUDIO_FOCUS: allow; time=+5m ago"))
        assertFalse(AdbCommandBuilder.parseAppOpsIsIgnored("No operations."))
    }
}
