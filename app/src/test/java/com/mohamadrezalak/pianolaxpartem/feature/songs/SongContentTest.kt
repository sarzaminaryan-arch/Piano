package com.mohamadrezalak.pianolaxpartem.feature.songs

import com.mohamadrezalak.pianolaxpartem.core.practice.PracticeEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * تست محتوای آهنگ‌ها و ستاره‌دهی.
 *
 * نکتهٔ مهم: آستانهٔ ستارهٔ آهنگ‌ها باید با آستانهٔ موتور تمرین **یکی** باشد.
 * دو آستانهٔ جدا یعنی کاربر همان نتیجه را در دو جا با ستارهٔ متفاوت می‌بیند.
 */
class SongContentTest {

    @Test
    fun `three songs with stable ids`() {
        assertEquals(
            listOf("ode_to_joy", "twinkle", "mary_lamb"),
            SongContent.songs.map { it.id },
        )
    }

    @Test
    fun `ids are unique`() {
        assertEquals(
            SongContent.songs.size,
            SongContent.songs.map { it.id }.distinct().size,
        )
    }

    @Test
    fun `song lookup works and unknown id is null`() {
        assertNotNull(SongContent.song("twinkle"))
        assertNull(SongContent.song("unknown"))
    }

    @Test
    fun `every song has a playable melody in the middle octave`() {
        SongContent.songs.forEach { song ->
            assertTrue("${song.id} کوتاه است", song.notes.size >= 10)
            assertTrue("${song.id} خارج از محدوده", song.notes.all { it in 60..71 })
            assertTrue(song.title.isNotBlank())
            assertTrue(song.subtitle.isNotBlank())
        }
    }

    @Test
    fun `star thresholds match the practice engine`() {
        assertEquals(PracticeEngine.STARS_THREE, SongContent.STARS_THREE)
        assertEquals(PracticeEngine.STARS_TWO, SongContent.STARS_TWO)
        for (accuracy in 0..100) {
            assertEquals(
                "دقت $accuracy",
                PracticeEngine.starsFor(accuracy),
                SongContent.starsFor(accuracy),
            )
        }
    }

    @Test
    fun `playing a song perfectly gives three stars`() {
        val song = SongContent.song("mary_lamb")!!
        val engine = PracticeEngine(song.notes).start(0)
        var time = 1_000L
        song.notes.forEach { note ->
            engine.onNote(note, time)
            time += 500
        }
        assertTrue(engine.isFinished)
        assertEquals(100, engine.accuracy())
        assertEquals(3, engine.report().stars)
    }

    @Test
    fun `playing every song twice as wrong keeps it unfinished`() {
        val song = SongContent.song("ode_to_joy")!!
        val engine = PracticeEngine(song.notes).start(0)
        song.notes.forEach { engine.onNote(if (it == 60) 62 else 60, 100) }
        assertTrue(!engine.isFinished)
        assertEquals(0, engine.correctHits)
        // سه نت مختلف خطا دارند (۶۰ و ۶۲)، پس فهرست کوتاه است ولی خالی نیست.
        assertTrue(engine.report().topWrongNotes.isNotEmpty())
        assertEquals(2, engine.report().wrongNoteKinds)
    }

    @Test
    fun `stars are zero for zero accuracy and three for perfect`() {
        assertEquals(0, SongContent.starsFor(0))
        assertEquals(1, SongContent.starsFor(1))
        assertEquals(1, SongContent.starsFor(79))
        assertEquals(2, SongContent.starsFor(80))
        assertEquals(2, SongContent.starsFor(94))
        assertEquals(3, SongContent.starsFor(95))
        assertEquals(3, SongContent.starsFor(100))
    }
}
