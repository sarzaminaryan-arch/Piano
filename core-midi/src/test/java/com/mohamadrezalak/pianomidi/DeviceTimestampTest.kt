package com.mohamadrezalak.pianomidi

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * سیاست زمان دستگاه — با «الان»های واقعی، نه اعداد کوچک.
 *
 * باگ اصلی: بازهٔ مطلق ۱ ساعت با پایهٔ `System.nanoTime()` سازگار نبود؛ گوشی با uptime
 * بیشتر از یک ساعت همهٔ زمان‌های سالم را از دست می‌داد. تست‌های قبلی این را نمی‌گرفتند چون
 * `now` کوچک بود. این‌جا صریحاً با uptime چند روزه تست می‌شود.
 */
class DeviceTimestampTest {

    /** ۵ روز uptime — مقدار واقعی nanoTime روی گوشی همیشه‌روشن. */
    private val fiveDaysNs = 5L * 24 * 60 * 60 * 1_000_000_000L // 4.32e14

    /** ۲ روز uptime. */
    private val twoDaysNs = 2L * 24 * 60 * 60 * 1_000_000_000L // 1.728e14

    @Test
    fun `five days uptime - device timestamp just now is valid`() {
        // اگر بازه مطلق بود، این تست شکست می‌خورد: 4.32e14 > 3.6e12
        assertTrue(fiveDaysNs > 3_600_000_000_000L)
        assertTrue(DeviceTimestamp.isTrusted(fiveDaysNs, nowNs = fiveDaysNs))
    }

    @Test
    fun `two days uptime - realistic buffer latencies are valid`() {
        // بافر MIDI معمولاً ۱ تا ۲۰ms عقب است.
        assertTrue(DeviceTimestamp.isTrusted(twoDaysNs - 1_000_000L, nowNs = twoDaysNs))
        assertTrue(DeviceTimestamp.isTrusted(twoDaysNs - 20_000_000L, nowNs = twoDaysNs))
        assertTrue(DeviceTimestamp.isTrusted(twoDaysNs - 500_000_000L, nowNs = twoDaysNs))
    }

    @Test
    fun `slightly future timestamps are tolerated`() {
        assertTrue(DeviceTimestamp.isTrusted(twoDaysNs + 10_000_000L, nowNs = twoDaysNs))
        assertTrue(DeviceTimestamp.isTrusted(twoDaysNs + DeviceTimestamp.MAX_FUTURE_NS, nowNs = twoDaysNs))
    }

    @Test
    fun `too far in the future is rejected`() {
        assertFalse(
            DeviceTimestamp.isTrusted(
                twoDaysNs + DeviceTimestamp.MAX_FUTURE_NS + 1,
                nowNs = twoDaysNs,
            )
        )
    }

    @Test
    fun `too far in the past is rejected`() {
        assertFalse(
            DeviceTimestamp.isTrusted(
                twoDaysNs - DeviceTimestamp.MAX_AGE_NS - 1,
                nowNs = twoDaysNs,
            )
        )
    }

    @Test
    fun `age boundary is inclusive`() {
        val now = twoDaysNs
        assertTrue(DeviceTimestamp.isTrusted(now - DeviceTimestamp.MAX_AGE_NS, now))
        assertFalse(DeviceTimestamp.isTrusted(now - DeviceTimestamp.MAX_AGE_NS - 1, now))
    }

    @Test
    fun `zero and negative are rejected at any uptime`() {
        assertFalse(DeviceTimestamp.isTrusted(0L, fiveDaysNs))
        assertFalse(DeviceTimestamp.isTrusted(-1L, fiveDaysNs))
        assertFalse(DeviceTimestamp.isTrusted(Long.MIN_VALUE, fiveDaysNs))
    }

    @Test
    fun `epoch-like value is rejected against nanoTime`() {
        // زمان epoch (~1.7e18) نه با ۵ روز uptime جور است نه با ۵۰ سال.
        assertFalse(DeviceTimestamp.isTrusted(1_765_000_000_000_000_000L, fiveDaysNs))
    }

    @Test
    fun `long max is rejected for a realistic now`() {
        assertFalse(DeviceTimestamp.isTrusted(Long.MAX_VALUE, fiveDaysNs))
    }

    @Test
    fun `computation does not overflow near long max`() {
        // این‌جا نمی‌شود «رد شد» را انتظار داشت: با now نزدیک Long.MAX، مقدار
        // Long.MAX واقعاً فقط ۱ns جلوتر است و باید معتبر باشد. چیزی که تست می‌کنیم
        // این است که هیچ‌جا سرریز نشود و نتیجه از نظر ریاضی درست بماند.
        val now = Long.MAX_VALUE - 1
        assertTrue(DeviceTimestamp.isTrusted(Long.MAX_VALUE, now))
        // یک میلی‌ثانیه عقب‌تر از این now معتبر است (تفاضل، نه جمع).
        assertTrue(DeviceTimestamp.isTrusted(now - 1_000_000L, now))
        // دو ثانیه و یک نانوثانیه عقب‌تر نه.
        assertFalse(DeviceTimestamp.isTrusted(now - DeviceTimestamp.MAX_AGE_NS - 1, now))
        // و اختلاف بزرگ در جهت آینده هم رد می‌شود، بدون سرریز در now + MAX_FUTURE.
        assertFalse(DeviceTimestamp.isTrusted(Long.MAX_VALUE, 0L + 1))
    }

    @Test
    fun `resolve returns device value when valid and local time otherwise`() {
        val local = 999L
        assertEquals(twoDaysNs - 5_000_000L, DeviceTimestamp.resolve(twoDaysNs - 5_000_000L, twoDaysNs) { local })
        assertEquals(local, DeviceTimestamp.resolve(0L, twoDaysNs) { local })
        assertEquals(local, DeviceTimestamp.resolve(twoDaysNs - 10_000_000_000L, twoDaysNs) { local })
    }

    @Test
    fun `describe explains the reason for the log`() {
        assertTrue(DeviceTimestamp.describe(0L, twoDaysNs).contains("non-positive"))
        assertTrue(DeviceTimestamp.describe(twoDaysNs + 500_000_000L, twoDaysNs).contains("future"))
        assertTrue(DeviceTimestamp.describe(twoDaysNs - 5_000_000_000L, twoDaysNs).contains("past"))
        assertTrue(DeviceTimestamp.describe(twoDaysNs - 1_000_000L, twoDaysNs).contains("valid"))
    }
}
