package app.noctorium.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.geometry.Offset
import app.noctorium.core.NoctoriumAccountState
import app.noctorium.account.NoctoriumUser
import app.noctorium.account.PeopleReply
import app.noctorium.account.Person
import app.noctorium.core.AppState
import app.noctorium.core.Destination
import app.noctorium.desktopAppState
import app.noctorium.domain.Artist
import app.noctorium.domain.ProviderType
import app.noctorium.domain.Track
import app.noctorium.language.Language
import app.noctorium.language.Languages
import app.noctorium.playlists.LocalPlaylist
import app.noctorium.playlists.SharedInvite
import app.noctorium.playlists.SharedMember
import app.noctorium.playlists.SharedPart
import app.noctorium.playlists.SharedPlaylists
import app.noctorium.playlists.SharedSong
import app.noctorium.settings.ThemePreset
import app.noctorium.settings.resolvedAccent
import app.noctorium.settings.themeColours
import kotlinx.coroutines.flow.MutableStateFlow
import java.io.File
import kotlin.test.Test

/**
 * Playlists made with friends: the Library with an invite, one opened as its owner and as somebody in it, an empty one,
 * and who is in it; narrow, medium and wide, in English and in Russian, with long names. Off unless a folder is named:
 *
 *     ./gradlew :test --tests "*SharedPlaylistRenderCheck*" -Dnoctorium.renderNew=build/shared
 */
class SharedPlaylistRenderCheck {
    private val long = "The Somewhat Overlong Philharmonic Orchestra of Somewhere Else Entirely"

    private val songs = (1..7).map { n ->
        Track(ProviderType.SOUNDCLOUD, "$n", if (n == 2) long else "Evening song $n", listOf(Artist("", "Someone $n", ProviderType.SOUNDCLOUD)), durationMs = 200_000, sourceUrl = "https://example.invalid/$n")
    }
    private val members = listOf(
        SharedMember("ada", "Ada Lovelace", owner = true),
        SharedMember("very_long_username_1", long),
        SharedMember("bo", "Bo", joined = false),
    )

    private fun shared(owned: Boolean, tracks: List<Track> = songs, people: List<SharedMember> = members, title: String = "Road trip") = LocalPlaylist(
        "shared", title, tracks, shared = SharedPart("1", owned, people, tracks.mapIndexed { i, t -> t.queueKey to SharedSong(i + 1L, if (i % 2 == 0) "ada" else "very_long_username_1") }.toMap()),
    )

    @Test
    fun `playlists made with friends draw at every width`() {
        val folder = System.getProperty("noctorium.renderNew")?.let(::File) ?: return
        try {
            for (language in listOf(Language.ENGLISH, Language.RUSSIAN)) for (width in listOf(760, 960, 1500)) {
                Languages.use(language)
                val name = "${language.name.lowercase().take(2)}-$width"
                window(folder) { state, tour -> pages(state, tour, width, name) }
                window(folder) { state, tour ->
                    plain(state)
                    val friends = listOf(Person("cy", "Cy"), Person("a_friend_with_a_long_name", long), Person("bo", "Bo"))
                    tour.open(width, 760) {
                        val preferences = state.settings.collectAsState().value.preferences
                        MaterialTheme(noctoriumColorScheme(preferences.themeColours(), Color(preferences.resolvedAccent(null)))) {
                            SharedPeopleDialog(shared(owned = true), state, {}, { PeopleReply(friends) })
                        }
                    }
                    tour.capture("people-$name", frames = 10)
                }
            }
        } finally {
            Languages.use(Language.ENGLISH)
        }
    }

    private fun window(folder: File, draw: (AppState, WindowTour) -> Unit) {
        val state = desktopAppState()
        val tour = WindowTour(state, folder)
        try { draw(state, tour) } finally { tour.close(); state.close() }
    }

    private fun plain(state: AppState) {
        state.setAnimations(false)
        state.setUpdateCheckOnLaunch(false)
        state.setTheme(ThemePreset.NOCTORIUM_NIGHT)
    }

    private fun pages(state: AppState, tour: WindowTour, width: Int, name: String) {
        plain(state)
        tour.open(width, 800)
        repeat(300) { if (state.ui.value.homeLoading) tour.settle(1) }
        tour.fill()
        val manager = AppState::class.java.getDeclaredField("sharedPlaylists").apply { isAccessible = true }.get(state)
        @Suppress("UNCHECKED_CAST")
        val invites = SharedPlaylists::class.java.getDeclaredField("mutableInvites").apply { isAccessible = true }.get(manager) as MutableStateFlow<List<SharedInvite>>
        invites.value = listOf(SharedInvite("x", "Autumn, $long", members[1]))
        tour.library { it.copy(localPlaylists = listOf(shared(owned = true), LocalPlaylist("own", "My own", songs.take(3)))) }
        tour.go(Destination.LIBRARY)
        tour.capture("library-$name", frames = 6)
        if (width == 760) {
            @Suppress("UNCHECKED_CAST")
            val account = AppState::class.java.getDeclaredField("mutableAccount").apply { isAccessible = true }.get(state) as MutableStateFlow<NoctoriumAccountState>
            account.value = account.value.copy(user = NoctoriumUser(1, "ada@example.invalid", "Ada Lovelace"))
            tour.click(Offset(330f, 153f))
            tour.capture("new-$name", frames = 8)
            account.value = account.value.copy(user = null)
            tour.capture("new-signed-out-$name", frames = 8)
            tour.press(androidx.compose.ui.input.key.Key.Escape, 27.toChar())
        }
        for ((case, playlist) in listOf(
            "owner" to shared(owned = true),
            "member" to shared(owned = false, title = long),
            "empty" to shared(owned = true, tracks = emptyList(), people = members.take(1)),
            "own" to LocalPlaylist("own", "My own", songs.take(3)),
        )) {
            tour.library { it.copy(localPlaylists = listOf(playlist), openLocalPlaylist = playlist, openPlaylist = null, notice = null) }
            tour.capture("$case-$name", frames = 6)
        }
    }
}
