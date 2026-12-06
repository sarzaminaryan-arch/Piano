package com.mohamadrezalak.pianolaxpartem.core.navigation

import androidx.annotation.StringRes
import com.mohamadrezalak.pianolaxpartem.R

/** فهرست بخش‌های اپ به ترتیب نمایش در صفحهٔ اصلی. */
enum class AppSection(
    val route: String,
    @StringRes val titleRes: Int,
    @StringRes val subtitleRes: Int,
    val emoji: String,
    /** توضیح «قرار است شامل چه چیزی باشد»؛ فقط برای بخش‌های ساخته‌نشده. */
    @StringRes val plannedDetailRes: Int? = null,
) {
    PIANO("piano", R.string.section_piano_title, R.string.section_piano_subtitle, "🎹"),
    AUDIO(
        "audio", R.string.section_audio_title, R.string.section_audio_subtitle, "🎤",
        plannedDetailRes = R.string.section_audio_detail,
    ),
    THEORY(
        "theory", R.string.section_theory_title, R.string.section_theory_subtitle, "🎼",
        plannedDetailRes = R.string.section_theory_detail,
    ),
    STORAGE(
        "storage", R.string.section_storage_title, R.string.section_storage_subtitle, "💾",
        plannedDetailRes = R.string.section_storage_detail,
    ),
    LEARNING(
        "learning", R.string.section_learning_title, R.string.section_learning_subtitle, "📚",
        plannedDetailRes = R.string.section_learning_detail,
    ),
    SONG_TUTOR(
        "song_tutor", R.string.section_songtutor_title, R.string.section_songtutor_subtitle, "🎵",
        plannedDetailRes = R.string.section_songtutor_detail,
    ),
    COACH(
        "coach", R.string.section_coach_title, R.string.section_coach_subtitle, "🏆",
        plannedDetailRes = R.string.section_coach_detail,
    ),
    STUDIO(
        "studio", R.string.section_studio_title, R.string.section_studio_subtitle, "🎙️",
        plannedDetailRes = R.string.section_studio_detail,
    ),
    DIAGNOSTICS("diagnostics", R.string.section_diagnostics_title, R.string.section_diagnostics_subtitle, "🛠️"),
    SETTINGS("settings", R.string.section_settings_title, R.string.section_settings_subtitle, "⚙️"),
}
