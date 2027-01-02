package app.noctorium.ui

import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.Modifier
import app.noctorium.core.AppState
import app.noctorium.core.LibraryState
import app.noctorium.desktopAppState
import app.noctorium.domain.Artist
import app.noctorium.domain.Playlist
import app.noctorium.domain.ProviderType
import app.noctorium.domain.Track
import app.noctorium.language.Language
import app.noctorium.language.Languages
import app.noctorium.playlists.LocalPlaylist
import app.noctorium.playlists.emptyLikes
import app.noctorium.playlists.liked
import app.noctorium.settings.ThemePreset
import app.noctorium.settings.resolvedAccent
import app.noctorium.settings.themeColours
import kotlinx.coroutines.flow.MutableStateFlow
import java.io.File
import kotlin.test.Test

/**
 * Likes at every width, in both languages: its card over the services' own, its page, and its page with nothing in it.
 *
 *     ./gradlew :test --tests "*LikesRenderCheck*" -Dnoctorium.renderNew=build/likes
 */
class LikesRenderCheck {
    private val from = listOf(ProviderType.YOUTUBE_MUSIC, ProviderType.SOUNDCLOUD, ProviderType.BANDCAMP, ProviderType.DEEZER)

    private fun song(n: Int) = Track(
        from[n % 4], "likes-$n", if (n == 2) "The Somewhat Overlong Title of a Song That Nobody Has Ever Typed Out in Full" else "A song for the evening $n",
        listOf(Artist("a$n", if (n == 2) "The Overlong Philharmonic Orchestra of Somewhere Else Entirely" else "Someone $n", from[n % 4])), durationMs = 200_000, sourceUrl = "https://example.invalid/$n",
    )

    @Test
    fun `Likes draws at every width`() {
        val folder = System.getProperty("noctorium.renderNew")?.let(::File) ?: return
        val likes = (12 downTo 0).fold(emptyLikes()) { kept, n -> kept.liked(song(n), 1_000L - n) }
        val services = listOf(
            Playlist("LM", "Liked Music", ProviderType.YOUTUBE_MUSIC, trackCount = 1204, sourceUrl = ""),
            Playlist("likes", "Liked tracks", ProviderType.SOUNDCLOUD, trackCount = 381, sourceUrl = ""),
            Playlist("PL1", "Evenings", ProviderType.YOUTUBE_MUSIC, trackCount = 40, sourceUrl = ""),
        )
        val made = List(3) { LocalPlaylist.create("Made here $it", synced = true).copy(tracks = List(4, ::song)) }
        try {
            for (language in listOf(Language.ENGLISH, Language.RUSSIAN)) for (width in listOf(520, 960, 1500)) {
                Languages.use(language)
                val name = "${language.name.lowercase().take(2)}-$width"
                shoot(folder, width, "library-$name", LibraryState(localPlaylists = made + likes, playlists = services, loaded = true))
                shoot(folder, width, "page-$name", LibraryState(localPlaylists = listOf(likes), openLocalPlaylist = likes, loaded = true))
                if (width == 520) shoot(folder, width, "empty-$name", LibraryState(localPlaylists = listOf(emptyLikes()), openLocalPlaylist = emptyLikes(), loaded = true))
            }
        } finally {
            Languages.use(Language.ENGLISH)
        }
    }

    @Suppress("UNCHECKED_CAST")
    private fun shoot(folder: File, width: Int, name: String, library: LibraryState) {
        val state = desktopAppState()
        val tour = WindowTour(state, folder)
        try {
            state.setAnimations(false)
            state.setTheme(ThemePreset.NOCTORIUM_NIGHT)
            (AppState::class.java.getDeclaredField("mutableLibrary").apply { isAccessible = true }.get(state) as MutableStateFlow<LibraryState>).value =
                library.copy(loadedAtMillis = System.currentTimeMillis())
            tour.open(width, 760) {
                val preferences = state.settings.collectAsState().value.preferences
                MaterialTheme(noctoriumColorScheme(preferences.themeColours(), Color(preferences.resolvedAccent(null)))) {
                    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) { Column { LibraryScreen(state) } }
                }
            }
            tour.capture(name, frames = 8)
        } finally {
            tour.close()
            state.close()
        }
    }
}