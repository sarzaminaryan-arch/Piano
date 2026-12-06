package com.mohamadrezalak.pianolaxpartem.core.util

import org.junit.Assert.assertEquals
import org.junit.Test

class DigitsTest {

    @Test
    fun `latin digits become persian`() {
        assertEquals("۰۱۲۳۴۵۶۷۸۹", "0123456789".toFaDigits())
    }

    @Test
    fun `letters and symbols are untouched`() {
        assertEquals("دو ۴ (C#)", "دو 4 (C#)".toFaDigits())
    }

    @Test
    fun `int and long overloads agree`() {
        assertEquals("۱۲۳", 123.toFaDigits())
        assertEquals("۱۲۳", 123L.toFaDigits())
        // بدون جداکنندهٔ هزارگان؛ فقط رقم‌ها فارسی می‌شوند.
        assertEquals("۹۰۰۰۰۰۰۰۰۰", 9_000_000_000L.toFaDigits())
    }

    @Test
    fun `already persian text is not changed`() {
        assertEquals("۱۲۳", "۱۲۳".toFaDigits())
    }
}
