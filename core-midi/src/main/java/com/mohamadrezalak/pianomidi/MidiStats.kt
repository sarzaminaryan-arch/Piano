package com.mohamadrezalak.pianomidi

/**
 * شمارنده‌های عیب‌یابی MIDI.
 *
 * چرا Active Sensing مهم است: P-145 مرتب `0xFE` می‌فرستد. اگر این عدد بالا برود ولی
 * `messagesReceived` ثابت بماند، یعنی کابل و اتصال سالم است و فقط نتی زده نشده؛
 * برعکسش یعنی اتصال قطع است. این تفکیک، عیب‌یابی «کابل وصل است ولی نت نمی‌آید» را ممکن می‌کند.
 */
data class MidiStats(
    val bytesReceived: Long = 0,
    val messagesReceived: Long = 0,
    val noteOn: Long = 0,
    val noteOff: Long = 0,
    val activeSensing: Long = 0,
    /** تعداد بافرهایی که timestamp دستگاه در آن‌ها صفر/نامعتبر بود. */
    val invalidTimestamps: Long = 0,
    /** زمان آخرین دریافت داده (میلی‌ثانیهٔ epoch). صفر یعنی هنوز چیزی نرسیده. */
    val lastMessageAtMs: Long = 0,
    val portOpen: Boolean = false,
) {
    /** آیا داده می‌رسد ولی هیچ نتی زده نشده؟ (نشانهٔ اتصال سالم و بی‌حرکت بودن نوازنده) */
    val isAliveButSilent: Boolean
        get() = activeSensing > 0 && noteOn == 0L
}
