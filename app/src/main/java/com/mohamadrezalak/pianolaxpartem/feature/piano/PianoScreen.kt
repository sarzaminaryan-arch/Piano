package com.mohamadrezalak.pianolaxpartem.feature.piano

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mohamadrezalak.pianolaxpartem.R
import com.mohamadrezalak.pianolaxpartem.core.LocalAppContainer
import com.mohamadrezalak.pianolaxpartem.core.audio.AudioBridge
import com.mohamadrezalak.pianolaxpartem.core.ui.SectionScaffold
import com.mohamadrezalak.pianolaxpartem.core.ui.piano.labelRes
import com.mohamadrezalak.pianolaxpartem.core.ui.theme.LocalIsDarkTheme
import com.mohamadrezalak.pianolaxpartem.core.ui.theme.successColor
import com.mohamadrezalak.pianolaxpartem.core.util.toFaDigits
import com.mohamadrezalak.pianomusic.ConnectionState
import com.mohamadrezalak.pianomusic.ConnectionStatus
import com.mohamadrezalak.pianomusic.NoteEvent
import com.mohamadrezalak.pianomusic.NoteNameStyle
import com.mohamadrezalak.pianomusic.NoteNaming
import com.mohamadrezalak.pianomusic.NoteSource

private const val SCREEN_KEY_VELOCITY = 100
private const val KEYBOARD_OCTAVES = 2
private const val MIN_START_OCTAVE = 1
private const val MAX_START_OCTAVE = 5
private const val DEFAULT_START_OCTAVE = 3

/** MIDI شمارهٔ «دو» در اکتاو داده‌شده (C4 = 60). */
private fun cNoteOf(octave: Int): Int = (octave + 1) * 12

@Composable
fun PianoScreen(onBack: () -> Unit) {
    val container = LocalAppContainer.current
    val connection by container.pianoConnection.state.collectAsStateWithLifecycle()
    val input by container.noteInput.state.collectAsStateWithLifecycle()
    val settings by container.settings.settings.collectAsStateWithLifecycle()
    val hub = container.noteInput

    var startOctave by rememberSaveable { mutableStateOf(DEFAULT_START_OCTAVE) }

    // اگر صفحه بسته شد و انگشتی روی کلید بود، نت رها شود و صدا معلق نماند.
    DisposableEffect(Unit) {
        onDispose {
            hub.releaseAll(NoteSource.SCREEN)
            hub.setSustain(false)
            hub.allNotesOff()
        }
    }

    SectionScaffold(title = stringResource(R.string.section_piano_title), onBack = onBack) {
        ConnectionCard(
            state = connection,
            sustainOn = input.sustainOn,
            onRescan = { container.pianoConnection.rescan() },
        )

        LastNoteCard(lastNoteOn = input.lastNoteOn, style = settings.noteNameStyle)

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surfaceVariant,
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = stringResource(R.string.keyboard_title),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )

                val firstNote = cNoteOf(startOctave)
                val lastOctave = startOctave + KEYBOARD_OCTAVES - 1

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    FilledTonalButton(
                        onClick = { if (startOctave > MIN_START_OCTAVE) startOctave -= 1 },
                        enabled = startOctave > MIN_START_OCTAVE,
                    ) {
                        Text(stringResource(R.string.keyboard_octave_down))
                    }
                    Text(
                        text = stringResource(
                            R.string.keyboard_octave,
                            startOctave.toFaDigits(),
                            lastOctave.toFaDigits(),
                        ),
                        style = MaterialTheme.typography.bodyMedium,
                        textAlign = TextAlign.Center,
                    )
                    FilledTonalButton(
                        onClick = { if (startOctave < MAX_START_OCTAVE) startOctave += 1 },
                        enabled = startOctave < MAX_START_OCTAVE,
                    ) {
                        Text(stringResource(R.string.keyboard_octave_up))
                    }
                }

                OnScreenKeyboard(
                    firstNote = firstNote,
                    octaves = KEYBOARD_OCTAVES,
                    activeNotes = input.activeNotes,
                    noteNameStyle = settings.noteNameStyle,
                    onNoteOn = { note -> hub.noteOn(NoteSource.SCREEN, note, SCREEN_KEY_VELOCITY) },
                    onNoteOff = { note -> hub.noteOff(NoteSource.SCREEN, note) },
                )

                // پدال نگه‌دارنده برای کیبورد صفحه؛ بدون آن نمی‌شود سوستین را تست کرد.
                SustainPad(
                    sustainOn = input.sustainOn,
                    onToggle = { hub.setSustain(!input.sustainOn) },
                )
            }
        }
    }
}

@Composable
private fun ConnectionCard(
    state: ConnectionState,
    sustainOn: Boolean,
    onRescan: () -> Unit,
) {
    val connectedColor = successColor(LocalIsDarkTheme.current)
    val dotColor = when (state.status) {
        ConnectionStatus.CONNECTED -> connectedColor
        ConnectionStatus.CONNECTING -> MaterialTheme.colorScheme.primary
        ConnectionStatus.DISCONNECTED -> MaterialTheme.colorScheme.error
        ConnectionStatus.UNSUPPORTED -> MaterialTheme.colorScheme.outline
    }
    val hintRes = when (state.status) {
        ConnectionStatus.CONNECTED -> R.string.piano_hint_connected
        ConnectionStatus.CONNECTING -> R.string.piano_hint_connecting
        ConnectionStatus.DISCONNECTED -> R.string.piano_hint_disconnected
        ConnectionStatus.UNSUPPORTED -> R.string.piano_hint_unsupported
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(14.dp)
                        .background(dotColor, CircleShape),
                )
                Text(
                    text = stringResource(state.status.labelRes()),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                )
            }

            val deviceName = state.deviceName
            if (deviceName != null && state.status != ConnectionStatus.DISCONNECTED) {
                Text(
                    text = stringResource(R.string.piano_device_label, deviceName),
                    style = MaterialTheme.typography.bodyMedium,
                )
            }

            Text(
                text = stringResource(hintRes),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            if (state.status == ConnectionStatus.CONNECTED && sustainOn) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer,
                ) {
                    Text(
                        text = stringResource(R.string.piano_sustain_on),
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                    )
                }
            }

            val lastError = state.lastError
            if (lastError != null && state.status == ConnectionStatus.DISCONNECTED) {
                Text(
                    text = stringResource(R.string.piano_last_error, lastError),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                )
            }

            if (state.scanFoundNothing && state.status == ConnectionStatus.DISCONNECTED) {
                Text(
                    text = stringResource(R.string.piano_scan_nothing),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.error,
                )
            }

            if (state.status == ConnectionStatus.DISCONNECTED) {
                Button(onClick = onRescan) {
                    Text(stringResource(R.string.piano_rescan))
                }
            }
        }
    }
}

/**
 * پدال نگه‌دارندهٔ کیبورد صفحه.
 *
 * همان مسیر پدال پیانوی واقعی را می‌رود ([com.mohamadrezalak.pianomusic.ControlEvent.Sustain])،
 * پس روی synth هم کار می‌کند. برای تست دستی بدون سخت‌افزار لازم است.
 */
@Composable
private fun SustainPad(sustainOn: Boolean, onToggle: () -> Unit) {
    FilledTonalButton(
        onClick = onToggle,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Text(
            stringResource(
                if (sustainOn) R.string.keyboard_sustain_on else R.string.keyboard_sustain_off,
            ),
        )
    }
}

@Composable
private fun LastNoteCard(lastNoteOn: NoteEvent?, style: NoteNameStyle) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.primaryContainer,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = stringResource(R.string.last_note_title),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
            )

            if (lastNoteOn == null) {
                Text(
                    text = stringResource(R.string.last_note_empty),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                )
            } else {
                Text(
                    text = NoteNaming.fullName(lastNoteOn.note, style).toFaDigits(),
                    style = MaterialTheme.typography.displayMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                )
                Text(
                    text = stringResource(
                        R.string.last_note_velocity,
                        lastNoteOn.velocity.toFaDigits(),
                    ),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                )
                LinearProgressIndicator(
                    progress = lastNoteOn.velocity / 127f,
                    modifier = Modifier.fillMaxWidth(),
                    color = MaterialTheme.colorScheme.primary,
                    trackColor = Color.White.copy(alpha = 0.35f),
                )
                Text(
                    text = stringResource(
                        R.string.last_note_midi,
                        lastNoteOn.note.toFaDigits(),
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                )
                val sourceRes = when (lastNoteOn.source) {
                    NoteSource.PIANO -> R.string.last_note_source_piano
                    NoteSource.SCREEN -> R.string.last_note_source_screen
                    // میکروفون در مرحلهٔ ۴ می‌آید؛ تا آن موقع این مسیر استفاده نمی‌شود.
                    NoteSource.MIC -> R.string.last_note_source_mic
                }
                Text(
                    text = stringResource(sourceRes),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                )
            }
        }
    }
}
