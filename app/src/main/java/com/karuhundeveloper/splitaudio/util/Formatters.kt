package com.karuhundeveloper.splitaudio.util

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

object Formatters {
    fun formatBytes(bytes: Long): String {
        if (bytes < 1024L) return "$bytes B"
        val kb = bytes / 1024.0
        if (kb < 1024.0) return String.format(Locale.US, "%.1f KB", kb)
        val mb = kb / 1024.0
        return String.format(Locale.US, "%.1f MB", mb)
    }

    fun formatDbfs(dbfs: Float): String {
        if (dbfs <= -59.5f) return "< -60 dB"
        return "${dbfs.roundToInt()} dB"
    }

    fun formatSampleRates(rates: List<Int>): String {
        if (rates.isEmpty()) return ""
        val maxRate = rates.maxOrNull() ?: return ""
        return if (maxRate >= 1000) {
            val khz = maxRate / 1000.0
            if (maxRate % 1000 == 0) "${maxRate / 1000} kHz"
            else String.format(Locale.US, "%.1f kHz", khz)
        } else {
            "$maxRate Hz"
        }
    }

    fun formatTime(timestampMs: Long): String {
        val formatter = SimpleDateFormat("HH:mm:ss", Locale.getDefault())
        return formatter.format(Date(timestampMs))
    }
}
