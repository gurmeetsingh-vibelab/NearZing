package com.dealblink.shared.firebase.repository

import com.dealblink.shared.firebase.repository.impl.AuthRepositoryImpl
import com.google.android.gms.tasks.Tasks
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GetTokenResult
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.storage.FirebaseStorage
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class AuthRepositoryTest {

    private lateinit var authRepository: AuthRepository
    private lateinit var mockAuth: FirebaseAuth
    private lateinit var mockFirestore: FirebaseFirestore
    private lateinit var mockStorage: FirebaseStorage

    @Before
    fun setup() {
        mockAuth = mockk(relaxed = true)
        mockFirestore = mockk(relaxed = true)
        mockStorage = mockk(relaxed = true)
        authRepository = AuthRepositoryImpl(mockAuth, mockFirestore, mockStorage)
    }

    @Test
    fun signOut_callsFirebaseAuthSignOutAndSucceeds() = runTest {
        val result = authRepository.signOut()
        assertTrue(result.isSuccess)
        verify(exactly = 1) { mockAuth.signOut() }
    }

    @Test
    fun reauthenticate_failsWhenNoUserSignedIn() = runTest {
        every { mockAuth.currentUser } returns null

        val result = authRepository.reauthenticate("secret123")
        assertTrue(result.isFailure)
    }

    @Test
    fun deleteAccount_failsBeforeModifyingFirestoreWhenSessionIsStale() = runTest {
        val mockUser = mockk<FirebaseUser>(relaxed = true)
        val staleToken = mockk<GetTokenResult>(relaxed = true)
        every { mockAuth.currentUser } returns mockUser
        every { mockUser.uid } returns "user_123"
        // Auth timestamp 1 hour ago (> 5 min window)
        every { staleToken.authTimestamp } returns (System.currentTimeMillis() / 1000L) - 3600L
        every { mockUser.getIdToken(false) } returns Tasks.forResult(staleToken)

        val result = authRepository.deleteAccount()

        assertTrue(result.isFailure)
        assertTrue(result.exceptionOrNull()?.message?.contains("requires-recent-login") == true)
        // Must NEVER touch Firestore when session is stale
        verify(exactly = 0) { mockFirestore.collection(any()) }
    }
}
