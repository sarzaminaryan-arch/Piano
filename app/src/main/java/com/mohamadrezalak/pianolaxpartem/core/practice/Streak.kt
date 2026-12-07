package com.mohamadrezalak.pianolaxpartem.core.practice

import java.time.LocalDate

/**
 * streak ساده — چند روز پشت‌سرهم تمرین شده است.
 *
 * عمداً خیلی ساده: فقط تاریخ‌های `yyyy-MM-dd` را می‌گیرد و از امروز (یا دیروز) عقب
 * می‌شمارد. «دیروز» هم حساب است تا کاربری که صبح تمرین کرده، عصر روز بعد streak را
 * از دست نداده ببیند؛ ولی اگر دو روز فاصله بود، صفر می‌شود.
 *
 * خالص و بدون اندروید، چون فقط تاریخ است — و با تاریخ تزریقی تست می‌شود.
 */
object Streak {

    /** قالب تاریخ ذخیره‌شده. */
    const val DATE_PATTERN = "yyyy-MM-dd"

    /**
     * @param dates تاریخ‌های تمرین (هر قالب `yyyy-MM-dd`)
     * @param today امروز
     */
    fun compute(dates: Set<String>, today: LocalDate): Int {
        val parsed = dates.mapNotNull { runCatching { LocalDate.parse(it) }.getOrNull() }.toSet()
        if (parsed.isEmpty()) return 0

        // اگر امروز تمرین نشده، از دیروز شروع می‌کنیم (streak شبانه قطع نشود).
        var cursor = if (parsed.contains(today)) today else today.minusDays(1)
        if (!parsed.contains(cursor)) return 0

        var streak = 0
        while (parsed.contains(cursor)) {
            streak++
            cursor = cursor.minusDays(1)
        }
        return streak
    }

    /** تاریخ امروز به قالب ذخیره‌سازی. */
    fun today(clock: () -> LocalDate = { LocalDate.now() }): String = clock().toString()
}
