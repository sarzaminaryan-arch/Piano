package com.mohamadrezalak.pianolaxpartem.feature.learn

import com.mohamadrezalak.pianomusic.NoteNaming
import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * تست انتخاب نت کوییز.
 *
 * دو خواص مهم:
 * - هیچ‌وقت نت قبلی تکرار نمی‌شود (وگرنه کاربر می‌تواند با زدن همان کلید امتیاز بگیرد).
 * - فقط کلید سفید اکتاو میانی می‌آید.
 */
class NoteQuizPickTest {

    @Test
    fun `white notes are the seven white keys of the octave`() {
        assertEquals(listOf(60, 62, 64, 65, 67, 69, 71), WHITE_NOTES_C_MIDDLE)
        assertTrue(WHITE_NOTES_C_MIDDLE.none { NoteNaming.isBlackKey(it) })
    }

    @Test
    fun `never repeats the previous note`() {
        var previous = -1
        repeat(500) {
            val next = pickRandom(previous, Random(it))
            assertNotEquals(previous, next)
            previous = next
        }
    }

    @Test
    fun `always returns a note inside the studied range`() {
        repeat(200) { seed ->
            val note = pickRandom(-1, Random(seed))
            assertTrue(note in 60..71)
            assertTrue(note in WHITE_NOTES_C_MIDDLE)
        }
    }

    @Test
    fun `all white notes are reachable`() {
        val seen = mutableSetOf<Int>()
        repeat(500) { seen += pickRandom(previous = -1, random = Random(it)) }
        assertEquals(WHITE_NOTES_C_MIDDLE.toSet(), seen)
    }

    @Test
    fun `previous outside the range is handled`() {
        // حالت شروع کوییز: ‎-1 قبلاً انتخاب نشده است.
        val note = pickRandom(-1, Random(7))
        assertTrue(note in WHITE_NOTES_C_MIDDLE)
    }
}
