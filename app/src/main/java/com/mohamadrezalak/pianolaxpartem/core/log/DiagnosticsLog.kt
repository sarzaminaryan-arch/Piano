package com.mohamadrezalak.pianolaxpartem.core.log

import android.content.Context
import android.util.Log
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * ثبت رویدادها، خطاها و کرش‌ها در یک فایل داخل حافظهٔ خصوصی اپ.
 * فایل بعد از بسته شدن یا کرش اپ هم می‌ماند. این کلاس روی هر نخی قابل استفاده است.
 * متن گزارش‌ها عمداً انگلیسی است تا برای عیب‌یابی راحت‌تر باشد.
 */
class DiagnosticsLog(context: Context) {

    private val lock = Any()
    private val dateFormat = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US)
    private val logFile: File
    private val _lines = MutableStateFlow<List<String>>(emptyList())

    /** آخرین خط‌های گزارش (برای نمایش در صفحهٔ عیب‌یابی). */
    val lines: StateFlow<List<String>> = _lines.asStateFlow()

    init {
        val dir = File(context.applicationContext.filesDir, "diagnostics")
        dir.mkdirs()
        logFile = File(dir, "app_log.txt")
        synchronized(lock) {
            trimIfNeeded()
            _lines.value = readAllLinesLocked().takeLast(MAX_LINES_IN_MEMORY)
        }
    }

    fun info(tag: String, message: String) = append("INFO", tag, message)

    fun warn(tag: String, message: String) = append("WARN", tag, message)

    fun error(tag: String, message: String, throwable: Throwable? = null) {
        val text = if (throwable != null) {
            message + "\n" + Log.getStackTraceString(throwable)
        } else {
            message
        }
        append("ERROR", tag, text)
    }

    fun crash(threadName: String, throwable: Throwable) {
        append(
            "CRASH",
            "Crash",
            "Uncaught exception in thread \"$threadName\"\n" + Log.getStackTraceString(throwable)
        )
    }

    private fun append(level: String, tag: String, message: String) {
        try {
            synchronized(lock) {
                val line = "${dateFormat.format(Date())} [$level] $tag: ${message.trimEnd()}"
                logFile.appendText(line + "\n", Charsets.UTF_8)
                if (logFile.length() > MAX_FILE_BYTES) trimIfNeeded()
                val newLines = line.split('\n')
                _lines.update { old -> (old + newLines).takeLast(MAX_LINES_IN_MEMORY) }
            }
        } catch (e: Throwable) {
            // ثبت گزارش هرگز نباید خودش باعث خطا شود.
        }
        try {
            when (level) {
                "INFO" -> Log.i(tag, message)
                "WARN" -> Log.w(tag, message)
                else -> Log.e(tag, message)
            }
        } catch (e: Throwable) {
        }
    }

    private fun readAllLinesLocked(): List<String> {
        return try {
            if (logFile.exists()) logFile.readLines(Charsets.UTF_8) else emptyList()
        } catch (e: Throwable) {
            emptyList()
        }
    }

    private fun trimIfNeeded() {
        try {
            if (logFile.exists() && logFile.length() > MAX_FILE_BYTES) {
                val kept = logFile.readLines(Charsets.UTF_8).takeLast(KEEP_LINES_AFTER_TRIM)
                logFile.writeText(kept.joinToString("\n") + "\n", Charsets.UTF_8)
            }
        } catch (e: Throwable) {
        }
    }

    private companion object {
        const val MAX_FILE_BYTES = 256 * 1024L
        const val KEEP_LINES_AFTER_TRIM = 1500
        const val MAX_LINES_IN_MEMORY = 400
    }
}
