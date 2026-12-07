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
    fun `note off is not swallowed when the note on was not swallowed`() {
        // مهم: اگر note-on ثبت شد (مثلاً کاربر خودش زد) و ما بعداً یک note-on فرستادیم،
        // بلعیدن note-off ورودی یعنی مصرف‌کننده یک نت ماندگار می‌بیند. نباید بلعیده شود.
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
        guard.remember(64, isOn = true, now = 1_000)
        guard.remember(64, isOn = false, now = 1_000)
        assertTrue(guard.isEcho(64, isOn = true, now = 1_030))
        assertTrue(guard.isEcho(64, isOn = false, now = 1_040))
        val last = requireNotNull(guard.lastSwallowed())
        assertEquals(64, last.note)
        assertFalse(last.isOn)
        // فاصله از «ارسال note-off» (۱٬۰۰۰) تا «بلعیدن» (۱٬۰۴۰) = ۴۰ms.
        assertEquals(40L, last.ageMs)
        assertEquals(2L, last.total)
        val text = requireNotNull(guard.describe())
        assertTrue(text.contains("note-off"))
        assertTrue(text.contains("64"))
        assertTrue(text.contains("40ms"))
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
    fun `note off is swallowed only after its note on was swallowed`() {
        val guard = InputEchoGuard()
        guard.remember(60, isOn = true, now = 1_000)
        guard.remember(60, isOn = false, now = 1_000)
        assertTrue("note-on اول بلعیده می‌شود", guard.isEcho(60, isOn = true, 1_010))
        assertTrue("حالا note-off پژواک همان نت است", guard.isEcho(60, isOn = false, 1_020))
        assertEquals(2L, guard.swallowedCount())
        assertEquals("جفت بسته شد", emptySet<Int>(), guard.pendingEchoOffs())
    }

    @Test
    fun `one sent note swallows only one echo`() {
        val guard = InputEchoGuard()
        guard.remember(60, true, 1_000)
        assertTrue(guard.isEcho(60, true, 1_010))
        assertFalse("یک ارسال، یک پژواک", guard.isEcho(60, true, 1_020))
        assertEquals(1L, guard.swallowedCount())
    }

    @Test
    fun `note off is never swallowed without a swallowed note on`() {
        // حتی اگر خودمان یک note-off فرستاده باشیم، بلاکیدن note-off ورودی ممنوع است
        // مگر note-on اش بلعیده شده باشد؛ وگرنه نت ماندگار می‌شود.
        val guard = InputEchoGuard()
        guard.remember(60, isOn = false, now = 1_000)
        assertFalse(guard.isEcho(60, isOn = false, now = 1_005))
        assertEquals(0L, guard.swallowedCount())
    }

    @Test
    fun `swallowed note on opens exactly one note off and then closes`() {
        val guard = InputEchoGuard()
        guard.remember(60, isOn = true, now = 1_000)
        guard.remember(60, isOn = false, now = 1_000)
        assertTrue(guard.isEcho(60, isOn = true, now = 1_010))
        assertEquals(setOf(60), guard.pendingEchoOffs())

        assertTrue(guard.isEcho(60, isOn = false, now = 1_020))
        assertEquals(emptySet<Int>(), guard.pendingEchoOffs())

        // بعد از بسته شدن جفت، یک note-off تکراری دیگر بلعیده نمی‌شود.
        assertFalse(guard.isEcho(60, isOn = false, now = 1_030))
    }

    @Test
    fun `note off for a different note is not swallowed`() {
        val guard = InputEchoGuard()
        guard.remember(60, isOn = true, now = 1_000)
        assertTrue(guard.isEcho(60, isOn = true, now = 1_010))
        // نت ۶۲ هیچ وقت note-on بلعیده‌شده نداشت.
        assertFalse(guard.isEcho(62, isOn = false, now = 1_020))
        assertEquals("۶۰ هنوز منتظر note-off است", setOf(60), guard.pendingEchoOffs())
    }

    @Test
    fun `user playing the same note 100ms after our send`() {
        // سناریوی مستندشده: ما نت ۶۰ را برای هایلایت شنیدنی فرستادیم، کاربر ۱۰۰ms بعد
        // خودش همان نت را می‌زند و ۵۰ms بعد رهایش می‌کند.
        //
        // تضمینِ مهم (همان که خواسته شد): هیچ‌وقت «نیمه‌بلعیده» نمی‌شود. یا هر دو بلعیده
        // می‌شوند (مصرف‌کننده اصلاً نت را نمی‌بیند) یا هیچ‌کدام (نت می‌آید و می‌رود).
        // حالت سوم — note-on بیاید و note-off بلعیده شود — یعنی نت ماندگار، و این‌جا
        // قابل وقوع نیست.
        assertNoStuckNote(
            ourNoteOn = 1_000,
            ourNoteOff = 1_001,
            userNoteOn = 1_100,
            userNoteOff = 1_150,
        )
    }

    @Test
    fun `user release just inside and outside the window never leaves a stuck note`() {
        // همین سناریو در چهار فاصلهٔ مختلف رها کردن.
        for (delta in listOf(50L, 149L, 150L, 151L, 400L)) {
            assertNoStuckNote(
                ourNoteOn = 1_000,
                ourNoteOff = 1_001,
                userNoteOn = 1_100,
                userNoteOff = 1_100 + delta,
            )
        }
    }

    /**
     * نت را در وضعیتی که مصرف‌کننده می‌بیند شبیه‌سازی می‌کند و مطمئن می‌شود
     * هیچ نتی در پایان معلق نمی‌ماند (نه «ماندگار»، نه «هرگز زده‌نشده ولی فعال»).
     */
    private fun assertNoStuckNote(
        ourNoteOn: Long,
        ourNoteOff: Long,
        userNoteOn: Long,
        userNoteOff: Long,
    ) {
        val guard = InputEchoGuard()
        guard.remember(60, isOn = true, now = ourNoteOn)
        guard.remember(60, isOn = false, now = ourNoteOff)

        val active = HashSet<Int>()
        // ورودی کاربر
        if (!guard.isEcho(60, isOn = true, now = userNoteOn)) active.add(60)
        if (!guard.isEcho(60, isOn = false, now = userNoteOff)) active.remove(60)

        assertEquals(
            "در بازهٔ $userNoteOn..$userNoteOff نت معلق ماند",
            emptySet<Int>(),
            active,
        )
    }

    @Test
    fun `user playing the same note after our send but outside the window`() {
        // اگر کاربر دیرتر (بیش از ۱۵۰ms) بزند، هیچ‌چیز بلعیده نمی‌شود.
        val guard = InputEchoGuard()
        guard.remember(60, isOn = true, now = 1_000)
        guard.remember(60, isOn = false, now = 1_001)

        assertFalse(guard.isEcho(60, isOn = true, now = 1_200))
        assertFalse(guard.isEcho(60, isOn = false, now = 1_400))
        assertEquals(0L, guard.swallowedCount())
    }

    @Test
    fun `documented compromise - only the note on is lost`() {
        // جمع‌بندی مصالحه: از یک نت تکراریِ کاربر حداکثر «یک ضربه» گم می‌شود و
        // مجموعهٔ نت‌های فعال هرگز قلابی نمی‌ماند.
        val guard = InputEchoGuard()
        guard.remember(64, isOn = true, now = 2_000)
        guard.remember(64, isOn = false, now = 2_001)
        var active = setOf<Int>()

        // ورودی کاربر
        val userOn = guard.isEcho(64, isOn = true, now = 2_090)
        if (!userOn) active = active + 64
        val userOff = guard.isEcho(64, isOn = false, now = 2_300)
        if (!userOff) active = active - 64

        assertTrue(userOn)
        assertFalse(userOff)
        assertEquals("هیچ نت قلابی فعال نمی‌ماند", emptySet<Int>(), active)
    }

    @Test
    fun `clear also drops pending echoed note offs`() {
        val guard = InputEchoGuard()
        guard.remember(60, isOn = true, now = 1_000)
        assertTrue(guard.isEcho(60, isOn = true, now = 1_010))
        guard.clear()
        assertEquals(emptySet<Int>(), guard.pendingEchoOffs())
        assertFalse(guard.isEcho(60, isOn = false, now = 1_020))
    }

    @Test
    fun `pending note ons are independent per note`() {
        val guard = InputEchoGuard()
        guard.remember(60, isOn = true, now = 1_000)
        guard.remember(67, isOn = true, now = 1_000)
        assertTrue(guard.isEcho(60, isOn = true, now = 1_010))
        assertTrue(guard.isEcho(67, isOn = true, now = 1_010))
        assertEquals(setOf(60, 67), guard.pendingEchoOffs())
        assertTrue(guard.isEcho(67, isOn = false, now = 1_020))
        assertEquals(setOf(60), guard.pendingEchoOffs())
    }

    @Test
    fun `stale pending note off cannot swallow a much later user release`() {
        // اگر بتواند، کاربر نت را می‌زند و رهایش نمی‌کند → نت ماندگار.
        val guard = InputEchoGuard()
        guard.remember(60, isOn = true, now = 1_000)
        assertTrue(guard.isEcho(60, isOn = true, now = 1_010))
        assertEquals(setOf(60), guard.pendingEchoOffs())

        // ۵ ثانیه بعد کاربر همان نت را می‌زند و رها می‌کند.
        assertFalse("note-on کاربر ثبت می‌شود", guard.isEcho(60, isOn = true, now = 6_000))
        assertFalse("رها کردنش هم باید ثبت شود", guard.isEcho(60, isOn = false, now = 6_200))
        assertEquals(emptySet<Int>(), guard.pendingEchoOffs())
    }
}
