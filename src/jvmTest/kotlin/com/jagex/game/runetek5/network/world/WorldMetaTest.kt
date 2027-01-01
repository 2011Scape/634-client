package com.jagex.game.runetek5.network.world

import com.jagex.game.runetek5.OrthoMode
import com.jagex.game.runetek5.WorldListSorter
import com.jagex.game.runetek5.buffer.Packet
import com.jagex.game.runetek5.cache.node.PingRequest
import com.jagex.game.runetek5.client.menu.MiniMenu
import com.jagex.game.runetek5.network.WorldConnection
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertSame
import net.NO_PING

/** Not part of the original client: the pings of worlds that stop and come back (decodeWorldPopulations). */
class WorldMetaTest {

	private val first: WorldDescriptor = WorldDescriptor()
	private val second: WorldDescriptor = WorldDescriptor()

	@AfterTest
	fun reset() {
		WorldConnection.WORLD_DESCRIPTORS_BYID = arrayOfNulls(0)
		WorldListSorter.pingedWorld = null
		MiniMenu.debugOps = false
		WorldMeta.WORLD_LIST_DESCRIPTORS = null
		OrthoMode.worldListSize = 0
		WorldListSorter.pingWorldIndex = 0
		WorldListSorter.aClass2_Sub36_2 = null
	}

	/** Lists the two worlds with these populations, 65535 for offline. */
	private fun populations(one: Int, two: Int) {
		WorldMeta.WORLD_LIST_DESCRIPTORS = arrayOf(first, second)
		OrthoMode.worldListSize = 2
		WorldMeta.decodeWorldPopulations(Packet(byteArrayOf(0, (one shr 8).toByte(), one.toByte(), 1, (two shr 8).toByte(), two.toByte())))
	}

	@Test
	fun anOfflineWorldHasNoPing() {
		populations(5, 65535)
		assertEquals(5, first.population)
		assertEquals(-1, first.ping)
		assertEquals(-1, second.population)
		assertEquals(NO_PING, second.ping)
	}

	@Test
	fun aWorldThatIsBackIsPingedAgain() {
		populations(5, 65535)
		first.ping = 20
		WorldListSorter.pingWorldIndex = 2
		populations(5, 0)
		assertEquals(20, first.ping)
		assertEquals(-1, second.ping)
		assertEquals(0, WorldListSorter.pingWorldIndex)
	}

	@Test
	fun sortingKeepsThePingUnderWayForItsWorld() {
		WorldConnection.WORLD_DESCRIPTORS_BYID = arrayOf(second, first)
		val request: PingRequest = PingRequest("127.0.0.1")
		WorldListSorter.aClass2_Sub36_2 = request
		WorldListSorter.pingedWorld = first
		WorldListSorter.sortWorldList(true, 0, 0, true)
		assertSame(request, WorldListSorter.aClass2_Sub36_2)
		second.ping = 40
		request.ping = 20
		MiniMenu.debugOps = true
		WorldConnection.pingWorlds()
		assertEquals(20, first.ping)
		assertEquals(40, second.ping)
		assertNull(WorldListSorter.aClass2_Sub36_2)
	}

	@Test
	fun aPingUnderWayIsDroppedWhenItsWorldStops() {
		populations(5, 5)
		val request: PingRequest = PingRequest("127.0.0.1")
		WorldListSorter.aClass2_Sub36_2 = request
		WorldListSorter.pingedWorld = first
		populations(6, 65535)
		assertSame(request, WorldListSorter.aClass2_Sub36_2)
		populations(65535, 5)
		assertNull(WorldListSorter.aClass2_Sub36_2)
	}
}
