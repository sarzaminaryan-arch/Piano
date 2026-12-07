package com.mohamadrezalak.pianolaxpartem.feature.settings

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mohamadrezalak.pianolaxpartem.BuildConfig
import com.mohamadrezalak.pianolaxpartem.R
import com.mohamadrezalak.pianolaxpartem.core.LocalAppContainer
import com.mohamadrezalak.pianolaxpartem.core.ui.LicenseDialog
import com.mohamadrezalak.pianolaxpartem.core.ui.SectionScaffold
import com.mohamadrezalak.pianolaxpartem.core.util.signingCertificateSha256
import com.mohamadrezalak.pianolaxpartem.feature.theory.NoteNameStyle
import com.mohamadrezalak.pianolaxpartem.feature.theory.NoteNaming

@Composable
fun SettingsScreen(onBack: () -> Unit) {
    val container = LocalAppContainer.current
    val settings by container.settings.settings.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val signature = remember { signingCertificateSha256(context) }
    var showLicenses by remember { mutableStateOf(false) }

    if (showLicenses) {
        LicenseDialog(onDismiss = { showLicenses = false })
    }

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
                NoteNaming.fullName(it, settings.noteNameStyle)
            }
            Text(
                text = stringResource(R.string.settings_preview, preview),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 8.dp),
            )
        }

        SettingsGroup(title = stringResource(R.string.about_gift_title)) {
            Text(
                text = stringResource(R.string.gift_message),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
            )
            Text(
                text = stringResource(R.string.gift_signature),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        SettingsGroup(title = stringResource(R.string.settings_about_title)) {
            Text(
                text = stringResource(R.string.app_name),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = stringResource(R.string.version_label, BuildConfig.VERSION_NAME),
                style = MaterialTheme.typography.bodyMedium,
            )
            Text(
                text = stringResource(R.string.app_version_tag) + " • " + stringResource(R.string.offline_note),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            AboutRow(
                label = stringResource(R.string.about_developer_title),
                value = "mohamadrezalak",
            )
            AboutRow(
                label = stringResource(R.string.about_compat_title),
                value = stringResource(R.string.about_compat_value),
            )
            AboutRow(
                label = stringResource(R.string.about_privacy_title),
                value = stringResource(R.string.about_privacy_value),
            )
            Text(
                text = stringResource(R.string.about_copyright),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 10.dp),
            )
        }

        SettingsGroup(title = stringResource(R.string.about_license_title)) {
            Text(
                text = stringResource(R.string.about_license_value),
                style = MaterialTheme.typography.bodyMedium,
            )
            Text(
                text = stringResource(R.string.about_licenses_title),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(top = 10.dp),
            )
            Text(
                text = stringResource(R.string.about_licenses_value),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = stringResource(R.string.about_license_note),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 8.dp),
            )
            TextButton(onClick = { showLicenses = true }) {
                Text(text = stringResource(R.string.action_show_licenses))
            }
            Text(
                text = stringResource(R.string.about_signature_title),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
            )
            SelectionContainer {
                Text(
                    text = stringResource(R.string.about_signature_value, signature),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun AboutRow(label: String, value: String) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 10.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
        )
        if (value.isNotBlank()) {
            SelectionContainer {
                Text(
                    text = value,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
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
