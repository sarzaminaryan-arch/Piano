package com.mohamadrezalak.pianomusic

/**
 * مقصدی که صدا به آن می‌رود.
 *
 * - [PIANO]: پیانوی واقعی وصل است و پورت ورودی‌اش سالم است؛ صدا را خودِ پیانو می‌سازد.
 * - [SYNTH]: synth داخلی اپ (وقتی پیانو نیست، یا پورت فرستادن خراب است).
 */
enum class OutputTarget { PIANO, SYNTH }

/**
 * انتخاب مقصد صدا + جلوگیری از «صدای دوبل».
 *
 * ## قاعده‌ها
 *
 * ۱. اگر پیانو وصل است **و** پورت ورودی‌اش سالم است → مقصد پیانو است.
 * ۲. اگرچه پیانو وصل است ولی پورت ورودی خراب است → مقصد synth است. دلیل: نمی‌توانیم
 *    به پیانو فرمان بدهیم، پس اگر synth هم خاموش باشد کاربر هیچ صدایی از نت‌های
 *    برنامه (هایلایت شنیدنی، تمرین راهنما) نمی‌شنود.
 * ۳. اگر پیانو نیست → synth.
 * ۴. **بدون صدای دوبل:** نتی که خودِ کاربر روی پیانو می‌زند (`NoteSource.PIANO`)
 *    هیچ‌وقت روی synth هم پخش نمی‌شود، مگر کاربر صریحاً تنظیم
 *    «پخش صدای synth هم‌زمان» را روشن کند.
 * ۵. **هنگام تغییر مسیر** نت‌های فعال مسیر قبلی با `allNotesOff` پاک می‌شوند؛ وگرنه
 *    نت‌هایی که روی پیانو نگه داشته شده‌اند «روح» می‌مانند و تا ابد صدا می‌دهند.
 *
 * این کلاس خالص است (نه اندروید، نه ترد) تا در CI تست شود. فراخوانی متدهایش از یک
 * ترد (معمولاً UI) انجام می‌شود و حالت درونی ساده است.
 *
 * @param piano خروجی پیانوی واقعی؛ `null` اگر پیانو وصل نیست.
 * @param synth خروجی synth داخلی؛ `null` اگر صدا هنوز ساخته نشده یا خراب شده.
 */
class OutputRouter(
    private val piano: NoteOutput?,
    private val synth: NoteOutput?,
    /**
     * آیا صدا از synth هم پخش شود حتی وقتی پیانو سالم است؟
     * پیش‌فرض **خاموش** است تا صدای دوبل پیش نیاید.
     */
    private var synthDuplicatesPiano: Boolean = false,
) {

    private var target: OutputTarget = OutputTarget.SYNTH

    /**
     * آیا پورت ورودی پیانو (مسیر فرستادن نت به آن) سالم است؟
     *
     * `PianoConnectionManager` بعد از باز کردن پورت، مقدار درست را می‌دهد. تا وقتی
     * `true` نشود، مقصد synth می‌ماند.
     */
    var pianoInputHealthy: Boolean = false
        private set

    private var pianoConnected: Boolean = false

    /** نت‌هایی که از راه این روتر روشن شده‌اند (برای `allNotesOff` هنگام تغییر مسیر). */
    private val activeNotes = LinkedHashSet<Int>()

    /** آخرین تغییر مسیر — برای لاگ عیب‌یابی. */
    var lastSwitch: String = "initial"
        private set

    /** نت‌های منبع پیانو که در حالت هم‌زمان‌پخش روی synth هم روشن شده‌اند. */
    private val synthMirrored = HashSet<Int>()

    /** مقصد فعلی. */
    fun currentTarget(): OutputTarget = target

    /**
     * آیا این نت الان روی synth صدا دارد؟ (برای رها کردن دقیق در حالت هم‌زمان‌پخش)
     *
     * بدون این، در حالت «پخش هم‌زمان» اگر کاربر تنظیم را وسط نواختن خاموش کند،
     * `noteOff` روی synth اجرا نمی‌شود و نت روی synth تا ابد معلق می‌ماند.
     */
    fun isMirroredOnSynth(note: Int): Boolean = note in synthMirrored

    /**
     * وضعیت اتصال پیانو را به روتر می‌گوید. اگر مقصد باید عوض شود، همان لحظه عوض
     * می‌شود و نت‌های معلق مسیر قبلی پاک می‌شوند.
     *
     * @return `true` اگر مقصد عوض شد.
     */
    fun setPianoState(connected: Boolean, inputHealthy: Boolean): Boolean {
        pianoConnected = connected
        pianoInputHealthy = connected && inputHealthy
        return recomputeTarget()
    }

    /** تنظیم «پخش صدای synth هم‌زمان». */
    fun setSynthDuplicatesPiano(enabled: Boolean): Boolean {
        if (synthDuplicatesPiano == enabled) return false
        synthDuplicatesPiano = enabled
        return recomputeTarget()
    }

    /** مقصد را بر اساس وضعیت فعلی حساب می‌کند (خالص — بدون عارضهٔ جانبی). */
    fun resolveTarget(): OutputTarget =
        if (pianoConnected && pianoInputHealthy && piano != null) OutputTarget.PIANO
        else OutputTarget.SYNTH

    private fun recomputeTarget(): Boolean {
        val next = resolveTarget()
        if (next == target) return false
        val previous = target
        // نت‌های معلق مسیر قبلی باید پاک شوند، وگرنه روی پیانو «روح» می‌مانند.
        releaseAll()
        target = next
        lastSwitch = "${previous.name} → ${next.name} (piano=$pianoConnected input=$pianoInputHealthy)"
        return true
    }

    // ------------------------------------------------------------------ پخش

    /**
     * آیا این نت باید از روتر **به مقصد فعلی** فرستاده شود؟
     *
     * ⚠️ نکتهٔ مهم (باگ واقعی که تست گرفت): نتی که از پیانو می‌آید (`NoteSource.PIANO`)
     * هرگز نباید به پیانو **فرستاده** شود. پیانو خودش آن نت را صدا داده است؛ فرستادنش
     * به پیانو یعنی «نت دوبار زده می‌شود» — یک صدای دوبل واقعی و شنیدنی.
     *
     * پس برای منبع پیانو:
     * - مقصد پیانو: هیچ کاری لازم نیست (خود پیانو صدا می‌دهد).
     * - مقصد synth: باید پخش شود، چون پیانو نیست که صدا بدهد.
     * - «پخش هم‌زمان» روشن + مقصد پیانو: روی synth هم پخش می‌شود (تصمیم کاربر).
     */
    fun shouldPlayFor(source: NoteSource): Boolean = when (source) {
        // پیانو: فقط وقتی خودش صدا نمی‌دهد، یا کاربر هم‌زمان‌پخش خواسته.
        NoteSource.PIANO -> target == OutputTarget.SYNTH || synthDuplicatesPiano
        NoteSource.SCREEN, NoteSource.MIC -> true
    }

    /**
     * زدن نت از راه مقصد فعلی.
     *
     * سه مسیر ممکن:
     * ۱. نت از پیانو + مقصد پیانو → **هیچ کاری**: خود پیانو صدا داده است. (این‌جا
     *    فرستادن به پیانو صدای دوبل می‌سازد — همان باگی که تست گرفت.)
     * ۲. نت از پیانو + هم‌زمان‌پخش روشن + مقصد پیانو → فقط روی **synth**.
     * ۳. بقیه → مقصد فعلی.
     */
    fun noteOn(note: Int, velocity: Int, source: NoteSource = NoteSource.SCREEN) {
        if (!shouldPlayFor(source)) return
        activeNotes.add(note)

        if (source == NoteSource.PIANO) {
            if (target == OutputTarget.PIANO) {
                // مسیر ۲: خود پیانو صدا داده؛ فقط synth اضافه می‌شود.
                synthMirrored.add(note)
                synth?.noteOn(note, velocity)
            } else {
                // مسیر ۳: پیانو نیست (یا پورتش خراب است)، پس synth باید صدا بدهد.
                synth?.noteOn(note, velocity)
            }
            return
        }
        sinkFor(target)?.noteOn(note, velocity)
    }

    /**
     * رها کردن نت.
     *
     * تفاوت عمدی با [noteOn]: رها کردن **همیشه** به مقصد فرستاده می‌شود، حتی اگر
     * `noteOn` بلعیده شده باشد. اگر این‌جا هم شرط بگذاریم، نتی که روی پیانو نگه داشته
     * شده تا ابد صدا می‌دهد — همان «نت ماندگار» که در محافظ پژواک هم با آن درگیر بودیم.
     */
    fun noteOff(note: Int, source: NoteSource = NoteSource.SCREEN) {
        activeNotes.remove(note)

        // نت منبع پیانو: هرگز به پیانو فرستاده نمی‌شود (نه زدن، نه رها کردن) — پیانو
        // خودش می‌داند کِی رها شد. فقط اگر روی synth روشن شده بود، همان را رها می‌کنیم.
        if (source == NoteSource.PIANO) {
            if (synthMirrored.remove(note)) synth?.noteOff(note)
            return
        }

        sinkFor(target)?.noteOff(note)
    }

    fun sustain(on: Boolean) {
        sinkFor(target)?.sustain(on)
    }

    /** همهٔ نت‌ها را خاموش می‌کند (پدال هم آزاد می‌شود). */
    fun releaseAll() {
        val hadMirrored = synthMirrored.isNotEmpty()
        synthMirrored.clear()
        activeNotes.clear()
        sinkFor(target)?.allNotesOff()
        // هر نتی که روی synth روشن شده بود باید همان‌جا هم پاک شود.
        if (hadMirrored) synth?.allNotesOff()
    }

    /** نت‌هایی که از راه این روتر روشن‌اند (تست/عیب‌یابی). */
    fun activeNotes(): Set<Int> = activeNotes.toSet()

    private fun sinkFor(target: OutputTarget): NoteOutput? = when (target) {
        OutputTarget.PIANO -> piano
        OutputTarget.SYNTH -> synth
    }
}
