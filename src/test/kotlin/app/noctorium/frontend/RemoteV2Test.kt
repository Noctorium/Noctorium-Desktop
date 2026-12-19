package app.noctorium.frontend

import kotlin.test.Test
import kotlin.test.assertEquals

class RemoteV2Test {
    @Test
    fun `the browser remote is the player server's remote page, on this computer and behind its key`() {
        assertEquals("http://127.0.0.1:7320/remote.html?key=abc", RemoteV2.remotePage("http://127.0.0.1:7320/?key=abc"))
    }
}