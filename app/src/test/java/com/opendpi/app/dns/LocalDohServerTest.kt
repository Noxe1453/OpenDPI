package com.opendpi.app.dns

import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import okio.Buffer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.ByteArrayOutputStream
import java.io.DataInputStream
import java.io.DataOutputStream
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.InetAddress
import java.net.Socket

class LocalDohServerTest {

    private lateinit var mockWebServer: MockWebServer
    private lateinit var dohServer: LocalDohServer
    private var port: Int = -1

    @Before
    fun setUp() {
        mockWebServer = MockWebServer()
        mockWebServer.start()
        val url = mockWebServer.url("/dns-query").toString()
        dohServer = LocalDohServer(dohUrl = url, fallbackDohUrl = url, prewarmOnStart = false)
        port = dohServer.start(preferredPort = 0)
    }

    @After
    fun tearDown() {
        dohServer.stop()
        mockWebServer.shutdown()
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

    private fun buildValidResponse(txId: Int, domain: String): ByteArray {
        val baos = ByteArrayOutputStream()
        val dos = DataOutputStream(baos)
        dos.writeShort(txId)
        dos.writeShort(0x8180)
        dos.writeShort(1)
        dos.writeShort(1)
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
        dos.writeShort(0xC00C)
        dos.writeShort(1)
        dos.writeShort(1)
        dos.writeInt(180)
        dos.writeShort(4)
        dos.write(byteArrayOf(128.toByte(), 116.toByte(), 114.toByte(), 3.toByte()))
        return baos.toByteArray()
    }

    @Test
    fun udpResolutionCachesResponseAndRewritesTxId() {
        val upstreamResp = buildValidResponse(0x1111, "roblox.com")
        mockWebServer.enqueue(
            MockResponse()
                .setResponseCode(200)
                .setHeader("Content-Type", "application/dns-message")
                .setBody(Buffer().write(upstreamResp))
        )

        val loopback = InetAddress.getByName("127.0.0.1")
        DatagramSocket().use { sock ->
            sock.soTimeout = 3000

            // 1st query -> hits MockWebServer
            val q1 = buildQuery(0x1111, "roblox.com")
            sock.send(DatagramPacket(q1, q1.size, loopback, port))
            val r1Buf = ByteArray(512)
            val r1Pkt = DatagramPacket(r1Buf, r1Buf.size)
            sock.receive(r1Pkt)
            assertEquals(upstreamResp.size, r1Pkt.length)
            assertEquals(0x11.toByte(), r1Buf[0])
            assertEquals(0x11.toByte(), r1Buf[1])

            // 2nd query with different TxID -> served from TTL cache without hitting upstream again
            val q2 = buildQuery(0x2233, "ROBLOX.COM")
            sock.send(DatagramPacket(q2, q2.size, loopback, port))
            val r2Buf = ByteArray(512)
            val r2Pkt = DatagramPacket(r2Buf, r2Buf.size)
            sock.receive(r2Pkt)
            assertEquals(upstreamResp.size, r2Pkt.length)
            assertEquals(0x22.toByte(), r2Buf[0])
            assertEquals(0x33.toByte(), r2Buf[1])
        }

        assertEquals(1, mockWebServer.requestCount)
    }

    @Test
    fun tcpResolutionWorksOverLoopback() {
        val upstreamResp = buildValidResponse(0x4455, "discord.com")
        mockWebServer.enqueue(
            MockResponse()
                .setResponseCode(200)
                .setHeader("Content-Type", "application/dns-message")
                .setBody(Buffer().write(upstreamResp))
        )

        Socket("127.0.0.1", port).use { sock ->
            sock.soTimeout = 3000
            val q = buildQuery(0x4455, "discord.com")
            val dos = DataOutputStream(sock.getOutputStream())
            val dis = DataInputStream(sock.getInputStream())
            dos.writeShort(q.size)
            dos.write(q)
            dos.flush()

            val respLen = dis.readUnsignedShort()
            val resp = ByteArray(respLen)
            dis.readFully(resp)
            assertEquals(upstreamResp.size, respLen)
            assertEquals(0x44.toByte(), resp[0])
            assertEquals(0x55.toByte(), resp[1])
        }
    }

    @Test
    fun upstreamFailureReturnsServFail() {
        mockWebServer.enqueue(MockResponse().setResponseCode(502))
        val query = buildQuery(0x7788, "fail.example")
        val reply = dohServer.resolveDnsWire(query)
        assertTrue(reply.size >= 12)
        assertEquals(0x77.toByte(), reply[0])
        assertEquals(0x88.toByte(), reply[1])
        val rcode = reply[3].toInt() and 0x0F
        assertEquals(2, rcode) // SERVFAIL
    }
}
