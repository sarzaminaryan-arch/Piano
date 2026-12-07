package com.mohamadrezalak.pianolaxpartem.core.practice

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * تست streak.
 *
 * قاعده‌های عمدی:
 * - تمرین امروز → streak شامل امروز.
 * - تمرین دیروز و امروز نه → streak از دیروز شروع می‌شود (شب را از دست نداده).
 * - دو روز فاصله → صفر.
 * - تاریخ خرابIgnore نمی‌شود ولی کرش هم نمی‌کند.
 */
class StreakTest {

    private val today: LocalDate = LocalDate.of(2026, 12, 6)

    @Test
    fun `empty history is zero`() {
        assertEquals(0, Streak.compute(emptySet(), today))
    }

    @Test
    fun `only today is one`() {
        assertEquals(1, Streak.compute(setOf("2026-12-06"), today))
    }

    @Test
    fun `three consecutive days including today`() {
        val dates = setOf("2026-12-04", "2026-12-05", "2026-12-06")
        assertEquals(3, Streak.compute(dates, today))
    }

    @Test
    fun `yesterday counts when today is not practiced`() {
        val dates = setOf("2026-12-04", "2026-12-05")
        assertEquals(2, Streak.compute(dates, today))
    }

    @Test
    fun `gap of two days breaks the streak`() {
        assertEquals(0, Streak.compute(setOf("2026-12-03", "2026-12-04"), today))
    }

    @Test
    fun `future dates do not inflate the streak`() {
        val dates = setOf("2026-12-06", "2027-01-01")
        assertEquals(1, Streak.compute(dates, today))
    }

    @Test
    fun `malformed entries are ignored`() {
        val dates = setOf("2026-12-06", "not-a-date", "")
        assertEquals(1, Streak.compute(dates, today))
    }

    @Test
    fun `streak crosses month boundary`() {
        val august = LocalDate.of(2026, 8, 1)
        val dates = setOf("2026-07-30", "2026-07-31", "2026-08-01")
        assertEquals(3, Streak.compute(dates, august))
    }
}
