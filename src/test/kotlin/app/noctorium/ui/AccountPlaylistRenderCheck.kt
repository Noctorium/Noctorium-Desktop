package app.noctorium.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import app.noctorium.account.NoctoriumUser
import app.noctorium.core.AppState
import app.noctorium.core.NoctoriumAccountState
import app.noctorium.desktopAppState
import app.noctorium.language.Language
import app.noctorium.language.Languages
import app.noctorium.playlists.PlaylistCloudKind
import app.noctorium.playlists.PlaylistCloudPreferences
import app.noctorium.settings.ThemePreset
import app.noctorium.settings.resolvedAccent
import app.noctorium.settings.themeColours
import kotlinx.coroutines.flow.MutableStateFlow
import java.io.File
import kotlin.test.Test

/**
 * Playlists on the Noctorium account: signed out, chosen, a deletion that failed, the question when stopping, and the
 * switch for other servers; at three widths, in English and in Russian. Off unless a folder is named:
 *
 *     ./gradlew :test --tests "*AccountPlaylistRenderCheck*" -Dnoctorium.renderNew=build/account
 */
class AccountPlaylistRenderCheck {
    @Test
    fun `playlists on the account draw at every width`() {
        val folder = System.getProperty("noctorium.renderNew")?.let(::File) ?: return
        try {
            for (language in listOf(Language.ENGLISH, Language.RUSSIAN)) for (width in listOf(520, 960, 1500)) {
                Languages.use(language)
                val name = "${language.name.lowercase().take(2)}-$width"
                shoot(folder, width, "out-$name", signedIn = false) { Panel(it, PlaylistCloudKind.NONE) }
                shoot(folder, width, "on-$name") { Panel(it, PlaylistCloudKind.ACCOUNT) }
                shoot(folder, width, "stop-$name") { StopAccountPlaylists(it) {} }
                shoot(folder, width, "people-$name") { PeopleCard(it, it.account.collectAsState().value.user!!, busy = false) }
            }
        } finally {
            Languages.use(Language.ENGLISH)
        }
    }

    @Composable
    private fun Panel(state: AppState, kind: PlaylistCloudKind) =
        NoctoriumPlaylistsSettingsPanel(state.settings.collectAsState().value.preferences.copy(playlistCloud = PlaylistCloudPreferences(kind)), state)

    @Suppress("UNCHECKED_CAST")
    private fun shoot(folder: File, width: Int, name: String, signedIn: Boolean = true, page: @Composable (AppState) -> Unit) {
        val state = desktopAppState()
        val tour = WindowTour(state, folder)
        try {
            state.setAnimations(false)
            state.setTheme(ThemePreset.NOCTORIUM_NIGHT)
            val account = AppState::class.java.getDeclaredField("mutableAccount").apply { isAccessible = true }.get(state) as MutableStateFlow<NoctoriumAccountState>
            if (signedIn) account.value = account.value.copy(user = NoctoriumUser(1, "ada@example.invalid", "Ada Lovelace", username = "ada"))
            tour.open(width, 760) {
                val preferences = state.settings.collectAsState().value.preferences
                MaterialTheme(noctoriumColorScheme(preferences.themeColours(), Color(preferences.resolvedAccent(null)))) {
                    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) { Column(Modifier.padding(20.dp)) { page(state) } }
                }
            }
            tour.capture(name, frames = 8)
        } finally {
            tour.close()
            state.close()
        }
    }
}
