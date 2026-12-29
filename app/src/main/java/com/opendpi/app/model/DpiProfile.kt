package com.opendpi.app.model

data class DpiProfile(
    val id: String,
    val name: String,
    val subtitle: String,
    val args: String,
    val isCustom: Boolean = false
)

object DpiProfiles {
    const val ID_SMART_AUTO = "smart_auto"
    const val ID_AUTO_ONLY_BLOCKED = "auto_only_blocked"
    const val ID_GAMING_LOW_PING = "gaming_low_ping"
    const val ID_TURK_TELEKOM = "turk_telekom"
    const val ID_SUPERONLINE = "superonline"
    const val ID_VODAFONE = "vodafone"
    const val ID_LIGHT_FAST = "light_fast"
    const val ID_AGGRESSIVE = "aggressive_fake"
    const val ID_CUSTOM = "custom"

    val presets: List<DpiProfile> = listOf(
        DpiProfile(
            id = ID_SMART_AUTO,
            name = "Otomatik Akıllı (Önerilen • %100 Uyumlu)",
            subtitle = "TikTok/Instagram/Oyun uyumlu TCP SNI bölme + gerekirse kademeli OOB/TLSRec/Fake",
            args = "-s 1+s -M h,d,r -A t,r,s -o 1 -s 1+s -M h,d,r -A t,r,s -r 1+s -o 1 -A t,r,s -d 1 -r 1+s -A t,r,s -f -1 -t 5 -n www.google.com -s 1+s"
        ),
        DpiProfile(
            id = ID_AUTO_ONLY_BLOCKED,
            name = "Sadece Engellilere Uygula (Pasif Akıllı)",
            subtitle = "TikTok, banka ve açık sitelere hiç dokunmaz; yalnızca İSS engelinde devreye girer",
            args = "-T 2 -A t,r,s -s 1+s -M h,d,r -A t,r,s -o 1 -r 1+s -A t,r,s -d 1 -r 1+s"
        ),
        DpiProfile(
            id = ID_GAMING_LOW_PING,
            name = "Oyun & Ultra Düşük Ping (Roblox / Discord)",
            subtitle = "Sıfır UDP müdahalesi + TikTok/oyun uyumlu hafif TCP SNI bölme",
            args = "-s 1+s -M h,r -A t,r,s -o 1 -s 1+s -A t,r,s -r 1+s -o 1"
        ),
        DpiProfile(
            id = ID_TURK_TELEKOM,
            name = "Türk Telekom / Mobil",
            subtitle = "TT Ev İnterneti, TT Mobil, BİMcell, Pttcell için optimize",
            args = "-s 1+s -o 1 -M h,d,r -A t,r,s -r 1+s -d 1 -A t,r,s -f -1 -t 5 -n www.google.com -s 1+s"
        ),
        DpiProfile(
            id = ID_SUPERONLINE,
            name = "Superonline / Turkcell",
            subtitle = "Superonline Fiber ve Turkcell mobil DPI filtresi için (TikTok uyumlu)",
            args = "-s 2+s -M h,d,r -A t,r,s -o 1 -s 2+s -A t,r,s -r 1+s -q 1 -A t,r,s -f -1 -t 4 -n www.google.com -r 1+s"
        ),
        DpiProfile(
            id = ID_VODAFONE,
            name = "Vodafone Ev & Mobil",
            subtitle = "Vodafone sabit ve mobil hatlar için SNI bölme + fallback",
            args = "-s 1+s -M h,d,r -A t,r,s -d 1 -s 1+s -A t,r,s -o 1 -r 1+s"
        ),
        DpiProfile(
            id = ID_LIGHT_FAST,
            name = "Hafif & Ultra Hızlı",
            subtitle = "TurkNet, Kablonet ve hafif DPI uygulayan ağlar için",
            args = "-s 1 -M h,r -A t,r,s -s 1+s -o 1"
        ),
        DpiProfile(
            id = ID_AGGRESSIVE,
            name = "Agresif DPI Bypass",
            subtitle = "Sert engellemeler için Fake TTL + Disorder + DisOOB",
            args = "-f -1 -t 5 -n www.google.com -r 1+s -d 1 -M h,d,r -a 3 -A t,r,s -q 1+s -r 1+s -a 3"
        ),
        DpiProfile(
            id = ID_CUSTOM,
            name = "Özel Profil",
            subtitle = "Kendi ByeDPI / ciadpi parametrelerini kullan",
            args = "-s 1+s -o 1",
            isCustom = true
        )
    )

    fun findById(id: String): DpiProfile =
        presets.firstOrNull { it.id == id } ?: presets.first()

    /**
     * Parses a CLI argument string into an argv array, supporting single and double quotes.
     */
    fun tokenizeArgs(raw: String): List<String> {
        val result = mutableListOf<String>()
        val current = StringBuilder()
        var inSingleQuote = false
        var inDoubleQuote = false
        var i = 0
        while (i < raw.length) {
            val c = raw[i]
            when {
                c == '\'' && !inDoubleQuote -> inSingleQuote = !inSingleQuote
                c == '"' && !inSingleQuote -> inDoubleQuote = !inDoubleQuote
                c.isWhitespace() && !inSingleQuote && !inDoubleQuote -> {
                    if (current.isNotEmpty()) {
                        result.add(current.toString())
                        current.setLength(0)
                    }
                }
                c == '\\' && inDoubleQuote && i + 1 < raw.length -> {
                    i++
                    current.append(raw[i])
                }
                else -> current.append(c)
            }
            i++
        }
        if (current.isNotEmpty()) {
            result.add(current.toString())
        }
        return result
    }

    /**
     * Builds the full argument array for ciadpi listening on 127.0.0.1:[listenPort].
     */
    fun buildNativeArgs(
        listenHost: String = "127.0.0.1",
        listenPort: Int,
        profileArgs: String,
        maxConnections: Int = 2048,
        bufferSize: Int = 32768,
        awaitIntervalMs: Int = 1,
        excludedDomainsFilePath: String? = null
    ): Array<String> {
        val userTokens = tokenizeArgs(profileArgs)
        val hasCustomAwait = userTokens.any { it == "-z" || it == "--await-int" }
        val base = mutableListOf(
            "-i", listenHost,
            "-p", listenPort.toString(),
            "-c", maxConnections.toString(),
            "-b", bufferSize.toString()
        )
        if (!hasCustomAwait) {
            base.add("-z")
            base.add(awaitIntervalMs.toString())
        }
        // Group 0: Bypass DPI completely for trusted/excluded domains (-H <file> -A n)
        if (!excludedDomainsFilePath.isNullOrBlank()) {
            base.add("-H")
            base.add(excludedDomainsFilePath)
            base.add("-A")
            base.add("n")
        }
        // Filter out conflicting listen host/port flags if user pasted them in custom args
        var idx = 0
        while (idx < userTokens.size) {
            val token = userTokens[idx]
            if (token == "-i" || token == "--ip" || token == "-p" || token == "--port") {
                idx += 2
                continue
            }
            base.add(token)
            idx++
        }
        return base.toTypedArray()
    }
}
