package com.karuhundeveloper.splitaudio.engine

import kotlin.math.log10
import kotlin.math.sqrt

data class PcmLevel(
    val normalized: Float,
    val dbfs: Float,
)

/** Real RMS & dBFS meter for PCM-16 mono microphone buffers. */
object PcmMeter {
    const val MIN_DBFS = -60f

    fun measure(samples: ShortArray, count: Int): PcmLevel {
        if (count <= 0 || samples.isEmpty()) return PcmLevel(normalized = 0f, dbfs = MIN_DBFS)
        val safeCount = minOf(count, samples.size)
        var sumSq = 0.0
        for (i in 0 until safeCount) {
            val normalizedSample = samples[i].toDouble() / Short.MAX_VALUE.toDouble()
            sumSq += normalizedSample * normalizedSample
        }
        val rms = sqrt(sumSq / safeCount.toDouble())
        if (rms <= 1e-6) return PcmLevel(normalized = 0f, dbfs = MIN_DBFS)
        val dbfs = (20.0 * log10(rms)).toFloat().coerceIn(MIN_DBFS, 0f)
        val normalized = ((dbfs - MIN_DBFS) / -MIN_DBFS).coerceIn(0f, 1f)
        return PcmLevel(normalized = normalized, dbfs = dbfs)
    }
}
