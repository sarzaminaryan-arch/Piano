package com.mohamadrezalak.pianolaxpartem.core.navigation

import androidx.compose.runtime.Composable
import com.mohamadrezalak.pianolaxpartem.feature.audio.AudioModule
import com.mohamadrezalak.pianolaxpartem.feature.coach.CoachModule
import com.mohamadrezalak.pianolaxpartem.feature.diagnostics.DiagnosticsModule
import com.mohamadrezalak.pianolaxpartem.feature.home.HomeScreen
import com.mohamadrezalak.pianolaxpartem.feature.learning.LearningModule
import com.mohamadrezalak.pianolaxpartem.feature.piano.PianoModule
import com.mohamadrezalak.pianolaxpartem.feature.settings.SettingsModule
import com.mohamadrezalak.pianolaxpartem.feature.songtutor.SongTutorModule
import com.mohamadrezalak.pianolaxpartem.feature.storage.StorageModule
import com.mohamadrezalak.pianolaxpartem.feature.studio.StudioModule
import com.mohamadrezalak.pianolaxpartem.feature.theory.TheoryModule

/**
 * فهرست همهٔ بخش‌ها به ترتیب نمایش در منو.
 * منو، مسیرهای صفحه‌ها و تست سلامت همه از همین فهرست ساخته می‌شوند.
 *
 * این فایل و `AppContainer` تنها جاهایی هستند که `core` مجاز است بخش‌ها را بشناسد؛
 * همان نقشی که در معماری هدف، ماژول `app` دارد. تست مرز ماژول‌ها همین را بررسی می‌کند.
 */
object FeatureRegistry {
    val modules: List<FeatureModule> = listOf(
        PianoModule,
        AudioModule,
        TheoryModule,
        StorageModule,
        LearningModule,
        SongTutorModule,
        CoachModule,
        StudioModule,
        DiagnosticsModule,
        SettingsModule,
    )

    /**
     * صفحهٔ اصلی. جدا از [modules] است چون یک بخش تمرینی نیست و نباید در منو تکرار شود.
     * ناوبری از همین‌جا صفحهٔ اصلی را می‌گیرد، پس لازم نیست چیزی از `feature` ایمپورت کند.
     */
    @Composable
    fun homeContent(onOpenSection: (AppSection) -> Unit) {
        HomeScreen(sections = modules.map { it.section }, onOpenSection = onOpenSection)
    }
}
