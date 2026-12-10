package app.noctorium.ui

import app.noctorium.core.Destination
import app.noctorium.desktopAppState
import app.noctorium.settings.BarElement
import app.noctorium.settings.BarZone
import app.noctorium.settings.NowPlayingBlock
import app.noctorium.settings.PageMotion
import app.noctorium.settings.PartSize
import app.noctorium.settings.SurfaceStyle
import app.noctorium.settings.ThemePreset
import app.noctorium.settings.VisualiserPlace
import app.noctorium.settings.VisualiserStyle
import java.io.File
import kotlin.test.Test

/**
 * The 2026-12-10 changes in the whole window: snow under Liquid glass, Material 3 Expressive, the visualiser under
 * the cover, and the player bar and Now playing editors. Off unless a folder is named:
 *
 *     ./gradlew :test --tests "*EditorsRenderCheck*" -Dnoctorium.renderEditors=build/editors
 */
class EditorsRenderCheck {
    @Test
    fun `snow, expressive, the visualiser and the editors draw`() {
        val root = System.getProperty("noctorium.renderEditors")?.let(::File) ?: return
        val state = desktopAppState()
        val tour = WindowTour(state, root)
        try {
            state.setUpdateCheckOnLaunch(false)
            state.setTheme(ThemePreset.NOCTORIUM_NIGHT)
            tour.open(1280, 800)
            tour.fill()

            state.setSurfaceStyle(SurfaceStyle.GLASS)
            state.setPageMotion(PageMotion.SNOW)
            tour.go(Destination.HOME)
            tour.capture("snow-under-glass", frames = 30)
            state.setPageMotion(PageMotion.NONE)
            state.setSurfaceStyle(SurfaceStyle.SOLID)

            state.setMaterialExpressive(true)
            tour.capture("expressive-home", frames = 12)
            tour.settingsPage("THEME")
            tour.capture("expressive-settings", frames = 12)
            state.setMaterialExpressive(false)

            state.setVisualiser(VisualiserStyle.BARS)
            state.setVisualiserPlace(VisualiserPlace.UNDER_COVER)
            tour.go(Destination.NOW_PLAYING)
            tour.capture("visualiser-under-cover", frames = 12)
            state.setVisualiserPlace(VisualiserPlace.BEHIND)
            tour.capture("visualiser-behind", frames = 12)
            state.setVisualiserPlace(VisualiserPlace.BUTTON)

            state.editPlayerBar {
                copy(on = true, height = 80)
                    .with(BarElement.SHUFFLE) { copy(shown = true) }
                    .with(BarElement.PREVIOUS) { copy(shown = true) }
                    .with(BarElement.REPEAT) { copy(shown = true) }
                    .with(BarElement.TIME) { copy(shown = true, zone = BarZone.END) }
                    .with(BarElement.PLAY) { copy(size = PartSize.LARGE) }
            }
            tour.open(1280, 3600)
            tour.fill()
            tour.settingsPage("PLAYER_BAR", "Edit the player bar")
            tour.capture("player-bar-editor", frames = 16)

            state.editNowPlaying {
                copy(on = true)
                    .with(NowPlayingBlock.UP_NEXT) { copy(shown = true) }
                    .with(NowPlayingBlock.VISUALISER) { copy(shown = true) }
                    .moved(NowPlayingBlock.TITLE, -1)
            }
            tour.settingsPage("NOW_PLAYING", "Edit Now playing")
            tour.capture("now-playing-editor", frames = 16)
            tour.go(Destination.NOW_PLAYING)
            tour.capture("now-playing-custom", frames = 16)
        } finally {
            tour.close()
        }
    }
}
