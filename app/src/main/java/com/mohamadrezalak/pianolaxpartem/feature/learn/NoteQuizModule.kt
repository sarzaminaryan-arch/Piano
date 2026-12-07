package com.mohamadrezalak.pianolaxpartem.feature.learn

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mohamadrezalak.pianolaxpartem.core.AppContainer
import com.mohamadrezalak.pianolaxpartem.core.LocalAppContainer
import com.mohamadrezalak.pianolaxpartem.core.health.HealthCheck
import com.mohamadrezalak.pianolaxpartem.core.navigation.AppSection
import com.mohamadrezalak.pianolaxpartem.core.navigation.FeatureModule

/** بخش «کوییز نت‌شناس» — یک سطح، بدون پیشرفت ذخیره‌شده (تمرین روزانه است). */
object NoteQuizModule : FeatureModule {
    override val section: AppSection = AppSection.QUIZ

    @Composable
    override fun Content(onBack: () -> Unit) {
        val container = LocalAppContainer.current
        val settings by container.settings.settings.collectAsStateWithLifecycle()
        NoteQuizScreen(noteStyle = settings.noteNameStyle, onBack = onBack)
    }

    override fun healthChecks(container: AppContainer): List<HealthCheck> = emptyList()
}
