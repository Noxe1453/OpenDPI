package com.opendpi.app.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.opendpi.app.dns.DnsAdBlocker
import com.opendpi.app.model.AccentSkin
import com.opendpi.app.model.AppLanguage
import com.opendpi.app.model.AppSettings
import com.opendpi.app.model.DnsProviders
import com.opendpi.app.model.DpiProfiles
import com.opendpi.app.model.SplitTunnelMode
import com.opendpi.app.model.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "opendpi_settings")

class PreferencesRepository(private val context: Context) {

    private object Keys {
        val SELECTED_PROFILE_ID = stringPreferencesKey("selected_profile_id")
        val SEPARATE_MOBILE_PROFILE = booleanPreferencesKey("separate_mobile_profile")
        val MOBILE_PROFILE_ID = stringPreferencesKey("mobile_profile_id")
        val CUSTOM_PROFILE_ARGS = stringPreferencesKey("custom_profile_args")
        val DOH_ENABLED = booleanPreferencesKey("doh_enabled")
        val HIJACK_ALL_DNS = booleanPreferencesKey("hijack_all_dns")
        val DNS_PROVIDER_ID = stringPreferencesKey("dns_provider_id")
        val CUSTOM_DOH_URL = stringPreferencesKey("custom_doh_url")
        val AD_BLOCK_ENABLED = booleanPreferencesKey("ad_block_enabled")
        val CUSTOM_BLOCKED_DOMAINS = stringSetPreferencesKey("custom_blocked_domains")
        val EXCLUDED_DOMAINS = stringSetPreferencesKey("excluded_domains")
        val SPLIT_TUNNEL_MODE = stringPreferencesKey("split_tunnel_mode")
        val SELECTED_PACKAGES = stringSetPreferencesKey("selected_packages")
        val APP_TRIGGER_ENABLED = booleanPreferencesKey("app_trigger_enabled")
        val APP_TRIGGER_AUTO_STOP = booleanPreferencesKey("app_trigger_auto_stop")
        val APP_TRIGGER_PACKAGES = stringSetPreferencesKey("app_trigger_packages")
        val TRUSTED_WIFI_ENABLED = booleanPreferencesKey("trusted_wifi_enabled")
        val TRUSTED_WIFI_SSIDS = stringSetPreferencesKey("trusted_wifi_ssids")
        val LAN_SHARE_ENABLED = booleanPreferencesKey("lan_share_enabled")
        val AUTO_ADAPT_NETWORK = booleanPreferencesKey("auto_adapt_network")
        val IPV6_ENABLED = booleanPreferencesKey("ipv6_enabled")
        val AUTO_START_ON_BOOT = booleanPreferencesKey("auto_start_on_boot")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val ACCENT_SKIN = stringPreferencesKey("accent_skin")
        val APP_LANGUAGE = stringPreferencesKey("app_language")
        val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
    }

    val settingsFlow: Flow<AppSettings> = context.dataStore.data.map { prefs ->
        val splitMode = runCatching {
            SplitTunnelMode.valueOf(prefs[Keys.SPLIT_TUNNEL_MODE] ?: SplitTunnelMode.ALL_APPS.name)
        }.getOrDefault(SplitTunnelMode.ALL_APPS)

        val themeMode = runCatching {
            ThemeMode.valueOf(prefs[Keys.THEME_MODE] ?: ThemeMode.DARK.name)
        }.getOrDefault(ThemeMode.DARK)

        val accentSkin = runCatching {
            AccentSkin.valueOf(prefs[Keys.ACCENT_SKIN] ?: AccentSkin.EMERALD.name)
        }.getOrDefault(AccentSkin.EMERALD)

        val language = runCatching {
            AppLanguage.valueOf(prefs[Keys.APP_LANGUAGE] ?: AppLanguage.TR.name)
        }.getOrDefault(AppLanguage.TR)

        AppSettings(
            selectedProfileId = prefs[Keys.SELECTED_PROFILE_ID] ?: DpiProfiles.ID_SMART_AUTO,
            separateMobileProfile = prefs[Keys.SEPARATE_MOBILE_PROFILE] ?: false,
            mobileProfileId = prefs[Keys.MOBILE_PROFILE_ID] ?: DpiProfiles.ID_SMART_AUTO,
            customProfileArgs = prefs[Keys.CUSTOM_PROFILE_ARGS] ?: "-r 1+s -o 1 -a 1",
            dohEnabled = prefs[Keys.DOH_ENABLED] ?: true,
            hijackAllDns = prefs[Keys.HIJACK_ALL_DNS] ?: true,
            dnsProviderId = prefs[Keys.DNS_PROVIDER_ID] ?: DnsProviders.ID_CLOUDFLARE,
            customDohUrl = prefs[Keys.CUSTOM_DOH_URL] ?: "",
            adBlockEnabled = prefs[Keys.AD_BLOCK_ENABLED] ?: false,
            customBlockedDomains = prefs[Keys.CUSTOM_BLOCKED_DOMAINS] ?: emptySet(),
            excludedDomains = prefs[Keys.EXCLUDED_DOMAINS] ?: AppSettings.DEFAULT_EXCLUDED_DOMAINS,
            splitTunnelMode = splitMode,
            selectedPackages = prefs[Keys.SELECTED_PACKAGES] ?: emptySet(),
            appTriggerEnabled = prefs[Keys.APP_TRIGGER_ENABLED] ?: false,
            appTriggerAutoStop = prefs[Keys.APP_TRIGGER_AUTO_STOP] ?: false,
            appTriggerPackages = prefs[Keys.APP_TRIGGER_PACKAGES] ?: emptySet(),
            trustedWifiEnabled = prefs[Keys.TRUSTED_WIFI_ENABLED] ?: false,
            trustedWifiSsids = prefs[Keys.TRUSTED_WIFI_SSIDS] ?: emptySet(),
            lanShareEnabled = prefs[Keys.LAN_SHARE_ENABLED] ?: false,
            autoAdaptNetwork = prefs[Keys.AUTO_ADAPT_NETWORK] ?: false,
            ipv6Enabled = prefs[Keys.IPV6_ENABLED] ?: false,
            autoStartOnBoot = prefs[Keys.AUTO_START_ON_BOOT] ?: false,
            themeMode = themeMode,
            accentSkin = accentSkin,
            appLanguage = language,
            onboardingCompleted = prefs[Keys.ONBOARDING_COMPLETED] ?: false
        )
    }

    suspend fun getCurrentSettings(): AppSettings = settingsFlow.first()

    suspend fun setSelectedProfile(profileId: String) {
        context.dataStore.edit { it[Keys.SELECTED_PROFILE_ID] = profileId }
    }

    suspend fun setSeparateMobileProfile(enabled: Boolean) {
        context.dataStore.edit { it[Keys.SEPARATE_MOBILE_PROFILE] = enabled }
    }

    suspend fun setMobileProfile(profileId: String) {
        context.dataStore.edit { it[Keys.MOBILE_PROFILE_ID] = profileId }
    }

    suspend fun setCustomProfileArgs(args: String) {
        context.dataStore.edit { it[Keys.CUSTOM_PROFILE_ARGS] = args }
    }

    suspend fun setDohEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.DOH_ENABLED] = enabled }
    }

    suspend fun setHijackAllDns(enabled: Boolean) {
        context.dataStore.edit { it[Keys.HIJACK_ALL_DNS] = enabled }
    }

    suspend fun setDnsProvider(providerId: String) {
        context.dataStore.edit { it[Keys.DNS_PROVIDER_ID] = providerId }
    }

    suspend fun setCustomDohUrl(url: String) {
        context.dataStore.edit { it[Keys.CUSTOM_DOH_URL] = url }
    }

    suspend fun setAdBlockEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.AD_BLOCK_ENABLED] = enabled }
    }

    suspend fun addExcludedDomain(rawDomain: String): Boolean {
        val norm = DnsAdBlocker.normalizeDomain(rawDomain) ?: return false
        context.dataStore.edit { prefs ->
            val current = (prefs[Keys.EXCLUDED_DOMAINS] ?: AppSettings.DEFAULT_EXCLUDED_DOMAINS).toMutableSet()
            current.add(norm)
            prefs[Keys.EXCLUDED_DOMAINS] = current
        }
        return true
    }

    suspend fun removeExcludedDomain(domain: String) {
        context.dataStore.edit { prefs ->
            val current = (prefs[Keys.EXCLUDED_DOMAINS] ?: AppSettings.DEFAULT_EXCLUDED_DOMAINS).toMutableSet()
            current.remove(domain)
            prefs[Keys.EXCLUDED_DOMAINS] = current
        }
    }

    suspend fun addCustomBlockedDomain(rawDomain: String): Boolean {
        val norm = DnsAdBlocker.normalizeDomain(rawDomain) ?: return false
        context.dataStore.edit { prefs ->
            val current = (prefs[Keys.CUSTOM_BLOCKED_DOMAINS] ?: emptySet()).toMutableSet()
            current.add(norm)
            prefs[Keys.CUSTOM_BLOCKED_DOMAINS] = current
        }
        return true
    }

    suspend fun removeCustomBlockedDomain(domain: String) {
        context.dataStore.edit { prefs ->
            val current = (prefs[Keys.CUSTOM_BLOCKED_DOMAINS] ?: emptySet()).toMutableSet()
            current.remove(domain)
            prefs[Keys.CUSTOM_BLOCKED_DOMAINS] = current
        }
    }

    suspend fun setSplitTunnelMode(mode: SplitTunnelMode) {
        context.dataStore.edit { it[Keys.SPLIT_TUNNEL_MODE] = mode.name }
    }

    suspend fun togglePackageSelection(packageName: String) {
        context.dataStore.edit { prefs ->
            val current = prefs[Keys.SELECTED_PACKAGES]?.toMutableSet() ?: mutableSetOf()
            if (!current.add(packageName)) {
                current.remove(packageName)
            }
            prefs[Keys.SELECTED_PACKAGES] = current
        }
    }

    suspend fun setSelectedPackages(packages: Set<String>) {
        context.dataStore.edit { it[Keys.SELECTED_PACKAGES] = packages }
    }

    suspend fun setAppTriggerEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.APP_TRIGGER_ENABLED] = enabled }
    }

    suspend fun setAppTriggerAutoStop(enabled: Boolean) {
        context.dataStore.edit { it[Keys.APP_TRIGGER_AUTO_STOP] = enabled }
    }

    suspend fun toggleAppTriggerPackage(packageName: String) {
        context.dataStore.edit { prefs ->
            val current = prefs[Keys.APP_TRIGGER_PACKAGES]?.toMutableSet() ?: mutableSetOf()
            if (!current.add(packageName)) {
                current.remove(packageName)
            }
            prefs[Keys.APP_TRIGGER_PACKAGES] = current
        }
    }

    suspend fun setAppTriggerPackages(packages: Set<String>) {
        context.dataStore.edit { it[Keys.APP_TRIGGER_PACKAGES] = packages }
    }

    suspend fun setTrustedWifiEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.TRUSTED_WIFI_ENABLED] = enabled }
    }

    suspend fun addTrustedWifiSsid(rawSsid: String): Boolean {
        val norm = com.opendpi.app.vpn.WifiSsidHelper.normalizeSsid(rawSsid) ?: return false
        context.dataStore.edit { prefs ->
            val current = (prefs[Keys.TRUSTED_WIFI_SSIDS] ?: emptySet()).toMutableSet()
            current.add(norm)
            prefs[Keys.TRUSTED_WIFI_SSIDS] = current
        }
        return true
    }

    suspend fun removeTrustedWifiSsid(ssid: String) {
        context.dataStore.edit { prefs ->
            val current = (prefs[Keys.TRUSTED_WIFI_SSIDS] ?: emptySet()).toMutableSet()
            current.remove(ssid)
            prefs[Keys.TRUSTED_WIFI_SSIDS] = current
        }
    }

    suspend fun setLanShareEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.LAN_SHARE_ENABLED] = enabled }
    }

    suspend fun setAutoAdaptNetwork(enabled: Boolean) {
        context.dataStore.edit { it[Keys.AUTO_ADAPT_NETWORK] = enabled }
    }

    suspend fun setIpv6Enabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.IPV6_ENABLED] = enabled }
    }

    suspend fun setAutoStartOnBoot(enabled: Boolean) {
        context.dataStore.edit { it[Keys.AUTO_START_ON_BOOT] = enabled }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.dataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setAccentSkin(skin: AccentSkin) {
        context.dataStore.edit { it[Keys.ACCENT_SKIN] = skin.name }
    }

    suspend fun setAppLanguage(language: AppLanguage) {
        context.dataStore.edit { it[Keys.APP_LANGUAGE] = language.name }
    }

    suspend fun setOnboardingCompleted(completed: Boolean) {
        context.dataStore.edit { it[Keys.ONBOARDING_COMPLETED] = completed }
    }

    suspend fun applyImportedSettings(imported: AppSettings) {
        context.dataStore.edit { prefs ->
            prefs[Keys.SELECTED_PROFILE_ID] = imported.selectedProfileId
            prefs[Keys.SEPARATE_MOBILE_PROFILE] = imported.separateMobileProfile
            prefs[Keys.MOBILE_PROFILE_ID] = imported.mobileProfileId
            prefs[Keys.CUSTOM_PROFILE_ARGS] = imported.customProfileArgs
            prefs[Keys.DOH_ENABLED] = imported.dohEnabled
            prefs[Keys.HIJACK_ALL_DNS] = imported.hijackAllDns
            prefs[Keys.DNS_PROVIDER_ID] = imported.dnsProviderId
            prefs[Keys.CUSTOM_DOH_URL] = imported.customDohUrl
            prefs[Keys.AD_BLOCK_ENABLED] = imported.adBlockEnabled
            prefs[Keys.CUSTOM_BLOCKED_DOMAINS] = imported.customBlockedDomains
            prefs[Keys.EXCLUDED_DOMAINS] = imported.excludedDomains
            prefs[Keys.SPLIT_TUNNEL_MODE] = imported.splitTunnelMode.name
            prefs[Keys.SELECTED_PACKAGES] = imported.selectedPackages
            prefs[Keys.IPV6_ENABLED] = imported.ipv6Enabled
            prefs[Keys.LAN_SHARE_ENABLED] = imported.lanShareEnabled
            prefs[Keys.AUTO_ADAPT_NETWORK] = imported.autoAdaptNetwork
            prefs[Keys.AUTO_START_ON_BOOT] = imported.autoStartOnBoot
            prefs[Keys.THEME_MODE] = imported.themeMode.name
            prefs[Keys.ACCENT_SKIN] = imported.accentSkin.name
            prefs[Keys.APP_LANGUAGE] = imported.appLanguage.name
        }
    }
}
