package com.mohamadrezalak.pianolaxpartem.core.practice

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * تست جایگاه نت روی حامل (کلید سل).
 *
 * اگر این اعداد جابه‌جا شوند، اپ نت را **روی خط اشتباه** می‌کشد؛ چیزی که در تست
 * دستی به‌سختی پیدا می‌شود ولی یادگیری را کامل خراب می‌کند.
 *
 * مرجع استاندارد کلید سل در اکتاو چهارم: خط اول می، خط دوم سل، خط سوم سی،
 * خط چهارم ر، خط پنجم فا.
 */
class StaffNotationTest {

    @Test
    fun `first line is e4`() {
        assertEquals(0, StaffNotation.stepOf(64))
    }

    @Test
    fun `second line is g4`() {
        assertEquals(2, StaffNotation.stepOf(67))
    }

    @Test
    fun `third line is b4`() {
        assertEquals(4, StaffNotation.stepOf(71))
    }

    @Test
    fun `fourth line is d5`() {
        assertEquals(6, StaffNotation.stepOf(74))
    }

    @Test
    fun `fifth line is f5`() {
        assertEquals(8, StaffNotation.stepOf(77))
    }

    @Test
    fun `spaces sit between lines`() {
        assertEquals(1, StaffNotation.stepOf(65)) // فا، فاصلهٔ اول
        assertEquals(3, StaffNotation.stepOf(69)) // لا، فاصلهٔ دوم
        assertEquals(5, StaffNotation.stepOf(72)) // دو، فاصلهٔ سوم
        assertEquals(7, StaffNotation.stepOf(76)) // می، فاصلهٔ چهارم
    }

    @Test
    fun `middle c is below the staff on the first ledger line`() {
        val step = StaffNotation.stepOf(60)
        assertEquals(-2, step)
        assertFalse(StaffNotation.isInsideStaff(step))
        assertEquals(1, StaffNotation.ledgerLinesBelow(step))
    }

    @Test
    fun `c5 sits in the third space`() {
        assertEquals(5, StaffNotation.stepOf(72))
        assertTrue(StaffNotation.isInsideStaff(5))
    }

    @Test
    fun `notes way below need more ledger lines`() {
        // لا ۳ (۵۷) دو گام زیر خط اول کمکی
        val step = StaffNotation.stepOf(57)
        assertTrue(step < 0)
        assertEquals((-step + 1) / 2, StaffNotation.ledgerLinesBelow(step))
    }

    @Test
    fun `note above the staff needs ledger lines above`() {
        val step = StaffNotation.stepOf(81) // لا ۵
        assertTrue(step > StaffNotation.TOP_LINE_STEP)
        assertTrue(StaffNotation.ledgerLinesAbove(step) >= 1)
    }

    @Test
    fun `no ledger lines inside the staff`() {
        for (step in 0..StaffNotation.TOP_LINE_STEP) {
            assertEquals(0, StaffNotation.ledgerLinesBelow(step))
            assertEquals(0, StaffNotation.ledgerLinesAbove(step))
        }
    }

    @Test
    fun `black keys sit on their lower white neighbour`() {
        // دو دیز همان جای دو، با علامت دیز
        assertEquals(StaffNotation.stepOf(60), StaffNotation.stepOf(61))
        assertTrue(StaffNotation.isBlack(61))
        assertFalse(StaffNotation.isBlack(60))
    }

    @Test
    fun `steps are monotonic with pitch`() {
        var previous = StaffNotation.stepOf(55)
        for (note in 56..84) {
            val step = StaffNotation.stepOf(note)
            assertTrue("نت $note باید بالاتر از نت قبلی باشد", step >= previous)
            previous = step
        }
    }

    @Test
    fun `line detection matches even steps`() {
        assertTrue(StaffNotation.isOnLine(0))
        assertTrue(StaffNotation.isOnLine(2))
        assertFalse(StaffNotation.isOnLine(1))
    }
}
