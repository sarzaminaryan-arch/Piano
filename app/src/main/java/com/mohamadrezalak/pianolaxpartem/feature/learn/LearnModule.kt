package com.mohamadrezalak.pianolaxpartem.feature.learn

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mohamadrezalak.pianolaxpartem.R
import com.mohamadrezalak.pianolaxpartem.core.AppContainer
import com.mohamadrezalak.pianolaxpartem.core.LocalAppContainer
import com.mohamadrezalak.pianolaxpartem.core.health.HealthCheck
import com.mohamadrezalak.pianolaxpartem.core.health.HealthResult
import com.mohamadrezalak.pianolaxpartem.core.health.HealthStatus
import com.mohamadrezalak.pianolaxpartem.core.navigation.AppSection
import com.mohamadrezalak.pianolaxpartem.core.navigation.FeatureModule
import com.mohamadrezalak.pianolaxpartem.core.navigation.LocalPendingLesson
import com.mohamadrezalak.pianolaxpartem.core.practice.ProgressStore
import com.mohamadrezalak.pianolaxpartem.core.practice.Streak
import java.time.LocalDate

/**
 * بخش «یادگیری»: فهرست درس‌ها و اجرای یک درس.
 *
 * ناوبری درونی عمداً ساده است (یک `var` برای درس باز) تا مسیرهای تودرتو و
 * back-stack پیچیده نسازیم؛ صفحهٔ اصلی همچنان دکمهٔ بازگشت خودش را دارد.
 */
object LearnModule : FeatureModule {
    override val section: AppSection = AppSection.LEARN

    @Composable
    override fun Content(onBack: () -> Unit) {
        val container = LocalAppContainer.current
        val settings by container.settings.settings.collectAsStateWithLifecycle()

        // اگر از جای دیگری («درس مربوط» در گزارش تمرین) خواسته شده بود، همان درس باز شود.
        val pending = LocalPendingLesson
        var openLessonId by remember { mutableStateOf<Int?>(null) }
        LaunchedEffect(pending.value) {
            val wanted = pending.value
            if (wanted != null) {
                openLessonId = wanted
                pending.value = null
            }
        }

        val lesson = openLessonId?.let { LessonContent.lesson(it) }
        if (lesson == null) {
            LearnScreen(
                onBack = onBack,
                onOpenLesson = { id -> openLessonId = id },
            )
        } else {
            LessonRunnerScreen(
                lesson = lesson,
                settings = settings,
                onBack = { openLessonId = null },
                // صفحهٔ اصلی از قبل می‌داند درس تمام شده است؛ اینجا کاری لازم نیست.
                onFinished = {},
            )
        }
    }

    /**
     * تست سلامت: محتوا کامل است و ذخیرهٔ پیشرفت کار می‌کند.
     * این تست عمداً سبک است؛ فقط یک نوشتن/خواندن واقعی DataStore.
     */
    override fun healthChecks(container: AppContainer): List<HealthCheck> = listOf(
        object : HealthCheck {
            override val titleRes: Int = R.string.section_learn_title

            override suspend fun run(context: Context): HealthResult {
                val contentOk = LessonContent.lessons.size == 5 &&
                    LessonContent.lessons.all { it.cards.size in 3..4 && it.quiz.size == 5 }
                if (!contentOk) {
                    return HealthResult(
                        HealthStatus.FAIL,
                        "محتوای درس‌ها ناقص است",
                    )
                }
                val saved = container.progressStore.recordPractice(Streak.today { LocalDate.now() })
                return when (saved) {
                    is ProgressStore.SaveResult.Saved ->
                        HealthResult(HealthStatus.PASS, "ذخیرهٔ پیشرفت کار می‌کند")
                    is ProgressStore.SaveResult.Failed ->
                        HealthResult(HealthStatus.FAIL, "ذخیرهٔ پیشرفت ناموفق بود")
                }
            }
        },
    )
}
