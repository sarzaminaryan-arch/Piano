package com.mohamadrezalak.pianomusic

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NoteNamingTest {

    @Test
    fun `middle C is C4 and note 60`() {
        assertEquals("C4", NoteNaming.fullName(60, NoteNameStyle.ENGLISH))
        assertEquals("دو 4", NoteNaming.fullName(60, NoteNameStyle.PERSIAN))
    }

    @Test
    fun `octave numbering wraps at C`() {
        assertEquals("B3", NoteNaming.fullName(59, NoteNameStyle.ENGLISH))
        assertEquals("C4", NoteNaming.fullName(60, NoteNameStyle.ENGLISH))
        assertEquals("A0", NoteNaming.fullName(21, NoteNameStyle.ENGLISH))
        assertEquals("C8", NoteNaming.fullName(108, NoteNameStyle.ENGLISH))
    }

    @Test
    fun `octave shift only relabels, does not change the note`() {
        // اگر دستگاه ۶۰ را C3 بنامد، با shift = -1 همین می‌شود.
        assertEquals("C3", NoteNaming.fullName(60, NoteNameStyle.ENGLISH, octaveShift = -1))
        assertEquals("C5", NoteNaming.fullName(60, NoteNameStyle.ENGLISH, octaveShift = +1))
        // نام نت و کلید سیاه بودن نباید عوض شود.
        assertEquals("C", NoteNaming.letterName(60, NoteNameStyle.ENGLISH))
        assertEquals(3, NoteNaming.octave(60, octaveShift = -1))
    }

    @Test
    fun `black keys are detected`() {
        for (note in intArrayOf(61, 63, 66, 68, 70)) {
            assertTrue("note $note should be black", NoteNaming.isBlackKey(note))
        }
        for (note in intArrayOf(60, 62, 64, 65, 67, 69, 71)) {
            assertFalse("note $note should be white", NoteNaming.isBlackKey(note))
        }
    }

    @Test
    fun `persian names cover all pitch classes`() {
        val expected = listOf(
            "دو", "دو دیز", "ر", "ر دیز", "می", "فا",
            "فا دیز", "سل", "سل دیز", "لا", "لا دیز", "سی",
        )
        for (pc in 0..11) {
            assertEquals(expected[pc], NoteNaming.letterName(60 + pc, NoteNameStyle.PERSIAN))
        }
    }

    @Test
    fun `piano range constants are the standard 88 key range`() {
        assertEquals(21, NoteNaming.PIANO_LOWEST_NOTE)
        assertEquals(108, NoteNaming.PIANO_HIGHEST_NOTE)
        assertEquals("A0", NoteNaming.fullName(NoteNaming.PIANO_LOWEST_NOTE, NoteNameStyle.ENGLISH))
        assertEquals("C8", NoteNaming.fullName(NoteNaming.PIANO_HIGHEST_NOTE, NoteNameStyle.ENGLISH))
    }

    @Test
    fun `negative and very large notes do not crash`() {
        NoteNaming.fullName(-1, NoteNameStyle.ENGLISH)
        NoteNaming.fullName(1000, NoteNameStyle.ENGLISH)
    }
}
