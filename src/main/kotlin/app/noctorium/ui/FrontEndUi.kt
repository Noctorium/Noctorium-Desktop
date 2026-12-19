package app.noctorium.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Web
import androidx.compose.material3.Button
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.noctorium.frontEnds
import app.noctorium.frontend.FrontEnd
import app.noctorium.frontend.FrontEndStatus
import kotlinx.coroutines.launch

/**
 * Settings › Front end: other looks for Noctorium, downloaded here and opened over this app's engine. While one is
 * open, this window waits in the tray; closing the front-end brings it back.
 */
@Composable
internal fun FrontEndSettingsPanel() {
    val status by frontEnds.status.collectAsState()
    var problem by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    SettingsPageColumn {
        SettingsPanelCard {
            CardHeading(Icons.Default.Web, "Front end")
            Spacer(Modifier.height(8.dp))
            Text(
                "Another look for Noctorium. It plays, signs in and keeps your library through this app, so it shows the same queue and the same songs. This window waits in the tray while it is open.",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 12.sp,
            )
            problem?.let {
                Spacer(Modifier.height(8.dp))
                Text(it, color = MaterialTheme.colorScheme.error, fontSize = 12.sp)
            }
            for (frontEnd in frontEnds.available) {
                Spacer(Modifier.height(12.dp))
                FrontEndRow(frontEnd, status[frontEnd] ?: FrontEndStatus.Absent,
                    download = { scope.launch { problem = frontEnds.download(frontEnd) } },
                    open = { problem = frontEnds.open(frontEnd) },
                    remove = { frontEnds.remove(frontEnd); problem = null },
                )
            }
        }
    }
}

@Composable
private fun FrontEndRow(frontEnd: FrontEnd, status: FrontEndStatus, download: () -> Unit, open: () -> Unit, remove: () -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Column(Modifier.weight(1f)) {
            Text(frontEnd.title, fontWeight = FontWeight.SemiBold)
            Text(
                when (status) {
                    is FrontEndStatus.Failed -> status.message
                    FrontEndStatus.Open -> "Open now."
                    else -> frontEnd.description
                },
                color = if (status is FrontEndStatus.Failed) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 11.sp,
            )
            if (status is FrontEndStatus.Downloading) {
                LinearProgressIndicator(progress = { status.fraction }, modifier = Modifier.fillMaxWidth().padding(top = 6.dp))
            }
        }
        when (status) {
            FrontEndStatus.Ready -> {
                TextButton(remove) { Text("Remove") }
                Button(open) { Text("Open") }
            }
            FrontEndStatus.Open -> Unit
            is FrontEndStatus.Downloading -> Unit
            else -> OutlinedButton(download) { Text("Download") }
        }
    }
}
