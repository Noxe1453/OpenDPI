package com.opendpi.app.dns

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import java.io.ByteArrayOutputStream
import java.io.DataOutputStream

class DnsPacketParserTest {

    private fun buildQuery(txId: Int, domain: String, qtype: Int = 1): ByteArray {
        val baos = ByteArrayOutputStream()
        val dos = DataOutputStream(baos)
        dos.writeShort(txId)
        dos.writeShort(0x0100) // Standard query, RD=1
        dos.writeShort(1)      // QDCOUNT
        dos.writeShort(0)      // ANCOUNT
        dos.writeShort(0)      // NSCOUNT
        dos.writeShort(0)      // ARCOUNT
        for (label in domain.split('.')) {
            val bytes = label.toByteArray(Charsets.US_ASCII)
            dos.writeByte(bytes.size)
            dos.write(bytes)
        }
        dos.writeByte(0)
        dos.writeShort(qtype)
        dos.writeShort(1) // IN
        return baos.toByteArray()
    }

    private fun buildAResponse(txId: Int, domain: String, ttlSeconds: Long, rcode: Int = 0): ByteArray {
        val baos = ByteArrayOutputStream()
        val dos = DataOutputStream(baos)
        dos.writeShort(txId)
        dos.writeShort(0x8180 or (rcode and 0xF))
        dos.writeShort(1) // QDCOUNT
        dos.writeShort(if (rcode == 0) 1 else 0) // ANCOUNT
        dos.writeShort(0)
        dos.writeShort(0)
        for (label in domain.split('.')) {
            val bytes = label.toByteArray(Charsets.US_ASCII)
            dos.writeByte(bytes.size)
            dos.write(bytes)
        }
        dos.writeByte(0)
        dos.writeShort(1) // A
        dos.writeShort(1) // IN
        if (rcode == 0) {
            dos.writeShort(0xC00C) // Compression pointer to offset 12
            dos.writeShort(1)      // TYPE A
            dos.writeShort(1)      // CLASS IN
            dos.writeInt(ttlSeconds.toInt())
            dos.writeShort(4)      // RDLENGTH
            dos.write(byteArrayOf(162.toByte(), 159.toByte(), 135.toByte(), 232.toByte()))
        }
        return baos.toByteArray()
    }

    @Test
    fun parseQuestionKeyNormalizesCase() {
        val query = buildQuery(0x1A2B, "Discord.COM", qtype = 1)
        val key = DnsPacketParser.parseQuestionKey(query)
        assertNotNull(key)
        assertEquals("discord.com", key!!.qname)
        assertEquals(1, key.qtype)
        assertEquals(1, key.qclass)
    }

    @Test
    fun parseQuestionKeyRejectsTruncatedPacket() {
        assertNull(DnsPacketParser.parseQuestionKey(byteArrayOf(0, 1, 2, 3)))
    }

    @Test
    fun extractMinTtlClampsAndRespectsRcode() {
        val normal = buildAResponse(0x1111, "roblox.com", ttlSeconds = 300)
        assertEquals(300L, DnsPacketParser.extractMinTtlSeconds(normal))

        val tiny = buildAResponse(0x1111, "roblox.com", ttlSeconds = 5)
        assertEquals(30L, DnsPacketParser.extractMinTtlSeconds(tiny))

        val nxdomain = buildAResponse(0x1111, "missing.invalid", ttlSeconds = 300, rcode = 3)
        assertEquals(0L, DnsPacketParser.extractMinTtlSeconds(nxdomain))
    }

    @Test
    fun rewriteTransactionIdUpdatesHeaderOnly() {
        val cached = buildAResponse(0xAAAA, "discord.com", 120)
        val newQuery = buildQuery(0x55FF, "discord.com")
        val rewritten = DnsPacketParser.rewriteTransactionId(cached, newQuery)
        assertEquals(0x55.toByte(), rewritten[0])
        assertEquals(0xFF.toByte(), rewritten[1])
        assertEquals(cached.size, rewritten.size)
    }

    @Test
    fun buildServFailPreservesIdAndSetsRcode2() {
        val query = buildQuery(0xBEEF, "discord.com")
        val servFail = DnsPacketParser.buildServFailResponse(query)
        assertEquals(0xBE.toByte(), servFail[0])
        assertEquals(0xEF.toByte(), servFail[1])
        val flags = ((servFail[2].toInt() and 0xFF) shl 8) or (servFail[3].toInt() and 0xFF)
        assertEquals(2, flags and 0x000F) // RCODE = SERVFAIL
        assertEquals(0x8000, flags and 0x8000) // QR = 1
    }
}
