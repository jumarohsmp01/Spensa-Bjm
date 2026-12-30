package com.example.data

import android.net.Uri

object AppUrls {
    const val PORTAL_URL = "https://smpn1banjarmasin.sch.id/aplikasi"
    const val WEBSITE_URL = "https://smpn1banjarmasin.sch.id/"
    const val SCHOOL_HOST = "smpn1banjarmasin.sch.id"

    fun normalizeUrl(raw: String): String {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return PORTAL_URL
        val withScheme = if (trimmed.startsWith("http://", ignoreCase = true) ||
            trimmed.startsWith("https://", ignoreCase = true)
        ) {
            trimmed
        } else {
            "https://$trimmed"
        }
        return withScheme
    }

    fun isValidWebUrl(raw: String): Boolean {
        val normalized = normalizeUrl(raw)
        val uri = runCatching { Uri.parse(normalized) }.getOrNull() ?: return false
        val scheme = uri.scheme?.lowercase()
        val host = uri.host
        return (scheme == "https" || scheme == "http") && !host.isNullOrBlank() && host.contains('.')
    }

    fun isInternalSchoolHost(host: String?): Boolean {
        if (host.isNullOrBlank()) return false
        val lower = host.lowercase()
        return lower == SCHOOL_HOST || lower.endsWith(".$SCHOOL_HOST")
    }

    fun shortDisplayUrl(url: String): String {
        return runCatching {
            val uri = Uri.parse(url)
            val host = uri.host?.removePrefix("www.") ?: url
            val path = uri.path?.takeIf { it.isNotBlank() && it != "/" }.orEmpty()
            (host + path).trimEnd('/')
        }.getOrDefault(url)
    }
}
