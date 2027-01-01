package com.jagex.game.runetek5.client

import kotlin.test.Test
import kotlin.test.assertEquals

/** Not part of the original client: where the login screen's links lead (ServerEnvironment.getUrl). */
class ServerEnvironmentTest {

	@Test
	fun theSiteTakesThePlaceOfTheOriginalOne() {
		val game: Game? = Game.CURRENT_GAME
		try {
			Game.CURRENT_GAME = Game.RUNESCAPE
			assertEquals("http://www.runescape.com/l=" + ClientState.language + "/a=" + GameShell.AFFILIATE + "/", ServerEnvironment.getUrl(null))
			assertEquals("https://2011.rs/", ServerEnvironment.getUrl("https://2011.rs"))
			assertEquals("https://2011.rs/", ServerEnvironment.getUrl("https://2011.rs/"))
		} finally {
			Game.CURRENT_GAME = game
		}
	}
}
