package com.opendpi.app.vpn

import com.opendpi.app.dns.LocalDohServer
import com.opendpi.app.model.DnsProviders
import com.opendpi.app.model.DpiProfile
import com.opendpi.app.model.DpiProfiles
import com.opendpi.app.model.ProfileTestResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import okhttp3.Dns
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.ByteArrayOutputStream
import java.io.DataOutputStream
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.Proxy
import java.net.ServerSocket
import java.util.concurrent.TimeUnit

/**
 * Benchmarks preset DPI profiles on the user's current network by running a temporary
 * local ByeDPI SOCKS5 instance + DoH resolver and testing real HTTPS handshakes.
 */
object ProfileTester {

    private val testUrls = listOf(
        "https://discord.com/api/v10/gateway",
        "https://www.roblox.com/",
        "https://en.wikipedia.org/",
        "https://www.cloudflare.com/"
    )

    suspend fun testAllProfiles(
        dnsProviderId: String,
        customDohUrl: String = "",
        onProgress: (List<ProfileTestResult>) -> Unit
    ): List<ProfileTestResult> = withContext(Dispatchers.IO) {
        val candidates = DpiProfiles.presets.filterNot { it.isCustom }
        val results = candidates.map {
            ProfileTestResult(
                profileId = it.id,
                profileName = it.name,
                passedCount = 0,
                totalCount = testUrls.size,
                averageLatencyMs = 0L,
                isTesting = false
            )
        }.toMutableList()

        val effectiveUrl = DnsProviders.resolveEffectiveUrl(dnsProviderId, customDohUrl)
        val dohServer = LocalDohServer(dohUrl = effectiveUrl, prewarmOnStart = false)
        val dohDns = createDohOkHttpDns(dohServer)

        try {
            for (index in candidates.indices) {
                val profile = candidates[index]
                results[index] = results[index].copy(isTesting = true)
                onProgress(results.toList())

                val tested = benchmarkSingleProfile(profile, dohDns)
                results[index] = tested
                onProgress(results.toList())
            }
        } finally {
            dohServer.stop()
        }

        results.sortedWith(
            compareByDescending<ProfileTestResult> { it.passedCount }
                .thenBy { if (it.averageLatencyMs == 0L) Long.MAX_VALUE else it.averageLatencyMs }
        )
    }

    private suspend fun benchmarkSingleProfile(
        profile: DpiProfile,
        dohDns: Dns
    ): ProfileTestResult {
        val loopback = InetAddress.getByName("127.0.0.1")
        val testPort = ServerSocket(0, 1, loopback).use { it.localPort }

        ByeDpiNative.nativeSetDnsRedirect(0, false)
        val args = DpiProfiles.buildNativeArgs(
            listenHost = "127.0.0.1",
            listenPort = testPort,
            profileArgs = profile.args,
            maxConnections = 64,
            bufferSize = 16384
        )

        val rc = ByeDpiNative.nativeStart(args)
        if (rc != 0) {
            return ProfileTestResult(
                profileId = profile.id,
                profileName = profile.name,
                passedCount = 0,
                totalCount = testUrls.size,
                averageLatencyMs = 0L,
                isTesting = false
            )
        }

        delay(150)

        var passed = 0
        var totalLatency = 0L

        try {
            val client = OkHttpClient.Builder()
                .proxy(Proxy(Proxy.Type.SOCKS, InetSocketAddress("127.0.0.1", testPort)))
                .dns(dohDns)
                .connectTimeout(4, TimeUnit.SECONDS)
                .readTimeout(4, TimeUnit.SECONDS)
                .followRedirects(false)
                .build()

            for (url in testUrls) {
                val start = System.currentTimeMillis()
                val ok = runCatching {
                    val req = Request.Builder()
                        .url(url)
                        .head()
                        .header("User-Agent", "OpenDPI-Tester/1.0")
                        .build()
                    client.newCall(req).execute().use { resp ->
                        resp.code in 200..499
                    }
                }.getOrDefault(false)
                val elapsed = System.currentTimeMillis() - start
                if (ok) {
                    passed++
                    totalLatency += elapsed
                }
            }
        } finally {
            ByeDpiNative.nativeStop()
            delay(100)
        }

        val avgMs = if (passed > 0) totalLatency / passed else 0L
        return ProfileTestResult(
            profileId = profile.id,
            profileName = profile.name,
            passedCount = passed,
            totalCount = testUrls.size,
            averageLatencyMs = avgMs,
            isTesting = false
        )
    }

    /**
     * Resolves hostnames via our DoH resolver (A records) so ISP DNS poisoning doesn't break tests.
     */
    private fun createDohOkHttpDns(dohServer: LocalDohServer): Dns = object : Dns {
        override fun lookup(hostname: String): List<InetAddress> {
            val ips = runCatching { queryARecordsViaDoh(dohServer, hostname) }.getOrNull()
            return if (!ips.isNullOrEmpty()) ips else Dns.SYSTEM.lookup(hostname)
        }
    }

    private fun queryARecordsViaDoh(dohServer: LocalDohServer, host: String): List<InetAddress> {
        val baos = ByteArrayOutputStream()
        val dos = DataOutputStream(baos)
        dos.writeShort(0x1234) // ID
        dos.writeShort(0x0100) // Standard query RD=1
        dos.writeShort(1)      // QDCOUNT=1
        dos.writeShort(0)      // ANCOUNT
        dos.writeShort(0)      // NSCOUNT
        dos.writeShort(0)      // ARCOUNT
        for (label in host.split('.')) {
            val bytes = label.toByteArray(Charsets.US_ASCII)
            dos.writeByte(bytes.size)
            dos.write(bytes)
        }
        dos.writeByte(0)
        dos.writeShort(1) // TYPE A
        dos.writeShort(1) // CLASS IN

        val response = dohServer.resolveDnsWire(baos.toByteArray())
        if (response.size < 12) return emptyList()
        val qdCount = ((response[4].toInt() and 0xFF) shl 8) or (response[5].toInt() and 0xFF)
        val anCount = ((response[6].toInt() and 0xFF) shl 8) or (response[7].toInt() and 0xFF)

        var off = 12
        repeat(qdCount) {
            off = skipName(response, off)
            if (off < 0 || off + 4 > response.size) return emptyList()
            off += 4
        }

        val result = mutableListOf<InetAddress>()
        repeat(anCount) {
            off = skipName(response, off)
            if (off < 0 || off + 10 > response.size) return result
            val type = ((response[off].toInt() and 0xFF) shl 8) or (response[off + 1].toInt() and 0xFF)
            val rdLen = ((response[off + 8].toInt() and 0xFF) shl 8) or (response[off + 9].toInt() and 0xFF)
            off += 10
            if (type == 1 && rdLen == 4 && off + 4 <= response.size) {
                result.add(InetAddress.getByAddress(response.copyOfRange(off, off + 4)))
            }
            off += rdLen
        }
        return result
    }

    private fun skipName(buf: ByteArray, start: Int): Int {
        var i = start
        while (i < buf.size) {
            val len = buf[i].toInt() and 0xFF
            if (len == 0) return i + 1
            if ((len and 0xC0) == 0xC0) return i + 2
            i += 1 + len
        }
        return -1
    }
}
