package com.dealblink.business.ui.screens.auth

import com.dealblink.shared.core.data.model.User
import com.dealblink.shared.core.data.model.UserType
import com.dealblink.shared.firebase.repository.AuthRepository
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class LoginViewModelTest {

    private lateinit var viewModel: LoginViewModel
    private lateinit var mockAuthRepository: AuthRepository

    @Before
    fun setup() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        mockAuthRepository = mockk(relaxed = true)
        viewModel = LoginViewModel(mockAuthRepository)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `login should update UI state to loading when called`() = runTest {
        val email = "test@example.com"
        val password = "password123"
        val user = User(id = "user123", email = email, name = "Test User", userType = UserType.BUSINESS)

        coEvery { mockAuthRepository.signIn(email, password) } coAnswers {
            delay(1_000)
            Result.success(user)
        }

        viewModel.login(email, password)

        assertTrue(viewModel.uiState.value.isLoading)
    }

    @Test
    fun `login should set success state for valid business user`() = runTest {
        val email = "business@example.com"
        val password = "password123"
        val user = User(id = "user123", email = email, name = "Business User", userType = UserType.BUSINESS)

        coEvery { mockAuthRepository.signIn(email, password) } returns Result.success(user)

        viewModel.login(email, password)

        val uiState = viewModel.uiState.value
        assertTrue(uiState.isSuccess)
        assertFalse(uiState.isLoading)
    }

    @Test
    fun `login should show error for customer user in business app`() = runTest {
        val email = "customer@example.com"
        val password = "password123"
        val user = User(id = "user123", email = email, name = "Customer User", userType = UserType.CUSTOMER)

        coEvery { mockAuthRepository.signIn(email, password) } returns Result.success(user)

        viewModel.login(email, password)

        val uiState = viewModel.uiState.value
        assertFalse(uiState.isSuccess)
        assertFalse(uiState.isLoading)
        assertNotNull(uiState.errorMessage)
        assertTrue(uiState.errorMessage!!.contains("customer account", ignoreCase = true))
    }

    @Test
    fun `resetPassword sets resetPasswordSent and leaves sign-in errorMessage null`() = runTest {
        val email = "merchant@shop.in"
        coEvery { mockAuthRepository.resetPassword(email) } returns Result.success(Unit)

        viewModel.resetPassword(email)

        val state = viewModel.uiState.value
        assertFalse(state.resetPasswordLoading)
        assertTrue(state.resetPasswordSent)
        assertNull(state.resetPasswordError)
        assertNull(state.errorMessage)
    }

    @Test
    fun `resetPassword rejects invalid email in isolated state without touching sign-in errorMessage`() = runTest {
        viewModel.resetPassword("not-an-email")

        val state = viewModel.uiState.value
        assertFalse(state.resetPasswordSent)
        assertNotNull(state.resetPasswordError)
        assertNull(state.errorMessage)
        coVerify(exactly = 0) { mockAuthRepository.resetPassword(any()) }
    }

    @Test
    fun `resetPassword failure populates resetPasswordError without touching sign-in errorMessage`() = runTest {
        coEvery { mockAuthRepository.resetPassword("merchant@shop.in") } returns
            Result.failure(RuntimeException("UNAVAILABLE: network timeout"))

        viewModel.resetPassword("merchant@shop.in")

        val state = viewModel.uiState.value
        assertFalse(state.resetPasswordLoading)
        assertFalse(state.resetPasswordSent)
        assertNotNull(state.resetPasswordError)
        assertNull(state.errorMessage)
    }
}
