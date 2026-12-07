package com.mohamadrezalak.pianolaxpartem.feature.learn

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.mohamadrezalak.pianolaxpartem.R
import com.mohamadrezalak.pianolaxpartem.core.practice.KeyVisual
import com.mohamadrezalak.pianolaxpartem.core.ui.SectionScaffold
import com.mohamadrezalak.pianolaxpartem.core.ui.practice.StaffView
import com.mohamadrezalak.pianolaxpartem.core.ui.practice.TapKeyboard
import com.mohamadrezalak.pianolaxpartem.core.util.toFaDigits
import com.mohamadrezalak.pianomusic.NoteNameStyle
import com.mohamadrezalak.pianomusic.NoteNaming
import kotlin.random.Random

/**
 * کوییز شناخت نت — یک سطح: کلیدهای سفید اکتاو میانی.
 *
 * - نت تصادفی روی حامل می‌آید، **بدون تکرار نت قبلی**.
 * - کاربر روی کیبورد می‌زند و بازخورد فوری می‌گیرد.
 * - شمارنده‌ها همیشه دیده می‌شوند و دکمهٔ «نت بعدی» هم هست، پس اگر نت گیر کرد
 *   کاربر مجبور به حدس زدن نیست.
 *
 * این صفحه بی‌نهایت است و «پایان» ندارد: کوییز تمرین روزانه است، نه آزمون.
 */
@Composable
fun NoteQuizScreen(
    noteStyle: NoteNameStyle,
    onBack: () -> Unit,
) {
    var current by remember { mutableIntStateOf(pickRandom(-1)) }
    var correct by remember { mutableIntStateOf(0) }
    var wrong by remember { mutableIntStateOf(0) }
    var feedback by remember { mutableStateOf<Feedback?>(null) }

    SectionScaffold(title = stringResource(R.string.section_quiz_title), onBack = onBack) {
        Text(
            text = stringResource(R.string.quiz_intro),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            StatChip(stringResource(R.string.quiz_stat_correct), correct)
            StatChip(stringResource(R.string.quiz_stat_wrong), wrong)
            StatChip(stringResource(R.string.quiz_stat_accuracy), accuracy(correct, wrong), isPercent = true)
        }

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surfaceVariant,
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = stringResource(R.string.quiz_find_note),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )
                StaffView(note = current)
                feedback?.let { fb ->
                    Text(
                        text = feedbackText(fb, noteStyle),
                        style = MaterialTheme.typography.bodyLarge,
                        color = if (fb.isCorrect) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.error
                        },
                    )
                }
            }
        }

        TapKeyboard(
            firstNote = 60,
            octaves = 1,
            noteStyle = noteStyle,
            keyVisual = { note ->
                val fb = feedback
                when {
                    fb == null -> KeyVisual.NORMAL
                    note == fb.tappedNote -> if (fb.isCorrect) KeyVisual.CORRECT else KeyVisual.WRONG
                    note == fb.expectedNote && !fb.isCorrect -> KeyVisual.NEXT
                    else -> KeyVisual.NORMAL
                }
            },
            onTap = { note ->
                val isCorrect = note == current
                if (isCorrect) correct++ else wrong++
                feedback = Feedback(tappedNote = note, expectedNote = current, isCorrect = isCorrect)
            },
        )

        Button(
            onClick = {
                current = pickRandom(current)
                feedback = null
            },
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(stringResource(R.string.quiz_next_note))
        }

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surface,
            onClick = {
                correct = 0
                wrong = 0
                feedback = null
                current = pickRandom(current)
            },
        ) {
            Text(
                text = stringResource(R.string.quiz_reset),
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(12.dp),
            )
        }
    }
}

/** بازخورد یک ضربه. */
private data class Feedback(
    val tappedNote: Int,
    val expectedNote: Int,
    val isCorrect: Boolean,
)

@Composable
private fun feedbackText(feedback: Feedback, style: NoteNameStyle): String {
    val expected = NoteNaming.letterName(feedback.expectedNote, style).toFaDigits()
    val tapped = NoteNaming.letterName(feedback.tappedNote, style).toFaDigits()
    return if (feedback.isCorrect) {
        stringResource(R.string.quiz_feedback_correct, expected)
    } else {
        stringResource(R.string.quiz_feedback_wrong, tapped, expected)
    }
}

@Composable
private fun androidx.compose.foundation.layout.RowScope.StatChip(label: String, value: Int, isPercent: Boolean = false) {
    Surface(
        modifier = Modifier.weight(1f),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
    ) {
        Column(
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = if (isPercent) value.toFaDigits() + "٪" else value.toFaDigits(),
                style = MaterialTheme.typography.titleLarge,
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

private fun accuracy(correct: Int, wrong: Int): Int {
    val total = correct + wrong
    return if (total == 0) 0 else correct * 100 / total
}

/**
 * نت تصادفی از کلیدهای سفید اکتاو میانی، بدون تکرار نت قبلی.
 *
 * `previous` می‌تواند خارج از مجموعه باشد (مثلاً `-1` در شروع) و آن حالت هم
 * درست کار می‌کند، چون فقط از گزینه‌ها فیلتر می‌شود.
 */
internal fun pickRandom(previous: Int, random: Random = Random): Int {
    val options = WHITE_NOTES_C_MIDDLE.filter { it != previous }
    return options[random.nextInt(options.size)]
}

/** کلیدهای سفید اکتاو میانی: ۶۰ تا ۷۱ بدون کلیدهای سیاه. */
internal val WHITE_NOTES_C_MIDDLE: List<Int> =
    (60..71).filterNot { NoteNaming.isBlackKey(it) }
