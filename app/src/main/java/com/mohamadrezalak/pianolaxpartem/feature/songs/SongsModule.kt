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
import com.mohamadrezalak.pianolaxpartem.feature.learn.LessonContent

/**
 * بخش «آهنگ‌ها»: فهرست سه قطعهٔ دست راست، صفحهٔ نواختن و گزارش پایان.
 *
 * برای رفتن به درس پیشنهادی، فقط شناسهٔ درس را بیرون می‌دهیم؛ خودِ صفحهٔ درس
 * مال بخش «یادگیری» است و اینجا بازسازی نمی‌شود (بخش‌ها به هم وابسته نمی‌شوند).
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
                lessonTitleOf = { id -> LessonContent.lesson(id)?.title ?: "" },
                onOpenLesson = { id -> navigator.openLesson(id) },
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
