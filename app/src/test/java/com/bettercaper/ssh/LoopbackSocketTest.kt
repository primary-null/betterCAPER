package com.bettercaper.ssh

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LoopbackSocketTest {
    @Test
    fun tunnelPortIsOnlyReachableFromThisDevice() {
        openLoopbackSocket().use { socket ->
            assertEquals("127.0.0.1", socket.inetAddress.hostAddress)
            assertTrue(socket.localPort > 0)
        }
    }
}
