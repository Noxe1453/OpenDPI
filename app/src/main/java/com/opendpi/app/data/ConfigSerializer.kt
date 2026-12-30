package com.opendpi.app.data

import com.opendpi.app.model.AccentSkin
import com.opendpi.app.model.AppLanguage
import com.opendpi.app.model.AppSettings
import com.opendpi.app.model.DnsProviders
import com.opendpi.app.model.DpiProfiles
import com.opendpi.app.model.SplitTunnelMode
import com.opendpi.app.model.ThemeMode

/**
 * Dependency-free, pure-Kotlin JSON export/import serializer for sharing OpenDPI configs.
 * Backward compatible with opendpi-config-v1 and v1.2 fields.
 */
object ConfigSerializer {

    fun exportToJson(settings: AppSettings): String {
        val sb = StringBuilder()
        sb.appendLine("{")
        sb.appendLine("""  "format": "opendpi-config-v1",""")
        sb.appendLine("""  "selectedProfileId": "${escape(settings.selectedProfileId)}",""")
        sb.appendLine("""  "separateMobileProfile": ${settings.separateMobileProfile},""")
        sb.appendLine("""  "mobileProfileId": "${escape(settings.mobileProfileId)}",""")
        sb.appendLine("""  "customProfileArgs": "${escape(settings.customProfileArgs)}",""")
        sb.appendLine("""  "dohEnabled": ${settings.dohEnabled},""")
        sb.appendLine("""  "hijackAllDns": ${settings.hijackAllDns},""")
        sb.appendLine("""  "dnsProviderId": "${escape(settings.dnsProviderId)}",""")
        sb.appendLine("""  "customDohUrl": "${escape(settings.customDohUrl)}",""")
        sb.appendLine("""  "adBlockEnabled": ${settings.adBlockEnabled},""")
        sb.appendLine("""  "customBlockedDomains": [${formatArray(settings.customBlockedDomains)}],""")
        sb.appendLine("""  "excludedDomains": [${formatArray(settings.excludedDomains)}],""")
        sb.appendLine("""  "splitTunnelMode": "${settings.splitTunnelMode.name}",""")
        sb.appendLine("""  "selectedPackages": [${formatArray(settings.selectedPackages)}],""")
        sb.appendLine("""  "ipv6Enabled": ${settings.ipv6Enabled},""")
        sb.appendLine("""  "lanShareEnabled": ${settings.lanShareEnabled},""")
        sb.appendLine("""  "autoAdaptNetwork": ${settings.autoAdaptNetwork},""")
        sb.appendLine("""  "autoStartOnBoot": ${settings.autoStartOnBoot},""")
        sb.appendLine("""  "themeMode": "${settings.themeMode.name}",""")
        sb.appendLine("""  "accentSkin": "${settings.accentSkin.name}",""")
        sb.appendLine("""  "appLanguage": "${settings.appLanguage.name}"""")
        sb.append("}")
        return sb.toString()
    }

    /**
     * Compact single-line JSON optimized for low-density, fast-scanning QR codes.
     */
    fun exportCompactJson(settings: AppSettings): String {
        val parts = listOf(
            """"format":"opendpi-config-v1"""",
            """"selectedProfileId":"${escape(settings.selectedProfileId)}"""",
            """"dnsProviderId":"${escape(settings.dnsProviderId)}"""",
            """"dohEnabled":${settings.dohEnabled}""",
            """"hijackAllDns":${settings.hijackAllDns}""",
            """"adBlockEnabled":${settings.adBlockEnabled}""",
            """"customProfileArgs":"${escape(settings.customProfileArgs)}"""",
            """"customDohUrl":"${escape(settings.customDohUrl)}"""",
            """"excludedDomains":[${formatArray(settings.excludedDomains)}]""",
            """"accentSkin":"${settings.accentSkin.name}""""
        )
        return "{${parts.joinToString(",")}}"
    }

    fun importFromJson(json: String): Result<AppSettings> = runCatching {
        val trimmed = json.trim()
        require(trimmed.startsWith("{") && trimmed.endsWith("}")) {
            "Geçersiz JSON biçimi."
        }
        val format = extractString(trimmed, "format")
        require(format == null || format.startsWith("opendpi-config")) {
            "Desteklenmeyen yapılandırma biçimi: $format"
        }

        val profileId = extractString(trimmed, "selectedProfileId")
            ?.takeIf { id -> DpiProfiles.presets.any { it.id == id } }
            ?: DpiProfiles.ID_SMART_AUTO

        val mobileProfileId = extractString(trimmed, "mobileProfileId")
            ?.takeIf { id -> DpiProfiles.presets.any { it.id == id } }
            ?: DpiProfiles.ID_SMART_AUTO

        val dnsProviderId = extractString(trimmed, "dnsProviderId")
            ?.takeIf { id -> DnsProviders.all.any { it.id == id } }
            ?: DnsProviders.ID_CLOUDFLARE

        val splitMode = extractString(trimmed, "splitTunnelMode")
            ?.let { runCatching { SplitTunnelMode.valueOf(it) }.getOrNull() }
            ?: SplitTunnelMode.ALL_APPS

        val themeMode = extractString(trimmed, "themeMode")
            ?.let { runCatching { ThemeMode.valueOf(it) }.getOrNull() }
            ?: ThemeMode.DARK

        val accentSkin = extractString(trimmed, "accentSkin")
            ?.let { raw ->
                when (raw.uppercase()) {
                    "ELECTRIC_BLUE", "COBALT" -> AccentSkin.COBALT
                    "HYPER_VIOLET", "VIOLET" -> AccentSkin.VIOLET
                    "SOLAR_AMBER", "AMBER" -> AccentSkin.AMBER
                    "TITANIUM", "CRIMSON_PULSE" -> AccentSkin.TITANIUM
                    else -> runCatching { AccentSkin.valueOf(raw) }.getOrNull()
                }
            }
            ?: AccentSkin.EMERALD

        val appLanguage = extractString(trimmed, "appLanguage")
            ?.let { runCatching { AppLanguage.valueOf(it) }.getOrNull() }
            ?: AppLanguage.TR

        val excludedDomains = extractStringArrayOrNull(trimmed, "excludedDomains")
            ?: AppSettings.DEFAULT_EXCLUDED_DOMAINS

        AppSettings(
            selectedProfileId = profileId,
            separateMobileProfile = extractBoolean(trimmed, "separateMobileProfile") ?: false,
            mobileProfileId = mobileProfileId,
            customProfileArgs = extractString(trimmed, "customProfileArgs") ?: "-r 1+s -o 1 -a 1",
            dohEnabled = extractBoolean(trimmed, "dohEnabled") ?: true,
            hijackAllDns = extractBoolean(trimmed, "hijackAllDns") ?: true,
            dnsProviderId = dnsProviderId,
            customDohUrl = extractString(trimmed, "customDohUrl") ?: "",
            adBlockEnabled = extractBoolean(trimmed, "adBlockEnabled") ?: false,
            customBlockedDomains = extractStringArrayOrNull(trimmed, "customBlockedDomains") ?: emptySet(),
            excludedDomains = excludedDomains,
            splitTunnelMode = splitMode,
            selectedPackages = extractStringArrayOrNull(trimmed, "selectedPackages") ?: emptySet(),
            ipv6Enabled = extractBoolean(trimmed, "ipv6Enabled") ?: false,
            lanShareEnabled = extractBoolean(trimmed, "lanShareEnabled") ?: false,
            autoAdaptNetwork = extractBoolean(trimmed, "autoAdaptNetwork") ?: false,
            autoStartOnBoot = extractBoolean(trimmed, "autoStartOnBoot") ?: false,
            themeMode = themeMode,
            accentSkin = accentSkin,
            appLanguage = appLanguage
        )
    }

    private fun formatArray(values: Set<String>): String =
        values.sorted().joinToString(", ") { "\"${escape(it)}\"" }

    private fun escape(value: String): String = buildString {
        for (c in value) {
            when (c) {
                '\\' -> append("\\\\")
                '"' -> append("\\\"")
                '\n' -> append("\\n")
                '\r' -> append("\\r")
                '\t' -> append("\\t")
                else -> append(c)
            }
        }
    }

    private fun unescape(value: String): String = buildString {
        var i = 0
        while (i < value.length) {
            val c = value[i]
            if (c == '\\' && i + 1 < value.length) {
                i++
                when (value[i]) {
                    '\\' -> append('\\')
                    '"' -> append('"')
                    'n' -> append('\n')
                    'r' -> append('\r')
                    't' -> append('\t')
                    else -> append(value[i])
                }
            } else {
                append(c)
            }
            i++
        }
    }

    private fun extractString(json: String, key: String): String? {
        val regex = Regex(""""$key"\s*:\s*"((?:[^"\\]|\\.)*)"""")
        val match = regex.find(json) ?: return null
        return unescape(match.groupValues[1])
    }

    private fun extractBoolean(json: String, key: String): Boolean? {
        val regex = Regex(""""$key"\s*:\s*(true|false)""")
        val match = regex.find(json) ?: return null
        return match.groupValues[1].toBooleanStrict()
    }

    private fun extractStringArrayOrNull(json: String, key: String): Set<String>? {
        val regex = Regex(""""$key"\s*:\s*\[([^\]]*)\]""")
        val match = regex.find(json) ?: return null
        val inner = match.groupValues[1]
        val itemRegex = Regex(""""((?:[^"\\]|\\.)*)"""")
        return itemRegex.findAll(inner).map { unescape(it.groupValues[1]) }.toSet()
    }
}
