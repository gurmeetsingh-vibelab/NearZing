package com.dealblink.shared.firebase.repository.impl

import com.dealblink.shared.core.data.model.BookmarkType
import com.dealblink.shared.core.data.model.CustomerBookmark
import com.dealblink.shared.core.data.model.resolvedTargetId
import com.dealblink.shared.firebase.repository.BookmarkRepository
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class BookmarkRepositoryImpl @Inject constructor(
    private val firestore: FirebaseFirestore
) : BookmarkRepository {

    private val bookmarksCollection = firestore.collection("bookmarks")

    override suspend fun addBookmark(bookmark: CustomerBookmark): Result<CustomerBookmark> {
        return try {
            val targetId = bookmark.resolvedTargetId()
            require(bookmark.customerId.isNotBlank() && targetId.isNotBlank()) {
                "Please sign in to save this item."
            }
            val docId = CustomerBookmark.deterministicId(bookmark.customerId, bookmark.bookmarkType, targetId)
            val newBookmark = bookmark.copy(
                id = docId,
                shopId = if (bookmark.bookmarkType == BookmarkType.SHOP) targetId else bookmark.shopId,
                offerId = if (bookmark.bookmarkType == BookmarkType.OFFER) targetId else bookmark.offerId,
                eventId = if (bookmark.bookmarkType == BookmarkType.EVENT) targetId else bookmark.eventId,
                targetId = targetId,
                createdAt = System.currentTimeMillis()
            )

            bookmarksCollection
                .document(docId)
                .set(newBookmark)
                .await()

            Result.success(newBookmark)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun removeBookmark(bookmarkId: String): Result<Unit> {
        return try {
            if (bookmarkId.isBlank()) return Result.success(Unit)
            bookmarksCollection
                .document(bookmarkId)
                .delete()
                .await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun getBookmarksByCustomer(customerId: String): Result<List<CustomerBookmark>> {
        return try {
            if (customerId.isBlank()) return Result.success(emptyList())
            val querySnapshot = bookmarksCollection
                .whereEqualTo("customerId", customerId)
                .get()
                .await()

            val bookmarks = querySnapshot.documents
                .mapNotNull(::toNormalizedBookmark)
                .sortedByDescending { it.createdAt }

            Result.success(bookmarks)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun getBookmarksByType(customerId: String, type: BookmarkType): Result<List<CustomerBookmark>> {
        // Query ONLY single-field `customerId` so this never depends on a composite index.
        return getBookmarksByCustomer(customerId).map { list ->
            list.filter { it.bookmarkType == type }
        }
    }

    override suspend fun isBookmarked(
        customerId: String,
        shopId: String,
        offerId: String?,
        eventId: String?
    ): Result<Boolean> {
        return try {
            if (customerId.isBlank()) return Result.success(false)
            val type = when {
                !offerId.isNullOrBlank() -> BookmarkType.OFFER
                !eventId.isNullOrBlank() -> BookmarkType.EVENT
                else -> BookmarkType.SHOP
            }
            val targetId = offerId?.takeIf { it.isNotBlank() }
                ?: eventId?.takeIf { it.isNotBlank() }
                ?: shopId

            // Single-field `customerId` query avoids PERMISSION_DENIED on non-existent doc `.get()`
            // under older Firestore rules and finds both deterministic and legacy random-ID docs.
            val allCustomer = bookmarksCollection
                .whereEqualTo("customerId", customerId)
                .get()
                .await()

            val exists = allCustomer.documents.any { doc ->
                val bookmark = toNormalizedBookmark(doc) ?: return@any false
                matchesTarget(bookmark, type, targetId)
            }
            Result.success(exists)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun addBookmark(customerId: String, shopId: String, shopName: String): Result<CustomerBookmark> {
        return addBookmark(
            CustomerBookmark(
                customerId = customerId,
                shopId = shopId,
                bookmarkType = BookmarkType.SHOP,
                targetId = shopId
            )
        )
    }

    override suspend fun removeBookmark(customerId: String, shopId: String): Result<Unit> {
        return try {
            if (customerId.isBlank() || shopId.isBlank()) return Result.success(Unit)
            val allCustomer = bookmarksCollection
                .whereEqualTo("customerId", customerId)
                .get()
                .await()

            val matchingDocs = allCustomer.documents.filter { doc ->
                val bookmark = toNormalizedBookmark(doc) ?: return@filter false
                matchesTarget(bookmark, BookmarkType.SHOP, shopId)
            }

            if (matchingDocs.isNotEmpty()) {
                val batch = firestore.batch()
                matchingDocs.forEach { batch.delete(it.reference) }
                batch.commit().await()
            }
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun isShopBookmarked(customerId: String, shopId: String): Result<Boolean> =
        isBookmarked(customerId = customerId, shopId = shopId, offerId = null, eventId = null)

    override suspend fun toggleBookmark(
        userId: String,
        itemId: String,
        type: BookmarkType,
        shopId: String
    ): Result<Boolean> {
        return try {
            val cleanUserId = userId.trim()
            val cleanItemId = itemId.trim()
            val cleanShopId = shopId.trim()
            require(cleanUserId.isNotBlank() && cleanItemId.isNotBlank()) {
                "Please sign in to save this item."
            }

            // Always inspect existing bookmarks via single-field `customerId` query.
            // Never call `.document(docId).get()` on a non-existent doc because Firestore rules
            // checking `resource.data.customerId == request.auth.uid` reject null reads.
            val allCustomerDocs = bookmarksCollection
                .whereEqualTo("customerId", cleanUserId)
                .get()
                .await()
                .documents

            val docId = CustomerBookmark.deterministicId(cleanUserId, type, cleanItemId)
            val matchingDocs = allCustomerDocs.filter { doc ->
                if (doc.id == docId) return@filter true
                val bookmark = toNormalizedBookmark(doc) ?: return@filter false
                matchesTarget(bookmark, type, cleanItemId)
            }

            if (matchingDocs.isNotEmpty()) {
                val batch = firestore.batch()
                matchingDocs.forEach { batch.delete(it.reference) }
                batch.commit().await()
                return Result.success(false)
            }

            val resolvedShopId = if (type == BookmarkType.SHOP) cleanItemId else cleanShopId
            val bookmark = CustomerBookmark(
                id = docId,
                customerId = cleanUserId,
                shopId = resolvedShopId,
                offerId = if (type == BookmarkType.OFFER) cleanItemId else null,
                eventId = if (type == BookmarkType.EVENT) cleanItemId else null,
                bookmarkType = type,
                createdAt = System.currentTimeMillis(),
                targetId = cleanItemId
            )
            bookmarksCollection.document(docId).set(bookmark).await()
            Result.success(true)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override fun observeBookmarksByCustomer(customerId: String): Flow<List<CustomerBookmark>> = callbackFlow {
        if (customerId.isBlank()) {
            trySend(emptyList())
            close()
            return@callbackFlow
        }
        val listener = bookmarksCollection
            .whereEqualTo("customerId", customerId)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    close(error)
                    return@addSnapshotListener
                }

                val bookmarks = snapshot?.documents
                    ?.mapNotNull(::toNormalizedBookmark)
                    ?.sortedByDescending { it.createdAt }
                    ?: emptyList()

                trySend(bookmarks)
            }

        awaitClose { listener.remove() }
    }

    override fun observeBookmarkedShopIds(userId: String): Flow<Set<String>> =
        observeBookmarksByCustomer(userId).map { list ->
            list.filter { it.bookmarkType == BookmarkType.SHOP }
                .mapNotNull { it.resolvedTargetId().takeIf(String::isNotBlank) }
                .toSet()
        }

    override fun observeBookmarkedOfferIds(userId: String): Flow<Set<String>> =
        observeBookmarksByCustomer(userId).map { list ->
            list.filter { it.bookmarkType == BookmarkType.OFFER }
                .mapNotNull { it.resolvedTargetId().takeIf(String::isNotBlank) }
                .toSet()
        }

    override fun observeBookmarkedEventIds(userId: String): Flow<Set<String>> =
        observeBookmarksByCustomer(userId).map { list ->
            list.filter { it.bookmarkType == BookmarkType.EVENT }
                .mapNotNull { it.resolvedTargetId().takeIf(String::isNotBlank) }
                .toSet()
        }

    private fun toNormalizedBookmark(document: DocumentSnapshot): CustomerBookmark? {
        val raw = document.toObject(CustomerBookmark::class.java) ?: return null
        val target = raw.resolvedTargetId()
        return raw.copy(
            id = raw.id.ifBlank { document.id },
            shopId = if (raw.bookmarkType == BookmarkType.SHOP && raw.shopId.isBlank()) target else raw.shopId,
            offerId = if (raw.bookmarkType == BookmarkType.OFFER && raw.offerId.isNullOrBlank()) target.ifBlank { null } else raw.offerId,
            eventId = if (raw.bookmarkType == BookmarkType.EVENT && raw.eventId.isNullOrBlank()) target.ifBlank { null } else raw.eventId,
            targetId = target
        )
    }

    private fun matchesTarget(
        bookmark: CustomerBookmark,
        type: BookmarkType,
        itemId: String
    ): Boolean {
        if (bookmark.bookmarkType != type) return false
        val target = bookmark.resolvedTargetId()
        if (target == itemId) return true
        return when (type) {
            BookmarkType.SHOP -> bookmark.shopId == itemId
            BookmarkType.OFFER -> bookmark.offerId == itemId
            BookmarkType.EVENT -> bookmark.eventId == itemId
        }
    }
}
