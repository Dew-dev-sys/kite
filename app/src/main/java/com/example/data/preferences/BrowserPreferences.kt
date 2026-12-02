package com.example.data.preferences

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.browserDataStore by preferencesDataStore(name = "kite_settings")

enum class SearchEngine(val label: String, val queryUrlTemplate: String, val homeUrl: String) {
    DUCKDUCKGO("DuckDuckGo", "https://duckduckgo.com/?q=%s", "https://duckduckgo.com"),
    GOOGLE("Google", "https://www.google.com/search?q=%s", "https://www.google.com"),
    BRAVE("Brave", "https://search.brave.com/search?q=%s", "https://search.brave.com"),
    WIKIPEDIA("Wikipedia", "https://en.wikipedia.org/w/index.php?search=%s", "https://en.wikipedia.org")
}

enum class ThemeMode {
    SYSTEM,
    LIGHT,
    DARK
}

data class BrowserSettings(
    val searchEngine: SearchEngine = SearchEngine.DUCKDUCKGO,
    val trackerShieldEnabled: Boolean = true,
    val javaScriptEnabled: Boolean = true,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val hasSeededDefaults: Boolean = false
)

class BrowserPreferences(private val context: Context) {
    private object Keys {
        val SEARCH_ENGINE = stringPreferencesKey("search_engine")
        val TRACKER_SHIELD = booleanPreferencesKey("tracker_shield")
        val JAVASCRIPT_ENABLED = booleanPreferencesKey("javascript_enabled")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val HAS_SEEDED_DEFAULTS = booleanPreferencesKey("has_seeded_defaults")
    }

    val settingsFlow: Flow<BrowserSettings> = context.browserDataStore.data.map { prefs ->
        val engineName = prefs[Keys.SEARCH_ENGINE] ?: SearchEngine.DUCKDUCKGO.name
        val themeName = prefs[Keys.THEME_MODE] ?: ThemeMode.SYSTEM.name
        BrowserSettings(
            searchEngine = SearchEngine.entries.firstOrNull { it.name == engineName }
                ?: SearchEngine.DUCKDUCKGO,
            trackerShieldEnabled = prefs[Keys.TRACKER_SHIELD] ?: true,
            javaScriptEnabled = prefs[Keys.JAVASCRIPT_ENABLED] ?: true,
            themeMode = ThemeMode.entries.firstOrNull { it.name == themeName }
                ?: ThemeMode.SYSTEM,
            hasSeededDefaults = prefs[Keys.HAS_SEEDED_DEFAULTS] ?: false
        )
    }

    suspend fun setSearchEngine(engine: SearchEngine) {
        context.browserDataStore.edit { it[Keys.SEARCH_ENGINE] = engine.name }
    }

    suspend fun setTrackerShieldEnabled(enabled: Boolean) {
        context.browserDataStore.edit { it[Keys.TRACKER_SHIELD] = enabled }
    }

    suspend fun setJavaScriptEnabled(enabled: Boolean) {
        context.browserDataStore.edit { it[Keys.JAVASCRIPT_ENABLED] = enabled }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.browserDataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun markDefaultsSeeded() {
        context.browserDataStore.edit { it[Keys.HAS_SEEDED_DEFAULTS] = true }
    }
}
