package com.mohamadrezalak.pianolaxpartem.feature.diagnostics

import android.content.Context
import com.mohamadrezalak.pianolaxpartem.R
import com.mohamadrezalak.pianolaxpartem.core.AppContainer
import com.mohamadrezalak.pianolaxpartem.core.health.HealthStatus
import com.mohamadrezalak.pianolaxpartem.core.ui.piano.labelRes

/** متن کامل گزارش برای دکمهٔ «کپی گزارش». */
object ReportBuilder {
    private const val MAX_LOG_LINES = 300

    fun build(context: Context, container: AppContainer): String {
        val sb = StringBuilder()
        sb.appendLine("=== piano_laxpartem report ===")
        sb.appendLine()

        sb.appendLine("--- " + context.getString(R.string.diag_device_title) + " ---")
        for (row in DeviceInfoProvider.collect(context)) {
            sb.appendLine(context.getString(row.labelRes) + ": " + row.value)
        }
        sb.appendLine()

        val none = context.getString(R.string.value_none)
        val connection = container.pianoConnection.state.value
        val input = container.noteInput.state.value
        sb.appendLine("--- " + context.getString(R.string.diag_piano_title) + " ---")
        sb.appendLine(context.getString(R.string.diag_piano_status) + ": " + context.getString(connection.status.labelRes()))
        sb.appendLine(context.getString(R.string.diag_piano_device) + ": " + (connection.deviceName ?: none))
        sb.appendLine(context.getString(R.string.diag_piano_notes_count) + ": " + input.pianoNoteCount)
        sb.appendLine(context.getString(R.string.diag_piano_last_error) + ": " + (connection.lastError ?: none))

        // شمارنده‌های خام: برای تشخیص اتصال سالمِ بی‌حرکت از اتصال قطع.
        val midi = container.pianoConnection.stats.value
        sb.appendLine("midi_bytes_received: " + midi.bytesReceived)
        sb.appendLine("midi_messages: " + midi.messagesReceived)
        sb.appendLine("midi_note_on: " + midi.noteOn)
        sb.appendLine("midi_note_off: " + midi.noteOff)
        sb.appendLine("midi_active_sensing: " + midi.activeSensing)
        sb.appendLine("midi_invalid_timestamps: " + midi.invalidTimestamps)
        sb.appendLine("midi_port_open: " + midi.portOpen)
        sb.appendLine("midi_last_message_at: " + midi.lastMessageAtMs)
        val logStats = container.diagnosticsLog.stats.value
        sb.appendLine("log_lines_written: " + logStats.written)
        sb.appendLine("log_lines_dropped: " + logStats.dropped)
        sb.appendLine()

        sb.appendLine("--- " + context.getString(R.string.diag_health_title) + " ---")
        val health = container.healthRunner.items.value
        if (health.isEmpty()) {
            sb.appendLine(context.getString(R.string.diag_health_not_run))
        } else {
            for (item in health) {
                val statusText = when (item.result.status) {
                    HealthStatus.PASS -> context.getString(R.string.health_pass)
                    HealthStatus.FAIL -> context.getString(R.string.health_fail)
                    HealthStatus.PENDING -> context.getString(R.string.health_pending)
                }
                sb.appendLine(context.getString(item.titleRes) + ": " + statusText + " - " + item.result.message)
            }
        }
        sb.appendLine()

        sb.appendLine("--- " + context.getString(R.string.diag_log_title) + " ---")
        val lines = container.diagnosticsLog.lines.value.takeLast(MAX_LOG_LINES)
        if (lines.isEmpty()) {
            sb.appendLine(context.getString(R.string.diag_log_empty))
        } else {
            for (line in lines) sb.appendLine(line)
        }
        return sb.toString()
    }
}
