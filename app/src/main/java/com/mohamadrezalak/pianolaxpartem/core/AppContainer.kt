package com.mohamadrezalak.pianolaxpartem.core

import android.app.Application
import android.content.Context
import androidx.compose.runtime.staticCompositionLocalOf
import com.mohamadrezalak.pianolaxpartem.core.health.HealthRunner
import com.mohamadrezalak.pianolaxpartem.core.log.DiagnosticsLog
import com.mohamadrezalak.pianolaxpartem.core.navigation.FeatureRegistry
import com.mohamadrezalak.pianolaxpartem.feature.piano.NoteInputHub
import com.mohamadrezalak.pianolaxpartem.feature.piano.PianoConnectionManager
import com.mohamadrezalak.pianolaxpartem.feature.settings.SettingsRepository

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

    val healthRunner: HealthRunner by lazy {
        HealthRunner(appContext, diagnosticsLog) {
            FeatureRegistry.modules.flatMap { it.healthChecks(this) }
        }
    }
}

val LocalAppContainer = staticCompositionLocalOf<AppContainer> {
    error("AppContainer is not provided")
}
