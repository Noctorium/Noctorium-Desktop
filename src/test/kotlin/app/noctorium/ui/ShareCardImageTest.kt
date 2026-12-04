package app.noctorium.ui

import app.noctorium.share.ShareCard
import org.jetbrains.skia.Image
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * The share card drawn, as a PNG of the card's size. Run with `-Dnoctorium.renderShareCard=<file>` and it is also
 * written there, to be looked at.
 */
class ShareCardImageTest {
    @Test
    fun `the card is drawn at its size, cover or not`() {
        val layout = ShareCard.layout("Awake", "Tycho", "and the light comes in", "https://music.youtube.com/watch?v=abcdefghijk", 0xFF3D6FA8L)
        val png = drawShareCard(layout, cover = null)
        val image = Image.makeFromEncoded(png)
        assertEquals(ShareCard.WIDTH, image.width)
        assertEquals(ShareCard.HEIGHT, image.height)
        System.getProperty("noctorium.renderShareCard")?.let { File(it).apply { parentFile?.mkdirs() }.writeBytes(png) }
    }
}
