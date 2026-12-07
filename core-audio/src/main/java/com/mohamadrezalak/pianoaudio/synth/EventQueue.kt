package com.mohamadrezalak.pianoaudio.synth

/** رویدادی که از ترد UI به حلقهٔ صدا می‌رود. */
internal sealed interface Event {
    data class NoteOn(val note: Int, val velocity: Int) : Event
    data class NoteOff(val note: Int) : Event
    data class Sustain(val on: Boolean) : Event
    data object AllNotesOff : Event
}

/**
 * صف حلقه‌ای بدون قفل برای «یک نویسنده، یک خواننده».
 *
 * چرا بدون قفل: حلقهٔ صدا نباید هیچ‌وقت منتظر ترد UI بماند. با یک نویسنده (ترد UI) و
 * یک خواننده (ترد صدا) این صف با دو اندیس و `volatile` امن است.
 *
 * **سیاست پر شدن (مهم):** رویداد **تازه** دور ریخته می‌شود، نه قدیمی.
 *
 * دلیلش یک باگ واقعی است: اگر اندیس نوشتن روی یک اسلات نخوانده بیفتد، آن رویداد
 * ورودی بی‌صدا از بین می‌رود ولی خواننده هیچ‌وقت فضا پیدا نمی‌کند (چون `tail` جلو
 * نمی‌رود) و صف برای همیشه قفل می‌شود. پس در پر شدن، `tail` دست نمی‌خورد.
 *
 * از دست رفتن یک نت تازه هم طبیعی‌ترین چیز برای synth است: نوازنده دارد سریع‌تر از
 * توان پردازش نت می‌زند. مسدود شدن حلقهٔ صدا خیلی بدتر است.
 */
internal class EventQueue(private val capacity: Int = 256) {

    private val slots = arrayOfNulls<Event>(capacity)

    @Volatile
    private var head = 0L

    @Volatile
    private var tail = 0L

    /** تعداد رویدادهای دور ریخته‌شده (فقط برای لاگ). */
    var dropped: Long = 0L
        private set

    fun offer(event: Event) {
        val next = tail + 1
        if (next - head >= capacity) {
            dropped++
            return
        }
        slots[(tail % capacity).toInt()] = event
        tail = next
    }

    fun poll(): Event? {
        if (head == tail) return null
        val index = (head % capacity).toInt()
        val event = slots[index]
        slots[index] = null
        head += 1
        return event
    }

    fun size(): Int = (tail - head).toInt()
}
