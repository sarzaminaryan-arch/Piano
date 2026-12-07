package com.mohamadrezalak.pianolaxpartem.feature.learn

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mohamadrezalak.pianolaxpartem.R
import com.mohamadrezalak.pianolaxpartem.core.LocalAppContainer
import com.mohamadrezalak.pianolaxpartem.core.practice.ProgressStore
import com.mohamadrezalak.pianolaxpartem.core.practice.Streak
import com.mohamadrezalak.pianolaxpartem.core.ui.SectionScaffold
import com.mohamadrezalak.pianolaxpartem.core.util.toFaDigits

/**
 * فهرست درس‌ها.
 *
 * قاعدهٔ باز شدن: درس ۱ همیشه باز است؛ درس N+1 بعد از **قبولی** (≥۸۰٪) درس N.
 * شکست در کوییز هیچ‌چیز را قفل نمی‌کند — فقط توصیهٔ مرور می‌دهد (پیام در نتیجهٔ کوییز).
 *
 * دکمهٔ درس قفل‌شده **غیرفعال** است، نه پنهان: کاربر باید ببیند چه چیزی در انتظارش است.
 */
@Composable
fun LearnScreen(onBack: () -> Unit, onOpenLesson: (Int) -> Unit) {
    val container = LocalAppContainer.current
    val progress by container.progressStore.progress.collectAsStateWithLifecycle(
        initialValue = ProgressStore.Progress(),
    )
    val saveError by container.progressStore.lastSaveError.collectAsStateWithLifecycle()

    val total = LessonContent.lessons.size
    val unlocked = progress.unlockedLessons(total)
    val streak = Streak.compute(progress.practiceDates, java.time.LocalDate.now())

    SectionScaffold(title = stringResource(R.string.section_learn_title), onBack = onBack) {
        if (saveError != null) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.errorContainer,
            ) {
                Text(
                    text = saveError!!,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onErrorContainer,
                    modifier = Modifier.padding(12.dp),
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            SummaryChip(
                label = stringResource(R.string.learn_stat_done),
                value = progress.completedLessons.size.toFaDigits() + " / " + total.toFaDigits(),
            )
            SummaryChip(
                label = stringResource(R.string.learn_stat_streak),
                value = streak.toFaDigits() + " " + stringResource(R.string.learn_day_unit),
            )
        }

        Text(
            text = stringResource(R.string.learn_intro),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        LessonContent.lessons.forEach { lesson ->
            val isUnlocked = lesson.id <= unlocked
            val isDone = progress.completedLessons.contains(lesson.id)
            LessonRow(
                lesson = lesson,
                isUnlocked = isUnlocked,
                isDone = isDone,
                onClick = { if (isUnlocked) onOpenLesson(lesson.id) },
            )
        }
    }
}

@Composable
private fun androidx.compose.foundation.layout.RowScope.SummaryChip(label: String, value: String) {
    Surface(
        modifier = Modifier.weight(1f),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
    ) {
        Column(
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun LessonRow(
    lesson: Lesson,
    isUnlocked: Boolean,
    isDone: Boolean,
    onClick: () -> Unit,
) {
    val background = when {
        !isUnlocked -> MaterialTheme.colorScheme.surface
        isDone -> MaterialTheme.colorScheme.primaryContainer
        else -> MaterialTheme.colorScheme.surfaceVariant
    }
    val shape = RoundedCornerShape(18.dp)
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = shape,
        color = background,
        enabled = isUnlocked,
        onClick = onClick,
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = when {
                    isDone -> "✅"
                    isUnlocked -> "▶"
                    else -> "🔒"
                },
                style = MaterialTheme.typography.titleLarge,
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = lesson.id.toFaDigits() + ". " + lesson.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = if (isUnlocked) {
                        MaterialTheme.colorScheme.onSurface
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                )
                Text(
                    text = lesson.goal,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = stringResource(
                        R.string.learn_lesson_meta,
                        lesson.cards.size.toFaDigits(),
                        lesson.quiz.size.toFaDigits(),
                    ),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (!isUnlocked) {
                    Text(
                        text = stringResource(R.string.learn_locked_hint, (lesson.id - 1).toFaDigits()),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.outline,
                    )
                }
            }
        }
    }
}
