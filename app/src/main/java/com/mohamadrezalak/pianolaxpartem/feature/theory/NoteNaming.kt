package com.mohamadrezalak.pianolaxpartem.feature.theory

import com.mohamadrezalak.pianolaxpartem.core.util.toFaDigits

enum class NoteNameStyle { PERSIAN, ENGLISH }

/**
 * نام‌گذاری نت‌ها بر اساس شمارهٔ MIDI.
 * قرارداد: شمارهٔ ۶۰ همان «دوی میانی» است و اکتاو ۴ دارد (C4).
 */
object NoteNaming {
    private val ENGLISH_NAMES = arrayOf("C", "C#", "D", "D#", "E", "F", "F#", "G", "G#", "A", "A#", "B")
    private val PERSIAN_NAMES = arrayOf(
        "دو", "دو دیز", "ر", "ر دیز", "می", "فا", "فا دیز", "سل", "سل دیز", "لا", "لا دیز", "سی"
    )
    private val BLACK_PITCH_CLASSES = setOf(1, 3, 6, 8, 10)

    fun pitchClass(midiNote: Int): Int = ((midiNote % 12) + 12) % 12

    fun octave(midiNote: Int): Int = Math.floorDiv(midiNote, 12) - 1

    /** فقط نام نت، بدون اکتاو. مثلاً «می» یا «E». */
    fun letterName(midiNote: Int, style: NoteNameStyle): String {
        val pc = pitchClass(midiNote)
        return when (style) {
            NoteNameStyle.ENGLISH -> ENGLISH_NAMES[pc]
            NoteNameStyle.PERSIAN -> PERSIAN_NAMES[pc]
        }
    }

    /** نام کامل همراه اکتاو. مثلاً «دو ۴» یا «C4». */
    fun fullName(midiNote: Int, style: NoteNameStyle): String {
        val letter = letterName(midiNote, style)
        val oct = octave(midiNote)
        return when (style) {
            NoteNameStyle.ENGLISH -> "$letter$oct"
            NoteNameStyle.PERSIAN -> "$letter ${oct.toFaDigits()}"
        }
    }

    fun isBlackKey(midiNote: Int): Boolean = pitchClass(midiNote) in BLACK_PITCH_CLASSES
}
