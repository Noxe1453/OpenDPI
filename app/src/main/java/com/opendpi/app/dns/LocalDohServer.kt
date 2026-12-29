package com.opendpi.app.dns

import com.opendpi.app.model.DnsQueryOutcome
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import okhttp3.ConnectionPool
import okhttp3.Dispatcher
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
 * High-concurrency, ultra-low-latency local UDP + TCP DNS server (127.0.0.1) resolving via
 * RFC 8484 DNS-over-HTTPS with:
 * - High HTTP/2 concurrency (maxRequestsPerHost = 64 instead of OkHttp's default 5)
 * - Singleflight in-flight query deduplication (burst queries share 1 upstream request)
 * - Stale-While-Revalidate (SWR) TTL cache (<0.2 ms hits, zero mid-game ping spikes)
 * - Zero-latency local DNS AdBlocker (<0.1 ms NXDOMAIN)
 */
class LocalDohServer(
    private val dohUrl: String,
    private val fallbackDohUrl: String = if (dohUrl.contains("8.8.8.8")) "https://1.1.1.1/dns-query" else "https://8.8.8.8/dns-query",
    private val adBlocker: DnsAdBlocker? = null,
    private val onAdBlocked: (Long) -> Unit = {},
    private val onDnsQuery: (domain: String, outcome: DnsQueryOutcome, latencyMs: Long) -> Unit = { _, _, _ -> },
    private val onLog: (String) -> Unit = {},
    private val prewarmOnStart: Boolean = true,
    httpClient: OkHttpClient? = null
) {
    private data class CacheEntry(
        val response: ByteArray,
        val freshUntilMs: Long,
        val staleUntilMs: Long
    )

    private val mediaTypeDns = "application/dns-message".toMediaType()
    private val cache = ConcurrentHashMap<DnsPacketParser.DnsQuestionKey, CacheEntry>()
    private val inFlight = ConcurrentHashMap<DnsPacketParser.DnsQuestionKey, CompletableDeferred<ByteArray?>>()
    private val running = AtomicBoolean(false)

    private val client: OkHttpClient = httpClient ?: OkHttpClient.Builder()
        .dispatcher(
            Dispatcher().apply {
                maxRequests = 128
                maxRequestsPerHost = 64
            }
        )
        .protocols(listOf(Protocol.HTTP_2, Protocol.HTTP_1_1))
        .connectionPool(ConnectionPool(16, 5, TimeUnit.MINUTES))
        .pingInterval(20, TimeUnit.SECONDS)
        .connectTimeout(1800, TimeUnit.MILLISECONDS)
        .readTimeout(1800, TimeUnit.MILLISECONDS)
        .writeTimeout(1500, TimeUnit.MILLISECONDS)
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
        val uSock = DatagramSocket(preferredPort, loopback).apply {
            runCatching {
                receiveBufferSize = 262144
                sendBufferSize = 262144
            }
        }
        val actualPort = uSock.localPort
        val tSock = runCatching { ServerSocket(actualPort, 64, loopback) }.getOrNull()

        udpSocket = uSock
        tcpSocket = tSock
        boundPort = actualPort

        val serverScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        scope = serverScope

        udpJob = serverScope.launch { runUdpLoop(uSock) }
        if (tSock != null) {
            tcpJob = serverScope.launch { runTcpLoop(tSock) }
        }
        if (prewarmOnStart) {
            serverScope.launch { prewarmUpstream() }
        }

        onLog("Optimize DoH DNS başlatıldı: 127.0.0.1:$actualPort -> $dohUrl")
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
        // Pre-warm core gaming & social domains into RAM cache (<0.2 ms instant hits)
        val warmDomains = listOf(
            "www.roblox.com",
            "apis.roblox.com",
            "gamejoin.roblox.com",
            "auth.roblox.com",
            "discord.com",
            "gateway.discord.gg",
            "www.instagram.com"
        )
        for (host in warmDomains) {
            scope?.launch {
                runCatching {
                    val query = buildMinimalAQuery(host)
                    resolveDnsWireSuspend(query)
                }
            }
        }
    }

    private fun buildMinimalAQuery(host: String): ByteArray {
        val labels = host.split('.')
        var size = 12 + 1 + 4
        for (l in labels) size += 1 + l.length
        val buf = ByteArray(size)
        buf[0] = 0x12; buf[1] = 0x34
        buf[2] = 0x01; buf[3] = 0x00 // standard recursive query
        buf[5] = 0x01 // QDCOUNT = 1
        var off = 12
        for (l in labels) {
            buf[off++] = l.length.toByte()
            for (c in l) buf[off++] = c.code.toByte()
        }
        buf[off++] = 0
        buf[off++] = 0; buf[off++] = 1 // QTYPE = A
        buf[off++] = 0; buf[off] = 1   // QCLASS = IN
        return buf
    }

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
        inFlight.clear()
        boundPort = -1
        onLog("Yerel DoH sunucusu durduruldu.")
    }

    suspend fun resolveDnsWireSuspend(query: ByteArray, length: Int = query.size): ByteArray {
        val exactQuery = if (length == query.size) query else query.copyOf(length)
        val key = DnsPacketParser.parseQuestionKey(exactQuery)
        val now = System.currentTimeMillis()
        val startNs = System.nanoTime()

        if (key != null) {
            if (adBlocker != null && adBlocker.isBlocked(key.qname)) {
                onAdBlocked(adBlocker.blockedCount)
                onDnsQuery(key.qname, DnsQueryOutcome.BLOCKED, 0L)
                return DnsPacketParser.buildNxDomainResponse(exactQuery)
            }
            val cached = cache[key]
            if (cached != null) {
                if (cached.freshUntilMs > now) {
                    onDnsQuery(key.qname, DnsQueryOutcome.CACHED, 0L)
                    return DnsPacketParser.rewriteTransactionId(cached.response, exactQuery)
                }
                if (cached.staleUntilMs > now) {
                    // Stale-While-Revalidate: return instantly (<0.2 ms) and refresh in background
                    scope?.launch { fetchAndCacheSingleflight(key, exactQuery) }
                    onDnsQuery(key.qname, DnsQueryOutcome.CACHED, 0L)
                    return DnsPacketParser.rewriteTransactionId(cached.response, exactQuery)
                }
                cache.remove(key)
            }

            val response = fetchAndCacheSingleflight(key, exactQuery)
            val elapsedMs = ((System.nanoTime() - startNs) / 1_000_000L).coerceAtLeast(1L)
            if (response != null && response.size >= 12) {
                onDnsQuery(key.qname, DnsQueryOutcome.ALLOWED, elapsedMs)
                return DnsPacketParser.rewriteTransactionId(response, exactQuery)
            }
            onDnsQuery(key.qname, DnsQueryOutcome.FAILED, elapsedMs)
            return DnsPacketParser.buildServFailResponse(exactQuery)
        }

        val response = queryUpstreamHedgedSuspend(exactQuery)
        if (response != null && response.size >= 12) {
            return DnsPacketParser.rewriteTransactionId(response, exactQuery)
        }
        return DnsPacketParser.buildServFailResponse(exactQuery)
    }

    /**
     * Synchronous entry point (used by tests and in-process diagnostics).
     */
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
            if (cached != null && cached.freshUntilMs > now) {
                return DnsPacketParser.rewriteTransactionId(cached.response, exactQuery)
            } else if (cached != null && cached.staleUntilMs <= now) {
                cache.remove(key)
            }
        }

        val response = queryUpstreamWithFallback(exactQuery)
        if (response != null && response.size >= 12) {
            if (key != null) {
                storeInCache(key, response)
            }
            return DnsPacketParser.rewriteTransactionId(response, exactQuery)
        }
        return DnsPacketParser.buildServFailResponse(exactQuery)
    }

    private suspend fun fetchAndCacheSingleflight(
        key: DnsPacketParser.DnsQuestionKey,
        query: ByteArray
    ): ByteArray? {
        val existing = inFlight[key]
        if (existing != null) {
            return existing.await()
        }
        val deferred = CompletableDeferred<ByteArray?>()
        val prev = inFlight.putIfAbsent(key, deferred)
        if (prev != null) {
            return prev.await()
        }
        return try {
            val response = queryUpstreamHedgedSuspend(query)
            if (response != null && response.size >= 12) {
                storeInCache(key, response)
            }
            deferred.complete(response)
            response
        } catch (t: Throwable) {
            deferred.complete(null)
            null
        } finally {
            inFlight.remove(key, deferred)
        }
    }

    private fun storeInCache(key: DnsPacketParser.DnsQuestionKey, response: ByteArray) {
        val ttlSec = DnsPacketParser.extractMinTtlSeconds(response)
        if (ttlSec <= 0L) return
        val now = System.currentTimeMillis()
        if (cache.size > MAX_CACHE_ENTRIES) {
            evictExpired(now)
        }
        val freshUntil = now + ttlSec * 1000L
        val staleUntil = freshUntil + STALE_GRACE_MS
        cache[key] = CacheEntry(response, freshUntil, staleUntil)
    }

    /**
     * Hedged Dual-Race DoH: fires primary immediately; if it hasn't answered within 110 ms
     * (e.g. distant DNS POP or transient congestion), launches fallback in parallel and returns
     * whichever valid response finishes first.
     */
    private suspend fun queryUpstreamHedgedSuspend(query: ByteArray): ByteArray? {
        val currentScope = scope ?: return queryUpstreamWithFallback(query)
        if (fallbackDohUrl == dohUrl) {
            return queryUpstreamDoh(dohUrl, query)
        }
        val winner = CompletableDeferred<ByteArray?>()
        val primaryDone = AtomicBoolean(false)
        val fallbackDone = AtomicBoolean(false)

        val primaryJob = currentScope.launch {
            val res = queryUpstreamDoh(dohUrl, query)
            primaryDone.set(true)
            if (res != null && res.size >= 12) {
                winner.complete(res)
            } else if (fallbackDone.get()) {
                winner.complete(null)
            }
        }

        // Wait up to 110 ms for primary before hedging to fallback
        val fastResult = withTimeoutOrNull(HEDGE_DELAY_MS) { winner.await() }
        if (fastResult != null) return fastResult
        if (primaryDone.get() && winner.isCompleted) return winner.await()

        val fallbackJob = currentScope.launch {
            val res = queryUpstreamDoh(fallbackDohUrl, query)
            fallbackDone.set(true)
            if (res != null && res.size >= 12) {
                winner.complete(res)
            } else if (primaryDone.get()) {
                winner.complete(null)
            }
        }

        val finalResult = withTimeoutOrNull(2200L) { winner.await() }
        if (finalResult != null) {
            primaryJob.cancel()
            fallbackJob.cancel()
        }
        return finalResult
    }

    private fun queryUpstreamWithFallback(query: ByteArray): ByteArray? {
        return queryUpstreamDoh(dohUrl, query)
            ?: if (fallbackDohUrl != dohUrl) queryUpstreamDoh(fallbackDohUrl, query) else null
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
                    val replyBytes = resolveDnsWireSuspend(queryBytes)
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
                // Keep loop alive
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

    private suspend fun handleTcpClient(socket: Socket) {
        socket.use { sock ->
            runCatching {
                sock.soTimeout = 4000
                val input = DataInputStream(sock.getInputStream())
                val output = DataOutputStream(sock.getOutputStream())
                val queryLen = input.readUnsignedShort()
                if (queryLen in 12..4096) {
                    val query = ByteArray(queryLen)
                    input.readFully(query)
                    val reply = resolveDnsWireSuspend(query)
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
            if (iterator.next().value.staleUntilMs <= now) {
                iterator.remove()
            }
        }
        if (cache.size > MAX_CACHE_ENTRIES) {
            cache.clear()
        }
    }

    companion object {
        private const val MAX_CACHE_ENTRIES = 4096
        private const val STALE_GRACE_MS = 10 * 60 * 1000L // 10 min SWR grace window
        private const val HEDGE_DELAY_MS = 110L // Race fallback DoH if primary takes >110 ms
    }
}
