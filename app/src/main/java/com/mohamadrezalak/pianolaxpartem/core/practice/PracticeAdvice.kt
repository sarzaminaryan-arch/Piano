package com.mohamadrezalak.pianolaxpartem.core.practice

import com.mohamadrezalak.pianolaxpartem.core.util.toFaDigits
import com.mohamadrezalak.pianomusic.NoteNameStyle
import com.mohamadrezalak.pianomusic.NoteNaming

/**
 * توصیهٔ قاعده‌محور با **دلیل عددی** — بدون ML، بدون شبکه، بدون ادعای احساس.
 *
 * هر توصیه:
 * - یک جملهٔ فارسی کوتاه،
 * - عدد پشتیبان (تعداد خطا روی یک نت، یا تعداد درنگ)،
 * - و شناسهٔ درسی که برای مرور پیشنهاد می‌شود.
 *
 * قواعد به ترتیب اولویت بررسی می‌شوند و **اولین** قاعده‌ای که برقرار بود برمی‌گردد؛
 * این ترتیب عمدی است: خطای نت مهم‌تر از درنگ است، و درنگ مهم‌تر از «خوب بود».
 */
object PracticeAdvice {

    /**
     * @param report خلاصهٔ تمرین
     * @param style سبک نام نت (برای ساختن متن «۷ بار نت فا را ...»)
     */
    fun advise(report: PracticeReport, style: NoteNameStyle = NoteNameStyle.PERSIAN): Advice {
        val worst = report.topWrongNotes.firstOrNull()
        val accuracyFa = report.accuracy.toFaDigits()

        // قاعدهٔ ۱: یک نت مشخص بارها اشتباه شده → همان نت را جدا تمرین کن.
        if (worst != null && worst.count >= REPEATED_MISTAKE_MIN) {
            val name = NoteNaming.letterName(worst.note, style)
            return Advice(
                text = "${worst.count.toFaDigits()} بار نت «$name» را اشتباه زدی؛ " +
                    "همان نت را جدا تمرین کن.",
                evidenceCount = worst.count,
                lessonId = lessonForNote(worst.note),
            )
        }

        // قاعدهٔ ۲: چند نت اشتباه ولی پخش‌شده → قطعه را آهسته‌تر و تکه‌تکه بزن.
        // «چند» یعنی حداقل دو نت، هر کدام دست‌کم یک بار — با شمارش کل خطاها
        // سنجیده می‌شود، نه با تعداد نت‌های فهرست (که ممکن است یک نت تکراری باشد).
        if (report.topWrongNotes.size >= 2) {
            val total = report.wrongHits
            return Advice(
                text = "${total.toFaDigits()} خطا روی " +
                    "${report.topWrongNotes.size.toFaDigits()} نت مختلف بود؛ " +
                    "قطعه را به تکه‌های سه‌نتی بشکن.",
                evidenceCount = total,
                lessonId = 5,
            )
        }

        // قاعدهٔ ۳: نت‌ها درست بودند ولی کاربر معطل کرد → مرور نام نت‌ها.
        if (report.hesitationCount >= HESITATION_MIN) {
            return Advice(
                text = "${report.hesitationCount.toFaDigits()} بار بیش از ۳ ثانیه معطل کردی؛ " +
                    "برای پیدا کردن سریع‌تر نت، درس نام نت‌ها را مرور کن.",
                evidenceCount = report.hesitationCount,
                lessonId = 2,
            )
        }

        // قاعدهٔ ۴: دقت پایین بدون الگوی خاص → درس‌های پایه.
        if (report.accuracy < ACADEMIC_LOW) {
            return Advice(
                text = "دقت $accuracyFa٪ بود؛ درس آشنایی با کیبورد را یک بار دیگر ببین.",
                evidenceCount = report.wrongHits,
                lessonId = 1,
            )
        }

        // قاعدهٔ ۵: بدون خطا → قطعهٔ بعدی.
        if (report.wrongHits == 0 && report.hesitationCount == 0) {
            return Advice(
                text = "بدون خطا و بدون درنگ. یک قطعهٔ دیگر را امتحان کن.",
                evidenceCount = 0,
                lessonId = 5,
            )
        }

        // پیش‌فرض: تمرین همین درس.
        return Advice(
            text = "دقت $accuracyFa٪ بود. همین تمرین را یک بار دیگر بزن.",
            evidenceCount = report.wrongHits,
            lessonId = 1,
        )
    }

    /** کدام درس برای نت داده‌شده مناسب‌تر است. */
    private fun lessonForNote(note: Int): Int {
        val octave = NoteNaming.octave(note)
        // نت‌های بالای اکتاو ۴ معمولاً در درس حامل/کلید سل تمرین می‌شوند.
        if (octave >= 5) return 3
        // نت‌های میانه: درس نام نت‌ها.
        if (octave >= 4) return 2
        // نت‌های بم: آشنایی با کیبورد.
        return 1
    }

    /** حداقل تکرار برای اینکه «همین یک نت» را مشخص کنیم. */
    const val REPEATED_MISTAKE_MIN = 2

    /** حداقل درنگ برای توصیهٔ مرور نام نت‌ها. */
    const val HESITATION_MIN = 2

    /** دقت کمتر از این، «پایه ضعیف» حساب می‌شود. */
    const val ACADEMIC_LOW = 60
}

/** یک توصیهٔ آماده برای نمایش. */
data class Advice(
    val text: String,
    /** عددی که sentence بر آن استوار است — برای نمایش «بر پایهٔ …». */
    val evidenceCount: Int,
    /** درسی که «برای مرور» پیشنهاد می‌شود. */
    val lessonId: Int,
)
