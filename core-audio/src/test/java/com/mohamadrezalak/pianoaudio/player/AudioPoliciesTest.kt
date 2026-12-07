package com.mohamadrezalak.pianoaudio.player

import com.mohamadrezalak.pianoaudio.synth.SynthConfig
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * سیاست‌های لایهٔ صدا — خالص و بدون `AudioTrack`.
 *
 * در CI نمی‌شود سخت‌افزار صدا ساخت، پس هر تصمیمی که می‌شود خالص کرد خالص شده و
 * این‌جا تست می‌شود. باقی (نوشتن در AudioTrack) فقط با دستگاه واقعی قابل بررسی است
 * و در چک‌لیست دستی آمده است.
 */
class AudioPoliciesTest {

    // ------------------------------------------------------------------ نرخ نمونه

    @Test
    fun `device sample rate is used, not 44100`() {
        val spec = AudioOutputPolicy.resolve(deviceRate = 48_000, framesPerBurst = 192, sdkInt = 34)
        assertEquals(48_000, spec.sampleRate)
        assertTrue(spec.sampleRateFromDevice)
    }

    @Test
    fun `44100 device is also honored`() {
        val spec = AudioOutputPolicy.resolve(44_100, 176, 30)
        assertEquals(44_100, spec.sampleRate)
        assertTrue(spec.sampleRateFromDevice)
    }

    @Test
    fun `invalid device rate falls back with a flag`() {
        listOf(0, -1, 100, 400_000).forEach { bad ->
            val spec = AudioOutputPolicy.resolve(bad, 0, 34)
            assertEquals("نرخ نامعتبر $bad", 44_100, spec.sampleRate)
            assertFalse("باید علامت‌گذاری شود که از دستگاه نیامده", spec.sampleRateFromDevice)
            assertEquals(SynthConfig.FALLBACK_SAMPLE_RATE, spec.sampleRate)
        }
    }

    @Test
    fun `unusual but valid rates are accepted`() {
        assertEquals(96_000, AudioOutputPolicy.resolve(96_000, 0, 34).sampleRate)
        assertEquals(8_000, AudioOutputPolicy.resolve(8_000, 0, 34).sampleRate)
    }

    // ------------------------------------------------------------------ بافر

    @Test
    fun `buffer targets about 25ms`() {
        val frames = AudioOutputPolicy.chooseBufferFrames(48_000, framesPerBurst = 0)
        val ms = frames * 1000.0 / 48_000
        assertTrue("بافر $ms ms باید نزدیک ۲۵ باشد", ms >= 20 && ms <= 35)
    }

    @Test
    fun `buffer never exceeds the cap`() {
        val frames = AudioOutputPolicy.chooseBufferFrames(48_000, framesPerBurst = 4_000)
        val ms = frames * 1000.0 / 48_000
        assertTrue("سقف ۴۰ms رعایت شود، بود $ms", ms <= AudioOutputPolicy.MAX_BUFFER_MS + 1)
    }

    @Test
    fun `buffer has a floor for weak devices`() {
        val frames = AudioOutputPolicy.chooseBufferFrames(48_000, framesPerBurst = 1)
        assertTrue(frames >= AudioOutputPolicy.MIN_BUFFER_FRAMES)
    }

    @Test
    fun `burst from the device is respected`() {
        val frames = AudioOutputPolicy.chooseBufferFrames(48_000, framesPerBurst = 480)
        assertTrue("باید مضربی از burst باشد", frames >= 960)
        assertEquals("۴۸۰ نمونه = ۱۰ms، دو برابر = ۲۰ms؛ هدف ۲۵ms برنده است", 1_200, frames)
    }

    @Test
    fun `buffer size scales with sample rate`() {
        val at44 = AudioOutputPolicy.chooseBufferFrames(44_100, 0)
        val at48 = AudioOutputPolicy.chooseBufferFrames(48_000, 0)
        assertTrue(at48 > at44)
        // هر دو باید حدود ۲۵ms باشند.
        assertTrue(kotlin.math.abs(at44 * 1000.0 / 44_100 - at48 * 1000.0 / 48_000) < 2.0)
    }

    @Test
    fun `buffer duration is reported in the spec`() {
        val spec = AudioOutputPolicy.resolve(48_000, 192, 34)
        assertTrue(spec.bufferMs in 15.0..45.0)
        assertTrue(spec.bufferFromDevice)
    }

    // ------------------------------------------------------------------ نسخهٔ اندروید

    @Test
    fun `low latency requires api 26`() {
        assertFalse(AudioOutputPolicy.supportsLowLatency(23))
        assertFalse(AudioOutputPolicy.supportsLowLatency(25))
        assertTrue(AudioOutputPolicy.supportsLowLatency(26))
        assertTrue(AudioOutputPolicy.supportsLowLatency(34))
    }

    @Test
    fun `underrun count requires api 24`() {
        assertFalse(AudioOutputPolicy.supportsUnderrunCount(23))
        assertTrue(AudioOutputPolicy.supportsUnderrunCount(24))
        assertTrue(AudioOutputPolicy.supportsUnderrunCount(34))
    }

    @Test
    fun `low latency flag follows the sdk`() {
        assertFalse(AudioOutputPolicy.resolve(48_000, 0, 23).lowLatency)
        assertTrue(AudioOutputPolicy.resolve(48_000, 0, 26).lowLatency)
    }

    // ------------------------------------------------------------------ فوکوس صدا

    @Test
    fun `losing focus silences everything, even duck`() {
        // ducking نداریم: پیانو با صدای نیمه بی‌معنی است.
        assertEquals(AudioFocusAction.SILENCE, AudioFocus.actionFor(AudioFocusEvent.LOSS_TRANSIENT_CAN_DUCK))
        assertEquals(AudioFocusAction.SILENCE, AudioFocus.actionFor(AudioFocusEvent.LOSS_TRANSIENT))
        assertEquals(AudioFocusAction.SILENCE, AudioFocus.actionFor(AudioFocusEvent.LOSS))
    }

    @Test
    fun `silencing does not depend on whether sound is currently audible`() {
        // عمدی: ممکن است نتی در صف حلقهٔ صدا باشد و هنوز شنیده نشده باشد. اگر تصمیم
        // به «الان صدا هست؟» وابسته بود، همان نت وسط تماس تلفنی به صدا درمی‌آمد.
        // پس امضای actionFor هیچ پارامتر وضعیت صدا ندارد و همیشه SILENCE می‌دهد.
        AudioFocusEvent.entries.forEach { event ->
            val action = AudioFocus.actionFor(event)
            if (event == AudioFocusEvent.GAINED) {
                assertEquals("گرفتن فوکوس نباید صدا بسازد", AudioFocusAction.NONE, action)
            } else {
                assertEquals("هر نوع از دست دادن فوکوس یعنی سکوت", AudioFocusAction.SILENCE, action)
            }
            // هیچ رویدادی RESUME نمی‌دهد؛ شروع دوباره کار حلقهٔ صدا است، نه فوکوس.
            assertNotEquals(AudioFocusAction.RESUME, action)
        }
    }

    @Test
    fun `gaining focus alone never starts sound`() {
        assertEquals(AudioFocusAction.NONE, AudioFocus.actionFor(AudioFocusEvent.GAINED))
        assertTrue(AudioFocus.shouldResumeOnGain())
    }

    // ------------------------------------------------------------------ سکوت و باتری

    @Test
    fun `output stops only after five seconds of silence`() {
        assertFalse(IdlePolicy.shouldStop(hasSound = false, silentForMs = 0))
        assertFalse(IdlePolicy.shouldStop(hasSound = false, silentForMs = 4_999))
        assertTrue(IdlePolicy.shouldStop(hasSound = false, silentForMs = 5_000))
        assertTrue(IdlePolicy.shouldStop(hasSound = false, silentForMs = 60_000))
    }

    @Test
    fun `sound prevents stopping even after a long pause`() {
        assertFalse(IdlePolicy.shouldStop(hasSound = true, silentForMs = 60_000))
    }

    @Test
    fun `first note after idle restarts the output`() {
        assertTrue(IdlePolicy.shouldStart(stopped = true, hasPendingNotes = true))
        assertFalse(IdlePolicy.shouldStart(stopped = true, hasPendingNotes = false))
        assertFalse(IdlePolicy.shouldStart(stopped = false, hasPendingNotes = true))
    }

    @Test
    fun `idle threshold is documented as five seconds`() {
        assertEquals(5_000L, IdlePolicy.IDLE_AFTER_MS)
    }
}
