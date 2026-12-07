package com.mohamadrezalak.pianolaxpartem.core.navigation

import com.mohamadrezalak.pianolaxpartem.feature.audio.AudioModule
import com.mohamadrezalak.pianolaxpartem.feature.coach.CoachModule
import com.mohamadrezalak.pianolaxpartem.feature.diagnostics.DiagnosticsModule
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
}
