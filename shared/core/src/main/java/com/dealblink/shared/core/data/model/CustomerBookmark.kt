package com.dealblink.shared.core.data.model

import android.os.Parcelable
import com.google.firebase.firestore.IgnoreExtraProperties
import kotlinx.parcelize.Parcelize

@IgnoreExtraProperties
@Parcelize
data class CustomerBookmark(
    val id: String = "",
    val customerId: String = "",
    val shopId: String = "",
    val offerId: String? = null,
    val eventId: String? = null,
    val bookmarkType: BookmarkType = BookmarkType.SHOP,
    val createdAt: Long = System.currentTimeMillis(),
    val targetId: String = ""
) : Parcelable {
    companion object {
        fun deterministicId(
            customerId: String,
            type: BookmarkType,
            targetId: String
        ): String = "${customerId}_${type.name}_$targetId"
    }
}

enum class BookmarkType {
    SHOP,
    OFFER,
    EVENT
}

/**
 * Resolves the canonical target item ID for both new bookmarks (with explicit [CustomerBookmark.targetId])
 * and legacy bookmarks (where only `shopId`, `offerId`, or `eventId` was stored).
 */
fun CustomerBookmark.resolvedTargetId(): String {
    if (targetId.isNotBlank()) return targetId.trim()
    return when (bookmarkType) {
        BookmarkType.OFFER -> offerId?.takeIf { it.isNotBlank() } ?: shopId
        BookmarkType.EVENT -> eventId?.takeIf { it.isNotBlank() } ?: shopId
        BookmarkType.SHOP -> shopId
    }.trim()
}
