package com.mohamadrezalak.pianolaxpartem.core.log

/** هر کرش را قبل از بسته شدن اپ در فایل گزارش می‌نویسد و بعد کار را به هندلر قبلی می‌سپارد. */
object CrashHandler {
    fun install(log: DiagnosticsLog) {
        val previous = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            try {
                log.crash(thread.name, throwable)
            } catch (e: Throwable) {
            }
            previous?.uncaughtException(thread, throwable)
        }
    }
}
