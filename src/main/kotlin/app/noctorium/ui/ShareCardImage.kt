package app.noctorium.ui

import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asSkiaBitmap
import app.noctorium.core.AppState
import app.noctorium.domain.Track
import app.noctorium.share.ShareCard
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.jetbrains.skia.EncodedImageFormat
import org.jetbrains.skia.Font
import org.jetbrains.skia.FontMgr
import org.jetbrains.skia.FontStyle
import org.jetbrains.skia.GradientStyle
import org.jetbrains.skia.Image
import org.jetbrains.skia.Paint
import org.jetbrains.skia.RRect
import org.jetbrains.skia.Rect
import org.jetbrains.skia.Shader
import org.jetbrains.skia.Surface

/** Makes the share card for [track] -- with the line being sung, if it is the song playing -- and keeps it: see [ShareCard]. */
internal fun shareCard(state: AppState, track: Track, scope: CoroutineScope) {
    val playing = state.playback.value.track?.queueKey == track.queueKey
    val lyric = if (playing) ShareCard.lyricAt(state.lyrics.value, state.playback.value.positionMs) else null
    scope.launch {
        val cover = track.artworkUrl?.let { runCatching { ArtworkLoader.load(it, ShareCard.COVER) }.getOrNull() }
        val png = withContext(Dispatchers.Default) {
            val layout = ShareCard.layout(track, lyric, cover?.let { sampleArtwork(it).colour })
            drawShareCard(layout, cover)
        }
        state.saveShareCard(track, png)
    }
}

private val CARD_FONTS = listOf("Segoe UI", "Helvetica Neue", "Helvetica", "Arial", "Roboto", "Noto Sans", "DejaVu Sans", "Liberation Sans")

/** [layout] drawn, as a PNG. */
internal fun drawShareCard(layout: ShareCard.Layout, cover: ImageBitmap?): ByteArray {
    val surface = Surface.makeRasterN32Premul(ShareCard.WIDTH, ShareCard.HEIGHT)
    val canvas = surface.canvas
    val w = ShareCard.WIDTH.toFloat()
    val h = ShareCard.HEIGHT.toFloat()
    canvas.drawRect(Rect.makeWH(w, h), Paint().apply {
        shader = Shader.makeLinearGradient(0f, 0f, 0f, h, intArrayOf(layout.top.toInt(), layout.bottom.toInt()), null, GradientStyle.DEFAULT)
    })
    val box = layout.cover
    val coverRect = Rect.makeXYWH(box.x.toFloat(), box.y.toFloat(), box.width.toFloat(), box.height.toFloat())
    canvas.save()
    canvas.clipRRect(RRect.makeXYWH(coverRect.left, coverRect.top, coverRect.width, coverRect.height, 36f), true)
    if (cover != null) {
        // A video's picture is wider than a cover: its middle square, rather than squashed.
        val side = minOf(cover.width, cover.height).toFloat()
        val middle = Rect.makeXYWH((cover.width - side) / 2, (cover.height - side) / 2, side, side)
        canvas.drawImageRect(Image.makeFromBitmap(cover.asSkiaBitmap()), middle, coverRect)
    } else {
        canvas.drawRect(coverRect, Paint().apply { color = layout.quiet.toInt() and 0x33FFFFFF })
    }
    canvas.restore()

    fun words(words: ShareCard.Words, colour: Long) {
        val style = when {
            words.bold -> FontStyle.BOLD
            words.italic -> FontStyle.ITALIC
            else -> FontStyle.NORMAL
        }
        // No family name gives an empty typeface (no writing at all), so a system sans serif is asked for by name.
        val face = CARD_FONTS.firstNotNullOfOrNull { FontMgr.default.matchFamilyStyle(it, style) } ?: FontMgr.default.legacyMakeTypeface("", style)
        val font = Font(face, words.size.toFloat())
        val paint = Paint().apply { color = colour.toInt() }
        words.lines.forEachIndexed { n, line ->
            canvas.drawString(line, ShareCard.MARGIN.toFloat(), words.baseline(n).toFloat(), font, paint)
        }
    }
    words(layout.title, layout.ink)
    words(layout.artist, layout.quiet)
    words(layout.lyric, layout.ink)
    words(layout.brand, layout.ink)
    words(layout.qrSays, layout.quiet)

    // Dark on a light square, as a phone's camera reads best.
    val qr = layout.qr
    val matrix = QRCodeWriter().encode(layout.link, BarcodeFormat.QR_CODE, 0, 0, mapOf(EncodeHintType.MARGIN to 2, EncodeHintType.ERROR_CORRECTION to ErrorCorrectionLevel.M))
    val cell = qr.width.toFloat() / matrix.width
    canvas.drawRRect(RRect.makeXYWH(qr.x.toFloat(), qr.y.toFloat(), qr.width.toFloat(), qr.height.toFloat(), 18f), Paint().apply { color = 0xFFFFFFFF.toInt() })
    val dark = Paint().apply { color = 0xFF000000.toInt() }
    for (y in 0 until matrix.height) for (x in 0 until matrix.width) {
        if (matrix.get(x, y)) canvas.drawRect(Rect.makeXYWH(qr.x + x * cell, qr.y + y * cell, cell + .5f, cell + .5f), dark)
    }
    return surface.makeImageSnapshot().encodeToData(EncodedImageFormat.PNG)!!.bytes
}
