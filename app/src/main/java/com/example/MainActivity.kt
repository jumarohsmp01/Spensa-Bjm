package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.ThemeMode
import com.example.ui.AppDestination
import com.example.ui.SpensaViewModel
import com.example.ui.screens.BookmarksScreen
import com.example.ui.screens.HistoryScreen
import com.example.ui.screens.PortalScreen
import com.example.ui.screens.SchoolInfoScreen
import com.example.ui.theme.SpensaAppsTheme

class MainActivity : ComponentActivity() {

    private val viewModel: SpensaViewModel by viewModels {
        val container = (application as SpensaApplication).container
        SpensaViewModel.Factory(
            portalRepository = container.portalRepository,
            preferencesRepository = container.preferencesRepository,
        )
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val preferences by viewModel.preferences.collectAsStateWithLifecycle()
            val darkTheme = when (preferences.themeMode) {
                ThemeMode.SYSTEM -> isSystemInDarkTheme()
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
            }
            SpensaAppsTheme(darkTheme = darkTheme) {
                SpensaAppRoot(viewModel = viewModel)
            }
        }
    }
}

@Composable
private fun SpensaAppRoot(viewModel: SpensaViewModel) {
    val selectedDestination by viewModel.selectedDestination.collectAsStateWithLifecycle()
    val webState by viewModel.webState.collectAsStateWithLifecycle()
    val bookmarks by viewModel.bookmarks.collectAsStateWithLifecycle()
    val history by viewModel.history.collectAsStateWithLifecycle()
    val preferences by viewModel.preferences.collectAsStateWithLifecycle()
    val isBookmarked by viewModel.isCurrentPageBookmarked.collectAsStateWithLifecycle()

    val pinnedBookmarks by remember(bookmarks) {
        derivedStateOf { bookmarks.filter { it.isPinned }.take(4) }
    }

    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(viewModel.snackbarMessages) {
        viewModel.snackbarMessages.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    BackHandler(enabled = selectedDestination != AppDestination.PORTAL) {
        viewModel.selectDestination(AppDestination.PORTAL)
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavigationRail = maxWidth >= 600.dp

        if (useNavigationRail) {
            Scaffold(
                snackbarHost = { SnackbarHost(snackbarHostState) },
                contentWindowInsets = WindowInsets.safeDrawing,
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                ) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface,
                    ) {
                        AppDestination.entries.forEach { dest ->
                            val selected = selectedDestination == dest
                            NavigationRailItem(
                                selected = selected,
                                onClick = { viewModel.selectDestination(dest) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = stringResource(dest.labelRes),
                                    )
                                },
                                label = { Text(stringResource(dest.labelRes)) },
                                modifier = Modifier.testTag(dest.testTag),
                            )
                        }
                    }

                    Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                        AppContentPane(
                            selectedDestination = selectedDestination,
                            webState = webState,
                            bookmarks = bookmarks,
                            pinnedBookmarks = pinnedBookmarks,
                            history = history,
                            preferences = preferences,
                            isBookmarked = isBookmarked,
                            viewModel = viewModel,
                        )
                    }
                }
            }
        } else {
            Scaffold(
                snackbarHost = { SnackbarHost(snackbarHostState) },
                bottomBar = {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface,
                        windowInsets = WindowInsets.navigationBars,
                    ) {
                        AppDestination.entries.forEach { dest ->
                            val selected = selectedDestination == dest
                            NavigationBarItem(
                                selected = selected,
                                onClick = { viewModel.selectDestination(dest) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = stringResource(dest.labelRes),
                                    )
                                },
                                label = { Text(stringResource(dest.labelRes)) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = MaterialTheme.colorScheme.primary,
                                    selectedTextColor = MaterialTheme.colorScheme.primary,
                                    indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                ),
                                modifier = Modifier.testTag(dest.testTag),
                            )
                        }
                    }
                },
                contentWindowInsets = WindowInsets(0, 0, 0, 0),
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .statusBarsPadding(),
                ) {
                    AppContentPane(
                        selectedDestination = selectedDestination,
                        webState = webState,
                        bookmarks = bookmarks,
                        pinnedBookmarks = pinnedBookmarks,
                        history = history,
                        preferences = preferences,
                        isBookmarked = isBookmarked,
                        viewModel = viewModel,
                    )
                }
            }
        }
    }
}

@Composable
private fun AppContentPane(
    selectedDestination: AppDestination,
    webState: com.example.ui.WebPageState,
    bookmarks: List<com.example.data.local.BookmarkEntity>,
    pinnedBookmarks: List<com.example.data.local.BookmarkEntity>,
    history: List<com.example.data.local.HistoryEntity>,
    preferences: com.example.data.UserPreferences,
    isBookmarked: Boolean,
    viewModel: SpensaViewModel,
) {
    Box(modifier = Modifier.fillMaxSize()) {
        // Keep PortalScreen mounted so WebView session and scroll position survive tab switches.
        PortalScreen(
            isVisible = selectedDestination == AppDestination.PORTAL,
            webState = webState,
            preferences = preferences,
            isBookmarked = isBookmarked,
            pinnedBookmarks = pinnedBookmarks,
            webCommands = viewModel.webCommands,
            onProgress = viewModel::onWebProgress,
            onPageStarted = viewModel::onPageStarted,
            onPageFinished = viewModel::onPageFinished,
            onTitleChanged = viewModel::onTitleChanged,
            onHistoryStateChanged = viewModel::onHistoryStateChanged,
            onError = viewModel::onWebError,
            onToggleBookmark = viewModel::toggleCurrentBookmark,
            onOpenUrl = viewModel::openUrlInPortal,
            onReload = viewModel::reloadPortal,
            onToggleDesktopMode = { viewModel.setDesktopMode(!preferences.desktopMode) },
            onClearCache = viewModel::requestClearCache,
            onShowMessage = viewModel::showMessage,
        )

        when (selectedDestination) {
            AppDestination.PORTAL -> Unit
            AppDestination.BOOKMARKS -> {
                BookmarksScreen(
                    bookmarks = bookmarks,
                    currentPortalUrl = webState.currentUrl,
                    currentPortalTitle = webState.currentTitle,
                    onOpenUrl = viewModel::openUrlInPortal,
                    onSaveBookmark = viewModel::saveBookmark,
                    onUpdateBookmark = viewModel::updateBookmark,
                    onTogglePin = viewModel::togglePinBookmark,
                    onDeleteBookmark = viewModel::deleteBookmark,
                )
            }
            AppDestination.HISTORY -> {
                HistoryScreen(
                    history = history,
                    onOpenUrl = viewModel::openUrlInPortal,
                    onDeleteItem = viewModel::deleteHistoryItem,
                    onClearAll = viewModel::clearHistory,
                    onGoPortal = { viewModel.selectDestination(AppDestination.PORTAL) },
                )
            }
            AppDestination.INFO -> {
                SchoolInfoScreen(
                    preferences = preferences,
                    onOpenUrl = viewModel::openUrlInPortal,
                    onThemeModeChange = viewModel::setThemeMode,
                    onDesktopModeChange = viewModel::setDesktopMode,
                    onWebTextZoomChange = viewModel::setWebTextZoom,
                    onClearCache = viewModel::requestClearCache,
                    onShowMessage = viewModel::showMessage,
                )
            }
        }
    }
}
