package com.mohamadrezalak.pianolog

import android.content.Context
import android.util.Log
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.ArrayBlockingQueue
import java.util.concurrent.ThreadPoolExecutor
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicLong
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/**
 * ثبت رویدادها، خطاها و کرش‌ها در یک فایل داخل حافظهٔ خصوصی اپ.
 *
 * - **غیرمسدودکننده:** نوشتن روی یک ترد اختصاصی انجام می‌شود؛ ترد صداکننده (مثلاً ترد MIDI)
 *   فقط یک آیتم در صف می‌گذارد و برمی‌گردد. اگر صف پر شود، قدیمی‌ترین آیتم دور ریخته می‌شود تا
 *   هرگز چیزی مسدود نشود؛ تعداد دورریخته‌شده‌ها در [stats] دیده می‌شود.
 * - **کرش همگام:** [crash] مستقیم و بدون صف می‌نویسد، چون بعد از آن فرآیند بسته می‌شود.
 * - **محدود و چرخشی:** فایل حداکثر [MAX_FILE_BYTES]، و در برش فقط [KEEP_LINES_AFTER_TRIM] خط آخر می‌ماند.
 * - **rate-limit:** با [debugRateLimited] می‌شود لاگ پرحرف DEBUG را محدود کرد.
 * - متن گزارش‌ها عمداً انگلیسی است تا برای عیب‌یابی راحت‌تر باشد.
 */
class DiagnosticsLog(context: Context) {

    /** شمارنده‌های سلامت برای نمایش در عیب‌یابی. */
    data class Stats(
        val written: Long = 0,
        val dropped: Long = 0,
        val writeFailures: Long = 0,
    )

    private val lock = Any()
    private val dateFormat = SimpleDateFormat("yyyy-MM-dd HH:mm:ss.SSS", Locale.US)
    private val logFile: File
    private val _lines = MutableStateFlow<List<String>>(emptyList())
    private val _stats = MutableStateFlow(Stats())
    private val written = AtomicLong()
    private val dropped = AtomicLong()
    private val writeFailures = AtomicLong()

    /** آخرین خط‌های گزارش (برای نمایش در صفحهٔ عیب‌یابی). */
    val lines: StateFlow<List<String>> = _lines.asStateFlow()
    val stats: StateFlow<Stats> = _stats.asStateFlow()

    /** صف محدود + ترد اختصاصی. daemon است تا در تست/بستن اپ مانع خروج نشود. */
    private val writer: ThreadPoolExecutor = ThreadPoolExecutor(
        1,
        1,
        0L,
        TimeUnit.MILLISECONDS,
        ArrayBlockingQueue(MAX_QUEUE),
        { runnable ->
            Thread(runnable, "diagnostics-log-writer").apply { isDaemon = true }
        },
        ThreadPoolExecutor.DiscardOldestPolicy(),
    )

    private val lastDebugAt = AtomicLong(0L)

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

    /**
     * لاگ DEBUG با محدودیت نرخ. اگر در بازهٔ [DEBUG_MIN_INTERVAL_MS] باشد، نوشته نمی‌شود.
     * برای رویدادهای پرتکرار (هر نت، هر بایت MIDI) از این استفاده کنید، نه از [info].
     */
    fun debugRateLimited(tag: String, message: String) {
        val now = System.currentTimeMillis()
        val previous = lastDebugAt.get()
        if (now - previous < DEBUG_MIN_INTERVAL_MS) return
        if (!lastDebugAt.compareAndSet(previous, now)) return
        append("DEBUG", tag, message)
    }

    /** کرش: همگام و بدون صف نوشته می‌شود، چون فرآیند در حال بسته شدن است. */
    fun crash(threadName: String, throwable: Throwable) {
        writeNow(
            "CRASH",
            "Crash",
            "Uncaught exception in thread \"$threadName\"\n" + Log.getStackTraceString(throwable),
        )
    }

    /** خروجی متنی برای صفحهٔ عیب‌یابی/گزارش. */
    fun tail(maxLines: Int = 300): List<String> = lines.value.takeLast(maxLines)

    private fun append(level: String, tag: String, message: String) {
        if (writer.isShutdown) return
        if (writer.queue.size >= MAX_QUEUE) {
            dropped.incrementAndGet()
            publishStats()
        }
        try {
            writer.execute { writeNow(level, tag, message) }
        } catch (e: Throwable) {
            // صف بسته شده یا حافظه تمام شده؛ لاگ هرگز نباید اپ را بیندازد.
            writeFailures.incrementAndGet()
            publishStats()
        }
    }

    private fun writeNow(level: String, tag: String, message: String) {
        try {
            synchronized(lock) {
                val line = "${dateFormat.format(Date())} [$level] $tag: ${message.trimEnd()}"
                logFile.appendText(line + "\n", Charsets.UTF_8)
                if (logFile.length() > MAX_FILE_BYTES) trimIfNeeded()
                val newLines = line.split('\n')
                _lines.update { old -> (old + newLines).takeLast(MAX_LINES_IN_MEMORY) }
                written.incrementAndGet()
            }
        } catch (e: Throwable) {
            writeFailures.incrementAndGet()
        }
        try {
            when (level) {
                "INFO" -> Log.i(tag, message)
                "DEBUG" -> Log.d(tag, message)
                "WARN" -> Log.w(tag, message)
                else -> Log.e(tag, message)
            }
        } catch (e: Throwable) {
        }
        publishStats()
    }

    private fun publishStats() {
        _stats.value = Stats(
            written = written.get(),
            dropped = dropped.get(),
            writeFailures = writeFailures.get(),
        )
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

    /** فقط برای تست/بستن اپ: صف را خالی می‌کند و ترد نویسنده را می‌بندد. */
    fun flushAndShutdown() {
        try {
            writer.shutdown()
            writer.awaitTermination(2, TimeUnit.SECONDS)
        } catch (e: Throwable) {
        }
    }

    companion object {
        const val MAX_FILE_BYTES = 512 * 1024L
        const val KEEP_LINES_AFTER_TRIM = 1500
        const val MAX_LINES_IN_MEMORY = 400
        const val MAX_QUEUE = 512
        const val DEBUG_MIN_INTERVAL_MS = 100L
    }
}
