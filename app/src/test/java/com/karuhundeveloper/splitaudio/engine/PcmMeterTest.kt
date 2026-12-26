package com.karuhundeveloper.splitaudio.engine

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PcmMeterTest {
    @Test
    fun measuresSilenceAndFullScaleAccurately() {
        val silence = ShortArray(256)
        val silentLevel = PcmMeter.measure(silence, silence.size)
        assertEquals(0f, silentLevel.normalized, 0.001f)
        assertEquals(PcmMeter.MIN_DBFS, silentLevel.dbfs, 0.001f)

        val full = ShortArray(256) { Short.MAX_VALUE }
        val fullLevel = PcmMeter.measure(full, full.size)
        assertEquals(1f, fullLevel.normalized, 0.02f)
        assertEquals(0f, fullLevel.dbfs, 0.2f)

        val mid = ShortArray(256) { if (it % 2 == 0) 4000 else -4000 }
        val midLevel = PcmMeter.measure(mid, mid.size)
        assertTrue(midLevel.dbfs > -25f && midLevel.dbfs < -12f)
        assertTrue(midLevel.normalized in 0.5f..0.85f)
    }
}
