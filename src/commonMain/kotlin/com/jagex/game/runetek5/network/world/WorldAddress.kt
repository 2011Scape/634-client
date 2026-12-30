package com.jagex.game.runetek5.network.world

import com.jagex.game.runetek5.WorldConnectionInfo
import kotlin.jvm.JvmStatic

/**
 * The address a lobby gives for a world: `host:port`, `host`, or nothing. A part it leaves out is the
 * one the client was launched with, so several worlds can share a host on different ports. An IPv6
 * host with a port is written `[::1]:43594`.
 *
 * Not part of the original client, which works the ports out from the world id.
 */
object WorldAddress {

	/** The host in [address], without its port or IPv6 brackets; empty when it has none. */
	@JvmStatic
	fun host(address: String?): String {
		val text: String = address?.trim() ?: ""
		val end: Int = portSeparator(text)
		return (if (end < 0) text else text.substring(0, end)).removePrefix("[").removeSuffix("]")
	}

	/** The port in [address], or 0 when it has none that is valid. */
	@JvmStatic
	fun port(address: String?): Int {
		val text: String = address?.trim() ?: ""
		val end: Int = portSeparator(text)
		val port: Int = if (end < 0) 0 else text.substring(end + 1).toIntOrNull() ?: 0
		return if (port in 1..65535) port else 0
	}

	/** Points [connection] at [address], with what it leaves out taken from [launch]. */
	@JvmStatic
	fun apply(connection: WorldConnectionInfo, address: String?, launch: WorldConnectionInfo) {
		val port: Int = port(address)
		connection.host = host(address).ifEmpty { launch.host }
		connection.primaryPort = if (port > 0) port else launch.primaryPort
		connection.secondaryPort = if (port > 0) port else launch.secondaryPort
	}

	/** Where the port's colon is, or -1; the colons of a bare IPv6 address are not one. */
	private fun portSeparator(text: String): Int {
		val colon: Int = text.lastIndexOf(':')
		return if (colon == text.indexOf(':') || colon > 0 && text[colon - 1] == ']') colon else -1
	}
}
