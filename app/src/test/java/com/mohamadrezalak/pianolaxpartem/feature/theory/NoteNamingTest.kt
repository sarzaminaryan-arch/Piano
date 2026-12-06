package com.mohamadrezalak.pianolaxpartem.feature.theory

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NoteNamingTest {

    @Test
    fun `middle C is C4 and note 60`() {
        assertEquals("C4", NoteNaming.fullName(60, NoteNameStyle.ENGLISH))
        assertEquals("دو ۴", NoteNaming.fullName(60, NoteNameStyle.PERSIAN))
    }

    @Test
    fun `octave numbering wraps at C`() {
        assertEquals("B3", NoteNaming.fullName(59, NoteNameStyle.ENGLISH))
        assertEquals("C4", NoteNaming.fullName(60, NoteNameStyle.ENGLISH))
        assertEquals("A0", NoteNaming.fullName(21, NoteNameStyle.ENGLISH))
        assertEquals("C8", NoteNaming.fullName(108, NoteNameStyle.ENGLISH))
    }

    @Test
    fun `black keys are detected`() {
        // C#4، D#4، F#4، G#4، A#4 سیاه هستند.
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
    fun `negative and very large notes do not crash`() {
        // ورودی غیرمنتظره نباید باعث استثنا شود.
        NoteNaming.fullName(-1, NoteNameStyle.ENGLISH)
        NoteNaming.fullName(1000, NoteNameStyle.ENGLISH)
    }
}
