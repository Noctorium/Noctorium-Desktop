package app.noctorium.ui

import app.noctorium.language.t
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Web
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import app.noctorium.ui.icons.Icon
import androidx.compose.material3.FilterChip
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.unit.sp
import app.noctorium.frontEnds
import app.noctorium.frontend.FrontEnd
import app.noctorium.frontend.FrontEndStatus
import app.noctorium.frontend.FrontEndVersions
import kotlinx.coroutines.launch

/**
 * Settings › Front end: other looks for Noctorium, downloaded here and opened over this app's engine. While one is
 * open, this window waits in the tray; closing the front-end brings it back.
 */
@Composable
internal fun FrontEndSettingsPanel() {
    val status by frontEnds.status.collectAsState()
    val versions by frontEnds.versions.collectAsState()
    var problem by remember { mutableStateOf<String?>(null) }
    var warned by remember { mutableStateOf<FrontEnd?>(null) }
    val scope = rememberCoroutineScope()
    fun download(frontEnd: FrontEnd) = scope.launch { problem = frontEnds.download(frontEnd) }
    warned?.let { frontEnd ->
        FrontEndWarning(frontEnd.warning.orEmpty(), confirm = { warned = null; download(frontEnd) }, cancel = { warned = null })
    }
    SettingsPageColumn {
        SettingsPanelCard {
            CardHeading(Icons.Default.Web, t("Front end"))
            Spacer(Modifier.height(8.dp))
            Text(
                t("Another look for Noctorium. It plays, signs in and keeps your library through this app, so it shows the same queue and the same songs. This window waits in the tray while it is open. Noctorium Overlay has a page of its own."),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 12.sp,
            )
            problem?.let {
                Spacer(Modifier.height(8.dp))
                Text(it, color = MaterialTheme.colorScheme.error, fontSize = 12.sp)
            }
            for (frontEnd in frontEnds.available) {
                Spacer(Modifier.height(12.dp))
                FrontEndRow(frontEnd, status[frontEnd] ?: FrontEndStatus.Absent, versions[frontEnd] ?: FrontEndVersions(),
                    download = { if (frontEnd.warning != null) warned = frontEnd else download(frontEnd) },
                    open = { problem = frontEnds.open(frontEnd) },
                    remove = { problem = frontEnds.remove(frontEnd) },
                )
            }
        }
        SettingsPanelCard { FrontEndUpdates() }
        SettingsPanelCard {
            val chosen by frontEnds.chosen.collectAsState()
            Text(t("Open with Noctorium"), fontWeight = FontWeight.SemiBold)
            Text(
                t("Opens in place of this window each time Noctorium starts. Closing it closes Noctorium, into the tray if Closes to the tray is on."),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 11.sp,
            )
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                val choices = listOf(null) + frontEnds.available.filter { it == chosen || status[it] == FrontEndStatus.Ready || status[it] == FrontEndStatus.Open }
                for (choice in choices) {
                    FilterChip(
                        selected = chosen == choice,
                        onClick = { frontEnds.choose(choice) },
                        label = { Text(choice?.title ?: t("None"), fontSize = 11.sp) },
                        modifier = Modifier.height(30.dp),
                    )
                }
            }
        }
    }
}

/** Whether the front-ends and the overlay are kept up to date by themselves, and a look right now. On both their pages. */
@Composable
internal fun FrontEndUpdates() {
    val on by frontEnds.keepUpdated.collectAsState()
    var said by remember { mutableStateOf<String?>(null) }
    var looking by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    ToggleRow(
        t("Keep front ends up to date"),
        t("Looks every six hours for newer versions of the front ends you downloaded and of Noctorium Overlay, and puts them in. One that is open is updated once you close it."),
        on,
    ) { frontEnds.keepUpdated(it) }
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        TextButton({
            looking = true
            said = null
            scope.launch {
                said = frontEnds.checkForUpdates(install = on) ?: t("Looked just now.")
                looking = false
            }
        }, enabled = !looking) { Text(if (looking) t("Looking…") else t("Look now")) }
        said?.let { Text(it, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.sp) }
    }
}

/** Where a downloaded front-end stands: its version, and what is becoming of a newer one. */
internal fun FrontEndVersions.inWords(): String? = installed?.let { here ->
    t("Version {0} · {1}", here, when {
        updating != null -> t("Updating…")
        waiting != null -> t("{0} goes in once it is closed", waiting)
        available != null -> t("{0} is out", available)
        else -> t("Up to date")
    })
}

/** A front-end's [FrontEnd.warning], over the whole window, confirmed before it is downloaded. */
@Composable
internal fun FrontEndWarning(warning: String, confirm: () -> Unit, cancel: () -> Unit) {
    Dialog(onDismissRequest = cancel, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.surface) {
            Column(Modifier.fillMaxSize().padding(48.dp), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(Icons.Default.ErrorOutline, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(56.dp))
                Spacer(Modifier.height(16.dp))
                Text(warning, fontSize = 18.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center, modifier = Modifier.widthIn(max = 560.dp))
                Spacer(Modifier.height(24.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedButton(cancel) { Text(t("Cancel")) }
                    Button(confirm, colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)) { Text(t("I understand, download")) }
                }
            }
        }
    }
}

@Composable
private fun FrontEndRow(frontEnd: FrontEnd, status: FrontEndStatus, versions: FrontEndVersions, download: () -> Unit, open: () -> Unit, remove: () -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Column(Modifier.weight(1f)) {
            Text(frontEnd.title, fontWeight = FontWeight.SemiBold)
            Text(
                when (status) {
                    is FrontEndStatus.Failed -> status.message
                    FrontEndStatus.Open -> t("Open now.")
                    else -> frontEnd.description
                },
                color = if (status is FrontEndStatus.Failed) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 11.sp,
            )
            versions.inWords()?.let { Text(it, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.sp) }
            ((status as? FrontEndStatus.Downloading)?.fraction ?: versions.updating)?.let { fraction ->
                LinearProgressIndicator(progress = { fraction }, modifier = Modifier.fillMaxWidth().padding(top = 6.dp))
            }
        }
        if (versions.available != null && versions.waiting == null && versions.updating == null) OutlinedButton(download) { Text(t("Update")) }
        when (status) {
            FrontEndStatus.Ready -> {
                TextButton(remove) { Text(t("Remove")) }
                Button(open) { Text(t("Open")) }
            }
            FrontEndStatus.Open -> Unit
            is FrontEndStatus.Downloading -> Unit
            else -> OutlinedButton(download) { Text(t("Download")) }
        }
    }
}
