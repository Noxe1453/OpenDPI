package com.opendpi.app.dns

/**
 * Lightweight RFC 1035 DNS packet parser for DoH caching and error responses.
 */
object DnsPacketParser {

    data class DnsQuestionKey(
        val qname: String,
        val qtype: Int,
        val qclass: Int
    )

    private const val HEADER_SIZE = 12
    private const val MIN_CACHE_TTL_SECONDS = 30L
    private const val MAX_CACHE_TTL_SECONDS = 3600L

    /**
     * Parses the first question section of a DNS wire-format query.
     * Returns null if malformed or has != 1 question.
     */
    fun parseQuestionKey(packet: ByteArray, length: Int = packet.size): DnsQuestionKey? {
        if (length < HEADER_SIZE + 5 || length > packet.size) return null
        val qdCount = readU16(packet, 4)
        if (qdCount != 1) return null

        val nameBuilder = StringBuilder()
        var offset = HEADER_SIZE
        var labels = 0
        while (offset < length) {
            val labelLen = packet[offset].toInt() and 0xFF
            if (labelLen == 0) {
                offset++
                break
            }
            // Reject compression pointers in query section
            if ((labelLen and 0xC0) != 0) return null
            if (offset + 1 + labelLen >= length) return null
            if (labels > 0) nameBuilder.append('.')
            for (i in 0 until labelLen) {
                val ch = (packet[offset + 1 + i].toInt() and 0xFF).toChar()
                nameBuilder.append(ch.lowercaseChar())
            }
            offset += 1 + labelLen
            labels++
            if (labels > 127) return null
        }

        if (offset + 4 > length) return null
        val qtype = readU16(packet, offset)
        val qclass = readU16(packet, offset + 2)
        return DnsQuestionKey(nameBuilder.toString(), qtype, qclass)
    }

    /**
     * Extracts the minimum TTL across answer records in a DNS wire-format response.
     * Clamps to [MIN_CACHE_TTL_SECONDS, MAX_CACHE_TTL_SECONDS].
     */
    fun extractMinTtlSeconds(response: ByteArray, length: Int = response.size): Long {
        if (length < HEADER_SIZE || length > response.size) return MIN_CACHE_TTL_SECONDS
        val flags = readU16(response, 2)
        val rcode = flags and 0x000F
        if (rcode != 0) return 0L // Don't cache NXDOMAIN / SERVFAIL

        val qdCount = readU16(response, 4)
        val anCount = readU16(response, 6)
        if (anCount == 0) return 0L

        var offset = HEADER_SIZE
        // Skip questions
        for (i in 0 until qdCount) {
            offset = skipDomainName(response, offset, length)
            if (offset < 0 || offset + 4 > length) return MIN_CACHE_TTL_SECONDS
            offset += 4
        }

        var minTtl = Long.MAX_VALUE
        for (i in 0 until anCount) {
            offset = skipDomainName(response, offset, length)
            if (offset < 0 || offset + 10 > length) break
            // type (2), class (2), ttl (4), rdlength (2)
            val ttl = readU32(response, offset + 4)
            val rdLength = readU16(response, offset + 8)
            if (ttl < minTtl) minTtl = ttl
            offset += 10 + rdLength
            if (offset > length) break
        }

        if (minTtl == Long.MAX_VALUE) return MIN_CACHE_TTL_SECONDS
        return minTtl.coerceIn(MIN_CACHE_TTL_SECONDS, MAX_CACHE_TTL_SECONDS)
    }

    /**
     * Copies a cached DNS response and replaces the 2-byte Transaction ID with the new query's ID.
     */
    fun rewriteTransactionId(cachedResponse: ByteArray, queryPacket: ByteArray): ByteArray {
        val copy = cachedResponse.copyOf()
        if (copy.size >= 2 && queryPacket.size >= 2) {
            copy[0] = queryPacket[0]
            copy[1] = queryPacket[1]
        }
        return copy
    }

    /**
     * Builds a minimal SERVFAIL response preserving transaction ID and question section.
     */
    fun buildServFailResponse(query: ByteArray, length: Int = query.size): ByteArray =
        buildErrorResponse(query, length, rcode = 2)

    /**
     * Builds a minimal NXDOMAIN response (used by the zero-latency DNS AdBlocker).
     */
    fun buildNxDomainResponse(query: ByteArray, length: Int = query.size): ByteArray =
        buildErrorResponse(query, length, rcode = 3)

    private fun buildErrorResponse(query: ByteArray, length: Int, rcode: Int): ByteArray {
        if (length < HEADER_SIZE) return ByteArray(0)
        val resp = query.copyOf(length)
        // QR = 1, RD = preserve, RA = 1, RCODE = rcode
        val origFlags = readU16(query, 2)
        val rdBit = origFlags and 0x0100
        val newFlags = 0x8080 or rdBit or (rcode and 0x000F)
        resp[2] = ((newFlags ushr 8) and 0xFF).toByte()
        resp[3] = (newFlags and 0xFF).toByte()
        // Zero ANCOUNT, NSCOUNT, ARCOUNT
        for (i in 6 until HEADER_SIZE) {
            resp[i] = 0
        }
        return resp
    }

    private fun skipDomainName(buf: ByteArray, startOffset: Int, length: Int): Int {
        var offset = startOffset
        var jumps = 0
        while (offset < length) {
            val len = buf[offset].toInt() and 0xFF
            if (len == 0) return offset + 1
            if ((len and 0xC0) == 0xC0) {
                return if (offset + 2 <= length) offset + 2 else -1
            }
            offset += 1 + len
            jumps++
            if (jumps > 128) return -1
        }
        return -1
    }

    private fun readU16(buf: ByteArray, offset: Int): Int =
        ((buf[offset].toInt() and 0xFF) shl 8) or (buf[offset + 1].toInt() and 0xFF)

    private fun readU32(buf: ByteArray, offset: Int): Long =
        ((buf[offset].toLong() and 0xFF) shl 24) or
            ((buf[offset + 1].toLong() and 0xFF) shl 16) or
            ((buf[offset + 2].toLong() and 0xFF) shl 8) or
            (buf[offset + 3].toLong() and 0xFF)
}
