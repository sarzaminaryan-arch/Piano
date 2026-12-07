package com.mohamadrezalak.pianolaxpartem.core.practice

import com.mohamadrezalak.pianomusic.NoteNameStyle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * تست توصیهٔ قاعده‌محور.
 *
 * چیزی که اینجا سنجیده می‌شود، **ترتیب اولویت** است: یک گزارش می‌تواند هم‌زمان
 * «نت پرخطا» و «درنگ» داشته باشد و باید قاعدهٔ مهم‌تر برنده شود. اگر این ترتیب
 * به‌هم بریزد، اپ به کاربرِ درست‌نواز می‌گوید «درس ۱ را مرور کن» و اعتماد از دست
 * می‌رود.
 */
class PracticeAdviceTest {

    private fun report(
        accuracy: Int,
        wrongHits: Int = 0,
        top: List<NoteError> = emptyList(),
        hesitation: Int = 0,
        kinds: Int = top.size,
    ) = PracticeReport(
        totalNotes = 10,
        correctHits = 10 - wrongHits,
        wrongHits = wrongHits,
        accuracy = accuracy,
        stars = PracticeEngine.starsFor(accuracy),
        topWrongNotes = top,
        hesitationCount = hesitation,
        wrongNoteKinds = kinds,
    )

    @Test
    fun `repeated mistake on one note wins over everything`() {
        val advice = PracticeAdvice.advise(
            report(
                accuracy = 50,
                wrongHits = 5,
                top = listOf(NoteError(65, 3), NoteError(60, 2)),
                hesitation = 4,
            ),
            NoteNameStyle.PERSIAN,
        )
        assertEquals(3, advice.evidenceCount)
        assertTrue(advice.text.contains("۳ بار"))
        // فا در اکتاو ۴ → درس ۲ (نام نت‌ها)
        assertEquals(2, advice.lessonId)
    }

    @Test
    fun `single mistake on one note is not enough for the targeted rule`() {
        val advice = PracticeAdvice.advise(
            report(accuracy = 90, wrongHits = 1, top = listOf(NoteError(64, 1)), kinds = 1),
        )
        // قاعدهٔ ۱ رد می‌شود؛ هیچ قاعدهٔ دیگری با یک خطا برقرار نیست → پیش‌فرض.
        assertTrue("متن باید دقت فارسی داشته باشد: ${advice.text}", advice.text.contains("۹۰"))
    }

    @Test
    fun `several wrong notes suggest breaking the piece`() {
        val advice = PracticeAdvice.advise(
            report(
                accuracy = 70,
                wrongHits = 3,
                // هر نت فقط یک بار: قاعدهٔ «همان یک نت» نباید برنده شود.
                top = listOf(NoteError(60, 1), NoteError(62, 1), NoteError(64, 1)),
                kinds = 3,
            ),
        )
        assertEquals(3, advice.evidenceCount)
        assertEquals(5, advice.lessonId)
    }

    @Test
    fun `hesitation only recommends lesson two`() {
        val advice = PracticeAdvice.advise(
            report(accuracy = 100, wrongHits = 0, hesitation = PracticeAdvice.HESITATION_MIN),
        )
        assertEquals(PracticeAdvice.HESITATION_MIN, advice.evidenceCount)
        assertEquals(2, advice.lessonId)
    }

    @Test
    fun `low accuracy without pattern goes to lesson one`() {
        val advice = PracticeAdvice.advise(
            report(accuracy = PracticeAdvice.ACADEMIC_LOW - 10, wrongHits = 4),
        )
        assertEquals(1, advice.lessonId)
    }

    @Test
    fun `perfect run suggests another piece`() {
        val advice = PracticeAdvice.advise(report(accuracy = 100))
        assertEquals(0, advice.evidenceCount)
        assertEquals(5, advice.lessonId)
    }

    @Test
    fun `notes in higher octave point to staff lesson`() {
        val advice = PracticeAdvice.advise(
            report(accuracy = 80, wrongHits = 2, top = listOf(NoteError(72, 2)), kinds = 1),
        )
        assertEquals(3, advice.lessonId)
    }

    @Test
    fun `notes below middle c point to keyboard lesson`() {
        val advice = PracticeAdvice.advise(
            report(accuracy = 80, wrongHits = 2, top = listOf(NoteError(55, 2)), kinds = 1),
        )
        assertEquals(1, advice.lessonId)
    }

    @Test
    fun `english style changes the note name in the sentence`() {
        val advice = PracticeAdvice.advise(
            report(accuracy = 80, wrongHits = 2, top = listOf(NoteError(65, 2)), kinds = 1),
            NoteNameStyle.ENGLISH,
        )
        assertTrue(advice.text.contains("F"))
    }

    @Test
    fun `advice always has a non blank sentence`() {
        val cases = listOf(
            report(accuracy = 0),
            report(accuracy = 100),
            report(accuracy = 50, wrongHits = 5, top = listOf(NoteError(61, 5)), kinds = 1),
            report(accuracy = 99, hesitation = 1),
        )
        cases.forEach { assertTrue(PracticeAdvice.advise(it).text.isNotBlank()) }
    }
}
