package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.BookmarkRemove
import androidx.compose.material.icons.rounded.Bookmarks
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DesktopWindows
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.browser.BrowserTab
import com.example.browser.UrlUtils
import com.example.ui.theme.KitePrivateAccent
import com.example.ui.theme.KitePrivateSurface

@Composable
fun BottomOmnibar(
    tab: BrowserTab,
    tabCount: Int,
    isBookmarked: Boolean,
    onBack: () -> Unit,
    onForward: () -> Unit,
    onOmnibarClick: () -> Unit,
    onReloadOrStop: () -> Unit,
    onTabsClick: () -> Unit,
    onToggleBookmark: () -> Unit,
    onFindInPage: () -> Unit,
    onToggleDesktopMode: () -> Unit,
    onShare: () -> Unit,
    onCopyLink: () -> Unit,
    onOpenHome: () -> Unit,
    onOpenNewPrivateTab: () -> Unit,
    onOpenBookmarksHistory: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    var menuExpanded by remember { mutableStateOf(false) }
    val containerColor = if (tab.isIncognito) {
        KitePrivateSurface
    } else {
        MaterialTheme.colorScheme.surfaceContainerLowest
    }
    val contentColor = if (tab.isIncognito) Color.White else MaterialTheme.colorScheme.onSurface
    val mutedColor = if (tab.isIncognito) Color.White.copy(alpha = 0.65f) else MaterialTheme.colorScheme.onSurfaceVariant

    Surface(
        modifier = modifier.fillMaxWidth(),
        color = containerColor,
        tonalElevation = 3.dp,
        shadowElevation = 8.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.navigationBars)
        ) {
            if (tab.isLoading && tab.progress in 1..99) {
                LinearProgressIndicator(
                    progress = { tab.progress / 100f },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(2.5.dp),
                    color = if (tab.isIncognito) KitePrivateAccent else MaterialTheme.colorScheme.primary,
                    trackColor = Color.Transparent
                )
            } else {
                HorizontalDivider(
                    thickness = 0.5.dp,
                    color = if (tab.isIncognito) {
                        Color.White.copy(alpha = 0.12f)
                    } else {
                        MaterialTheme.colorScheme.outlineVariant
                    }
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                IconButton(
                    onClick = onBack,
                    enabled = !tab.isStartPage || tab.canGoBack,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("nav_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = stringResource(R.string.go_back),
                        tint = if (!tab.isStartPage || tab.canGoBack) contentColor else mutedColor.copy(alpha = 0.35f)
                    )
                }

                // Central Omnibar Pill
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .height(46.dp)
                        .clip(RoundedCornerShape(23.dp))
                        .clickable(onClick = onOmnibarClick)
                        .testTag("omnibar_pill"),
                    shape = RoundedCornerShape(23.dp),
                    color = if (tab.isIncognito) {
                        Color.White.copy(alpha = 0.1f)
                    } else {
                        MaterialTheme.colorScheme.surfaceContainer
                    }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 12.dp, end = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val leadingIcon = when {
                            tab.isIncognito -> Icons.Rounded.VisibilityOff
                            tab.isStartPage -> Icons.Rounded.Search
                            UrlUtils.isSecureUrl(tab.url) -> Icons.Rounded.Lock
                            else -> Icons.Rounded.WarningAmber
                        }
                        val leadingTint = when {
                            tab.isIncognito -> KitePrivateAccent
                            tab.isStartPage -> MaterialTheme.colorScheme.primary
                            UrlUtils.isSecureUrl(tab.url) -> MaterialTheme.colorScheme.secondary
                            else -> MaterialTheme.colorScheme.error
                        }
                        Icon(
                            imageVector = leadingIcon,
                            contentDescription = null,
                            tint = leadingTint,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (tab.isStartPage) {
                                stringResource(R.string.search_or_enter_url)
                            } else {
                                UrlUtils.extractDisplayHost(tab.url)
                            },
                            style = if (tab.isStartPage) {
                                MaterialTheme.typography.bodyMedium
                            } else {
                                MaterialTheme.typography.labelSmall.copy(fontSize = MaterialTheme.typography.bodyMedium.fontSize)
                            },
                            color = if (tab.isStartPage) mutedColor else contentColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )

                        AnimatedVisibility(visible = !tab.isStartPage) {
                            IconButton(
                                onClick = onReloadOrStop,
                                modifier = Modifier
                                    .size(40.dp)
                                    .testTag("reload_stop_button")
                            ) {
                                Icon(
                                    imageVector = if (tab.isLoading) Icons.Rounded.Close else Icons.Rounded.Refresh,
                                    contentDescription = stringResource(
                                        if (tab.isLoading) R.string.stop_loading else R.string.reload
                                    ),
                                    tint = mutedColor,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }

                // Tab Switcher Badge Button
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable(onClick = onTabsClick)
                        .testTag("tabs_button")
                        .padding(horizontal = 8.dp, vertical = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(24.dp)
                            .border(
                                width = 1.75.dp,
                                color = if (tab.isIncognito) KitePrivateAccent else contentColor,
                                shape = RoundedCornerShape(7.dp)
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (tabCount > 99) "∞" else tabCount.toString(),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (tab.isIncognito) KitePrivateAccent else contentColor
                        )
                    }
                }

                // Overflow Menu
                Box {
                    IconButton(
                        onClick = { menuExpanded = true },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("more_menu_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.MoreVert,
                            contentDescription = stringResource(R.string.menu_more),
                            tint = contentColor
                        )
                    }

                    DropdownMenu(
                        expanded = menuExpanded,
                        onDismissRequest = { menuExpanded = false }
                    ) {
                        if (!tab.isStartPage) {
                            if (tab.canGoForward) {
                                DropdownMenuItem(
                                    text = { Text(stringResource(R.string.go_forward)) },
                                    leadingIcon = {
                                        Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null)
                                    },
                                    onClick = {
                                        menuExpanded = false
                                        onForward()
                                    }
                                )
                            }
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        stringResource(
                                            if (isBookmarked) R.string.remove_bookmark else R.string.add_bookmark
                                        )
                                    )
                                },
                                leadingIcon = {
                                    Icon(
                                        imageVector = if (isBookmarked) {
                                            Icons.Rounded.BookmarkRemove
                                        } else {
                                            Icons.Rounded.BookmarkAdd
                                        },
                                        contentDescription = null
                                    )
                                },
                                onClick = {
                                    menuExpanded = false
                                    onToggleBookmark()
                                }
                            )
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.find_in_page)) },
                                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                                onClick = {
                                    menuExpanded = false
                                    onFindInPage()
                                }
                            )
                            DropdownMenuItem(
                                text = {
                                    val suffix = if (tab.isDesktopMode) " ✓" else ""
                                    Text(stringResource(R.string.desktop_site) + suffix)
                                },
                                leadingIcon = { Icon(Icons.Rounded.DesktopWindows, contentDescription = null) },
                                onClick = {
                                    menuExpanded = false
                                    onToggleDesktopMode()
                                }
                            )
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.share_link)) },
                                leadingIcon = { Icon(Icons.Rounded.Share, contentDescription = null) },
                                onClick = {
                                    menuExpanded = false
                                    onShare()
                                }
                            )
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.copy_link)) },
                                leadingIcon = { Icon(Icons.Rounded.ContentCopy, contentDescription = null) },
                                onClick = {
                                    menuExpanded = false
                                    onCopyLink()
                                }
                            )
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.home_start_page)) },
                                leadingIcon = { Icon(Icons.Rounded.Home, contentDescription = null) },
                                onClick = {
                                    menuExpanded = false
                                    onOpenHome()
                                }
                            )
                            HorizontalDivider()
                        }

                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.new_private_tab)) },
                            leadingIcon = { Icon(Icons.Rounded.VisibilityOff, contentDescription = null) },
                            onClick = {
                                menuExpanded = false
                                onOpenNewPrivateTab()
                            }
                        )
                        DropdownMenuItem(
                            text = {
                                Text(
                                    "${stringResource(R.string.bookmarks_title)} & ${stringResource(R.string.history_title)}"
                                )
                            },
                            leadingIcon = { Icon(Icons.Rounded.Bookmarks, contentDescription = null) },
                            onClick = {
                                menuExpanded = false
                                onOpenBookmarksHistory()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.settings_title)) },
                            leadingIcon = { Icon(Icons.Rounded.Tune, contentDescription = null) },
                            onClick = {
                                menuExpanded = false
                                onOpenSettings()
                            }
                        )
                    }
                }
            }
        }
    }
}
