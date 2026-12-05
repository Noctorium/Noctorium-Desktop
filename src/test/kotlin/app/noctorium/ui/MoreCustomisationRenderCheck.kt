package app.noctorium.ui

import app.noctorium.core.Destination
import app.noctorium.desktopAppState
import app.noctorium.settings.FontChoice
import app.noctorium.settings.LayoutDensity
import app.noctorium.settings.MiniPlayerSkin
import app.noctorium.settings.NowPlayingBackdrop
import app.noctorium.settings.PageMotion
import app.noctorium.settings.SidebarItem
import app.noctorium.settings.ThemePreset
import java.io.File
import kotlin.test.Test

/**
 * Pictures of 0.56's looks, to be looked at: every typeface, each density, the sidebar moved, each moving background,
 * each moving now playing backdrop and each mini player skin. Each is drawn in the whole window, which also shows
 * that none of them brings it down.
 */
class MoreCustomisationRenderCheck {
    private val folder = File(System.getProperty("java.io.tmpdir"), "noctorium-more-customisation")

    @Test
    fun `the window draws every new look`() {
        val state = desktopAppState()
        val tour = WindowTour(state, folder)
        try {
            state.setUpdateCheckOnLaunch(false)
            state.setTheme(ThemePreset.NOCTORIUM_NIGHT)
            state.finishSetup()
            tour.open(1280, 800)
            tour.fill()
            tour.settingsPage("TEXT")
            tour.capture("fonts-picker")
            for (font in FontChoice.entries.filter { it.builtIn }) {
                state.setFont(font)
                tour.go(Destination.HOME)
                tour.capture("font-${font.name.lowercase()}")
            }
            state.setFont(FontChoice.DEFAULT)
            for (density in LayoutDensity.entries) {
                state.setDensity(density)
                tour.go(Destination.HOME)
                tour.capture("density-home-${density.name.lowercase()}")
                tour.go(Destination.QUEUE)
                tour.capture("density-queue-${density.name.lowercase()}")
            }
            state.setDensity(LayoutDensity.COMFORTABLE)
            state.setQueueCovers(false)
            tour.capture("queue-no-covers")
            state.setQueueCovers(true)
            state.updateSidebar { copy(order = listOf(SidebarItem.QUEUE.name, SidebarItem.NOW_PLAYING.name), iconsOnly = true, onRight = true) }
            tour.go(Destination.HOME)
            tour.capture("sidebar-icons-right")
            state.updateSidebar { copy(iconsOnly = false, onRight = false) }
            tour.capture("sidebar-ordered")
            state.updateSidebar { copy(order = emptyList()) }
            for (motion in PageMotion.entries.filter { it != PageMotion.NONE }) {
                state.setPageMotion(motion)
                tour.go(Destination.HOME)
                tour.capture("motion-${motion.name.lowercase()}")
            }
            state.setPageMotion(PageMotion.NONE)
            for (backdrop in NowPlayingBackdrop.entries.filter { it.moving }) {
                state.setNowPlayingBackdrop(backdrop)
                tour.go(Destination.NOW_PLAYING)
                tour.capture("backdrop-${backdrop.name.lowercase()}")
            }
            state.setNowPlayingBackdrop(NowPlayingBackdrop.WASH)
            tour.settingsPage("THEME", "Moving background")
            tour.capture("settings-theme")
            tour.settingsPage("BROWSING", "Sidebar order")
            tour.capture("settings-browsing")
        } finally {
            tour.close()
        }
        for (skin in MiniPlayerSkin.entries) {
            val mini = desktopAppState()
            val tour = WindowTour(mini, folder)
            try {
                mini.finishSetup()
                mini.setMiniPlayerSkin(skin)
                tour.open(MINI_PLAYER_WIDTH.value.toInt(), MINI_PLAYER_HEIGHT.value.toInt()) { NoctoriumLook(mini) { MiniPlayer(mini) {} } }
                tour.fill()
                tour.capture("mini-${skin.name.lowercase()}")
            } finally {
                tour.close()
            }
        }
    }
}
