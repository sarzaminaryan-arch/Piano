package com.mohamadrezalak.pianomidi

import java.util.concurrent.atomic.AtomicLong

/**
 * جلوگیری از «پژواک»: بعضی پیانوها (و رابط‌های MIDI) پیامی را که به آن‌ها می‌فرستیم
 * دوباره روی پورت خروجی برمی‌گردانند. اگر این پیام‌ها به‌عنوان ورودی کاربر ثبت شوند،
 * اپ نت‌هایی را «می‌بیند» که کاربر نزده است — و ارزیابی تمرین کاملاً خراب می‌شود.
 *
 * ## قاعده برای note-on
 *
 * فقط وقتی بلعیده می‌شود که **همان شمارهٔ نت** را کمی قبل خودمان با note-on فرستاده
 * باشیم. نت دیگر هرگز بلعیده نمی‌شود.
 *
 * ## قاعده برای note-off (مهم — قبلاً باگ بود)
 *
 * note-off ورودی **فقط وقتی** بلعیده می‌شود که note-on **همان نت** را هم از پژواک
 * بلعیده باشیم. دلیلش ساده است: اگر note-on را بلعیدیم یعنی آن نت «نت کاربر» ثبت نشد؛
 * حالا اگر note-off را هم بلعیدیم، مصرف‌کننده اصلاً از وجود آن نت باخبر نمی‌شود و
 * مجموعهٔ نت‌های فعال سالم می‌ماند. اما اگر note-on را بلعیدیم **نه** (یا کاربر آن نت را
 * خودش زد)، بلعیدن note-off یعنی مصرف‌کننده یک نت **ماندگار** می‌بیند که هرگز رها
 * نمی‌شود — بدترین حالت ممکن برای ارزیابی، چون تا پایان درس یک نت قلابی فعال می‌ماند.
 *
 * ## مصالحهٔ شناخته‌شده (مستند)
 *
 * اگر کاربر **همان نتی** را که خودمان فرستادیم، ۱۰۰ms بعد خودش بزند، آن note-on پژواک
 * حساب می‌شود و بلعیده می‌شود (چون از پیام درست تشخیص‌دادنی نیست). ولی note-off او دیگر
 * بلعیده **نمی‌شود**، پس وضعیت نت‌ها سالم می‌ماند. این تنها هزینه‌اش «از دست رفتن یک نت
 * تکراری» است که در [swallowedCount] شمرده و در لاگ ثبت می‌شود.
 *
 * ## ردیابی
 *
 * هر بار که پیامی بلعیده می‌شود شمارندهٔ [swallowedCount] بالا می‌رود و جزئیات آخرین
 * مورد در [lastSwallowed] می‌ماند. `PianoConnectionManager` این را دوره‌ای در لاگ
 * می‌نویسد؛ اگر روزی حس شد نتی که کاربر زده «گم» شده، از همان لاگ می‌شود فهمید کدام نت
 * و با چه فاصله‌ای بلعیده شده است.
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

    /**
     * نت‌هایی که note-on شان بلعیده شد → لحظهٔ بلعیدن.
     *
     * note-off ورودی فقط برای همین نت‌ها **و فقط داخل همان پنجرهٔ ۱۵۰ms** بلعیده
     * می‌شود. پنجره لازم است: اگر نت‌ها را تا ابد باز نگه داریم، کاربری که ۵ ثانیه بعد
     * همان نت را می‌زند، note-on‌اش ثبت می‌شود ولی note-off‌اش بلعیده می‌شد و یک نت
     * ماندگار می‌ساخت — همان باگی که می‌خواستیم رفع کنیم.
     */
    private val swallowedOn = HashMap<Int, Long>()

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

    /**
     * آیا این پیام ورودی را باید به‌عنوان پژواک نادیده گرفت؟
     *
     * - **note-on:** اگر همان نت را کمی قبل با note-on فرستاده باشیم.
     * - **note-off:** فقط اگر note-on همان نت را هم بلعیده باشیم، و فقط داخل همان
     *   پنجرهٔ زمانی (وگرنه نت ماندگار می‌شود — باگ واقعی که رفع شد).
     */
    @Synchronized
    fun isEcho(note: Int, isOn: Boolean, now: Long = clock()): Boolean {
        prune(now)
        if (!isOn) {
            // رها کردن: تنها پژواکِ یک note-on بلعیده‌شده **داخل همان پنجره**.
            val swallowedAt = swallowedOn[note] ?: return false
            if (now - swallowedAt > windowMs) {
                // پنجره گذشته؛ این رها کردن مال کاربر است، نه پژواک.
                swallowedOn.remove(note)
                return false
            }
            swallowedOn.remove(note)
            val pending = sent.indexOfFirst { it.note == note && !it.isOn }
            val age = if (pending >= 0) now - sent[pending].at else 0L
            if (pending >= 0) sent.removeAt(pending)
            last = Swallowed(note, false, age, swallowed.incrementAndGet())
            return true
        }

        val match = sent.firstOrNull { it.note == note && it.isOn } ?: return false
        sent.remove(match)
        swallowedOn[note] = now
        last = Swallowed(note, true, now - match.at, swallowed.incrementAndGet())
        return true
    }

    @Synchronized
    fun clear() {
        sent.clear()
        swallowedOn.clear()
    }

    fun pendingCount(): Int = synchronized(this) { sent.size }

    /** نت‌هایی که note-on شان بلعیده شده و منتظر note-off پژواک‌شده هستند. */
    fun pendingEchoOffs(): Set<Int> = synchronized(this) { swallowedOn.keys.toSet() }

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
