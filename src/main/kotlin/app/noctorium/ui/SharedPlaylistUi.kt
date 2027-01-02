package app.noctorium.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Group
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.noctorium.account.PeopleReply
import app.noctorium.core.AppState
import app.noctorium.domain.ProviderType
import app.noctorium.language.t
import app.noctorium.playlists.LocalPlaylist
import app.noctorium.playlists.SharedInvite
import app.noctorium.ui.icons.Icon
import app.noctorium.ui.skins.AlertDialog
import app.noctorium.ui.skins.Button
import app.noctorium.ui.skins.LinearProgressIndicator
import app.noctorium.ui.skins.OutlinedButton
import app.noctorium.ui.skins.Surface
import app.noctorium.ui.skins.Text
import app.noctorium.ui.skins.TextButton

/** A friend asking the listener into a playlist, above the Library's own. */
@Composable
internal fun PlaylistInviteCard(invite: SharedInvite, state: AppState) {
    Surface(color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = .5f), shape = RoundedCornerShape(13.dp)) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 13.dp, vertical = 9.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Default.Group, null, Modifier.size(20.dp), tint = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.width(11.dp))
            Column(Modifier.weight(1f)) {
                Text(invite.title, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(t("{0} invites you to make it together", invite.from.name), color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp, maxLines = 3, overflow = TextOverflow.Ellipsis)
            }
            Spacer(Modifier.width(9.dp))
            TextButton({ state.answerPlaylistInvite(invite, join = false) }) { Text(t("Decline"), maxLines = 1) }
            Spacer(Modifier.width(4.dp))
            Button({ state.answerPlaylistInvite(invite, join = true) }) { Text(t("Join"), maxLines = 1) }
        }
    }
}

/** Who is in a shared playlist and, for its owner, putting them out of it and inviting friends. */
@Composable
internal fun SharedPeopleDialog(playlist: LocalPlaylist, state: AppState, dismiss: () -> Unit, friends: suspend () -> PeopleReply = state::friends) {
    val shared = playlist.shared ?: return
    var found by remember { mutableStateOf<PeopleReply?>(null) }
    LaunchedEffect(shared.owned) { if (shared.owned) found = friends() }
    AlertDialog(
        onDismissRequest = dismiss,
        title = { Text(t("Who is in it")) },
        text = {
            Column(Modifier.heightIn(max = 420.dp).verticalScroll(rememberScrollState())) {
                shared.members.forEach { member ->
                    PersonLine(member.name, member.avatarUrl, if (member.owner) t("Made it") else if (member.joined) "@${member.username}" else t("Invited, has not joined yet")) {
                        if (shared.owned && !member.owner) TextButton({ state.removeFromPlaylist(playlist.id, member) }) { Text(t("Remove"), maxLines = 1) }
                    }
                }
                if (!shared.owned) return@Column
                Spacer(Modifier.height(14.dp))
                Text(t("Invite friends"), fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(4.dp))
                val reply = found
                val others = reply?.people.orEmpty().filter { friend -> shared.members.none { it.username == friend.username } }
                when {
                    reply == null -> LinearProgressIndicator(Modifier.fillMaxWidth())
                    reply.error != null -> Text(reply.error!!, color = MaterialTheme.colorScheme.error, fontSize = 12.sp)
                    others.isEmpty() -> Text(
                        if (reply.people.isEmpty()) t("Friends are people who follow each other. Find them under You › Your Noctorium profile.") else t("All your friends are in it."),
                        color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp,
                    )
                    else -> others.forEach { friend ->
                        PersonLine(friend.name, friend.avatarUrl, "@${friend.username}") {
                            OutlinedButton({ state.inviteToPlaylist(playlist.id, friend) }) { Text(t("Invite"), maxLines = 1) }
                        }
                    }
                }
            }
        },
        confirmButton = { Button(dismiss) { Text(t("Done")) } },
    )
}

@Composable
private fun PersonLine(name: String, avatarUrl: String?, line: String, action: @Composable () -> Unit) {
    Row(Modifier.fillMaxWidth().padding(vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) {
        val circle = Modifier.size(36.dp).clip(CircleShape)
        if (avatarUrl != null) RemoteArtwork(avatarUrl, ProviderType.YOUTUBE_MUSIC, circle)
        else Box(circle.background(MaterialTheme.colorScheme.primaryContainer), contentAlignment = Alignment.Center) { Text(name.take(1).uppercase(), fontWeight = FontWeight.Bold) }
        Spacer(Modifier.width(11.dp))
        Column(Modifier.weight(1f)) {
            Text(name, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(line, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        action()
    }
}
