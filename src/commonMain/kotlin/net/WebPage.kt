package net

/*
 * Not part of the original client: opens [url] in the player's browser, or does nothing when it is
 * not a web page. The original used the page its applet was on, and "cmd /c start" on Windows.
 */
expect fun openWebPage(url: String?)

/** Whether [url] is a web page: some addresses come from the server, and others can start programs. */
internal fun isWebPage(url: String): Boolean =
	url.startsWith("http://", ignoreCase = true) || url.startsWith("https://", ignoreCase = true)
