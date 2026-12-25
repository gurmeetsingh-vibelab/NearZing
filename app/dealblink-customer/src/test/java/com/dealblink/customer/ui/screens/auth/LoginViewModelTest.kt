package com.dealblink.customer.ui.screens.auth

import com.dealblink.shared.core.config.AppConfig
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
    fun `login updates UI state to loading when called`() = runTest {
        val email = "test@example.com"
        val password = "password123"
        val user = User(id = "u1", email = email, name = "Test", userType = UserType.CUSTOMER)

        coEvery { mockAuthRepository.signIn(email, password) } coAnswers {
            delay(1_000)
            Result.success(user)
        }

        viewModel.login(email, password)

        assertTrue(viewModel.uiState.value.isLoading)
    }

    @Test
    fun `login sets success state for valid customer user`() = runTest {
        val email = "customer@example.com"
        val password = "password123"
        val user = User(id = "u1", email = email, name = "Customer", userType = UserType.CUSTOMER)
        coEvery { mockAuthRepository.signIn(email, password) } returns Result.success(user)

        viewModel.login(email, password)

        val state = viewModel.uiState.value
        assertTrue(state.isSuccess)
        assertFalse(state.isLoading)
        assertNull(state.errorMessage)
    }

    @Test
    fun `login shows error and signs out business user in customer app`() = runTest {
        val email = "business@example.com"
        val password = "password123"
        val user = User(id = "u2", email = email, name = "Merchant", userType = UserType.BUSINESS)
        coEvery { mockAuthRepository.signIn(email, password) } returns Result.success(user)

        viewModel.login(email, password)

        val state = viewModel.uiState.value
        assertFalse(state.isSuccess)
        assertFalse(state.isLoading)
        assertNotNull(state.errorMessage)
        assertTrue(state.errorMessage!!.contains("business account", ignoreCase = true))
        assertTrue(state.errorMessage!!.contains(AppConfig.PARTNER_BRAND_NAME))
        coVerify(exactly = 1) { mockAuthRepository.signOut() }
    }

    @Test
    fun `resetPassword sets resetPasswordSent without touching sign-in errorMessage`() = runTest {
        val email = "shopper@example.com"
        coEvery { mockAuthRepository.resetPassword(email) } returns Result.success(Unit)

        viewModel.resetPassword(email)

        val state = viewModel.uiState.value
        assertFalse(state.resetPasswordLoading)
        assertNull(state.errorMessage)
        assertNull(state.resetPasswordError)
        assertTrue(state.resetPasswordSent)
    }

    @Test
    fun `resetPassword rejects invalid email in isolated resetPasswordError without touching sign-in error`() = runTest {
        viewModel.resetPassword("not-an-email")

        val state = viewModel.uiState.value
        assertNull(state.errorMessage)
        assertNotNull(state.resetPasswordError)
        assertFalse(state.resetPasswordSent)
        coVerify(exactly = 0) { mockAuthRepository.resetPassword(any()) }
    }

    @Test
    fun `resetPassword failure populates resetPasswordError without touching sign-in errorMessage`() = runTest {
        val email = "shopper@example.com"
        coEvery { mockAuthRepository.resetPassword(email) } returns Result.failure(Exception("network error"))

        viewModel.resetPassword(email)

        val state = viewModel.uiState.value
        assertFalse(state.resetPasswordLoading)
        assertNull(state.errorMessage)
        assertNotNull(state.resetPasswordError)
        assertFalse(state.resetPasswordSent)
    }

    @Test
    fun `clearResetPasswordState clears only reset fields and preserves sign-in state`() = runTest {
        viewModel.login("invalid", "pw")
        viewModel.resetPassword("bad")
        assertNotNull(viewModel.uiState.value.errorMessage)
        assertNotNull(viewModel.uiState.value.resetPasswordError)

        viewModel.clearResetPasswordState()

        val state = viewModel.uiState.value
        assertNotNull(state.errorMessage)
        assertNull(state.resetPasswordError)
        assertFalse(state.resetPasswordLoading)
        assertFalse(state.resetPasswordSent)
    }
}
