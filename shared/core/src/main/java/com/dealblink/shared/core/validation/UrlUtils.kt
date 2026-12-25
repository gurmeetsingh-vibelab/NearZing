package com.dealblink.shared.core.validation

import java.net.URI
import java.util.Locale

/**
 * Security helper for validating user- or merchant-supplied external URLs before
 * launching Android ACTION_VIEW intents. Blocks dangerous schemes such as
 * `javascript:`, `file:`, `content:`, `intent:`, and `data:`.
 */
object UrlUtils {

    fun isSafeExternalUrl(url: String?): Boolean {
        val raw = url?.trim().orEmpty()
        if (raw.isEmpty() || raw.length > 2048 || raw.any { it.isWhitespace() || it.isISOControl() }) {
            return false
        }
        val uri = runCatching { URI(raw) }.getOrNull() ?: return false
        val scheme = uri.scheme?.lowercase(Locale.ROOT) ?: return false
        if (scheme != "https" && scheme != "http") return false
        val host = uri.host?.trim().orEmpty()
        if (host.isEmpty() || !host.contains('.')) return false
        return true
    }

    /**
     * Normalizes a merchant-entered website URL by prepending `https://` when no scheme
     * is provided, and returns `null` if the resulting URL is unsafe or malformed.
     */
    fun normalizeSafeWebsiteUrl(rawUrl: String?): String? {
        val trimmed = rawUrl?.trim().orEmpty()
        if (trimmed.isEmpty()) return null
        val candidate = if (trimmed.contains("://")) trimmed else "https://$trimmed"
        return candidate.takeIf { isSafeExternalUrl(it) }
    }
}
