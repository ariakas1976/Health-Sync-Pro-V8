package com.ariakas.intervalssync.storage

import android.content.Context
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class LogStore(context: Context) {

    private val sp = context.getSharedPreferences("intervals_sync_logs", Context.MODE_PRIVATE)
    private val timeFormat = SimpleDateFormat("HH:mm:ss", Locale.getDefault())

    @Synchronized
    fun append(message: String) {
        val stamp = timeFormat.format(Date())
        val line = "[$stamp] $message"
        val current = sp.getString("log_text", "") ?: ""
        val updated = if (current.isEmpty()) line else "$current\n$line"
        val trimmed = if (updated.length > 120_000) updated.takeLast(120_000) else updated
        sp.edit().putString("log_text", trimmed).apply()
    }

    fun read(): String {
        return sp.getString("log_text", "") ?: ""
    }

    fun readAll(): String {
        return read()
    }

    @Synchronized
    fun clear() {
        sp.edit().remove("log_text").apply()
    }
}