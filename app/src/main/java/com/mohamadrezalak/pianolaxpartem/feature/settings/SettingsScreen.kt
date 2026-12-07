package com.mohamadrezalak.pianolaxpartem.feature.settings

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mohamadrezalak.pianolaxpartem.BuildConfig
import com.mohamadrezalak.pianolaxpartem.R
import com.mohamadrezalak.pianolaxpartem.core.LocalAppContainer
import com.mohamadrezalak.pianolaxpartem.core.settings.AppSettings
import com.mohamadrezalak.pianolaxpartem.core.settings.SettingsRepository
import com.mohamadrezalak.pianolaxpartem.core.settings.ThemeMode
import com.mohamadrezalak.pianolaxpartem.core.ui.SectionScaffold
import com.mohamadrezalak.pianolaxpartem.core.util.toFaDigits
import com.mohamadrezalak.pianomusic.NoteNameStyle
import com.mohamadrezalak.pianomusic.NoteNaming

@Composable
fun SettingsScreen(onBack: () -> Unit) {
    val container = LocalAppContainer.current
    val settings by container.settings.settings.collectAsStateWithLifecycle()

    SectionScaffold(title = stringResource(R.string.section_settings_title), onBack = onBack) {
        SettingsGroup(title = stringResource(R.string.settings_theme_title)) {
            OptionRow(
                labelRes = R.string.theme_system,
                selected = settings.themeMode == ThemeMode.SYSTEM,
                onSelect = { container.settings.setThemeMode(ThemeMode.SYSTEM) },
            )
            OptionRow(
                labelRes = R.string.theme_light,
                selected = settings.themeMode == ThemeMode.LIGHT,
                onSelect = { container.settings.setThemeMode(ThemeMode.LIGHT) },
            )
            OptionRow(
                labelRes = R.string.theme_dark,
                selected = settings.themeMode == ThemeMode.DARK,
                onSelect = { container.settings.setThemeMode(ThemeMode.DARK) },
            )
        }

        SettingsGroup(title = stringResource(R.string.settings_notes_title)) {
            OptionRow(
                labelRes = R.string.notes_persian,
                selected = settings.noteNameStyle == NoteNameStyle.PERSIAN,
                onSelect = { container.settings.setNoteNameStyle(NoteNameStyle.PERSIAN) },
            )
            OptionRow(
                labelRes = R.string.notes_english,
                selected = settings.noteNameStyle == NoteNameStyle.ENGLISH,
                onSelect = { container.settings.setNoteNameStyle(NoteNameStyle.ENGLISH) },
            )
            val preview = listOf(60, 62, 64, 65, 67).joinToString("  ") {
                NoteNaming.fullName(it, settings.noteNameStyle).toFaDigits()
            }
            Text(
                text = stringResource(R.string.settings_preview, preview),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 8.dp),
            )
        }

        SettingsGroup(title = stringResource(R.string.settings_sound_title)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = stringResource(
                        R.string.settings_synth_volume,
                        settings.synthVolume.toFaDigits(),
                    ),
                    style = MaterialTheme.typography.bodyLarge,
                )
            }
            Slider(
                value = settings.synthVolume.toFloat(),
                onValueChange = { container.settings.setSynthVolume(it.toInt()) },
                valueRange = 0f..100f,
                steps = 9,
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .toggleable(
                        value = settings.playSynthAlongsidePiano,
                        onValueChange = { container.settings.setPlaySynthAlongsidePiano(it) },
                        role = Role.Switch,
                    )
                    .padding(vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Switch(
                    checked = settings.playSynthAlongsidePiano,
                    onCheckedChange = null,
                )
                Text(
                    text = stringResource(R.string.settings_synth_alongside),
                    style = MaterialTheme.typography.bodyLarge,
                )
            }
            Text(
                text = stringResource(R.string.settings_synth_alongside_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = stringResource(R.string.settings_synth_note),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 8.dp),
            )
            val audioError = container.audioEngine.lastError
            if (audioError != null) {
                Text(
                    text = stringResource(R.string.settings_audio_error, audioError),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.padding(top = 8.dp),
                )
            }
        }

        SettingsGroup(title = stringResource(R.string.settings_about_title)) {
            Text(
                text = stringResource(R.string.app_name),
                style = MaterialTheme.typography.titleMedium,
            )
            Text(
                text = stringResource(R.string.version_label, BuildConfig.VERSION_NAME),
                style = MaterialTheme.typography.bodyMedium,
            )
            Text(
                text = stringResource(R.string.developer_label),
                style = MaterialTheme.typography.bodyMedium,
            )
            Text(
                text = stringResource(R.string.offline_note),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = stringResource(R.string.settings_next_title),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(top = 12.dp),
            )
            Text(
                text = stringResource(R.string.settings_next_body),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun SettingsGroup(title: String, content: @Composable () -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(bottom = 4.dp),
            )
            content()
        }
    }
}

@Composable
private fun OptionRow(@StringRes labelRes: Int, selected: Boolean, onSelect: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .selectable(selected = selected, onClick = onSelect, role = Role.RadioButton)
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        RadioButton(selected = selected, onClick = null)
        Text(text = stringResource(labelRes), style = MaterialTheme.typography.bodyLarge)
    }
}
