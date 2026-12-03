package app.noctorium.ui

import app.noctorium.core.Destination
import app.noctorium.desktopAppState
import app.noctorium.playlists.SmartPlaylists
import app.noctorium.settings.ThemePreset
import java.io.File
import kotlin.test.Test

/**
 * What 0.51 adds, pictured: the mini player in a dark and a light theme, Crossfade in Settings, and a smart playlist.
 * Off unless a folder is named:
 *
 *     ./gradlew :test --tests "*NewFeaturesRenderCheck*" -Dnoctorium.renderNew=build/new
 */
class NewFeaturesRenderCheck {

    @Test
    fun `the mini player, crossfade and a smart playlist`() {
        val root = System.getProperty("noctorium.renderNew")?.let(::File) ?: return
        val state = desktopAppState()
        val tour = WindowTour(state, root)
        try {
            state.setAnimations(false)
            state.setUpdateCheckOnLaunch(false)
            listOf(ThemePreset.NOCTORIUM_NIGHT, ThemePreset.AYU_LIGHT).forEach { theme ->
                state.setTheme(theme)
                tour.open(MINI_PLAYER_WIDTH.value.toInt(), MINI_PLAYER_HEIGHT.value.toInt()) {
                    NoctoriumLook(state) { MiniPlayer(state, expand = {}) }
                }
                tour.fill()
                tour.capture("mini-${theme.name.lowercase()}", frames = 12)
            }
            state.setTheme(ThemePreset.NOCTORIUM_NIGHT)
            state.setCrossfade(5)
            tour.open(1280, 800)
            tour.fill()
            tour.settingsPage("PLAYBACK_QUEUE", "Crossfade")
            tour.capture("settings-crossfade", frames = 60)

            // The songs in the fixtures' playlists, as no history is kept in the test's own folder.
            val (name, rules) = SmartPlaylists.READY_MADE.first { it.first == "Short songs" }
            state.createSmartPlaylist(name, rules)?.let(state::openLocalPlaylist)
            tour.go(Destination.LIBRARY)
            tour.capture("smart-playlist", frames = 20)
        } finally {
            tour.close()
            state.close()
        }
    }
}
