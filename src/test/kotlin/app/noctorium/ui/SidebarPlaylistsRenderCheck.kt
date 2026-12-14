package app.noctorium.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import app.noctorium.desktopAppState
import app.noctorium.domain.Playlist
import app.noctorium.domain.ProviderType
import app.noctorium.playlists.LocalPlaylist
import app.noctorium.settings.ServiceBadgeStyle
import app.noctorium.settings.resolvedAccent
import app.noctorium.settings.themeColours
import java.io.File
import kotlin.test.Test

/**
 * The sidebar's playlists with their icons and badges -- liked songs, a cover, an artist, none, a Noctorium playlist --
 * at both spacings, and a Noctorium and a service playlist's rows in the Library, with the badges as marks (left) and
 * as letters (right). Off unless a folder is named, and the cover needs the network:
 *
 *     ./gradlew :test --tests "*SidebarPlaylistsRenderCheck*" -Dnoctorium.renderBars=build/bars
 */
class SidebarPlaylistsRenderCheck {

    @Test
    fun `the sidebar's playlists draw with icons`() {
        val folder = System.getProperty("noctorium.renderBars")?.let(::File) ?: return
        folder.mkdirs()
        val cover = "https://i.ytimg.com/vi/FGBhQbmPwH8/hqdefault.jpg"
        val mine = LocalPlaylist("gym", "Gym mix")
        val theirs = Playlist("chill", "Chill", ProviderType.YOUTUBE_MUSIC, ownerName = "Me", artworkUrl = cover, trackCount = 40)
        val state = desktopAppState()
        try {
            val scene = ImageComposeScene(1040, 520, Density(1f)) {
                val preferences = state.settings.collectAsState().value.preferences
                MaterialTheme(colorScheme = noctoriumColorScheme(preferences.themeColours(), Color(preferences.resolvedAccent(null)))) {
                    Row(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surfaceContainer).padding(8.dp)) {
                        for (style in listOf(ServiceBadgeStyle.MARKS, ServiceBadgeStyle.LETTERS)) {
                            CompositionLocalProvider(LocalServiceBadgeStyle provides style) {
                                Column(Modifier.width(196.dp)) {
                                    for (compact in listOf(false, true)) {
                                        val yt: @androidx.compose.runtime.Composable () -> Unit = { ProviderBadge(ProviderType.YOUTUBE_MUSIC, compact = true) }
                                        SidebarPlaylist("Liked Music", compact, { SidebarPlaylistIcon(null, null, Icons.Default.Favorite) }, yt) {}
                                        SidebarPlaylist("Daft Punk mix with a long name", compact, { SidebarPlaylistIcon(cover, ProviderType.YOUTUBE_MUSIC) }, yt) {}
                                        SidebarPlaylist("Daft Punk", compact, { SidebarPlaylistIcon(cover, ProviderType.YOUTUBE_MUSIC, Icons.Default.Person, CircleShape) }, yt) {}
                                        SidebarPlaylist("Gym mix", compact, { SidebarPlaylistIcon(null, null) }, { NoctoriumBadge() }) {}
                                    }
                                }
                                Spacer(Modifier.width(12.dp))
                                Column(Modifier.width(300.dp)) {
                                    LocalPlaylistRow(mine, state) {}
                                    Spacer(Modifier.height(9.dp))
                                    PlaylistRow(theirs) {}
                                }
                                Spacer(Modifier.width(12.dp))
                            }
                        }
                    }
                }
            }
            try {
                // The covers load off the UI thread and fade in, so draw frames until they have.
                for (frame in 0..80) { scene.render(frame * 100_000_000L); Thread.sleep(100) }
                File(folder, "sidebar-playlists.png").writeBytes(scene.render(9_000_000_000L).encodeToData()!!.bytes)
            } finally {
                scene.close()
            }
        } finally {
            state.close()
        }
    }
}
