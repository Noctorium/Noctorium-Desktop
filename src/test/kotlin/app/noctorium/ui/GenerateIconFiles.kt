package app.noctorium.ui

import app.noctorium.settings.AppIconStyle
import java.awt.RenderingHints
import java.awt.image.BufferedImage
import java.io.File
import javax.imageio.ImageIO

/**
 * Writes the icon files the packagers read, from the code that draws them -- this app's, and every other
 * Noctorium app's beside it in the same folder, in both pictures: the new one and the classic one.
 *
 * Run with `./gradlew test --tests "*GenerateIconFiles*" -Dnoctorium.writeIcons=true` after changing AppIcon
 * or either artwork. Without that flag it does nothing, so a normal test run never rewrites a committed
 * file -- a test that edits the repository as a side effect is a test nobody can trust the result of.
 */
class GenerateIconFiles {
    @kotlin.test.Test
    fun `write the icon files when asked`() {
        if (System.getProperty("noctorium.writeIcons") != "true") return
        val root = File("..").canonicalFile
        fun at(path: String) = File(root, path).also { it.parentFile.mkdirs() }
        fun repo(name: String) = File(root, name).isDirectory
        val new = AppIconStyle.NEW
        val classic = AppIconStyle.CLASSIC

        // This app: the packages are built from the new one; the window switches at run time.
        File("src/main/resources/noctorium.ico").writeBytes(AppIcon.icoBytes())
        File("src/main/resources/noctorium.png").writeBytes(AppIcon.pngBytes())

        // The 512-pixel rounded picture, wherever a page, a package or a README shows it.
        for (path in listOf(
            "Noctorium-Website/public/noctorium.png", "Noctorium-Service/public/noctorium.png", "noctorium-account-server/public/noctorium.png", ".github/profile/noctorium.png",
            "Noctorium-cli/packaging/noctorium.png", "noctorium-desktop-tauri/src-tauri/icons/icon.png",
            "Noctorium-song-find-desktop-rust/assets/noctorium-song-find.png", "Noctorium-Stats-Desktop/assets/noctorium-stats.png",
            "noctorium-account-client-desktop-rust/assets/noctorium-account.png", "Noctorium-Mobile-Ios/icon/noctorium-512.png",
        )) if (repo(path.substringBefore('/'))) at(path).writeBytes(AppIcon.pngBytes())
        // And in both pictures where the app can switch between them.
        for (path in listOf(
            "noctorium-web-player/public/noctorium", "Noctorium-cli/web/public/noctorium", "noctorium-desktop-electron/noctorium",
            "Noctorium-gtk-/data/app.noctorium.gtk", "Noctorium-Win-Ui-3/src/Noctorium.WinUI/Assets/noctorium",
        )) if (repo(path.substringBefore('/'))) {
            at("$path.png").writeBytes(AppIcon.pngBytes())
            at("$path-classic.png").writeBytes(AppIcon.pngBytes(style = classic))
        }
        if (repo("Noctorium-Mobile-Ios")) at("Noctorium-Mobile-Ios/icon/noctorium-classic-512.png").writeBytes(AppIcon.pngBytes(style = classic))
        // The vector itself, for pages that show the mark sharp at any size and zoom.
        for (path in listOf("Noctorium-Website/public/noctorium.svg", "noctorium-web-player/public/noctorium.svg")) {
            if (repo(path.substringBefore('/'))) File("src/main/resources/noctorium-mark.svg").copyTo(at(path), overwrite = true)
        }

        // Windows icons.
        for (path in listOf(
            "Noctorium-Website/public/favicon.ico", "Noctorium-Service/public/favicon.ico", "noctorium-account-server/public/favicon.ico", "Noctorium-cli/packaging/noctorium.ico", "noctorium-desktop-tauri/src-tauri/icons/icon.ico",
            "Noctorium-Desktop-Rust/assets/noctorium.ico", "Noctorium-song-find-desktop-rust/assets/noctorium-song-find.ico",
            "Noctorium-Stats-Desktop/assets/noctorium-stats.ico", "noctorium-account-client-desktop-rust/assets/noctorium-account.ico",
            "Noctorium-Win-Ui-3/src/Noctorium.WinUI/Assets/noctorium.ico",
        )) if (repo(path.substringBefore('/'))) at(path).writeBytes(AppIcon.icoBytes())
        if (repo("Noctorium-Win-Ui-3")) at("Noctorium-Win-Ui-3/src/Noctorium.WinUI/Assets/noctorium-classic.ico").writeBytes(AppIcon.icoBytes(style = classic))

        // The square artwork itself, for apps that round it their own way.
        for (dir in listOf("Noctorium-Desktop-Rust/assets", "Noctorium-song-find-desktop-rust/assets", "Noctorium-Stats-Desktop/assets", "noctorium-account-client-desktop-rust/assets")) {
            if (!repo(dir.substringBefore('/'))) continue
            png(AppIcon.squareImage(MARK_SIZE, new), at("$dir/noctorium-mark.png"))
            png(AppIcon.squareImage(MARK_SIZE, classic), at("$dir/noctorium-mark-classic.png"))
        }
        for (app in listOf("Noctorium-song-find-mobile-dart", "Noctorium-Stats-Mobile", "noctorium-account-client-mobile-dart")) {
            if (!repo(app)) continue
            png(AppIcon.squareImage(FLUTTER_MARK, new), at("$app/assets/noctorium.png"))
            png(AppIcon.squareImage(FLUTTER_MARK, classic), at("$app/assets/noctorium-classic.png"))
        }
        if (repo("Noctorium-Installer")) {
            // Pages draw the mark small: each made for the size it is shown at, twice over for sharp screens.
        if (repo("Noctorium-Website")) for (shown in listOf(24, 28, 32)) {
            png(AppIcon.forPage(shown * 2, shown), at("Noctorium-Website/public/mark-$shown.png"))
        }
        // The stats and account sites' header mark.
        for (site in listOf("Noctorium-Service", "noctorium-account-server")) if (repo(site)) png(AppIcon.forPage(64, 32), at("$site/public/mark-32.png"))
        if (repo(".github")) png(AppIcon.forPage(224, 112, rounded = true), at(".github/profile/noctorium-112.png"))
        // The Rust apps' window and taskbar icon, drawn at its size rather than shrunk by Windows.
        for (app in listOf("Noctorium-Desktop-Rust", "Noctorium-song-find-desktop-rust", "Noctorium-Stats-Desktop", "noctorium-account-client-desktop-rust")) {
            if (repo(app)) png(AppIcon.image(32, new), at("$app/assets/noctorium-window.png"))
        }
        png(AppIcon.image(128, new), at("Noctorium-Installer/pc/assets/noctorium-mark-128.png"))
            png(AppIcon.image(128, classic), at("Noctorium-Installer/pc/assets/noctorium-mark-classic-128.png"))
        }
        if (repo("Noctorium-Base")) png(AppIcon.image(128, new), at("Noctorium-Base/core/src/main/resources/app/noctorium/remote/logo.png"))

        // Android's launcher layers, in both pictures, for every phone app.
        for (res in listOf(
            "Noctorium-Mobile/src/main/res", "Noctorium-Mobile-Lightweight/src/main/res", "Noctorium-song-find-mobile-dart/android/app/src/main/res",
            "Noctorium-Stats-Mobile/android/app/src/main/res", "noctorium-account-client-mobile-dart/android/app/src/main/res",
            "Noctorium-Installer/phone/android/app/src/main/res",
        )) {
            if (!repo(res.substringBefore('/'))) continue
            // Lite ships one density to stay small; the others ship all five.
            val densities = if (res.startsWith("Noctorium-Mobile-Lightweight")) mapOf("xxhdpi" to 324) else DENSITIES
            for ((density, side) in densities) {
                png(foreground(side, new), at("$res/mipmap-$density/ic_launcher_foreground.png"))
                png(foreground(side, classic), at("$res/mipmap-$density/ic_launcher_classic_foreground.png"))
                png(monochrome(side), at("$res/mipmap-$density/ic_launcher_monochrome.png"))
            }
            if (File(root, "$res/mipmap-xxhdpi/ic_launcher.png").isFile) {
                png(AppIcon.image(324, new), at("$res/mipmap-xxhdpi/ic_launcher.png"))
                png(AppIcon.image(324, classic), at("$res/mipmap-xxhdpi/ic_launcher_classic.png"))
            }
        }
        for (res in listOf("Noctorium-Mobile/src/main/res", "Noctorium-Installer/phone/android/app/src/main/res")) {
            val banner = File(root, "$res/drawable-xhdpi/tv_banner.png")
            if (!banner.isFile) continue
            val classicBanner = File(root, "$res/drawable-xhdpi/tv_banner_classic.png")
            // The classic banner is the one that was there; kept once, then drawn from.
            if (!classicBanner.isFile) banner.copyTo(classicBanner)
            png(banner(ImageIO.read(classicBanner), new), banner)
        }
    }

    private fun png(image: BufferedImage, to: File) {
        ImageIO.write(image, "png", to)
    }

    /** The artwork inside the 66 dp safe zone of the 108 dp canvas, on nothing: the background layer is the black. */
    private fun foreground(side: Int, style: AppIconStyle): BufferedImage {
        val art = (side * SAFE_SHARE).toInt()
        return draw(side) { drawImage(AppIcon.squareImage(art, style), (side - art) / 2, (side - art) / 2, null) }
    }

    /** The themed icon: the new drawing's lines as one flat shape, as bright as they were, for the launcher to tint. */
    private fun monochrome(side: Int): BufferedImage {
        val art = (side * SAFE_SHARE).toInt()
        val lines = AppIcon.squareImage(art, AppIconStyle.NEW)
        val out = BufferedImage(side, side, BufferedImage.TYPE_INT_ARGB)
        val offset = (side - art) / 2
        for (y in 0 until art) for (x in 0 until art) {
            val p = lines.getRGB(x, y)
            val bright = maxOf((p shr 16) and 0xFF, (p shr 8) and 0xFF, p and 0xFF)
            // The JPEG's black is not quite black; below this it is background, not line.
            val alpha = ((bright - 40).coerceAtLeast(0) * 255 / 215).coerceIn(0, 255)
            out.setRGB(x + offset, y + offset, (alpha shl 24) or 0xFFFFFF)
        }
        return out
    }

    /** The TV banner: the classic banner's name on the right, the chosen picture on the left. */
    private fun banner(classic: BufferedImage, style: AppIconStyle): BufferedImage {
        val out = BufferedImage(classic.width, classic.height, BufferedImage.TYPE_INT_ARGB)
        val g = out.createGraphics()
        g.drawImage(classic, 0, 0, null)
        g.color = java.awt.Color.BLACK
        val left = classic.width * 44 / 100
        g.fillRect(0, 0, left, classic.height)
        val art = classic.height * 84 / 100
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR)
        g.drawImage(AppIcon.squareImage(art, style), (left - art) / 2, (classic.height - art) / 2, null)
        g.dispose()
        return out
    }

    private fun draw(side: Int, block: java.awt.Graphics2D.() -> Unit): BufferedImage {
        val out = BufferedImage(side, side, BufferedImage.TYPE_INT_ARGB)
        val g = out.createGraphics()
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR)
        try { g.block() } finally { g.dispose() }
        return out
    }

    private companion object {
        val DENSITIES = mapOf("mdpi" to 108, "hdpi" to 162, "xhdpi" to 216, "xxhdpi" to 324, "xxxhdpi" to 432)
        /** How much of the canvas the artwork takes: the safe zone, as the old foreground had it. */
        const val SAFE_SHARE = 264f / 432f
        const val MARK_SIZE = 512
        const val FLUTTER_MARK = 264
    }
}
