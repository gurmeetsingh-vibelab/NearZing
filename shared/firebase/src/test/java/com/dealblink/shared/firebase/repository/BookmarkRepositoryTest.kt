package com.dealblink.shared.firebase.repository

import com.dealblink.shared.core.data.model.BookmarkType
import com.dealblink.shared.core.data.model.CustomerBookmark
import com.dealblink.shared.firebase.repository.impl.BookmarkRepositoryImpl
import com.google.android.gms.tasks.Tasks
import com.google.firebase.firestore.CollectionReference
import com.google.firebase.firestore.DocumentReference
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.QuerySnapshot
import com.google.firebase.firestore.WriteBatch
import io.mockk.every
import io.mockk.mockk
import io.mockk.slot
import io.mockk.verify
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class BookmarkRepositoryTest {

    private lateinit var mockFirestore: FirebaseFirestore
    private lateinit var mockCollection: CollectionReference
    private lateinit var mockQuery: Query
    private lateinit var repository: BookmarkRepositoryImpl

    @Before
    fun setup() {
        mockFirestore = mockk(relaxed = true)
        mockCollection = mockk(relaxed = true)
        mockQuery = mockk(relaxed = true)
        every { mockFirestore.collection("bookmarks") } returns mockCollection
        every { mockCollection.whereEqualTo("customerId", any()) } returns mockQuery
        repository = BookmarkRepositoryImpl(mockFirestore)
    }

    @Test
    fun toggleBookmark_createsDeterministicOfferDocWithoutDirectGet() = runTest {
        val emptySnapshot = mockk<QuerySnapshot>(relaxed = true)
        every { emptySnapshot.documents } returns emptyList()
        every { mockQuery.get() } returns Tasks.forResult(emptySnapshot)

        val docRef = mockk<DocumentReference>(relaxed = true)
        val expectedId = CustomerBookmark.deterministicId("user1", BookmarkType.OFFER, "offer9")
        val savedSlot = slot<CustomerBookmark>()
        every { mockCollection.document(expectedId) } returns docRef
        every { docRef.set(capture(savedSlot)) } returns Tasks.forResult(null)

        val result = repository.toggleBookmark(
            userId = "user1",
            itemId = "offer9",
            type = BookmarkType.OFFER,
            shopId = "shop5"
        )

        assertTrue(result.isSuccess)
        assertEquals(true, result.getOrNull())
        assertEquals(expectedId, savedSlot.captured.id)
        assertEquals("shop5", savedSlot.captured.shopId)
        assertEquals("offer9", savedSlot.captured.offerId)
        assertEquals("offer9", savedSlot.captured.targetId)
        // Must NEVER call `.document(docId).get()` on a non-existent doc (would fail Firestore rules)
        verify(exactly = 0) { docRef.get() }
    }

    @Test
    fun toggleBookmark_removesBothDeterministicAndLegacyRandomDocs() = runTest {
        val legacyDocRef = mockk<DocumentReference>(relaxed = true)
        val legacyDoc = mockk<DocumentSnapshot>(relaxed = true)
        every { legacyDoc.id } returns "random_legacy_123"
        every { legacyDoc.reference } returns legacyDocRef
        every { legacyDoc.toObject(CustomerBookmark::class.java) } returns CustomerBookmark(
            id = "random_legacy_123",
            customerId = "user1",
            shopId = "shop7",
            bookmarkType = BookmarkType.SHOP,
            targetId = ""
        )

        val snapshot = mockk<QuerySnapshot>(relaxed = true)
        every { snapshot.documents } returns listOf(legacyDoc)
        every { mockQuery.get() } returns Tasks.forResult(snapshot)

        val batch = mockk<WriteBatch>(relaxed = true)
        every { mockFirestore.batch() } returns batch
        every { batch.commit() } returns Tasks.forResult(null)

        val result = repository.toggleBookmark(
            userId = "user1",
            itemId = "shop7",
            type = BookmarkType.SHOP,
            shopId = "shop7"
        )

        assertTrue(result.isSuccess)
        assertEquals(false, result.getOrNull())
        verify(exactly = 1) { batch.delete(legacyDocRef) }
        verify(exactly = 1) { batch.commit() }
    }

    @Test
    fun getBookmarksByType_queriesOnlyCustomerIdAndFiltersInKotlin() = runTest {
        val shopDoc = mockk<DocumentSnapshot>(relaxed = true)
        every { shopDoc.id } returns "u1_SHOP_s1"
        every { shopDoc.toObject(CustomerBookmark::class.java) } returns CustomerBookmark(
            id = "u1_SHOP_s1",
            customerId = "u1",
            shopId = "s1",
            bookmarkType = BookmarkType.SHOP
        )

        val offerDoc = mockk<DocumentSnapshot>(relaxed = true)
        every { offerDoc.id } returns "u1_OFFER_o2"
        every { offerDoc.toObject(CustomerBookmark::class.java) } returns CustomerBookmark(
            id = "u1_OFFER_o2",
            customerId = "u1",
            shopId = "s1",
            offerId = "o2",
            bookmarkType = BookmarkType.OFFER
        )

        val snapshot = mockk<QuerySnapshot>(relaxed = true)
        every { snapshot.documents } returns listOf(shopDoc, offerDoc)
        every { mockQuery.get() } returns Tasks.forResult(snapshot)

        val offersOnly = repository.getBookmarksByType("u1", BookmarkType.OFFER)

        assertTrue(offersOnly.isSuccess)
        assertEquals(1, offersOnly.getOrNull()?.size)
        assertEquals("o2", offersOnly.getOrNull()?.first()?.targetId)
        assertFalse(offersOnly.getOrNull()?.any { it.bookmarkType == BookmarkType.SHOP } == true)
        // Must NOT chain a second whereEqualTo("bookmarkType", ...) that requires a composite index
        verify(exactly = 0) { mockQuery.whereEqualTo("bookmarkType", any()) }
    }
}
