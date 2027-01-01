package net

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** Not part of the original client: what openWebPage opens. */
class WebPageTest {

	@Test
	fun onlyWebPagesOpen() {
		assertTrue(isWebPage("https://2011.rs/m=forum/"))
		assertTrue(isWebPage("HTTP://2011.rs"))
		assertFalse(isWebPage(""))
		assertFalse(isWebPage("2011.rs"))
		assertFalse(isWebPage("file:///etc/passwd"))
		assertFalse(isWebPage("javascript:alert(1)"))
		assertFalse(isWebPage("--version"))
		assertFalse(isWebPage(" https://2011.rs"))
	}
}
