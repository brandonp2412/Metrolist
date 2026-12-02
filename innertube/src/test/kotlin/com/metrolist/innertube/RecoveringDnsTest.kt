package com.metrolist.innertube

import okhttp3.Dns
import org.junit.Assert.*
import org.junit.Test
import java.net.InetAddress
import java.net.UnknownHostException

class RecoveringDnsTest {
    private val address = InetAddress.getByAddress(byteArrayOf(127, 0, 0, 1))

    @Test fun successfulLookupDoesNotWaitOrRetry() {
        var calls = 0
        val dns = RecoveringDns(Dns { calls++; listOf(address) }) { fail("Unexpected delay") }
        assertEquals(listOf(address), dns.lookup("music.youtube.com"))
        assertEquals(1, calls)
    }

    @Test fun transientUnknownHostRecoversUsingSameResolver() {
        var calls = 0
        val delays = mutableListOf<Long>()
        val dns = RecoveringDns(Dns { host ->
            assertEquals("music.youtube.com", host)
            if (++calls == 1) throw UnknownHostException(host)
            listOf(address)
        }, delays::add)
        assertEquals(listOf(address), dns.lookup("music.youtube.com"))
        assertEquals(2, calls)
        assertEquals(listOf(2100L), delays)
    }

    @Test fun persistentFailureStopsAfterOneRetry() {
        var calls = 0
        val dns = RecoveringDns(Dns { calls++; throw UnknownHostException(it) }) { }
        assertThrows(UnknownHostException::class.java) { dns.lookup("music.youtube.com") }
        assertEquals(2, calls)
    }

    @Test fun interruptedWaitDoesNotRetry() {
        var calls = 0
        val dns = RecoveringDns(Dns { calls++; throw UnknownHostException(it) }) {
            throw InterruptedException()
        }
        try {
            assertThrows(UnknownHostException::class.java) { dns.lookup("music.youtube.com") }
            assertTrue(Thread.currentThread().isInterrupted)
            assertEquals(1, calls)
        } finally {
            Thread.interrupted()
        }
    }
}
