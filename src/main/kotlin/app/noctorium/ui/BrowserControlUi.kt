package app.noctorium.ui

import app.noctorium.language.t
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.SettingsRemote
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.noctorium.browserControl

/** Settings › Control from a browser: this app's player page for a browser on this computer, with its address and a QR code. */
@Composable
internal fun BrowserControlPanel() {
    val address by browserControl.address.collectAsState()
    var problem by remember { mutableStateOf<String?>(null) }
    val scheme = MaterialTheme.colorScheme
    SettingsPageColumn {
        SettingsPanelCard {
            CardHeading(Icons.Default.SettingsRemote, t("Control from a browser"))
            Spacer(Modifier.height(8.dp))
            Row(
                Modifier.fillMaxWidth().toggleable(address != null, role = Role.Switch) { problem = browserControl.turn(it) },
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text(t("Control from a browser"), fontWeight = FontWeight.SemiBold)
                    Text(
                        t("The whole player in a browser on this computer, such as a game's own browser like Steam's, or Noctorium Tauri as a remote. It answers this computer only, never the network."),
                        color = scheme.onSurfaceVariant,
                        fontSize = 12.sp,
                    )
                }
                Switch(address != null, onCheckedChange = null)
            }
            problem?.let {
                Spacer(Modifier.height(8.dp))
                Text(it, color = scheme.error, fontSize = 12.sp)
            }
            address?.let { link ->
                Spacer(Modifier.height(14.dp))
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    QrCode(link, Modifier.size(170.dp))
                    Column {
                        Text(t("Scan it, or open this address"), fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                        SelectionContainer { Text(link, fontSize = 12.sp, color = scheme.onSurfaceVariant) }
                        Spacer(Modifier.height(6.dp))
                        Text(
                            t("The key in it is what lets a browser in. It works on this computer only."),
                            fontSize = 12.sp,
                            color = scheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}
