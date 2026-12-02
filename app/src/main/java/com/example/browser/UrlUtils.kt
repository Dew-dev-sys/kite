package com.example.browser

import android.net.Uri
import com.example.data.preferences.SearchEngine
import java.net.URLEncoder

object UrlUtils {
    private val hostLikeRegex = Regex(
        "^(localhost(:\\d+)?|(\\d{1,3}\\.){3}\\d{1,3}(:\\d+)?|([a-zA-Z0-9-]+\\.)+[a-zA-Z]{2,}(:\\d+)?)(/.*)?$"
    )

    fun resolveInputToUrl(rawInput: String, searchEngine: SearchEngine): String {
        val trimmed = rawInput.trim()
        if (trimmed.isEmpty()) return ""

        val lower = trimmed.lowercase()
        if (lower.startsWith("http://") ||
            lower.startsWith("https://") ||
            lower.startsWith("about:") ||
            lower.startsWith("file://")
        ) {
            return trimmed
        }

        if (!trimmed.contains(" ") && hostLikeRegex.matches(trimmed)) {
            val isLocalHost = lower.startsWith("localhost") ||
                lower.startsWith("127.") ||
                lower.startsWith("192.168.") ||
                lower.startsWith("10.")
            val scheme = if (isLocalHost) "http://" else "https://"
            return "$scheme$trimmed"
        }

        val encoded = URLEncoder.encode(trimmed, "UTF-8")
        return searchEngine.queryUrlTemplate.replace("%s", encoded)
    }

    fun extractDisplayHost(url: String): String {
        if (url.isBlank()) return ""
        return try {
            val uri = Uri.parse(url)
            val host = uri.host.orEmpty().removePrefix("www.")
            host.ifBlank { url }
        } catch (_: Exception) {
            url
        }
    }

    fun isSecureUrl(url: String): Boolean = url.startsWith("https://", ignoreCase = true)

    fun isWebUrl(url: String): Boolean =
        url.startsWith("http://", ignoreCase = true) || url.startsWith("https://", ignoreCase = true)
}
