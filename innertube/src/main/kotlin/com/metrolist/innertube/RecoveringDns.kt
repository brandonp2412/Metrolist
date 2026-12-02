package com.metrolist.innertube

import okhttp3.Dns
import java.net.InetAddress
import java.net.UnknownHostException

/** Retries transient resolver failures without changing the device's DNS or VPN route. */
internal class RecoveringDns(
    private val delegate: Dns = Dns.SYSTEM,
    private val pause: (Long) -> Unit = Thread::sleep,
) : Dns {
    override fun lookup(hostname: String): List<InetAddress> {
        try {
            return delegate.lookup(hostname)
        } catch (first: UnknownHostException) {
            // Android may negatively cache a failed lookup for two seconds.
            try {
                pause(2_100L)
            } catch (_: InterruptedException) {
                Thread.currentThread().interrupt()
                throw first
            }
            return delegate.lookup(hostname)
        }
    }
}
