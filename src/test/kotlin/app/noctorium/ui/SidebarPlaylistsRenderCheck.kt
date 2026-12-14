package app.noctorium.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import app.noctorium.desktopAppState
import app.noctorium.domain.ProviderType
import app.noctorium.settings.resolvedAccent
import app.noctorium.settings.themeColours
import java.io.File
import kotlin.test.Test

/**
 * The sidebar's playlists with their icons -- liked songs, a cover, an artist, none -- at both spacings, off screen.
 * Off unless a folder is named, and the cover needs the network:
 *
 *     ./gradlew :test --tests "*SidebarPlaylistsRenderCheck*" -Dnoctorium.renderBars=build/bars
 */
class SidebarPlaylistsRenderCheck {

    @Test
    fun `the sidebar's playlists draw with icons`() {
        val folder = System.getProperty("noctorium.renderBars")?.let(::File) ?: return
        folder.mkdirs()
        val cover = "https://i.ytimg.com/vi/FGBhQbmPwH8/hqdefault.jpg"
        val state = desktopAppState()
        try {
            val scene = ImageComposeScene(196, 340, Density(1f)) {
                val preferences = state.settings.collectAsState().value.preferences
                MaterialTheme(colorScheme = noctoriumColorScheme(preferences.themeColours(), Color(preferences.resolvedAccent(null)))) {
                    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surfaceContainer).padding(vertical = 8.dp)) {
                        for (compact in listOf(false, true)) {
                            SidebarPlaylist("Liked songs", compact, { SidebarPlaylistIcon(null, null, Icons.Default.Favorite) }) {}
                            SidebarPlaylist("Daft Punk mix with a long name", compact, { SidebarPlaylistIcon(cover, ProviderType.YOUTUBE_MUSIC) }) {}
                            SidebarPlaylist("Daft Punk", compact, { SidebarPlaylistIcon(cover, ProviderType.YOUTUBE_MUSIC, Icons.Default.Person, CircleShape) }) {}
                            SidebarPlaylist("No cover", compact, { SidebarPlaylistIcon(null, null) }) {}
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
