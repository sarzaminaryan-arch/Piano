package com.mohamadrezalak.pianolaxpartem.feature.diagnostics

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mohamadrezalak.pianolaxpartem.R
import com.mohamadrezalak.pianolaxpartem.core.LocalAppContainer
import com.mohamadrezalak.pianolaxpartem.core.health.HealthItem
import com.mohamadrezalak.pianolaxpartem.core.health.HealthStatus
import com.mohamadrezalak.pianolaxpartem.core.ui.SectionScaffold
import com.mohamadrezalak.pianolaxpartem.core.ui.piano.labelRes
import com.mohamadrezalak.pianolaxpartem.core.ui.theme.LocalIsDarkTheme
import com.mohamadrezalak.pianolaxpartem.core.ui.theme.successColor
import com.mohamadrezalak.pianolaxpartem.core.util.toFaDigits

@Composable
fun DiagnosticsScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val container = LocalAppContainer.current

    val connection by container.pianoConnection.state.collectAsStateWithLifecycle()
    val input by container.noteInput.state.collectAsStateWithLifecycle()
    val healthItems by container.healthRunner.items.collectAsStateWithLifecycle()
    val healthRunning by container.healthRunner.running.collectAsStateWithLifecycle()
    val logLines by container.diagnosticsLog.lines.collectAsStateWithLifecycle()
    val midiStats by container.pianoConnection.stats.collectAsStateWithLifecycle()
    val logStats by container.diagnosticsLog.stats.collectAsStateWithLifecycle()

    val deviceRows = remember { DeviceInfoProvider.collect(context) }
    val none = stringResource(R.string.value_none)

    SectionScaffold(title = stringResource(R.string.section_diagnostics_title), onBack = onBack) {
        Button(
            onClick = { copyReport(context, ReportBuilder.build(context, container)) },
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(stringResource(R.string.diag_report_copy))
        }

        InfoCard(title = stringResource(R.string.diag_device_title)) {
            for (row in deviceRows) {
                InfoLine(label = stringResource(row.labelRes), value = row.value)
            }
        }

        InfoCard(title = stringResource(R.string.diag_piano_title)) {
            InfoLine(
                label = stringResource(R.string.diag_piano_status),
                value = stringResource(connection.status.labelRes()),
            )
            InfoLine(
                label = stringResource(R.string.diag_piano_device),
                value = connection.deviceName ?: none,
            )
            InfoLine(
                label = stringResource(R.string.diag_piano_notes_count),
                value = input.pianoNoteCount.toFaDigits(),
            )
            InfoLine(
                label = stringResource(R.string.diag_piano_last_error),
                value = connection.lastError ?: none,
            )
        }

        // شمارنده‌های خام MIDI: برای تشخیص «کابل وصل است ولی نت نمی‌آید».
        InfoCard(title = stringResource(R.string.diag_midi_title)) {
            InfoLine(
                label = stringResource(R.string.diag_midi_bytes),
                value = midiStats.bytesReceived.toFaDigits(),
            )
            InfoLine(
                label = stringResource(R.string.diag_midi_messages),
                value = midiStats.messagesReceived.toFaDigits(),
            )
            InfoLine(
                label = stringResource(R.string.diag_midi_active_sensing),
                value = midiStats.activeSensing.toFaDigits(),
            )
            InfoLine(
                label = stringResource(R.string.diag_midi_notes),
                value = stringResource(
                    R.string.diag_midi_note_counts,
                    midiStats.noteOn.toFaDigits(),
                    midiStats.noteOff.toFaDigits(),
                ),
            )
            InfoLine(
                label = stringResource(R.string.diag_midi_timestamps),
                value = stringResource(
                    R.string.diag_midi_timestamp_value,
                    midiStats.invalidTimestamps.toFaDigits(),
                ),
            )
            if (midiStats.isAliveButSilent) {
                Text(
                    text = stringResource(R.string.diag_midi_alive_silent),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
            InfoLine(
                label = stringResource(R.string.diag_log_stats),
                value = stringResource(
                    R.string.diag_log_stats_value,
                    logStats.written.toFaDigits(),
                    logStats.dropped.toFaDigits(),
                ),
            )
        }

        InfoCard(title = stringResource(R.string.diag_health_title)) {
            FilledTonalButton(
                onClick = { container.healthRunner.runAll() },
                enabled = !healthRunning,
            ) {
                Text(
                    stringResource(
                        if (healthRunning) R.string.diag_health_running else R.string.diag_health_run
                    )
                )
            }
            if (healthItems.isEmpty() && !healthRunning) {
                Text(
                    text = stringResource(R.string.diag_health_not_run),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            for (item in healthItems) {
                HealthRow(item)
            }
        }

        InfoCard(title = stringResource(R.string.diag_log_title)) {
            Text(
                text = stringResource(R.string.diag_log_note),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            LogView(lines = logLines)
        }
    }
}

private fun copyReport(context: Context, text: String) {
    val messageRes = try {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        clipboard.setPrimaryClip(ClipData.newPlainText("piano_laxpartem report", text))
        R.string.diag_report_copied
    } catch (e: Throwable) {
        R.string.diag_report_copy_failed
    }
    Toast.makeText(context, messageRes, Toast.LENGTH_SHORT).show()
}

@Composable
private fun InfoCard(title: String, content: @Composable () -> Unit) {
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
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
            )
            content()
        }
    }
}

@Composable
private fun InfoLine(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f),
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun HealthRow(item: HealthItem) {
    val (symbol, color) = when (item.result.status) {
        HealthStatus.PASS -> "✔" to successColor(LocalIsDarkTheme.current)
        HealthStatus.FAIL -> "✖" to MaterialTheme.colorScheme.error
        HealthStatus.PENDING -> "•" to MaterialTheme.colorScheme.outline
    }
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(
            text = symbol,
            color = color,
            fontWeight = FontWeight.Bold,
            style = MaterialTheme.typography.titleMedium,
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = stringResource(item.titleRes),
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = item.result.message,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun LogView(lines: List<String>) {
    val scrollState = rememberScrollState()
    LaunchedEffect(lines.size) {
        scrollState.scrollTo(scrollState.maxValue)
    }
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(max = 300.dp),
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surface,
    ) {
        // متن گزارش انگلیسی و فنی است؛ برای خوانایی چپ‌به‌راست نشان داده می‌شود.
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Column(
                modifier = Modifier
                    .verticalScroll(scrollState)
                    .padding(10.dp),
            ) {
                if (lines.isEmpty()) {
                    Text(
                        text = stringResource(R.string.diag_log_empty),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                } else {
                    Text(
                        text = lines.joinToString("\n"),
                        fontFamily = FontFamily.Monospace,
                        fontSize = 11.sp,
                        lineHeight = 15.sp,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
            }
        }
    }
}
