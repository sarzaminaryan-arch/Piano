package com.mohamadrezalak.pianolaxpartem.feature.learn

import com.mohamadrezalak.pianolaxpartem.core.practice.CourseSteps
import com.mohamadrezalak.pianomusic.NoteNaming
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * تست محتوای درس‌ها.
 *
 * محتوا در کد Kotlin است و اعتبارسنج جدا ندارد؛ همین تست نقش اعتبارسنج را دارد.
 * هدفش این است که یک درس ناقص (کارت کم، سؤال کم، گزینهٔ درست خارج از محدوده)
 * هرگز به بیلد نرسد — چون خطایش در UI فقط «صفحهٔ عجیب» می‌شود، نه خطای واضح.
 */
class LessonContentTest {

    @Test
    fun `there are exactly five lessons with ids one to five`() {
        assertEquals(5, LessonContent.lessons.size)
        assertEquals(listOf(1, 2, 3, 4, 5), LessonContent.lessons.map { it.id })
    }

    @Test
    fun `each lesson has three or four cards`() {
        LessonContent.lessons.forEach { lesson ->
            assertTrue(
                "درس ${lesson.id} باید ۳ یا ۴ کارت داشته باشد",
                lesson.cards.size in 3..4,
            )
        }
    }

    @Test
    fun `each lesson has five quiz questions with four options`() {
        LessonContent.lessons.forEach { lesson ->
            assertEquals("درس ${lesson.id}", 5, lesson.quiz.size)
            lesson.quiz.forEach { question ->
                assertEquals(4, question.options.size)
                assertTrue(question.correctIndex in 0..3)
            }
        }
    }

    @Test
    fun `each lesson has a practice with at least three notes`() {
        LessonContent.lessons.forEach { lesson ->
            assertTrue(lesson.practice.notes.size >= 3)
            assertTrue(lesson.practice.notes.all { it in 60..71 })
            assertTrue(lesson.practice.hint.isNotBlank())
        }
    }

    @Test
    fun `card bodies stay under forty words`() {
        LessonContent.lessons.flatMap { it.cards }.forEach { card ->
            val words = card.body.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
            assertTrue("کارت «${card.title}» ${words.size} کلمه است", words.size <= 40)
        }
    }

    @Test
    fun `titles and goals are not blank`() {
        LessonContent.lessons.forEach { lesson ->
            assertTrue(lesson.title.isNotBlank())
            assertTrue(lesson.goal.isNotBlank())
            lesson.cards.forEach { assertTrue(it.title.isNotBlank()) }
        }
    }

    @Test
    fun `lesson one mentions that hand position is not detected`() {
        val lesson = LessonContent.lesson(1)!!
        val allText = lesson.cards.joinToString(" ") { it.title + " " + it.body }
        assertTrue(
            "درس اول باید صریح بگوید حالت دست تشخیص داده نمی‌شود",
            allText.contains("تشخیص نمی‌دهد"),
        )
    }

    @Test
    fun `lesson titles come from the shared course steps`() {
        // عنوان در دو جا تکرار نمی‌شود: LessonContent آن را از CourseSteps می‌گیرد.
        LessonContent.lessons.forEach { lesson ->
            assertEquals(CourseSteps.titleOf(lesson.id), lesson.title)
            assertTrue(lesson.title.isNotBlank())
        }
        assertEquals(LessonContent.lessons.size, CourseSteps.titles.size)
    }

    @Test
    fun `lesson ids look up and unknown id returns null`() {
        assertNotNull(LessonContent.lesson(3))
        assertNull(LessonContent.lesson(0))
        assertNull(LessonContent.lesson(6))
    }

    @Test
    fun `card count helper matches cards`() {
        LessonContent.lessons.forEach {
            assertEquals(it.cards.size, LessonContent.cardCount(it.id))
        }
    }

    @Test
    fun `quiz correct answers are unique`() {
        // اگر دو گزینه درست باشد، حتی گزینهٔ «درست» هم می‌تواند رد شود.
        LessonContent.lessons.flatMap { it.quiz }.forEach { question ->
            assertEquals(
                "گزینهٔ تکراری در سؤال «${question.prompt}»",
                question.options.size,
                question.options.distinct().size,
            )
        }
    }

    @Test
    fun `practice notes are all white keys`() {
        // تمرین درس‌ها فقط روی کلیدهای سفید است تا با کیبورد یک‌اکتاوی صفحه بخواند.
        LessonContent.lessons.flatMap { it.practice.notes }.forEach { note ->
            assertTrue("نت $note سیاه است", !NoteNaming.isBlackKey(note))
        }
    }
}
