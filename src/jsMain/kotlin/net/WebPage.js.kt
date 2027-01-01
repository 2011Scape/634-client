package net

import kotlinx.browser.window

actual fun openWebPage(url: String?) {
	if (url != null && isWebPage(url)) {
		window.open(url, "_blank", "noopener")
	}
}
