package com.mohamadrezalak.pianomidi

/**
 * تصمیم دربارهٔ زمان رویداد که دستگاه در `MidiReceiver.onSend` می‌دهد.
 *
 * **نکتهٔ مهم (باگ رفع‌شده):** این مقدار بر پایهٔ `System.nanoTime()` است، یعنی زمان از
 * **لحظهٔ بوت گوشی** — نه از یک بازهٔ کوچک مطلق. گوشی‌ای که دو روز روشن بوده، مقدار
 * ~`1.73e14` می‌دهد. اگر بازه را «مطلق و کوچک» بگیریم (مثلاً تا ۱ ساعت)، همهٔ زمان‌های
 * سالم دستگاه رد می‌شوند و اپ همیشه به زمان رسیدن برمی‌گردد. پس بازه باید **نسبی به الان**
 * باشد.
 *
 * سیاست:
 *
 * | شرط | تصمیم |
 * |---|---|
 * | `ts == 0` یا منفی | نامعتبر → `System.nanoTime()` |
 * | `ts` در `now - 2s … now + 50ms` | معتبر → همان استفاده می‌شود |
 * | `ts` بیرون این بازه | نامعتبر → `System.nanoTime()` |
 *
 * چرا این بازه:
 * - `now - 2s`: بافرهای MIDI هرگز ۲ ثانیه عقب نیستند؛ عقب‌تر یعنی مبدأ دیگری دارد.
 * - `now + 50ms`: کمی رواداری برای اختلاف ساعت‌ها؛ بیشتر از این یعنی ساعت ناهمگام.
 */
object DeviceTimestamp {

    /** چقدر عقب‌تر از «الان» هنوز معقول است. */
    const val MAX_AGE_NS = 2_000_000_000L // ۲ ثانیه

    /** چقدر جلوتر از «الان» هنوز معقول است. */
    const val MAX_FUTURE_NS = 50_000_000L // ۵۰ میلی‌ثانیه

    /**
     * آیا مقدار دستگاه با توجه به «الان» قابل اعتماد است؟
     *
     * @param deviceValueNs مقدار `timestamp` از `MidiReceiver.onSend`
     * @param nowNs مقدار `System.nanoTime()` همان لحظه
     */
    fun isTrusted(deviceValueNs: Long, nowNs: Long): Boolean {
        if (deviceValueNs <= 0L) return false
        // تفاضل به‌جای جمع، تا با مقدارهای نزدیک Long.MAX سرریز نشود.
        return if (deviceValueNs >= nowNs) {
            deviceValueNs - nowNs <= MAX_FUTURE_NS
        } else {
            nowNs - deviceValueNs <= MAX_AGE_NS
        }
    }

    /** زمان رویداد برای استفاده: یا خود مقدار دستگاه، یا زمان محلی. */
    fun resolve(deviceValueNs: Long, nowNs: Long, nanoTime: () -> Long): Long =
        if (isTrusted(deviceValueNs, nowNs)) deviceValueNs else nanoTime()

    /** خروجی انسانی برای لاگ عیب‌یابی (انگلیسی، مثل بقیهٔ لاگ‌ها). */
    fun describe(deviceValueNs: Long, nowNs: Long): String = when {
        deviceValueNs <= 0L -> "invalid: non-positive ($deviceValueNs)"
        deviceValueNs >= nowNs && deviceValueNs - nowNs > MAX_FUTURE_NS ->
            "invalid: ${(deviceValueNs - nowNs) / 1_000_000}ms in the future"
        deviceValueNs < nowNs && nowNs - deviceValueNs > MAX_AGE_NS ->
            "invalid: ${(nowNs - deviceValueNs) / 1_000_000}ms in the past"
        else -> "valid: ${(deviceValueNs - nowNs) / 1_000_000}ms offset"
    }
}
