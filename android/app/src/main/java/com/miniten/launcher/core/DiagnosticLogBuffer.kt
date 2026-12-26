package com.miniten.launcher.core

import android.content.Context
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class LogSeverity { INFO, WARN, ERROR, NATIVE }

data class DiagnosticLogEntry(
    val timestamp: String,
    val severity: LogSeverity,
    val tag: String,
    val message: String
) {
    fun formatLine(): String = "[$timestamp] [${severity.name}] [$tag] $message"
}

/**
 * Thread-safe diagnostic ring buffer mirrored to logs/launcher_latest.log on Android.
 */
object DiagnosticLogBuffer {
    private const val MAX_ENTRIES = 250
    private val formatter = SimpleDateFormat("HH:mm:ss.SSS", Locale.US)
    private val lock = Any()
    private val entriesList = ArrayDeque<DiagnosticLogEntry>(MAX_ENTRIES)

    private val _entries = MutableStateFlow<List<DiagnosticLogEntry>>(emptyList())
    val entries: StateFlow<List<DiagnosticLogEntry>> = _entries.asStateFlow()

    fun log(severity: LogSeverity, tag: String, message: String, context: Context? = null) {
        val entry = DiagnosticLogEntry(
            timestamp = synchronized(formatter) { formatter.format(Date()) },
            severity = severity,
            tag = tag,
            message = message
        )
        synchronized(lock) {
            if (entriesList.size >= MAX_ENTRIES) entriesList.removeFirst()
            entriesList.addLast(entry)
            _entries.value = entriesList.toList()
        }
        if (context != null) {
            runCatching {
                val logFile = latestLogFile(context)
                logFile.parentFile?.mkdirs()
                logFile.appendText(entry.formatLine() + "\n")
            }
        }
    }

    fun latestLogFile(context: Context): File = File(context.filesDir, "logs/launcher_latest.log")

    fun clear() {
        synchronized(lock) {
            entriesList.clear()
            _entries.value = emptyList()
        }
    }

    fun exportText(): String = _entries.value.joinToString("\n") { it.formatLine() }
}
