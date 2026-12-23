package app.noctorium.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** A row of twenty cards in a window five wide, with nothing but a mouse. */
class ShelfTest {
    private var pressed: Int? = null
    private var at = 0L

    private fun shelf(use: ImageComposeScene.() -> Unit) {
        val scene = ImageComposeScene(500, 100, Density(1f)) {
            CompositionLocalProvider(LocalMotion provides false) {
                Shelf(0.dp) { items(20) { card -> Box(Modifier.size(100.dp).clickable { pressed = card }) } }
            }
        }
        try {
            scene.frame()
            scene.use()
        } finally {
            scene.close()
        }
    }

    // A second frame, for what the first one's changes asked for; further apart than a double click.
    private fun ImageComposeScene.frame() = repeat(3) { at += 200_000_000L; render(at).close() }

    private fun ImageComposeScene.mouse(type: PointerEventType, x: Int) {
        sendPointerEvent(type, Offset(x.toFloat(), 50f), timeMillis = at / 1_000_000)
        frame()
    }

    private fun ImageComposeScene.click(x: Int) {
        mouse(PointerEventType.Move, x)
        mouse(PointerEventType.Press, x)
        mouse(PointerEventType.Release, x)
    }

    private fun ImageComposeScene.cardAt(x: Int): Int? {
        pressed = null
        click(x)
        return pressed
    }

    @Test
    fun `the arrows page through a row, and go at its ends`() = shelf {
        assertEquals(0, cardAt(23), "nothing behind the first card, so no arrow over it")
        assertNull(cardAt(477), "the arrow, not the card under it")
        assertEquals(6, cardAt(250), "four cards on")
        assertNull(cardAt(23), "the arrow back")
        assertEquals(2, cardAt(250))
        repeat(5) { click(477) }
        assertEquals(19, cardAt(477), "at the end there is no arrow over the last card")
    }

    @Test
    fun `a row is dragged with the mouse, without pressing the card held`() = shelf {
        mouse(PointerEventType.Move, 350)
        mouse(PointerEventType.Press, 350)
        for (x in 340 downTo 50 step 10) mouse(PointerEventType.Move, x)
        mouse(PointerEventType.Release, 50)
        assertNull(pressed)
        assertTrue(cardAt(250)!! >= 4)
    }
}
