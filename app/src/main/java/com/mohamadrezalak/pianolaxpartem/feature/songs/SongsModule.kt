package com.mohamadrezalak.pianolaxpartem.feature.songs

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mohamadrezalak.pianolaxpartem.core.AppContainer
import com.mohamadrezalak.pianolaxpartem.core.LocalAppContainer
import com.mohamadrezalak.pianolaxpartem.core.health.HealthCheck
import com.mohamadrezalak.pianolaxpartem.core.navigation.AppSection
import com.mohamadrezalak.pianolaxpartem.core.navigation.FeatureModule
import com.mohamadrezalak.pianolaxpartem.core.navigation.LocalSectionNavigator
import com.mohamadrezalak.pianolaxpartem.core.practice.CourseSteps

/**
 * بخش «آهنگ‌ها»: فهرست سه قطعهٔ دست راست، صفحهٔ نواختن و گزارش پایان.
 *
 * برای رفتن به درس پیشنهادی از ناوبری مشترک (`SectionNavigator`) استفاده می‌شود،
 * نه از ایمپورت بخش «یادگیری»: بخش‌ها نباید به هم وابسته شوند و تست مرز همین را
 * می‌سنجد.
 */
object SongsModule : FeatureModule {
    override val section: AppSection = AppSection.SONGS

    @Composable
    override fun Content(onBack: () -> Unit) {
        val container = LocalAppContainer.current
        val settings by container.settings.settings.collectAsStateWithLifecycle()
        var openSongId by remember { mutableStateOf<String?>(null) }
        val navigator = LocalSectionNavigator.current

        val song = openSongId?.let { SongContent.song(it) }
        when {
            song != null -> SongPlayerScreen(
                song = song,
                settings = settings,
                lessonTitleOf = CourseSteps::titleOf,
                onOpenLesson = { id ->
                    openSongId = null
                    navigator.openLesson(id)
                },
                onBack = { openSongId = null },
            )

            else -> SongsScreen(
                onBack = onBack,
                onOpenSong = { id -> openSongId = id },
            )
        }
    }

    override fun healthChecks(container: AppContainer): List<HealthCheck> = emptyList()
}
