package com.mohamadrezalak.pianolaxpartem.core.practice

/**
 * موتور تمرین «صبر کن تا بزنم» — **خالص و بدون اندروید** تا تست شود.
 *
 * قاعده:
 * - نت بعدی هایلایت می‌شود؛ اپ منتظر می‌ماند.
 * - اگر نت درست زده شد، یک قدم جلو می‌رود.
 * - اگر نت اشتباه زده شد، [ErrorLabel.WRONG_NOTE] ثبت می‌شود و **همان نت** منتظر می‌ماند.
 * - اگر بیش از [hesitationMillis] طول کشید، [ErrorLabel.HESITATION] ثبت می‌شود
 *   (فقط یک بار برای هر نت، وگرنه یک مکث طولانی هزار خطا می‌سازد).
 *
 * هیچ محدودیت زمانی سختی وجود ندارد و تمرین مسدود نمی‌شود — این نسخه برای یادگیری
 * اولیه است، نه سنجش.
 *
 * @param expected نت‌هایی که باید به ترتیب زده شوند.
 */
class PracticeEngine(
    val expected: List<Int>,
    /** بیش از این مدت انتظار روی یک نت = درنگ. */
    private val hesitationMillis: Long = DEFAULT_HESITATION_MS,
) {

    init {
        require(expected.isNotEmpty()) { "تمرین بدون نت معنی ندارد" }
    }

    /** شمارهٔ نتی که الان باید زده شود. */
    var position: Int = 0
        private set

    /** شمارهٔ نت انتظار‌رفته (برای هایلایت). */
    val currentNote: Int get() = expected[position.coerceAtMost(expected.lastIndex)]

    /** آیا تمرین تمام شده است؟ */
    val isFinished: Boolean get() = position >= expected.size

    /** تعداد ضربه‌های درست. */
    var correctHits: Int = 0
        private set

    /** تعداد ضربه‌های اشتباه. */
    var wrongHits: Int = 0
        private set

    /** خطاها به تفکیک نت (شمارهٔ نت → تعداد). */
    private val wrongByNote = mutableMapOf<Int, Int>()

    /** خطاها به تفکیک برچسب. */
    private val errorsByLabel = mutableMapOf<ErrorLabel, Int>()

    /** آیا برای نت فعلی «درنگ» ثبت شده؟ تا تکرار نشود. */
    private var hesitationRecordedForCurrent = false

    /** زمان شروع انتظار روی نت فعلی (میلی‌ثانیه، از ساعت تزریقی). */
    private var waitingSinceMs: Long = 0

    /**
     * تمرین را با زمان شروع آماده می‌کند.
     * جدا از سازنده است تا تست بتواند ساعت ساختگی بدهد.
     */
    fun start(nowMs: Long): PracticeEngine {
        waitingSinceMs = nowMs
        hesitationRecordedForCurrent = false
        return this
    }

    /**
     * یک ضربهٔ نت را می‌سنجد.
     *
     * @return نتیجهٔ این ضربه؛ `null` یعنی تمرین تمام شده و ضربه نادیده گرفته شد.
     */
    fun onNote(note: Int, nowMs: Long): HitResult? {
        if (isFinished) return null

        checkHesitation(nowMs)

        val expectedNote = expected[position]
        return if (note == expectedNote) {
            correctHits++
            position++
            // اگر تمرین تمام شد، منتظر چیزی نمی‌مانیم.
            if (!isFinished) {
                waitingSinceMs = nowMs
                hesitationRecordedForCurrent = false
            }
            HitResult(accepted = true, expectedNote = expectedNote, isFinished = isFinished)
        } else {
            wrongHits++
            wrongByNote[note] = (wrongByNote[note] ?: 0) + 1
            errorsByLabel[ErrorLabel.WRONG_NOTE] = (errorsByLabel[ErrorLabel.WRONG_NOTE] ?: 0) + 1
            // زمان انتظار صفر نمی‌شود: اشتباه، صبر کاربر را از بین نمی‌برد.
            HitResult(accepted = false, expectedNote = expectedNote, isFinished = false)
        }
    }

    /**
     * فقط زمان را جلو می‌برد و درنگ را ثبت می‌کند (بدون ضربه).
     * UI این را دوره‌ای صدا می‌زند تا اگر کاربر معطل کرد، ثبت شود.
     */
    fun tick(nowMs: Long) {
        if (!isFinished) checkHesitation(nowMs)
    }

    private fun checkHesitation(nowMs: Long) {
        if (hesitationRecordedForCurrent) return
        if (nowMs - waitingSinceMs < hesitationMillis) return
        hesitationRecordedForCurrent = true
        errorsByLabel[ErrorLabel.HESITATION] = (errorsByLabel[ErrorLabel.HESITATION] ?: 0) + 1
    }

    /** همهٔ خطاها به تفکیک نت — برای «سه نت پرخطا». */
    fun wrongNotes(): Map<Int, Int> = wrongByNote.toMap()

    fun labelCounts(): Map<ErrorLabel, Int> = errorsByLabel.toMap()

    /**
     * دقت: نسبت ضربه‌های درست به کل ضربه‌ها.
     *
     * تصمیم: «درنگ» در دقت حساب **نمی‌شود**، چون این نسخه سنجش ریتم ندارد و دقت باید
     * فقط دربارهٔ درست بودن نت باشد. درنگ در گزارش به‌صورت جداگانه و با دلیل عددی می‌آید.
     */
    fun accuracy(): Int {
        val total = correctHits + wrongHits
        if (total == 0) return 0
        return (correctHits * 100) / total
    }

    /** ۱ تا ۳ ستاره بر اساس دقت. */
    fun stars(): Int = starsFor(accuracy())

    /** خلاصهٔ پایان تمرین. */
    fun report(totalNotes: Int = expected.size): PracticeReport = PracticeReport(
        totalNotes = totalNotes,
        correctHits = correctHits,
        wrongHits = wrongHits,
        accuracy = accuracy(),
        stars = stars(),
        topWrongNotes = topWrongNotes(limit = 3),
        hesitationCount = errorsByLabel[ErrorLabel.HESITATION] ?: 0,
        wrongNoteKinds = wrongByNote.size,
    )

    /** سه نت پرخطا، از بیشترین خطا به کمترین (و با شمارهٔ نت به‌عنوان ترتیب دوم). */
    fun topWrongNotes(limit: Int = 3): List<NoteError> =
        wrongByNote.entries
            .sortedWith(compareByDescending<Map.Entry<Int, Int>> { it.value }.thenBy { it.key })
            .take(limit)
            .map { NoteError(note = it.key, count = it.value) }

    companion object {
        /** بیش از ۳ ثانیه انتظار روی یک نت = درنگ. */
        const val DEFAULT_HESITATION_MS = 3_000L

        /** آستانهٔ ستاره‌ها — یک‌جا و قابل تغییر. */
        const val STARS_THREE = 95
        const val STARS_TWO = 80

        fun starsFor(accuracy: Int): Int = when {
            accuracy >= STARS_THREE -> 3
            accuracy >= STARS_TWO -> 2
            accuracy > 0 -> 1
            else -> 0
        }
    }
}

/** نتیجهٔ یک ضربه. */
data class HitResult(
    val accepted: Boolean,
    val expectedNote: Int,
    val isFinished: Boolean,
)

/** یک نت پرخطا. */
data class NoteError(val note: Int, val count: Int)

/** خلاصهٔ پایان تمرین — ورودی گزارش و ذخیرهٔ پیشرفت. */
data class PracticeReport(
    val totalNotes: Int,
    val correctHits: Int,
    /** تعداد کل ضربه‌های اشتباه. */
    val wrongHits: Int,
    /** درصد ۰..۱۰۰. */
    val accuracy: Int,
    /** ۰..۳ */
    val stars: Int,
    /** حداکثر سه نت پرخطا. */
    val topWrongNotes: List<NoteError>,
    val hesitationCount: Int,
    /** تعداد نت‌های **مختلفی** که خطا داشته‌اند (نه تعداد خطاها). */
    val wrongNoteKinds: Int = topWrongNotes.size,
)
