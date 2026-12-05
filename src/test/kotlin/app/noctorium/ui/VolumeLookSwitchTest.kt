package app.noctorium.ui

import androidx.compose.ui.geometry.Offset
import app.noctorium.desktopAppState
import app.noctorium.settings.ThemePreset
import app.noctorium.settings.VolumeLook
import app.noctorium.settings.VolumeOpens
import app.noctorium.settings.VolumeShape
import app.noctorium.settings.VolumeStyle
import java.io.File
import kotlin.test.Test

/** The speaker in the player bar of a 1280 by 800 window. */
private const val SPEAKER_X = 1247f
private const val SPEAKER_Y = 764f

/** The whole window, on the page where the volume's look is chosen, while every theme and shape is chosen in turn. */
class VolumeLookSwitchTest {
    @Test
    fun `changing the volume's look does not bring the window down`() {
        val state = desktopAppState()
        val tour = WindowTour(state, File(System.getProperty("java.io.tmpdir"), "noctorium-volume-look"))
        try {
            state.setAnimations(false)
            state.setUpdateCheckOnLaunch(false)
            state.setTheme(ThemePreset.NOCTORIUM_NIGHT)
            state.finishSetup()
            tour.open(1280, 800)
            tour.fill()
            tour.settingsPage("CUSTOMIZATION")
            tour.settle(4)
            // Each theme from each other one, glass to solid and back included, and every shape under glass.
            for (from in VolumeStyle.entries) for (to in VolumeStyle.entries) {
                state.updateVolumeLook { copy(style = from) }
                tour.settle(2)
                state.updateVolumeLook { copy(style = to) }
                tour.settle(2)
            }
            for (opens in VolumeOpens.entries) for (shape in VolumeShape.entries) for (style in VolumeStyle.entries) {
                state.updateVolumeLook { copy(opens = opens, shape = shape, style = style) }
                tour.settle(1)
            }
            state.updateVolumeLook { copy(percentage = !percentage, mute = !mute, boost = !boost, speed = !speed, quickLevels = !quickLevels, scroll = !scroll, step = VolumeLook.STEPS.last()) }
            tour.settle(2)
            // And with the pop-out open, from the speaker in the player bar.
            state.updateVolumeLook { copy(opens = VolumeOpens.CLICK) }
            tour.capture("window")
            val speaker = Offset(SPEAKER_X, SPEAKER_Y)
            for (opens in listOf(VolumeOpens.CLICK, VolumeOpens.HOVER)) for (shape in VolumeShape.entries) for (style in VolumeStyle.entries) {
                state.updateVolumeLook { copy(opens = opens, shape = shape, style = style) }
                tour.settle(1)
                tour.rightClick(speaker)
                tour.settle(2)
                if (shape == VolumeShape.CARD && opens == VolumeOpens.CLICK) tour.capture("open-${style.name.lowercase()}", frames = 1)
                tour.press(androidx.compose.ui.input.key.Key.Escape, '\u001b')
                tour.settle(1)
            }
        } finally {
            tour.close()
        }
    }
}
