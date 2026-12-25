package app.noctorium.ui

import app.noctorium.language.t
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.noctorium.core.AppState
import app.noctorium.settings.NoctoriumPreferences
import app.noctorium.settings.SettingsWords
import app.noctorium.ui.skins.Button
import app.noctorium.ui.skins.OutlinedButton
import app.noctorium.ui.skins.Text
import app.noctorium.ui.skins.TextButton
import java.time.LocalDate

/** Settings › Backup and sync: this computer's settings in a file, and the same settings on every device. */
@Composable
internal fun BackupSettingsPanel(preferences: NoctoriumPreferences, state: AppState) = SettingsPageColumn {
    val account by state.account.collectAsState()
    val sync by state.settingsSyncState.collectAsState()
    val undo by state.canUndoRestore.collectAsState()
    var said by remember { mutableStateOf<String?>(null) }
    var restoring by remember { mutableStateOf<String?>(null) }

    SettingsPanelCard {
        CardHeading(Icons.Default.CloudSync, SettingsWords.SYNC)
        Spacer(Modifier.height(12.dp))
        ToggleRow(
            SettingsWords.SYNC_SWITCH,
            if (account.signedIn) SettingsWords.SYNC_ABOUT else SettingsWords.SYNC_SIGNED_OUT,
            preferences.settingsSync, enabled = account.signedIn && !sync.busy, change = state::setSettingsSync,
        )
        sync.problem?.let { Text(it, color = MaterialTheme.colorScheme.error, fontSize = 12.sp) }
        if (preferences.settingsSync) TextButton(state::deleteSyncedSettings, enabled = !sync.busy) { Text(SettingsWords.SYNC_DELETE) }
    }
    SettingsPanelCard {
        CardHeading(Icons.Default.Save, SettingsWords.BACKUP)
        Spacer(Modifier.height(8.dp))
        Text(SettingsWords.BACKUP_ABOUT, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
        Spacer(Modifier.height(12.dp))
        Row {
            Button({ saveTextFile(t("Save your settings"), t("Noctorium settings {0}.json", LocalDate.now()), state.settingsBackup())?.let { said = it } }) { Text(SettingsWords.BACKUP_SAVE) }
            Spacer(Modifier.width(8.dp))
            OutlinedButton({
                chooseFile(t("Choose a settings backup"), "*.json")?.let { file ->
                    val text = runCatching { file.takeIf { it.length() < 1_000_000 }?.readText() }.getOrNull()
                    val changes = text?.let(state::settingsBackupChanges)
                    said = if (changes == null) SettingsWords.NOT_A_BACKUP else if (changes.isEmpty()) SettingsWords.NOTHING_TO_CHANGE else null
                    restoring = text.takeIf { !changes.isNullOrEmpty() }
                }
            }) { Text(SettingsWords.BACKUP_RESTORE) }
            if (undo) TextButton({ state.undoRestore(); said = null }) { Text(SettingsWords.BACKUP_UNDO) }
        }
        said?.let { Spacer(Modifier.height(8.dp)); Text(it, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp) }
    }
    restoring?.let { backup ->
        val changes = remember(backup) { state.settingsBackupChanges(backup).orEmpty() }
        AlertDialog(
            onDismissRequest = { restoring = null },
            confirmButton = { TextButton({ state.restoreSettings(backup); restoring = null }) { Text(t("Restore")) } },
            dismissButton = { TextButton({ restoring = null }) { Text(t("Cancel")) } },
            title = { Text(SettingsWords.RESTORE_TITLE) },
            text = { Text(SettingsWords.whatChanges(changes)) },
        )
    }
}

/** What settings sync has to ask: whether to have it, once after signing in, and whose settings to keep. */
@Composable
internal fun SettingsSyncDialogs(state: AppState) {
    val sync by state.settingsSyncState.collectAsState()
    if (sync.offer) {
        AlertDialog(
            onDismissRequest = state::declineSettingsSync,
            confirmButton = { TextButton({ state.setSettingsSync(true) }) { Text(SettingsWords.OFFER_YES) } },
            dismissButton = { TextButton(state::declineSettingsSync) { Text(t("Not now")) } },
            title = { Text(SettingsWords.OFFER_TITLE) },
            text = { Text(SettingsWords.OFFER) },
        )
    } else if (sync.choose) {
        AlertDialog(
            onDismissRequest = { state.setSettingsSync(false) },
            confirmButton = { TextButton({ state.chooseSettings(theAccounts = true) }, enabled = !sync.busy) { Text(SettingsWords.CHOOSE_ACCOUNT) } },
            dismissButton = { TextButton({ state.chooseSettings(theAccounts = false) }, enabled = !sync.busy) { Text(SettingsWords.CHOOSE_THIS) } },
            title = { Text(SettingsWords.CHOOSE_TITLE) },
            text = { Text(sync.problem ?: SettingsWords.CHOOSE) },
        )
    }
}
