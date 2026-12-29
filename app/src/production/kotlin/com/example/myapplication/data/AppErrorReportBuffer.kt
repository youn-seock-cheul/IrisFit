package com.example.myapplication.data

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Thread-safe in-memory ring buffer storing recent non-PII diagnostic errors
 * so users can attach accurate context when reporting an issue.
 */
object AppErrorReportBuffer {
    private const val MAX_ENTRIES = 30
    private val entries = ArrayDeque<String>()
    private val lock = Any()

    private val emailRegex = Regex("[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}")
    private val tokenRegex = Regex("(Bearer\\s+[A-Za-z0-9._-]+|ya29\\.[A-Za-z0-9._-]+|eyJ[A-Za-z0-9._-]+)")

    fun sanitize(raw: String): String {
        return raw
            .replace(emailRegex, "[EMAIL_REDACTED]")
            .replace(tokenRegex, "[TOKEN_REDACTED]")
            .take(500)
    }

    fun record(component: String, message: String, throwable: Throwable? = null) {
        val ts = SimpleDateFormat("HH:mm:ss", Locale.US).format(Date())
        val cause = throwable?.let {
            val topFrames = it.stackTrace.take(3).joinToString(" <- ") { f ->
                "${f.className.substringAfterLast('.')}.${f.methodName}:${f.lineNumber}"
            }
            " | ${it::class.java.simpleName}: ${sanitize(it.message.orEmpty())} [$topFrames]"
        }.orEmpty()

        val line = "[$ts][$component] ${sanitize(message)}$cause"
        synchronized(lock) {
            if (entries.size >= MAX_ENTRIES) {
                entries.removeFirst()
            }
            entries.addLast(line)
        }
    }

    fun dumpRecentLogs(): String {
        synchronized(lock) {
            return if (entries.isEmpty()) "(no recent runtime errors recorded)" else entries.joinToString("\n")
        }
    }
}
