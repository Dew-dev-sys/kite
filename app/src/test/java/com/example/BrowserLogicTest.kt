package com.example

import com.example.browser.TrackerBlocker
import com.example.browser.UrlUtils
import com.example.data.preferences.SearchEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BrowserLogicTest {
    @Test
    fun resolveInput_handlesUrlsAndSearchQueries() {
        assertEquals(
            "https://en.wikipedia.org",
            UrlUtils.resolveInputToUrl("en.wikipedia.org", SearchEngine.DUCKDUCKGO)
        )
        assertEquals(
            "http://localhost:8080",
            UrlUtils.resolveInputToUrl("localhost:8080", SearchEngine.DUCKDUCKGO)
        )
        assertEquals(
            "https://example.com/path",
            UrlUtils.resolveInputToUrl("https://example.com/path", SearchEngine.GOOGLE)
        )
        assertEquals(
            "https://duckduckgo.com/?q=kotlin+compose",
            UrlUtils.resolveInputToUrl("kotlin compose", SearchEngine.DUCKDUCKGO)
        )
    }

    @Test
    fun trackerBlocker_matchesExactAndSubdomainTrackers() {
        assertTrue(TrackerBlocker.isTrackerHost("doubleclick.net"))
        assertTrue(TrackerBlocker.isTrackerHost("ad.doubleclick.net"))
        assertTrue(TrackerBlocker.isTrackerHost("www.google-analytics.com"))
        assertFalse(TrackerBlocker.isTrackerHost("en.wikipedia.org"))
        assertFalse(TrackerBlocker.isTrackerHost(null))
    }
}
