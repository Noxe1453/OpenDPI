package com.opendpi.app.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.opendpi.app.model.AppSettings
import com.opendpi.app.model.DnsProviders
import com.opendpi.app.model.DpiProfiles
import com.opendpi.app.model.SplitTunnelMode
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
        val SPLIT_TUNNEL_MODE = stringPreferencesKey("split_tunnel_mode")
        val SELECTED_PACKAGES = stringSetPreferencesKey("selected_packages")
        val IPV6_ENABLED = booleanPreferencesKey("ipv6_enabled")
        val AUTO_START_ON_BOOT = booleanPreferencesKey("auto_start_on_boot")
    }

    val settingsFlow: Flow<AppSettings> = context.dataStore.data.map { prefs ->
        val splitMode = runCatching {
            SplitTunnelMode.valueOf(
                prefs[Keys.SPLIT_TUNNEL_MODE] ?: SplitTunnelMode.ALL_APPS.name
            )
        }.getOrDefault(SplitTunnelMode.ALL_APPS)

        AppSettings(
            selectedProfileId = prefs[Keys.SELECTED_PROFILE_ID] ?: DpiProfiles.ID_SMART_AUTO,
            separateMobileProfile = prefs[Keys.SEPARATE_MOBILE_PROFILE] ?: false,
            mobileProfileId = prefs[Keys.MOBILE_PROFILE_ID] ?: DpiProfiles.ID_TURK_TELEKOM,
            customProfileArgs = prefs[Keys.CUSTOM_PROFILE_ARGS] ?: "-r 1+s -o 1 -a 1",
            dohEnabled = prefs[Keys.DOH_ENABLED] ?: true,
            hijackAllDns = prefs[Keys.HIJACK_ALL_DNS] ?: true,
            dnsProviderId = prefs[Keys.DNS_PROVIDER_ID] ?: DnsProviders.ID_CLOUDFLARE,
            customDohUrl = prefs[Keys.CUSTOM_DOH_URL] ?: "",
            splitTunnelMode = splitMode,
            selectedPackages = prefs[Keys.SELECTED_PACKAGES] ?: emptySet(),
            ipv6Enabled = prefs[Keys.IPV6_ENABLED] ?: false,
            autoStartOnBoot = prefs[Keys.AUTO_START_ON_BOOT] ?: false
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

    suspend fun setIpv6Enabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.IPV6_ENABLED] = enabled }
    }

    suspend fun setAutoStartOnBoot(enabled: Boolean) {
        context.dataStore.edit { it[Keys.AUTO_START_ON_BOOT] = enabled }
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
            prefs[Keys.SPLIT_TUNNEL_MODE] = imported.splitTunnelMode.name
            prefs[Keys.SELECTED_PACKAGES] = imported.selectedPackages
            prefs[Keys.IPV6_ENABLED] = imported.ipv6Enabled
            prefs[Keys.AUTO_START_ON_BOOT] = imported.autoStartOnBoot
        }
    }
}
