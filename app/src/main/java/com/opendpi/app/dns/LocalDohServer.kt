package com.opendpi.app.dns

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import okhttp3.ConnectionPool
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.DataInputStream
import java.io.DataOutputStream
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.InetAddress
import java.net.ServerSocket
import java.net.Socket
import java.net.SocketException
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Local UDP + TCP DNS server bound to 127.0.0.1 that resolves DNS queries over
 * encrypted DNS-over-HTTPS (RFC 8484) with an in-memory TTL cache.
 */
class LocalDohServer(
    private val dohUrl: String,
    private val fallbackDohUrl: String = "https://8.8.8.8/dns-query",
    private val adBlocker: DnsAdBlocker? = null,
    private val onAdBlocked: (Long) -> Unit = {},
    private val onLog: (String) -> Unit = {},
    private val prewarmOnStart: Boolean = true,
    httpClient: OkHttpClient? = null
) {
    private data class CacheEntry(
        val response: ByteArray,
        val expiresAtMs: Long
    )

    private val mediaTypeDns = "application/dns-message".toMediaType()
    private val cache = ConcurrentHashMap<DnsPacketParser.DnsQuestionKey, CacheEntry>()
    private val running = AtomicBoolean(false)

    private val client: OkHttpClient = httpClient ?: OkHttpClient.Builder()
        .protocols(listOf(Protocol.HTTP_2, Protocol.HTTP_1_1))
        .connectionPool(ConnectionPool(8, 5, TimeUnit.MINUTES))
        .pingInterval(25, TimeUnit.SECONDS)
        .connectTimeout(3, TimeUnit.SECONDS)
        .readTimeout(3, TimeUnit.SECONDS)
        .writeTimeout(3, TimeUnit.SECONDS)
        .retryOnConnectionFailure(true)
        .build()

    private var scope: CoroutineScope? = null
    private var udpSocket: DatagramSocket? = null
    private var tcpSocket: ServerSocket? = null
    private var udpJob: Job? = null
    private var tcpJob: Job? = null

    var boundPort: Int = -1
        private set

    fun start(preferredPort: Int = 0): Int {
        if (!running.compareAndSet(false, true)) return boundPort

        val loopback = InetAddress.getByName("127.0.0.1")
        val uSock = DatagramSocket(preferredPort, loopback)
        val actualPort = uSock.localPort
        val tSock = runCatching { ServerSocket(actualPort, 32, loopback) }.getOrNull()

        udpSocket = uSock
        tcpSocket = tSock
        boundPort = actualPort

        val serverScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        scope = serverScope

        udpJob = serverScope.launch { runUdpLoop(uSock) }
        if (tSock != null) {
            tcpJob = serverScope.launch { runTcpLoop(tSock) }
        }
        // Pre-warm TLS + HTTP/2 connection so the first user DNS query has minimal latency
        if (prewarmOnStart) {
            serverScope.launch { prewarmUpstream() }
        }

        onLog("Şifreli DNS (DoH) yerel sunucusu başlatıldı: 127.0.0.1:$actualPort -> $dohUrl")
        return actualPort
    }

    private fun prewarmUpstream() {
        runCatching {
            val req = Request.Builder()
                .url(dohUrl)
                .head()
                .build()
            client.newCall(req).execute().close()
        }
    }

    /**
     * Evicts stale pooled TCP/HTTP2 connections and immediately warms a fresh socket
     * after switching between Wi-Fi and cellular networks.
     */
    fun refreshConnections() {
        if (!running.get()) return
        scope?.launch {
            runCatching { client.connectionPool.evictAll() }
            prewarmUpstream()
        }
    }

    fun stop() {
        if (!running.compareAndSet(true, false)) return
        runCatching { udpSocket?.close() }
        runCatching { tcpSocket?.close() }
        udpSocket = null
        tcpSocket = null
        scope?.cancel()
        scope = null
        cache.clear()
        boundPort = -1
        onLog("Yerel DoH sunucusu durduruldu.")
    }

    fun resolveDnsWire(query: ByteArray, length: Int = query.size): ByteArray {
        val exactQuery = if (length == query.size) query else query.copyOf(length)
        val key = DnsPacketParser.parseQuestionKey(exactQuery)
        val now = System.currentTimeMillis()

        if (key != null) {
            if (adBlocker != null && adBlocker.isBlocked(key.qname)) {
                onAdBlocked(adBlocker.blockedCount)
                return DnsPacketParser.buildNxDomainResponse(exactQuery)
            }
            val cached = cache[key]
            if (cached != null && cached.expiresAtMs > now) {
                return DnsPacketParser.rewriteTransactionId(cached.response, exactQuery)
            } else if (cached != null) {
                cache.remove(key)
            }
        }

        val response = queryUpstreamDoh(dohUrl, exactQuery)
            ?: if (fallbackDohUrl != dohUrl) queryUpstreamDoh(fallbackDohUrl, exactQuery) else null

        if (response != null && response.size >= 12) {
            if (key != null) {
                val ttlSec = DnsPacketParser.extractMinTtlSeconds(response)
                if (ttlSec > 0L) {
                    if (cache.size > MAX_CACHE_ENTRIES) {
                        evictExpired(now)
                    }
                    cache[key] = CacheEntry(response, now + ttlSec * 1000L)
                }
            }
            return DnsPacketParser.rewriteTransactionId(response, exactQuery)
        }

        return DnsPacketParser.buildServFailResponse(exactQuery)
    }

    private fun queryUpstreamDoh(url: String, query: ByteArray): ByteArray? {
        return try {
            val request = Request.Builder()
                .url(url)
                .header("Accept", "application/dns-message")
                .post(query.toRequestBody(mediaTypeDns))
                .build()

            client.newCall(request).execute().use { resp ->
                if (!resp.isSuccessful) return null
                resp.body?.bytes()
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun runUdpLoop(socket: DatagramSocket) {
        val buffer = ByteArray(4096)
        while (running.get() && !socket.isClosed) {
            try {
                val packet = DatagramPacket(buffer, buffer.size)
                socket.receive(packet)
                val queryBytes = packet.data.copyOf(packet.length)
                val clientAddr = packet.address
                val clientPort = packet.port

                scope?.launch {
                    val replyBytes = resolveDnsWire(queryBytes)
                    if (replyBytes.isNotEmpty() && !socket.isClosed) {
                        runCatching {
                            val replyPacket = DatagramPacket(
                                replyBytes,
                                replyBytes.size,
                                clientAddr,
                                clientPort
                            )
                            socket.send(replyPacket)
                        }
                    }
                }
            } catch (_: SocketException) {
                break
            } catch (_: Exception) {
                // Keep loop alive on transient errors
            }
        }
    }

    private fun runTcpLoop(serverSocket: ServerSocket) {
        while (running.get() && !serverSocket.isClosed) {
            try {
                val clientSock = serverSocket.accept()
                scope?.launch { handleTcpClient(clientSock) }
            } catch (_: SocketException) {
                break
            } catch (_: Exception) {
                // Keep loop alive
            }
        }
    }

    private fun handleTcpClient(socket: Socket) {
        socket.use { sock ->
            runCatching {
                sock.soTimeout = 5000
                val input = DataInputStream(sock.getInputStream())
                val output = DataOutputStream(sock.getOutputStream())
                val queryLen = input.readUnsignedShort()
                if (queryLen in 12..4096) {
                    val query = ByteArray(queryLen)
                    input.readFully(query)
                    val reply = resolveDnsWire(query)
                    if (reply.isNotEmpty()) {
                        output.writeShort(reply.size)
                        output.write(reply)
                        output.flush()
                    }
                }
            }
        }
    }

    private fun evictExpired(now: Long) {
        val iterator = cache.entries.iterator()
        while (iterator.hasNext()) {
            if (iterator.next().value.expiresAtMs <= now) {
                iterator.remove()
            }
        }
        if (cache.size > MAX_CACHE_ENTRIES) {
            cache.clear()
        }
    }

    companion object {
        private const val MAX_CACHE_ENTRIES = 2048
    }
}
