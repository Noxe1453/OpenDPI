package com.opendpi.app.ui

import android.app.Application
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.os.PowerManager
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.opendpi.app.data.ConfigSerializer
import com.opendpi.app.data.PreferencesRepository
import com.opendpi.app.model.AccentSkin
import com.opendpi.app.model.AppLanguage
import com.opendpi.app.model.AppSettings
import com.opendpi.app.model.BeforeAfterTargetResult
import com.opendpi.app.model.ConnectionStatus
import com.opendpi.app.model.DiagnosticTargetResult
import com.opendpi.app.model.DnsBenchmarkResult
import com.opendpi.app.model.DnsProviders
import com.opendpi.app.model.DnsQueryLog
import com.opendpi.app.model.DpiProfiles
import com.opendpi.app.model.JitterDiagnosticsResult
import com.opendpi.app.model.LogEntry
import com.opendpi.app.model.ProfileTestResult
import com.opendpi.app.model.SplitTunnelMode
import com.opendpi.app.model.ThemeMode
import com.opendpi.app.vpn.AppTriggerService
import com.opendpi.app.vpn.DiagnosticsTester
import com.opendpi.app.vpn.OpenDpiVpnService
import com.opendpi.app.vpn.ProfileTester
import com.opendpi.app.vpn.VpnRuntimeState
import com.opendpi.app.vpn.VpnStateManager
import com.opendpi.app.vpn.WifiSsidHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class QuickScenarioMode {
    STANDARD,
    GAMING,
    PRIVACY
}

data class InstalledAppItem(
    val packageName: String,
    val label: String,
    val isSystem: Boolean,
    val icon: ImageBitmap? = null
)

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val repo = PreferencesRepository(application.applicationContext)

    val settings: StateFlow<AppSettings> = repo.settingsFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = AppSettings(onboardingCompleted = true)
    )

    private val _settingsLoaded = MutableStateFlow(false)
    val settingsLoaded: StateFlow<Boolean> = _settingsLoaded.asStateFlow()

    init {
        viewModelScope.launch {
            repo.getCurrentSettings()
            _settingsLoaded.value = true
        }
    }

    val vpnState: StateFlow<VpnRuntimeState> = VpnStateManager.state
    val logs: StateFlow<List<LogEntry>> = VpnStateManager.logs
    val dnsQueries: StateFlow<List<DnsQueryLog>> = VpnStateManager.dnsQueries
    val pingHistory: StateFlow<List<Long>> = VpnStateManager.pingHistory
    val rxHistory: StateFlow<List<Long>> = VpnStateManager.rxHistory

    private val _usageAccessGranted = MutableStateFlow(AppTriggerService.hasUsageStatsPermission(application))
    val usageAccessGranted: StateFlow<Boolean> = _usageAccessGranted.asStateFlow()

    private val _locationPermissionGranted = MutableStateFlow(WifiSsidHelper.hasLocationPermission(application))
    val locationPermissionGranted: StateFlow<Boolean> = _locationPermissionGranted.asStateFlow()

    private val _currentWifiSsid = MutableStateFlow(WifiSsidHelper.getCurrentWifiSsid(application))
    val currentWifiSsid: StateFlow<String?> = _currentWifiSsid.asStateFlow()

    fun refreshUsageAccess() {
        _usageAccessGranted.value = AppTriggerService.hasUsageStatsPermission(getApplication())
    }

    fun refreshWifiState() {
        val app = getApplication<Application>()
        _locationPermissionGranted.value = WifiSsidHelper.hasLocationPermission(app)
        _currentWifiSsid.value = WifiSsidHelper.getCurrentWifiSsid(app)
    }

    fun clearDnsQueries() {
        VpnStateManager.clearDnsQueries()
    }

    private val _installedApps = MutableStateFlow<List<InstalledAppItem>>(emptyList())
    val installedApps: StateFlow<List<InstalledAppItem>> = _installedApps.asStateFlow()

    private val _appsLoading = MutableStateFlow(false)
    val appsLoading: StateFlow<Boolean> = _appsLoading.asStateFlow()

    private val _testResults = MutableStateFlow<List<ProfileTestResult>>(emptyList())
    val testResults: StateFlow<List<ProfileTestResult>> = _testResults.asStateFlow()

    private val _isTestingProfiles = MutableStateFlow(false)
    val isTestingProfiles: StateFlow<Boolean> = _isTestingProfiles.asStateFlow()

    private val _diagnosticResults = MutableStateFlow<List<DiagnosticTargetResult>>(emptyList())
    val diagnosticResults: StateFlow<List<DiagnosticTargetResult>> = _diagnosticResults.asStateFlow()

    private val _isRunningDiagnostics = MutableStateFlow(false)
    val isRunningDiagnostics: StateFlow<Boolean> = _isRunningDiagnostics.asStateFlow()

    private val _beforeAfterResults = MutableStateFlow<List<BeforeAfterTargetResult>>(emptyList())
    val beforeAfterResults: StateFlow<List<BeforeAfterTargetResult>> = _beforeAfterResults.asStateFlow()

    private val _isRunningComparison = MutableStateFlow(false)
    val isRunningComparison: StateFlow<Boolean> = _isRunningComparison.asStateFlow()

    private val _jitterResult = MutableStateFlow<JitterDiagnosticsResult?>(null)
    val jitterResult: StateFlow<JitterDiagnosticsResult?> = _jitterResult.asStateFlow()

    private val _isRunningJitter = MutableStateFlow(false)
    val isRunningJitter: StateFlow<Boolean> = _isRunningJitter.asStateFlow()

    private val _localLanIp = MutableStateFlow(detectLocalLanIp())
    val localLanIp: StateFlow<String?> = _localLanIp.asStateFlow()

    private val _dnsBenchmarks = MutableStateFlow<List<DnsBenchmarkResult>>(emptyList())
    val dnsBenchmarks: StateFlow<List<DnsBenchmarkResult>> = _dnsBenchmarks.asStateFlow()

    private val _isBenchmarkingDns = MutableStateFlow(false)
    val isBenchmarkingDns: StateFlow<Boolean> = _isBenchmarkingDns.asStateFlow()

    private val _batteryExempt = MutableStateFlow(checkBatteryExemption())
    val batteryExempt: StateFlow<Boolean> = _batteryExempt.asStateFlow()

    private val _statusBanner = MutableStateFlow<String?>(null)
    val statusBanner: StateFlow<String?> = _statusBanner.asStateFlow()

    fun refreshBatteryExemption() {
        _batteryExempt.value = checkBatteryExemption()
    }

    private fun checkBatteryExemption(): Boolean {
        val ctx = getApplication<Application>()
        val pm = ctx.getSystemService(PowerManager::class.java) ?: return false
        return pm.isIgnoringBatteryOptimizations(ctx.packageName)
    }

    fun clearBanner() {
        _statusBanner.value = null
    }

    fun refreshConnection() {
        if (vpnState.value.status == ConnectionStatus.CONNECTED) {
            OpenDpiVpnService.refresh(getApplication())
            _statusBanner.value = if (settings.value.appLanguage == AppLanguage.TR) {
                "Bağlantı ve DNS soketleri tazeleniyor..."
            } else {
                "Refreshing connection & DNS sockets..."
            }
        }
    }

    fun selectProfile(profileId: String) {
        viewModelScope.launch {
            repo.setSelectedProfile(profileId)
            restartIfConnected()
        }
    }

    fun applyQuickScenario(mode: QuickScenarioMode) {
        viewModelScope.launch {
            when (mode) {
                QuickScenarioMode.STANDARD -> {
                    repo.setSelectedProfile(DpiProfiles.ID_SMART_AUTO)
                    repo.setDnsProvider(DnsProviders.ID_CLOUDFLARE)
                    repo.setDohEnabled(true)
                    repo.setHijackAllDns(true)
                    repo.setAdBlockEnabled(false)
                    _statusBanner.value = if (settings.value.appLanguage == AppLanguage.TR) {
                        "Standart Özgür mod uygulandı."
                    } else "Standard Open mode applied."
                }
                QuickScenarioMode.GAMING -> {
                    repo.setSelectedProfile(DpiProfiles.ID_GAMING_LOW_PING)
                    repo.setDnsProvider(DnsProviders.ID_CLOUDFLARE)
                    repo.setDohEnabled(true)
                    repo.setHijackAllDns(true)
                    repo.setAdBlockEnabled(false)
                    _statusBanner.value = if (settings.value.appLanguage == AppLanguage.TR) {
                        "Oyun Modu aktif (Direct UDP • 1.1.1.1 DoH)."
                    } else "Gaming Mode active (Direct UDP • 1.1.1.1 DoH)."
                }
                QuickScenarioMode.PRIVACY -> {
                    repo.setSelectedProfile(DpiProfiles.ID_SMART_AUTO)
                    repo.setDnsProvider(DnsProviders.ID_CLOUDFLARE)
                    repo.setDohEnabled(true)
                    repo.setHijackAllDns(true)
                    repo.setAdBlockEnabled(true)
                    _statusBanner.value = if (settings.value.appLanguage == AppLanguage.TR) {
                        "Reklamsız Gizlilik modu uygulandı."
                    } else "Ad-Free Privacy mode applied."
                }
            }
            restartIfConnected()
        }
    }

    fun exportCompactConfigJson(): String = ConfigSerializer.exportCompactJson(settings.value)

    fun setSeparateMobileProfile(enabled: Boolean) {
        viewModelScope.launch {
            repo.setSeparateMobileProfile(enabled)
            restartIfConnected()
        }
    }

    fun selectMobileProfile(profileId: String) {
        viewModelScope.launch {
            repo.setMobileProfile(profileId)
            restartIfConnected()
        }
    }

    fun updateCustomArgs(args: String) {
        viewModelScope.launch {
            repo.setCustomProfileArgs(args)
            if (settings.value.selectedProfileId == "custom" || settings.value.mobileProfileId == "custom") {
                restartIfConnected()
            }
        }
    }

    fun setDohEnabled(enabled: Boolean) {
        viewModelScope.launch {
            repo.setDohEnabled(enabled)
            restartIfConnected()
        }
    }

    fun setHijackAllDns(enabled: Boolean) {
        viewModelScope.launch {
            repo.setHijackAllDns(enabled)
            restartIfConnected()
        }
    }

    fun selectDnsProvider(providerId: String) {
        viewModelScope.launch {
            repo.setDnsProvider(providerId)
            restartIfConnected()
        }
    }

    fun setCustomDohUrl(url: String) {
        viewModelScope.launch {
            repo.setCustomDohUrl(url.trim())
            if (settings.value.dnsProviderId == DnsProviders.ID_CUSTOM) {
                restartIfConnected()
            }
        }
    }

    fun setSplitTunnelMode(mode: SplitTunnelMode) {
        viewModelScope.launch {
            repo.setSplitTunnelMode(mode)
            restartIfConnected()
        }
    }

    fun toggleAppPackage(packageName: String) {
        viewModelScope.launch {
            repo.togglePackageSelection(packageName)
            restartIfConnected()
        }
    }

    fun selectPopularBlockedApps() {
        viewModelScope.launch {
            val popular = setOf(
                "com.discord",
                "com.roblox.client",
                "com.twitter.android",
                "com.instagram.android",
                "com.zhiliaoapp.musically",
                "org.telegram.messenger",
                "com.reddit.frontpage"
            )
            val installedSet = _installedApps.value.map { it.packageName }.toSet()
            val matching = popular.intersect(installedSet)
            val next = settings.value.selectedPackages + matching
            repo.setSelectedPackages(next)
            _statusBanner.value = if (matching.isNotEmpty()) {
                "${matching.size} popüler uygulama eklendi."
            } else {
                "Yüklü popüler sosyal/oyun uygulaması bulunamadı."
            }
            restartIfConnected()
        }
    }

    fun clearSelectedApps() {
        viewModelScope.launch {
            repo.setSelectedPackages(emptySet())
            restartIfConnected()
        }
    }

    fun setAppTriggerEnabled(enabled: Boolean) {
        viewModelScope.launch {
            repo.setAppTriggerEnabled(enabled)
            AppTriggerService.sync(getApplication(), enabled, settings.value.appTriggerPackages.isNotEmpty())
        }
    }

    fun setAppTriggerAutoStop(enabled: Boolean) {
        viewModelScope.launch {
            repo.setAppTriggerAutoStop(enabled)
        }
    }

    fun toggleAppTriggerPackage(packageName: String) {
        viewModelScope.launch {
            repo.toggleAppTriggerPackage(packageName)
            val updated = repo.getCurrentSettings()
            AppTriggerService.sync(getApplication(), updated.appTriggerEnabled, updated.appTriggerPackages.isNotEmpty())
        }
    }

    fun selectPopularTriggerApps() {
        viewModelScope.launch {
            val popular = setOf("com.roblox.client", "com.discord", "com.twitter.android")
            val installedSet = _installedApps.value.map { it.packageName }.toSet()
            val matching = popular.intersect(installedSet)
            val next = settings.value.appTriggerPackages + matching
            repo.setAppTriggerPackages(next)
            AppTriggerService.sync(getApplication(), settings.value.appTriggerEnabled, next.isNotEmpty())
            _statusBanner.value = if (matching.isNotEmpty()) {
                "${matching.size} tetikleyici uygulama eklendi."
            } else {
                "Yüklü Roblox/Discord uygulaması bulunamadı."
            }
        }
    }

    fun clearTriggerApps() {
        viewModelScope.launch {
            repo.setAppTriggerPackages(emptySet())
            AppTriggerService.sync(getApplication(), false, false)
        }
    }

    fun setTrustedWifiEnabled(enabled: Boolean) {
        viewModelScope.launch {
            repo.setTrustedWifiEnabled(enabled)
        }
    }

    fun addTrustedWifiSsid(ssid: String) {
        viewModelScope.launch {
            if (repo.addTrustedWifiSsid(ssid)) {
                _statusBanner.value = if (settings.value.appLanguage == AppLanguage.TR) {
                    "Güvenilir Wi-Fi eklendi: ${ssid.trim()}"
                } else "Trusted Wi-Fi added: ${ssid.trim()}"
            } else {
                _statusBanner.value = if (settings.value.appLanguage == AppLanguage.TR) {
                    "Geçerli bir Wi-Fi adı girin."
                } else "Enter a valid Wi-Fi SSID."
            }
        }
    }

    fun removeTrustedWifiSsid(ssid: String) {
        viewModelScope.launch {
            repo.removeTrustedWifiSsid(ssid)
        }
    }

    fun addCurrentWifiToTrusted() {
        refreshWifiState()
        val ssid = _currentWifiSsid.value
        if (ssid != null) {
            addTrustedWifiSsid(ssid)
        } else {
            _statusBanner.value = if (settings.value.appLanguage == AppLanguage.TR) {
                "Wi-Fi adı okunamadı. Wi-Fi bağlı ve Konum açık olmalı."
            } else "Could not read Wi-Fi SSID. Ensure Wi-Fi and Location are on."
        }
    }

    fun setIpv6Enabled(enabled: Boolean) {
        viewModelScope.launch {
            repo.setIpv6Enabled(enabled)
            restartIfConnected()
        }
    }

    fun setAutoStartOnBoot(enabled: Boolean) {
        viewModelScope.launch {
            repo.setAutoStartOnBoot(enabled)
        }
    }

    fun setAdBlockEnabled(enabled: Boolean) {
        viewModelScope.launch {
            repo.setAdBlockEnabled(enabled)
            restartIfConnected()
        }
    }

    fun addExcludedDomain(domain: String) {
        viewModelScope.launch {
            if (repo.addExcludedDomain(domain)) {
                _statusBanner.value = "Hariç tutulan alan adı eklendi: ${domain.trim()}"
                restartIfConnected()
            } else {
                _statusBanner.value = "Geçersiz alan adı biçimi."
            }
        }
    }

    fun removeExcludedDomain(domain: String) {
        viewModelScope.launch {
            repo.removeExcludedDomain(domain)
            restartIfConnected()
        }
    }

    fun addCustomBlockedDomain(domain: String) {
        viewModelScope.launch {
            if (repo.addCustomBlockedDomain(domain)) {
                _statusBanner.value = "Engellenen alan adı eklendi: ${domain.trim()}"
                restartIfConnected()
            } else {
                _statusBanner.value = "Geçersiz alan adı biçimi."
            }
        }
    }

    fun removeCustomBlockedDomain(domain: String) {
        viewModelScope.launch {
            repo.removeCustomBlockedDomain(domain)
            restartIfConnected()
        }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch {
            repo.setThemeMode(mode)
        }
    }

    fun setAccentSkin(skin: AccentSkin) {
        viewModelScope.launch {
            repo.setAccentSkin(skin)
        }
    }

    fun setAppLanguage(language: AppLanguage) {
        viewModelScope.launch {
            repo.setAppLanguage(language)
        }
    }

    fun setOnboardingCompleted(completed: Boolean) {
        viewModelScope.launch {
            repo.setOnboardingCompleted(completed)
        }
    }

    fun runBeforeAfterComparison() {
        if (_isRunningComparison.value) return
        viewModelScope.launch {
            _isRunningComparison.value = true
            val currentSettings = settings.value
            val profile = DpiProfiles.findById(currentSettings.selectedProfileId)
            val effectiveArgs = if (profile.isCustom) currentSettings.customProfileArgs else profile.args
            val effectiveDoh = DnsProviders.resolveEffectiveUrl(
                currentSettings.dnsProviderId,
                currentSettings.customDohUrl
            )
            VpnStateManager.log("Önce / Sonra (Doğrudan vs OpenDPI) kıyaslama testi başlatıldı...")
            val results = DiagnosticsTester.runBeforeAfterComparison(
                profileArgs = effectiveArgs,
                dohUrl = effectiveDoh,
                onProgress = { _beforeAfterResults.value = it }
            )
            _beforeAfterResults.value = results
            val directOk = results.count { it.directReachable }
            val bypassOk = results.count { it.bypassReachable }
            VpnStateManager.log("Kıyaslama bitti: Doğrudan $directOk/${results.size} -> OpenDPI $bypassOk/${results.size}")
            _isRunningComparison.value = false
        }
    }

    fun exportConfigJson(): String = ConfigSerializer.exportToJson(settings.value)

    fun importConfigJson(raw: String) {
        viewModelScope.launch {
            val parsed = ConfigSerializer.importFromJson(raw)
            parsed.onSuccess { imported ->
                repo.applyImportedSettings(imported)
                VpnStateManager.log("Yapılandırma başarıyla içe aktarıldı.")
                _statusBanner.value = "Yapılandırma içe aktarıldı."
                restartIfConnected()
            }.onFailure { err ->
                _statusBanner.value = "İçe aktarma hatası: ${err.message}"
            }
        }
    }

    fun clearLogs() {
        VpnStateManager.clearLogs()
    }

    fun loadInstalledAppsIfNeeded() {
        if (_installedApps.value.isNotEmpty() || _appsLoading.value) return
        _appsLoading.value = true
        viewModelScope.launch(Dispatchers.IO) {
            val ctx = getApplication<Application>()
            val pm = ctx.packageManager
            val myPkg = ctx.packageName
            val list = runCatching {
                pm.getInstalledApplications(PackageManager.GET_META_DATA)
                    .filter { it.packageName != myPkg }
                    .map { info ->
                        val isSys = (info.flags and ApplicationInfo.FLAG_SYSTEM) != 0
                        val iconBmp = runCatching {
                            drawableToImageBitmap(pm.getApplicationIcon(info), 72)
                        }.getOrNull()
                        InstalledAppItem(
                            packageName = info.packageName,
                            label = pm.getApplicationLabel(info).toString(),
                            isSystem = isSys,
                            icon = iconBmp
                        )
                    }
                    .sortedWith(compareBy<InstalledAppItem> { it.isSystem }.thenBy { it.label.lowercase() })
            }.getOrDefault(emptyList())

            _installedApps.value = list
            _appsLoading.value = false
        }
    }

    fun runLiveAccessTest(customDomain: String = "") {
        if (_isRunningDiagnostics.value) return
        viewModelScope.launch {
            _isRunningDiagnostics.value = true
            val effectiveDoh = DnsProviders.resolveEffectiveUrl(
                settings.value.dnsProviderId,
                settings.value.customDohUrl
            )
            val modeLabel = if (vpnState.value.status == ConnectionStatus.CONNECTED) "OpenDPI üzerinden" else "Doğrudan"
            VpnStateManager.log("Canlı erişim ve ping testi başlatıldı ($modeLabel)...")
            val results = DiagnosticsTester.runLiveAccessTest(
                customDomain = customDomain,
                dohUrlFallback = effectiveDoh,
                onProgress = { _diagnosticResults.value = it }
            )
            _diagnosticResults.value = results
            val okCount = results.count { it.reachable }
            VpnStateManager.log("Canlı test tamamlandı: $okCount/${results.size} hedef erişilebilir ($modeLabel).")
            _isRunningDiagnostics.value = false
        }
    }

    fun runDnsBenchmark() {
        if (_isBenchmarkingDns.value) return
        viewModelScope.launch {
            _isBenchmarkingDns.value = true
            VpnStateManager.log("Şifreli DNS (DoH) hız testi başlatıldı...")
            val results = DiagnosticsTester.benchmarkDnsProviders(settings.value.customDohUrl)
            _dnsBenchmarks.value = results
            val fastest = results.firstOrNull { it.reachable }
            if (fastest != null) {
                VpnStateManager.log("En hızlı DoH DNS: ${fastest.providerName} (${fastest.latencyMs} ms)")
            }
            _isBenchmarkingDns.value = false
        }
    }

    fun setLanShareEnabled(enabled: Boolean) {
        viewModelScope.launch {
            repo.setLanShareEnabled(enabled)
            _localLanIp.value = detectLocalLanIp()
            restartIfConnected()
        }
    }

    fun setAutoAdaptNetwork(enabled: Boolean) {
        viewModelScope.launch {
            repo.setAutoAdaptNetwork(enabled)
        }
    }

    fun runJitterTest() {
        if (_isRunningJitter.value) return
        viewModelScope.launch {
            _isRunningJitter.value = true
            val dohUrl = DnsProviders.resolveEffectiveUrl(settings.value.dnsProviderId, settings.value.customDohUrl)
            val result = DiagnosticsTester.runJitterDiagnostics(dohUrlFallback = dohUrl)
            _jitterResult.value = result
            VpnStateManager.log("Jitter/Kayıp Testi: ${result.verdict}")
            _isRunningJitter.value = false
        }
    }

    private fun detectLocalLanIp(): String? = runCatching {
        val ifaces = java.net.NetworkInterface.getNetworkInterfaces()?.toList().orEmpty()
        for (nif in ifaces) {
            if (!nif.isUp || nif.isLoopback) continue
            for (addr in nif.inetAddresses.toList()) {
                if (addr is java.net.Inet4Address && !addr.isLoopbackAddress) {
                    val host = addr.hostAddress ?: continue
                    if (host.startsWith("192.168.") || host.startsWith("10.") || host.startsWith("172.")) {
                        return@runCatching host
                    }
                }
            }
        }
        null
    }.getOrNull()

    fun runProfileAutoTest() {
        if (_isTestingProfiles.value) return
        viewModelScope.launch {
            val wasConnected = vpnState.value.status == ConnectionStatus.CONNECTED ||
                vpnState.value.status == ConnectionStatus.CONNECTING

            if (wasConnected) {
                OpenDpiVpnService.stop(getApplication())
                delay(450)
            }

            _isTestingProfiles.value = true
            VpnStateManager.log("Otomatik profil testi başlatıldı...")
            val ranked = ProfileTester.testAllProfiles(
                dnsProviderId = settings.value.dnsProviderId,
                customDohUrl = settings.value.customDohUrl,
                onProgress = { progressList -> _testResults.value = progressList }
            )
            _testResults.value = ranked
            _isTestingProfiles.value = false

            val best = ranked.firstOrNull()
            if (best != null && best.passedCount > 0) {
                VpnStateManager.log(
                    "Test tamamlandı! En iyi profil: ${best.profileName} (${best.passedCount}/${best.totalCount}, ${best.averageLatencyMs} ms)"
                )
            } else {
                VpnStateManager.log("Profil testi tamamlandı ancak hiçbir profil yanıt alamadı.", "WARN")
            }

            if (wasConnected) {
                OpenDpiVpnService.start(getApplication())
            }
        }
    }

    private fun drawableToImageBitmap(drawable: Drawable, sizePx: Int): ImageBitmap {
        if (drawable is BitmapDrawable && drawable.bitmap != null) {
            val scaled = Bitmap.createScaledBitmap(drawable.bitmap, sizePx, sizePx, true)
            return scaled.asImageBitmap()
        }
        val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        drawable.setBounds(0, 0, sizePx, sizePx)
        drawable.draw(canvas)
        return bitmap.asImageBitmap()
    }

    private fun restartIfConnected() {
        if (vpnState.value.status == ConnectionStatus.CONNECTED) {
            OpenDpiVpnService.restart(getApplication())
        }
    }
}
