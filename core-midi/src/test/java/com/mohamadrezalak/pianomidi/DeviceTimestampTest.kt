package com.mohamadrezalak.pianomidi

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** سیاست زمان دستگاه با اعداد مشخص (خواستهٔ گزارش گام ۰). */
class DeviceTimestampTest {

    private val local = 42_000L

    @Test
    fun `zero is not trusted`() {
        // رایج‌ترین حالت روی USB: صفر.
        assertFalse(DeviceTimestamp.isTrusted(0L))
        assertEquals(local, DeviceTimestamp.resolve(0L) { local })
    }

    @Test
    fun `negative is not trusted`() {
        assertFalse(DeviceTimestamp.isTrusted(-1L))
        assertEquals(local, DeviceTimestamp.resolve(-5L) { local })
    }

    @Test
    fun `small positive values are trusted`() {
        assertTrue(DeviceTimestamp.isTrusted(1L))
        assertTrue(DeviceTimestamp.isTrusted(1_000_000L))
        assertEquals(1_000_000L, DeviceTimestamp.resolve(1_000_000L) { local })
    }

    @Test
    fun `the one hour boundary is inclusive`() {
        assertTrue(DeviceTimestamp.isTrusted(DeviceTimestamp.MAX_TRUSTED_NS))
        assertFalse(DeviceTimestamp.isTrusted(DeviceTimestamp.MAX_TRUSTED_NS + 1))
    }

    @Test
    fun `epoch-like values are rejected`() {
        // ~۱٫۷×۱۰¹⁸ نانوثانیه = زمان epoch؛ با nanoTime مخلوط نمی‌شود.
        val epochNanos = 1_765_000_000_000_000_000L
        assertFalse(DeviceTimestamp.isTrusted(epochNanos))
        assertEquals(local, DeviceTimestamp.resolve(epochNanos) { local })
    }

    @Test
    fun `long max is rejected`() {
        assertFalse(DeviceTimestamp.isTrusted(Long.MAX_VALUE))
    }
}
