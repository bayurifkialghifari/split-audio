package com.karuhundeveloper.splitaudio.core

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.concurrent.atomic.AtomicLong

/** Memory-only ring buffer of real app events. Never written to disk. */
object SessionLog {
    private const val MAX_ENTRIES = 500
    private val nextId = AtomicLong(1L)
    private val lock = Any()
    private val buffer = ArrayDeque<LogEntry>(MAX_ENTRIES)

    private val _entries = MutableStateFlow<List<LogEntry>>(emptyList())
    val entries: StateFlow<List<LogEntry>> = _entries.asStateFlow()

    fun add(category: LogCategory, message: String, isError: Boolean = false) {
        synchronized(lock) {
            if (buffer.size >= MAX_ENTRIES) {
                buffer.removeLast()
            }
            buffer.addFirst(
                LogEntry(
                    id = nextId.getAndIncrement(),
                    timestampMs = System.currentTimeMillis(),
                    category = category,
                    message = message,
                    isError = isError,
                ),
            )
            _entries.value = buffer.toList()
        }
    }

    fun clear() {
        synchronized(lock) {
            buffer.clear()
            _entries.value = emptyList()
        }
    }
}
