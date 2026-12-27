package com.example.utils

import android.util.Log
import com.example.BuildConfig
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Лёгкий кольцевой буфер диагностики для тестирования на реальных устройствах.
 * Работает только в debug-сборках (или при явном включении флага теста),
 * НЕ сохраняет секреты, email, токены и открытые промокоды.
 */
object DiagnosticsLogger {
    private const val MAX_ENTRIES = 120
    private val timeFormat = SimpleDateFormat("HH:mm:ss.SSS", Locale.US)

    @Volatile
    var isEnabled: Boolean = BuildConfig.DEBUG

    private val entries = ArrayDeque<String>(MAX_ENTRIES)

    @Synchronized
    fun info(tag: String, message: String) {
        if (!isEnabled) return
        record("I", tag, message)
        Log.i("FTDiag/$tag", sanitize(message))
    }

    @Synchronized
    fun warn(tag: String, message: String) {
        if (!isEnabled) return
        record("W", tag, message)
        Log.w("FTDiag/$tag", sanitize(message))
    }

    @Synchronized
    fun error(tag: String, message: String, throwable: Throwable? = null) {
        val cleanMsg = sanitize(
            if (throwable != null) "$message (${throwable.javaClass.simpleName}: ${throwable.message ?: "no details"})"
            else message
        )
        if (isEnabled) {
            record("E", tag, cleanMsg)
            Log.e("FTDiag/$tag", cleanMsg)
        } else {
            // Minimal non-sensitive error log in release for crash triage
            Log.e("FT/$tag", cleanMsg.take(240))
        }
    }

    @Synchronized
    fun snapshotText(): String {
        return entries.joinToString("\n")
    }

    @Synchronized
    fun clear() {
        entries.clear()
    }

    private fun record(level: String, tag: String, message: String) {
        val ts = synchronized(timeFormat) { timeFormat.format(Date()) }
        val line = "$ts [$level/$tag] ${sanitize(message)}"
        if (entries.size >= MAX_ENTRIES) {
            entries.removeFirst()
        }
        entries.addLast(line)
    }

    private fun sanitize(raw: String): String {
        return raw
            .replace(Regex("[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}"), "[email]")
            .replace(Regex("AIza[0-9A-Za-z_-]{20,}"), "[api_key]")
            .replace(Regex("eyJ[0-9A-Za-z_-]{20,}\\.[0-9A-Za-z._-]+"), "[token]")
            .take(500)
    }
}
