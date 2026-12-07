package com.mohamadrezalak.pianolaxpartem.core

import android.app.Application
import android.content.Context
import androidx.compose.runtime.staticCompositionLocalOf
import com.mohamadrezalak.pianolaxpartem.core.audio.AudioBridge
import com.mohamadrezalak.pianolaxpartem.core.health.HealthRunner
import com.mohamadrezalak.pianolaxpartem.core.navigation.FeatureRegistry
import com.mohamadrezalak.pianolaxpartem.core.practice.ProgressStore
import com.mohamadrezalak.pianolaxpartem.core.piano.PianoConnectionManager
import com.mohamadrezalak.pianolaxpartem.core.settings.SettingsRepository
import com.mohamadrezalak.pianoaudio.player.AudioEngine
import com.mohamadrezalak.pianolog.DiagnosticsLog
import com.mohamadrezalak.pianomusic.NoteInputHub

/**
 * نگه‌دارندهٔ اجزای مشترک اپ (یک نمونه برای کل برنامه).
 * بخش‌ها از اینجا چیزهای مشترک را می‌گیرند و مستقیم به هم وابسته نیستند.
 */
class AppContainer(application: Application) {
    val appContext: Context = application.applicationContext

    val diagnosticsLog = DiagnosticsLog(appContext)
    val settings = SettingsRepository(appContext)
    val noteInput = NoteInputHub()
    val pianoConnection = PianoConnectionManager(appContext, noteInput, diagnosticsLog)

    /**
     * synth داخلی اپ. عمداً همیشه ساخته می‌شود ولی `AudioTrack` فقط با اولین نت
     * لازم راه می‌افتد (ساخت بی‌دلیل، فوکوس صدا و باتری می‌گیرد).
     */
    val audioEngine = AudioEngine(appContext, diagnosticsLog, initialVolume = 0.8f)

    /** مسیر‌دهی صدا: پیانو یا synth، بدون صدای دوبل. */
    val audioBridge by lazy {
        AudioBridge(noteInput, pianoConnection, audioEngine, settings, diagnosticsLog)
    }

    /**
     * پیشرفت کاربر (درس‌ها، ستارهٔ آهنگ‌ها، روزهای تمرین).
     * فقط DataStore — بدون Room و بدون Migration، طبق تصمیم نسخهٔ ۱.
     */
    val progressStore: ProgressStore by lazy {
        ProgressStore(appContext, diagnosticsLog)
    }

    val healthRunner: HealthRunner by lazy {
        HealthRunner(appContext, diagnosticsLog) {
            FeatureRegistry.modules.plus(FeatureRegistry.hiddenHealthModules)
                .flatMap { it.healthChecks(this) }
        }
    }
}

val LocalAppContainer = staticCompositionLocalOf<AppContainer> {
    error("AppContainer is not provided")
}
