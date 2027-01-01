package net

/* The time to connect, which is one trip to the world and back. */
actual fun pingWorld(host: String, port: Int, onPing: (Int) -> Unit) {
    val address: java.net.InetSocketAddress = java.net.InetSocketAddress(host, port)
    val start: Long = System.nanoTime()
    val ping: Int = try {
        java.net.Socket().use { it.connect(address, NO_PING) }
        ((System.nanoTime() - start) / 1000000L).toInt().coerceAtMost(NO_PING)
    } catch (_: Exception) {
        NO_PING
    }
    onPing(ping)
}
