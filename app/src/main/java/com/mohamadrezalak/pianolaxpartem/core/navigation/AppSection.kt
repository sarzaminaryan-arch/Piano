package com.mohamadrezalak.pianolaxpartem.core.navigation

import androidx.annotation.StringRes
import com.mohamadrezalak.pianolaxpartem.R

/**
 * فهرست بخش‌های اپ به ترتیب نمایش در صفحهٔ اصلی.
 *
 * **قاعدهٔ این نسخه: هرچه ساخته نشده، نمایش داده نمی‌شود.** قبلاً بخش‌های
 * «در مرحلهٔ بعد ساخته می‌شود» در منو بودند؛ حالا فقط پنج مقصد واقعی مانده‌اند:
 * پیانو، یادگیری، کوییز، آهنگ‌ها، تنظیمات.
 *
 * بخش‌های حذف‌شده (صدا/میکروفون، نظریه، ذخیره‌سازی، مربی، استودیو) در
 * `docs/نقشه-راه.md` فهرست شده‌اند و هر وقت ساخته شدند، همین enum یک عضو تازه
 * می‌گیرد — نه یک صفحهٔ خالی.
 */
enum class AppSection(
    val route: String,
    @StringRes val titleRes: Int,
    @StringRes val subtitleRes: Int,
    val emoji: String,
) {
    PIANO("piano", R.string.section_piano_title, R.string.section_piano_subtitle, "🎹"),
    LEARN("learn", R.string.section_learn_title, R.string.section_learn_subtitle, "📚"),
    QUIZ("quiz", R.string.section_quiz_title, R.string.section_quiz_subtitle, "🎼"),
    SONGS("songs", R.string.section_songs_title, R.string.section_songs_subtitle, "🎵"),
    SETTINGS("settings", R.string.section_settings_title, R.string.section_settings_subtitle, "⚙️"),

    /**
     * عیب‌یابی — **در منو نمایش داده نمی‌شود**، ولی هست، چون گزارش عیب‌یابی و تست
     * سلامت همین بخش را می‌سازند و نباید حذف شود (قاعده: عیب‌یابی دست نخورد).
     * هر وقت خواستیم در منو بیاید، فقط به [FeatureRegistry.modules] اضافه می‌شود.
     */
    DIAGNOSTICS("diagnostics", R.string.section_diagnostics_title, R.string.section_diagnostics_subtitle, "🛠️"),
}
