import java.io.DataInputStream
import java.net.HttpURLConnection
import java.net.URI
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import java.util.zip.ZipEntry
import java.util.zip.ZipFile
import java.util.zip.ZipOutputStream
import org.jetbrains.compose.desktop.application.dsl.TargetFormat

/*
 * The versions are declared here because this is the root project now, and `core` -- included from
 * Noctorium-Base as a subproject -- applies the same Kotlin plugins without one. Keeping them in one
 * place is what stops the two drifting onto different Kotlin or Compose versions, which on a Compose
 * project shows up as a compiler-plugin mismatch rather than as anything that reads like a version
 * problem. Noctorium-Mobile declares the same numbers.
 */
plugins {
    kotlin("jvm") version "2.1.21"
    kotlin("plugin.serialization") version "2.1.21"
    id("org.jetbrains.kotlin.plugin.compose") version "2.1.21"
    id("org.jetbrains.compose") version "1.8.2"
}

group = "app.noctorium"

/**
 * The newest release tag this checkout has, such as `v0.5.9`, for a build nobody handed a version to.
 *
 * A local build used to call itself 0.4.0 whatever it was built from, so a copy made here offered to
 * "update" to a release older than itself and described every bug report as coming from 0.4.0. The tag
 * is the version the code was released as; a build with work on top of it is that version plus the work,
 * which is still the most useful thing it can say. Null where there is no git or no tag to read.
 */
val latestReleaseTag: String? = runCatching {
    providers.exec {
        commandLine("git", "describe", "--tags", "--abbrev=0", "--match", "v[0-9]*")
        isIgnoreExitValue = true
    }.standardOutput.asText.get().trim().takeIf { it.startsWith("v") }
}.getOrNull()

/**
 * The version: from -PappVersion when the release workflow passes one, and otherwise from the newest tag.
 *
 * Kept separate from the packaged version below because the packagers are much fussier than Gradle is:
 * rpm refuses a version containing a hyphen, and msi wants three numeric parts with the first no
 * greater than 255. So a tag like v1.2.3-beta.1 is a perfectly good project version and would fail the
 * build at the very last step, after twenty minutes of packaging, on two of the four platforms.
 */
val appVersion: String = (findProperty("appVersion") as String?)?.trim()?.removePrefix("v")
    ?.takeIf { it.isNotBlank() }
    ?: latestReleaseTag?.removePrefix("v")
    ?: "0.5.9"

/** The same version with any pre-release suffix taken off, which is all rpm and msi will take. */
val packagedVersion: String = appVersion.substringBefore('-').let { numeric ->
    val parts = numeric.split('.').mapNotNull(String::toIntOrNull)
    if (parts.size >= 3) parts.take(3).joinToString(".") else "1.0.0"
}

/** The machine this build runs on, which is the only one jpackage can package for. */
val hostOs: String = System.getProperty("os.name").lowercase()
val isMacHost: Boolean = hostOs.startsWith("mac")
val isArmHost: Boolean = System.getProperty("os.arch").lowercase().let { it == "aarch64" || it.startsWith("arm") }

/** What a Mac build is called after: `arm64` for Apple silicon, `x64` for Intel, as the release files are. */
val macArch: String = if (isArmHost) "arm64" else "x64"

/**
 * One number that only ever goes up, for macOS's CFBundleVersion -- the same arithmetic as the phone's
 * versionCode, so 0.8.0 is 800 on both.
 */
val buildNumber: Int = packagedVersion.split('.').map(String::toInt).let { (major, minor, patch) ->
    major * 10_000 + minor * 100 + patch
}

version = appVersion

kotlin {
    jvmToolchain(21)
}

/**
 * Chromium build that ships inside Noctorium. jcefmaven downloads this payload at first use unless the matching
 * natives artifact is on the classpath, so bundling it is what removes the wait before the first sign-in.
 * The version string is jcefmaven's own, and has to match the `jcefmaven` dependency exactly.
 */
val jcefNativesVersion = "jcef-d3de827+cef-146.0.10+g8219561+chromium-146.0.7680.179"

/**
 * Only the host platform's Chromium is bundled by default — each one is a few hundred megabytes, and a build
 * that carried all of them would be unusable. Pass -PbundleAllPlatforms to assemble installers for others.
 */
fun jcefNativesArtifacts(): List<String> {
    val all = listOf(
        "jcef-natives-windows-amd64",
        "jcef-natives-windows-arm64",
        "jcef-natives-linux-amd64",
        "jcef-natives-linux-arm64",
        "jcef-natives-macosx-amd64",
        "jcef-natives-macosx-arm64",
    )
    if (project.hasProperty("bundleAllPlatforms")) return all
    val os = System.getProperty("os.name").lowercase()
    val arm = System.getProperty("os.arch").lowercase().let { it == "aarch64" || it.startsWith("arm") }
    val platform = when {
        os.startsWith("windows") -> if (arm) "windows-arm64" else "windows-amd64"
        os.startsWith("mac") || os.startsWith("darwin") -> if (arm) "macosx-arm64" else "macosx-amd64"
        os.startsWith("linux") -> if (arm) "linux-arm64" else "linux-amd64"
        else -> null
    }
    return platform?.let { listOf("jcef-natives-$it") } ?: emptyList()
}

dependencies {
    // Everything portable lives in core; this module adds only what a desktop can do that a phone cannot.
    implementation(project(":core"))
    implementation(project(":jvm"))
    // The web player's server, for the front-ends.
    implementation(project(":web"))
    implementation(compose.desktop.currentOs)
    implementation(compose.material3)
    implementation(compose.materialIconsExtended)
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-core:1.10.2")
    implementation("org.jetbrains.kotlinx:kotlinx-serialization-json:1.8.1")
    // Reaches the one Windows call that colours the title bar; the window itself stays a native one.
    implementation("net.java.dev.jna:jna:5.17.0")
    // The ready-made Windows bindings, for the media keys. Writing RegisterHotKey and the message
    // structure by hand is a few lines either way; getting the structure's layout subtly wrong is a
    // crash in native code rather than an exception, and this is the same project's own definitions.
    implementation("net.java.dev.jna:jna-platform:5.17.0")
    // Embedded Chromium, used only to host SoundCloud's own sign-in page inside Noctorium.
    implementation("me.friwi:jcefmaven:146.0.10")
    jcefNativesArtifacts().forEach { artifact ->
        implementation("me.friwi:$artifact:$jcefNativesVersion")
    }
    // Draws the QR code the phone scans to send its YouTube Music sign-in over. Only the encoder is used.
    implementation("com.google.zxing:core:3.5.3")

    testImplementation(kotlin("test"))
    testImplementation("org.jetbrains.kotlinx:kotlinx-coroutines-test:1.10.2")
}

/*
 * Material's extended icons, cut down to the ones Noctorium draws.
 *
 * The extended set is every Material icon in five styles, 37 MB of classes in one jar, and the application
 * draws a few hundred of them. Carried whole it was 36 MB of the 347 MB Windows package of 0.17.1 -- twice
 * the size of yt-dlp -- and of every Linux package and Mac disk image as well, downloaded and written out by
 * every install and every update. The code is still compiled against the whole set; what is run, tested and
 * packaged is a copy of the jar holding only the icon classes the compiled application refers to, found by
 * reading the class names out of its class files, so an icon used anywhere comes along without anybody
 * listing it, and one nothing uses any more is left behind: 501 of its 11,105 classes, 1.6 MB. Built here
 * with the same mpv and yt-dlp, the .msi went from 346.2 MB to 311.7 MB. IconSetsTest draws every icon the
 * application has in every set against that copy, so an icon that went missing from it would fail the tests
 * rather than a window.
 */
val usedIcons by tasks.registering {
    description = "Copies Material's extended icons jar with only the icons the application uses."
    val whole = configurations.compileClasspath.get().incoming.artifactView {
        componentFilter {
            it is org.gradle.api.artifacts.component.ModuleComponentIdentifier &&
                it.module == "material-icons-extended-desktop"
        }
    }.files
    val classes = sourceSets["main"].output.classesDirs
    val used = layout.buildDirectory.file("usedIcons/material-icons-extended-desktop-used.jar")
    inputs.files(whole).withPropertyName("whole")
    inputs.files(classes).withPropertyName("classes")
    outputs.file(used)

    doLast {
        // Every string in a class file's constant pool, which is where the names of the classes it uses are.
        fun strings(bytes: ByteArray): List<String> {
            val input = DataInputStream(bytes.inputStream())
            check(input.readInt() == 0xCAFEBABE.toInt()) { "Not a class file" }
            input.skipBytes(4)
            val count = input.readUnsignedShort()
            val found = mutableListOf<String>()
            var index = 1
            while (index < count) {
                when (val tag = input.readUnsignedByte()) {
                    1 -> found += input.readUTF()
                    3, 4, 9, 10, 11, 12, 17, 18 -> input.skipBytes(4)
                    5, 6 -> { input.skipBytes(8); index++ }
                    7, 8, 16, 19, 20 -> input.skipBytes(2)
                    15 -> input.skipBytes(3)
                    else -> error("Unknown constant pool tag $tag")
                }
                index++
            }
            return found
        }
        val iconName = Regex("""androidx/compose/material/icons/[\w/$]+""")
        fun named(bytes: ByteArray): Sequence<String> =
            strings(bytes).asSequence().flatMap { text -> iconName.findAll(text).map { it.value } }

        val jar = whole.singleFile
        ZipFile(jar).use { zip ->
            val inJar = zip.entries().asSequence().map { it.name }
                .filter { it.endsWith(".class") }.map { it.removeSuffix(".class") }.toSet()
            // What the application names, and then whatever those name in turn, until nothing new turns up.
            val wanted = ArrayDeque<String>()
            classes.asFileTree.matching { include("**/*.class") }.forEach { file ->
                named(file.readBytes()).filterTo(wanted) { it in inJar }
            }
            val kept = mutableSetOf<String>()
            while (wanted.isNotEmpty()) {
                val name = wanted.removeFirst()
                if (!kept.add(name)) continue
                val bytes = zip.getInputStream(zip.getEntry("$name.class")).use { it.readBytes() }
                named(bytes).filterTo(wanted) { it in inJar && it !in kept }
            }
            check(kept.isNotEmpty()) { "No icon from ${jar.name} is used, which is not believable" }

            val out = used.get().asFile.apply { parentFile.mkdirs(); delete() }
            ZipOutputStream(out.outputStream().buffered()).use { copy ->
                zip.entries().asSequence()
                    .filter { !it.name.endsWith(".class") || it.name.removeSuffix(".class") in kept }
                    .forEach { entry ->
                        copy.putNextEntry(ZipEntry(entry.name).apply { time = entry.time })
                        zip.getInputStream(entry).use { it.copyTo(copy) }
                        copy.closeEntry()
                    }
            }
            println(
                "Icons: kept ${kept.size} of ${inJar.size} classes, ${out.length() / 1024} KB of " +
                    "${jar.length() / 1_048_576} MB",
            )
        }
    }
}

listOf("runtimeClasspath", "testRuntimeClasspath").forEach { name ->
    configurations.named(name) {
        exclude(group = "org.jetbrains.compose.material", module = "material-icons-extended-desktop")
    }
}
dependencies {
    runtimeOnly(files(usedIcons))
    // The few icons Compose has always carried, and the code every icon is drawn with, which came along
    // only as part of the extended set: at the version that set asks for.
    runtimeOnly(compose.materialIconsExtended.replace("material-icons-extended", "material-icons-core"))
}

compose.desktop {
    application {
        mainClass = "app.noctorium.MainKt"

        /*
         * How Java runs Noctorium. Measured on Windows, five starts each, 0.78.0 against the same code with these: a
         * drawn window after 1.76 s instead of 3.45, 404 MB instead of 513, 3.6 s of processor time instead of 11.
         *
         * Java takes a 64th of the computer's memory at once and up to a quarter of it unless told otherwise, and
         * compiles busy code twice over for servers that run for months: a player needs neither.
         */
        jvmArgs += listOf("-Xms32m", "-Xmx2g", "-XX:+UseSerialGC", "-XX:MinHeapFreeRatio=20", "-XX:MaxHeapFreeRatio=40", "-XX:TieredStopAtLevel=1")
        // Its classes, read in ready-made: see classArchive. One that is missing or does not fit is passed over in silence.
        if (hostOs.startsWith("windows")) jvmArgs += "-XX:SharedArchiveFile=\$APPDIR/resources/noctorium.jsa"

        // Embedded Chromium reaches into the Mac half of AWT to put its browser in a window, which the module
        // system closes off unless it is opened by name. jcefmaven asks for exactly these three; they mean
        // nothing on Windows or Linux, where the packages do not exist, so they are only added on a Mac.
        if (isMacHost) {
            jvmArgs += listOf(
                "--add-opens=java.desktop/sun.awt=ALL-UNNAMED",
                "--add-opens=java.desktop/sun.lwawt=ALL-UNNAMED",
                "--add-opens=java.desktop/sun.lwawt.macosx=ALL-UNNAMED",
            )
        }

        // The title bar Noctorium draws on Linux hands a drag to the window manager: see WindowManagerMove.
        if (hostOs.startsWith("linux")) {
            jvmArgs += listOf("--add-opens=java.desktop/sun.awt=ALL-UNNAMED", "--add-opens=java.desktop/sun.awt.X11=ALL-UNNAMED")
        }

        nativeDistributions {
            /*
             * Every format each platform can actually produce.
             *
             * jpackage only builds for the machine it runs on -- there is no cross-packaging -- so these
             * are declared together and the release workflow asks each runner for the ones it can make.
             * Exe is here as well as Msi because it is the installer most people expect to double click;
             * Rpm because Fedora was previously not served at all.
             */
            /*
             * No Dmg here: the Mac's disk image is made by macDmg below, from the application bundle, so the
             * bundle can be given its real version and signed before it is packed -- jpackage's own disk
             * image would be packed from a bundle carrying the stand-in version it insists on (see macOS).
             */
            targetFormats(
                TargetFormat.Msi,
                TargetFormat.Exe,
                TargetFormat.Deb,
                TargetFormat.Rpm,
            )
            // mpv and yt-dlp, fetched by fetchPlaybackTools and laid down beside the application so a
            // fresh install can play something without fetching anything first.
            appResourcesRootDir.set(layout.buildDirectory.dir("appResources"))
            packageName = "Noctorium"
            packageVersion = packagedVersion
            description = "One music player for YouTube Music and SoundCloud"
            vendor = "Noctorium"

            // The same mark the window shows, so the installed application and the running one agree.
            // Generated from AppIcon; a test fails if the committed file drifts from the drawing code.
            windows {
                iconFile.set(project.file("src/main/resources/noctorium.ico"))
                menuGroup = "Noctorium"
                // Stable across versions, so an upgrade replaces the install rather than sitting
                // beside it. Generated once; changing it strands everyone's existing installation.
                upgradeUuid = "8f5ac0d6-2f1a-4b6e-9a4e-1f3c2d6b7e10"
                dirChooser = true
                // A shortcut on the desktop, beside the Start menu entry above. Somebody who has just
                // installed a music player is going to open it now, and looking for it is a poor first
                // thing to ask of them.
                shortcut = true
                /*
                 * Deliberately not perUserInstall.
                 *
                 * jpackage installs a per-user build into %LOCALAPPDATA%\Noctorium, which is exactly where
                 * AppDirectories keeps settings, credentials, both cookie jars and the downloads. The
                 * installer would write the runtime and the bundled Chromium on top of them, and an
                 * uninstall would take the lot. A per-machine install lands in Program Files, costs one
                 * UAC prompt, and keeps the program and the listener data in the two places the operating
                 * system has for them.
                 */
            }

            linux {
                // dpkg and rpm take one square png rather than a container of sizes, so this is the
                // same mark drawn at 512 and committed beside the .ico.
                iconFile.set(project.file("src/main/resources/noctorium.png"))
                packageName = "noctorium"
                menuGroup = "Audio"
                appCategory = "AudioVideo"
                debMaintainer = "noctorium@users.noreply.github.com"
                rpmLicenseType = "GPL-3.0-only"
            }

            macOS {
                bundleID = "app.noctorium.desktop"
                dockName = "Noctorium"
                appCategory = "public.app-category.music"
                // Drawn from the same 512 pixel mark as the Linux icon, by macIcon, on the Mac that builds it.
                iconFile.set(layout.buildDirectory.file("macIcon/noctorium.icns"))
                /*
                 * A stand-in, because jpackage refuses any Mac version whose first number is 0 and this
                 * project is still 0.x. macDmg writes the real one into the bundle afterwards -- macOS
                 * itself has no such rule -- so the Finder shows 0.8.0 and not this.
                 */
                packageVersion = "1.0.$buildNumber"
                packageBuildVersion = "$buildNumber"
            }
        }
    }
}

/**
 * The version, where the running application can read it.
 *
 * Nothing in the built application knew what version it was -- the scrobbler reported a hardcoded
 * 0.1.0 and the updater would have had nothing to compare against. A jar manifest would do for a jar,
 * but jpackage builds a runtime image and the manifest is not where it ends up, so this is a plain
 * properties file written at build time from the same value the installers are named after.
 */
tasks.named<ProcessResources>("processResources") {
    val version = appVersion
    inputs.property("appVersion", version)
    from(resources.text.fromString("version=$version\n")) {
        rename { "noctorium-version.properties" }
    }
}

tasks.test {
    useJUnitPlatform()
    testLogging.exceptionFormat = org.gradle.api.tasks.testing.logging.TestExceptionFormat.FULL
    // Every test gets a folder of its own under build/, never the listener's. Tests that played
    // something wrote it into the real playback log -- over a hundred invented failures in a week -- and
    // the folder lookup also migrates an older application folder, which no test run should be doing.
    systemProperty("noctorium.home", layout.buildDirectory.dir("test-home").get().asFile.absolutePath)
    // Lets -Dnoctorium.writeIcons=true reach the test JVM, which is how the committed icon files are
    // regenerated from AppIcon after the drawing changes. Gradle does not pass its own system properties
    // down to the tests, so without this the generator silently does nothing and the guard test then
    // fails on a file nobody managed to rewrite.
    System.getProperty("noctorium.writeIcons")?.let { systemProperty("noctorium.writeIcons", it) }
    // Same again for the test that installs yt-dlp and mpv for real, which is off unless asked for:
    // it downloads fifty megabytes and depends on two other projects release pages being up.
    System.getProperty("noctorium.installTools")?.let { systemProperty("noctorium.installTools", it) }
    // And for the playback tests that run against a real track, real yt-dlp and real mpv: off unless
    // asked for, since they need all three and the network, and take half a minute each.
    System.getProperty("noctorium.live")?.let { systemProperty("noctorium.live", it) }
    // Where PlayerBarRenderCheck draws the player bar layouts, when it is asked to.
    System.getProperty("noctorium.renderBars")?.let { systemProperty("noctorium.renderBars", it) }
    // And an earlier set of those pictures to compare them with, pixel for pixel.
    System.getProperty("noctorium.compareWith")?.let { systemProperty("noctorium.compareWith", it) }
    // Where ConnectRenderCheck draws the Connect page and the player as the remote, when it is asked to.
    System.getProperty("noctorium.renderConnect")?.let { systemProperty("noctorium.renderConnect", it) }
    // Where ArtistRenderCheck draws artists' pages and Artists in Search, from the real services.
    System.getProperty("noctorium.renderArtists")?.let { systemProperty("noctorium.renderArtists", it) }
    System.getProperty("noctorium.renderLiked")?.let { systemProperty("noctorium.renderLiked", it) }
    System.getProperty("noctorium.renderSetup")?.let { systemProperty("noctorium.renderSetup", it) }
    System.getProperty("noctorium.renderShareCard")?.let { systemProperty("noctorium.renderShareCard", it) }
    System.getProperty("noctorium.renderNew")?.let { systemProperty("noctorium.renderNew", it) }
    System.getProperty("noctorium.renderEditors")?.let { systemProperty("noctorium.renderEditors", it) }
    System.getProperty("noctorium.editorMouse")?.let { systemProperty("noctorium.editorMouse", it) }
    // A live run wants the real programs, and the test folder above has none of its own. They are named
    // through the same variables a listener can set, so the lookup being tested is the real one.
    val installed = System.getenv("LOCALAPPDATA")?.let { file("$it/Noctorium/bin") }
    if (System.getProperty("noctorium.live") == "true" && installed?.isDirectory == true) {
        installed.resolve("mpv.exe").takeIf { it.isFile }?.let { environment("NOCTORIUM_MPV_PATH", it.absolutePath) }
        installed.resolve("yt-dlp.exe").takeIf { it.isFile }?.let { environment("NOCTORIUM_YTDLP_PATH", it.absolutePath) }
    }
}

/*
 * The player and the extractor, fetched at build time and shipped inside the application.
 *
 * Noctorium used to download these on first run, into the listener's own application data folder. That
 * worked, and then it did not: on one machine playback started and stopped a second later with no sound,
 * while the same code on another machine played perfectly. Downloading at run time makes every
 * installation slightly different -- a different mpv build, a different moment, a different antivirus
 * opinion about an executable that appeared in AppData -- and a bug that cannot be reproduced cannot be
 * fixed.
 *
 * Built in, one release carries one mpv and one yt-dlp, the same bytes for everybody. Nothing has to be
 * fetched, nothing has to be unpacked on the machine it runs on, and a fresh install can play a track
 * with no network beyond the music itself.
 *
 * The runtime installer stays, for two jobs it is still the right tool for: running from Gradle, where
 * there is no packaged copy, and replacing a yt-dlp that has aged out -- YouTube changes, and a yt-dlp
 * frozen at release time stops working long before the next release.
 */
val bundledToolsDir: Provider<Directory> = layout.buildDirectory.dir(
    // Compose takes a platform's extra files from a folder named after it; a Mac's is per architecture,
    // because mpv is.
    if (isMacHost) "appResources/macos-$macArch/bin" else "appResources/windows-x64/bin",
)

val fetchPlaybackTools by tasks.registering {
    description = "Downloads mpv and yt-dlp so they can be packaged with the application."
    outputs.dir(bundledToolsDir)
    // Cached between builds: these are fifty megabytes and they do not change between two runs of the
    // same build, so a rebuild should not go and ask GitHub again.
    val cache = layout.buildDirectory.dir("tools-cache")
    val target = bundledToolsDir
    // Copied into the task, because the configuration cache cannot keep a reference to the build script.
    val onMac = isMacHost
    val onArm = isArmHost

    doLast {
        val cacheDir = cache.get().asFile.apply { mkdirs() }
        val outDir = target.get().asFile.apply { mkdirs() }

        fun fetch(url: String, into: File) {
            if (into.exists() && into.length() > 0) return
            println("Fetching ${into.name}")
            val partial = File(into.parentFile, into.name + ".part")
            URI(url).toURL().openStream().use { input: java.io.InputStream ->
                partial.outputStream().use { output -> input.copyTo(output) }
            }
            // Moved rather than renamed: File.renameTo answers false and says nothing when it cannot, and
            // the next step then failed to open an archive that was never put where it was looked for.
            check(partial.length() > 0) { "Nothing was downloaded from $url" }
            Files.move(partial.toPath(), into.toPath(), StandardCopyOption.REPLACE_EXISTING)
        }

        fun latestAsset(repository: String, match: Regex): String {
            val connection = URI("https://api.github.com/repos/$repository/releases/latest")
                .toURL().openConnection() as HttpURLConnection
            connection.setRequestProperty("Accept", "application/vnd.github+json")
            // Unauthenticated calls are limited per address, and every build on a shared CI runner comes
            // from the same handful of addresses. Without this a release can fail on a rate limit that
            // has nothing to do with this project.
            System.getenv("GITHUB_TOKEN")?.takeIf { it.isNotBlank() }?.let {
                connection.setRequestProperty("Authorization", "Bearer $it")
            }
            val body = connection.inputStream.bufferedReader().use { it.readText() }
            return Regex(""""browser_download_url"\s*:\s*"([^"]+)"""")
                .findAll(body)
                .map { it.groupValues[1] }
                .firstOrNull { match.containsMatchIn(it.substringAfterLast('/')) }
                ?: error("No asset matching $match in the latest $repository release")
        }

        fun runTool(vararg command: String) {
            val process = ProcessBuilder(*command).redirectErrorStream(true).start()
            val output = process.inputStream.bufferedReader().use { it.readText() }
            check(process.waitFor() == 0) { "${command.joinToString(" ")} failed: $output" }
        }

        /*
         * A Mac carries both as well. yt-dlp's macOS build is one universal file. mpv is the weekly build
         * mpv's own site points Mac users to, from eko5624/mpv-mac -- a whole mpv.app, kept whole because the
         * program inside it loads libraries from beside itself -- for this machine's architecture only, which
         * is why there are two Mac disk images. Unpacked with ditto, which keeps the permissions and the
         * signature the bundle came with.
         */
        if (onMac) {
            val ytDlp = File(outDir, "yt-dlp")
            fetch("https://github.com/yt-dlp/yt-dlp/releases/latest/download/yt-dlp_macos", ytDlp)
            ytDlp.setExecutable(true, false)

            val architecture = if (onArm) "arm64" else "x86_64"
            val mpvUrl = latestAsset("eko5624/mpv-mac", Regex("""^mpv-$architecture-git-[0-9a-f]+\.zip$"""))
            val archive = File(cacheDir, mpvUrl.substringAfterLast('/'))
            fetch(mpvUrl, archive)
            val unpacked = File(cacheDir, "mpv-mac").apply { deleteRecursively(); mkdirs() }
            runTool("/usr/bin/ditto", "-x", "-k", archive.absolutePath, unpacked.absolutePath)
            val bundle = unpacked.walkTopDown().firstOrNull { it.isDirectory && it.name == "mpv.app" }
                ?: error("The mpv archive contained no mpv.app")
            val placed = File(outDir, "mpv.app").apply { deleteRecursively() }
            runTool("/usr/bin/ditto", bundle.absolutePath, placed.absolutePath)
            println("Bundled: yt-dlp (${ytDlp.length() / 1_048_576} MB), mpv.app from ${archive.name}")
            return@doLast
        }

        // The folder is made on every platform even though only Windows and the Mac fill it: Compose is
        // handed appResourcesRootDir unconditionally, and a root that does not exist is not something to
        // find out about twenty minutes into the Linux half of a release.
        if (!org.gradle.internal.os.OperatingSystem.current().isWindows) {
            println("Not Windows: mpv and yt-dlp come from the package manager here, so nothing is bundled.")
            return@doLast
        }

        // One standalone executable, straight into place.
        fetch("https://github.com/yt-dlp/yt-dlp/releases/latest/download/yt-dlp.exe", File(outDir, "yt-dlp.exe"))

        // mpv comes as an archive of a whole program folder. Not the -dev variant, which holds headers
        // rather than a program, and not the -v3 one, which needs AVX2 and dies on older processors.
        val mpvUrl = latestAsset(
            "shinchiro/mpv-winbuild-cmake",
            Regex("""^mpv-x86_64-(?!v3)\d+-git-[0-9a-f]+\.7z$"""),
        )
        val archive = File(cacheDir, mpvUrl.substringAfterLast('/'))
        fetch(mpvUrl, archive)

        val unpacked = File(cacheDir, "mpv").apply { deleteRecursively(); mkdirs() }
        // bsdtar, which ships in Windows and reads 7z. A build machine is a controlled place to depend
        // on that; the listener's machine was not, which is half of why this moved to build time.
        val tar = File(System.getenv("SystemRoot") ?: "C:/Windows", "System32/tar.exe").absolutePath
        val unpack = ProcessBuilder(tar, "-xf", archive.absolutePath)
            .directory(unpacked)
            .redirectErrorStream(true)
            .start()
        val unpackOutput = unpack.inputStream.bufferedReader().use { it.readText() }
        check(unpack.waitFor() == 0) { "Could not unpack the mpv archive: $unpackOutput" }

        val mpv = unpacked.walkTopDown().firstOrNull { it.isFile && it.name.equals("mpv.exe", ignoreCase = true) }
            ?: error("The mpv archive contained no mpv.exe")
        mpv.copyTo(File(outDir, "mpv.exe"), overwrite = true)
        unpacked.walkTopDown().firstOrNull { it.isFile && it.name.equals("d3dcompiler_43.dll", ignoreCase = true) }
            ?.copyTo(File(outDir, "d3dcompiler_43.dll"), overwrite = true)

        println("Bundled: " + outDir.listFiles()?.joinToString { "${it.name} (${it.length() / 1_048_576} MB)" })
    }
}

/*
 * Noctorium Remote (Settings › Remote control › v2), built from remote/ -- a Tauri window round the player server's
 * remote.html -- and laid down in the app's resources beside mpv, so it ships inside every installer. It needs
 * cargo, which GitHub's runners have; where there is none (or -PnoRemote) it is left out and Settings says so.
 * Linux needs WebKitGTK's development files for it (libwebkit2gtk-4.1-dev).
 */
val remoteResourcesDir: Provider<Directory> = layout.buildDirectory.dir(
    when {
        isMacHost -> "appResources/macos-$macArch/bin"
        hostOs.startsWith("windows") -> "appResources/windows-x64/bin"
        isArmHost -> "appResources/linux-arm64/bin"
        else -> "appResources/linux-x64/bin"
    },
)

val buildRemote by tasks.registering {
    description = "Builds Noctorium Remote (remote/) into the app's resources."
    val target = remoteResourcesDir
    val crate = layout.projectDirectory.dir("remote")
    val skip = providers.gradleProperty("noRemote").isPresent
    val cargoTarget = providers.environmentVariable("CARGO_TARGET_DIR").orElse(layout.buildDirectory.dir("remote-target").map { it.asFile.absolutePath })
    val windows = hostOs.startsWith("windows")
    inputs.dir(crate.dir("src"))
    inputs.file(crate.file("Cargo.toml"))
    outputs.dir(target)
    doLast {
        if (skip) return@doLast println("Noctorium Remote left out (-PnoRemote).")
        val cargo = listOf("cargo", "${System.getProperty("user.home")}/.cargo/bin/cargo").firstOrNull { candidate ->
            runCatching { ProcessBuilder(candidate, "--version").redirectErrorStream(true).start().waitFor() == 0 }.getOrDefault(false)
        } ?: return@doLast println("No cargo here: Noctorium Remote is left out of this build.")
        val build = ProcessBuilder(cargo, "build", "--release", "--locked")
            .directory(crate.asFile)
            .redirectErrorStream(true)
            .also { it.environment()["CARGO_TARGET_DIR"] = cargoTarget.get() }
            .start()
        build.inputStream.bufferedReader().forEachLine(::println)
        check(build.waitFor() == 0) { "Noctorium Remote did not build." }
        val name = if (windows) "noctorium-remote.exe" else "noctorium-remote"
        val built = File(cargoTarget.get(), "release/$name")
        val placed = File(target.get().asFile.apply { mkdirs() }, name)
        built.copyTo(placed, overwrite = true)
        placed.setExecutable(true, false)
        println("Bundled: $name (${placed.length() / 1024} KB)")
    }
}
// Everything that produces something installable needs the tools in place first.
listOf(
    // prepareAppResources is the one that actually copies them in; the rest are the entry points
    // somebody types, and Gradle wants the dependency stated on each rather than inferred.
    "prepareAppResources",
    "createDistributable",
    "packageMsi",
    "packageExe",
    "runDistributable",
    "run",
).forEach { name ->
    tasks.matching { it.name == name }.configureEach { dependsOn(fetchPlaybackTools, buildRemote) }
}

/**
 * resources/noctorium.jsa: Noctorium's classes as Java keeps them once loaded, which takes a second and more off a start.
 *
 * Java uses such an archive only where the jars have the path, the size and the date they had when it was made. So it is
 * made in the folder Noctorium installs into, with every jar given one fixed date; and since the Windows installer
 * shifts dates by the time zone, the .msi has Noctorium put them back (--settle-files, below). Installed anywhere else, or
 * by the setup .exe, the archive is passed over and Noctorium starts without it.
 *
 * On its own, before packaging: `gradlew classArchive`, then `gradlew packageMsi`. It needs a computer with no Noctorium
 * installed and the right to write there, as GitHub's runners have; -PinstalledAt=<folder> tries it elsewhere.
 *
 * src/main/cds/classes.lst is what a start loads, written by a Noctorium started with JAVA_TOOL_OPTIONS set to
 * "-Xshare:off -XX:DumpLoadedClassList=<file>". A class in it that is gone is skipped, and a new one is loaded as ever, so
 * it only needs making again now and then.
 */
val classArchive by tasks.registering {
    description = "Makes the archive of loaded classes the Windows package starts from."
    dependsOn("createDistributable")
    val built = layout.buildDirectory.dir("compose/binaries/main/app/Noctorium")
    val installed = File((findProperty("installedAt") as String?) ?: "C:/Program Files/Noctorium")
    val list = layout.projectDirectory.file("src/main/cds/classes.lst")
    val archive = layout.buildDirectory.file("appResources/windows-x64/noctorium.jsa")
    val windows = hostOs.startsWith("windows")
    onlyIf { windows }
    doLast {
        check(!installed.exists()) { "$installed is there already, and is left alone." }
        try {
            built.get().asFile.copyRecursively(installed)
            File(installed, "app").listFiles { file -> file.extension == "jar" }.orEmpty().forEach { check(it.setLastModified(1_577_836_800_000)) }
            val made = File(installed, "app/resources/noctorium.jsa").apply { delete() }
            val dump = ProcessBuilder(File(installed, "Noctorium.exe").absolutePath).redirectErrorStream(true)
                .also { it.environment()["JAVA_TOOL_OPTIONS"] = "-Xshare:dump -Xlog:cds=error,cds+heap=error -XX:SharedClassListFile=\"${list.asFile.absolutePath}\"" }
                .start()
            val output = dump.inputStream.bufferedReader().use { it.readText() }
            dump.waitFor()
            check(made.length() > 20_000_000) { "No class archive was made: ${output.takeLast(2_000)}" }
            made.copyTo(archive.get().asFile, overwrite = true)
            println("Class archive: ${made.length() / 1_048_576} MB")
        } finally {
            installed.deleteRecursively()
        }
    }
}

/*
 * The .msi skips what Noctorium's own installs already skip, whoever starts it and whenever.
 *
 * The installers and the in-app updater hand msiexec MSIFASTINSTALL=7: no System Restore point, and no
 * costing but the files'. An upgrade, though, is two installs -- before the new version goes in, the old one
 * is removed, and Windows Installer runs that removal from the old version's own package, with nothing from
 * the command line. So upgrading 0.9.0 to 0.10.1 on the computer this was measured on still made a restore
 * point, named "Removed Noctorium" -- a Volume Shadow Copy snapshot, in the middle of the 22.6 seconds the
 * upgrade took from start to finish. Written into the package's own Property table, the setting goes
 * wherever the package goes: into the removal of this version when the next one replaces it, and into an
 * install somebody starts by opening the .msi. It also has the installed Noctorium give its jars the date classArchive
 * gave them, which one that cannot does no harm by. The setup .exe has its own copy of the .msi inside it, made
 * before this runs, and is the same as ever.
 */
tasks.matching { it.name == "packageMsi" }.configureEach {
    val packages = layout.buildDirectory.dir("compose/binaries/main/msi")
    doLast {
        val script = File(temporaryDir, "fast-install.ps1")
        script.writeText(
            """
            |${'$'}ErrorActionPreference = 'Stop'
            |${'$'}installer = New-Object -ComObject WindowsInstaller.Installer
            |function Call(${'$'}on, ${'$'}name, ${'$'}arguments) { ${'$'}on.GetType().InvokeMember(${'$'}name, 'InvokeMethod', ${'$'}null, ${'$'}on, ${'$'}arguments) }
            |# A database stays open, and cannot be opened again, until every handle on it has gone.
            |function Release(${'$'}handle) { [void][Runtime.InteropServices.Marshal]::FinalReleaseComObject(${'$'}handle) }
            |function Run(${'$'}db, ${'$'}sql) {
            |    ${'$'}view = Call ${'$'}db 'OpenView' @(${'$'}sql)
            |    Call ${'$'}view 'Execute' ${'$'}null | Out-Null
            |    Call ${'$'}view 'Close' ${'$'}null | Out-Null
            |    Release ${'$'}view
            |}
            |function Rows(${'$'}db, ${'$'}sql) {
            |    ${'$'}view = Call ${'$'}db 'OpenView' @(${'$'}sql)
            |    Call ${'$'}view 'Execute' ${'$'}null | Out-Null
            |    while (${'$'}null -ne (${'$'}row = Call ${'$'}view 'Fetch' ${'$'}null)) { ${'$'}row.GetType().InvokeMember('StringData', 'GetProperty', ${'$'}null, ${'$'}row, @(1)); Release ${'$'}row }
            |    Call ${'$'}view 'Close' ${'$'}null | Out-Null
            |    Release ${'$'}view
            |}
            |${'$'}msi = ${'$'}args[0]
            |${'$'}db = Call ${'$'}installer 'OpenDatabase' @(${'$'}msi, 1)
            |Run ${'$'}db "DELETE FROM Property WHERE Property = 'MSIFASTINSTALL'"
            |Run ${'$'}db "INSERT INTO Property (Property, Value) VALUES ('MSIFASTINSTALL', '7')"
            |# 34: a program in a folder of the package's; 64: whatever it answers; 1024 and 2048: during the install, with its rights.
            |Run ${'$'}db "DELETE FROM CustomAction WHERE Action = 'SettleFiles'"
            |Run ${'$'}db "INSERT INTO CustomAction (Action, Type, Source, Target) VALUES ('SettleFiles', 3170, 'INSTALLDIR', '`"[INSTALLDIR]Noctorium.exe`" --settle-files')"
            |Run ${'$'}db "DELETE FROM InstallExecuteSequence WHERE Action = 'SettleFiles'"
            |Run ${'$'}db "INSERT INTO InstallExecuteSequence (Action, Condition, Sequence) VALUES ('SettleFiles', 'NOT (REMOVE = `"ALL`")', 6590)"
            |Call ${'$'}db 'Commit' ${'$'}null | Out-Null
            |Release ${'$'}db
            |[GC]::Collect(); [GC]::WaitForPendingFinalizers()
            |${'$'}check = Call ${'$'}installer 'OpenDatabase' @(${'$'}msi, 0)
            |${'$'}value = Rows ${'$'}check "SELECT Value FROM Property WHERE Property = 'MSIFASTINSTALL'"
            |if (${'$'}value -ne '7') { throw "MSIFASTINSTALL is '${'$'}value' in ${'$'}msi" }
            """.trimMargin(),
        )
        val powershell = File(System.getenv("SystemRoot") ?: "C:/Windows", "System32/WindowsPowerShell/v1.0/powershell.exe")
        packages.get().asFile.listFiles { file -> file.extension == "msi" }.orEmpty().forEach { msi ->
            val process = ProcessBuilder(
                powershell.absolutePath, "-NoProfile", "-NonInteractive", "-ExecutionPolicy", "Bypass",
                "-File", script.absolutePath, msi.absolutePath,
            ).redirectErrorStream(true).start()
            val output = process.inputStream.bufferedReader().use { it.readText() }
            check(process.waitFor() == 0) { "Could not write MSIFASTINSTALL into ${msi.name}: $output" }
            println("${msi.name}: MSIFASTINSTALL=7 in its Property table")
        }
    }
}

/**
 * The Mac's icon, an .icns, made from the 512 pixel png the Linux packages use.
 *
 * Made at build time with the two tools every Mac has for it, rather than committed: an .icns is a dozen
 * images of one drawing, and keeping a second copy of the mark in the repository is one more thing to forget
 * when the mark changes.
 */
val macIcon by tasks.registering {
    description = "Draws the macOS .icns from the committed png."
    val png = file("src/main/resources/noctorium.png")
    val icns = layout.buildDirectory.file("macIcon/noctorium.icns")
    inputs.file(png)
    outputs.file(icns)
    val onMac = isMacHost
    onlyIf { onMac }
    doLast {
        // Defined here, inside the action, so that no task holds a reference to the build script: the
        // configuration cache refuses to store one.
        fun macTool(vararg command: String) {
            val process = ProcessBuilder(*command).redirectErrorStream(true).start()
            val output = process.inputStream.bufferedReader().use { it.readText() }
            check(process.waitFor() == 0) { "${command.joinToString(" ")} failed: $output" }
        }
        val set = File(temporaryDir, "noctorium.iconset").apply { deleteRecursively(); mkdirs() }
        listOf(
            "16x16" to 16, "16x16@2x" to 32, "32x32" to 32, "32x32@2x" to 64, "128x128" to 128,
            "128x128@2x" to 256, "256x256" to 256, "256x256@2x" to 512, "512x512" to 512,
        ).forEach { (name, size) ->
            macTool("/usr/bin/sips", "-z", "$size", "$size", png.absolutePath, "--out", File(set, "icon_$name.png").absolutePath)
        }
        icns.get().asFile.parentFile.mkdirs()
        macTool("/usr/bin/iconutil", "-c", "icns", set.absolutePath, "-o", icns.get().asFile.absolutePath)
    }
}

tasks.matching { it.name == "createDistributable" || it.name == "runDistributable" }.configureEach { dependsOn(macIcon) }

/**
 * Noctorium-<version>-macos-<arm64|x64>.dmg: the application bundle, finished and packed for dragging into
 * Applications.
 *
 * Three things happen to the bundle jpackage made before it is packed. Its version is put right, since
 * jpackage would only take the stand-in above. Then it is signed -- ad hoc, with no developer identity behind
 * it, because Noctorium has none -- which is still what Apple silicon requires of every program before it
 * will run it at all, and what turns macOS's verdict on a downloaded copy from "damaged" into the question
 * an unidentified developer gets. The bundled mpv and yt-dlp are signed first and the whole after, so the
 * outer seal covers them as they are. And the disk image gets the usual link to Applications beside it.
 */
val macDmg by tasks.registering {
    group = "distribution"
    description = "Builds the macOS disk image from the application bundle. Only on a Mac."
    dependsOn("createDistributable")
    val onMac = isMacHost
    val shownVersion = packagedVersion
    val build = buildNumber
    onlyIf { onMac }
    val app = layout.buildDirectory.dir("compose/binaries/main/app/Noctorium.app")
    val image = layout.buildDirectory.file("compose/binaries/main/dmg/Noctorium-$appVersion-macos-$macArch.dmg")
    outputs.file(image)
    doLast {
        // Defined here, inside the action, so that no task holds a reference to the build script: the
        // configuration cache refuses to store one.
        fun macTool(vararg command: String) {
            val process = ProcessBuilder(*command).redirectErrorStream(true).start()
            val output = process.inputStream.bufferedReader().use { it.readText() }
            check(process.waitFor() == 0) { "${command.joinToString(" ")} failed: $output" }
        }
        val bundle = app.get().asFile
        check(bundle.isDirectory) { "No application bundle at $bundle" }
        val tools = File(bundle, "Contents/app/resources/bin")
        File(tools, "yt-dlp").takeIf { it.isFile }?.setExecutable(true, false)
        File(tools, "mpv.app/Contents/MacOS/mpv").takeIf { it.isFile }?.setExecutable(true, false)

        val plist = File(bundle, "Contents/Info.plist").absolutePath
        macTool("/usr/libexec/PlistBuddy", "-c", "Set :CFBundleShortVersionString $shownVersion", plist)
        macTool("/usr/libexec/PlistBuddy", "-c", "Set :CFBundleVersion $build", plist)
        // What macOS says when Connect first looks for the listener's other devices, in place of its generic
        // "find devices on local networks".
        macTool(
            "/usr/libexec/PlistBuddy", "-c",
            "Add :NSLocalNetworkUsageDescription string Noctorium Connect finds your other devices with Noctorium on this network, so the music can move between them.",
            plist,
        )

        // Extended attributes picked up on the way -- a quarantine mark, Finder information -- make codesign
        // refuse with "resource fork, Finder information, or similar detritus not allowed".
        macTool("/usr/bin/xattr", "-cr", bundle.absolutePath)
        File(tools, "yt-dlp").takeIf { it.isFile }?.let { macTool("/usr/bin/codesign", "--force", "--sign", "-", it.absolutePath) }
        File(tools, "mpv.app").takeIf { it.isDirectory }?.let { macTool("/usr/bin/codesign", "--force", "--deep", "--sign", "-", it.absolutePath) }
        macTool("/usr/bin/codesign", "--force", "--deep", "--sign", "-", bundle.absolutePath)
        macTool("/usr/bin/codesign", "--verify", "--deep", "--strict", "--verbose=2", bundle.absolutePath)

        val stage = File(temporaryDir, "stage").apply { deleteRecursively(); mkdirs() }
        macTool("/usr/bin/ditto", bundle.absolutePath, File(stage, "Noctorium.app").absolutePath)
        Files.createSymbolicLink(File(stage, "Applications").toPath(), File("/Applications").toPath())
        val out = image.get().asFile.apply { parentFile.mkdirs(); delete() }
        macTool(
            "/usr/bin/hdiutil", "create", "-volname", "Noctorium", "-srcfolder", stage.absolutePath,
            "-ov", "-format", "UDZO", out.absolutePath,
        )
        println("Made ${out.name} (${out.length() / 1_048_576} MB)")
    }
}

/**
 * Runs one request through the embedded browser and prints the status, by hand.
 *
 * Checking that Chromium starts without a window on this machine, and that a page can answer back, is not
 * something a unit test can do -- it needs the real browser and the real network -- so it is a task.
 */
tasks.register<JavaExec>("cefProbe") {
    group = "verification"
    description = "Makes one SoundCloud request through embedded Chromium and prints what came back."
    mainClass.set("app.noctorium.auth.CefRequesterProbe")
    classpath = sourceSets["main"].runtimeClasspath
    // `-Pargs="PUT <url> <token>"`, so the method and target can be varied without editing the probe.
    if (project.hasProperty("args")) args((project.property("args") as String).split(" "))
}
