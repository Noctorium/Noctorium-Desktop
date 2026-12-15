package app.noctorium.ui

import app.noctorium.settings.AppIconStyle
import java.awt.RenderingHints
import java.awt.geom.RoundRectangle2D
import java.awt.image.BufferedImage
import java.io.ByteArrayOutputStream
import javax.imageio.ImageIO

/**
 * The application's mark: the artwork, drawn into whatever size is asked for.
 *
 * One picture, shipped beside the code, is the mark in the title bar, on the taskbar, in the installer,
 * in the Linux packages and beside the name inside the window -- and the same picture is the phone's
 * launcher icon. It used to be a gradient square with an N drawn into it, which had the advantage of
 * being sharp at sixteen pixels and the disadvantage of being a letter in a box.
 *
 * Scaling is done here rather than by shipping a bitmap per size, so there is one file to change.
 */
object AppIcon {
    /** Where each artwork lives on the classpath. Square; everything below assumes that. */
    fun resource(style: AppIconStyle): String = when (style) {
        AppIconStyle.NEW -> "noctorium-mark.png"
        AppIconStyle.CLASSIC -> "noctorium-mark-classic.png"
    }

    /** The corner radius, as a fraction of the side. The same proportion the mark has always had. */
    private const val CORNER_RATIO = 12f / 36f

    /** The sizes Windows picks between for the title bar, the task bar, Alt-Tab and the shell. */
    val SIZES = listOf(16, 20, 24, 30, 32, 36, 40, 48, 64, 128, 256)

    /**
     * The artwork, read once.
     *
     * Converted to ARGB on the way in: the file is opaque, and every image this object draws into has an
     * alpha channel for the rounded corners, so doing the conversion once keeps the scaling below on one
     * pixel layout instead of two.
     */
    private val artworks = java.util.concurrent.ConcurrentHashMap<AppIconStyle, BufferedImage>()

    private fun artwork(style: AppIconStyle): BufferedImage = artworks.getOrPut(style) {
        val path = "/" + resource(style)
        val stream = AppIcon::class.java.getResourceAsStream(path)
            ?: error("$path is missing from the resources")
        val loaded = stream.use(ImageIO::read) ?: error("$path could not be decoded")
        toArgb(loaded)
    }

    fun image(size: Int, style: AppIconStyle = AppIconStyle.NEW): BufferedImage {
        val image = BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB)
        val g = image.createGraphics()
        try {
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON)
            g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY)
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR)
            // Clipped rather than drawn and then masked: the corners have to be genuinely transparent, or
            // the icon is a black square against every taskbar that is not black.
            val radius = size * CORNER_RATIO
            g.clip = RoundRectangle2D.Float(0f, 0f, size.toFloat(), size.toFloat(), radius * 2, radius * 2)
            g.drawImage(scaled(size, style), 0, 0, null)
        } finally {
            g.dispose()
        }
        return image
    }

    /**
     * The new drawing [size] pixels square for a web page that shows it at [shownAt] -- twice that, for a sharp
     * screen -- its lines thick enough for [shownAt]. With [rounded], the icon's corners cut out.
     */
    fun forPage(size: Int, shownAt: Int, rounded: Boolean = false): BufferedImage {
        val drawn = small(size, shownAt)
        if (!rounded) return drawn
        val image = BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB)
        val g = image.createGraphics()
        try {
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON)
            val radius = size * CORNER_RATIO
            g.clip = RoundRectangle2D.Float(0f, 0f, size.toFloat(), size.toFloat(), radius * 2, radius * 2)
            g.drawImage(drawn, 0, 0, null)
        } finally {
            g.dispose()
        }
        return image
    }

    /** Every size at once, for handing to a window that will choose between them itself. */
    fun images(style: AppIconStyle = AppIconStyle.NEW): List<BufferedImage> = SIZES.map { image(it, style) }

    /**
     * The artwork at [target] pixels, halved repeatedly rather than scaled in one step.
     *
     * One bilinear pass from six hundred pixels to sixteen samples a handful of them and misses the rest,
     * which on artwork this fine turns the wings into speckle and the face into noise. Halving until the
     * target is within reach averages every pixel on the way down. Each size is drawn once per run and
     * the results are small, so they are kept.
     */
    private val scaledCache = java.util.concurrent.ConcurrentHashMap<Pair<Int, AppIconStyle>, BufferedImage>()

    private fun scaled(target: Int, style: AppIconStyle): BufferedImage = scaledCache.getOrPut(target to style) {
        if (style == AppIconStyle.NEW && target <= SMALL) return@getOrPut small(target)
        var current = artwork(style)
        var width = current.width
        while (width / 2 > target) {
            width /= 2
            // The new drawing is thin lines on black: averaged, they fade into the black by sixteen pixels, so each
            // step keeps the brightest of every four pixels instead. The classic picture is a photo and averages.
            current = if (style == AppIconStyle.NEW) brightestHalf(current) else resize(current, width)
        }
        resize(current, target)
    }

    private fun resize(source: BufferedImage, size: Int): BufferedImage {
        val out = BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB)
        val g = out.createGraphics()
        try {
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR)
            g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY)
            g.drawImage(source, 0, 0, size, size, null)
        } finally {
            g.dispose()
        }
        return out
    }

    /**
     * Up to this size the new drawing is drawn as [small]: the taskbar, the title bar, Alt-Tab and the marks in the
     * window. 64 rather than 32 because Windows shrinks the 32-pixel icon to the taskbar's 24 itself.
     */
    private const val SMALL = 64

    /**
     * The new drawing for a small icon. Its lines are about a thousandth of the picture wide, so shrunk as they are they
     * fade into the black and blur: thickened first to about a third of a pixel at [target], then each pixel the exact
     * average of the square it stands for (bilinear halving smeared them over their neighbours), then [brightened].
     */
    private fun small(target: Int, linesFor: Int = target): BufferedImage {
        val source = artwork(AppIconStyle.NEW)
        val art = thicken(source, (source.width / linesFor * 0.35).toInt())
        val w = art.width
        val pixels = art.getRGB(0, 0, w, w, null, 0, w)
        val out = BufferedImage(target, target, BufferedImage.TYPE_INT_ARGB)
        for (y in 0 until target) for (x in 0 until target) {
            val x0 = x * w / target; val x1 = (x + 1) * w / target
            val y0 = y * w / target; val y1 = (y + 1) * w / target
            var r = 0L; var g = 0L; var b = 0L
            for (yy in y0 until y1) for (xx in x0 until x1) {
                val p = pixels[yy * w + xx]
                r += (p shr 16) and 0xFF; g += (p shr 8) and 0xFF; b += p and 0xFF
            }
            val n = ((x1 - x0) * (y1 - y0)).toLong()
            out.setRGB(x, y, brightened((r / n).toInt(), (g / n).toInt(), (b / n).toInt()))
        }
        return out
    }

    /**
     * A line averaged with the black round it comes out a dim purple: lifted back towards the drawing's own, the
     * dimmer the more (the brightest channel to the power of a half), keeping its hue. Black stays black.
     */
    private fun brightened(r: Int, g: Int, b: Int): Int {
        val most = maxOf(r, g, b)
        if (most == 0) return 0xFF shl 24
        val lift = minOf(255.0 / most, Math.pow(most / 255.0, -0.5))
        fun c(v: Int) = minOf(255, (v * lift).toInt())
        return (0xFF shl 24) or (c(r) shl 16) or (c(g) shl 8) or c(b)
    }

    /** Each pixel the brightest within [radius] of it: a square max filter, rows then columns. */
    private fun thicken(source: BufferedImage, radius: Int): BufferedImage {
        val w = source.width
        val h = source.height
        val pixels = source.getRGB(0, 0, w, h, null, 0, w)
        fun pass(input: IntArray, horizontal: Boolean): IntArray {
            val out = IntArray(input.size)
            for (y in 0 until h) for (x in 0 until w) {
                var a = 0; var r = 0; var g = 0; var b = 0
                for (d in -radius..radius) {
                    val sx = if (horizontal) (x + d).coerceIn(0, w - 1) else x
                    val sy = if (horizontal) y else (y + d).coerceIn(0, h - 1)
                    val p = input[sy * w + sx]
                    a = maxOf(a, p ushr 24); r = maxOf(r, (p shr 16) and 0xFF); g = maxOf(g, (p shr 8) and 0xFF); b = maxOf(b, p and 0xFF)
                }
                out[y * w + x] = (a shl 24) or (r shl 16) or (g shl 8) or b
            }
            return out
        }
        val out = BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB)
        out.setRGB(0, 0, w, h, pass(pass(pixels, true), false), 0, w)
        return out
    }

    /** Half the size, each pixel the brightest, channel by channel, of the four it stands for. */
    private fun brightestHalf(source: BufferedImage): BufferedImage {
        val size = source.width / 2
        val out = BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB)
        for (y in 0 until size) for (x in 0 until size) {
            var a = 0; var r = 0; var g = 0; var b = 0
            for (dy in 0..1) for (dx in 0..1) {
                val p = source.getRGB(x * 2 + dx, y * 2 + dy)
                a = maxOf(a, p ushr 24); r = maxOf(r, (p shr 16) and 0xFF); g = maxOf(g, (p shr 8) and 0xFF); b = maxOf(b, p and 0xFF)
            }
            out.setRGB(x, y, (a shl 24) or (r shl 16) or (g shl 8) or b)
        }
        return out
    }

    private fun toArgb(source: BufferedImage): BufferedImage {
        if (source.type == BufferedImage.TYPE_INT_ARGB) return source
        val out = BufferedImage(source.width, source.height, BufferedImage.TYPE_INT_ARGB)
        val g = out.createGraphics()
        try {
            g.drawImage(source, 0, 0, null)
        } finally {
            g.dispose()
        }
        return out
    }

    /**
     * The mark as a Windows `.ico`, for the installer and the built executable.
     *
     * Sizes up to 128 go in as uncompressed DIBs and only 256 as PNG. The format has allowed PNG for every
     * size since Vista, and Explorer reads it — but the older imaging APIs do not, and a file written
     * entirely in PNG loaded as a semi-transparent smear through `System.Drawing` and lost its largest
     * entry altogether. Since whatever `jpackage` uses to stamp the executable is one of those older paths,
     * the conservative encoding is the one worth shipping.
     */
    fun icoBytes(sizes: List<Int> = SIZES, style: AppIconStyle = AppIconStyle.NEW): ByteArray {
        val entries = sizes.map { size -> size to if (size >= 256) pngEntry(size, style) else dibEntry(size, style) }
        val out = ByteArrayOutputStream()

        fun short(value: Int) {
            out.write(value and 0xFF)
            out.write((value shr 8) and 0xFF)
        }

        fun int(value: Int) {
            short(value and 0xFFFF)
            short((value shr 16) and 0xFFFF)
        }

        short(0) // reserved
        short(1) // 1 means an icon rather than a cursor
        short(entries.size)

        // Every directory entry is the same width, so the first image starts after all of them.
        var offset = 6 + entries.size * 16
        entries.forEach { (size, data) ->
            // 256 does not fit in a byte and is written as 0, which the format defines to mean 256.
            out.write(if (size >= 256) 0 else size)
            out.write(if (size >= 256) 0 else size)
            out.write(0) // a palette of no fixed size
            out.write(0) // reserved
            short(1) // colour planes
            short(32) // bits per pixel
            int(data.size)
            int(offset)
            offset += data.size
        }
        entries.forEach { (_, data) -> out.write(data) }
        return out.toByteArray()
    }

    /**
     * The mark as a PNG, which is what Linux packaging wants.
     *
     * dpkg and rpm both take a single square PNG rather than a container of sizes, so there is no .ico
     * equivalent to build here -- one image, large enough that a desktop environment can scale it down
     * for whichever slot it needs.
     */
    fun pngBytes(size: Int = LINUX_ICON_SIZE, style: AppIconStyle = AppIconStyle.NEW): ByteArray = pngEntry(size, style)

    /** Big enough for an application grid on a high-resolution display to scale from, and no bigger. */
    const val LINUX_ICON_SIZE = 512

    private fun pngEntry(size: Int, style: AppIconStyle): ByteArray =
        ByteArrayOutputStream().also { ImageIO.write(image(size, style), "png", it) }.toByteArray()

    /** The artwork, unrounded, at [size] -- for Android's launcher layer, which the launcher masks itself. */
    fun squareImage(size: Int, style: AppIconStyle = AppIconStyle.NEW): BufferedImage = scaled(size, style)

    /**
     * One image as the icon format's original DIB: a header, the pixels bottom-up in BGRA, then a
     * one-bit-per-pixel mask.
     *
     * The header claims twice the real height because it counts the mask as a second image stacked under
     * the first. The mask is left empty: with a real alpha channel present it is redundant, but a reader
     * that skips the alpha still expects to find it, and one that is missing shifts everything after it.
     */
    private fun dibEntry(size: Int, style: AppIconStyle): ByteArray {
        val image = image(size, style)
        val out = ByteArrayOutputStream()

        fun short(value: Int) {
            out.write(value and 0xFF)
            out.write((value shr 8) and 0xFF)
        }

        fun int(value: Int) {
            short(value and 0xFFFF)
            short((value shr 16) and 0xFFFF)
        }

        // Each mask row is padded out to a whole number of four-byte words.
        val maskStride = ((size + 31) / 32) * 4

        int(40) // the header's own length
        int(size)
        int(size * 2) // the image and its mask together
        short(1) // colour planes
        short(32) // bits per pixel
        int(0) // uncompressed
        int(size * size * 4 + maskStride * size)
        int(0) // horizontal resolution, unused
        int(0) // vertical resolution, unused
        int(0) // colours used
        int(0) // colours that matter

        // Bottom-up, which is how a DIB stores its rows.
        for (y in size - 1 downTo 0) {
            for (x in 0 until size) {
                val argb = image.getRGB(x, y)
                out.write(argb and 0xFF) // blue
                out.write((argb shr 8) and 0xFF) // green
                out.write((argb shr 16) and 0xFF) // red
                out.write((argb shr 24) and 0xFF) // alpha
            }
        }
        repeat(size * maskStride) { out.write(0) }
        return out.toByteArray()
    }
}
