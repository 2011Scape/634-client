package com.jagex.game.runetek5.network

import com.jagex.game.runetek5.WorldConnectionInfo
import com.jagex.game.runetek5.network.world.WorldAddress
import kotlin.test.Test
import kotlin.test.assertEquals

/** Not part of the original client: a world's `host:port` from the lobby (WorldAddress). */
class WorldAddressTest {

	private fun resolve(address: String?): String {
		val launch: WorldConnectionInfo = WorldConnectionInfo()
		launch.host = "launch.example"
		launch.primaryPort = 50001
		launch.secondaryPort = 40001
		val world: WorldConnectionInfo = WorldConnectionInfo()
		WorldAddress.apply(world, address, launch)
		return world.host + " " + world.primaryPort + " " + world.secondaryPort
	}

	@Test
	fun aHostAndPortAreBothUsed() {
		assertEquals("world2.example 43595 43595", resolve("world2.example:43595"))
		assertEquals("127.0.0.1 43595 43595", resolve(" 127.0.0.1:43595 "))
	}

	@Test
	fun aMissingPartIsTheLaunchOne() {
		assertEquals("launch.example 50001 40001", resolve(""))
		assertEquals("launch.example 50001 40001", resolve(null))
		assertEquals("world2.example 50001 40001", resolve("world2.example"))
		assertEquals("launch.example 43595 43595", resolve(":43595"))
	}

	@Test
	fun aPortThatIsNotOneIsLeftOut() {
		for (port in listOf("", "x", "0", "-1", "65536", "99999999999")) {
			assertEquals("world2.example 50001 40001", resolve("world2.example:$port"), port)
		}
	}

	@Test
	fun anIpv6HostKeepsItsColons() {
		assertEquals("::1 50001 40001", resolve("::1"))
		assertEquals("::1 50001 40001", resolve("[::1]"))
		assertEquals("::1 43595 43595", resolve("[::1]:43595"))
	}

	@Test
	fun aPingGetsTheHostAlone() {
		assertEquals("world2.example", WorldAddress.host("world2.example:43595"))
		assertEquals("world2.example", WorldAddress.host("world2.example"))
		assertEquals("", WorldAddress.host(""))
	}
}
