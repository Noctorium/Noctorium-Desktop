package app.noctorium.ui

import app.noctorium.language.t
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.noctorium.core.AppState
import app.noctorium.domain.ProviderType
import app.noctorium.together.TogetherState
import app.noctorium.ui.icons.Icon
import app.noctorium.ui.skins.Button
import app.noctorium.ui.skins.GroupBox
import app.noctorium.ui.skins.OutlinedTextField
import app.noctorium.ui.skins.ScreenTitle
import app.noctorium.ui.skins.Switch
import app.noctorium.ui.skins.Text
import app.noctorium.ui.skins.TextButton
import app.noctorium.ui.skins.scrollingPage
import app.noctorium.ui.skins.skinned

/** Listen Together's own page, in the sidebar and the picture's menu on Home. */
@Composable
internal fun TogetherScreen(state: AppState) {
    val classic = skinned()
    Column(
        Modifier
            .fillMaxSize()
            .scrollingPage()
            .padding(horizontal = if (classic) 18.dp else 32.dp)
            .padding(top = if (classic) 16.dp else 28.dp, bottom = chromeBottom() + 32.dp),
    ) {
        ScreenTitle(t("Listen together"), 32.sp)
        Text(
            t("Start a room and send its code or link. Everyone in it hears the same song at the same moment, on a computer, a phone or in a browser."),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontSize = 13.sp,
        )
        Spacer(Modifier.height(if (classic) 14.dp else 20.dp))
        Column(Modifier.widthIn(max = 720.dp)) { TogetherCard(state) }
    }
}

/**
 * Listen Together: making or joining a room with other people, and, in one, its code to send
 * them, who is there, and whose the controls are. What plays is the player's own to show.
 */
@Composable
internal fun TogetherCard(state: AppState) {
    val together by state.together.collectAsState()
    val signedIn = state.account.collectAsState().value.signedIn
    TogetherPanel {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Default.Headphones, null, Modifier.size(20.dp), tint = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(t("Listen together"), fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                Text(together.says, fontSize = 12.sp, color = ink(.62f))
            }
            if (together.inRoom) TextButton(state::leaveRoom) { Text(t("Leave")) }
        }
        together.message?.let {
            Spacer(Modifier.height(8.dp))
            Text(it, fontSize = 12.sp, color = MaterialTheme.colorScheme.primary)
        }
        Spacer(Modifier.height(10.dp))
        when {
            together.inRoom -> InTheRoom(together, state)
            !signedIn -> {
                Text(t("Rooms are for people with a Noctorium account."), fontSize = 12.sp, color = ink(.62f))
                Spacer(Modifier.height(8.dp))
                Button({ openSettingsPage(state, SettingsPage.ACCOUNT) }) { Text(t("Sign in")) }
            }
            else -> MakeOrJoin(together.busy, state)
        }
    }
}

@Composable
private fun TogetherPanel(content: @Composable ColumnScope.() -> Unit) {
    if (skinned()) {
        GroupBox(Modifier.fillMaxWidth(), content = content)
        return
    }
    Surface(shape = RoundedCornerShape(16.dp), color = ink(.045f), border = BorderStroke(1.dp, ink(.07f)), modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(horizontal = 16.dp, vertical = 12.dp), content = content)
    }
}

@Composable
private fun MakeOrJoin(busy: Boolean, state: AppState) {
    var code by remember { mutableStateOf("") }
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Button(state::startRoom, enabled = !busy) { Text(t("Start a room")) }
        OutlinedTextField(
            code,
            { code = it.take(80) },
            label = { Text(t("Room code or link")) },
            singleLine = true,
            modifier = Modifier.widthIn(max = 260.dp).weight(1f, fill = false).tracksTyping(),
        )
        Button({ state.joinRoom(code) }, enabled = !busy && code.isNotBlank()) { Text(t("Join")) }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun InTheRoom(together: TogetherState, state: AppState) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(together.code.orEmpty(), fontSize = 24.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
        Spacer(Modifier.width(14.dp))
        TextButton(state::copyRoomLink) { Text(t("Copy link")) }
    }
    Spacer(Modifier.height(8.dp))
    FlowRow(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        together.view?.members.orEmpty().forEach { member ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                member.avatar?.let {
                    RemoteArtwork(it, ProviderType.YOUTUBE_MUSIC, Modifier.size(24.dp).clip(CircleShape))
                    Spacer(Modifier.width(7.dp))
                }
                Text(if (member.host) t("{0} (host)", member.name) else member.name, fontSize = 13.sp)
            }
        }
    }
    if (together.isHost) {
        Spacer(Modifier.height(10.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Switch(together.view?.room?.everyone == true, state::setRoomForEveryone)
            Spacer(Modifier.width(10.dp))
            Text(t("Everyone can play, pause and skip"), fontSize = 13.sp)
        }
        Spacer(Modifier.height(6.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Switch(together.view?.room?.party == true, state::setRoomParty)
            Spacer(Modifier.width(10.dp))
            Text(t("Party: friends with a Noctorium account add songs from their phone's browser, no app needed"), fontSize = 13.sp)
        }
    }
    together.partyLink?.let { link ->
        Spacer(Modifier.height(12.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            QrCode(link, Modifier.size(150.dp))
            Spacer(Modifier.width(14.dp))
            Column {
                Text(t("Scan to add songs"), fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                Text(link.substringAfter("://"), fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}
