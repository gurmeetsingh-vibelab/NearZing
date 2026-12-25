package com.dealblink.shared.firebase.repository

import com.dealblink.shared.core.data.model.BookmarkType
import com.dealblink.shared.core.data.model.CustomerBookmark
import kotlinx.coroutines.flow.Flow

interface BookmarkRepository {
    suspend fun addBookmark(bookmark: CustomerBookmark): Result<CustomerBookmark>
    suspend fun removeBookmark(bookmarkId: String): Result<Unit>
    suspend fun getBookmarksByCustomer(customerId: String): Result<List<CustomerBookmark>>
    suspend fun getBookmarksByType(customerId: String, type: BookmarkType): Result<List<CustomerBookmark>>
    suspend fun isBookmarked(customerId: String, shopId: String, offerId: String? = null, eventId: String? = null): Result<Boolean>
    suspend fun addBookmark(customerId: String, shopId: String, shopName: String): Result<CustomerBookmark>
    suspend fun removeBookmark(customerId: String, shopId: String): Result<Unit>
    suspend fun isShopBookmarked(customerId: String, shopId: String): Result<Boolean>

    /**
     * Idempotently toggles a bookmark using a deterministic document ID while cleanly
     * removing any legacy random-ID duplicates.
     * Returns `true` if the item is now bookmarked, `false` if it was removed.
     */
    suspend fun toggleBookmark(
        userId: String,
        itemId: String,
        type: BookmarkType,
        shopId: String = itemId
    ): Result<Boolean>

    fun observeBookmarksByCustomer(customerId: String): Flow<List<CustomerBookmark>>
    fun observeBookmarkedShopIds(userId: String): Flow<Set<String>>
    fun observeBookmarkedOfferIds(userId: String): Flow<Set<String>>
    fun observeBookmarkedEventIds(userId: String): Flow<Set<String>>
}
