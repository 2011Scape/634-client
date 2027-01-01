package net

import java.awt.Desktop
import java.io.IOException
import java.net.URI
import java.net.URISyntaxException

/* On a thread of its own, as a browser can take seconds to start. */
actual fun openWebPage(url: String?) {
	if (url == null || !isWebPage(url)) {
		return
	}
	val page: URI = try {
		URI(url)
	} catch (ex: URISyntaxException) {
		System.err.println("Not opening a page: " + ex.message)
		return
	}
	val thread: Thread = Thread({ browse(page) }, "open-page")
	thread.isDaemon = true
	thread.start()
}

private fun browse(page: URI) {
	try {
		Desktop.getDesktop().browse(page)
		return
	} catch (_: UnsupportedOperationException) {
		// Java only knows GNOME's way to open a page on Linux
	} catch (_: IOException) {
	}
	try {
		ProcessBuilder("xdg-open", page.toString()).inheritIO().start()
	} catch (ex: IOException) {
		System.err.println("Could not open " + page + ": " + ex.message)
	}
}
