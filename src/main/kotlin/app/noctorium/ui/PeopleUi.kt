package app.noctorium.ui

import app.noctorium.language.t
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.noctorium.account.NoctoriumUser
import app.noctorium.account.PeopleList
import app.noctorium.account.Person
import app.noctorium.core.AppState
import app.noctorium.domain.ProviderType

/**
 * People, on the account screen: the listener's username and whether their profile is public, and finding and
 * following others. Two people who follow each other are friends.
 */
@Composable
internal fun PeopleCard(state: AppState, user: NoctoriumUser, busy: Boolean) {
    // A service from before usernames has no people either.
    val mine = user.username ?: return
    val people by state.people.collectAsState()
    var username by remember(mine) { mutableStateOf(mine) }
    LaunchedEffect(mine) { state.showPeople(PeopleList.FRIENDS) }
    SettingsPanelCard {
        CardHeading(Icons.Default.Person, t("People"))
        Spacer(Modifier.height(12.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(username, { username = it }, label = { Text(t("Username")) }, prefix = { Text("@") }, singleLine = true, modifier = Modifier.weight(1f).tracksTyping())
            Spacer(Modifier.width(9.dp))
            Button({ state.changeNoctoriumProfile("username", mapOf("username" to username)) }, enabled = !busy && username.isNotBlank() && username != mine) { Text(t("Save")) }
        }
        Spacer(Modifier.height(10.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(t("Private profile"), fontSize = 13.sp)
                Text(
                    if (user.private) t("Only friends see the rest of your profile. People can still find you.") else t("Public: everyone on Noctorium sees your profile."),
                    color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp,
                )
            }
            Switch(user.private, { state.changeNoctoriumProfile("privacy", mapOf("private" to it.toString())) }, enabled = !busy)
        }
        Spacer(Modifier.height(6.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(t("Share what I'm playing"), fontSize = 13.sp)
                Text(t("What you play now and played last, on your profile, for whoever can see it."), color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
            }
            Switch(user.shareListening, { state.changeNoctoriumProfile("share-listening", mapOf("shareListening" to it.toString())) }, enabled = !busy)
        }
        Row(Modifier.padding(top = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(t("Show friends what I'm playing"), fontSize = 13.sp)
                Text(app.noctorium.account.FRIENDS_ACTIVITY_ABOUT, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
            }
            Switch(user.friendsActivity, { state.changeNoctoriumProfile("friends-activity", mapOf("friendsActivity" to it.toString())) }, enabled = !busy)
        }
        Row(Modifier.padding(top = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f).padding(end = 12.dp)) {
                Text(t("Let people on other servers find me"), fontSize = 13.sp)
                Text(app.noctorium.account.FINDABLE_ABOUT, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
                state.server.collectAsState().value.fullName(mine)?.let { Text(t("There you are {0}.", it), color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp) }
            }
            Switch(user.findable, { state.changeNoctoriumProfile("findable", mapOf("findable" to it.toString())) }, enabled = !busy)
        }
        Spacer(Modifier.height(14.dp))
        OutlinedTextField(
            people.query, state::searchPeople, label = { Text(t("Find people by username or name")) }, singleLine = true,
            modifier = Modifier.fillMaxWidth().tracksTyping(),
        )
        if (!people.searching) {
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                PeopleList.entries.forEach { list ->
                    FilterChip(people.list == list, { state.showPeople(list) }, label = { Text("${list.label} ${user.count(list)}") })
                }
            }
        }
        people.error?.let {
            Spacer(Modifier.height(8.dp))
            Text(it, color = MaterialTheme.colorScheme.error, fontSize = 12.sp)
        }
        people.opened?.let { person ->
            Spacer(Modifier.height(10.dp))
            PersonRow(person, state, 48.dp, opened = true)
            PersonListening(person, state)
        }
        Spacer(Modifier.height(6.dp))
        when {
            people.loading -> LinearProgressIndicator(Modifier.fillMaxWidth())
            people.found.isEmpty() && people.error == null -> Text(people.nobody, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
            else -> people.found.forEach { PersonRow(it, state, 36.dp, opened = false) }
        }
    }
}

/** Search's Users: the people found as the name is typed, and the one opened, with what they are listening to. */
@Composable
internal fun UsersResults(state: AppState, modifier: Modifier = Modifier) {
    val people by state.people.collectAsState()
    Column(modifier.widthIn(max = 860.dp).fillMaxWidth()) {
        people.error?.let { Text(it, color = MaterialTheme.colorScheme.error, fontSize = 13.sp, modifier = Modifier.padding(vertical = 6.dp)) }
        people.opened?.let {
            PersonRow(it, state, 56.dp, opened = true)
            PersonListening(it, state)
            HorizontalDivider(Modifier.padding(vertical = 10.dp))
        }
        when {
            people.loading -> LinearProgressIndicator(Modifier.fillMaxWidth())
            !people.searching -> Text(t("Type a username or a name."), color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 13.sp)
            people.found.isEmpty() && people.error == null -> Text(people.nobody, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 13.sp)
            else -> people.found.forEach { PersonRow(it, state, 40.dp, opened = false) }
        }
    }
}

/** What an opened profile's owner plays now and played last, where they let it be seen. */
@Composable
internal fun PersonListening(person: Person, state: AppState) {
    if (!person.visible) return
    val plays = person.recentPlays
    if (plays == null) {
        Text(t("{0} keeps what they listen to to themselves.", person.name), color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp, modifier = Modifier.padding(vertical = 4.dp))
        return
    }
    val now = person.nowPlaying
    Text(t("Now playing"), fontSize = 13.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 8.dp, bottom = 4.dp))
    if (now == null) Text(t("Nothing right now."), color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
    else Row(verticalAlignment = Alignment.CenterVertically) {
        now.artworkUrl?.let { RemoteArtwork(it, ProviderType.YOUTUBE_MUSIC, Modifier.size(52.dp).clip(MaterialTheme.shapes.small)) }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(now.title, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(now.artist, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        TextButton({ state.playWhatTheyPlay(now) }) { Text(t("Play it here")) }
    }
    if (plays.isNotEmpty()) {
        Text(t("Recently played"), fontSize = 13.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 12.dp, bottom = 2.dp))
        plays.forEach { play ->
            Text("${play.title} · ${play.artist}", fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(vertical = 2.dp))
        }
    }
}

@Composable
internal fun PersonRow(person: Person, state: AppState, size: Dp, opened: Boolean) {
    Row(Modifier.fillMaxWidth().padding(vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) {
        Row(
            Modifier.weight(1f).clickable(onClickLabel = if (opened) t("Close") else t("Open profile")) { if (opened) state.closePerson() else state.openPerson(person.username) },
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val circle = Modifier.size(size).clip(CircleShape)
            val picture = person.avatarUrl
            if (picture != null) RemoteArtwork(picture, ProviderType.YOUTUBE_MUSIC, circle)
            else Box(circle.background(MaterialTheme.colorScheme.primaryContainer), contentAlignment = Alignment.Center) { Text(person.name.take(1).uppercase(), fontWeight = FontWeight.Bold) }
            Spacer(Modifier.width(11.dp))
            Column {
                Text(person.name, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(person.line, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp, maxLines = if (opened) 4 else 1, overflow = TextOverflow.Ellipsis)
                if (opened && person.about.isNotEmpty()) Text(person.about, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
            }
        }
        if (opened) return@Row
        if (person.followsYou) TextButton({ state.removeFollower(person) }) { Text(t("Remove follower")) }
        if (person.following) OutlinedButton({ state.followPerson(person) }) { Text(person.followLabel) } else Button({ state.followPerson(person) }) { Text(person.followLabel) }
    }
}
