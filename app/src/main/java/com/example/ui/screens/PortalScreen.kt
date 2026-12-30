package com.example.ui.screens

import android.annotation.SuppressLint
import android.app.DownloadManager
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.net.http.SslError
import android.os.Build
import android.os.Environment
import android.view.View
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.SslErrorHandler
import android.webkit.URLUtil
import android.webkit.ValueCallback
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.DesktopWindows
import androidx.compose.material.icons.outlined.OpenInBrowser
import androidx.compose.material.icons.outlined.PhoneAndroid
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.OpenInBrowser
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.R
import com.example.data.AppUrls
import com.example.data.UserPreferences
import com.example.data.local.BookmarkEntity
import com.example.ui.WebCommand
import com.example.ui.WebPageState
import com.example.ui.components.LocalDrawableImage
import com.example.ui.components.PortalEmptyState
import com.example.ui.components.openExternalUrl
import com.example.ui.components.shareText
import kotlinx.coroutines.flow.SharedFlow

private const val DESKTOP_USER_AGENT =
    "Mozilla/5.0 (X11; Linux x86_64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Safari/537.36"

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PortalScreen(
    isVisible: Boolean,
    webState: WebPageState,
    preferences: UserPreferences,
    isBookmarked: Boolean,
    pinnedBookmarks: List<BookmarkEntity>,
    webCommands: SharedFlow<WebCommand>,
    onProgress: (Int) -> Unit,
    onPageStarted: (String) -> Unit,
    onPageFinished: (String, String?, Boolean, Boolean) -> Unit,
    onTitleChanged: (String?) -> Unit,
    onHistoryStateChanged: (Boolean, Boolean) -> Unit,
    onError: (String) -> Unit,
    onToggleBookmark: () -> Unit,
    onOpenUrl: (String) -> Unit,
    onReload: () -> Unit,
    onToggleDesktopMode: () -> Unit,
    onClearCache: () -> Unit,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var webViewRef by remember { mutableStateOf<WebView?>(null) }
    var filePathCallback by remember { mutableStateOf<ValueCallback<Array<Uri>>?>(null) }
    var menuExpanded by remember { mutableStateOf(false) }
    var defaultUserAgent by remember { mutableStateOf<String?>(null) }

    val filePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments(),
    ) { uris ->
        filePathCallback?.onReceiveValue(uris.toTypedArray())
        filePathCallback = null
    }

    LaunchedEffect(webCommands, webViewRef) {
        val view = webViewRef ?: return@LaunchedEffect
        webCommands.collect { command ->
            when (command) {
                is WebCommand.LoadUrl -> view.loadUrl(command.url)
                WebCommand.Reload -> view.reload()
                WebCommand.GoBack -> if (view.canGoBack()) view.goBack()
                WebCommand.GoForward -> if (view.canGoForward()) view.goForward()
                WebCommand.ClearCache -> {
                    view.clearCache(true)
                    view.reload()
                }
            }
        }
    }

    LaunchedEffect(preferences.webTextZoom, preferences.desktopMode, webViewRef) {
        val view = webViewRef ?: return@LaunchedEffect
        val settings = view.settings
        settings.textZoom = preferences.webTextZoom
        if (defaultUserAgent == null) {
            defaultUserAgent = settings.userAgentString
        }
        val targetAgent = if (preferences.desktopMode) DESKTOP_USER_AGENT else defaultUserAgent
        if (settings.userAgentString != targetAgent) {
            settings.userAgentString = targetAgent
            settings.useWideViewPort = true
            settings.loadWithOverviewMode = true
            view.reload()
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            filePathCallback?.onReceiveValue(null)
            filePathCallback = null
            webViewRef?.destroy()
            webViewRef = null
        }
    }

    BackHandler(enabled = isVisible && webState.canGoBack) {
        webViewRef?.goBack()
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        PortalTopBar(
            webState = webState,
            isBookmarked = isBookmarked,
            desktopMode = preferences.desktopMode,
            menuExpanded = menuExpanded,
            onMenuExpandedChange = { menuExpanded = it },
            onToggleBookmark = onToggleBookmark,
            onShare = { shareText(context, webState.currentTitle, webState.currentUrl) },
            onGoHome = { onOpenUrl(AppUrls.PORTAL_URL) },
            onGoWebsite = { onOpenUrl(AppUrls.WEBSITE_URL) },
            onReload = onReload,
            onGoBack = { webViewRef?.goBack() },
            onGoForward = { webViewRef?.goForward() },
            onToggleDesktopMode = onToggleDesktopMode,
            onOpenBrowser = { openExternalUrl(context, webState.currentUrl, onShowMessage) },
            onClearCache = onClearCache,
        )

        Box(modifier = Modifier.fillMaxWidth().height(3.dp)) {
            if (webState.isLoading) {
                LinearProgressIndicator(
                    progress = { (webState.progress / 100f).coerceIn(0.05f, 1f) },
                    modifier = Modifier.fillMaxWidth().height(3.dp),
                    color = MaterialTheme.colorScheme.secondary,
                    trackColor = MaterialTheme.colorScheme.surfaceContainer,
                )
            }
        }

        PortalQuickLinksBar(
            currentUrl = webState.currentUrl,
            pinnedBookmarks = pinnedBookmarks,
            onOpenUrl = onOpenUrl,
        )

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            PullToRefreshBox(
                isRefreshing = webState.isLoading && webState.progress < 90,
                onRefresh = onReload,
                modifier = Modifier.fillMaxSize(),
            ) {
                AndroidView(
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("portal_webview"),
                    factory = { ctx ->
                        createConfiguredWebView(
                            context = ctx,
                            onProgress = onProgress,
                            onPageStarted = onPageStarted,
                            onPageFinished = onPageFinished,
                            onTitleChanged = onTitleChanged,
                            onHistoryStateChanged = onHistoryStateChanged,
                            onError = onError,
                            onOpenFileChooser = { callback, acceptTypes ->
                                filePathCallback?.onReceiveValue(null)
                                filePathCallback = callback
                                val types = acceptTypes
                                    ?.filter { it.isNotBlank() }
                                    ?.toTypedArray()
                                    ?.takeIf { it.isNotEmpty() }
                                    ?: arrayOf("*/*")
                                runCatching {
                                    filePickerLauncher.launch(types)
                                }.onFailure {
                                    callback.onReceiveValue(null)
                                    filePathCallback = null
                                    onShowMessage("Gagal membuka pemilih berkas")
                                }
                                true
                            },
                            onShowMessage = onShowMessage,
                        ).also { created ->
                            defaultUserAgent = created.settings.userAgentString
                            created.settings.textZoom = preferences.webTextZoom
                            if (preferences.desktopMode) {
                                created.settings.userAgentString = DESKTOP_USER_AGENT
                            }
                            created.loadUrl(AppUrls.PORTAL_URL)
                            webViewRef = created
                        }
                    },
                    update = { view ->
                        view.visibility = if (isVisible && !webState.hasError) View.VISIBLE else View.INVISIBLE
                    },
                )
            }

            androidx.compose.animation.AnimatedVisibility(
                visible = webState.hasError,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier.fillMaxSize(),
            ) {
                Surface(
                    color = MaterialTheme.colorScheme.background,
                    modifier = Modifier.fillMaxSize(),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        PortalEmptyState(
                            title = stringResource(R.string.msg_offline_title),
                            body = webState.errorMessage ?: stringResource(R.string.msg_offline_body),
                            actionLabel = stringResource(R.string.action_retry),
                            actionTestTag = "retry_portal_button",
                            onAction = onReload,
                        )
                        OutlinedButton(
                            onClick = { openExternalUrl(context, webState.currentUrl, onShowMessage) },
                            modifier = Modifier.testTag("offline_open_browser_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.OpenInBrowser,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(stringResource(R.string.action_open_browser))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PortalTopBar(
    webState: WebPageState,
    isBookmarked: Boolean,
    desktopMode: Boolean,
    menuExpanded: Boolean,
    onMenuExpandedChange: (Boolean) -> Unit,
    onToggleBookmark: () -> Unit,
    onShare: () -> Unit,
    onGoHome: () -> Unit,
    onGoWebsite: () -> Unit,
    onReload: () -> Unit,
    onGoBack: () -> Unit,
    onGoForward: () -> Unit,
    onToggleDesktopMode: () -> Unit,
    onOpenBrowser: () -> Unit,
    onClearCache: () -> Unit,
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 14.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(11.dp))
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center,
            ) {
                LocalDrawableImage(
                    drawableRes = R.drawable.spensa_icon_fg_1798618263898,
                    contentDescription = "Logo Spensa Apps",
                    modifier = Modifier.size(38.dp),
                )
            }

            Spacer(modifier = Modifier.width(10.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = webState.currentTitle,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    if (webState.currentUrl.startsWith("https://", ignoreCase = true)) {
                        Icon(
                            imageVector = Icons.Rounded.Lock,
                            contentDescription = "Koneksi aman HTTPS",
                            tint = MaterialTheme.colorScheme.tertiary,
                            modifier = Modifier.size(12.dp),
                        )
                    }
                    Text(
                        text = AppUrls.shortDisplayUrl(webState.currentUrl),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            IconButton(
                onClick = onToggleBookmark,
                modifier = Modifier.testTag("toggle_bookmark_button"),
            ) {
                Icon(
                    imageVector = if (isBookmarked) Icons.Rounded.Bookmark else Icons.Outlined.BookmarkBorder,
                    contentDescription = stringResource(
                        if (isBookmarked) R.string.action_bookmark_remove else R.string.action_bookmark_add
                    ),
                    tint = if (isBookmarked) {
                        MaterialTheme.colorScheme.secondary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                )
            }

            IconButton(
                onClick = onReload,
                modifier = Modifier.testTag("reload_portal_button"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Refresh,
                    contentDescription = stringResource(R.string.action_reload),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            Box {
                IconButton(
                    onClick = { onMenuExpandedChange(true) },
                    modifier = Modifier.testTag("portal_more_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.MoreVert,
                        contentDescription = stringResource(R.string.action_more_options),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                DropdownMenu(
                    expanded = menuExpanded,
                    onDismissRequest = { onMenuExpandedChange(false) },
                ) {
                    if (webState.canGoBack) {
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.action_back)) },
                            leadingIcon = { Icon(Icons.AutoMirrored.Rounded.ArrowBack, null) },
                            onClick = {
                                onMenuExpandedChange(false)
                                onGoBack()
                            },
                        )
                    }
                    if (webState.canGoForward) {
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.action_forward)) },
                            leadingIcon = { Icon(Icons.AutoMirrored.Rounded.ArrowForward, null) },
                            onClick = {
                                onMenuExpandedChange(false)
                                onGoForward()
                            },
                        )
                    }
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.action_home)) },
                        leadingIcon = { Icon(Icons.Rounded.Apps, null) },
                        onClick = {
                            onMenuExpandedChange(false)
                            onGoHome()
                        },
                    )
                    DropdownMenuItem(
                        text = { Text("Website Sekolah") },
                        leadingIcon = { Icon(Icons.Outlined.Public, null) },
                        onClick = {
                            onMenuExpandedChange(false)
                            onGoWebsite()
                        },
                    )
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.action_share)) },
                        leadingIcon = { Icon(Icons.Outlined.Share, null) },
                        onClick = {
                            onMenuExpandedChange(false)
                            onShare()
                        },
                    )
                    DropdownMenuItem(
                        text = {
                            Text(
                                stringResource(
                                    if (desktopMode) R.string.action_mobile_mode else R.string.action_desktop_mode
                                )
                            )
                        },
                        leadingIcon = {
                            Icon(
                                if (desktopMode) Icons.Outlined.PhoneAndroid else Icons.Outlined.DesktopWindows,
                                null,
                            )
                        },
                        onClick = {
                            onMenuExpandedChange(false)
                            onToggleDesktopMode()
                        },
                    )
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.action_open_browser)) },
                        leadingIcon = { Icon(Icons.Outlined.OpenInBrowser, null) },
                        onClick = {
                            onMenuExpandedChange(false)
                            onOpenBrowser()
                        },
                    )
                    HorizontalDivider()
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.action_clear_cache)) },
                        leadingIcon = { Icon(Icons.Outlined.DeleteOutline, null) },
                        onClick = {
                            onMenuExpandedChange(false)
                            onClearCache()
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun PortalQuickLinksBar(
    currentUrl: String,
    pinnedBookmarks: List<BookmarkEntity>,
    onOpenUrl: (String) -> Unit,
) {
    val cleanCurrent = currentUrl.trimEnd('/')
    Surface(color = MaterialTheme.colorScheme.surface) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 12.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val isPortal = cleanCurrent == AppUrls.PORTAL_URL.trimEnd('/')
            FilterChip(
                selected = isPortal,
                onClick = { onOpenUrl(AppUrls.PORTAL_URL) },
                label = { Text("Aplikasi") },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Rounded.Apps,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = MaterialTheme.colorScheme.primary,
                    selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                    selectedLeadingIconColor = MaterialTheme.colorScheme.onPrimary,
                ),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("chip_portal_aplikasi"),
            )

            val isWebsite = cleanCurrent == AppUrls.WEBSITE_URL.trimEnd('/')
            FilterChip(
                selected = isWebsite,
                onClick = { onOpenUrl(AppUrls.WEBSITE_URL) },
                label = { Text("Web Utama") },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Rounded.Public,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = MaterialTheme.colorScheme.primary,
                    selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                    selectedLeadingIconColor = MaterialTheme.colorScheme.onPrimary,
                ),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("chip_web_utama"),
            )

            pinnedBookmarks.forEach { bookmark ->
                val isSelected = cleanCurrent == bookmark.url.trimEnd('/')
                FilterChip(
                    selected = isSelected,
                    onClick = { onOpenUrl(bookmark.url) },
                    label = {
                        Text(
                            text = bookmark.title,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.PushPin,
                            contentDescription = null,
                            modifier = Modifier.size(15.dp),
                        )
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                        selectedLabelColor = MaterialTheme.colorScheme.onSecondaryContainer,
                        selectedLeadingIconColor = MaterialTheme.colorScheme.onSecondaryContainer,
                    ),
                    modifier = Modifier.minimumInteractiveComponentSize(),
                )
            }
        }
    }
}

@SuppressLint("SetJavaScriptEnabled")
private fun createConfiguredWebView(
    context: Context,
    onProgress: (Int) -> Unit,
    onPageStarted: (String) -> Unit,
    onPageFinished: (String, String?, Boolean, Boolean) -> Unit,
    onTitleChanged: (String?) -> Unit,
    onHistoryStateChanged: (Boolean, Boolean) -> Unit,
    onError: (String) -> Unit,
    onOpenFileChooser: (ValueCallback<Array<Uri>>, Array<String>?) -> Boolean,
    onShowMessage: (String) -> Unit,
): WebView {
    return WebView(context).apply {
        layoutParams = ViewGroup.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.MATCH_PARENT,
        )

        settings.apply {
            javaScriptEnabled = true
            domStorageEnabled = true
            loadsImagesAutomatically = true
            useWideViewPort = true
            loadWithOverviewMode = true
            setSupportZoom(true)
            builtInZoomControls = true
            displayZoomControls = false
            allowFileAccess = false
            allowContentAccess = true
            mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
            cacheMode = WebSettings.LOAD_DEFAULT
            mediaPlaybackRequiresUserGesture = true
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                safeBrowsingEnabled = true
            }
        }

        val webViewInstance = this
        CookieManager.getInstance().apply {
            setAcceptCookie(true)
            setAcceptThirdPartyCookies(webViewInstance, true)
        }

        webChromeClient = object : WebChromeClient() {
            override fun onProgressChanged(view: WebView?, newProgress: Int) {
                onProgress(newProgress)
            }

            override fun onReceivedTitle(view: WebView?, title: String?) {
                onTitleChanged(title)
            }

            override fun onShowFileChooser(
                webView: WebView?,
                filePathCallback: ValueCallback<Array<Uri>>?,
                fileChooserParams: FileChooserParams?,
            ): Boolean {
                if (filePathCallback == null) return false
                return onOpenFileChooser(filePathCallback, fileChooserParams?.acceptTypes)
            }
        }

        webViewClient = object : WebViewClient() {
            override fun shouldOverrideUrlLoading(
                view: WebView?,
                request: WebResourceRequest?,
            ): Boolean {
                val uri = request?.url ?: return false
                val scheme = uri.scheme?.lowercase().orEmpty()
                if (scheme == "http" || scheme == "https") {
                    return false
                }
                if (scheme == "intent") {
                    runCatching {
                        val intent = Intent.parseUri(uri.toString(), Intent.URI_INTENT_SCHEME)
                        val resolved = intent.resolveActivity(context.packageManager)
                        if (resolved != null) {
                            context.startActivity(intent)
                        } else {
                            val fallbackUrl = intent.getStringExtra("browser_fallback_url")
                            if (!fallbackUrl.isNullOrBlank()) {
                                view?.loadUrl(fallbackUrl)
                            }
                        }
                    }.onFailure {
                        onShowMessage("Tidak ada aplikasi yang dapat membuka tautan ini")
                    }
                    return true
                }
                openExternalUrl(context, uri.toString(), onShowMessage)
                return true
            }

            override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                if (!url.isNullOrBlank()) {
                    onPageStarted(url)
                    onHistoryStateChanged(view?.canGoBack() == true, view?.canGoForward() == true)
                }
            }

            override fun onPageFinished(view: WebView?, url: String?) {
                if (!url.isNullOrBlank()) {
                    onPageFinished(
                        url,
                        view?.title,
                        view?.canGoBack() == true,
                        view?.canGoForward() == true,
                    )
                }
            }

            override fun onReceivedError(
                view: WebView?,
                request: WebResourceRequest?,
                error: WebResourceError?,
            ) {
                if (request?.isForMainFrame == true) {
                    val friendly = when (error?.errorCode) {
                        ERROR_HOST_LOOKUP,
                        ERROR_CONNECT,
                        ERROR_IO,
                        -> "Tidak dapat terhubung ke server sekolah. Periksa koneksi internet Anda lalu coba lagi."
                        ERROR_TIMEOUT -> "Waktu koneksi habis. Coba muat ulang halaman beberapa saat lagi."
                        else -> "Halaman sementara belum dapat dimuat. Pastikan koneksi internet stabil."
                    }
                    onError(friendly)
                }
            }

            override fun onReceivedSslError(
                view: WebView?,
                handler: SslErrorHandler?,
                error: SslError?,
            ) {
                handler?.cancel()
                onError("Koneksi tidak aman (SSL tidak valid). Demi keamanan, halaman diblokir.")
            }
        }

        setDownloadListener { url, userAgent, contentDisposition, mimeType, _ ->
            runCatching {
                val uri = Uri.parse(url)
                if (uri.scheme != "https" && uri.scheme != "http") {
                    openExternalUrl(context, url, onShowMessage)
                    return@runCatching
                }
                val fileName = URLUtil.guessFileName(url, contentDisposition, mimeType)
                val request = DownloadManager.Request(uri).apply {
                    setMimeType(mimeType)
                    addRequestHeader("User-Agent", userAgent)
                    val cookies = CookieManager.getInstance().getCookie(url)
                    if (!cookies.isNullOrBlank()) {
                        addRequestHeader("Cookie", cookies)
                    }
                    setTitle(fileName)
                    setDescription("Mengunduh dari Portal SMPN 1 Banjarmasin")
                    setNotificationVisibility(
                        DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED
                    )
                    setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, fileName)
                }
                val dm = context.getSystemService(Context.DOWNLOAD_SERVICE) as? DownloadManager
                dm?.enqueue(request)
                onShowMessage("Mengunduh $fileName…")
            }.onFailure {
                openExternalUrl(context, url, onShowMessage)
            }
        }
    }
}
