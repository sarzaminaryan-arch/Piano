package com.mohamadrezalak.pianolaxpartem.feature.songs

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
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mohamadrezalak.pianolaxpartem.R
import com.mohamadrezalak.pianolaxpartem.core.LocalAppContainer
import com.mohamadrezalak.pianolaxpartem.core.practice.PracticeReport
import com.mohamadrezalak.pianolaxpartem.core.practice.ProgressStore
import com.mohamadrezalak.pianolaxpartem.core.practice.Streak
import com.mohamadrezalak.pianolaxpartem.core.settings.AppSettings
import com.mohamadrezalak.pianolaxpartem.core.ui.SectionScaffold
import com.mohamadrezalak.pianolaxpartem.core.ui.practice.PracticePanel
import com.mohamadrezalak.pianolaxpartem.core.ui.practice.PracticeReportCard
import com.mohamadrezalak.pianolaxpartem.core.util.toFaDigits
import kotlinx.coroutines.launch

/**
 * فهرست آهنگ‌ها با بهترین ستارهٔ هر کدام.
 *
 * ستاره‌ها از DataStore می‌آیند؛ اگر خواندنش شکست بخورد، فهرست با صفر ستاره نشان
 * داده می‌شود و اپ نمی‌افتد (قرارداد `ProgressStore`).
 */
@Composable
fun SongsScreen(onBack: () -> Unit, onOpenSong: (String) -> Unit) {
    val container = LocalAppContainer.current
    val progress by container.progressStore.progress.collectAsStateWithLifecycle(
        initialValue = ProgressStore.Progress(),
    )

    SectionScaffold(title = stringResource(R.string.section_songs_title), onBack = onBack) {
        Text(
            text = stringResource(R.string.songs_intro),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        SongContent.songs.forEach { song ->
            val stars = progress.starsOf(song.id)
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                color = if (stars > 0) {
                    MaterialTheme.colorScheme.primaryContainer
                } else {
                    MaterialTheme.colorScheme.surfaceVariant
                },
                onClick = { onOpenSong(song.id) },
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text(text = "🎵", style = MaterialTheme.typography.titleLarge)
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = song.title,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = song.subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            text = stringResource(R.string.song_meta, song.notes.size.toFaDigits()),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Text(
                        text = if (stars > 0) "⭐".repeat(stars) else "☆",
                        style = MaterialTheme.typography.titleMedium,
                    )
                }
            }
        }
    }
}

/**
 * صفحهٔ نواختن یک آهنگ و گزارش پایانش.
 *
 * بدنهٔ تمرین همان [PracticePanel] درس‌هاست؛ اینجا فقط ذخیرهٔ ستاره و «بازگشت به
 * درس پیشنهادی» اضافه می‌شود. تمرین تمام‌نشدنی نیست: آخرین نت که زده شد، گزارش
 * می‌آید و کاربر می‌تواند دوباره بزند (`attempt` موتور را از نو می‌سازد).
 */
@Composable
fun SongPlayerScreen(
    song: Song,
    settings: AppSettings,
    lessonTitleOf: (Int) -> String,
    onOpenLesson: (Int) -> Unit,
    onBack: () -> Unit,
) {
    val container = LocalAppContainer.current
    val scope = rememberCoroutineScope()

    var attempt by remember(song.id) { mutableIntStateOf(0) }
    var report by remember(song.id) { mutableStateOf<PracticeReport?>(null) }
    var saveMessage by remember(song.id) { mutableStateOf<String?>(null) }

    SectionScaffold(title = song.title, onBack = onBack) {
        val current = report
        if (current == null) {
            PracticePanel(
                notes = song.notes,
                hint = stringResource(R.string.song_wait_hint),
                noteStyle = settings.noteNameStyle,
                resetKey = attempt,
                onFinished = { finalReport ->
                    report = finalReport
                    scope.launch {
                        val result = container.progressStore.recordSongStars(
                            songId = song.id,
                            stars = finalReport.stars,
                            today = Streak.today(),
                        )
                        container.progressStore.saveAndTrack(result)
                        saveMessage = (result as? ProgressStore.SaveResult.Failed)?.messageFa
                    }
                },
            )
        } else {
            PracticeReportCard(
                report = current,
                noteStyle = settings.noteNameStyle,
                saveMessage = saveMessage,
                title = stringResource(R.string.report_title),
                lessonTitleOf = lessonTitleOf,
                onOpenLesson = onOpenLesson,
                onRetry = {
                    report = null
                    saveMessage = null
                    attempt++
                },
                onClose = onBack,
            )
        }
    }
}
