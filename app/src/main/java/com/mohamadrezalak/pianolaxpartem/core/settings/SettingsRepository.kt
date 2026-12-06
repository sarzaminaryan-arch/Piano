package com.mohamadrezalak.pianolaxpartem.core.settings

import android.content.Context
import com.mohamadrezalak.pianomusic.NoteNameStyle
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

enum class ThemeMode { SYSTEM, LIGHT, DARK }

data class AppSettings(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val noteNameStyle: NoteNameStyle = NoteNameStyle.PERSIAN,
    /**
     * جابه‌جایی برچسب اکتاو. صفر یعنی استاندارد MIDI (۶۰ = C4).
     * اگر دستگاه/آموزگار ۶۰ را C3 می‌نامد، مقدار ‎-1 استفاده شود.
     */
    val octaveShift: Int = 0,
)

/** تنظیمات ساده‌ی اپ؛ در SharedPreferences ذخیره می‌شود و بعد از بستن اپ می‌ماند. */
class SettingsRepository(context: Context) {
    private val prefs = context.applicationContext
        .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _settings = MutableStateFlow(load())
    val settings: StateFlow<AppSettings> = _settings.asStateFlow()

    fun setThemeMode(mode: ThemeMode) {
        prefs.edit().putString(KEY_THEME, mode.name).apply()
        _settings.update { it.copy(themeMode = mode) }
    }

    fun setNoteNameStyle(style: NoteNameStyle) {
        prefs.edit().putString(KEY_NOTE_STYLE, style.name).apply()
        _settings.update { it.copy(noteNameStyle = style) }
    }

    fun setOctaveShift(shift: Int) {
        val safe = shift.coerceIn(MIN_OCTAVE_SHIFT, MAX_OCTAVE_SHIFT)
        prefs.edit().putInt(KEY_OCTAVE_SHIFT, safe).apply()
        _settings.update { it.copy(octaveShift = safe) }
    }

    private fun load(): AppSettings {
        val defaults = AppSettings()
        val theme = try {
            ThemeMode.valueOf(prefs.getString(KEY_THEME, null) ?: defaults.themeMode.name)
        } catch (e: IllegalArgumentException) {
            defaults.themeMode
        }
        val style = try {
            NoteNameStyle.valueOf(prefs.getString(KEY_NOTE_STYLE, null) ?: defaults.noteNameStyle.name)
        } catch (e: IllegalArgumentException) {
            defaults.noteNameStyle
        }
        val shift = prefs.getInt(KEY_OCTAVE_SHIFT, defaults.octaveShift)
            .coerceIn(MIN_OCTAVE_SHIFT, MAX_OCTAVE_SHIFT)
        return AppSettings(themeMode = theme, noteNameStyle = style, octaveShift = shift)
    }

    private companion object {
        const val PREFS_NAME = "settings"
        const val KEY_THEME = "theme_mode"
        const val KEY_NOTE_STYLE = "note_name_style"
        const val KEY_OCTAVE_SHIFT = "octave_shift"
        const val MIN_OCTAVE_SHIFT = -2
        const val MAX_OCTAVE_SHIFT = 2
    }
}
