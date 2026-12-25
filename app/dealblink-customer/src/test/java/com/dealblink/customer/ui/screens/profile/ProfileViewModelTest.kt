package com.dealblink.customer.ui.screens.profile

import com.dealblink.shared.core.data.model.User
import com.dealblink.shared.firebase.repository.AuthRepository
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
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

    private val authRepository: AuthRepository = mockk()

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `updateProfile updates current user and sets confirmation`() = runTest {
        Dispatchers.setMain(UnconfinedTestDispatcher(testScheduler))
        val initialUser = User(id = "u1", name = "Old Name", email = "a@b.com", phone = "1234567890")
        val updatedUser = initialUser.copy(name = "New Name", phone = "9876543210")

        every { authRepository.currentUser } returns flowOf(initialUser)
        coEvery { authRepository.updateUser(updatedUser) } returns Result.success(updatedUser)

        val vm = ProfileViewModel(authRepository)
        advanceUntilIdle()

        var callbackInvoked = false
        vm.updateProfile("New Name", "9876543210") { callbackInvoked = true }
        advanceUntilIdle()

        assertTrue(callbackInvoked)
        assertEquals("New Name", vm.uiState.value.currentUser?.name)
        assertEquals("Profile updated", vm.uiState.value.infoMessage)
    }

    @Test
    fun `reauthenticateAndDeleteAccount sets success on valid password`() = runTest {
        Dispatchers.setMain(UnconfinedTestDispatcher(testScheduler))
        every { authRepository.currentUser } returns flowOf(User(id = "u1", email = "a@b.com"))
        coEvery { authRepository.reauthenticateAndDeleteAccount("secret123") } returns Result.success(Unit)

        val vm = ProfileViewModel(authRepository)
        advanceUntilIdle()

        vm.reauthenticateAndDeleteAccount("secret123")
        advanceUntilIdle()

        assertTrue(vm.uiState.value.isDeleteAccountSuccess)
        assertFalse(vm.uiState.value.isDeletingAccount)
    }

    @Test
    fun `reauthenticateAndDeleteAccount surfaces error on wrong password`() = runTest {
        Dispatchers.setMain(UnconfinedTestDispatcher(testScheduler))
        every { authRepository.currentUser } returns flowOf(User(id = "u1", email = "a@b.com"))
        coEvery {
            authRepository.reauthenticateAndDeleteAccount("wrong")
        } returns Result.failure(IllegalArgumentException("wrong password"))

        val vm = ProfileViewModel(authRepository)
        advanceUntilIdle()

        vm.reauthenticateAndDeleteAccount("wrong")
        advanceUntilIdle()

        assertFalse(vm.uiState.value.isDeleteAccountSuccess)
        assertNotNull(vm.uiState.value.deleteErrorMessage)
    }
}
