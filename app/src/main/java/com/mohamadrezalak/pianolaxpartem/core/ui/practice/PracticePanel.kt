package com.mohamadrezalak.pianolaxpartem.core.ui.practice

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import com.mohamadrezalak.pianolaxpartem.core.practice.Advice
import com.mohamadrezalak.pianolaxpartem.core.practice.ErrorLabel
import com.mohamadrezalak.pianolaxpartem.core.practice.KeyVisual
import com.mohamadrezalak.pianolaxpartem.core.practice.NoteError
import com.mohamadrezalak.pianolaxpartem.core.practice.PracticeAdvice
import com.mohamadrezalak.pianolaxpartem.core.practice.PracticeEngine
import com.mohamadrezalak.pianolaxpartem.core.practice.PracticeReport
import com.mohamadrezalak.pianolaxpartem.core.util.toFaDigits
import com.mohamadrezalak.pianomusic.NoteNameStyle
import com.mohamadrezalak.pianomusic.NoteNaming
import kotlinx.coroutines.delay

/**
 * صفحهٔ تمرین مشترک: «صبر کن تا بزنم».
 *
 * هم درس‌ها و هم آهنگ‌ها از همین استفاده می‌کنند تا رفتار یکسان بماند (یک موتور، یک
 * ظاهر). تفاوت فقط در متن راهنما و کاری است که بعد از پایان انجام می‌شود.
 *
 * @param notes نت‌های تمرین
 * @param hint یک جملهٔ راهنما
 * @param onFinished بعد از زدن آخرین نت؛ گزارش نهایی داده می‌شود
 */
@Composable
fun PracticePanel(
    notes: List<Int>,
    hint: String,
    noteStyle: NoteNameStyle,
    resetKey: Any? = null,
    onFinished: (PracticeReport) -> Unit,
) {
    // کلید عمداً نه روی `notes` است و نه روی محتوای لیست: اگر روی محتوا باشد، هر
    // بازترکیب با لیست تازه (که در Compose معمول است) موتور را وسط تمرین صفر می‌کند.
    val engine = remember(resetKey) { PracticeEngine(notes) }
    var uiTick by remember { mutableIntStateOf(0) }
    var feedbackNote by remember { mutableIntStateOf(-1) }
    var feedback by remember { mutableStateOf(KeyVisual.NORMAL) }

    LaunchedEffect(engine, resetKey) {
        engine.start(System.currentTimeMillis())
        while (!engine.isFinished) {
            delay(TICK_MS)
            engine.tick(System.currentTimeMillis())
            uiTick++
        }
    }

    Text(
        text = hint,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = stringResource(
                    R.string.practice_progress_fmt,
                    engine.position.toFaDigits(),
                    notes.size.toFaDigits(),
                ),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
            )
            // uiTick عمداً خوانده می‌شود تا با هر تغییر حالت، بازترکیب شود.
            if (uiTick >= 0) {
                StaffView(note = engine.currentNote, highlight = true)
            }
            Text(
                text = NoteNaming.fullName(engine.currentNote, noteStyle).toFaDigits(),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
            )
            if (engine.wrongHits > 0) {
                Text(
                    text = stringResource(R.string.practice_errors_fmt, engine.wrongHits.toFaDigits()),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                )
            }
        }
    }

    TapKeyboard(
        firstNote = 60,
        octaves = 1,
        noteStyle = noteStyle,
        keyVisual = { note ->
            when {
                note == feedbackNote -> feedback
                note == engine.currentNote -> KeyVisual.NEXT
                else -> KeyVisual.NORMAL
            }
        },
        onTap = { note ->
            val result = engine.onNote(note, System.currentTimeMillis()) ?: return@TapKeyboard
            feedbackNote = note
            feedback = if (result.accepted) KeyVisual.CORRECT else KeyVisual.WRONG
            uiTick++
            if (result.isFinished) onFinished(engine.report())
        },
    )

    Text(
        text = stringResource(
            R.string.practice_live_stats,
            engine.accuracy().toFaDigits(),
            engine.wrongHits.toFaDigits(),
            (engine.labelCounts()[ErrorLabel.HESITATION] ?: 0).toFaDigits(),
        ),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

/**
 * کارت گزارش پایان تمرین.
 *
 * همهٔ اعداد از [PracticeReport] می‌آیند و توصیه از [PracticeAdvice] — عمداً هیچ
 * محاسبه‌ای اینجا انجام نمی‌شود، پس هر چه می‌بینی همان است که تست شده است.
 */
@Composable
fun PracticeReportCard(
    report: PracticeReport,
    noteStyle: NoteNameStyle,
    saveMessage: String?,
    title: String,
    /** عنوان درس پیشنهادی؛ از فهرست درس‌ها می‌آید (core محتوا را نمی‌شناسد). */
    lessonTitleOf: (Int) -> String,
    onOpenLesson: (Int) -> Unit,
    onRetry: () -> Unit,
    onClose: () -> Unit,
) {
    val advice: Advice = PracticeAdvice.advise(report, noteStyle)

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.primaryContainer,
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = "⭐".repeat(report.stars) + "☆".repeat((3 - report.stars).coerceAtLeast(0)),
                style = MaterialTheme.typography.headlineSmall,
            )
            Text(
                text = stringResource(
                    R.string.report_accuracy,
                    report.accuracy.toFaDigits(),
                    report.correctHits.toFaDigits(),
                    report.wrongHits.toFaDigits(),
                ),
                style = MaterialTheme.typography.bodyLarge,
            )

            WorstNotes(report.topWrongNotes, noteStyle)

            if (report.hesitationCount > 0) {
                Text(
                    text = stringResource(
                        R.string.report_hesitation,
                        report.hesitationCount.toFaDigits(),
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surface,
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text(
                        text = stringResource(R.string.report_advice_title),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = advice.text,
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    Text(
                        text = stringResource(
                            R.string.report_advice_evidence,
                            advice.evidenceCount.toFaDigits(),
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            if (saveMessage != null) {
                Text(
                    text = saveMessage,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                )
            }
        }
    }

    FilledTonalButton(
        onClick = { onOpenLesson(advice.lessonId) },
        modifier = Modifier.fillMaxWidth(),
    ) {
        Text(
            stringResource(
                R.string.report_open_lesson,
                advice.lessonId.toFaDigits(),
                lessonTitleOf(advice.lessonId),
            ),
        )
    }
    Button(onClick = onRetry, modifier = Modifier.fillMaxWidth()) {
        Text(stringResource(R.string.song_retry))
    }
    FilledTonalButton(onClick = onClose, modifier = Modifier.fillMaxWidth()) {
        Text(stringResource(R.string.action_done))
    }
}

@Composable
private fun WorstNotes(errors: List<NoteError>, noteStyle: NoteNameStyle) {
    if (errors.isEmpty()) {
        Text(
            text = stringResource(R.string.report_no_errors),
            style = MaterialTheme.typography.bodyLarge,
        )
        return
    }
    Text(
        text = stringResource(R.string.report_worst_notes),
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.Bold,
    )
    errors.forEachIndexed { index, error ->
        val name = NoteNaming.letterName(error.note, noteStyle).toFaDigits()
        Text(
            text = stringResource(
                R.string.report_worst_note_row,
                (index + 1).toFaDigits(),
                name,
                error.note.toFaDigits(),
                error.count.toFaDigits(),
            ),
            style = MaterialTheme.typography.bodyMedium,
        )
    }
}

/** فاصلهٔ تیک برای ثبت «درنگ» — ۵۰۰ میلی‌ثانیه کافی است و باتری را نمی‌خورد. */
private const val TICK_MS = 500L
