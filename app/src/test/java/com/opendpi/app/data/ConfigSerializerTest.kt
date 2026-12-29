package com.opendpi.app.data

import com.opendpi.app.model.AccentSkin
import com.opendpi.app.model.AppLanguage
import com.opendpi.app.model.AppSettings
import com.opendpi.app.model.DnsProviders
import com.opendpi.app.model.DpiProfiles
import com.opendpi.app.model.SplitTunnelMode
import com.opendpi.app.model.ThemeMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ConfigSerializerTest {

    @Test
    fun roundTripPreservesAllSettings() {
        val original = AppSettings(
            selectedProfileId = DpiProfiles.ID_SUPERONLINE,
            separateMobileProfile = true,
            mobileProfileId = DpiProfiles.ID_GAMING_LOW_PING,
            customProfileArgs = """-o 1 -n "www.google.com" -r 1+s""",
            dohEnabled = true,
            hijackAllDns = false,
            dnsProviderId = DnsProviders.ID_CUSTOM,
            customDohUrl = "https://dns.nextdns.io/abc123",
            adBlockEnabled = true,
            customBlockedDomains = setOf("ads.test.com", "tracker.example.org"),
            excludedDomains = setOf("turkiye.gov.tr", "banka.com.tr"),
            splitTunnelMode = SplitTunnelMode.INCLUDE_SELECTED,
            selectedPackages = setOf("com.discord", "com.roblox.client"),
            ipv6Enabled = true,
            autoStartOnBoot = true,
            themeMode = ThemeMode.LIGHT,
            accentSkin = AccentSkin.COBALT,
            appLanguage = AppLanguage.EN
        )

        val json = ConfigSerializer.exportToJson(original)
        val parsed = ConfigSerializer.importFromJson(json)
        assertTrue(parsed.isSuccess)
        assertEquals(original, parsed.getOrThrow())
    }

    @Test
    fun rejectsMalformedJson() {
        val result = ConfigSerializer.importFromJson("not-json")
        assertTrue(result.isFailure)
    }

    @Test
    fun rejectsUnsupportedFormat() {
        val result = ConfigSerializer.importFromJson("""{"format": "other-app-v2"}""")
        assertTrue(result.isFailure)
    }

    @Test
    fun unknownProfileFallsBackSafely() {
        val result = ConfigSerializer.importFromJson(
            """{"format":"opendpi-config-v1","selectedProfileId":"deleted_profile","dnsProviderId":"nonexistent"}"""
        )
        assertTrue(result.isSuccess)
        val settings = result.getOrThrow()
        assertEquals(DpiProfiles.ID_SMART_AUTO, settings.selectedProfileId)
        assertEquals(DnsProviders.ID_CLOUDFLARE, settings.dnsProviderId)
    }
}
