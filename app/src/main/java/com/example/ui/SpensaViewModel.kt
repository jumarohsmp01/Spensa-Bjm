package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.AppUrls
import com.example.data.PortalRepository
import com.example.data.ThemeMode
import com.example.data.UserPreferences
import com.example.data.UserPreferencesRepository
import com.example.data.local.BookmarkEntity
import com.example.data.local.HistoryEntity
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class SpensaViewModel(
    private val portalRepository: PortalRepository,
    private val preferencesRepository: UserPreferencesRepository,
) : ViewModel() {

    private val _selectedDestination = MutableStateFlow(AppDestination.PORTAL)
    val selectedDestination: StateFlow<AppDestination> = _selectedDestination.asStateFlow()

    private val _webState = MutableStateFlow(WebPageState())
    val webState: StateFlow<WebPageState> = _webState.asStateFlow()

    private val _webCommands = MutableSharedFlow<WebCommand>(extraBufferCapacity = 8)
    val webCommands: SharedFlow<WebCommand> = _webCommands.asSharedFlow()

    private val _snackbarMessages = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val snackbarMessages: SharedFlow<String> = _snackbarMessages.asSharedFlow()

    val bookmarks: StateFlow<List<BookmarkEntity>> = portalRepository.bookmarks
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList(),
        )

    val history: StateFlow<List<HistoryEntity>> = portalRepository.history
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList(),
        )

    val preferences: StateFlow<UserPreferences> = preferencesRepository.preferences
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = UserPreferences(),
        )

    val isCurrentPageBookmarked: StateFlow<Boolean> = combine(
        _webState,
        bookmarks,
    ) { page, list ->
        val clean = page.currentUrl.trimEnd('/')
        list.any { it.url.trimEnd('/') == clean }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = false,
    )

    fun selectDestination(destination: AppDestination) {
        _selectedDestination.value = destination
    }

    fun openUrlInPortal(rawUrl: String) {
        val url = AppUrls.normalizeUrl(rawUrl)
        _selectedDestination.value = AppDestination.PORTAL
        _webState.update { it.copy(hasError = false, errorMessage = null, currentUrl = url) }
        _webCommands.tryEmit(WebCommand.LoadUrl(url))
    }

    fun reloadPortal() {
        _webState.update { it.copy(hasError = false, errorMessage = null) }
        _webCommands.tryEmit(WebCommand.Reload)
    }

    fun goBackInPortal() {
        _webCommands.tryEmit(WebCommand.GoBack)
    }

    fun goForwardInPortal() {
        _webCommands.tryEmit(WebCommand.GoForward)
    }

    fun requestClearCache() {
        _webCommands.tryEmit(WebCommand.ClearCache)
        _snackbarMessages.tryEmit("Cache web berhasil dibersihkan")
    }

    fun onWebProgress(progress: Int) {
        _webState.update {
            it.copy(
                progress = progress.coerceIn(0, 100),
                isLoading = progress in 1..99,
            )
        }
    }

    fun onPageStarted(url: String) {
        _webState.update {
            it.copy(
                currentUrl = url,
                isLoading = true,
                hasError = false,
                errorMessage = null,
            )
        }
    }

    fun onPageFinished(url: String, title: String?, canGoBack: Boolean, canGoForward: Boolean) {
        val cleanTitle = title?.takeIf { it.isNotBlank() && !it.startsWith("http") }
            ?: AppUrls.shortDisplayUrl(url)
        _webState.update {
            it.copy(
                currentUrl = url,
                currentTitle = cleanTitle,
                progress = 100,
                isLoading = false,
                canGoBack = canGoBack,
                canGoForward = canGoForward,
            )
        }
        if (!_webState.value.hasError) {
            viewModelScope.launch {
                portalRepository.recordVisit(cleanTitle, url)
            }
        }
    }

    fun onTitleChanged(title: String?) {
        if (!title.isNullOrBlank() && !title.startsWith("http")) {
            _webState.update { it.copy(currentTitle = title) }
        }
    }

    fun onHistoryStateChanged(canGoBack: Boolean, canGoForward: Boolean) {
        _webState.update { it.copy(canGoBack = canGoBack, canGoForward = canGoForward) }
    }

    fun onWebError(message: String) {
        _webState.update {
            it.copy(
                isLoading = false,
                progress = 0,
                hasError = true,
                errorMessage = message,
            )
        }
    }

    fun toggleCurrentBookmark() {
        val page = _webState.value
        viewModelScope.launch {
            val saved = portalRepository.toggleBookmark(page.currentUrl, page.currentTitle)
            _snackbarMessages.tryEmit(
                if (saved) "Ditambahkan ke Favorit" else "Dihapus dari Favorit"
            )
        }
    }

    fun saveBookmark(title: String, url: String, isPinned: Boolean = false) {
        if (!AppUrls.isValidWebUrl(url)) {
            _snackbarMessages.tryEmit("Masukkan alamat URL yang valid")
            return
        }
        viewModelScope.launch {
            portalRepository.saveBookmark(title, url, isPinned)
            _snackbarMessages.tryEmit("Favorit disimpan")
        }
    }

    fun updateBookmark(bookmark: BookmarkEntity) {
        viewModelScope.launch {
            portalRepository.updateBookmark(bookmark)
            _snackbarMessages.tryEmit("Favorit diperbarui")
        }
    }

    fun togglePinBookmark(bookmark: BookmarkEntity) {
        viewModelScope.launch {
            portalRepository.updateBookmark(bookmark.copy(isPinned = !bookmark.isPinned))
        }
    }

    fun deleteBookmark(id: Long) {
        viewModelScope.launch {
            portalRepository.deleteBookmark(id)
            _snackbarMessages.tryEmit("Favorit dihapus")
        }
    }

    fun deleteHistoryItem(id: Long) {
        viewModelScope.launch {
            portalRepository.deleteHistoryItem(id)
        }
    }

    fun clearHistory() {
        viewModelScope.launch {
            portalRepository.clearHistory()
            _snackbarMessages.tryEmit("Riwayat kunjungan dibersihkan")
        }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { preferencesRepository.setThemeMode(mode) }
    }

    fun setDesktopMode(enabled: Boolean) {
        viewModelScope.launch { preferencesRepository.setDesktopMode(enabled) }
    }

    fun setWebTextZoom(zoom: Int) {
        viewModelScope.launch { preferencesRepository.setWebTextZoom(zoom) }
    }

    fun showMessage(message: String) {
        _snackbarMessages.tryEmit(message)
    }

    class Factory(
        private val portalRepository: PortalRepository,
        private val preferencesRepository: UserPreferencesRepository,
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return SpensaViewModel(portalRepository, preferencesRepository) as T
        }
    }
}
