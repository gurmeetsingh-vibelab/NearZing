package com.dealblink.shared.firebase.repository

import com.dealblink.shared.firebase.repository.impl.ShopRepositoryImpl
import com.google.android.gms.tasks.Tasks
import com.google.firebase.firestore.CollectionReference
import com.google.firebase.firestore.DocumentReference
import com.google.firebase.firestore.FirebaseFirestore
import io.mockk.every
import io.mockk.mockk
import io.mockk.slot
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class ShopRepositoryTest {

    private lateinit var mockFirestore: FirebaseFirestore
    private lateinit var mockCollection: CollectionReference
    private lateinit var repository: ShopRepositoryImpl

    @Before
    fun setup() {
        mockFirestore = mockk(relaxed = true)
        mockCollection = mockk(relaxed = true)
        every { mockFirestore.collection("shops") } returns mockCollection
        repository = ShopRepositoryImpl(mockFirestore)
    }

    @Test
    fun submitVerificationRequest_updatesOnlyAllowedFieldsAndNeverTouchesVerificationStatus() = runTest {
        val docRef = mockk<DocumentReference>(relaxed = true)
        val updateSlot = slot<Map<String, Any>>()
        every { mockCollection.document("shop_42") } returns docRef
        every { docRef.update(capture(updateSlot)) } returns Tasks.forResult(null)

        val result = repository.submitVerificationRequest("shop_42", "  27ABCDE1234F1Z5  ")

        assertTrue(result.isSuccess)
        val payload = updateSlot.captured
        assertEquals("27ABCDE1234F1Z5", payload["businessRegistrationNumber"])
        assertTrue((payload["verificationSubmittedAt"] as Long) > 0L)
        assertTrue((payload["updatedAt"] as Long) > 0L)
        assertFalse(payload.containsKey("verificationStatus"))
        assertFalse(payload.containsKey("verificationNote"))
        assertEquals(3, payload.size)
    }
}
