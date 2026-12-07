package com.mohamadrezalak.pianolaxpartem.core.practice

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * تست موتور تمرین — فقط منطق خالص، بدون اندروید.
 *
 * تمرکز روی سه چیزی است که واقعاً می‌توانند خراب شوند:
 * ۱. اشتباه، تمرین را جلو **نبرد** (وگرنه کاربر با زدن کلید اشتباه رد می‌شد).
 * ۲. درنگ برای هر نت فقط **یک بار** ثبت شود.
 * ۳. دقت و ستاره‌ها با آستانه‌های اعلام‌شده بخوانند.
 */
class PracticeEngineTest {

    private val notes = listOf(60, 62, 64)

    @Test
    fun `starts at first note and is not finished`() {
        val engine = PracticeEngine(notes).start(0)
        assertEquals(0, engine.position)
        assertEquals(60, engine.currentNote)
        assertFalse(engine.isFinished)
    }

    @Test
    fun `correct hits advance one step each`() {
        val engine = PracticeEngine(notes).start(0)
        val first = engine.onNote(60, 100)
        assertTrue(first!!.accepted)
        assertEquals(1, engine.position)
        assertEquals(62, engine.currentNote)
        assertFalse(first.isFinished)
    }

    @Test
    fun `wrong note does not advance and is counted`() {
        val engine = PracticeEngine(notes).start(0)
        val result = engine.onNote(61, 100)
        assertFalse(result!!.accepted)
        assertEquals(0, engine.position)
        assertEquals(1, engine.wrongHits)
        assertEquals(0, engine.correctHits)
        assertEquals(mapOf(61 to 1), engine.wrongNotes())
    }

    @Test
    fun `finished engine ignores further notes`() {
        val engine = PracticeEngine(listOf(60)).start(0)
        val last = engine.onNote(60, 10)
        assertTrue(last!!.isFinished)
        assertTrue(engine.isFinished)
        assertNull(engine.onNote(60, 20))
        assertEquals(1, engine.correctHits)
    }

    @Test
    fun `hesitation recorded once per note`() {
        val engine = PracticeEngine(notes, hesitationMillis = 1_000).start(0)
        engine.tick(1_500)
        engine.tick(2_000)
        engine.tick(9_999)
        assertEquals(1, engine.labelCounts()[ErrorLabel.HESITATION])
    }

    @Test
    fun `hesitation resets after a correct hit`() {
        val engine = PracticeEngine(notes, hesitationMillis = 1_000).start(0)
        engine.tick(1_200) // درنگ روی نت اول
        engine.onNote(60, 1_300)
        engine.tick(2_400) // درنگ روی نت دوم
        assertEquals(2, engine.labelCounts()[ErrorLabel.HESITATION])
    }

    @Test
    fun `wrong hit does not reset hesitation timer`() {
        val engine = PracticeEngine(notes, hesitationMillis = 1_000).start(0)
        engine.onNote(61, 900) // اشتباه، ولی زمان صبر پاک نمی‌شود
        engine.tick(1_100)
        assertEquals(1, engine.labelCounts()[ErrorLabel.HESITATION])
    }

    @Test
    fun `accuracy ignores hesitation`() {
        val engine = PracticeEngine(notes, hesitationMillis = 100).start(0)
        engine.onNote(60, 200) // درست، ولی با درنگ
        engine.onNote(61, 300) // غلط
        engine.onNote(62, 400) // درست
        engine.onNote(64, 500) // درست
        // ۳ درست از ۴ ضربه = ۷۵٪ ؛ درنگ در دقت شمرده نمی‌شود.
        assertEquals(75, engine.accuracy())
        assertTrue(engine.labelCounts().containsKey(ErrorLabel.HESITATION))
    }

    @Test
    fun `accuracy is zero before any hit`() {
        val engine = PracticeEngine(notes).start(0)
        assertEquals(0, engine.accuracy())
        assertEquals(0, engine.stars())
    }

    @Test
    fun `stars follow declared thresholds`() {
        assertEquals(3, PracticeEngine.starsFor(100))
        assertEquals(3, PracticeEngine.starsFor(PracticeEngine.STARS_THREE))
        assertEquals(2, PracticeEngine.starsFor(PracticeEngine.STARS_THREE - 1))
        assertEquals(2, PracticeEngine.starsFor(PracticeEngine.STARS_TWO))
        assertEquals(1, PracticeEngine.starsFor(PracticeEngine.STARS_TWO - 1))
        assertEquals(0, PracticeEngine.starsFor(0))
    }

    @Test
    fun `top wrong notes are sorted by count then note`() {
        val engine = PracticeEngine(notes).start(0)
        repeat(3) { engine.onNote(65, 10) }
        repeat(3) { engine.onNote(61, 10) }
        engine.onNote(70, 10)
        val top = engine.topWrongNotes(3)
        assertEquals(listOf(61, 65, 70), top.map { it.note })
        assertEquals(3, top.first().count)
    }

    @Test
    fun `top wrong notes is limited`() {
        val engine = PracticeEngine(notes).start(0)
        listOf(61, 63, 66, 68).forEach { engine.onNote(it, 1) }
        assertEquals(3, engine.topWrongNotes(3).size)
        assertEquals(4, engine.topWrongNotes(10).size)
    }

    @Test
    fun `report carries counts and no wrong notes on perfect run`() {
        val engine = PracticeEngine(notes).start(0)
        engine.onNote(60, 1)
        engine.onNote(62, 2)
        engine.onNote(64, 3)
        val report = engine.report()
        assertEquals(3, report.totalNotes)
        assertEquals(3, report.correctHits)
        assertEquals(0, report.wrongHits)
        assertEquals(100, report.accuracy)
        assertEquals(3, report.stars)
        assertTrue(report.topWrongNotes.isEmpty())
        assertEquals(0, report.hesitationCount)
    }

    @Test(expected = IllegalArgumentException::class)
    fun `empty practice is rejected`() {
        PracticeEngine(emptyList())
    }
}
