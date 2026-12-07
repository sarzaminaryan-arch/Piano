package com.mohamadrezalak.pianolaxpartem.core.practice

import com.mohamadrezalak.pianomusic.NoteNameStyle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * تست فهرست مشترک درس‌ها.
 *
 * این فهرست تنها منبع عنوان درس است (هم درس‌ها و هم گزارش آهنگ‌ها از آن می‌خوانند).
 * اگر شناسه‌ها پیوسته نباشند، «درس بعدی» در گزارش به درس ناموجود اشاره می‌کند.
 */
class CourseStepsTest {

    @Test
    fun `lesson ids are one to five in order`() {
        assertEquals(listOf(1, 2, 3, 4, 5), CourseSteps.titles.keys.toList())
        assertEquals(5, CourseSteps.highestLessonId)
    }

    @Test
    fun `titles are not blank`() {
        CourseSteps.titles.values.forEach { assertTrue(it.isNotBlank()) }
    }

    @Test
    fun `unknown lesson returns empty title instead of crashing`() {
        assertEquals("", CourseSteps.titleOf(0))
        assertEquals("", CourseSteps.titleOf(99))
    }

    @Test
    fun `note label uses persian letters`() {
        assertEquals("فا", CourseSteps.noteLabel(65, NoteNameStyle.PERSIAN))
        assertEquals("F", CourseSteps.noteLabel(65, NoteNameStyle.ENGLISH))
    }
}
