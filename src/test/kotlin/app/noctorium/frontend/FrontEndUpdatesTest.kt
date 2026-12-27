package app.noctorium.frontend

import app.noctorium.core.AppState
import app.noctorium.desktopAppState
import app.noctorium.playback.MpvPlaybackEngine
import app.noctorium.playback.YtDlpService
import app.noctorium.update.UpdateClock
import app.noctorium.update.Version
import app.noctorium.web.WIRE_VERSION
import app.noctorium.web.WebPlayer
import com.sun.net.httpserver.HttpServer
import kotlinx.coroutines.runBlocking
import java.io.ByteArrayOutputStream
import java.net.InetAddress
import java.net.InetSocketAddress
import java.nio.file.Files
import java.security.MessageDigest
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.CopyOnWriteArrayList
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** The front-ends downloading and updating themselves, against a GitHub on this computer. */
class FrontEndUpdatesTest {
    private val windows = System.getProperty("os.name").startsWith("Windows")
    private val platform = if (windows) "windows-x64" else "linux-x64"
    private val folder = Files.createTempDirectory("noctorium-frontends")
    private val asked = CopyOnWriteArrayList<String>()
    private val files = ConcurrentHashMap<String, ByteArray>()
    private val releases = CopyOnWriteArrayList<Pair<String, String>>()
    private val github = HttpServer.create(InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0).apply {
        createContext("/") { exchange ->
            val path = exchange.requestURI.path
            asked += path
            val body = files[path] ?: if (path.endsWith("/releases")) releases(path.removePrefix("/repos/").removeSuffix("/releases")) else null
            exchange.sendResponseHeaders(if (body == null) 404 else 200, body?.size?.toLong() ?: -1)
            body?.let { exchange.responseBody.write(it) }
            exchange.close()
        }
        start()
    }
    private val address = "http://127.0.0.1:${github.address.port}"
    private var now = 1_800_000_000_000
    private val states = mutableListOf<AutoCloseable>()

    private fun releases(repository: String) =
        releases.filter { it.first == repository }.joinToString(",", "[", "]") { it.second }.toByteArray()

    private fun frontEnds(): FrontEnds {
        val backend = YtDlpService()
        val state: AppState = desktopAppState().also { states += AutoCloseable(it::close) }
        val engine = WebPlayer.engineFor(MpvPlaybackEngine(backend), backend, { null }, preferBrowser = false)
        return FrontEnds(state, engine, backend, folder, platform, apiBase = address, clock = UpdateClock { now }).also { states += AutoCloseable(it::close) }
    }

    /** A program that stays open for [seconds]. */
    private fun zip(version: String, seconds: Int = 0) = ByteArrayOutputStream().also { bytes ->
        ZipOutputStream(bytes).use { out ->
            fun put(name: String, text: String) { out.putNextEntry(ZipEntry(name)); out.write(text.toByteArray()); out.closeEntry() }
            put("frontend.json", """{"run":"${if (windows) "app.cmd" else "app.sh"}"}""")
            put("app.cmd", "@ping -n ${seconds + 1} 127.0.0.1 >nul\r\n")
            put("app.sh", "#!/bin/sh\nsleep $seconds\n")
            put("which.txt", version)
        }
    }.toByteArray()

    private fun release(version: String, wire: Int = WIRE_VERSION, repository: String = "Noctorium/noctorium-frontends", id: String = "rust", sums: Boolean = true, damaged: Boolean = false, seconds: Int = 0) {
        val name = "noctorium-frontend-$id-$platform.zip"
        val zip = zip(version, seconds)
        val sha = MessageDigest.getInstance("SHA-256").digest(zip).joinToString("") { "%02x".format(it) }
        files["/$version/$name"] = if (damaged) zip.copyOf().also { it[40] = (it[40] + 1).toByte() } else zip
        files["/$version/sums"] = "$sha  $name\n".toByteArray()
        val assets = buildList {
            add("""{"name":"$name","browser_download_url":"$address/$version/$name","size":${zip.size}}""")
            add("""{"name":"wire-$wire","browser_download_url":"$address/wire","size":2}""")
            if (sums) add("""{"name":"SHA256SUMS.txt","browser_download_url":"$address/$version/sums","size":100}""")
        }
        releases += repository to """{"tag_name":"v$version","draft":false,"prerelease":false,"assets":[${assets.joinToString(",")}]}"""
    }

    /** One from Noctorium 0.75, which only says that version. */
    private fun fromBefore() {
        val home = Files.createDirectories(folder.resolve("rust"))
        Files.writeString(home.resolve("noctorium-version.txt"), "0.75.0")
        Files.writeString(home.resolve("which.txt"), "0.75.0")
    }

    private fun which(id: String = "rust") = folder.resolve(id).resolve("which.txt").takeIf(Files::exists)?.let(Files::readString)

    private fun waitFor(what: String, check: () -> Boolean) {
        val until = System.currentTimeMillis() + 15_000
        while (!check()) {
            if (System.currentTimeMillis() > until) error("Timed out waiting for $what")
            Thread.sleep(20)
        }
    }

    @AfterTest
    fun clean() {
        states.asReversed().forEach { runCatching { it.close() } }
        github.stop(0)
        folder.toFile().deleteRecursively()
    }

    @Test
    fun `the newest one that speaks this Noctorium's wire is downloaded`() = runBlocking {
        release("1.9.0")
        release("1.10.0")
        release("2.0.0", wire = WIRE_VERSION + 1)
        val frontEnds = frontEnds()
        assertNull(frontEnds.download(FrontEnd.RUST))
        assertEquals("1.10.0", which())
        assertEquals(FrontEndStatus.Ready, frontEnds.status.value[FrontEnd.RUST])
        assertEquals(Version(1, 10, 0), frontEnds.versions.value[FrontEnd.RUST]!!.installed)
        assertEquals(setOf("rust"), folder.toFile().list()!!.toSet(), "left something behind")
    }

    @Test
    fun `one from before front-ends had versions of their own is kept, and updated`() = runBlocking {
        fromBefore()
        release("1.0.0")
        val frontEnds = frontEnds()
        assertTrue(frontEnds.installed(FrontEnd.RUST))
        frontEnds.keepUpToDate()
        waitFor("the update") { frontEnds.versions.value[FrontEnd.RUST] == FrontEndVersions(Version(1, 0, 0)) }
        assertEquals("1.0.0", which())
        assertEquals(1, asked.count { it.endsWith("/releases") }, "only the repository of the one that is here is asked")
    }

    @Test
    fun `a damaged download, or one without a checksum, leaves the old one working`() = runBlocking {
        fromBefore()
        val frontEnds = frontEnds()
        release("1.0.0", damaged = true)
        assertNotNull(frontEnds.checkForUpdates(install = true))
        assertEquals("0.75.0", which())
        release("1.0.1", sums = false)
        assertNotNull(frontEnds.checkForUpdates(install = true))
        assertEquals("0.75.0", which())
        assertEquals(FrontEndStatus.Ready, frontEnds.status.value[FrontEnd.RUST])
        assertEquals(setOf("rust"), folder.toFile().list()!!.filterNot { "part" in it }.toSet())
    }

    @Test
    fun `an open one is updated once it is closed`() = runBlocking {
        // Long enough for the update to be fetched meanwhile, on a slow computer too.
        release("1.0.0", seconds = 8)
        val frontEnds = frontEnds()
        assertNull(frontEnds.download(FrontEnd.RUST))
        // A Mac unpacks with ditto, which goes by the permissions in the zip, and Java writes none.
        folder.resolve("rust/app.sh").toFile().setExecutable(true)
        assertNull(frontEnds.open(FrontEnd.RUST))
        release("1.1.0")
        assertNull(frontEnds.checkForUpdates(install = true))
        assertEquals(FrontEnd.RUST, frontEnds.open.value, "it closed too soon to prove anything")
        assertEquals("1.0.0", which())
        assertEquals(Version(1, 1, 0), frontEnds.versions.value[FrontEnd.RUST]!!.waiting)
        waitFor("it to go in") { which() == "1.1.0" && frontEnds.versions.value[FrontEnd.RUST]!!.waiting == null }
        assertEquals(FrontEndVersions(Version(1, 1, 0)), frontEnds.versions.value[FrontEnd.RUST])
    }

    @Test
    fun `one that waited when Noctorium was closed goes in at the next start, and a half done swap is mended`() {
        fromBefore()
        Files.move(folder.resolve("rust"), folder.resolve("rust.old"))
        val gtk = Files.createDirectories(folder.resolve("rust.next"))
        Files.writeString(gtk.resolve("noctorium-version.txt"), "1.0.0")
        Files.writeString(gtk.resolve("wire.txt"), "$WIRE_VERSION")
        Files.writeString(gtk.resolve("which.txt"), "1.0.0")
        val frontEnds = frontEnds().also { it.keepUpdated(false) }
        frontEnds.keepUpToDate()
        assertEquals("1.0.0", which())
        assertEquals(setOf("rust", "no-updates.txt"), folder.toFile().list()!!.toSet())
    }

    @Test
    fun `switched off, nothing is asked by itself, and a look by hand only says what is out`() = runBlocking {
        fromBefore()
        release("1.0.0")
        val frontEnds = frontEnds()
        frontEnds.keepUpdated(false)
        frontEnds.keepUpToDate()
        Thread.sleep(300)
        assertEquals(emptyList(), asked.toList())
        assertFalse(frontEnds().keepUpdated.value, "forgotten at the next start")
        assertNull(frontEnds.checkForUpdates(install = false))
        assertEquals("0.75.0", which())
        assertEquals(Version(1, 0, 0), frontEnds.versions.value[FrontEnd.RUST]!!.available)
        assertNull(frontEnds.download(FrontEnd.RUST))
        assertNull(frontEnds.versions.value[FrontEnd.RUST]!!.available)
    }

    @Test
    fun `the overlay comes from a repository of its own`() = runBlocking {
        release("1.0.0", repository = "Noctorium/Noctorium-Overlay", id = "overlay")
        val frontEnds = frontEnds()
        assertNull(frontEnds.download(FrontEnd.OVERLAY))
        assertEquals("1.0.0", which("overlay"))
        assertNotNull(frontEnds.download(FrontEnd.RUST), "the front-ends' own repository has none")
        assertTrue(frontEnds.status.value[FrontEnd.RUST] is FrontEndStatus.Failed)
    }
}