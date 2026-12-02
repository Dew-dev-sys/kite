package com.example.browser

import java.io.ByteArrayInputStream
import android.webkit.WebResourceResponse

object TrackerBlocker {
    private val trackerDomains: HashSet<String> = hashSetOf(
        "doubleclick.net",
        "googlesyndication.com",
        "google-analytics.com",
        "googletagmanager.com",
        "googleadservices.com",
        "adservice.google.com",
        "pagead2.googlesyndication.com",
        "connect.facebook.net",
        "pixel.facebook.com",
        "an.facebook.com",
        "adnxs.com",
        "scorecardresearch.com",
        "taboola.com",
        "outbrain.com",
        "criteo.com",
        "criteo.net",
        "pubmatic.com",
        "rubiconproject.com",
        "openx.net",
        "adsrvr.org",
        "quantserve.com",
        "hotjar.com",
        "segment.io",
        "segment.com",
        "mixpanel.com",
        "amplitude.com",
        "chartbeat.com",
        "omtrdc.net",
        "demdex.net",
        "bluekai.com",
        "moatads.com",
        "casalemedia.com",
        "amazon-adsystem.com",
        "analytics.tiktok.com",
        "bat.bing.com",
        "ads.yahoo.com",
        "branch.io",
        "app.link",
        "appsflyer.com",
        "adjust.com",
        "newrelic.com",
        "nr-data.net",
        "sentry.io",
        "clarity.ms",
        "media.net",
        "sharethrough.com",
        "33across.com",
        "smartadserver.com"
    )

    fun isTrackerHost(host: String?): Boolean {
        if (host.isNullOrBlank()) return false
        var current = host.lowercase().trimEnd('.')
        while (current.isNotEmpty()) {
            if (trackerDomains.contains(current)) return true
            val dotIndex = current.indexOf('.')
            if (dotIndex < 0) break
            current = current.substring(dotIndex + 1)
        }
        return false
    }

    fun emptyResponse(): WebResourceResponse =
        WebResourceResponse("text/plain", "utf-8", ByteArrayInputStream(ByteArray(0)))
}
