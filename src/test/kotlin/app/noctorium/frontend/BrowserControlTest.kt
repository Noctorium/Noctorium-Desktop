package app.noctorium.frontend

import app.noctorium.desktopAppState
import app.noctorium.frontEnds
import java.io.IOException
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.NetworkInterface
import java.net.Socket
import java.net.URI
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** Control from a browser serves this computer only: on, the page answers on loopback and on no other address. */
class BrowserControlTest {

    @Test
    fun `on, the page answers on localhost and on none of this computer's other addresses`() {
        val state = desktopAppState()
        try {
            val control = BrowserControl(frontEnds, Files.createTempDirectory("browser-control").resolve("on"))
            assertNull(control.turn(true))
            val shown = control.address.value!!
            assertTrue(shown.startsWith("http://localhost:") && "key=" in shown, shown)
            val port = URI(shown).port
            Socket().use { it.connect(InetSocketAddress(InetAddress.getLoopbackAddress(), port), 2_000) }
            val others = NetworkInterface.getNetworkInterfaces().toList()
                .filter { it.isUp && !it.isLoopback }
                .flatMap { it.inetAddresses.toList() }
                .filterNot { it.isLinkLocalAddress || it.isLoopbackAddress }
            for (other in others) {
                assertFailsWith<IOException>("answered on $other") { Socket().use { it.connect(InetSocketAddress(other, port), 1_000) } }
            }
            assertNull(control.turn(false))
            assertNull(control.address.value)
        } finally {
            frontEnds.close()
            state.close()
        }
    }
}
