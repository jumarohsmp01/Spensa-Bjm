package com.example.data

import com.example.data.local.BookmarkEntity
import com.example.data.local.HistoryEntity
import com.example.data.local.PortalDao
import kotlinx.coroutines.flow.Flow

class PortalRepository(private val dao: PortalDao) {
    val bookmarks: Flow<List<BookmarkEntity>> = dao.observeBookmarks()
    val history: Flow<List<HistoryEntity>> = dao.observeHistory()

    suspend fun toggleBookmark(url: String, title: String): Boolean {
        val cleanUrl = url.trim()
        if (cleanUrl.isBlank()) return false
        val existing = dao.getBookmarkByUrl(cleanUrl)
        return if (existing != null) {
            dao.deleteBookmarkById(existing.id)
            false
        } else {
            val safeTitle = title.ifBlank { AppUrls.shortDisplayUrl(cleanUrl) }
            dao.insertBookmark(BookmarkEntity(title = safeTitle, url = cleanUrl))
            true
        }
    }

    suspend fun saveBookmark(title: String, url: String, isPinned: Boolean = false) {
        val cleanUrl = AppUrls.normalizeUrl(url)
        val safeTitle = title.trim().ifBlank { AppUrls.shortDisplayUrl(cleanUrl) }
        val existing = dao.getBookmarkByUrl(cleanUrl)
        if (existing != null) {
            dao.updateBookmark(existing.copy(title = safeTitle, isPinned = isPinned))
        } else {
            dao.insertBookmark(BookmarkEntity(title = safeTitle, url = cleanUrl, isPinned = isPinned))
        }
    }

    suspend fun updateBookmark(bookmark: BookmarkEntity) {
        dao.updateBookmark(bookmark)
    }

    suspend fun deleteBookmark(id: Long) {
        dao.deleteBookmarkById(id)
    }

    suspend fun recordVisit(title: String, url: String) {
        val cleanUrl = url.trim()
        if (!cleanUrl.startsWith("http://") && !cleanUrl.startsWith("https://")) return
        val safeTitle = title.trim().ifBlank { AppUrls.shortDisplayUrl(cleanUrl) }
        dao.deleteHistoryByUrl(cleanUrl)
        dao.insertHistory(HistoryEntity(title = safeTitle, url = cleanUrl))
    }

    suspend fun deleteHistoryItem(id: Long) {
        dao.deleteHistoryById(id)
    }

    suspend fun clearHistory() {
        dao.clearAllHistory()
    }
}
