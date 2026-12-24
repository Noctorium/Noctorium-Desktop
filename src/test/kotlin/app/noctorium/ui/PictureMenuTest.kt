package app.noctorium.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.unit.Density
import app.noctorium.core.Destination
import app.noctorium.desktopAppState
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals

/** Home's picture, pressed, and each line of its menu in turn. With `-Dnoctorium.renderBars=folder`, drawn there. */
class PictureMenuTest {
    private var at = 0L

    private fun ImageComposeScene.frame() = repeat(4) { at += 200_000_000L; render(at).close() }

    private fun ImageComposeScene.click(x: Int, y: Int) {
        for (type in listOf(PointerEventType.Move, PointerEventType.Press, PointerEventType.Release)) {
            sendPointerEvent(type, Offset(x.toFloat(), y.toFloat()), timeMillis = at / 1_000_000)
            frame()
        }
    }

    @Test
    fun `the picture's menu leads to the account, Listen together and the stats`() {
        val state = desktopAppState()
        val scene = ImageComposeScene(1000, 700, Density(1f)) {
            CompositionLocalProvider(LocalMotion provides false) { MaterialTheme { Surface { HomeScreen(state.ui.collectAsState().value, state) } } }
        }
        try {
            scene.frame()
            // Down to Stats: Year in review, under it, opens over Home rather than leading anywhere.
            val led = (120..240 step 20).map { y ->
                state.navigate(Destination.HOME)
                scene.click(PICTURE_X, PICTURE_Y)
                if (y == 120) System.getProperty("noctorium.renderBars")?.let { folder ->
                    at += 200_000_000L
                    File(folder).mkdirs()
                    File(folder, "picture-menu.png").writeBytes(scene.render(at).encodeToData()!!.bytes)
                }
                scene.click(PICTURE_X - 40, y)
                state.ui.value.destination.takeIf { it != Destination.HOME }.also {
                    // Shut again, for a press that landed beside its lines.
                    if (it == null) scene.click(300, 650)
                }
            }
            assertEquals(listOf(Destination.ACCOUNT, Destination.TOGETHER, Destination.ACCOUNT), led.filterNotNull().fold(emptyList<Destination>()) { seen, next -> if (seen.lastOrNull() == next) seen else seen + next })
        } finally {
            scene.close()
            state.close()
        }
    }

    private companion object {
        /** Thirty-two points in from the window's edge, and half the picture's thirty-six. */
        const val PICTURE_X = 1000 - 32 - 18
        const val PICTURE_Y = 81
    }
}
