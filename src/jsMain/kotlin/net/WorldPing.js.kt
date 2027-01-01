package net

import kotlinx.browser.window
import org.khronos.webgl.Uint8Array
import org.w3c.dom.WebSocket

/*
 * Opening a WebSocket takes several trips and only reaches the relay, so this times the world's
 * answer to the first byte of a login instead.
 */
actual fun pingWorld(host: String, port: Int, onPing: (Int) -> Unit) {
    val socket: WebSocket = WebSocket(relayUrl(host, port))
    var start: Double = 0.0
    var answered: Boolean = false
    fun answer(ping: Int) {
        if (!answered) {
            answered = true
            onPing(ping)
            socket.close()
        }
    }
    socket.onopen = {
        start = window.performance.now()
        socket.send(Uint8Array(arrayOf(LOGIN_CONNECTION)))
    }
    socket.onmessage = { answer((window.performance.now() - start).toInt().coerceAtMost(NO_PING)) }
    socket.onclose = { answer(NO_PING) }
    window.setTimeout({ answer(NO_PING) }, TIMEOUT_MS)
}

private const val LOGIN_CONNECTION: Byte = 14
private const val TIMEOUT_MS: Int = 5000
