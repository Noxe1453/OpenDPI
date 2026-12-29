package com.opendpi.app.dns

import okhttp3.mockwebserver.MockWebServer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayOutputStream
import java.io.DataOutputStream

class DnsAdBlockerTest {

    @Test
    fun blocksDefaultAdDomainsAndSubdomains() {
        val blocker = DnsAdBlocker()
        assertTrue(blocker.isBlocked("doubleclick.net"))
        assertTrue(blocker.isBlocked("ad.doubleclick.net"))
        assertTrue(blocker.isBlocked("sub.pagead2.googlesyndication.com."))
        assertFalse(blocker.isBlocked("discord.com"))
        assertFalse(blocker.isBlocked("www.roblox.com"))
        assertEquals(3L, blocker.blockedCount)
    }

    @Test
    fun allowlistOverridesBlocklistAndSupportsCustomBlocked() {
        val blocker = DnsAdBlocker(
            customBlockedDomains = setOf("tracker.example.org"),
            customAllowedDomains = setOf("doubleclick.net")
        )
        assertFalse(blocker.isBlocked("ads.doubleclick.net"))
        assertTrue(blocker.isBlocked("sub.tracker.example.org"))
        assertEquals(1L, blocker.blockedCount)
    }

    @Test
    fun localDohServerReturnsInstantNxDomainWithoutHittingUpstream() {
        val mockServer = MockWebServer()
        mockServer.start()
        val url = mockServer.url("/dns-query").toString()
        var reportedCount = 0L
        val doh = LocalDohServer(
            dohUrl = url,
            fallbackDohUrl = url,
            adBlocker = DnsAdBlocker(),
            onAdBlocked = { reportedCount = it },
            prewarmOnStart = false
        )
        try {
            val query = buildQuery(0x3344, "ad.doubleclick.net")
            val resp = doh.resolveDnsWire(query)
            assertTrue(resp.size >= 12)
            assertEquals(0x33.toByte(), resp[0])
            assertEquals(0x44.toByte(), resp[1])
            val rcode = resp[3].toInt() and 0x0F
            assertEquals(3, rcode) // NXDOMAIN
            assertEquals(0, mockServer.requestCount)
            assertEquals(1L, reportedCount)
        } finally {
            doh.stop()
            mockServer.shutdown()
        }
    }

    private fun buildQuery(txId: Int, domain: String): ByteArray {
        val baos = ByteArrayOutputStream()
        val dos = DataOutputStream(baos)
        dos.writeShort(txId)
        dos.writeShort(0x0100)
        dos.writeShort(1)
        dos.writeShort(0)
        dos.writeShort(0)
        dos.writeShort(0)
        for (label in domain.split('.')) {
            val b = label.toByteArray(Charsets.US_ASCII)
            dos.writeByte(b.size)
            dos.write(b)
        }
        dos.writeByte(0)
        dos.writeShort(1)
        dos.writeShort(1)
        return baos.toByteArray()
    }
}
