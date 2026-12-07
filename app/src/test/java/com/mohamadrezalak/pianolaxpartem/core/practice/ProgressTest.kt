package com.mohamadrezalak.pianolaxpartem.core.practice

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * تست منطق خالص پیشرفت (بدون DataStore و بدون اندروید).
 *
 * اینجا فقط قاعدهٔ باز شدن درس‌ها و ستاره‌ها سنجیده می‌شود؛ نوشتن واقعی در
 * DataStore با تست دستی بررسی می‌شود (Robolectric ممنوع است).
 */
class ProgressTest {

    private val total = 5

    @Test
    fun `first lesson is always unlocked`() {
        val progress = ProgressStore.Progress()
        assertEquals(1, progress.unlockedLessons(total))
        assertTrue(progress.isLessonUnlocked(1, total))
        assertFalse(progress.isLessonUnlocked(2, total))
    }

    @Test
    fun `each completed lesson unlocks the next one only`() {
        val progress = ProgressStore.Progress(completedLessons = setOf(1))
        assertEquals(2, progress.unlockedLessons(total))
        assertTrue(progress.isLessonUnlocked(2, total))
        assertFalse(progress.isLessonUnlocked(3, total))
    }

    @Test
    fun `gap in completed lessons stops unlocking`() {
        // درس ۳ بدون درس ۲ تمام نشده: فقط تا ۲ باز است.
        val progress = ProgressStore.Progress(completedLessons = setOf(1, 3))
        assertEquals(2, progress.unlockedLessons(total))
    }

    @Test
    fun `all lessons completed never exceeds total`() {
        val progress = ProgressStore.Progress(completedLessons = setOf(1, 2, 3, 4, 5))
        assertEquals(total, progress.unlockedLessons(total))
        assertTrue(progress.isLessonUnlocked(5, total))
        assertEquals(total, progress.unlockedLessons(total))
    }

    @Test
    fun `unknown stars default to zero`() {
        val progress = ProgressStore.Progress(bestStars = mapOf("twinkle" to 2))
        assertEquals(2, progress.starsOf("twinkle"))
        assertEquals(0, progress.starsOf("ode_to_joy"))
    }

    @Test
    fun `no lessons means nothing beyond first is unlocked`() {
        val progress = ProgressStore.Progress(completedLessons = emptySet())
        for (id in 2..total) assertFalse(progress.isLessonUnlocked(id, total))
    }

    @Test
    fun `save failure message is short persian text`() {
        val message = ProgressStore.SAVE_FAILED_FA
        assertTrue(message.isNotBlank())
        assertTrue("پیام باید فارسی باشد", message.contains("ذخیره"))
        assertTrue("پیام نباید بلند باشد", message.split(" ").size <= 20)
    }

    @Test
    fun `max lessons constant matches lesson content size`() {
        assertEquals(5, ProgressStore.MAX_LESSONS)
    }
}
