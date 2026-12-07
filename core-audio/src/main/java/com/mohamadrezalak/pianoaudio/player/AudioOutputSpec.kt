package com.mohamadrezalak.pianoaudio.player

/**
 * مشخصات خروجی صدا که **قبل از** ساختن `AudioTrack` تصمیم‌گیری می‌شود.
 *
 * جدا کردنش از کلاس اندرویدی به این دلیل است که منطق «کدام نرخ/چه اندازه‌ای» خالص
 * بماند و روی JVM تست شود؛ در CI نمی‌شود `AudioTrack` ساخت.
 */
data class AudioOutputSpec(
    /** نرخ نمونهٔ واقعی دستگاه — هرگز ۴۴۱۰۰ فرض نمی‌شود. */
    val sampleRate: Int,
    /** اندازهٔ بافر بر حسب نمونه (per channel). */
    val bufferFrames: Int,
    /** آیا حالت کم‌تأخیر درخواست شده (فقط API 26+). */
    val lowLatency: Boolean,
    /** آیا نرخ نمونه از دستگاه گرفته شد یا از مقدار پیش‌فرض آمد. */
    val sampleRateFromDevice: Boolean,
    /** آیا اندازهٔ بافر از burst بومی دستگاه آمد یا از هدف ما. */
    val bufferFromDevice: Boolean = false,
) {
    val bufferMs: Double get() = bufferFrames * 1000.0 / sampleRate
}

/**
 * سیاست انتخاب پارامترهای خروجی — خالص و تست‌پذیر.
 */
object AudioOutputPolicy {

    /**
     * کوچک‌ترین بافر معقول. کمتر از این روی گوشی‌های ضعیف underrun می‌دهد؛
     * بیشتر از این، تأخیر شنیدنی می‌شود.
     */
    const val MIN_BUFFER_FRAMES = 128

    /** سقف بافر: ۴۰ms تأخیر اضافه، برای گوشی‌های کند. */
    const val MAX_BUFFER_MS = 40

    /** هدف: ۲۵ms — تعادل بین تأخیر و اطمینان. */
    const val TARGET_BUFFER_MS = 25

    /**
     * محاسبهٔ اندازهٔ بافر.
     *
     * @param framesPerBurst اندازهٔ burst بومی دستگاه (`AudioTrack.getMinBufferSize` یا
     *   مقدار پیشنهادی `AudioManager`)، یا `0`/منفی اگر در دسترس نیست.
     */
    fun chooseBufferFrames(sampleRate: Int, framesPerBurst: Int): Int {
        val targetFrames = (sampleRate * TARGET_BUFFER_MS / 1000)
        val maxFrames = (sampleRate * MAX_BUFFER_MS / 1000)
        val base = if (framesPerBurst > 0) maxOf(framesPerBurst * 2, targetFrames) else targetFrames
        return base.coerceIn(MIN_BUFFER_FRAMES, maxOf(maxFrames, MIN_BUFFER_FRAMES))
    }

    /**
     * نرخ نمونهٔ نهایی.
     *
     * اگر دستگاه مقدار نامعتبر بدهد (صفر، منفی، یا خارج از بازهٔ معقول) به ۴۴۱۰۰
     * برمی‌گردیم و این را در [AudioOutputSpec.sampleRateFromDevice] علامت می‌زنیم تا
     * در لاگ دیده شود.
     */
    fun resolve(
        deviceRate: Int,
        framesPerBurst: Int,
        sdkInt: Int,
        fallback: Int = 44_100,
    ): AudioOutputSpec {
        val valid = deviceRate in 8_000..192_000
        val rate = if (valid) deviceRate else fallback
        return AudioOutputSpec(
            sampleRate = rate,
            bufferFrames = chooseBufferFrames(rate, framesPerBurst),
            lowLatency = supportsLowLatency(sdkInt),
            sampleRateFromDevice = valid,
            bufferFromDevice = framesPerBurst > 0,
        )
    }

    /** آیا در این نسخهٔ اندروید می‌توان حالت کم‌تأخیر خواست؟ (`PERFORMANCE_MODE_LOW_LATENCY` از ۲۶) */
    fun supportsLowLatency(sdkInt: Int): Boolean = sdkInt >= 26

    /** آیا `getUnderrunCount` در دسترس است؟ (از API 24) */
    fun supportsUnderrunCount(sdkInt: Int): Boolean = sdkInt >= 24
}
