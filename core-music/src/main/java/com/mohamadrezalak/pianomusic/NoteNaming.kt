package com.mohamadrezalak.pianomusic

/** سبک نمایش نام نت. */
enum class NoteNameStyle { PERSIAN, ENGLISH }

/**
 * نام‌گذاری نت‌ها بر اساس شمارهٔ MIDI.
 * قرارداد: شمارهٔ ۶۰ همان «دوی میانی» است و اکتاو ۴ دارد (C4) — استاندارد MIDI.
 * اگر کاربر عادت دیگری دارد (بعضی سازها ۶۰ را C3 می‌نامند)، از [octaveShift] استفاده می‌شود.
 */
object NoteNaming {
    private val ENGLISH_NAMES = arrayOf("C", "C#", "D", "D#", "E", "F", "F#", "G", "G#", "A", "A#", "B")
    private val PERSIAN_NAMES = arrayOf(
        "دو", "دو دیز", "ر", "ر دیز", "می", "فا", "فا دیز", "سل", "سل دیز", "لا", "لا دیز", "سی"
    )
    private val BLACK_PITCH_CLASSES = setOf(1, 3, 6, 8, 10)

    /** شمارهٔ بالاترین و پایین‌ترین نت پیانوی ۸۸ کلیدی استاندارد. */
    const val PIANO_LOWEST_NOTE = 21
    const val PIANO_HIGHEST_NOTE = 108

    fun pitchClass(midiNote: Int): Int = ((midiNote % 12) + 12) % 12

    /** اکتاو نمایشی. `octaveShift` فقط برچسب را جابه‌جا می‌کند، نه شمارهٔ نت. */
    fun octave(midiNote: Int, octaveShift: Int = 0): Int =
        Math.floorDiv(midiNote, 12) - 1 + octaveShift

    /** فقط نام نت، بدون اکتاو. مثلاً «می» یا «E». */
    fun letterName(midiNote: Int, style: NoteNameStyle): String {
        val pc = pitchClass(midiNote)
        return when (style) {
            NoteNameStyle.ENGLISH -> ENGLISH_NAMES[pc]
            NoteNameStyle.PERSIAN -> PERSIAN_NAMES[pc]
        }
    }

    /** نام کامل همراه اکتاو. مثلاً «دو ۴» یا «C4». ارقام این‌جا لاتین‌اند؛ UI فارسی می‌کند. */
    fun fullName(midiNote: Int, style: NoteNameStyle, octaveShift: Int = 0): String {
        val letter = letterName(midiNote, style)
        val oct = octave(midiNote, octaveShift)
        return when (style) {
            NoteNameStyle.ENGLISH -> "$letter$oct"
            NoteNameStyle.PERSIAN -> "$letter $oct"
        }
    }

    fun isBlackKey(midiNote: Int): Boolean = pitchClass(midiNote) in BLACK_PITCH_CLASSES
}
