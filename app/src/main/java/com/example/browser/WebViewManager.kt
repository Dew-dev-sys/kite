package com.example.browser

import android.annotation.SuppressLint
import android.app.DownloadManager
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.URLUtil
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebStorage
import android.webkit.WebView
import android.webkit.WebViewClient
import com.example.data.preferences.BrowserSettings
import java.util.concurrent.ConcurrentHashMap

interface WebViewCallbacks {
    fun onPageStarted(tabId: String, url: String)
    fun onPageFinished(tabId: String, url: String, title: String, canGoBack: Boolean, canGoForward: Boolean)
    fun onProgressChanged(tabId: String, progress: Int, canGoBack: Boolean, canGoForward: Boolean)
    fun onTitleChanged(tabId: String, title: String)
    fun onIconReceived(tabId: String, icon: Bitmap?)
    fun onPageError(tabId: String, description: String)
    fun onTrackerBlocked(tabId: String)
    fun onDownloadStarted(fileName: String)
    fun onExternalNavigationFailed()
}

class WebViewManager {
    private val webViews = ConcurrentHashMap<String, WebView>()
    private val desktopUserAgent =
        "Mozilla/5.0 (X11; Linux x86_64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Safari/537.36"
    private var defaultMobileUserAgent: String? = null

    @Volatile
    private var currentSettings = BrowserSettings()

    fun updateSettings(settings: BrowserSettings) {
        currentSettings = settings
        webViews.values.forEach { webView ->
            webView.settings.javaScriptEnabled = settings.javaScriptEnabled
        }
    }

    fun findExisting(tabId: String): WebView? = webViews[tabId]

    @SuppressLint("SetJavaScriptEnabled")
    fun getOrCreate(
        context: Context,
        tabId: String,
        isIncognito: Boolean,
        isDesktopMode: Boolean,
        callbacks: WebViewCallbacks
    ): WebView {
        webViews[tabId]?.let { existing ->
            applyTabOptions(existing, isDesktopMode, currentSettings.javaScriptEnabled)
            return existing
        }

        val webView = WebView(context).apply {
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
            if (defaultMobileUserAgent == null) {
                defaultMobileUserAgent = settings.userAgentString
            }

            settings.apply {
                javaScriptEnabled = currentSettings.javaScriptEnabled
                domStorageEnabled = true
                loadWithOverviewMode = true
                useWideViewPort = true
                builtInZoomControls = true
                displayZoomControls = false
                setSupportZoom(true)
                mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    safeBrowsingEnabled = true
                }
                if (isIncognito) {
                    cacheMode = WebSettings.LOAD_NO_CACHE
                    @Suppress("DEPRECATION")
                    saveFormData = false
                }
                userAgentString = if (isDesktopMode) desktopUserAgent else defaultMobileUserAgent
            }

            webViewClient = object : WebViewClient() {
                override fun shouldOverrideUrlLoading(
                    view: WebView?,
                    request: WebResourceRequest?
                ): Boolean {
                    val uri = request?.url ?: return false
                    val scheme = uri.scheme?.lowercase().orEmpty()
                    if (scheme == "http" || scheme == "https") {
                        return false
                    }
                    return handleExternalUri(context, uri, callbacks)
                }

                override fun shouldInterceptRequest(
                    view: WebView?,
                    request: WebResourceRequest?
                ): WebResourceResponse? {
                    if (currentSettings.trackerShieldEnabled &&
                        request != null &&
                        !request.isForMainFrame &&
                        TrackerBlocker.isTrackerHost(request.url?.host)
                    ) {
                        callbacks.onTrackerBlocked(tabId)
                        return TrackerBlocker.emptyResponse()
                    }
                    return super.shouldInterceptRequest(view, request)
                }

                override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                    super.onPageStarted(view, url, favicon)
                    if (!url.isNullOrBlank()) {
                        callbacks.onPageStarted(tabId, url)
                    }
                }

                override fun onPageFinished(view: WebView?, url: String?) {
                    super.onPageFinished(view, url)
                    if (view != null && !url.isNullOrBlank()) {
                        callbacks.onPageFinished(
                            tabId = tabId,
                            url = url,
                            title = view.title.orEmpty(),
                            canGoBack = view.canGoBack(),
                            canGoForward = view.canGoForward()
                        )
                    }
                }

                override fun onReceivedError(
                    view: WebView?,
                    request: WebResourceRequest?,
                    error: WebResourceError?
                ) {
                    super.onReceivedError(view, request, error)
                    if (request?.isForMainFrame == true) {
                        val code = error?.errorCode ?: 0
                        if (code != ERROR_UNSUPPORTED_SCHEME) {
                            val desc = error?.description?.toString()?.takeIf { it.isNotBlank() }
                                ?: "Network error ($code)"
                            callbacks.onPageError(tabId, desc)
                        }
                    }
                }
            }

            webChromeClient = object : WebChromeClient() {
                override fun onProgressChanged(view: WebView?, newProgress: Int) {
                    super.onProgressChanged(view, newProgress)
                    callbacks.onProgressChanged(
                        tabId = tabId,
                        progress = newProgress,
                        canGoBack = view?.canGoBack() ?: false,
                        canGoForward = view?.canGoForward() ?: false
                    )
                }

                override fun onReceivedTitle(view: WebView?, title: String?) {
                    super.onReceivedTitle(view, title)
                    if (!title.isNullOrBlank()) {
                        callbacks.onTitleChanged(tabId, title)
                    }
                }

                override fun onReceivedIcon(view: WebView?, icon: Bitmap?) {
                    super.onReceivedIcon(view, icon)
                    callbacks.onIconReceived(tabId, icon)
                }
            }

            setDownloadListener { url, userAgent, contentDisposition, mimeType, _ ->
                enqueueDownload(context, url, userAgent, contentDisposition, mimeType, callbacks)
            }
        }

        webViews[tabId] = webView
        return webView
    }

    private fun applyTabOptions(webView: WebView, isDesktopMode: Boolean, jsEnabled: Boolean) {
        val targetUa = if (isDesktopMode) desktopUserAgent else defaultMobileUserAgent
        if (targetUa != null && webView.settings.userAgentString != targetUa) {
            webView.settings.userAgentString = targetUa
        }
        if (webView.settings.javaScriptEnabled != jsEnabled) {
            webView.settings.javaScriptEnabled = jsEnabled
        }
    }

    private fun handleExternalUri(
        context: Context,
        uri: Uri,
        callbacks: WebViewCallbacks
    ): Boolean {
        return try {
            val uriString = uri.toString()
            val intent = if (uriString.startsWith("intent://")) {
                Intent.parseUri(uriString, Intent.URI_INTENT_SCHEME)
            } else {
                Intent(Intent.ACTION_VIEW, uri)
            }
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
            true
        } catch (_: Exception) {
            callbacks.onExternalNavigationFailed()
            true
        }
    }

    private fun enqueueDownload(
        context: Context,
        url: String,
        userAgent: String?,
        contentDisposition: String?,
        mimeType: String?,
        callbacks: WebViewCallbacks
    ) {
        try {
            val fileName = URLUtil.guessFileName(url, contentDisposition, mimeType)
            val request = DownloadManager.Request(Uri.parse(url)).apply {
                setMimeType(mimeType)
                if (!userAgent.isNullOrBlank()) {
                    addRequestHeader("User-Agent", userAgent)
                }
                val cookies = CookieManager.getInstance().getCookie(url)
                if (!cookies.isNullOrBlank()) {
                    addRequestHeader("Cookie", cookies)
                }
                setTitle(fileName)
                setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
                setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, fileName)
            }
            val dm = context.getSystemService(Context.DOWNLOAD_SERVICE) as? DownloadManager
            dm?.enqueue(request)
            callbacks.onDownloadStarted(fileName)
        } catch (_: Exception) {
            callbacks.onExternalNavigationFailed()
        }
    }

    fun destroyTab(tabId: String) {
        webViews.remove(tabId)?.let { webView ->
            (webView.parent as? ViewGroup)?.removeView(webView)
            webView.stopLoading()
            webView.destroy()
        }
    }

    fun clearBrowsingData() {
        webViews.values.forEach { it.clearCache(true) }
        CookieManager.getInstance().removeAllCookies(null)
        CookieManager.getInstance().flush()
        WebStorage.getInstance().deleteAllData()
    }

    fun destroyAll() {
        val keys = webViews.keys.toList()
        keys.forEach { destroyTab(it) }
    }
}
