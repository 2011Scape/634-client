package net

/** What the lobby shows as "N/A": the world did not answer. */
const val NO_PING: Int = 1000

/*
 * Not part of the original client: gives [onPing] the milliseconds a world takes to answer, or
 * NO_PING. The original sent an ICMP echo through the jagmisc library, which only 32-bit Windows has,
 * and which cannot tell apart worlds that share a host. The JVM waits for the answer before it
 * returns; a browser answers from a later turn.
 */
expect fun pingWorld(host: String, port: Int, onPing: (Int) -> Unit)
