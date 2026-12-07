package com.mohamadrezalak.pianomidi

import java.util.concurrent.atomic.AtomicLong

/**
 * جلوگیری از «پژواک»: بعضی پیانوها (و رابط‌های MIDI) پیامی را که به آن‌ها می‌فرستیم
 * دوباره روی پورت خروجی برمی‌گردانند. اگر این پیام‌ها به‌عنوان ورودی کاربر ثبت شوند،
 * اپ نت‌هایی را «می‌بیند» که کاربر نزده است — و ارزیابی تمرین کاملاً خراب می‌شود.
 *
 * قاعده: فقط وقتی پیام نادیده گرفته می‌شود که **همان شمارهٔ نت** و **همان نوع پیام**
 * (note-on یا note-off) را کمی قبل خودمان فرستاده باشیم. نت دیگر، یا همان نت با نوع دیگر،
 * هرگز بلعیده نمی‌شود. پنجره کوتاه است تا اگر کاربر واقعاً همان نت را زد، از دست نرود.
 *
 * **ردیابی:** هر بار که پیامی بلعیده می‌شود شمارندهٔ [swallowedCount] بالا می‌رود و
 * جزئیات آخرین مورد در [lastSwallowed] می‌ماند. `PianoConnectionManager` این را دوره‌ای
 * در لاگ می‌نویسد؛ اگر روزی حس شد نتی که کاربر زده «گم» شده، از همان لاگ می‌شود فهمید
 * کدام نت و با چه فاصله‌ای بلعیده شده است.
 */
class InputEchoGuard(
    private val windowMs: Long = DEFAULT_WINDOW_MS,
    private val clock: () -> Long = System::currentTimeMillis,
) {
    private data class Sent(val note: Int, val isOn: Boolean, val at: Long)

    /** یک مورد بلعیده‌شده، برای لاگ عیب‌یابی. */
    data class Swallowed(
        val note: Int,
        val isOn: Boolean,
        val ageMs: Long,
        val total: Long,
    )

    private val sent = ArrayDeque<Sent>()
    private val swallowed = AtomicLong()

    @Volatile
    private var last: Swallowed? = null

    /**
     * قبل از فرستادن هر نت به پیانو صدا زده می‌شود. همگام است چون از ترد فرستادن
     * (رشتهٔ UI) و ترد خواندن MIDI هم‌زمان صدا زده می‌شود.
     */
    @Synchronized
    fun remember(note: Int, isOn: Boolean, now: Long = clock()) {
        prune(now)
        sent.addLast(Sent(note, isOn, now))
    }

    /** آیا این پیام ورودی، پژواکِ چیزی است که خودمان فرستادیم؟ */
    @Synchronized
    fun isEcho(note: Int, isOn: Boolean, now: Long = clock()): Boolean {
        prune(now)
        val match = sent.firstOrNull { it.note == note && it.isOn == isOn } ?: return false
        sent.remove(match)
        last = Swallowed(note, isOn, now - match.at, swallowed.incrementAndGet())
        return true
    }

    @Synchronized
    fun clear() {
        sent.clear()
    }

    fun pendingCount(): Int = synchronized(this) { sent.size }

    /** چند پیام تا حالا بلعیده شده است (کل عمر این نمونه). */
    fun swallowedCount(): Long = swallowed.get()

    /** جزئیات آخرین پیام بلعیده‌شده، یا `null` اگر هنوز هیچ‌کدام نبوده. */
    fun lastSwallowed(): Swallowed? = last

    /** خلاصهٔ یک‌خطی برای لاگ؛ `null` اگر چیزی بلعیده نشده. */
    fun describe(): String? = last?.let {
        val kind = if (it.isOn) "note-on" else "note-off"
        "echo guard swallowed ${it.total} so far, last: $kind note ${it.note} (${it.ageMs}ms after send)"
    }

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
