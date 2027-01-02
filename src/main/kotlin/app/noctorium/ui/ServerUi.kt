package app.noctorium.ui

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Public
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.noctorium.account.NOCTORIUM_DOMAIN
import app.noctorium.account.NoctoriumServer
import app.noctorium.account.OTHER_SERVER_ABOUT
import app.noctorium.account.ServerChoice
import app.noctorium.core.AppState
import app.noctorium.language.t

/** Under signing in: which Noctorium server it is to, and choosing one somebody else runs. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ServerCard(state: AppState, choice: ServerChoice) {
    var choosing by remember(choice.current) { mutableStateOf(false) }
    var typed by remember(choice.current) { mutableStateOf("") }
    val quiet = MaterialTheme.colorScheme.onSurfaceVariant
    fun close() { choosing = false; state.forgetFoundServer() }

    SettingsPanelCard {
        CardHeading(Icons.Default.Public, t("Server"))
        Spacer(Modifier.height(8.dp))
        val found = choice.found
        when {
            found != null -> {
                ServerLines(found)
                Spacer(Modifier.height(6.dp))
                Text(found.signupsLine, color = quiet, fontSize = 12.sp)
                Spacer(Modifier.height(6.dp))
                Text(OTHER_SERVER_ABOUT, fontSize = 12.sp)
                Spacer(Modifier.height(12.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                    Button({ state.useServer(found) }, enabled = !choice.looking) { Text(t("Use this server")) }
                    TextButton(::close) { Text(t("Cancel")) }
                }
            }
            choosing -> {
                OutlinedTextField(
                    typed, { typed = it }, label = { Text(t("The server's address")) }, placeholder = { Text("music.example.com") }, singleLine = true,
                    modifier = Modifier.fillMaxWidth().tracksTyping(),
                )
                Spacer(Modifier.height(10.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                    Button({ state.findServer(typed) }, enabled = !choice.looking && typed.isNotBlank()) { Text(if (choice.looking) t("Looking…") else t("Look it up")) }
                    TextButton(::close) { Text(t("Cancel")) }
                }
            }
            else -> {
                if (choice.current == null) Text("Noctorium ($NOCTORIUM_DOMAIN)", fontSize = 13.sp) else {
                    ServerLines(choice.current!!)
                    Spacer(Modifier.height(6.dp))
                    Text(OTHER_SERVER_ABOUT, color = quiet, fontSize = 12.sp)
                }
                Spacer(Modifier.height(8.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                    OutlinedButton({ choosing = true }, enabled = !choice.looking) { Text(t("Use another server")) }
                    if (choice.current != null) TextButton({ state.useServer(null) }, enabled = !choice.looking) { Text(t("Go back to Noctorium's own")) }
                }
            }
        }
        choice.problem?.let {
            Spacer(Modifier.height(8.dp))
            Text(it, color = MaterialTheme.colorScheme.error, fontSize = 12.sp)
        }
    }
}

@Composable
private fun ServerLines(server: NoctoriumServer) {
    Text(server.name, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
    if (server.name != server.address) Text(server.address, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
}