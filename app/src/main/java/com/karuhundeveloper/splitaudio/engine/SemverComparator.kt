package com.karuhundeveloper.splitaudio.engine

/** Compares semantic version tags like "v0.1.0" and "0.2.0-beta.1". */
object SemverComparator {
    fun compare(candidate: String, current: String): Int {
        fun parts(value: String): List<Int> = value
            .trim()
            .removePrefix("v")
            .removePrefix("V")
            .substringBefore('-')
            .substringBefore('+')
            .split('.')
            .map { it.toIntOrNull() ?: 0 }

        val left = parts(candidate)
        val right = parts(current)
        val maxLen = maxOf(left.size, right.size)
        for (i in 0 until maxLen) {
            val a = left.getOrElse(i) { 0 }
            val b = right.getOrElse(i) { 0 }
            if (a != b) return a.compareTo(b)
        }
        return 0
    }

    fun isNewer(candidate: String, current: String): Boolean = compare(candidate, current) > 0
}
