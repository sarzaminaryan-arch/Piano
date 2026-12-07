package com.mohamadrezalak.pianoaudio.synth

import com.mohamadrezalak.pianomusic.NoteOutput

/**
 * synth نرم‌افزاری پیانو — **خالص JVM**، بدون هیچ ایمپورت اندرویدی.
 *
 * ## قرارداد
 *
 * - [render] تنها راه تولید صدا است: `buffer` را از `frames` نمونهٔ ۱۶ بیتی **استریو**
 *   پر می‌کند. هیچ تخصیص حافظه‌ای در این متد نیست (آرایه‌ها در سازنده ساخته می‌شوند).
 * - نرخ نمونه در سازنده گرفته می‌شود و **هرگز ۴۴۱۰۰ فرض نمی‌شود**؛ روی گوشی معمولاً
 *   ۴۸۰۰۰ است. فرکانس‌ها همیشه بر همان نرخ حساب می‌شوند.
 * - همگام نیست (بدون `synchronized`) تا حلقهٔ صدا هیچ‌وقت منتظر نماند. رویدادها از راه
 *   صف تک‌نویسنده/تک‌خواننده ([lockFree]) تحویل داده می‌شوند.
 *
 * ## صدا
 *
 * چند هارمونیک سینوسی با میرایی مستقل: هارمونیک‌های بالا سریع میرا می‌شوند و نت‌های
 * بلند سریع‌تر از نت‌های بم. شدت ضربه هم بلندی و هم روشنی را عوض می‌کند. پدال
 * نگه‌دارنده پشتیبانی می‌شود.
 *
 * ## ایمنی
 *
 * - ۱۶ صدا؛ با ۱۷امین نت، قدیمی‌ترین صدای در حال میرایی (یا در نبودش قدیمی‌ترین صدا)
 *   دزدیده می‌شود.
 * - limiter نرم روی خروجی، پس ۱۶ صدای هم‌زمان کلیپ نمی‌کنند.
 *
 * @param sampleRate نرخ نمونهٔ واقعی دستگاه، مثلاً `AudioTrack.getNativeOutputSampleRate`.
 */
class Synth(
    val sampleRate: Int = SynthConfig.FALLBACK_SAMPLE_RATE,
    maxVoices: Int = SynthConfig.MAX_VOICES,
) : NoteOutput {

    init {
        require(sampleRate in 8_000..192_000) { "sampleRate out of range: $sampleRate" }
        require(maxVoices in 1..128) { "maxVoices out of range: $maxVoices" }
    }

    private val voices = Array(maxVoices) { Voice() }
    private var startedCounter = 0L

    /** آیا پدال نگه‌دارنده پایین است. */
    var sustainOn: Boolean = false
        private set

    /** صدای در حال پخش. */
    private val sounding = HashSet<Int>()

    /** همهٔ نت‌هایی که کلیدشان پایین است (با پدال، ماندگار می‌مانند). */
    private val heldByPedal = HashSet<Int>()

    /** شمارنده‌ها برای عیب‌یابی و تست. */
    var stolenCount: Long = 0L
        private set
    var noteOnCount: Long = 0L
        private set
    var clippedSamples: Long = 0L
        private set

    // ------------------------------------------------------------------ NoteOutput

    /**
     * زدن نت. از هر تردی مجاز است — رویداد صف می‌شود و در [render] اعمال می‌گردد.
     */
    override fun noteOn(note: Int, velocity: Int) {
        if (note !in SynthConfig.LOWEST_NOTE..SynthConfig.HIGHEST_NOTE) return
        lockFree.offer(Event.NoteOn(note, velocity.coerceIn(1, 127)))
    }

    override fun noteOff(note: Int) {
        lockFree.offer(Event.NoteOff(note))
    }

    override fun sustain(on: Boolean) {
        lockFree.offer(Event.Sustain(on))
    }

    override fun allNotesOff() {
        lockFree.offer(Event.AllNotesOff)
    }

    // ------------------------------------------------------------------ render

    /**
     * `frames` نمونهٔ استریو ۱۶ بیتی تولید می‌کند.
     *
     * @param buffer باید حداقل `frames * CHANNELS` عضو داشته باشد. اگر کوچک‌تر باشد
     *   فقط تا جایی که جا دارد پر می‌شود (هرگز `IndexOutOfBounds`).
     */
    fun render(buffer: ShortArray, frames: Int) {
        if (frames <= 0) return
        applyPendingEvents()

        val stereoFrames = frames * CHANNELS
        val limit = minOf(stereoFrames, buffer.size)
        var i = 0
        while (i < limit) {
            val sample = renderFrame()
            buffer[i] = sample
            if (i + 1 < limit) buffer[i + 1] = sample
            i += CHANNELS
        }
        // اگر بافر از frames بزرگ‌تر بود، بقیه صفر می‌شود تا صدای کهنه نماند.
        while (i < buffer.size) {
            buffer[i] = 0
            i++
        }
    }

    /** یک نمونهٔ استریو (هر دو کانال یکسان) — بدون تخصیص. */
    private fun renderFrame(): Short {
        var mix = 0f
        var active = 0
        for (v in voices) {
            if (!v.isActive) continue
            active++
            mix += v.nextSample()
        }
        if (active == 0) return 0
        return toPcm16(mix * SynthConfig.MASTER_GAIN)
    }

    /**
     * limiter نرم + تبدیل به ۱۶ بیت.
     *
     * چرا نرم و نه فقط clip: clip کردن سخت هارمونیک‌های ناخواسته (اعوجاج) تولید می‌کند
     * که با صدای پیانو غریبه است. این‌جا بالای آستانه فشرده می‌شود تا هرگز به سقف نرسد.
     *
     * فشرده‌سازی **یکنوا** و پیوسته است: `out = T + H·(1 − e^−(x−T)/H)` که در `x = T`
     * به `T` می‌رسد و به‌سمت `1` میل می‌کند ولی هرگز از آن نمی‌گذرد — پس هیچ شکستگی
     * در موج (و هیچ کلیک) ایجاد نمی‌شود.
     */
    internal fun toPcm16(value: Float): Short {
        val sign = if (value < 0f) -1f else 1f
        val magnitude = if (value < 0f) -value else value
        val limited = if (magnitude <= SynthConfig.LIMITER_THRESHOLD) {
            magnitude
        } else {
            // فشرده‌سازی یکنوا و پیوسته: در آستانه به T می‌رسد و به‌سمت MAX_OUTPUT میل
            // می‌کند ولی هرگز به آن نمی‌رسد.
            val headroom = SynthConfig.MAX_OUTPUT - SynthConfig.LIMITER_THRESHOLD
            SynthConfig.LIMITER_THRESHOLD +
                headroom * (1f - kotlin.math.exp(-(magnitude - SynthConfig.LIMITER_THRESHOLD) / headroom))
        }
        return (sign * limited * PCM_MAX).toInt().toShort()
    }

    // ------------------------------------------------------------------ رویدادها

    /** صف بدون قفل، یک نویسنده و یک خواننده. */
    private val lockFree = EventQueue(CAPACITY)

    private fun applyPendingEvents() {
        var event = lockFree.poll()
        while (event != null) {
            when (event) {
                is Event.NoteOn -> startNote(event.note, event.velocity)
                is Event.NoteOff -> releaseNote(event.note)
                is Event.Sustain -> applySustain(event.on)
                Event.AllNotesOff -> killAll()
            }
            event = lockFree.poll()
        }
    }

    private fun startNote(note: Int, velocity: Int) {
        noteOnCount++
        // اگر همان نت دوباره زده شد، نسخهٔ قبلی آزاد می‌شود (نه کشته) تا کلیک ندهد.
        val retriggered = voices.firstOrNull { it.isActive && it.note == note }
        retriggered?.release()

        // صدای آزاد لازم است — ولی همان نتی که همین حالا رها کردیم حساب نیست، وگرنه
        // نت تازه بی‌صدا می‌ماند. (باگ واقعی: «نت تکراری دو voice می‌ساخت».)
        val free = voices.firstOrNull { !it.isActive || it === retriggered }
        // ترتیب مهم: صدا انتخاب/دزدیده می‌شود، **بعد** شمارنده جلو می‌رود. اگر برعکس
        // بود، صدای دزدیده‌شده با شمارندهٔ نهایی دوباره start می‌شد و «قدیمی‌ترین»
        // بودنش از دست می‌رفت.
        val voice = free ?: steal(excluding = note)
        voice.start(
            note = note,
            velocity = velocity,
            sampleRate = sampleRate,
            startedAt = ++startedCounter,
            releaseSeconds = releaseSecondsFor(note),
        )
        sounding.add(note)
        heldByPedal.remove(note)
    }

    /**
     * دزدیدن صدا: اول قدیمی‌ترین صدای **در حال میرایی** (کم‌ضررترین)، وگرنه قدیمی‌ترین
     * صدای فعال. انتخاب عمدی است: دزدیدن نتی که کاربر رهایش کرده تقریباً شنیده نمی‌شود.
     */
    private fun steal(excluding: Int = -1): Voice {
        stolenCount++
        val candidates = voices.filter { it.isActive && it.note != excluding }
        val releasing = candidates.filter { !it.keyDown }.minByOrNull { it.startedAt }
        val victim = releasing
            ?: candidates.minByOrNull { it.startedAt }
            ?: voices.firstOrNull { !it.isActive }
            ?: voices[0]
        sounding.remove(victim.note)
        victim.kill()
        return victim
    }

    private fun releaseNote(note: Int) {
        if (sustainOn) {
            // پدال پایین است: نت همچنان صدا می‌دهد و بعداً با آزاد شدن پدال محو می‌شود.
            heldByPedal.add(note)
            return
        }
        voices.firstOrNull { it.isActive && it.note == note }?.release()
        sounding.remove(note)
        heldByPedal.remove(note)
    }

    private fun applySustain(on: Boolean) {
        if (sustainOn == on) return
        sustainOn = on
        if (!on) {
            // پدال آزاد شد: همهٔ نت‌هایی که فقط با پدال نگه داشته شده‌اند محو می‌شوند.
            for (voice in voices) {
                if (voice.isActive && voice.note in heldByPedal) {
                    voice.release()
                    sounding.remove(voice.note)
                }
            }
            heldByPedal.clear()
        }
    }

    private fun killAll() {
        for (voice in voices) voice.kill()
        sounding.clear()
        heldByPedal.clear()
        sustainOn = false
    }

    /** مدت محو شدن؛ نت‌های بالا کوتاه‌تر (چون خیلی سریع میرا می‌شوند و شنیده نمی‌شوند). */
    private fun releaseSecondsFor(note: Int): Float =
        if (note >= 84) SynthConfig.RELEASE_SECONDS_HIGH else SynthConfig.RELEASE_SECONDS

    // ------------------------------------------------------------------ وضعیت

    /** نت‌هایی که الان صدا دارند. */
    fun activeNotes(): Set<Int> = sounding.toSet()

    /** تعداد صداهای در حال پخش. */
    fun activeVoiceCount(): Int = voices.count { it.isActive }

    /** آیا هیچ صدایی پخش نمی‌شود؟ (برای توقف AudioTrack پس از سکوت) */
    fun isSilent(): Boolean = voices.none { it.isActive }

    /** فرکانس پایهٔ یک نت (هرتز). مستقل از نرخ نمونه — همان فرمول موسیقی. */
    fun frequencyOf(note: Int): Double = midiToFrequency(note)

    companion object {
        const val CHANNELS = 2

        /** سقف دامنهٔ ۱۶ بیتی؛ `Short.MAX_VALUE` (۳۲۷۶۷) نه، چون رزرو یک واحد از کلیپ جلوگیری می‌کند. */
        const val PCM_MAX = 32_766f

        private const val CAPACITY = 256

        fun midiToFrequency(note: Int): Double = 440.0 * Math.pow(2.0, (note - 69) / 12.0)
    }
}
