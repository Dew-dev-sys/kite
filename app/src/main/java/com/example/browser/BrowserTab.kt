package com.example.browser

import android.graphics.Bitmap
import java.util.UUID

data class BrowserTab(
    val id: String = UUID.randomUUID().toString(),
    val url: String = "",
    val title: String = "",
    val progress: Int = 0,
    val isLoading: Boolean = false,
    val canGoBack: Boolean = false,
    val canGoForward: Boolean = false,
    val isIncognito: Boolean = false,
    val isDesktopMode: Boolean = false,
    val trackersBlocked: Int = 0,
    val errorMessage: String? = null,
    val favicon: Bitmap? = null
) {
    val isStartPage: Boolean
        get() = url.isBlank()
}
