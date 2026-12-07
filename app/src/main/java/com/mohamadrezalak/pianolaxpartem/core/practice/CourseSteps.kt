package com.mohamadrezalak.pianolaxpartem.core.practice

import com.mohamadrezalak.pianolaxpartem.core.util.toFaDigits
import com.mohamadrezalak.pianomusic.NoteNameStyle
import com.mohamadrezalak.pianomusic.NoteNaming

/**
 * گام‌های دوره: ترتیب درس‌ها و نامشان.
 *
 * چرا اینجا و نه در بخش «یادگیری»: گزارش تمرین در بخش «آهنگ‌ها» می‌خواهد بگوید
 * «مرور درس ۲: نام نت‌ها»، ولی بخش‌ها اجازهٔ وابستگی به هم ندارند (تست مرز).
 * عنوان درس هم محتوای آموزشی است و نباید در دو جا تکرار شود، پس فقط یک فهرست
 * کوتاه اینجا هست و متن کامل درس‌ها در `feature/learn/LessonContent`.
 *
 * اگر درس تازه‌ای اضافه شد: این فهرست و `LessonContent.lessons` باید با هم
 * به‌روز شوند — تست `CourseStepsTest` همین هم‌خوانی را می‌سنجد.
 */
object CourseSteps {

    /** شناسه و عنوان درس‌ها، به ترتیب یادگیری. */
    val titles: Map<Int, String> = linkedMapOf(
        1 to "آشنایی با کیبورد",
        2 to "نام نت‌ها",
        3 to "حامل و کلید سل",
        4 to "ارزش نت‌ها",
        5 to "یک قطعهٔ ساده",
    )

    /** عنوان درس؛ برای شناسهٔ ناشناخته رشتهٔ خالی تا UI چیزی غلط نشان ندهد. */
    fun titleOf(lessonId: Int): String = titles[lessonId] ?: ""

    /** بزرگ‌ترین شناسهٔ درس. */
    val highestLessonId: Int get() = titles.keys.maxOrNull() ?: 0

    /**
     * برچسب «نت» برای گزارش: نمای حامل لزوماً اسم نت نیست، ولی نام گذرا («فا»، «سل»)
     * برای کاربر فارسی‌زبان گویاتر است.
     */
    fun noteLabel(note: Int, style: NoteNameStyle): String =
        NoteNaming.letterName(note, style).toFaDigits()
}
