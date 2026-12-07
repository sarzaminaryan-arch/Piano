package com.mohamadrezalak.pianomidi

/**
 * تصمیم دربارهٔ زمان رویداد که دستگاه در `MidiReceiver.onSend` می‌دهد.
 *
 * واقعیت: خیلی از دستگاه‌های USB-MIDI این مقدار را صفر می‌دهند، بعضی زمان مبدأ نامشخص و
 * بعضی زمان درست می‌دهند. سیاست ما:
 *
 * | مقدار دستگاه | تصمیم |
 * |---|---|
 * | ۰ | نامعتبر → `System.nanoTime()` |
 * | منفی | نامعتبر → `System.nanoTime()` |
 * | ۱ تا ۳٬۶۰۰٬۰۰۰٬۰۰۰٬۰۰۰ (یعنی تا ۱ ساعت) | معتبر → همان استفاده می‌شود |
 * | بیش از ۱ ساعت | نامعتبر → `System.nanoTime()` |
 *
 * چرا سقف یک ساعت: این API مبدأ را تضمین نمی‌کند؛ اگر عدد در حد زمان epoch باشد
 * （~۱٫۷×۱۰¹⁸ نانوثانیه)، مخلوط شدنش با `System.nanoTime()` زمان‌بندی را نابود می‌کند.
 */
object DeviceTimestamp {

    const val MAX_TRUSTED_NS = 3_600_000_000_000L // ۱ ساعت

    /** آیا مقدار داده‌شده از سوی دستگاه قابل اعتماد است؟ */
    fun isTrusted(deviceValueNs: Long): Boolean = deviceValueNs in 1..MAX_TRUSTED_NS

    /** زمان رویداد برای استفاده: یا خود مقدار دستگاه، یا زمان محلی. */
    fun resolve(deviceValueNs: Long, nanoTime: () -> Long): Long =
        if (isTrusted(deviceValueNs)) deviceValueNs else nanoTime()
}
