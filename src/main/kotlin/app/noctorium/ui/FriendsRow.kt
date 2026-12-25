package app.noctorium.ui

import app.noctorium.language.t
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.noctorium.account.Person
import app.noctorium.core.AppState
import app.noctorium.domain.ProviderType
import app.noctorium.ui.skins.SectionTitle
import app.noctorium.ui.skins.Surface
import app.noctorium.ui.skins.Text
import app.noctorium.ui.skins.TextButton

/** Home's Friends row: who shows what they play and is playing now, to play it too or to join them. */
@Composable
internal fun FriendsRow(friends: List<Person>, state: AppState) {
    Column(Modifier.padding(vertical = 14.dp)) {
        SectionTitle(t("Friends"), 21.sp)
        Text(t("What they are playing now"), color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = .8f), fontSize = 12.sp)
        Spacer(Modifier.height(14.dp))
        Shelf(16.dp) { items(friends, key = Person::username) { FriendCard(it, state) } }
    }
}

@Composable
private fun FriendCard(person: Person, state: AppState) {
    val track = person.nowPlaying ?: return
    Surface(color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = .42f), shape = RoundedCornerShape(14.dp)) {
        Column(Modifier.width(280.dp).padding(start = 12.dp, end = 12.dp, top = 12.dp, bottom = 4.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                val circle = Modifier.size(44.dp).clip(CircleShape)
                val picture = person.avatarUrl
                if (picture != null) RemoteArtwork(picture, ProviderType.YOUTUBE_MUSIC, circle)
                else Box(circle.background(MaterialTheme.colorScheme.primaryContainer), contentAlignment = Alignment.Center) { Text(person.name.take(1).uppercase(), fontWeight = FontWeight.Bold) }
                Spacer(Modifier.width(11.dp))
                Column(Modifier.weight(1f)) {
                    Text(person.name, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(track.title, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    if (track.artist.isNotBlank()) Text(track.artist, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            Row {
                TextButton({ state.playWhatTheyPlay(track) }) { Text(t("Play it too"), fontSize = 12.sp) }
                person.room?.let { room -> TextButton({ state.joinRoom(room) }) { Text(t("Listen together"), fontSize = 12.sp) } }
            }
        }
    }
}
