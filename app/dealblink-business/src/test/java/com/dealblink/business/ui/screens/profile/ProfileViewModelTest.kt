package com.dealblink.business.ui.screens.profile

import com.dealblink.shared.core.data.model.User
import com.dealblink.shared.core.data.model.UserType
import com.dealblink.shared.firebase.repository.AuthRepository
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ProfileViewModelTest {

    private lateinit var authRepository: AuthRepository
    private lateinit var viewModel: ProfileViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        authRepository = mockk(relaxed = true)
        every { authRepository.currentUser } returns flowOf(
            User(id = "owner-1", name = "Kabir", email = "kabir@shop.in", phone = "+919999988888", userType = UserType.BUSINESS)
        )
        viewModel = ProfileViewModel(authRepository)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `deleteAccountWithPassword calls reauthenticateAndDeleteAccount`() = runTest {
        coEvery { authRepository.reauthenticateAndDeleteAccount("secret123") } returns Result.success(Unit)

        viewModel.deleteAccountWithPassword("secret123")

        val state = viewModel.uiState.value
        assertTrue(state.isDeleteAccountSuccess)
        assertFalse(state.isDeletingAccount)
        coVerify(exactly = 1) { authRepository.reauthenticateAndDeleteAccount("secret123") }
    }

    @Test
    fun `deleteAccountWithPassword surfaces error on invalid password`() = runTest {
        coEvery { authRepository.reauthenticateAndDeleteAccount("wrong") } returns
            Result.failure(Exception("invalid-credential"))

        viewModel.deleteAccountWithPassword("wrong")

        val state = viewModel.uiState.value
        assertFalse(state.isDeleteAccountSuccess)
        assertFalse(state.isDeletingAccount)
        assertNotNull(state.deleteErrorMessage)
    }

    @Test
    fun `updateProfile updates current user state`() = runTest {
        coEvery { authRepository.updateUser(any()) } answers { Result.success(firstArg()) }
        var callbackCalled = false

        viewModel.updateProfile("Kabir Sharma", "+919111122222") {
            callbackCalled = true
        }

        assertTrue(callbackCalled)
        assertEquals("Kabir Sharma", viewModel.uiState.value.currentUser?.name)
        assertEquals("+919111122222", viewModel.uiState.value.currentUser?.phone)
    }
}
