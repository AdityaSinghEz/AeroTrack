package com.aerotrack.app.debug.logger

import android.util.Log

interface AppLogger {
    fun log(tag: String, message: String)
    fun logError(tag: String, error: Throwable)
    fun logResponse(endpoint: String, code: Int, body: String, durationMs: Long)
    fun getLogs(): List<LogEntry>
}

data class LogEntry(
    val tag: String,
    val message: String,
    val timestamp: Long = System.currentTimeMillis(),
    val isError: Boolean = false
)

// debug build ONLY
class RealAppLogger: AppLogger {
    private val buffer = ArrayDeque<LogEntry>(100)

    override fun log(tag: String, message: String) {
        Log.d(tag, message)

        buffer.addAndEvict(LogEntry(tag, message))
    }

    override fun logError(tag: String, error: Throwable) {
        Log.e(tag, error.message, error)

        buffer.addAndEvict(LogEntry(tag, error.message ?: "Error", isError = true))
    }

    override fun logResponse(
        endpoint: String,
        code: Int,
        body: String,
        durationMs: Long
    ) {
        val msg = "[$code] ${durationMs}ms -> $endpoint | ${body.take(200)}"
        log("ApiResponse", msg)
    }

    override fun getLogs(): List<LogEntry> = buffer.toList()

    private fun ArrayDeque<LogEntry>.addAndEvict(entry: LogEntry) {
        if (size >= 100) removeFirst()
        add(entry)
    }
}

class NoOpAppLogger : AppLogger {
    override fun log(tag: String, message: String) = Unit
    override fun logError(tag: String, error: Throwable) = Unit
    override fun logResponse(endpoint: String, code: Int, body: String, durationMs: Long) = Unit
    override fun getLogs(): List<LogEntry> = emptyList()
}