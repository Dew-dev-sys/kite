package com.example.data.repository

import com.example.data.local.BookmarkEntity
import com.example.data.local.BrowserDao
import com.example.data.local.HistoryEntity
import com.example.data.preferences.BrowserPreferences
import com.example.data.preferences.BrowserSettings
import com.example.data.preferences.SearchEngine
import com.example.data.preferences.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first

data class OmnibarSuggestion(
    val title: String,
    val url: String,
    val isBookmark: Boolean
)

class BrowserRepository(
    private val dao: BrowserDao,
    private val preferences: BrowserPreferences
) {
    val bookmarks: Flow<List<BookmarkEntity>> = dao.observeBookmarks()
    val history: Flow<List<HistoryEntity>> = dao.observeHistory()
    val settings: Flow<BrowserSettings> = preferences.settingsFlow

    suspend fun seedInitialBookmarksIfNeeded() {
        val currentSettings = preferences.settingsFlow.first()
        if (!currentSettings.hasSeededDefaults && dao.getBookmarkCount() == 0) {
            val now = System.currentTimeMillis()
            val defaults = listOf(
                BookmarkEntity(title = "Wikipedia", url = "https://en.m.wikipedia.org", createdAt = now - 6000),
                BookmarkEntity(title = "Hacker News", url = "https://news.ycombinator.com", createdAt = now - 5000),
                BookmarkEntity(title = "MDN Web Docs", url = "https://developer.mozilla.org", createdAt = now - 4000),
                BookmarkEntity(title = "GitHub", url = "https://github.com", createdAt = now - 3000),
                BookmarkEntity(title = "NPR Text", url = "https://text.npr.org", createdAt = now - 2000),
                BookmarkEntity(title = "DuckDuckGo", url = "https://duckduckgo.com", createdAt = now - 1000)
            )
            dao.insertBookmarksIfAbsent(defaults)
        }
        if (!currentSettings.hasSeededDefaults) {
            preferences.markDefaultsSeeded()
        }
    }

    suspend fun toggleBookmark(title: String, url: String): Boolean {
        val cleanUrl = url.trim()
        if (cleanUrl.isBlank()) return false
        val existing = dao.searchBookmarks(cleanUrl).any { it.url == cleanUrl }
        return if (existing) {
            dao.deleteBookmarkByUrl(cleanUrl)
            false
        } else {
            dao.insertBookmark(
                BookmarkEntity(
                    title = title.ifBlank { cleanUrl },
                    url = cleanUrl
                )
            )
            true
        }
    }

    suspend fun removeBookmark(id: Long) = dao.deleteBookmarkById(id)

    suspend fun recordHistoryVisit(title: String, url: String) {
        if (url.isBlank() || url.startsWith("about:") || url.startsWith("data:")) return
        dao.deleteHistoryByUrl(url)
        dao.insertHistory(
            HistoryEntity(
                title = title.ifBlank { url },
                url = url
            )
        )
    }

    suspend fun removeHistoryEntry(id: Long) = dao.deleteHistoryById(id)

    suspend fun clearHistory() = dao.clearHistory()

    suspend fun getSuggestions(query: String): List<OmnibarSuggestion> {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return emptyList()
        val bookmarkHits = dao.searchBookmarks(trimmed).map {
            OmnibarSuggestion(title = it.title, url = it.url, isBookmark = true)
        }
        val bookmarkUrls = bookmarkHits.map { it.url }.toSet()
        val historyHits = dao.searchHistory(trimmed)
            .filter { it.url !in bookmarkUrls }
            .map { OmnibarSuggestion(title = it.title, url = it.url, isBookmark = false) }
        return (bookmarkHits + historyHits).take(7)
    }

    suspend fun setSearchEngine(engine: SearchEngine) = preferences.setSearchEngine(engine)
    suspend fun setTrackerShieldEnabled(enabled: Boolean) = preferences.setTrackerShieldEnabled(enabled)
    suspend fun setJavaScriptEnabled(enabled: Boolean) = preferences.setJavaScriptEnabled(enabled)
    suspend fun setThemeMode(mode: ThemeMode) = preferences.setThemeMode(mode)
}
