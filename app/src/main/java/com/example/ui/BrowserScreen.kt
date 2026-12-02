package com.example.ui

import android.content.Intent
import android.view.ViewGroup
import android.webkit.WebView
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.browser.BrowserTab
import com.example.browser.WebViewCallbacks
import com.example.browser.WebViewManager
import com.example.ui.components.AddressOverlay
import com.example.ui.components.BookmarksHistoryBottomSheet
import com.example.ui.components.BottomOmnibar
import com.example.ui.components.SettingsBottomSheet
import com.example.ui.components.StartPage
import com.example.ui.components.TabsBottomSheet

@Composable
fun BrowserScreen(viewModel: BrowserViewModel) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val activeTab = uiState.activeTab
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(uiState.snackbarMessage) {
        val msg = uiState.snackbarMessage
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            viewModel.consumeSnackbar()
        }
    }

    // Intercept system back button for find-in-page or WebView back navigation
    BackHandler(enabled = uiState.isFindInPageOpen || !activeTab.isStartPage || activeTab.canGoBack) {
        when {
            uiState.isFindInPageOpen -> viewModel.closeFindInPage()
            else -> viewModel.goBack()
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Scaffold(
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            bottomBar = {
                BottomOmnibar(
                    tab = activeTab,
                    tabCount = uiState.tabs.size,
                    isBookmarked = uiState.isCurrentPageBookmarked,
                    onBack = { viewModel.goBack() },
                    onForward = { viewModel.goForward() },
                    onOmnibarClick = { viewModel.openAddressOverlay() },
                    onReloadOrStop = { viewModel.reloadOrStop() },
                    onTabsClick = { viewModel.openSheet(BrowserSheet.TABS) },
                    onToggleBookmark = { viewModel.toggleBookmarkCurrentPage() },
                    onFindInPage = { viewModel.openFindInPage() },
                    onToggleDesktopMode = { viewModel.toggleDesktopMode() },
                    onShare = {
                        if (activeTab.url.isNotBlank()) {
                            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_SUBJECT, activeTab.title)
                                putExtra(Intent.EXTRA_TEXT, activeTab.url)
                            }
                            context.startActivity(Intent.createChooser(shareIntent, activeTab.title))
                        }
                    },
                    onCopyLink = {
                        if (activeTab.url.isNotBlank()) {
                            clipboard.setText(AnnotatedString(activeTab.url))
                            viewModel.showSnackbar(context.getString(R.string.link_copied))
                        }
                    },
                    onOpenHome = { viewModel.goHome() },
                    onOpenNewPrivateTab = { viewModel.openNewTab(isIncognito = true) },
                    onOpenBookmarksHistory = { viewModel.openSheet(BrowserSheet.BOOKMARKS_HISTORY) },
                    onOpenSettings = { viewModel.openSheet(BrowserSheet.SETTINGS) }
                )
            }
        ) { innerPadding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .background(MaterialTheme.colorScheme.background)
                    .windowInsetsPadding(WindowInsets.statusBars)
            ) {
                AnimatedVisibility(visible = uiState.isFindInPageOpen) {
                    FindInPageBar(
                        query = uiState.findQuery,
                        onQueryChange = viewModel::onFindQueryChange,
                        onPrevious = { viewModel.findNext(false) },
                        onNext = { viewModel.findNext(true) },
                        onClose = viewModel::closeFindInPage
                    )
                }

                Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                    if (activeTab.isStartPage) {
                        StartPage(
                            isIncognito = activeTab.isIncognito,
                            trackerShieldEnabled = uiState.settings.trackerShieldEnabled,
                            bookmarks = uiState.bookmarks,
                            onSearchTap = { viewModel.openAddressOverlay("") },
                            onBookmarkTap = { url -> viewModel.navigateTo(url) },
                            onOpenPrivateTab = { viewModel.openNewTab(isIncognito = true) },
                            onOpenBookmarks = { viewModel.openSheet(BrowserSheet.BOOKMARKS_HISTORY) }
                        )
                    } else {
                        TabWebViewContent(
                            tab = activeTab,
                            webViewManager = viewModel.webViewManager,
                            callbacks = viewModel
                        )

                        if (activeTab.errorMessage != null) {
                            PageErrorOverlay(
                                detail = activeTab.errorMessage,
                                onRetry = { viewModel.retryLoad() }
                            )
                        }
                    }
                }
            }
        }

        AnimatedVisibility(
            visible = uiState.isAddressOverlayOpen,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            AddressOverlay(
                input = uiState.addressInput,
                suggestions = uiState.suggestions,
                searchEngine = uiState.settings.searchEngine,
                onInputChange = viewModel::onAddressInputChange,
                onSubmit = viewModel::navigateTo,
                onDismiss = viewModel::closeAddressOverlay
            )
        }
    }

    when (uiState.activeSheet) {
        BrowserSheet.TABS -> TabsBottomSheet(
            tabs = uiState.tabs,
            activeTabId = uiState.activeTabId,
            onSelectTab = viewModel::switchTab,
            onCloseTab = viewModel::closeTab,
            onNewTab = { incognito -> viewModel.openNewTab(isIncognito = incognito) },
            onCloseAllTabs = viewModel::closeAllTabs,
            onDismiss = viewModel::closeSheet
        )

        BrowserSheet.BOOKMARKS_HISTORY -> BookmarksHistoryBottomSheet(
            bookmarks = uiState.bookmarks,
            history = uiState.history,
            onOpenUrl = { url -> viewModel.navigateTo(url) },
            onDeleteBookmark = viewModel::removeBookmark,
            onDeleteHistory = viewModel::removeHistoryEntry,
            onClearHistory = viewModel::clearHistory,
            onDismiss = viewModel::closeSheet
        )

        BrowserSheet.SETTINGS -> SettingsBottomSheet(
            settings = uiState.settings,
            trackersBlockedCurrentTab = activeTab.trackersBlocked,
            onSearchEngineChange = viewModel::setSearchEngine,
            onTrackerShieldChange = viewModel::setTrackerShieldEnabled,
            onJavaScriptChange = viewModel::setJavaScriptEnabled,
            onThemeModeChange = viewModel::setThemeMode,
            onClearBrowsingData = viewModel::clearCacheAndCookies,
            onDismiss = viewModel::closeSheet
        )

        null -> Unit
    }
}

@Composable
private fun TabWebViewContent(
    tab: BrowserTab,
    webViewManager: WebViewManager,
    callbacks: WebViewCallbacks
) {
    key(tab.id) {
        AndroidView(
            modifier = Modifier
                .fillMaxSize()
                .testTag("webview_container"),
            factory = { ctx ->
                webViewManager.getOrCreate(
                    context = ctx,
                    tabId = tab.id,
                    isIncognito = tab.isIncognito,
                    isDesktopMode = tab.isDesktopMode,
                    callbacks = callbacks
                ).also { wv ->
                    (wv.parent as? ViewGroup)?.removeView(wv)
                    if (wv.url.isNullOrBlank() && tab.url.isNotBlank()) {
                        wv.loadUrl(tab.url)
                    }
                }
            },
            update = { wv: WebView ->
                webViewManager.getOrCreate(
                    context = wv.context,
                    tabId = tab.id,
                    isIncognito = tab.isIncognito,
                    isDesktopMode = tab.isDesktopMode,
                    callbacks = callbacks
                )
            },
            onRelease = { wv ->
                (wv.parent as? ViewGroup)?.removeView(wv)
            }
        )
    }
}

@Composable
private fun FindInPageBar(
    query: String,
    onQueryChange: (String) -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onClose: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        tonalElevation = 2.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = query,
                onValueChange = onQueryChange,
                placeholder = { Text(stringResource(R.string.find_hint)) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .weight(1f)
                    .testTag("find_in_page_input")
            )
            Spacer(modifier = Modifier.width(4.dp))
            IconButton(onClick = onPrevious) {
                Icon(Icons.Rounded.KeyboardArrowUp, contentDescription = stringResource(R.string.go_back))
            }
            IconButton(onClick = onNext) {
                Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = stringResource(R.string.go_forward))
            }
            IconButton(onClick = onClose) {
                Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.close_tab))
            }
        }
    }
}

@Composable
private fun PageErrorOverlay(
    detail: String,
    onRetry: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(32.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                imageVector = Icons.Rounded.CloudOff,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(56.dp)
            )
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = stringResource(R.string.page_load_error_title),
                style = MaterialTheme.typography.titleLarge,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = detail,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(20.dp))
            Button(
                onClick = onRetry,
                modifier = Modifier.testTag("retry_page_button")
            ) {
                Text(stringResource(R.string.retry))
            }
        }
    }
}
