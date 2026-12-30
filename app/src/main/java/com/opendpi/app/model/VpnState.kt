package com.opendpi.app.model

enum class ConnectionStatus {
    DISCONNECTED,
    CONNECTING,
    CONNECTED,
    STOPPING,
    ERROR
}

enum class SplitTunnelMode {
    ALL_APPS,
    EXCLUDE_SELECTED,
    INCLUDE_SELECTED
}

enum class NetworkKind(val label: String) {
    WIFI("Wi-Fi"),
    CELLULAR("Mobil Veri"),
    OTHER("Ağ")
}

enum class ThemeMode {
    DARK,
    LIGHT,
    SYSTEM
}

enum class AppLanguage {
    TR,
    EN
}

enum class AccentSkin(val labelTr: String, val labelEn: String) {
    EMERALD("Zümrüt", "Emerald"),
    COBALT("Kobalt", "Cobalt"),
    VIOLET("Mor", "Violet"),
    AMBER("Kehribar", "Amber"),
    TITANIUM("Titanyum", "Titanium")
}

data class TrafficStats(
    val txPackets: Long = 0L,
    val txBytes: Long = 0L,
    val rxPackets: Long = 0L,
    val rxBytes: Long = 0L,
    val txBytesPerSec: Long = 0L,
    val rxBytesPerSec: Long = 0L
)

data class LogEntry(
    val timestamp: String,
    val level: String,
    val message: String
)

enum class DnsQueryOutcome {
    ALLOWED,
    CACHED,
    BLOCKED,
    FAILED
}

data class DnsQueryLog(
    val timestamp: String,
    val domain: String,
    val outcome: DnsQueryOutcome,
    val latencyMs: Long
)

data class ProfileTestResult(
    val profileId: String,
    val profileName: String,
    val passedCount: Int,
    val totalCount: Int,
    val averageLatencyMs: Long,
    val isTesting: Boolean = false
)

data class DiagnosticTargetResult(
    val name: String,
    val url: String,
    val reachable: Boolean,
    val latencyMs: Long,
    val httpCode: Int = 0,
    val viaOpenDpi: Boolean = false,
    val isTesting: Boolean = false
)

data class BeforeAfterTargetResult(
    val name: String,
    val url: String,
    val directReachable: Boolean,
    val directLatencyMs: Long,
    val bypassReachable: Boolean,
    val bypassLatencyMs: Long,
    val isTesting: Boolean = false
)

data class DnsBenchmarkResult(
    val providerId: String,
    val providerName: String,
    val dohUrl: String,
    val reachable: Boolean,
    val latencyMs: Long
)

data class JitterMetric(
    val minMs: Long,
    val avgMs: Long,
    val maxMs: Long,
    val jitterMs: Long,
    val lossPercent: Int
)

data class JitterDiagnosticsResult(
    val directIsp: JitterMetric,
    val openDpiDiscord: JitterMetric?,
    val verdict: String,
    val status: String
)

data class AppSettings(
    val selectedProfileId: String = DpiProfiles.ID_SMART_AUTO,
    val separateMobileProfile: Boolean = false,
    val mobileProfileId: String = DpiProfiles.ID_SMART_AUTO,
    val customProfileArgs: String = "-r 1+s -o 1 -a 1",
    val dohEnabled: Boolean = true,
    val hijackAllDns: Boolean = true,
    val dnsProviderId: String = DnsProviders.ID_CLOUDFLARE,
    val customDohUrl: String = "",
    val adBlockEnabled: Boolean = false,
    val customBlockedDomains: Set<String> = emptySet(),
    val excludedDomains: Set<String> = DEFAULT_EXCLUDED_DOMAINS,
    val splitTunnelMode: SplitTunnelMode = SplitTunnelMode.ALL_APPS,
    val selectedPackages: Set<String> = emptySet(),
    val appTriggerEnabled: Boolean = false,
    val appTriggerAutoStop: Boolean = false,
    val appTriggerPackages: Set<String> = emptySet(),
    val trustedWifiEnabled: Boolean = false,
    val trustedWifiSsids: Set<String> = emptySet(),
    val lanShareEnabled: Boolean = false,
    val autoAdaptNetwork: Boolean = false,
    val ipv6Enabled: Boolean = false,
    val autoStartOnBoot: Boolean = false,
    val themeMode: ThemeMode = ThemeMode.DARK,
    val accentSkin: AccentSkin = AccentSkin.EMERALD,
    val appLanguage: AppLanguage = AppLanguage.TR,
    val onboardingCompleted: Boolean = false
) {
    companion object {
        val DEFAULT_EXCLUDED_DOMAINS: Set<String> = setOf(
            "turkiye.gov.tr",
            "giris.turkiye.gov.tr",
            "tiktok.com",
            "tiktokv.com",
            "tiktokcdn.com",
            "instagram.com",
            "cdninstagram.com",
            "fbcdn.net",
            "whatsapp.net",
            "googlevideo.com",
            "ytimg.com",
            "ggpht.com"
        )
    }
}
