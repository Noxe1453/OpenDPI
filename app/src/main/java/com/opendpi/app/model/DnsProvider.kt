package com.opendpi.app.model

data class DnsProvider(
    val id: String,
    val name: String,
    val subtitle: String,
    val dohUrl: String,
    val fallbackPlainIp: String,
    val isCustom: Boolean = false
)

object DnsProviders {
    const val ID_CLOUDFLARE = "cloudflare"
    const val ID_GOOGLE = "google"
    const val ID_QUAD9 = "quad9"
    const val ID_ADGUARD = "adguard"
    const val ID_CUSTOM = "custom"

    /**
     * Direct IP-based DoH URLs prevent DNS bootstrap loops and eliminate ISP DNS hijacking.
     */
    val all: List<DnsProvider> = listOf(
        DnsProvider(
            id = ID_GOOGLE,
            name = "Google DNS (8.8.8.8) • Oyun Önerilen",
            subtitle = "ECS destekli — Roblox ve oyunları en yakın sunucuya bağlar",
            dohUrl = "https://8.8.8.8/dns-query",
            fallbackPlainIp = "8.8.8.8"
        ),
        DnsProvider(
            id = ID_CLOUDFLARE,
            name = "Cloudflare (1.1.1.1)",
            subtitle = "Yüksek gizlilik (ECS yok, bazı oyunlarda ping artabilir)",
            dohUrl = "https://1.1.1.1/dns-query",
            fallbackPlainIp = "1.1.1.1"
        ),
        DnsProvider(
            id = ID_QUAD9,
            name = "Quad9 (9.9.9.9)",
            subtitle = "Güvenlik ve zararlı site korumalı DoH",
            dohUrl = "https://9.9.9.9/dns-query",
            fallbackPlainIp = "9.9.9.9"
        ),
        DnsProvider(
            id = ID_ADGUARD,
            name = "AdGuard DNS",
            subtitle = "Reklam ve izleyici engellemeli şifreli DoH",
            dohUrl = "https://94.140.14.14/dns-query",
            fallbackPlainIp = "94.140.14.14"
        ),
        DnsProvider(
            id = ID_CUSTOM,
            name = "Özel DoH Sunucusu",
            subtitle = "NextDNS, ControlD, Mullvad veya kendi HTTPS DNS adresin",
            dohUrl = "https://8.8.8.8/dns-query",
            fallbackPlainIp = "8.8.8.8",
            isCustom = true
        )
    )

    fun findById(id: String): DnsProvider =
        all.firstOrNull { it.id == id } ?: all.first()

    fun resolveEffectiveUrl(providerId: String, customUrl: String): String {
        val provider = findById(providerId)
        if (provider.isCustom) {
            val trimmed = customUrl.trim()
            if (trimmed.startsWith("https://", ignoreCase = true)) {
                return trimmed
            }
        }
        return provider.dohUrl
    }
}
