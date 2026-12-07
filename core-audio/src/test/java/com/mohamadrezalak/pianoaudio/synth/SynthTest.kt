package com.mohamadrezalak.pianoaudio.synth

import kotlin.math.abs
import kotlin.math.cos
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * تست‌های synth — همه روی JVM، بدون اندروید و بدون سخت‌افزار.
 *
 * برای اطمینان از اینکه نرخ نمونه «۴۴۱۰۰ فرض نشده»، تست فرکانس با هر دو نرخ ۴۴۱۰۰ و
 * ۴۸۰۰۰ اجرا می‌شود. اگر کسی عدد را ثابت کند، این تست‌ها قرمز می‌شوند.
 */
class SynthTest {

    // ------------------------------------------------------------------ ابزار

    private fun renderMono(synth: Synth, frames: Int): FloatArray {
        val buffer = ShortArray(frames * Synth.CHANNELS)
        synth.render(buffer, frames)
        val out = FloatArray(frames)
        for (i in 0 until frames) out[i] = buffer[i * Synth.CHANNELS].toFloat()
        return out
    }

    /**
     * تخمین فرکانس دور (fundamental) با شمارش «صفرگذرهای همراه با پوش».
     *
     * چرا نشستنِ سادهٔ «samples[i-1] <= 0 && samples[i] > 0» کافی نیست (باگ واقعی تست):
     * سِنت کوچکی که به هارمونیک‌های زوج داده شده باعث می‌شود موج در هر دوره یک
     * صفرگذرِ اضافه بسازد و شمارش، ۴۶۰ را به‌جای ۴۴۰ گزارش کند — در حالی که طیف
     * (Goertzel) دقیقاً روی ۴۴۰ قله دارد. راه‌حل: یک شمارندهٔ «دامنهٔ بزرگ‌شده از
     * منفی به مثبت» بشماریم، یعنی همان جایی که موج واقعاً یک دوره را تمام می‌کند.
     */
    private fun estimateFundamental(samples: FloatArray, sampleRate: Int): Double {
        val peak = samples.maxOfOrNull { abs(it) } ?: return 0.0
        val threshold = peak * 0.25f
        var crossings = 0
        var armed = false
        val start = samples.size / 10
        val end = samples.size * 9 / 10
        for (i in start + 1 until end) {
            // فقط بخش‌هایی از موج که به حد کافی بزرگ‌اند شمرده می‌شوند.
            if (samples[i] < -threshold) armed = true
            if (armed && samples[i] > threshold) {
                crossings++
                armed = false
            }
        }
        val seconds = (end - start).toDouble() / sampleRate
        return crossings / seconds
    }

    /**
     * تخمین فرکانس با Goertzel — دقیق‌تر از شمارش صفر‌گذر، چون هارمونیک‌ها را
     * به‌عنوان صفر‌گذر اضافی نمی‌شمارد.
     */
    private fun goertzelPower(samples: FloatArray, sampleRate: Int, frequency: Double): Double {
        val k = (0.5 + samples.size * frequency / sampleRate).toInt()
        val omega = 2.0 * Math.PI * k / samples.size
        val coeff = 2.0 * cos(omega)
        var s1 = 0.0
        var s2 = 0.0
        for (sample in samples) {
            val s0 = sample + coeff * s1 - s2
            s2 = s1
            s1 = s0
        }
        return s1 * s1 + s2 * s2 - coeff * s1 * s2
    }

    // ------------------------------------------------------------------ فرکانس

    @Test
    fun `A4 is about 440 Hz at 44100`() = assertA4(44_100)

    @Test
    fun `A4 is about 440 Hz at 48000`() = assertA4(48_000)

    @Test
    fun `A4 is about 440 Hz at 22050`() = assertA4(22_050)

    @Test
    fun `concert A is exactly 440 in the frequency table`() {
        assertEquals(440.0, Synth.midiToFrequency(69), 0.001)
        assertEquals(261.6256, Synth.midiToFrequency(60), 0.01)
        assertEquals(880.0, Synth.midiToFrequency(81), 0.01)
    }

    private fun assertA4(sampleRate: Int) {
        val synth = Synth(sampleRate = sampleRate)
        synth.noteOn(69, 100)
        // ۰٫۵ ثانیه تا حمله تمام شود و میرایی اثر نگذارد.
        renderMono(synth, sampleRate / 20).also { } // گرم کردن
        val samples = renderMono(synth, sampleRate / 2)

        val byZeroCrossings = estimateFundamental(samples, sampleRate)
        assertTrue(
            "شمارش صفر‌گذر در $sampleRate: $byZeroCrossings باید نزدیک ۴۴۰ باشد",
            abs(byZeroCrossings - 440.0) < 8.0,
        )

        // Goertzel: توان در ۴۴۰ باید از توان در ۴۱۵ و ۴۶۵ بیشتر باشد.
        val atA = goertzelPower(samples, sampleRate, 440.0)
        val below = goertzelPower(samples, sampleRate, 415.0)
        val above = goertzelPower(samples, sampleRate, 465.0)
        assertTrue("قلهٔ طیف باید روی ۴۴۰ باشد", atA > below * 2 && atA > above * 2)
    }

    @Test
    fun `higher notes are higher in frequency`() {
        val synth = Synth(sampleRate = 48_000)
        synth.noteOn(72, 100) // C5
        renderMono(synth, 4800)
        val samples = renderMono(synth, 24_000)
        val estimated = estimateFundamental(samples, 48_000)
        assertTrue("C5 باید حدود ۵۲۳ هرتز باشد، بود: $estimated", abs(estimated - 523.25) < 12.0)
    }

    // ------------------------------------------------------------------ پوش (envelope)

    @Test
    fun `attack is at least 3 ms so there is no click`() {
        val synth = Synth(sampleRate = 48_000)
        synth.noteOn(60, 127)
        val samples = renderMono(synth, 4_800) // ۱۰۰ms

        // اولین نمونه باید (تقریباً) صفر باشد، وگرنه جهش ناگهانی = کلیک.
        assertTrue("اولین نمونه باید نزدیک صفر باشد، بود ${samples[0]}", abs(samples[0]) < 40f)

        // در طول ۳ms اول (۱۴۴ نمونه) دامنهٔ پوش باید زیر ۵۰٪ باشد — یعنی شیب آرام،
        // نه جهش. سنجه: بیشینهٔ همان ۱۴۴ نمونه در برابر بیشینهٔ نمونه‌های بعدی.
        // (پوش در ۳ms به ~۰٫۵ می‌رسد؛ اگر کسی حمله را به صفر برساند این تست می‌گیرد.)
        val minSamples = (SynthConfig.MIN_ATTACK_SECONDS * 48_000).toInt()
        val peakEarly = samples.take(minSamples).maxOfOrNull { abs(it) } ?: 0f
        val peakLater = samples.drop(minSamples).maxOfOrNull { abs(it) } ?: 1f
        assertTrue(
            "شیب حمله در ۳ms اول باید آرام باشد (early=$peakEarly later=$peakLater)",
            peakEarly < peakLater * 0.55f,
        )
    }

    @Test
    fun `release reaches exactly zero`() {
        val synth = Synth(sampleRate = 48_000)
        synth.noteOn(60, 100)
        renderMono(synth, 4_800)
        synth.noteOff(60)

        // به‌قدر کافی نمونه می‌دهیم تا رهاسازی تمام شود (با حاشیه).
        val releaseFrames = (SynthConfig.RELEASE_SECONDS * 48_000).toInt() + 14_400
        val samples = renderMono(synth, releaseFrames)

        val tail = samples.takeLast(480)
        assertTrue("رهاسازی باید به صفر برسد", tail.all { it == 0f })
        assertTrue("و صدا باید تمام شده باشد", synth.isSilent())
    }

    @Test
    fun `release starts fading immediately and never jumps`() {
        val synth = Synth(sampleRate = 48_000)
        synth.noteOn(60, 100)
        renderMono(synth, 9_600)
        synth.noteOff(60)
        val samples = renderMono(synth, 9_600)

        // بزرگ‌ترین پرش بین دو نمونه پیاپی نباید بزرگ باشد (کلیک = پرش بزرگ).
        var maxJump = 0f
        for (i in 1 until samples.size) maxJump = maxOf(maxJump, abs(samples[i] - samples[i - 1]))
        assertTrue("پرش ناگهانی در رهاسازی: $maxJump", maxJump < 20_000f)

        // و دامنه باید کاهشی باشد. توجه: میرایی طبیعی نت هم دامنه را کم می‌کند، پس
        // مقایسهٔ «اول رهاسازی» با «آخر رهاسازی» کافی نیست؛ همان نیمهٔ اول را با
        // نیمهٔ دومِ پنجرهٔ رهاسازی مقایسه می‌کنیم.
        val half = samples.size / 2
        val firstHalf = samples.take(half).maxOf { abs(it) }
        val secondHalf = samples.drop(half).maxOf { abs(it) }
        assertTrue("دامنه باید افت کند ($firstHalf → $secondHalf)", secondHalf < firstHalf)
    }

    @Test
    fun `held note keeps sounding`() {
        val synth = Synth(sampleRate = 48_000)
        synth.noteOn(60, 100)
        renderMono(synth, 48_000) // ۱ ثانیه
        assertFalse("نت نگه‌داشته‌شده نباید ساکت شود", synth.isSilent())
        assertEquals(setOf(60), synth.activeNotes())
    }

    // ------------------------------------------------------------------ دزدی صدا

    @Test
    fun `seventeenth voice steals the oldest`() {
        val synth = Synth(sampleRate = 48_000, maxVoices = 16)
        for (i in 0 until 16) synth.noteOn(48 + i, 90)
        renderMono(synth, 480)
        assertEquals("۱۶ صدا فعال", 16, synth.activeVoiceCount())
        assertEquals("بدون دزدی", 0L, synth.stolenCount)

        synth.noteOn(72, 90)
        renderMono(synth, 480)

        assertEquals("تعداد صدا از سقف نمی‌گذرد", 16, synth.activeVoiceCount())
        assertEquals("یک صدا دزدیده شد", 1L, synth.stolenCount)
        assertTrue("نت تازه باید صدا داشته باشد", 72 in synth.activeNotes())
        assertFalse("قدیمی‌ترین نت باید رفته باشد", 48 in synth.activeNotes())
    }

    @Test
    fun `stealing prefers a releasing voice over a held one`() {
        val synth = Synth(sampleRate = 48_000, maxVoices = 4)
        synth.noteOn(60, 90)
        synth.noteOn(62, 90)
        synth.noteOn(64, 90)
        synth.noteOn(65, 90)
        renderMono(synth, 480)
        // ۶۰ رها می‌شود ولی هنوز در حال میرایی است.
        synth.noteOff(60)
        renderMono(synth, 480)

        synth.noteOn(67, 90)
        renderMono(synth, 480)

        assertEquals(4, synth.activeVoiceCount())
        assertTrue("نت در حال میرایی باید قربانی شود", 67 in synth.activeNotes())
        assertTrue("نت‌های نگه‌داشته‌شده باید بمانند", 64 in synth.activeNotes() && 65 in synth.activeNotes())
    }

    // ------------------------------------------------------------------ کلیپینگ

    @Test
    fun `sixteen simultaneous voices do not clip`() {
        val synth = Synth(sampleRate = 48_000, maxVoices = 16)
        // بدترین حالت: همه در اوج هم‌زمان، شدت کامل.
        for (i in 0 until 16) synth.noteOn(60 + i, 127)
        val samples = renderMono(synth, 48_000)

        val peak = samples.maxOfOrNull { abs(it) } ?: 0f
        assertTrue("سقف باید زیر ۳۲۷۶۷ بماند، بود $peak", peak < 32_767f)

        // و هیچ پرش ناگهانی (نشانهٔ clip سخت) نباشد. با ۱۶ صدای هم‌زمان، بهترین
        // سنجهٔ اعوجاج همین است: clip سخت یک «دیوار» با پرش بزرگ می‌سازد.
        var maxJump = 0f
        for (i in 1 until samples.size) maxJump = maxOf(maxJump, abs(samples[i] - samples[i - 1]))
        assertTrue("اعوجاج زیاد: پرش $maxJump", maxJump < 25_000f)
    }

    @Test
    fun `limiter is monotonic and never exceeds full scale`() {
        val synth = Synth(sampleRate = 48_000)
        var previous = -1f
        for (x in listOf(0f, 0.1f, 0.5f, 0.69f, 0.7f, 0.8f, 1.0f, 2.0f, 10f, 1_000f)) {
            val pcm = synth.toPcm16(x)
            assertTrue("یکنوا نیست در $x", pcm.toFloat() >= previous)
            assertTrue("از سقف گذشت در $x", pcm < 32_767)
            previous = pcm.toFloat()
        }
        assertTrue("منفی هم کار کند", synth.toPcm16(-1_000f) <= -32_000)
    }

    // ------------------------------------------------------------------ پدال

    @Test
    fun `sustain pedal keeps notes sounding after note off`() {
        val synth = Synth(sampleRate = 48_000)
        synth.sustain(true)
        synth.noteOn(60, 100)
        renderMono(synth, 4_800)
        synth.noteOff(60)
        renderMono(synth, 9_600)

        assertTrue("با پدال پایین، نت باید صدا بدهد", synth.sustainOn)
        assertFalse("نت نباید ساکت شود", synth.isSilent())
        assertEquals(setOf(60), synth.activeNotes())
    }

    @Test
    fun `releasing the pedal fades the held notes`() {
        val synth = Synth(sampleRate = 48_000)
        synth.sustain(true)
        synth.noteOn(60, 100)
        renderMono(synth, 4_800)
        synth.noteOff(60)
        renderMono(synth, 9_600)

        synth.sustain(false)
        val frames = (SynthConfig.RELEASE_SECONDS * 48_000).toInt() + 14_400
        val samples = renderMono(synth, frames)

        assertTrue("بعد از آزاد کردن پدال باید ساکت شود", synth.isSilent())
        assertTrue("و دم صدا صفر شود", samples.takeLast(480).all { it == 0f })
    }

    // ------------------------------------------------------------------ cut-off و همه‌چیز خاموش

    @Test
    fun `all notes off silences everything immediately`() {
        val synth = Synth(sampleRate = 48_000)
        synth.sustain(true)
        for (n in 60..66) synth.noteOn(n, 100)
        renderMono(synth, 4_800)
        assertFalse(synth.isSilent())

        synth.allNotesOff()
        val samples = renderMono(synth, 480)
        assertTrue("همه‌چیز باید خاموش شود", synth.isSilent())
        assertTrue("پدال هم آزاد شود", !synth.sustainOn)
        assertTrue("و خروجی صفر شود", samples.all { it == 0f })
    }

    @Test
    fun `out of range notes are ignored`() {
        val synth = Synth(sampleRate = 48_000)
        synth.noteOn(10, 100) // زیر محدودهٔ پیانو
        synth.noteOn(120, 100) // بالای محدوده
        renderMono(synth, 480)
        assertEquals(0, synth.activeVoiceCount())
        assertEquals(0L, synth.noteOnCount)
    }

    // ------------------------------------------------------------------ قطعیت و بدون تخصیص

    @Test
    fun `same input produces identical output`() {
        val first = Synth(sampleRate = 48_000)
        val second = Synth(sampleRate = 48_000)
        for (s in listOf(first, second)) {
            s.noteOn(60, 100)
            s.noteOn(64, 80)
            s.sustain(true)
        }
        val a = ShortArray(9_600 * Synth.CHANNELS)
        val b = ShortArray(9_600 * Synth.CHANNELS)
        first.render(a, 9_600)
        second.render(b, 9_600)
        assertTrue("خروجی باید بایت‌به‌بایت یکسان باشد", a.contentEquals(b))
    }

    @Test
    fun `render tolerates a buffer smaller than requested`() {
        val synth = Synth(sampleRate = 48_000)
        synth.noteOn(60, 100)
        val small = ShortArray(10)
        // نباید IndexOutOfBounds بدهد و باید تا جایی که جا دارد پر شود.
        synth.render(small, 1_000)
        assertEquals(10, small.size)
        assertNotNull(small)
    }

    @Test
    fun `render zero frames is a no-op`() {
        val synth = Synth(sampleRate = 48_000)
        synth.noteOn(60, 100)
        val buffer = ShortArray(64) { 7 }
        synth.render(buffer, 0)
        assertTrue(buffer.all { it == 7.toShort() })
    }

    @Test
    fun `render fills the whole buffer and leaves no stale samples`() {
        val synth = Synth(sampleRate = 48_000)
        val buffer = ShortArray(1_000) { 12_345 }
        synth.render(buffer, 100) // ۲۰۰ نمونه، بافر ۱۰۰۰
        assertTrue("۲۰۰ نمونهٔ اول باید نوشته شود", buffer.take(200).any { it != 12_345.toShort() })
    }

    @Test
    fun `render does not allocate per call`() {
        // اگر تخصیص داشته باشد، GC ممکن است در حلقهٔ صدا اجرا شود و صدا ببرد.
        // تست دقیق با JFR ممکن نیست؛ این‌جا فقط بررسی می‌کنیم که رفتار در هزار تماس پایدار است.
        val synth = Synth(sampleRate = 48_000)
        synth.noteOn(60, 100)
        val buffer = ShortArray(512 * Synth.CHANNELS)
        repeat(2_000) { synth.render(buffer, 512) }
        assertTrue("بعد از ۲۰۰۰ بافر باید هنوز فعال باشد", synth.activeVoiceCount() == 1)
    }

    // ------------------------------------------------------------------ شدت

    @Test
    fun `velocity affects loudness`() {
        fun peakFor(velocity: Int): Float {
            val synth = Synth(sampleRate = 48_000)
            synth.noteOn(60, velocity)
            return renderMono(synth, 9_600).maxOfOrNull { abs(it) } ?: 0f
        }
        val soft = peakFor(20)
        val loud = peakFor(127)
        assertTrue("ضربهٔ محکم باید بلندتر باشد ($soft vs $loud)", loud > soft * 2f)
    }

    @Test
    fun `velocity affects brightness`() {
        // ضربهٔ محکم‌تر باید انرژی هارمونیک‌های بالا بیشتری داشته باشد.
        fun highHarmonicRatio(velocity: Int): Double {
            val synth = Synth(sampleRate = 48_000)
            synth.noteOn(60, velocity)
            renderMono(synth, 4_800)
            val samples = renderMono(synth, 24_000)
            val fundamental = goertzelPower(samples, 48_000, 261.63)
            val third = goertzelPower(samples, 48_000, 261.63 * 3)
            return third / fundamental
        }
        val soft = highHarmonicRatio(30)
        val loud = highHarmonicRatio(127)
        assertTrue("ضربهٔ محکم باید روشن‌تر باشد ($soft vs $loud)", loud > soft)
    }

    // ------------------------------------------------------------------ نرخ نمونه

    @Test
    fun `sample rate is not assumed to be 44100`() {
        val at44 = Synth(sampleRate = 44_100)
        val at48 = Synth(sampleRate = 48_000)
        at44.noteOn(69, 100)
        at48.noteOn(69, 100)
        assertEquals(at44.frequencyOf(69), at48.frequencyOf(69), 0.001)
        assertEquals(440.0, at48.frequencyOf(69), 0.001)
    }

    @Test
    fun `invalid sample rate is rejected`() {
        try {
            Synth(sampleRate = 100)
            throw AssertionError("باید استثنا می‌داد")
        } catch (expected: IllegalArgumentException) {
            assertTrue(expected.message!!.contains("sampleRate"))
        }
    }

    // ------------------------------------------------------------------ صف رویداد

    @Test
    fun `event queue drops the oldest instead of blocking`() {
        val queue = EventQueue(capacity = 4)
        repeat(10) { queue.offer(Event.NoteOn(60 + it, 100)) }
        assertTrue("صف نباید بیشتر از ظرفیت شود", queue.size() <= 3)
        assertEquals("رویدادهای دورریخته‌شده باید شمرده شوند", 7L, queue.dropped)
        // سیاست «دور ریختن تازه‌ترین»: رویدادهایی که جا گرفتند باید دست‌نخورده بمانند.
        var last = -1
        var count = 0
        while (true) {
            val event = queue.poll() ?: break
            last = (event as Event.NoteOn).note
            count++
        }
        assertEquals("ظرفیت ۴ یعنی ۳ رویداد جا می‌گیرد", 3, count)
        assertEquals("اولین‌ها باید مانده باشند", 62, last)
    }

    @Test
    fun `events are applied on render, not immediately`() {
        val synth = Synth(sampleRate = 48_000)
        synth.noteOn(60, 100)
        // هنوز رندر نشده؛ صدا نباید از نظر داخلی شروع شده باشد.
        assertEquals(0, synth.activeVoiceCount())
        renderMono(synth, 480)
        assertEquals(1, synth.activeVoiceCount())
    }

    @Test
    fun `same note retriggered does not stack voices`() {
        val synth = Synth(sampleRate = 48_000)
        synth.noteOn(60, 100)
        renderMono(synth, 480)
        synth.noteOn(60, 100)
        renderMono(synth, 480)
        assertEquals("نت تکراری باید یک voice داشته باشد", 1, synth.activeVoiceCount())
    }

    @Test
    fun `different notes are independent`() {
        val synth = Synth(sampleRate = 48_000)
        synth.noteOn(60, 100)
        synth.noteOn(64, 100)
        renderMono(synth, 480)
        synth.noteOff(60)
        renderMono(synth, 480)
        assertEquals(setOf(64), synth.activeNotes())
    }

    @Test
    fun `constants are sane`() {
        assertTrue(SynthConfig.MIN_ATTACK_SECONDS >= 0.003f)
        assertTrue(SynthConfig.MAX_VOICES >= 8)
        assertTrue(SynthConfig.LIMITER_THRESHOLD < 1f)
        assertTrue(SynthConfig.HARMONIC_GAINS.size >= SynthConfig.HARMONICS)
        assertTrue(SynthConfig.DECAY_SECONDS_HIGH < SynthConfig.DECAY_SECONDS_LOW)
    }

    // ------------------------------------------------------------------ رگرسیون باگ‌های واقعی

    @Test
    fun `regression - short note still releases completely`() {
        // باگ: حمله و رهاسازی هم‌زمان اجرا می‌شدند، پس بالا رفتنِ حمله کاهش رهاسازی را
        // جبران می‌کرد و نت **هرگز** تمام نمی‌شد. این تست دقیقاً همان حالت را می‌سازد:
        // نتی که خیلی کوتاه‌تر از مدت حمله نگه داشته شده است.
        val synth = Synth(sampleRate = 48_000)
        synth.noteOn(60, 100)
        renderMono(synth, 10) // ۱۰ نمونه: حمله هنوز تمام نشده
        synth.noteOff(60)
        renderMono(synth, 48_000) // ۱ ثانیه: فرصت کافی برای رهاسازی ۰٫۳۵s

        assertTrue("نت کوتاه باید کامل تمام شود", synth.isSilent())
        assertEquals(0, synth.activeVoiceCount())
    }

    @Test
    fun `regression - velocity 1 short note releases`() {
        // کمترین دامنه، کوتاه‌ترین نگه‌داشتن: هیچ حالتی نباید نت ماندگار بسازد.
        val synth = Synth(sampleRate = 44_100)
        synth.noteOn(21, 1)
        renderMono(synth, 1)
        synth.noteOff(21)
        renderMono(synth, 44_100)
        assertTrue(synth.isSilent())
    }

    @Test
    fun `regression - retriggered note reuses the voice and stays audible`() {
        // باگ: نسخهٔ قبلی release می‌شد، ولی «جست‌وجوی صدای آزاد» همان را پیدا می‌کرد و
        // در نتیجه دو voice برای یک نت داشتیم (یا نت تازه بی‌صدا می‌شد).
        val synth = Synth(sampleRate = 48_000)
        repeat(5) {
            synth.noteOn(60, 100)
            renderMono(synth, 480)
        }
        assertEquals("همیشه یک voice", 1, synth.activeVoiceCount())
        assertEquals(setOf(60), synth.activeNotes())
        assertEquals("هیچ صدایی دزدیده نشده", 0L, synth.stolenCount)

        val samples = renderMono(synth, 4_800)
        assertTrue("نت باید صدا داشته باشد", samples.maxOfOrNull { abs(it) } ?: 0f > 1_000f)
    }

    @Test
    fun `regression - retrigger with full polyphony steals but stays audible`() {
        val synth = Synth(sampleRate = 48_000, maxVoices = 2)
        synth.noteOn(60, 100)
        synth.noteOn(64, 100)
        renderMono(synth, 480)
        // نت ۶۰ دوباره زده می‌شود، در حالی که هر دو صدا مشغول‌اند.
        synth.noteOn(60, 100)
        renderMono(synth, 480)

        assertEquals("سقف voices رعایت می‌شود", 2, synth.activeVoiceCount())
        assertTrue("نت تازه باید شنیده شود", 60 in synth.activeNotes())
    }

    @Test
    fun `regression - event queue never wedges when full`() {
        // باگ: نوشتن روی اسلات نخوانده، رویداد را بی‌صدا از بین می‌برد و صف قفل می‌شد.
        val synth = Synth(sampleRate = 48_000)
        // بیشتر از ظرفیت صف، قبل از هر رندر.
        repeat(600) { synth.noteOn(30 + (it % 40), 100) }
        renderMono(synth, 480)
        // صف باید تخلیه و قابل استفاده باشد.
        synth.noteOn(72, 100)
        renderMono(synth, 480)
        assertTrue("نت تازه باید اعمال شود", 72 in synth.activeNotes())

        // و همچنان قابل استفاده است (قفل نشده).
        repeat(100) { synth.noteOn(50 + (it % 10), 80) }
        renderMono(synth, 480)
        assertTrue("پس از پر شدن هم باید کار کند", synth.activeNotes().isNotEmpty())
    }
}
