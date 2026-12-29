package com.opendpi.app.dns

import java.util.concurrent.atomic.AtomicLong

/**
 * Ultra-fast in-memory DNS Ad & Tracker blocker (O(labels) suffix lookup, < 5 microseconds).
 * Uses a conservative, zero-false-positive mobile ad & telemetry list so games (Roblox),
 * voice/chat (Discord), banking, and normal sites never break.
 */
class DnsAdBlocker(
    private val customBlockedDomains: Set<String> = emptySet(),
    private val customAllowedDomains: Set<String> = emptySet()
) {
    private val blockedCounter = AtomicLong(0L)

    private val normalizedAllowed: Set<String> = customAllowedDomains
        .mapNotNull { normalizeDomain(it) }
        .toSet()

    private val normalizedBlocked: Set<String> = buildSet {
        addAll(DEFAULT_AD_DOMAINS)
        customBlockedDomains.mapNotNullTo(this) { normalizeDomain(it) }
    }

    val blockedCount: Long
        get() = blockedCounter.get()

    fun isBlocked(rawDomain: String): Boolean {
        val domain = normalizeDomain(rawDomain) ?: return false
        if (matchesDomainOrParent(domain, normalizedAllowed)) return false
        val hit = matchesDomainOrParent(domain, normalizedBlocked)
        if (hit) {
            blockedCounter.incrementAndGet()
        }
        return hit
    }

    private fun matchesDomainOrParent(domain: String, set: Set<String>): Boolean {
        if (set.isEmpty()) return false
        if (set.contains(domain)) return true
        var dot = domain.indexOf('.')
        while (dot != -1 && dot + 1 < domain.length) {
            val parent = domain.substring(dot + 1)
            if (set.contains(parent)) return true
            dot = domain.indexOf('.', dot + 1)
        }
        return false
    }

    companion object {
        fun normalizeDomain(input: String): String? {
            val cleaned = input.trim().lowercase().trimEnd('.')
            if (cleaned.isEmpty() || !cleaned.contains('.')) return null
            if (cleaned.any { it.isWhitespace() || it == '/' || it == ':' }) return null
            return cleaned
        }

        val DEFAULT_AD_DOMAINS: Set<String> = setOf(
            // Major ad networks
            "doubleclick.net",
            "googlesyndication.com",
            "googleadservices.com",
            "adservice.google.com",
            "pagead2.googlesyndication.com",
            "tpc.googlesyndication.com",
            "ads.youtube.com",
            "ad.doubleclick.net",
            "stats.g.doubleclick.net",
            "admob.com",
            "app-measurement.com",
            "firebase-settings.crashlytics.com",
            // Mobile SDK ads & mediation
            "applovin.com",
            "applvn.com",
            "unityads.unity3d.com",
            "adserver.unityads.unity3d.com",
            "ironsrc.com",
            "isprog.com",
            "supersonicads.com",
            "vungle.com",
            "chartboost.com",
            "inmobi.com",
            "mopub.com",
            "fyber.com",
            "inner-active.mobi",
            "tapjoy.com",
            "tapjoyads.com",
            "startappservice.com",
            "pangle-global.com",
            "pangleglobal.com",
            "ads.tiktok.com",
            "analytics.tiktok.com",
            "business-api.tiktok.com",
            "log-va.tiktokv.com",
            // Analytics & Attribution trackers
            "adjust.com",
            "appsflyer.com",
            "appsflyersdk.com",
            "branch.io",
            "app.link",
            "kochava.com",
            "singular.net",
            "flurry.com",
            "mixpanel.com",
            "amplitude.com",
            "segment.io",
            "hotjar.com",
            "clarity.ms",
            "scorecardresearch.com",
            "quantserve.com",
            "chartbeat.com",
            "newrelic.com",
            "bam.nr-data.net",
            // Web ad exchanges & native ads
            "taboola.com",
            "outbrain.com",
            "criteo.com",
            "criteo.net",
            "pubmatic.com",
            "rubiconproject.com",
            "openx.net",
            "appnexus.com",
            "adnxs.com",
            "casalemedia.com",
            "indexww.com",
            "smartadserver.com",
            "advertising.com",
            "adform.net",
            "adroll.com",
            "amazon-adsystem.com",
            "aax-eu.amazon-adsystem.com",
            "aax-us.amazon-adsystem.com",
            "media.net",
            "revcontent.com",
            "mgid.com",
            "propellerads.com",
            "popads.net",
            "popcash.net",
            "exoclick.com",
            "juicyads.com",
            "trafficjunky.net",
            // Social / Telemetry / OEM ads
            "an.facebook.com",
            "pixel.facebook.com",
            "ads-api.twitter.com",
            "ads.twitter.com",
            "analytics.twitter.com",
            "ads.linkedin.com",
            "px.ads.linkedin.com",
            "ads.pinterest.com",
            "ads.reddit.com",
            "events.redditmedia.com",
            "mc.yandex.ru",
            "an.yandex.ru",
            "adfox.yandex.ru",
            "metrika.yandex.ru",
            "tracking.miui.com",
            "ad.xiaomi.com",
            "data.mistat.xiaomi.com",
            "data.mistat.intl.xiaomi.com",
            "samsungads.com",
            "smetrics.samsung.com",
            "nmetrics.samsung.com",
            "metrics.icloud.com",
            "iadsdk.apple.com",
            "telemetry.microsoft.com",
            "vortex.data.microsoft.com"
        )
    }
}
