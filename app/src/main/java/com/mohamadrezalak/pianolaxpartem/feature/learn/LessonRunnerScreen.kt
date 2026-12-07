package com.mohamadrezalak.pianolaxpartem.feature.learn

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.mohamadrezalak.pianolaxpartem.R
import com.mohamadrezalak.pianolaxpartem.core.LocalAppContainer
import com.mohamadrezalak.pianolaxpartem.core.practice.CourseSteps
import com.mohamadrezalak.pianolaxpartem.core.practice.PracticeReport
import com.mohamadrezalak.pianolaxpartem.core.practice.ProgressStore
import com.mohamadrezalak.pianolaxpartem.core.practice.Streak
import com.mohamadrezalak.pianolaxpartem.core.ui.SectionScaffold
import com.mohamadrezalak.pianolaxpartem.core.ui.practice.PracticePanel
import com.mohamadrezalak.pianolaxpartem.core.ui.practice.PracticeReportCard
import com.mohamadrezalak.pianolaxpartem.core.ui.practice.StaffView
import com.mohamadrezalak.pianolaxpartem.core.ui.practice.TapKeyboard
import com.mohamadrezalak.pianolaxpartem.core.practice.KeyVisual
import com.mohamadrezalak.pianolaxpartem.core.util.toFaDigits
import com.mohamadrezalak.pianolaxpartem.core.settings.AppSettings
import com.mohamadrezalak.pianomusic.NoteNameStyle
import kotlinx.coroutines.launch

/** مرحله‌های یک درس. */
private enum class Stage { CARDS, PRACTICE, QUIZ, REPORT }

/**
 * اجرای یک درس: کارت‌ها → تمرین «صبر کن تا بزنم» → کوییز → گزارش.
 *
 * ترتیب عمدی است: اول مفهوم، بعد تمرین با دست، بعد سنجش. کوییز آخر می‌آید تا
 * کاربر بعد از تمرینِ موفق، نتیجهٔ بهتری بگیرد و «شکست» انگیزه را نکشد.
 */
@Composable
fun LessonRunnerScreen(
    lesson: Lesson,
    settings: AppSettings,
    onBack: () -> Unit,
    onFinished: () -> Unit,
) {
    val container = LocalAppContainer.current
    val scope = rememberCoroutineScope()

    var stage by remember(lesson.id) { mutableStateOf(Stage.CARDS) }
    var cardIndex by remember(lesson.id) { mutableIntStateOf(0) }
    var report by remember(lesson.id) { mutableStateOf<PracticeReport?>(null) }
    var quizCorrect by remember(lesson.id) { mutableIntStateOf(0) }
    var quizTotal by remember(lesson.id) { mutableIntStateOf(0) }
    var saveMessage by remember(lesson.id) { mutableStateOf<String?>(null) }

    SectionScaffold(
        title = stringResource(R.string.lesson_title_fmt, lesson.id.toFaDigits(), lesson.title),
        onBack = onBack,
    ) {
        StageBar(stage)

        when (stage) {
            Stage.CARDS -> CardsStage(
                lesson = lesson,
                index = cardIndex,
                onNext = {
                    if (cardIndex < lesson.cards.lastIndex) cardIndex++ else stage = Stage.PRACTICE
                },
                onSkip = { stage = Stage.PRACTICE },
            )

            Stage.PRACTICE -> PracticePanel(
                notes = lesson.practice.notes,
                hint = lesson.practice.hint,
                noteStyle = settings.noteNameStyle,
                resetKey = lesson.id,
                onFinished = { finalReport ->
                    report = finalReport
                    stage = Stage.QUIZ
                },
            )

            Stage.QUIZ -> QuizStage(
                questions = lesson.quiz,
                onDone = { correct, total ->
                    quizCorrect = correct
                    quizTotal = total
                    stage = Stage.REPORT
                    val score = if (total == 0) 0 else correct * 100 / total
                    if (score >= LessonContent.PASS_PERCENT) {
                        scope.launch {
                            val result = container.progressStore.markLessonCompleted(
                                lessonId = lesson.id,
                                today = Streak.today(),
                            )
                            container.progressStore.saveAndTrack(result)
                            saveMessage = (result as? ProgressStore.SaveResult.Failed)?.messageFa
                        }
                    }
                },
            )

            Stage.REPORT -> {
                val score = if (quizTotal == 0) 0 else quizCorrect * 100 / quizTotal
                val passed = score >= LessonContent.PASS_PERCENT
                QuizResult(passed = passed, score = score, saveMessage = saveMessage)
                report?.let { finalReport ->
                    PracticeReportCard(
                        report = finalReport,
                        noteStyle = settings.noteNameStyle,
                        saveMessage = null,
                        title = stringResource(R.string.report_title),
                        lessonTitleOf = CourseSteps::titleOf,
                        onOpenLesson = {},
                        onRetry = {
                            cardIndex = 0
                            report = null
                            quizCorrect = 0
                            quizTotal = 0
                            stage = Stage.CARDS
                        },
                        onClose = {
                            onFinished()
                            onBack()
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun StageBar(stage: Stage) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Stage.entries.forEach { s ->
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(6.dp)
                    .background(
                        color = if (s.ordinal <= stage.ordinal) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant
                        },
                        shape = RoundedCornerShape(3.dp),
                    ),
            )
        }
    }
}

@Composable
private fun CardsStage(
    lesson: Lesson,
    index: Int,
    onNext: () -> Unit,
    onSkip: () -> Unit,
) {
    val card = lesson.cards[index]

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = card.title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
            )
            when (card.visual) {
                CardVisual.KEYBOARD -> TapKeyboard(
                    firstNote = 60,
                    octaves = 1,
                    noteStyle = NoteNameStyle.PERSIAN,
                    keyVisual = { KeyVisual.NORMAL },
                    onTap = {},
                )
                CardVisual.STAFF -> StaffView(note = 67)
                CardVisual.NONE -> Unit
            }
            Text(text = card.body, style = MaterialTheme.typography.bodyLarge)
            Text(
                text = stringResource(
                    R.string.lesson_card_progress,
                    (index + 1).toFaDigits(),
                    lesson.cards.size.toFaDigits(),
                ),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }

    Button(onClick = onNext, modifier = Modifier.fillMaxWidth()) {
        Text(
            if (index == lesson.cards.lastIndex) {
                stringResource(R.string.lesson_start_practice)
            } else {
                stringResource(R.string.lesson_next_card)
            },
        )
    }
    FilledTonalButton(onClick = onSkip, modifier = Modifier.fillMaxWidth()) {
        Text(stringResource(R.string.lesson_skip_to_practice))
    }
}

/** کوییز چهارگزینه‌ای. تا انتخاب نکنی سؤال بعد نمی‌آید؛ پاسخ درست بعد از انتخاب سبز می‌شود. */
@Composable
private fun QuizStage(
    questions: List<QuizQuestion>,
    onDone: (correct: Int, total: Int) -> Unit,
) {
    var index by remember { mutableIntStateOf(0) }
    var correct by remember { mutableIntStateOf(0) }
    var chosen by remember { mutableStateOf<Int?>(null) }

    val question = questions[index]
    val revealed = chosen != null

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = stringResource(
                    R.string.quiz_question_fmt,
                    (index + 1).toFaDigits(),
                    questions.size.toFaDigits(),
                ),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = question.prompt,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
            )

            question.options.forEachIndexed { optionIndex, option ->
                val isCorrect = optionIndex == question.correctIndex
                val isChosen = chosen == optionIndex
                val color = when {
                    !revealed -> MaterialTheme.colorScheme.surface
                    isCorrect -> MaterialTheme.colorScheme.primaryContainer
                    isChosen -> MaterialTheme.colorScheme.errorContainer
                    else -> MaterialTheme.colorScheme.surface
                }
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    color = color,
                    onClick = {
                        if (!revealed) {
                            chosen = optionIndex
                            if (isCorrect) correct++
                        }
                    },
                ) {
                    Text(
                        text = option,
                        style = MaterialTheme.typography.bodyLarge,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                    )
                }
            }
        }
    }

    if (revealed) {
        val isCorrect = chosen == question.correctIndex
        Text(
            text = if (isCorrect) {
                stringResource(R.string.quiz_correct)
            } else {
                stringResource(R.string.quiz_wrong, question.options[question.correctIndex])
            },
            style = MaterialTheme.typography.bodyMedium,
            color = if (isCorrect) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.error
            },
        )
        Button(
            onClick = {
                if (index == questions.lastIndex) {
                    onDone(correct, questions.size)
                } else {
                    index++
                    chosen = null
                }
            },
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(
                if (index == questions.lastIndex) {
                    stringResource(R.string.quiz_show_result)
                } else {
                    stringResource(R.string.quiz_next_question)
                },
            )
        }
    }
}

/** نتیجهٔ کوییز — قبولی چیزی را قفل نمی‌کند، پس متن شکست هم تشویقی است. */
@Composable
private fun QuizResult(passed: Boolean, score: Int, saveMessage: String?) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = if (passed) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceVariant
        },
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            horizontalAlignment = Alignment.Start,
        ) {
            Text(
                text = stringResource(
                    if (passed) R.string.lesson_result_title else R.string.lesson_result_retry_title,
                ),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = stringResource(
                    R.string.lesson_result_score,
                    score.toFaDigits(),
                    LessonContent.PASS_PERCENT.toFaDigits(),
                ),
                style = MaterialTheme.typography.bodyLarge,
            )
            Text(
                text = stringResource(
                    if (passed) R.string.lesson_result_body else R.string.lesson_result_retry_body,
                ),
                style = MaterialTheme.typography.bodyMedium,
            )
            if (saveMessage != null) {
                Text(
                    text = saveMessage,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                )
            }
        }
    }
}
