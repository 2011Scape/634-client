package com.jagex.game.runetek5

import org.openrs2.deob.annotation.OriginalArg
import org.openrs2.deob.annotation.OriginalMember
import com.jagex.game.runetek5.network.world.WorldDescriptor
import com.jagex.game.runetek5.network.world.WorldList
import com.jagex.game.runetek5.network.WorldConnection
import com.jagex.game.runetek5.cache.node.PingRequest
import kotlin.jvm.JvmField
import kotlin.jvm.JvmStatic

object WorldListSorter {

	@OriginalMember(owner = "client!wo", name = "a", descriptor = "(ZIIIZ)V")
	@JvmStatic
	fun sortWorldList(@OriginalArg(0) secondaryAscending: Boolean, @OriginalArg(2) secondarySortMode: Int, @OriginalArg(3) sortMode: Int, @OriginalArg(4) ascending: Boolean) {
		WorldList.quicksort(secondarySortMode, 0, WorldConnection.WORLD_DESCRIPTORS_BYID.size - 1, secondaryAscending, sortMode, ascending)
		// The original also dropped the ping under way. The list is sorted every cycle while it waits for the
		// server, and each new ping is a connection, so here it carries on for the world it is for.
		WorldListSorter.pingWorldIndex = 0
	}
	@OriginalMember(owner = "client!pt", name = "b", descriptor = "Lclient!mj;")
	@JvmField
	var aClass2_Sub36_2: PingRequest? = null

	/** The world [aClass2_Sub36_2] is for. Not part of the original client. */
	@JvmField
	var pingedWorld: WorldDescriptor? = null

	@OriginalMember(owner = "client!rs", name = "a", descriptor = "I")
	@JvmField
	var pingWorldIndex: Int = 0
}
