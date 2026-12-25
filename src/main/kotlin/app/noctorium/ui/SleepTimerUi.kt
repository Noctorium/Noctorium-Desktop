package app.noctorium.ui

import app.noctorium.language.t
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.Check
import app.noctorium.ui.skins.DropdownMenu
import app.noctorium.ui.skins.DropdownMenuItem
import app.noctorium.ui.skins.HorizontalDivider
import app.noctorium.ui.icons.Icon
import app.noctorium.ui.skins.IconButton
import androidx.compose.material3.MaterialTheme
import app.noctorium.ui.skins.OutlinedTextField
import app.noctorium.ui.skins.Text
import app.noctorium.ui.skins.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.noctorium.core.AppState
import app.noctorium.playback.SLEEP_TIMER_PRESETS
import app.noctorium.playback.sleepTimerLabel

/**
 * The sleep timer, one click from the music.
 *
 * On the player bar rather than in Settings, because the moment somebody wants it they are already lying
 * down. Idle, it is the crescent; running, it is the time left, which is the one thing worth knowing
 * about a timer and doubles as the way back into the menu to change it.
 */
@Composable
internal fun SleepTimerButton(state: AppState, size: Dp = 34.dp) {
    val timer by state.sleepTimer.collectAsState()
    val remaining by state.sleepTimerRemainingMs.collectAsState()
    val preferences = state.settings.collectAsState().value.preferences
    val lastMinutes = preferences.sleepTimerMinutes
    val fade = preferences.sleepFadeSeconds
    var open by remember { mutableStateOf(false) }
    val label = sleepTimerLabel(timer, remaining)

    Box {
        if (label == null) {
            IconButton({ open = true }, Modifier.size(size)) {
                Icon(Icons.Default.Bedtime, t("Sleep timer"), Modifier.size(18.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        } else {
            TextButton({ open = true }, contentPadding = PaddingValues(horizontal = 8.dp)) {
                Icon(Icons.Default.Bedtime, t("Sleep timer"), Modifier.size(15.dp), tint = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.width(4.dp))
                Text(label, fontSize = 11.sp, color = MaterialTheme.colorScheme.primary)
            }
        }

        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            if (timer != null) {
                DropdownMenuItem(
                    text = { Text(t("Add 15 minutes")) },
                    onClick = { state.extendSleepTimer(15); open = false },
                )
                DropdownMenuItem(
                    text = { Text(t("Stop the timer")) },
                    onClick = { state.cancelSleepTimer(); open = false },
                )
                HorizontalDivider()
            }
            SLEEP_TIMER_PRESETS.forEach { minutes ->
                DropdownMenuItem(
                    text = { Text(t("{0} minutes", minutes)) },
                    // The one used last time is marked, since it is probably the one wanted again.
                    trailingIcon = if (minutes == lastMinutes) {
                        { Icon(Icons.Default.Check, null, Modifier.size(16.dp)) }
                    } else {
                        null
                    },
                    onClick = { state.startSleepTimer(minutes); open = false },
                )
            }
            DropdownMenuItem(
                text = { Text(t("When this track ends")) },
                onClick = { state.sleepAtEndOfTrack(); open = false },
            )
            HorizontalDivider()
            CustomMinutes { minutes -> state.startSleepTimer(minutes); open = false }
            HorizontalDivider()
            // How the timer ends, beside the timer: the menu stays open, so the choice is seen to take.
            Column(Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                Text(t("Fade out at the end"), fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(6.dp))
                SleepFadeChoice(fade, state::setSleepFade)
            }
        }
    }
}

/** Any number of minutes, for the people whose evening does not come in multiples of fifteen. */
@Composable
private fun CustomMinutes(start: (Int) -> Unit) {
    var text by remember { mutableStateOf("") }
    val minutes = text.toIntOrNull()?.takeIf { it in 1..720 }
    Row(Modifier.padding(horizontal = 12.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        OutlinedTextField(
            text,
            { text = it.filter(Char::isDigit).take(3) },
            label = { Text(t("Minutes"), fontSize = 11.sp) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier.width(110.dp).tracksTyping(),
        )
        Spacer(Modifier.width(8.dp))
        TextButton({ minutes?.let(start) }, enabled = minutes != null) { Text(t("Start")) }
    }
}
