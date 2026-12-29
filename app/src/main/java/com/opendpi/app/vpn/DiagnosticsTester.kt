package com.opendpi.app.vpn

import com.opendpi.app.dns.LocalDohServer
import com.opendpi.app.model.ConnectionStatus
import com.opendpi.app.model.DiagnosticTargetResult
import com.opendpi.app.model.DnsBenchmarkResult
import com.opendpi.app.model.DnsProviders
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import okhttp3.Dns
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.ByteArrayOutputStream
import java.io.DataOutputStream
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.Proxy
import java.util.concurrent.TimeUnit

/**
 * Live diagnostics:
 * 1. Tests real HTTPS reachability & latency (ms) to Discord, Roblox, YouTube, Wikipedia, Cloudflare
 *    and custom URLs. When OpenDPI is CONNECTED, routes through the active local SOCKS5 + DoH ports
 *    so results accurately reflect the protected tunnel path!
 * 2. Benchmarks all DoH providers concurrently to find the lowest-latency DNS server.
 */
object DiagnosticsTester {

    data class TargetSpec(val name: String, val url: String)

    val defaultTargets: List<TargetSpec> = listOf(
        TargetSpec("Discord", "https://discord.com/api/v10/gateway"),
        TargetSpec("Roblox", "https://www.roblox.com/"),
        TargetSpec("YouTube", "https://www.youtube.com/generate_204"),
        TargetSpec("Wikipedia", "https://en.wikipedia.org/"),
        TargetSpec("Cloudflare", "https://1.1.1.1/cdn-cgi/trace")
    )

    suspend fun runLiveAccessTest(
        customDomain: String = "",
        dohUrlFallback: String = "https://1.1.1.1/dns-query",
        onProgress: (List<DiagnosticTargetResult>) -> Unit
    ): List<DiagnosticTargetResult> = withContext(Dispatchers.IO) {
        val runtime = VpnStateManager.state.value
        val useOpenDpi = runtime.status == ConnectionStatus.CONNECTED && runtime.activeSocksPort > 0

        val targets = defaultTargets.toMutableList()
        val trimmed = customDomain.trim()
        if (trimmed.isNotEmpty()) {
            val normalizedUrl = if (trimmed.startsWith("http://") || trimmed.startsWith("https://")) {
                trimmed
            } else {
                "https://$trimmed/"
            }
            targets.add(TargetSpec(trimmed.removePrefix("https://").removePrefix("http://").substringBefore('/'), normalizedUrl))
        }

        val results = targets.map {
            DiagnosticTargetResult(
                name = it.name,
                url = it.url,
                reachable = false,
                latencyMs = 0L,
                viaOpenDpi = useOpenDpi,
                isTesting = true
            )
        }.toMutableList()
        onProgress(results.toList())

        val tempDoh = if (useOpenDpi && runtime.activeDohPort <= 0) {
            LocalDohServer(dohUrl = dohUrlFallback, prewarmOnStart = false)
        } else null

        val dnsImpl: Dns = when {
            useOpenDpi && runtime.activeDohPort > 0 -> createUdpLocalDns(runtime.activeDohPort)
            tempDoh != null -> createInProcessDohDns(tempDoh)
            else -> Dns.SYSTEM
        }

        val clientBuilder = OkHttpClient.Builder()
            .dns(dnsImpl)
            .connectTimeout(5, TimeUnit.SECONDS)
            .readTimeout(5, TimeUnit.SECONDS)
            .followRedirects(false)

        if (useOpenDpi) {
            clientBuilder.proxy(Proxy(Proxy.Type.SOCKS, InetSocketAddress("127.0.0.1", runtime.activeSocksPort)))
        }
        val client = clientBuilder.build()

        try {
            coroutineScope {
                targets.mapIndexed { idx, target ->
                    async {
                        val start = System.currentTimeMillis()
                        var code = 0
                        val ok = runCatching {
                            val req = Request.Builder()
                                .url(target.url)
                                .head()
                                .header("User-Agent", "OpenDPI-Diagnostics/1.1")
                                .build()
                            client.newCall(req).execute().use { resp ->
                                code = resp.code
                                resp.code in 200..499
                            }
                        }.getOrDefault(false)
                        val elapsed = (System.currentTimeMillis() - start).coerceAtLeast(1L)
                        synchronized(results) {
                            results[idx] = DiagnosticTargetResult(
                                name = target.name,
                                url = target.url,
                                reachable = ok,
                                latencyMs = if (ok) elapsed else 0L,
                                httpCode = code,
                                viaOpenDpi = useOpenDpi,
                                isTesting = false
                            )
                            onProgress(results.toList())
                        }
                    }
                }.awaitAll()
            }
        } finally {
            tempDoh?.stop()
        }

        results.toList()
    }

    suspend fun benchmarkDnsProviders(customDohUrl: String): List<DnsBenchmarkResult> =
        withContext(Dispatchers.IO) {
            val mediaType = "application/dns-message".toMediaType()
            val queryBytes = buildDnsAQuery("cloudflare.com")

            val candidates = DnsProviders.all.filter {
                !it.isCustom || customDohUrl.trim().startsWith("https://", ignoreCase = true)
            }

            val client = OkHttpClient.Builder()
                .protocols(listOf(Protocol.HTTP_2, Protocol.HTTP_1_1))
                .connectTimeout(4, TimeUnit.SECONDS)
                .readTimeout(4, TimeUnit.SECONDS)
                .build()

            coroutineScope {
                candidates.map { provider ->
                    async {
                        val url = if (provider.isCustom) customDohUrl.trim() else provider.dohUrl
                        // Warm connection once, then measure actual query RTT
                        val req = Request.Builder()
                            .url(url)
                            .header("Accept", "application/dns-message")
                            .post(queryBytes.toRequestBody(mediaType))
                            .build()

                        var ok = false
                        var measuredMs = Long.MAX_VALUE
                        runCatching {
                            // 1st warmup
                            client.newCall(req).execute().use { r ->
                                if (r.isSuccessful) ok = true
                            }
                            if (ok) {
                                // 2nd timed query on warm HTTP/2 connection
                                val t0 = System.currentTimeMillis()
                                client.newCall(req).execute().use { r ->
                                    val body = r.body?.bytes()
                                    if (r.isSuccessful && body != null && body.size >= 12) {
                                        measuredMs = (System.currentTimeMillis() - t0).coerceAtLeast(1L)
                                    } else {
                                        ok = false
                                    }
                                }
                            }
                        }

                        DnsBenchmarkResult(
                            providerId = provider.id,
                            providerName = provider.name,
                            dohUrl = url,
                            reachable = ok,
                            latencyMs = if (ok && measuredMs < Long.MAX_VALUE) measuredMs else 0L
                        )
                    }
                }.awaitAll()
            }.sortedWith(
                compareByDescending<DnsBenchmarkResult> { it.reachable }
                    .thenBy { if (it.latencyMs == 0L) Long.MAX_VALUE else it.latencyMs }
            )
        }

    private fun createUdpLocalDns(dohPort: Int): Dns = object : Dns {
        override fun lookup(hostname: String): List<InetAddress> {
            val ips = runCatching {
                val query = buildDnsAQuery(hostname)
                DatagramSocket().use { sock ->
                    sock.soTimeout = 3000
                    val loopback = InetAddress.getByName("127.0.0.1")
                    sock.send(DatagramPacket(query, query.size, loopback, dohPort))
                    val buf = ByteArray(1024)
                    val pkt = DatagramPacket(buf, buf.size)
                    sock.receive(pkt)
                    parseARecords(buf, pkt.length)
                }
            }.getOrNull()
            return if (!ips.isNullOrEmpty()) ips else Dns.SYSTEM.lookup(hostname)
        }
    }

    private fun createInProcessDohDns(dohServer: LocalDohServer): Dns = object : Dns {
        override fun lookup(hostname: String): List<InetAddress> {
            val ips = runCatching {
                val resp = dohServer.resolveDnsWire(buildDnsAQuery(hostname))
                parseARecords(resp, resp.size)
            }.getOrNull()
            return if (!ips.isNullOrEmpty()) ips else Dns.SYSTEM.lookup(hostname)
        }
    }

    internal fun buildDnsAQuery(host: String): ByteArray {
        val baos = ByteArrayOutputStream()
        val dos = DataOutputStream(baos)
        dos.writeShort(0x4242)
        dos.writeShort(0x0100)
        dos.writeShort(1)
        dos.writeShort(0)
        dos.writeShort(0)
        dos.writeShort(0)
        for (label in host.trim('.').split('.')) {
            val bytes = label.toByteArray(Charsets.US_ASCII)
            dos.writeByte(bytes.size)
            dos.write(bytes)
        }
        dos.writeByte(0)
        dos.writeShort(1) // A
        dos.writeShort(1) // IN
        return baos.toByteArray()
    }

    internal fun parseARecords(response: ByteArray, length: Int): List<InetAddress> {
        if (length < 12) return emptyList()
        val qdCount = ((response[4].toInt() and 0xFF) shl 8) or (response[5].toInt() and 0xFF)
        val anCount = ((response[6].toInt() and 0xFF) shl 8) or (response[7].toInt() and 0xFF)
        var off = 12
        repeat(qdCount) {
            off = skipName(response, off, length)
            if (off < 0 || off + 4 > length) return emptyList()
            off += 4
        }
        val list = mutableListOf<InetAddress>()
        repeat(anCount) {
            off = skipName(response, off, length)
            if (off < 0 || off + 10 > length) return list
            val type = ((response[off].toInt() and 0xFF) shl 8) or (response[off + 1].toInt() and 0xFF)
            val rdLen = ((response[off + 8].toInt() and 0xFF) shl 8) or (response[off + 9].toInt() and 0xFF)
            off += 10
            if (type == 1 && rdLen == 4 && off + 4 <= length) {
                list.add(InetAddress.getByAddress(response.copyOfRange(off, off + 4)))
            }
            off += rdLen
        }
        return list
    }

    private fun skipName(buf: ByteArray, start: Int, length: Int): Int {
        var i = start
        while (i < length) {
            val len = buf[i].toInt() and 0xFF
            if (len == 0) return i + 1
            if ((len and 0xC0) == 0xC0) return i + 2
            i += 1 + len
        }
        return -1
    }
}
