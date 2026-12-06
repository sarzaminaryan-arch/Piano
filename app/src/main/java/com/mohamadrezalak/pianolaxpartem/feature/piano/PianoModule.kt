package com.mohamadrezalak.pianolaxpartem.feature.piano

import android.content.Context
import androidx.compose.runtime.Composable
import com.mohamadrezalak.pianolaxpartem.R
import com.mohamadrezalak.pianolaxpartem.core.AppContainer
import com.mohamadrezalak.pianolaxpartem.core.health.HealthCheck
import com.mohamadrezalak.pianolaxpartem.core.health.HealthResult
import com.mohamadrezalak.pianolaxpartem.core.health.HealthStatus
import com.mohamadrezalak.pianolaxpartem.core.navigation.AppSection
import com.mohamadrezalak.pianolaxpartem.core.navigation.FeatureModule
import com.mohamadrezalak.pianolaxpartem.core.piano.MidiMessage
import com.mohamadrezalak.pianolaxpartem.core.piano.MidiParser
import com.mohamadrezalak.pianolaxpartem.core.piano.PianoConnectionManager
import com.mohamadrezalak.pianomusic.ConnectionStatus

/** اتصال به پیانو و کیبورد روی صفحه. */
object PianoModule : FeatureModule {
    override val section: AppSection = AppSection.PIANO

    @Composable
    override fun Content(onBack: () -> Unit) {
        PianoScreen(onBack = onBack)
    }

    override fun healthChecks(container: AppContainer): List<HealthCheck> =
        listOf(PianoHealthCheck(container.pianoConnection))
}

private class PianoHealthCheck(private val connection: PianoConnectionManager) : HealthCheck {
    override val titleRes: Int = R.string.section_piano_title

    override suspend fun run(context: Context): HealthResult {
        if (!parserSelfTest()) {
            return HealthResult(HealthStatus.FAIL, context.getString(R.string.health_piano_parser_failed))
        }
        val state = connection.state.value
        return when (state.status) {
            ConnectionStatus.UNSUPPORTED ->
                HealthResult(HealthStatus.FAIL, context.getString(R.string.health_piano_unsupported))
            ConnectionStatus.CONNECTED ->
                HealthResult(
                    HealthStatus.PASS,
                    context.getString(R.string.health_piano_ok_connected, state.deviceName ?: "-"),
                )
            else ->
                HealthResult(HealthStatus.PASS, context.getString(R.string.health_piano_ok_idle))
        }
    }

    /** پیام‌های MIDI ساختگی را به تجزیه‌گر می‌دهد و نتیجه را با مقدار درست مقایسه می‌کند. */
    private fun parserSelfTest(): Boolean {
        val received = mutableListOf<MidiMessage>()
        val parser = MidiParser { received += it }

        // دو نت با running status، یک Active Sensing در وسط، و رها کردن نت‌ها (یکی با NoteOn شدت صفر).
        val bytes = byteArrayOf(
            0x90.toByte(), 60, 100,
            0xFE.toByte(),
            62, 90,
            0x80.toByte(), 60, 0,
            0x90.toByte(), 62, 0,
        )
        parser.feed(bytes, 0, bytes.size)

        // پیامی که در دو تکه می‌رسد.
        val part1 = byteArrayOf(0x90.toByte(), 64)
        val part2 = byteArrayOf(80)
        parser.feed(part1, 0, part1.size)
        parser.feed(part2, 0, part2.size)

        val expected = listOf<MidiMessage>(
            MidiMessage.NoteOn(0, 60, 100),
            MidiMessage.NoteOn(0, 62, 90),
            MidiMessage.NoteOff(0, 60),
            MidiMessage.NoteOff(0, 62),
            MidiMessage.NoteOn(0, 64, 80),
        )
        return received == expected
    }
}
