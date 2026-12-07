package com.mohamadrezalak.pianoaudio.synth

import kotlin.math.pow
import kotlin.math.sin

/**
 * یک «صدا» (voice) — یعنی یک نت در حال پخش.
 *
 * همهٔ محاسبه‌ها روی `Float` انجام می‌شود و **هیچ تخصیص حافظه‌ای** در مسیر پخش ندارد:
 * آرایه‌های فاز و دامنه در سازنده ساخته می‌شوند و بعد فقط مقدارشان عوض می‌شود.
 *
 * شکل موج: چند هارمونیک سینوسی با فاز مستقل. جمع سینوس‌ها انتخاب عمدی است، نه نمونه‌گیری
 * از یک جدول: جدول یعنی درون‌یابی در هر نمونه و کلیک در مرزها.
 *
 * دو حالت نگه‌داشتن:
 * - کلید هنوز پایین است → `keyDown = true`
 * - کلید رها شد → `keyDown = false` و پوش به‌سمت صفر می‌رود
 *
 * پدال نگه‌دارنده در سطح [Synth] اعمال می‌شود، نه این‌جا.
 */
internal class Voice {

    var note: Int = -1
        private set

    /** فرکانس پایه (هرتز) — با نرخ نمونهٔ واقعی دستگاه حساب می‌شود. */
    private var frequency = 0f

    /** گام فاز هر هارمونیک در هر نمونه (رادیان). */
    private val phaseStep = FloatArray(SynthConfig.HARMONICS)

    /** فاز فعلی هر هارمونیک. */
    private val phase = FloatArray(SynthConfig.HARMONICS)

    /** ضریب میرایی هر هارمونیک در هر نمونه. */
    private val decayFactor = FloatArray(SynthConfig.HARMONICS)

    /** دامنهٔ جاری هر هارمونیک. */
    private val amplitude = FloatArray(SynthConfig.HARMONICS)

    /** کلید پایین است؟ (یا پدال نگه داشته) */
    var keyDown = false
        private set

    /** در حال پخش است (حتی اگر کلید رها شده باشد). */
    var isActive = false
        private set

    /** شمارهٔ ترتیب شروع — برای voice stealing «قدیمی‌ترین». */
    var startedAt: Long = 0
        private set

    /** پوش حمله/رهاسازی؛ همیشه در ۰..۱ است. */
    private var envelope = 0f
    private var attackStep = 0f
    private var releaseStep = 0f

    fun currentFrequency(): Float = frequency

    /** بلندی نمونهٔ آخر (برای تست) — بدون تغییر وضعیت. */
    fun amplitudeOf(harmonic: Int): Float = amplitude[harmonic]

    /**
     * نت را از نو شروع می‌کند.
     *
     * @param sampleRate نرخ نمونهٔ واقعی دستگاه (`AudioTrack.getNativeOutputSampleRate`)
     * @param releaseSeconds مدت محو شدن؛ برای نت‌های بالا کوتاه‌تر
     */
    fun start(
        note: Int,
        velocity: Int,
        sampleRate: Int,
        startedAt: Long,
        releaseSeconds: Float,
    ) {
        this.note = note
        this.startedAt = startedAt
        this.keyDown = true
        this.isActive = true

        frequency = Synth.midiToFrequency(note).toFloat()
        val nyquist = sampleRate / 2f
        val vel = velocity.coerceIn(1, 127) / 127f

        // شدت هم بلندی و هم «روشنی» صدا را عوض می‌کند: ضربهٔ محکم‌تر یعنی
        // هارمونیک‌های بالا بیشتر شنیده می‌شوند.
        val brightness = 0.45f + 0.55f * vel
        val baseAmplitude = 0.45f * vel

        for (h in 0 until SynthConfig.HARMONICS) {
            val harmonicNumber = h + 1
            val freq = frequency * harmonicNumber
            // هارمونیکی که از نایکوئیست بگذرد alias می‌دهد؛ حذفش می‌کنیم.
            val allowed = freq < nyquist * 0.94f
            phaseStep[h] = if (allowed) {
                val detune = detuneFactor(harmonicNumber)
                (TWO_PI * freq * detune / sampleRate).toFloat()
            } else {
                0f
            }
            phase[h] = 0f
            amplitude[h] = if (allowed) {
                SynthConfig.HARMONIC_GAINS[h] * baseAmplitude * brightness.pow(h.toFloat())
            } else {
                0f
            }

            // میرایی: هارمونیک‌های بالا سریع‌تر میرا می‌شوند و نت‌های بلند سریع‌تر از بم.
            val decaySeconds = decaySecondsFor(note) / (1f + (harmonicNumber - 1) * 0.55f)
            val perSample = (1f / (decaySeconds * sampleRate)).coerceIn(1e-9f, 0.5f)
            decayFactor[h] = 1f - perSample
        }

        // حمله: حداقل ۳ms (بدون کلیک). دامنه از صفر بالا می‌رود.
        val attackSamples = (SynthConfig.ATTACK_SECONDS * sampleRate).toInt()
            .coerceAtLeast((SynthConfig.MIN_ATTACK_SECONDS * sampleRate).toInt())
        attackStep = 1f / attackSamples
        envelope = 0f

        // رهاسازی: از همان مقدار جاری تا صفر، در مدت داده‌شده.
        releaseStep = 1f / (releaseSeconds * sampleRate).coerceAtLeast(1f)
    }

    /** کلید رها شد؛ صدا با محو شدن تمام می‌شود. */
    fun release() {
        keyDown = false
    }

    /** بدون محو شدن، فوراً خاموش (برای allNotesOff و voice stealing). */
    fun kill() {
        keyDown = false
        isActive = false
        note = -1
        envelope = 0f
        for (h in 0 until SynthConfig.HARMONICS) amplitude[h] = 0f
    }

    /**
     * یک نمونه اضافه می‌کند و مقدارش را برمی‌گرداند.
     *
     * **بدون تخصیص حافظه، بدون قفل** — این متد در حلقهٔ صدا صدا زده می‌شود.
     */
    fun nextSample(): Float {
        if (!isActive) return 0f

        // پوش: **یا** حمله **یا** رهاسازی — هرگز هم‌زمان.
        //
        // باگ واقعی که تست‌ها گرفتند: اگر حمله و رهاسازی هر دو اجرا شوند، بالا رفتن
        // حمله، کاهش رهاسازی را جبران می‌کند و نت هرگز صفر نمی‌شود (نت ماندگار).
        // با یک نت کوتاه، پوش هیچ‌وقت به ۱ نمی‌رسد، پس شرط `envelope < 1f` همیشه
        // درست می‌ماند. حالا وقتی کلید رها شد، حمله کاملاً متوقف می‌شود.
        if (!keyDown) {
            envelope -= releaseStep
            if (envelope <= 0f) {
                // پوش به صفر رسید: صدا تمام. «نمونهٔ صفر» برمی‌گردانیم تا پرش نباشد.
                envelope = 0f
                isActive = false
                note = -1
                for (h in 0 until SynthConfig.HARMONICS) amplitude[h] = 0f
                return 0f
            }
        } else if (envelope < 1f) {
            // حمله فقط وقتی کلید پایین است.
            envelope += attackStep
            if (envelope > 1f) envelope = 1f
        }

        var sum = 0f
        for (h in 0 until SynthConfig.HARMONICS) {
            val step = phaseStep[h]
            if (step == 0f) continue
            var p = phase[h] + step
            if (p >= TWO_PI) p -= TWO_PI
            phase[h] = p
            sum += sin(p) * amplitude[h]
            amplitude[h] *= decayFactor[h]
        }
        return sum * envelope
    }

    /** تاریخچهٔ «سِنت» کوچک برای هر هارمونیک تا صدا خشک نباشد. */
    private fun detuneFactor(harmonic: Int): Float =
        1f + (if (harmonic % 2 == 0) 1f else -1f) * (SynthConfig.DETUNE_CENTS / 1200f) * harmonic

    /**
     * نت‌های بالا سریع‌تر میرا می‌شوند (مثل پیانوی واقعی).
     *
     * منحنی نمایی است، نه خطی: تفاوت محسوس بین اکتاو ۵ و ۶ بیشتر از بین ۱ و ۲ است.
     */
    private fun decaySecondsFor(note: Int): Float {
        val t = ((note - SynthConfig.LOWEST_NOTE).toFloat() /
            (SynthConfig.HIGHEST_NOTE - SynthConfig.LOWEST_NOTE)).coerceIn(0f, 1f)
        val curved = t * t
        return SynthConfig.DECAY_SECONDS_LOW +
            (SynthConfig.DECAY_SECONDS_HIGH - SynthConfig.DECAY_SECONDS_LOW) * curved
    }

    private companion object {
        const val TWO_PI = (2.0 * Math.PI).toFloat()
    }
}
