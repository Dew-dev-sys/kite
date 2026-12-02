package com.example.ui

import android.app.Application
import android.graphics.Bitmap
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.R
import com.example.browser.BrowserTab
import com.example.browser.UrlUtils
import com.example.browser.WebViewCallbacks
import com.example.browser.WebViewManager
import com.example.data.local.BookmarkEntity
import com.example.data.local.BrowserDatabase
import com.example.data.local.HistoryEntity
import com.example.data.preferences.BrowserPreferences
import com.example.data.preferences.BrowserSettings
import com.example.data.preferences.SearchEngine
import com.example.data.preferences.ThemeMode
import com.example.data.repository.BrowserRepository
import com.example.data.repository.OmnibarSuggestion
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class BrowserSheet {
    TABS,
    BOOKMARKS_HISTORY,
    SETTINGS
}

data class BrowserUiState(
    val tabs: List<BrowserTab> = listOf(BrowserTab()),
    val activeTabId: String = tabs.first().id,
    val settings: BrowserSettings = BrowserSettings(),
    val bookmarks: List<BookmarkEntity> = emptyList(),
    val history: List<HistoryEntity> = emptyList(),
    val isAddressOverlayOpen: Boolean = false,
    val addressInput: String = "",
    val suggestions: List<OmnibarSuggestion> = emptyList(),
    val isFindInPageOpen: Boolean = false,
    val findQuery: String = "",
    val activeSheet: BrowserSheet? = null,
    val snackbarMessage: String? = null
) {
    val activeTab: BrowserTab
        get() = tabs.firstOrNull { it.id == activeTabId } ?: tabs.first()

    val isCurrentPageBookmarked: Boolean
        get() {
            val url = activeTab.url
            return url.isNotBlank() && bookmarks.any { it.url == url }
        }
}

class BrowserViewModel(application: Application) : AndroidViewModel(application), WebViewCallbacks {

    private val repository: BrowserRepository
    val webViewManager = WebViewManager()

    private val _uiState = MutableStateFlow(BrowserUiState())
    val uiState: StateFlow<BrowserUiState> = _uiState.asStateFlow()

    private var suggestionJob: Job? = null

    init {
        val db = BrowserDatabase.getInstance(application)
        val prefs = BrowserPreferences(application)
        repository = BrowserRepository(db.browserDao(), prefs)

        viewModelScope.launch {
            repository.seedInitialBookmarksIfNeeded()
        }

        viewModelScope.launch {
            repository.settings.collect { settings ->
                webViewManager.updateSettings(settings)
                _uiState.update { it.copy(settings = settings) }
            }
        }

        viewModelScope.launch {
            repository.bookmarks.collect { bookmarks ->
                _uiState.update { it.copy(bookmarks = bookmarks) }
            }
        }

        viewModelScope.launch {
            repository.history.collect { history ->
                _uiState.update { it.copy(history = history) }
            }
        }
    }

    fun openExternalUrl(url: String) {
        if (url.isBlank()) return
        val current = _uiState.value.activeTab
        if (current.isStartPage) {
            navigateTo(url)
        } else {
            openNewTab(url = url, isIncognito = false)
        }
    }

    fun openAddressOverlay(initialQuery: String? = null) {
        val active = _uiState.value.activeTab
        val seed = initialQuery ?: active.url
        _uiState.update {
            it.copy(
                isAddressOverlayOpen = true,
                addressInput = seed,
                activeSheet = null
            )
        }
        querySuggestions(seed)
    }

    fun closeAddressOverlay() {
        _uiState.update {
            it.copy(
                isAddressOverlayOpen = false,
                suggestions = emptyList()
            )
        }
    }

    fun onAddressInputChange(input: String) {
        _uiState.update { it.copy(addressInput = input) }
        querySuggestions(input)
    }

    private fun querySuggestions(query: String) {
        suggestionJob?.cancel()
        suggestionJob = viewModelScope.launch {
            delay(80)
            val hits = repository.getSuggestions(query)
            _uiState.update { it.copy(suggestions = hits) }
        }
    }

    fun navigateTo(rawInput: String) {
        val resolved = UrlUtils.resolveInputToUrl(rawInput, _uiState.value.settings.searchEngine)
        if (resolved.isBlank()) return

        val tabId = _uiState.value.activeTabId
        _uiState.update { state ->
            state.copy(
                tabs = state.tabs.map { tab ->
                    if (tab.id == tabId) {
                        tab.copy(
                            url = resolved,
                            errorMessage = null,
                            isLoading = true,
                            progress = 10,
                            trackersBlocked = 0
                        )
                    } else tab
                },
                isAddressOverlayOpen = false,
                activeSheet = null,
                suggestions = emptyList()
            )
        }

        webViewManager.findExisting(tabId)?.loadUrl(resolved)
    }

    fun openNewTab(url: String = "", isIncognito: Boolean = false) {
        val resolved = if (url.isBlank()) "" else UrlUtils.resolveInputToUrl(url, _uiState.value.settings.searchEngine)
        val newTab = BrowserTab(
            url = resolved,
            isIncognito = isIncognito,
            isLoading = resolved.isNotBlank(),
            progress = if (resolved.isNotBlank()) 10 else 0
        )
        _uiState.update { state ->
            state.copy(
                tabs = state.tabs + newTab,
                activeTabId = newTab.id,
                activeSheet = null,
                isAddressOverlayOpen = false,
                isFindInPageOpen = false
            )
        }
    }

    fun switchTab(tabId: String) {
        _uiState.update {
            it.copy(
                activeTabId = tabId,
                activeSheet = null,
                isFindInPageOpen = false
            )
        }
    }

    fun closeTab(tabId: String) {
        val closingTab = _uiState.value.tabs.firstOrNull { it.id == tabId }
        webViewManager.destroyTab(tabId)
        _uiState.update { state ->
            val remaining = state.tabs.filterNot { it.id == tabId }
            val nextTabs = remaining.ifEmpty { listOf(BrowserTab()) }
            val nextActiveId = if (state.activeTabId == tabId) {
                nextTabs.last().id
            } else {
                state.activeTabId
            }
            state.copy(
                tabs = nextTabs,
                activeTabId = nextActiveId,
                isFindInPageOpen = false
            )
        }
        if (closingTab?.isIncognito == true && _uiState.value.tabs.none { it.isIncognito }) {
            webViewManager.clearBrowsingData()
        }
    }

    fun closeAllTabs() {
        _uiState.value.tabs.forEach { webViewManager.destroyTab(it.id) }
        val fresh = BrowserTab()
        _uiState.update {
            it.copy(
                tabs = listOf(fresh),
                activeTabId = fresh.id,
                activeSheet = null,
                isFindInPageOpen = false
            )
        }
    }

    fun goBack(): Boolean {
        val active = _uiState.value.activeTab
        val webView = webViewManager.findExisting(active.id)
        if (!active.isStartPage && webView != null && webView.canGoBack()) {
            webView.goBack()
            return true
        }
        if (!active.isStartPage) {
            goHome()
            return true
        }
        return false
    }

    fun goForward() {
        val active = _uiState.value.activeTab
        webViewManager.findExisting(active.id)?.let { wv ->
            if (wv.canGoForward()) wv.goForward()
        }
    }

    fun reloadOrStop() {
        val active = _uiState.value.activeTab
        val wv = webViewManager.findExisting(active.id) ?: return
        if (active.isLoading) {
            wv.stopLoading()
            updateTab(active.id) { it.copy(isLoading = false, progress = 0) }
        } else {
            updateTab(active.id) { it.copy(errorMessage = null, isLoading = true, progress = 10) }
            wv.reload()
        }
    }

    fun retryLoad() {
        val active = _uiState.value.activeTab
        if (active.url.isNotBlank()) {
            updateTab(active.id) { it.copy(errorMessage = null, isLoading = true, progress = 10) }
            webViewManager.findExisting(active.id)?.loadUrl(active.url)
        }
    }

    fun goHome() {
        val tabId = _uiState.value.activeTabId
        webViewManager.destroyTab(tabId)
        updateTab(tabId) {
            it.copy(
                url = "",
                title = "",
                progress = 0,
                isLoading = false,
                canGoBack = false,
                canGoForward = false,
                errorMessage = null,
                favicon = null,
                trackersBlocked = 0
            )
        }
    }

    fun toggleDesktopMode() {
        val active = _uiState.value.activeTab
        val nextDesktop = !active.isDesktopMode
        updateTab(active.id) { it.copy(isDesktopMode = nextDesktop) }
        if (active.url.isNotBlank()) {
            webViewManager.findExisting(active.id)?.let { wv ->
                // getOrCreate / reload applies new user agent
                wv.reload()
            }
        }
    }

    fun toggleBookmarkCurrentPage() {
        val active = _uiState.value.activeTab
        if (active.url.isBlank()) return
        viewModelScope.launch {
            val added = repository.toggleBookmark(active.title, active.url)
            val msgRes = if (added) R.string.bookmark_added else R.string.bookmark_removed
            showSnackbar(getApplication<Application>().getString(msgRes))
        }
    }

    fun removeBookmark(id: Long) {
        viewModelScope.launch { repository.removeBookmark(id) }
    }

    fun removeHistoryEntry(id: Long) {
        viewModelScope.launch { repository.removeHistoryEntry(id) }
    }

    fun clearHistory() {
        viewModelScope.launch { repository.clearHistory() }
    }

    fun setSearchEngine(engine: SearchEngine) {
        viewModelScope.launch { repository.setSearchEngine(engine) }
    }

    fun setTrackerShieldEnabled(enabled: Boolean) {
        viewModelScope.launch { repository.setTrackerShieldEnabled(enabled) }
    }

    fun setJavaScriptEnabled(enabled: Boolean) {
        viewModelScope.launch { repository.setJavaScriptEnabled(enabled) }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { repository.setThemeMode(mode) }
    }

    fun clearCacheAndCookies() {
        webViewManager.clearBrowsingData()
        showSnackbar(getApplication<Application>().getString(R.string.cleared_data_message))
    }

    fun openSheet(sheet: BrowserSheet) {
        _uiState.update { it.copy(activeSheet = sheet, isFindInPageOpen = false) }
    }

    fun closeSheet() {
        _uiState.update { it.copy(activeSheet = null) }
    }

    fun openFindInPage() {
        _uiState.update { it.copy(isFindInPageOpen = true, findQuery = "", activeSheet = null) }
    }

    fun closeFindInPage() {
        val activeId = _uiState.value.activeTabId
        webViewManager.findExisting(activeId)?.clearMatches()
        _uiState.update { it.copy(isFindInPageOpen = false, findQuery = "") }
    }

    fun onFindQueryChange(query: String) {
        _uiState.update { it.copy(findQuery = query) }
        val activeId = _uiState.value.activeTabId
        val wv = webViewManager.findExisting(activeId) ?: return
        if (query.isBlank()) {
            wv.clearMatches()
        } else {
            wv.findAllAsync(query)
        }
    }

    fun findNext(forward: Boolean) {
        val activeId = _uiState.value.activeTabId
        webViewManager.findExisting(activeId)?.findNext(forward)
    }

    fun showSnackbar(message: String) {
        _uiState.update { it.copy(snackbarMessage = message) }
    }

    fun consumeSnackbar() {
        _uiState.update { it.copy(snackbarMessage = null) }
    }

    private fun updateTab(tabId: String, transform: (BrowserTab) -> BrowserTab) {
        _uiState.update { state ->
            state.copy(
                tabs = state.tabs.map { if (it.id == tabId) transform(it) else it }
            )
        }
    }

    // WebViewCallbacks
    override fun onPageStarted(tabId: String, url: String) {
        updateTab(tabId) {
            it.copy(
                url = url,
                isLoading = true,
                errorMessage = null
            )
        }
    }

    override fun onPageFinished(
        tabId: String,
        url: String,
        title: String,
        canGoBack: Boolean,
        canGoForward: Boolean
    ) {
        val tab = _uiState.value.tabs.firstOrNull { it.id == tabId }
        updateTab(tabId) {
            it.copy(
                url = url,
                title = title.ifBlank { UrlUtils.extractDisplayHost(url) },
                isLoading = false,
                progress = 100,
                canGoBack = canGoBack,
                canGoForward = canGoForward
            )
        }
        if (tab != null && !tab.isIncognito) {
            viewModelScope.launch {
                repository.recordHistoryVisit(title.ifBlank { UrlUtils.extractDisplayHost(url) }, url)
            }
        }
    }

    override fun onProgressChanged(
        tabId: String,
        progress: Int,
        canGoBack: Boolean,
        canGoForward: Boolean
    ) {
        updateTab(tabId) {
            it.copy(
                progress = progress,
                isLoading = progress in 1..99,
                canGoBack = canGoBack,
                canGoForward = canGoForward
            )
        }
    }

    override fun onTitleChanged(tabId: String, title: String) {
        updateTab(tabId) { it.copy(title = title) }
    }

    override fun onIconReceived(tabId: String, icon: Bitmap?) {
        updateTab(tabId) { it.copy(favicon = icon) }
    }

    override fun onPageError(tabId: String, description: String) {
        updateTab(tabId) {
            it.copy(
                isLoading = false,
                errorMessage = description
            )
        }
    }

    override fun onTrackerBlocked(tabId: String) {
        updateTab(tabId) { it.copy(trackersBlocked = it.trackersBlocked + 1) }
    }

    override fun onDownloadStarted(fileName: String) {
        showSnackbar(getApplication<Application>().getString(R.string.download_started, fileName))
    }

    override fun onExternalNavigationFailed() {
        showSnackbar(getApplication<Application>().getString(R.string.open_external_error))
    }

    override fun onCleared() {
        super.onCleared()
        webViewManager.destroyAll()
    }
}
