package com.mohamadrezalak.pianolaxpartem.core.practice

/**
 * جایگاه نت روی حامل با کلید سل.
 *
 * منطق **خالص** و بدون اندروید است تا در `app/src/test` روی JVM تست شود و همان
 * عددی که تست می‌سنجد، همان چیزی باشد که رسم می‌شود.
 *
 * مختصات: [step] فاصلهٔ عمودی از خط اول (پایین‌ترین خط) بر حسب «نیم‌پردهٔ حامل»
 * (یعنی هر خط و هر فاصله یک گام). ۰ = خط اول (می)، ۱ = فاصلهٔ اول (فا) و …
 *
 * با کلید سل:
 * - خط اول = E4 (۶۴)
 * - خط دوم = G4 (۶۷)
 * - خط سوم = B4 (۷۱)
 * - خط چهارم = D5 (۷۴)
 * - خط پنجم = F5 (۷۷)
 *
 * پس هر گام حامل = یک «درجهٔ دیاتونیک» = دو نیم‌پرده در بیشتر موارد.
 */
object StaffNotation {

    /** بالاترین خط حامل. */
    const val TOP_LINE_STEP = 8

    /** نت پایه: خط اول حامل با کلید سل. */
    const val FIRST_LINE_NOTE = 64

    /**
     * نت را به گام روی حامل تبدیل می‌کند.
     *
     * از جدول درجه‌های دیاتونیک استفاده می‌شود، نه تقسیم ساده بر ۲، چون فاصلهٔ
     * می–فا و سی–دو نیم‌پرده است و تقسیم ساده خطا می‌دهد.
     */
    fun stepOf(midiNote: Int): Int {
        val pitchClass = ((midiNote % 12) + 12) % 12
        val octave = Math.floorDiv(midiNote, 12) - 1
        // درجهٔ دیاتونیک داخل اکتاو (کلید سل: ۰=دو، ۱=ر، ۲=می، ۳=فا، ۴=سل، ۵=لا، ۶=سی)
        val degree = DEGREE_IN_OCTAVE[pitchClass] ?: return stepOfFallback(midiNote)
        // گام = (اکتاو - ۴) × ۷ + درجه - (درجهٔ خط اول = می)
        return (octave - 4) * 7 + degree - FIRST_LINE_DEGREE
    }

    /**
     * نت‌هایی که روی خط حامل می‌افتند (نه در فاصله). برای رسم خط کمکی لازم است.
     */
    fun isOnLine(step: Int): Boolean = step % 2 == 0

    /** چند خط کمکی زیر حامل لازم است (۰ اگر لازم نیست). */
    fun ledgerLinesBelow(step: Int): Int = if (step >= 0) 0 else ((-step + 1) / 2)

    /** چند خط کمکی بالای حامل لازم است (۰ اگر لازم نیست). */
    fun ledgerLinesAbove(step: Int): Int = if (step <= TOP_LINE_STEP) 0 else ((step - TOP_LINE_STEP + 1) / 2)

    /** آیا نت داخل حامل است (بدون خط کمکی)؟ */
    fun isInsideStaff(step: Int): Boolean = step in 0..TOP_LINE_STEP

    /**
     * برای نت‌های سیاه: نزدیک‌ترین نت سفید پایین‌تر و اختلاف نیم‌پرده.
     * (سیاه‌ها در این نسخه با علامت «♯» کنار همان جای سفید نمایش داده می‌شوند.)
     */
    fun sharpOffset(midiNote: Int): Int {
        val pc = ((midiNote % 12) + 12) % 12
        return if (pc in BLACK_PITCH_CLASSES) 1 else 0
    }

    fun isBlack(midiNote: Int): Boolean = ((midiNote % 12) + 12) % 12 in BLACK_PITCH_CLASSES

    private fun stepOfFallback(midiNote: Int): Int {
        // برای نت سیاه: همان جای سفید پایین‌تر، یک نیم‌پرده بالاتر نمایش داده می‌شود.
        return stepOf(midiNote - 1)
    }

    /** درجهٔ دیاتونیک هر پیچ‌کلاس از «دو» (برای نت‌های سیاه: درجهٔ سفید پایین‌تر). */
    private val DEGREE_IN_OCTAVE = intArrayOf(
        0, // C
        0, // C# → همان جای دو با علامت دیز
        1, // D
        1, // D#
        2, // E
        3, // F
        3, // F#
        4, // G
        4, // G#
        5, // A
        5, // A#
        6, // B
    )

    private val BLACK_PITCH_CLASSES = setOf(1, 3, 6, 8, 10)

    /** درجهٔ نت خط اول (می) داخل اکتاو. */
    private const val FIRST_LINE_DEGREE = 2
}
