package net

import java.net.InetAddress
import java.net.ServerSocket
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** Not part of the original client: the pings the lobby's world list shows (pingWorld). */
class WorldPingTest {

	private fun ping(host: String, port: Int): Int {
		var ping: Int = -1
		pingWorld(host, port) { ping = it }
		return ping
	}

	@Test
	fun aRunningWorldAnswers() {
		ServerSocket(0, 1, InetAddress.getLoopbackAddress()).use { server ->
			assertTrue(ping("127.0.0.1", server.localPort) in 0 until NO_PING)
		}
	}

	@Test
	fun aStoppedWorldHasNoPing() {
		val port: Int = ServerSocket(0, 1, InetAddress.getLoopbackAddress()).use { it.localPort }
		assertEquals(NO_PING, ping("127.0.0.1", port))
		assertEquals(NO_PING, ping("world.invalid", port))
	}
}
