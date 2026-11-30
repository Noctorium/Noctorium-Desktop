package app.noctorium.ui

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
        CardHeading(Icons.Default.Person, "People")
        Spacer(Modifier.height(12.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(username, { username = it }, label = { Text("Username") }, prefix = { Text("@") }, singleLine = true, modifier = Modifier.weight(1f).tracksTyping())
            Spacer(Modifier.width(9.dp))
            Button({ state.changeNoctoriumProfile("username", mapOf("username" to username)) }, enabled = !busy && username.isNotBlank() && username != mine) { Text("Save") }
        }
        Spacer(Modifier.height(10.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Private profile", fontSize = 13.sp)
                Text(
                    if (user.private) "Only friends see the rest of your profile. People can still find you." else "Public: everyone on Noctorium sees your profile.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp,
                )
            }
            Switch(user.private, { state.changeNoctoriumProfile("privacy", mapOf("private" to it.toString())) }, enabled = !busy)
        }
        Spacer(Modifier.height(14.dp))
        OutlinedTextField(
            people.query, state::searchPeople, label = { Text("Find people by username or name") }, singleLine = true,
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
        }
        Spacer(Modifier.height(6.dp))
        when {
            people.loading -> LinearProgressIndicator(Modifier.fillMaxWidth())
            people.found.isEmpty() && people.error == null -> Text(people.nobody, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
            else -> people.found.forEach { PersonRow(it, state, 36.dp, opened = false) }
        }
    }
}

@Composable
private fun PersonRow(person: Person, state: AppState, size: Dp, opened: Boolean) {
    Row(Modifier.fillMaxWidth().padding(vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) {
        Row(
            Modifier.weight(1f).clickable(onClickLabel = if (opened) "Close" else "Open profile") { if (opened) state.closePerson() else state.openPerson(person.username) },
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val circle = Modifier.size(size).clip(CircleShape)
            val picture = person.avatarUrl
            if (picture != null) RemoteArtwork(picture, ProviderType.YOUTUBE_MUSIC, circle)
            else Box(circle.background(MaterialTheme.colorScheme.primaryContainer), contentAlignment = Alignment.Center) { Text(person.name.take(1).uppercase(), fontWeight = FontWeight.Bold) }
            Spacer(Modifier.width(11.dp))
            Column {
                Text(person.name, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(person.line, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                if (opened && person.about.isNotEmpty()) Text(person.about, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
            }
        }
        if (opened) return@Row
        if (person.followsYou) TextButton({ state.removeFollower(person) }) { Text("Remove follower") }
        if (person.following) OutlinedButton({ state.followPerson(person) }) { Text(person.followLabel) } else Button({ state.followPerson(person) }) { Text(person.followLabel) }
    }
}
