package com.mohamadrezalak.pianomidi

/**
 * جلوگیری از «پژواک»: بعضی پیانوها (و رابط‌های MIDI) پیامی را که به آن‌ها می‌فرستیم
 * دوباره روی پورت خروجی برمی‌گردانند. اگر این پیام‌ها به‌عنوان ورودی کاربر ثبت شوند،
 * اپ نت‌هایی را «می‌بیند» که کاربر نزده است — و ارزیابی تمرین کاملاً خراب می‌شود.
 *
 * قاعده: اگر پیام دقیقاً همان چیزی باشد که خودمان چند میلی‌ثانیه پیش فرستادیم، نادیده گرفته
 * می‌شود. پنجره کوتاه است تا اگر کاربر واقعاً همان نت را زد، از دست نرود.
 */
class InputEchoGuard(
    private val windowMs: Long = DEFAULT_WINDOW_MS,
    private val clock: () -> Long = System::currentTimeMillis,
) {
    private data class Sent(val note: Int, val isOn: Boolean, val at: Long)

    private val sent = ArrayDeque<Sent>()

    /** قبل از فرستادن هر نت به پیانو صدا زده می‌شود. */
    fun remember(note: Int, isOn: Boolean, now: Long = clock()) {
        prune(now)
        sent.addLast(Sent(note, isOn, now))
    }

    /** آیا این پیام ورودی، پژواکِ چیزی است که خودمان فرستادیم؟ */
    fun isEcho(note: Int, isOn: Boolean, now: Long = clock()): Boolean {
        prune(now)
        val match = sent.firstOrNull { it.note == note && it.isOn == isOn }
        if (match != null) {
            sent.remove(match)
            return true
        }
        return false
    }

    fun clear() = sent.clear()

    fun pendingCount(): Int = sent.size

    private fun prune(now: Long) {
        while (sent.isNotEmpty() && now - sent.first().at > windowMs) {
            sent.removeFirst()
        }
    }

    companion object {
        /** ۱۵۰ms: بیشتر از تأخیر رفت‌وبرگشت USB و کمتر از واکنش دوبارهٔ انسان. */
        const val DEFAULT_WINDOW_MS = 150L
    }
}
