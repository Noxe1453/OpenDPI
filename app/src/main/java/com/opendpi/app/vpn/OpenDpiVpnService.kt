package com.opendpi.app.vpn

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ServiceInfo
import android.net.ConnectivityManager
import android.net.LinkProperties
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import android.net.VpnService
import android.os.Build
import android.os.ParcelFileDescriptor
import android.os.PowerManager
import android.service.quicksettings.TileService
import androidx.core.app.NotificationCompat
import com.opendpi.app.MainActivity
import com.opendpi.app.R
import com.opendpi.app.data.PreferencesRepository
import com.opendpi.app.dns.DnsAdBlocker
import com.opendpi.app.dns.LocalDohServer
import com.opendpi.app.model.AppSettings
import com.opendpi.app.model.ConnectionStatus
import com.opendpi.app.model.DnsProviders
import com.opendpi.app.model.DpiProfiles
import com.opendpi.app.model.NetworkKind
import com.opendpi.app.model.SplitTunnelMode
import com.opendpi.app.model.TrafficStats
import com.opendpi.app.widget.OpenDpiWidgetProvider
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.io.File
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.ServerSocket
import java.net.Socket

class OpenDpiVpnService : VpnService() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val lifecycleMutex = Mutex()

    private var tunInterface: ParcelFileDescriptor? = null
    private var dohServer: LocalDohServer? = null
    private var statsJob: Job? = null
    private var pingJob: Job? = null
    private var networkCallback: ConnectivityManager.NetworkCallback? = null
    private var resilienceReceiver: BroadcastReceiver? = null
    private var lastNetworkKind: NetworkKind = NetworkKind.OTHER
    private var lastWifiSsid: String? = null
    private var lastResilienceRefreshMs: Long = 0L
    private var lastDirectUdpActive: Boolean = true
    private var watchdogRestarts = 0
    private lateinit var preferencesRepository: PreferencesRepository

    override fun onCreate() {
        super.onCreate()
        preferencesRepository = PreferencesRepository(applicationContext)
        createNotificationChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> {
                serviceScope.launch {
                    stopTunnel()
                    stopForeground(STOP_FOREGROUND_REMOVE)
                    stopSelf()
                }
            }
            ACTION_RESTART -> {
                serviceScope.launch {
                    stopTunnel()
                    startTunnel()
                }
            }
            ACTION_REFRESH -> {
                serviceScope.launch {
                    refreshActiveSession(reason = "Manuel tazeleme", force = true)
                }
            }
            else -> {
                serviceScope.launch {
                    startTunnel()
                }
            }
        }
        return START_STICKY
    }

    override fun onRevoke() {
        super.onRevoke()
        VpnStateManager.log("VPN izni sistem veya başka bir uygulama tarafından iptal edildi.", "WARN")
        serviceScope.launch {
            stopTunnel()
            stopForeground(STOP_FOREGROUND_REMOVE)
            stopSelf()
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        unregisterNetworkMonitor()
        unregisterResilienceReceiver()
        runCatching {
            statsJob?.cancel()
            pingJob?.cancel()
            TunnelNative.TProxyStopService()
            tunInterface?.close()
            ByeDpiNative.nativeStop()
            dohServer?.stop()
        }
        tunInterface = null
        dohServer = null
        VpnStateManager.setStatus(ConnectionStatus.DISCONNECTED)
        requestTileRefresh()
        serviceScope.cancel()
    }

    private suspend fun startTunnel() = lifecycleMutex.withLock {
        if (VpnStateManager.state.value.status == ConnectionStatus.CONNECTED) {
            return@withLock
        }

        val settings = preferencesRepository.getCurrentSettings()
        val networkKind = detectCurrentNetworkKind()
        lastNetworkKind = networkKind
        lastWifiSsid = if (networkKind == NetworkKind.WIFI) WifiSsidHelper.getCurrentWifiSsid(this) else null

        val targetProfileId = if (settings.separateMobileProfile && networkKind == NetworkKind.CELLULAR) {
            settings.mobileProfileId
        } else {
            settings.selectedProfileId
        }
        val profile = DpiProfiles.findById(targetProfileId)
        val dnsProvider = DnsProviders.findById(settings.dnsProviderId)
        val effectiveDohUrl = DnsProviders.resolveEffectiveUrl(settings.dnsProviderId, settings.customDohUrl)
        val effectiveArgs = if (profile.isCustom) settings.customProfileArgs else profile.args
        val dnsLabel = if (settings.dohEnabled) {
            if (dnsProvider.isCustom) "Özel DoH" else "${dnsProvider.name} (DoH)"
        } else {
            dnsProvider.fallbackPlainIp
        }

        VpnStateManager.setStatus(
            status = ConnectionStatus.CONNECTING,
            profileId = profile.id,
            profileName = profile.name,
            dnsLabel = dnsLabel,
            networkKind = networkKind
        )
        startForegroundSafe(buildNotification("Bağlanıyor...", "${networkKind.label} • ${profile.name}"))
        requestTileRefresh()

        try {
            val socksPort = allocateLocalPort(preferred = 10808)
            VpnStateManager.log(
                "Profil başlatılıyor: ${profile.name} [${networkKind.label}] (SOCKS5 127.0.0.1:$socksPort)"
            )

            // 1. Start local encrypted DoH server (+ optional zero-latency DNS AdBlocker)
            val dohPort = if (settings.dohEnabled) {
                val adBlocker = if (settings.adBlockEnabled) {
                    VpnStateManager.log("DNS Reklam & İzleyici Engelleyici aktif (${DnsAdBlocker.DEFAULT_AD_DOMAINS.size + settings.customBlockedDomains.size} kural).")
                    DnsAdBlocker(
                        customBlockedDomains = settings.customBlockedDomains,
                        customAllowedDomains = settings.excludedDomains
                    )
                } else null

                val server = LocalDohServer(
                    dohUrl = effectiveDohUrl,
                    adBlocker = adBlocker,
                    onAdBlocked = { count -> VpnStateManager.updateBlockedAdsCount(count) },
                    onDnsQuery = { domain, outcome, ms -> VpnStateManager.recordDnsQuery(domain, outcome, ms) },
                    onLog = { msg -> VpnStateManager.log(msg) }
                )
                val port = server.start(preferredPort = 0)
                dohServer = server
                port
            } else {
                0
            }

            ByeDpiNative.nativeSetDnsRedirect(dohPort, settings.hijackAllDns && settings.dohEnabled)

            // 2. Write excluded domains file (trusted/banking sites bypass DPI untouched via -H <file> -A n)
            val excludedFilePath = writeExcludedDomainsFile(settings.excludedDomains)

            // 3. Start ByeDPI native engine (optional LAN Share binds 0.0.0.0 so other devices on Wi-Fi/Hotspot can connect)
            val bindHost = if (settings.lanShareEnabled) "0.0.0.0" else "127.0.0.1"
            val nativeArgs = DpiProfiles.buildNativeArgs(
                listenHost = bindHost,
                listenPort = socksPort,
                profileArgs = effectiveArgs,
                excludedDomainsFilePath = excludedFilePath
            )
            if (settings.lanShareEnabled) {
                VpnStateManager.log("Ev Ağı Geçidi (LAN Paylaşımı) aktif: 0.0.0.0:$socksPort (SOCKS5).")
            }
            VpnStateManager.log("ByeDPI argümanları: ${nativeArgs.joinToString(" ")}")

            val rc = ByeDpiNative.nativeStart(nativeArgs)
            if (rc != 0) {
                throw IllegalStateException("ByeDPI başlatılamadı (hata kodu: $rc). Profil parametrelerini kontrol edin.")
            }

            // 3. Establish local Android TUN interface (no remote VPN server)
            val tun = buildVpnInterface(settings, dnsProvider.fallbackPlainIp)
                ?: throw IllegalStateException("VPN TUN arayüzü oluşturulamadı. VPN izni verilmemiş olabilir.")
            tunInterface = tun

            // 4. Write hev-socks5-tunnel YAML config, configure Zero-Hop Direct UDP Fast-Path, and start lwIP TUN engine
            val profileTokens = DpiProfiles.tokenizeArgs(effectiveArgs)
            val usesUdpDesync = profileTokens.any { it == "-a" || it == "--udp-fake" }
            val directUdpEnabled = !usesUdpDesync
            lastDirectUdpActive = directUdpEnabled
            TunnelNative.TProxyConfigureDirectUdp(
                enabled = directUdpEnabled,
                dohPort = dohPort,
                hijackAllDns = settings.hijackAllDns && settings.dohEnabled
            )
            if (directUdpEnabled) {
                VpnStateManager.log("Direct UDP Fast-Path aktif (Sıfır atlama • Full-Cone NAT • DSCP EF oyun önceliği).")
            }

            val configFile = writeTunnelConfig(socksPort)
            val tunStarted = TunnelNative.TProxyStartService(configFile.absolutePath, tun.fd)
            if (!tunStarted) {
                throw IllegalStateException("TUN motoru (hev-socks5-tunnel) başlatılamadı.")
            }

            watchdogRestarts = 0
            VpnStateManager.setStatus(
                status = ConnectionStatus.CONNECTED,
                profileId = profile.id,
                profileName = profile.name,
                dnsLabel = dnsLabel,
                networkKind = networkKind,
                socksPort = socksPort,
                dohPort = dohPort
            )
            VpnStateManager.log("OpenDPI aktif! Tüm trafik yerel DPI bypass tünelinden geçiyor.")
            updateNotification(
                "Aktif • ${networkKind.label}",
                buildNotificationSubtitle(profile.name, dnsLabel, null)
            )
            registerNetworkMonitor()
            registerResilienceReceiver()
            requestTileRefresh()
            startStatsLoop()
            startLivePingLoop()
        } catch (e: Exception) {
            VpnStateManager.log("Başlatma hatası: ${e.message}", "ERROR")
            cleanupInternal()
            VpnStateManager.setStatus(
                status = ConnectionStatus.ERROR,
                errorMessage = e.message ?: "Bilinmeyen hata"
            )
            stopForeground(STOP_FOREGROUND_REMOVE)
            requestTileRefresh()
            stopSelf()
        }
    }

    private suspend fun stopTunnel() = lifecycleMutex.withLock {
        if (VpnStateManager.state.value.status == ConnectionStatus.DISCONNECTED) {
            return@withLock
        }
        VpnStateManager.setStatus(ConnectionStatus.STOPPING)
        VpnStateManager.log("OpenDPI durduruluyor...")
        unregisterNetworkMonitor()
        unregisterResilienceReceiver()
        cleanupInternal()
        VpnStateManager.setStatus(ConnectionStatus.DISCONNECTED)
        VpnStateManager.log("OpenDPI durduruldu.")
        requestTileRefresh()
    }

    private fun cleanupInternal() {
        statsJob?.cancel()
        statsJob = null
        pingJob?.cancel()
        pingJob = null

        runCatching { TunnelNative.TProxyStopService() }
        runCatching { tunInterface?.close() }
        tunInterface = null

        runCatching { ByeDpiNative.nativeStop() }
        runCatching { dohServer?.stop() }
        dohServer = null
    }

    @Suppress("DEPRECATION")
    private fun detectCurrentNetworkKind(): NetworkKind {
        val cm = getSystemService(ConnectivityManager::class.java) ?: return NetworkKind.OTHER
        val active = cm.activeNetwork
        if (active != null) {
            val activeCaps = cm.getNetworkCapabilities(active)
            if (activeCaps != null && activeCaps.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_VPN)) {
                if (activeCaps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)) return NetworkKind.WIFI
                if (activeCaps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR)) return NetworkKind.CELLULAR
            }
        }
        var hasWifi = false
        var hasCellular = false
        for (net in cm.allNetworks) {
            val caps = cm.getNetworkCapabilities(net) ?: continue
            if (!caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)) continue
            if (!caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_VPN)) continue
            if (caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)) hasWifi = true
            if (caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR)) hasCellular = true
        }
        return when {
            hasWifi -> NetworkKind.WIFI
            hasCellular -> NetworkKind.CELLULAR
            else -> NetworkKind.OTHER
        }
    }

    private fun registerNetworkMonitor() {
        unregisterNetworkMonitor()
        val cm = getSystemService(ConnectivityManager::class.java) ?: return
        val request = NetworkRequest.Builder()
            .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
            .addCapability(NetworkCapabilities.NET_CAPABILITY_NOT_VPN)
            .build()

        val cb = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            object : ConnectivityManager.NetworkCallback(FLAG_INCLUDE_LOCATION_INFO) {
                override fun onAvailable(network: Network) {
                    handleUnderlyingNetworkChange(null)
                }

                override fun onCapabilitiesChanged(network: Network, networkCapabilities: NetworkCapabilities) {
                    handleUnderlyingNetworkChange(WifiSsidHelper.extractSsid(networkCapabilities))
                }

                override fun onLinkPropertiesChanged(network: Network, linkProperties: LinkProperties) {
                    serviceScope.launch {
                        refreshActiveSession(reason = "IP/Ağ bağlantısı güncellendi", force = false)
                    }
                }

                override fun onLost(network: Network) {
                    handleUnderlyingNetworkChange(null)
                }
            }
        } else {
            object : ConnectivityManager.NetworkCallback() {
                override fun onAvailable(network: Network) {
                    handleUnderlyingNetworkChange(null)
                }

                override fun onCapabilitiesChanged(network: Network, networkCapabilities: NetworkCapabilities) {
                    handleUnderlyingNetworkChange(WifiSsidHelper.extractSsid(networkCapabilities))
                }

                override fun onLinkPropertiesChanged(network: Network, linkProperties: LinkProperties) {
                    serviceScope.launch {
                        refreshActiveSession(reason = "IP/Ağ bağlantısı güncellendi", force = false)
                    }
                }

                override fun onLost(network: Network) {
                    handleUnderlyingNetworkChange(null)
                }
            }
        }
        networkCallback = cb
        runCatching { cm.registerNetworkCallback(request, cb) }
    }

    private fun unregisterNetworkMonitor() {
        val cb = networkCallback ?: return
        networkCallback = null
        val cm = getSystemService(ConnectivityManager::class.java) ?: return
        runCatching { cm.unregisterNetworkCallback(cb) }
    }

    private fun registerResilienceReceiver() {
        unregisterResilienceReceiver()
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_SCREEN_ON)
            addAction(PowerManager.ACTION_DEVICE_IDLE_MODE_CHANGED)
        }
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context?, intent: Intent?) {
                val action = intent?.action ?: return
                if (action == PowerManager.ACTION_DEVICE_IDLE_MODE_CHANGED) {
                    val pm = getSystemService(PowerManager::class.java)
                    if (pm?.isDeviceIdleMode == true) return
                }
                serviceScope.launch {
                    val label = if (action == Intent.ACTION_SCREEN_ON) "Ekran uyanışı" else "Doze çıkışı"
                    refreshActiveSession(reason = label, force = false)
                }
            }
        }
        resilienceReceiver = receiver
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                registerReceiver(receiver, filter, Context.RECEIVER_NOT_EXPORTED)
            } else {
                @Suppress("DEPRECATION")
                registerReceiver(receiver, filter)
            }
        }
    }

    private fun unregisterResilienceReceiver() {
        val r = resilienceReceiver ?: return
        resilienceReceiver = null
        runCatching { unregisterReceiver(r) }
    }

    private suspend fun refreshActiveSession(reason: String, force: Boolean) {
        if (VpnStateManager.state.value.status != ConnectionStatus.CONNECTED) return
        val now = System.currentTimeMillis()
        if (!force && (now - lastResilienceRefreshMs) < 10_000L) return
        lastResilienceRefreshMs = now

        if (!TunnelNative.TProxyIsRunning() || !ByeDpiNative.nativeIsRunning()) {
            VpnStateManager.log("$reason sonrası motor yeniden başlatılıyor...", "WARN")
            stopTunnel()
            delay(200L)
            startTunnel()
            return
        }

        dohServer?.refreshConnections()
        val ping = probeQuickNetworkPingMs()
        if (ping != null) {
            VpnStateManager.updateLivePing(ping)
            val runtime = VpnStateManager.state.value
            updateNotification(
                "Aktif • ${runtime.networkKind.label}",
                buildNotificationSubtitle(runtime.activeProfileName, runtime.activeDnsLabel, ping)
            )
            requestTileRefresh()
        }
        if (force) {
            VpnStateManager.log("$reason tamamlandı (${ping?.let { "$it ms" } ?: "DNS tazelendi"}).")
        }
    }

    private fun startLivePingLoop() {
        pingJob?.cancel()
        pingJob = serviceScope.launch {
            while (isActive && VpnStateManager.state.value.status == ConnectionStatus.CONNECTED) {
                val pm = getSystemService(PowerManager::class.java)
                val interactive = pm?.isInteractive ?: true
                if (interactive || VpnStateManager.state.value.livePingMs == null) {
                    val ping = probeQuickNetworkPingMs()
                    if (ping != null) {
                        val prev = VpnStateManager.state.value.livePingMs
                        VpnStateManager.updateLivePing(ping)
                        if (prev == null || kotlin.math.abs(prev - ping) >= 5L) {
                            val runtime = VpnStateManager.state.value
                            updateNotification(
                                "Aktif • ${runtime.networkKind.label}",
                                buildNotificationSubtitle(runtime.activeProfileName, runtime.activeDnsLabel, ping)
                            )
                            requestTileRefresh()
                        }
                    }
                }
                delay(15_000L)
            }
        }
    }

    private fun probeQuickNetworkPingMs(): Long? {
        val targets = listOf("1.1.1.1", "8.8.8.8")
        for (host in targets) {
            val t0 = System.nanoTime()
            val ok = runCatching {
                Socket().use { sock ->
                    sock.tcpNoDelay = true
                    sock.connect(InetSocketAddress(host, 443), 1500)
                }
                true
            }.getOrDefault(false)
            if (ok) {
                return ((System.nanoTime() - t0) / 1_000_000L).coerceAtLeast(1L)
            }
        }
        return null
    }

    private fun buildNotificationSubtitle(profileName: String, dnsLabel: String, pingMs: Long?): String {
        val shortProfile = profileName.substringBefore(" (")
        val parts = mutableListOf(shortProfile)
        if (pingMs != null) parts.add("$pingMs ms")
        if (lastDirectUdpActive) parts.add("Direct UDP") else parts.add(dnsLabel)
        return parts.joinToString(" • ")
    }

    private fun handleUnderlyingNetworkChange(reportedSsid: String? = null) {
        serviceScope.launch {
            if (VpnStateManager.state.value.status != ConnectionStatus.CONNECTED) return@launch
            val newKind = detectCurrentNetworkKind()
            val settings = preferencesRepository.getCurrentSettings()

            // Zero-cost Trusted Wi-Fi Auto-Pause check on Wi-Fi transition
            if (newKind == NetworkKind.WIFI && settings.trustedWifiEnabled && settings.trustedWifiSsids.isNotEmpty()) {
                val currentSsid = reportedSsid ?: WifiSsidHelper.getCurrentWifiSsid(applicationContext)
                if (currentSsid != null && !currentSsid.equals(lastWifiSsid, ignoreCase = true)) {
                    lastWifiSsid = currentSsid
                    if (WifiSsidHelper.isTrusted(currentSsid, settings.trustedWifiSsids)) {
                        VpnStateManager.log("Güvenilir Wi-Fi algılandı ($currentSsid) → OpenDPI otomatik duraklatılıyor.")
                        stopTunnel()
                        stopForeground(STOP_FOREGROUND_REMOVE)
                        stopSelf()
                        return@launch
                    }
                }
            } else if (newKind != NetworkKind.WIFI) {
                lastWifiSsid = null
            }

            if (newKind == lastNetworkKind) return@launch

            val prevKind = lastNetworkKind
            lastNetworkKind = newKind
            VpnStateManager.updateNetworkKind(newKind)
            VpnStateManager.log("Ağ geçişi algılandı: ${prevKind.label} -> ${newKind.label}")

            // Immediately refresh pooled DoH HTTP/2 sockets so DNS never stalls on the new interface
            dohServer?.refreshConnections()

            if (settings.separateMobileProfile) {
                val desiredProfileId = if (newKind == NetworkKind.CELLULAR) {
                    settings.mobileProfileId
                } else {
                    settings.selectedProfileId
                }
                if (desiredProfileId != VpnStateManager.state.value.activeProfileId) {
                    VpnStateManager.log(
                        "Ağa özel profil otomatik uygulanıyor: ${DpiProfiles.findById(desiredProfileId).name}"
                    )
                    stopTunnel()
                    startTunnel()
                    return@launch
                }
            }

            if (settings.autoAdaptNetwork) {
                VpnStateManager.log("Ağ değişti (${newKind.label}) → otomatik yenileme & erişim doğrulaması yapılıyor...")
                val dohUrl = DnsProviders.resolveEffectiveUrl(settings.dnsProviderId, settings.customDohUrl)
                val check = DiagnosticsTester.runLiveAccessTest(
                    dohUrlFallback = dohUrl,
                    onProgress = {}
                )
                val discordOk = check.firstOrNull { it.name == "Discord" }?.reachable == true
                if (!discordOk) {
                    VpnStateManager.log("Yeni ağda mevcut profil engellendi — en hızlı profil otomatik aranıyor...", "WARN")
                    stopTunnel()
                    val ranked = ProfileTester.testAllProfiles(
                        dnsProviderId = settings.dnsProviderId,
                        customDohUrl = settings.customDohUrl,
                        onProgress = {}
                    )
                    val best = ranked.firstOrNull { it.passedCount > 0 }
                    if (best != null && best.profileId != settings.selectedProfileId) {
                        preferencesRepository.setSelectedProfile(best.profileId)
                        VpnStateManager.log(
                            "Akıllı Ağ Adaptasyonu: '${best.profileName}' uygulandı (${best.passedCount}/${best.totalCount}, ${best.averageLatencyMs} ms)."
                        )
                    }
                    startTunnel()
                    return@launch
                } else {
                    VpnStateManager.log("Yeni ağ (${newKind.label}) doğrulandı — bağlantı tazelendi.")
                }
            }

            val runtime = VpnStateManager.state.value
            val ping = probeQuickNetworkPingMs()
            if (ping != null) VpnStateManager.updateLivePing(ping)
            updateNotification(
                "Aktif • ${newKind.label}",
                buildNotificationSubtitle(runtime.activeProfileName, runtime.activeDnsLabel, ping ?: runtime.livePingMs)
            )
            requestTileRefresh()
        }
    }

    private fun buildVpnInterface(settings: AppSettings, plainDnsIp: String): ParcelFileDescriptor? {
        val builder = Builder()
            .setSession("OpenDPI")
            .setMtu(TUN_MTU)
            .addAddress(TUN_IPV4_ADDRESS, 32)
            .addRoute("0.0.0.0", 0)

        if (settings.ipv6Enabled) {
            builder.addAddress(TUN_IPV6_ADDRESS, 128)
            builder.addRoute("::", 0)
        }

        if (settings.dohEnabled) {
            builder.addDnsServer(VIRTUAL_DNS_IPV4)
        } else {
            builder.addDnsServer(plainDnsIp)
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            builder.setMetered(false)
        }

        when (settings.splitTunnelMode) {
            SplitTunnelMode.ALL_APPS -> {
                runCatching { builder.addDisallowedApplication(packageName) }
            }
            SplitTunnelMode.EXCLUDE_SELECTED -> {
                runCatching { builder.addDisallowedApplication(packageName) }
                settings.selectedPackages.forEach { pkg ->
                    if (pkg != packageName) {
                        runCatching { builder.addDisallowedApplication(pkg) }
                    }
                }
            }
            SplitTunnelMode.INCLUDE_SELECTED -> {
                val allowed = settings.selectedPackages.filter { it != packageName }
                if (allowed.isEmpty()) {
                    runCatching { builder.addDisallowedApplication(packageName) }
                } else {
                    allowed.forEach { pkg ->
                        runCatching { builder.addAllowedApplication(pkg) }
                    }
                }
            }
        }

        return builder.establish()
    }

    private fun writeExcludedDomainsFile(domains: Set<String>): String? {
        val cleaned = domains.mapNotNull { DnsAdBlocker.normalizeDomain(it) }.sorted()
        if (cleaned.isEmpty()) return null
        val file = File(cacheDir, "excluded_domains.txt")
        file.writeText(cleaned.joinToString("\n"))
        return file.absolutePath
    }

    private fun writeTunnelConfig(socksPort: Int): File {
        val configFile = File(cacheDir, "tunnel_config.yml")
        val yaml = buildString {
            appendLine("tunnel:")
            appendLine("  mtu: $TUN_MTU")
            appendLine("socks5:")
            appendLine("  port: $socksPort")
            appendLine("  address: 127.0.0.1")
            appendLine("  udp: 'udp'")
            appendLine("misc:")
            appendLine("  task-stack-size: 86016")
            appendLine("  tcp-buffer-size: 131072")
            appendLine("  udp-recv-buffer-size: 1048576")
            appendLine("  udp-copy-buffer-nums: 64")
            appendLine("  connect-timeout: 8000")
            appendLine("  tcp-read-write-timeout: 300000")
            appendLine("  udp-read-write-timeout: 60000")
            appendLine("  log-level: warn")
        }
        configFile.writeText(yaml)
        return configFile
    }

    private fun startStatsLoop() {
        statsJob?.cancel()
        statsJob = serviceScope.launch {
            var prevTx = 0L
            var prevRx = 0L
            while (isActive) {
                delay(1000L)
                if (!TunnelNative.TProxyIsRunning() || !ByeDpiNative.nativeIsRunning()) {
                    if (watchdogRestarts < 2) {
                        watchdogRestarts++
                        VpnStateManager.log(
                            "Motor beklenmedik şekilde durdu, otomatik kurtarma deneniyor ($watchdogRestarts/2)...",
                            "WARN"
                        )
                        stopTunnel()
                        delay(300L)
                        startTunnel()
                    } else {
                        VpnStateManager.log("Native motor durduruldu (kurtarma limiti aşıldı).", "ERROR")
                        stopTunnel()
                        stopForeground(STOP_FOREGROUND_REMOVE)
                        stopSelf()
                    }
                    break
                }
                val raw = runCatching { TunnelNative.TProxyGetStats() }.getOrNull()
                if (raw != null && raw.size >= 4) {
                    val txPkts = raw[0]
                    val txBytes = raw[1]
                    val rxPkts = raw[2]
                    val rxBytes = raw[3]
                    val txRate = (txBytes - prevTx).coerceAtLeast(0L)
                    val rxRate = (rxBytes - prevRx).coerceAtLeast(0L)
                    prevTx = txBytes
                    prevRx = rxBytes
                    VpnStateManager.updateStats(
                        TrafficStats(
                            txPackets = txPkts,
                            txBytes = txBytes,
                            rxPackets = rxPkts,
                            rxBytes = rxBytes,
                            txBytesPerSec = txRate,
                            rxBytesPerSec = rxRate
                        )
                    )
                }
            }
        }
    }

    private fun allocateLocalPort(preferred: Int): Int {
        val loopback = InetAddress.getByName("127.0.0.1")
        return runCatching {
            ServerSocket(preferred, 1, loopback).use { it.localPort }
        }.getOrElse {
            ServerSocket(0, 1, loopback).use { it.localPort }
        }
    }

    private fun createNotificationChannel() {
        val channel = NotificationChannel(
            CHANNEL_ID,
            "OpenDPI Bağlantı Durumu",
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = "Yerel DPI Bypass servisi çalışırken gösterilen kalıcı bildirim"
            setShowBadge(false)
        }
        val manager = getSystemService(NotificationManager::class.java)
        manager?.createNotificationChannel(channel)
    }

    private fun buildNotification(title: String, subtitle: String): Notification {
        val openAppIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val restartIntent = PendingIntent.getService(
            this,
            2,
            Intent(this, OpenDpiVpnService::class.java).apply { action = ACTION_RESTART },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val stopIntent = PendingIntent.getService(
            this,
            1,
            Intent(this, OpenDpiVpnService::class.java).apply { action = ACTION_STOP },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_shield_notification)
            .setContentTitle(title)
            .setContentText(subtitle)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .setContentIntent(openAppIntent)
            .addAction(0, "Yenile", restartIntent)
            .addAction(0, "Durdur", stopIntent)
            .build()
    }

    private fun startForegroundSafe(notification: Notification) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(
                NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
            )
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
    }

    private fun updateNotification(title: String, subtitle: String) {
        val manager = getSystemService(NotificationManager::class.java)
        manager?.notify(NOTIFICATION_ID, buildNotification(title, subtitle))
    }

    private fun requestTileRefresh() {
        runCatching {
            TileService.requestListeningState(
                applicationContext,
                ComponentName(applicationContext, OpenDpiTileService::class.java)
            )
        }
        runCatching {
            OpenDpiWidgetProvider.refreshAllWidgets(applicationContext)
        }
    }

    companion object {
        const val ACTION_START = "com.opendpi.app.ACTION_START"
        const val ACTION_STOP = "com.opendpi.app.ACTION_STOP"
        const val ACTION_RESTART = "com.opendpi.app.ACTION_RESTART"
        const val ACTION_REFRESH = "com.opendpi.app.ACTION_REFRESH"

        private const val CHANNEL_ID = "opendpi_vpn_channel"
        private const val NOTIFICATION_ID = 1001
        // 1420 bytes avoids IP fragmentation on PPPoE Fiber & 4.5G/5G LTE, preventing UDP gaming ping spikes
        private const val TUN_MTU = 1420
        private const val TUN_IPV4_ADDRESS = "198.18.0.1"
        private const val TUN_IPV6_ADDRESS = "fc00::1"
        const val VIRTUAL_DNS_IPV4 = "198.18.0.2"

        fun start(context: Context) {
            val intent = Intent(context, OpenDpiVpnService::class.java).apply {
                action = ACTION_START
            }
            context.startForegroundService(intent)
        }

        fun stop(context: Context) {
            val intent = Intent(context, OpenDpiVpnService::class.java).apply {
                action = ACTION_STOP
            }
            context.startService(intent)
        }

        fun restart(context: Context) {
            val intent = Intent(context, OpenDpiVpnService::class.java).apply {
                action = ACTION_RESTART
            }
            context.startForegroundService(intent)
        }

        fun refresh(context: Context) {
            val intent = Intent(context, OpenDpiVpnService::class.java).apply {
                action = ACTION_REFRESH
            }
            context.startService(intent)
        }
    }
}
