package com.mohamadrezalak.pianomidi

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * قاعدهٔ «نت ارسالی دوباره به‌عنوان ورودی ثبت نشود» (خواستهٔ گام ۰).
 */
class InputEchoGuardTest {

    @Test
    fun `a note we just sent is recognised as echo`() {
        val guard = InputEchoGuard()
        guard.remember(note = 60, isOn = true, now = 1_000)
        assertTrue(guard.isEcho(note = 60, isOn = true, now = 1_020))
    }

    @Test
    fun `echo is consumed once`() {
        val guard = InputEchoGuard()
        guard.remember(60, true, now = 1_000)
        assertTrue(guard.isEcho(60, true, 1_010))
        // اگر همان نت دوباره برگردد (کاربر واقعاً زده)، دیگر پژواک نیست.
        assertFalse(guard.isEcho(60, true, 1_020))
    }

    @Test
    fun `different note is not echo`() {
        val guard = InputEchoGuard()
        guard.remember(60, true, now = 1_000)
        assertFalse(guard.isEcho(62, true, 1_010))
    }

    @Test
    fun `note off is distinguished from note on`() {
        val guard = InputEchoGuard()
        guard.remember(60, isOn = true, now = 1_000)
        assertFalse("رهاشدن، پژواکِ زدن نیست", guard.isEcho(60, isOn = false, 1_010))
    }

    @Test
    fun `old sends are forgotten after the window`() {
        val guard = InputEchoGuard(windowMs = 150)
        guard.remember(60, true, now = 1_000)
        assertFalse(guard.isEcho(60, true, now = 1_151))
    }

    @Test
    fun `window boundary is inclusive`() {
        val guard = InputEchoGuard(windowMs = 150)
        guard.remember(60, true, now = 1_000)
        assertTrue(guard.isEcho(60, true, now = 1_150))
    }

    @Test
    fun `many sent notes keep working`() {
        val guard = InputEchoGuard()
        listOf(60, 62, 64).forEachIndexed { i, note -> guard.remember(note, true, now = 1_000L + i) }
        assertTrue(guard.isEcho(60, true, 1_010))
        assertTrue(guard.isEcho(62, true, 1_010))
        assertTrue(guard.isEcho(64, true, 1_010))
        assertEquals(0, guard.pendingCount())
    }

    @Test
    fun `clear removes everything`() {
        val guard = InputEchoGuard()
        guard.remember(60, true, 1_000)
        guard.clear()
        assertFalse(guard.isEcho(60, true, 1_010))
    }

    @Test
    fun `expired entries are pruned lazily`() {
        val guard = InputEchoGuard(windowMs = 50)
        guard.remember(60, true, 1_000)
        guard.remember(62, true, 2_000)
        assertEquals("فقط مورد تازه می‌ماند", 1, guard.pendingCount())
    }

    @Test
    fun `swallowed events are counted`() {
        val guard = InputEchoGuard()
        assertEquals(0L, guard.swallowedCount())
        guard.remember(60, true, now = 1_000)
        guard.remember(62, true, now = 1_000)
        assertTrue(guard.isEcho(60, true, 1_010))
        assertTrue(guard.isEcho(62, true, 1_010))
        assertEquals(2L, guard.swallowedCount())
    }

    @Test
    fun `counter does not move for real input`() {
        val guard = InputEchoGuard()
        guard.remember(60, true, now = 1_000)
        assertFalse(guard.isEcho(61, true, 1_010)) // نت دیگر: ورودی واقعی
        assertFalse(guard.isEcho(60, false, 1_010)) // نوع دیگر: ورودی واقعی
        assertEquals(0L, guard.swallowedCount())
        assertNull("چیزی بلعیده نشده، پس جزئیاتی هم نیست", guard.lastSwallowed())
        assertNull(guard.describe())
    }

    @Test
    fun `last swallowed details are kept for the log`() {
        val guard = InputEchoGuard()
        guard.remember(64, isOn = false, now = 1_000)
        assertTrue(guard.isEcho(64, isOn = false, now = 1_030))
        val last = requireNotNull(guard.lastSwallowed())
        assertEquals(64, last.note)
        assertFalse(last.isOn)
        assertEquals(30L, last.ageMs)
        assertEquals(1L, last.total)
        val text = requireNotNull(guard.describe())
        assertTrue(text.contains("note-off"))
        assertTrue(text.contains("64"))
        assertTrue(text.contains("30ms"))
    }

    @Test
    fun `counter survives clear but pending does not`() {
        // clear برای قطع اتصال است؛ شمارش تاریخی باید بماند تا لاگ معنا داشته باشد.
        val guard = InputEchoGuard()
        guard.remember(60, true, 1_000)
        assertTrue(guard.isEcho(60, true, 1_005))
        guard.clear()
        assertEquals(1L, guard.swallowedCount())
        assertEquals(0, guard.pendingCount())
        assertFalse(guard.isEcho(60, true, 1_010))
    }

    @Test
    fun `same note with different type is never swallowed`() {
        // خواستهٔ صریح: فقط «همان نت + همان نوع پیام».
        val guard = InputEchoGuard()
        guard.remember(60, isOn = true, now = 1_000)
        guard.remember(60, isOn = false, now = 1_000)
        assertTrue(guard.isEcho(60, isOn = false, 1_010))
        assertTrue(guard.isEcho(60, isOn = true, 1_010))
        assertEquals(2L, guard.swallowedCount())
    }

    @Test
    fun `one sent note swallows only one echo`() {
        val guard = InputEchoGuard()
        guard.remember(60, true, 1_000)
        assertTrue(guard.isEcho(60, true, 1_010))
        assertFalse("یک ارسال، یک پژواک", guard.isEcho(60, true, 1_020))
        assertEquals(1L, guard.swallowedCount())
    }
}
