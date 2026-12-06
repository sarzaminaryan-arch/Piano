package com.mohamadrezalak.pianomusic

/** منبعی که یک رویداد نت از آن آمده است. */
enum class NoteSource { PIANO, SCREEN, MIC }

/** یک رویداد نت (زدن یا رها کردن). */
data class NoteEvent(
    val source: NoteSource,
    val note: Int,
    val velocity: Int,
    val isOn: Boolean,
    /**
     * زمان رویداد بر حسب نانوثانیه.
     * از `System.nanoTime()` استفاده می‌شود تا با زمان‌بندی صدا/ریتم جفت شود.
     */
    val timestampNs: Long,
) {
    /** زمان رویداد بر حسب میلی‌ثانیه (برای نمایش؛ از مبدأ دلخواه). */
    val timestampMs: Long get() = timestampNs / 1_000_000
}

/** رویدادهای کنترلی که نوازنده تولید می‌کند ولی «نت» نیستند. */
sealed interface ControlEvent {
    val timestampNs: Long

    /** پدال نگه‌دارنده (CC64). */
    data class Sustain(
        val on: Boolean,
        override val timestampNs: Long,
    ) : ControlEvent

    /** پیانو خودش همهٔ نت‌ها را رها کرد (CC120/CC123) یا کابل کشیده شد. */
    data class AllNotesOff(
        override val timestampNs: Long,
    ) : ControlEvent
}
