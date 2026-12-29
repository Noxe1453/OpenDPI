package com.opendpi.app.vpn

import com.opendpi.app.model.DnsProviders
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayOutputStream
import java.io.DataOutputStream

class DiagnosticsTesterTest {

    @Test
    fun buildAndParseARecordsRoundTrip() {
        val query = DiagnosticsTester.buildDnsAQuery("discord.com")
        assertTrue(query.size > 12)

        // Build synthetic DNS A response for discord.com -> 162.159.135.232
        val baos = ByteArrayOutputStream()
        val dos = DataOutputStream(baos)
        dos.write(query)
        val bytes = baos.toByteArray()
        bytes[2] = 0x81.toByte()
        bytes[3] = 0x80.toByte()
        bytes[6] = 0
        bytes[7] = 1 // ANCOUNT = 1

        val full = ByteArrayOutputStream()
        val fullDos = DataOutputStream(full)
        fullDos.write(bytes)
        fullDos.writeShort(0xC00C)
        fullDos.writeShort(1) // A
        fullDos.writeShort(1) // IN
        fullDos.writeInt(300)
        fullDos.writeShort(4)
        fullDos.write(byteArrayOf(162.toByte(), 159.toByte(), 135.toByte(), 232.toByte()))

        val resp = full.toByteArray()
        val ips = DiagnosticsTester.parseARecords(resp, resp.size)
        assertEquals(1, ips.size)
        assertEquals("162.159.135.232", ips[0].hostAddress)
    }

    @Test
    fun customDohUrlResolutionValidatesHttps() {
        assertEquals(
            "https://dns.nextdns.io/test",
            DnsProviders.resolveEffectiveUrl(DnsProviders.ID_CUSTOM, "  https://dns.nextdns.io/test  ")
        )
        assertEquals(
            "https://1.1.1.1/dns-query",
            DnsProviders.resolveEffectiveUrl(DnsProviders.ID_CUSTOM, "http://insecure.example")
        )
        assertEquals(
            "https://8.8.8.8/dns-query",
            DnsProviders.resolveEffectiveUrl(DnsProviders.ID_GOOGLE, "https://ignored.example")
        )
    }
}
