package com.dealblink.business.ui.screens.shop

import com.dealblink.shared.core.data.model.Shop
import com.dealblink.shared.core.data.model.User
import com.dealblink.shared.core.data.model.UserType
import com.dealblink.shared.core.data.model.VerificationStatus
import com.dealblink.shared.core.data.model.hasSubmittedVerification
import com.dealblink.shared.firebase.repository.AuthRepository
import com.dealblink.shared.firebase.repository.OfferRepository
import com.dealblink.shared.firebase.repository.ProductRepository
import com.dealblink.shared.firebase.repository.ShopRepository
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
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ShopProfileViewModelTest {

    private lateinit var authRepository: AuthRepository
    private lateinit var shopRepository: ShopRepository
    private lateinit var productRepository: ProductRepository
    private lateinit var offerRepository: OfferRepository

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        authRepository = mockk(relaxed = true)
        shopRepository = mockk(relaxed = true)
        productRepository = mockk(relaxed = true)
        offerRepository = mockk(relaxed = true)

        every { authRepository.currentUser } returns flowOf(
            User(id = "owner-1", name = "Dev", email = "dev@shop.in", userType = UserType.BUSINESS)
        )
        coEvery { shopRepository.getShopByOwner("owner-1") } returns Result.success(
            Shop(
                id = "shop-1",
                ownerId = "owner-1",
                name = "Dev Electronics",
                verificationStatus = VerificationStatus.PENDING
            )
        )
        coEvery { productRepository.getAllProductsByShop("shop-1") } returns Result.success(emptyList())
        coEvery { offerRepository.getAllOffersByShop("shop-1") } returns Result.success(emptyList())
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `submitVerificationRequest updates shop state and never self-approves status`() = runTest {
        coEvery { shopRepository.submitVerificationRequest("shop-1", "29ABCDE1234F1Z5") } returns Result.success(Unit)
        val vm = ShopProfileViewModel(authRepository, shopRepository, productRepository, offerRepository)
        var callbackInvoked = false

        vm.submitVerificationRequest("29ABCDE1234F1Z5") {
            callbackInvoked = true
        }

        val state = vm.uiState.value
        assertTrue(callbackInvoked)
        assertFalse(state.isSubmittingVerification)
        assertNull(state.verificationErrorMessage)
        assertNotNull(state.verificationSuccessMessage)
        assertEquals("29ABCDE1234F1Z5", state.shop?.businessRegistrationNumber)
        assertTrue(state.shop?.hasSubmittedVerification() == true)
        assertEquals(VerificationStatus.PENDING, state.shop?.verificationStatus)
        coVerify(exactly = 1) { shopRepository.submitVerificationRequest("shop-1", "29ABCDE1234F1Z5") }
    }

    @Test
    fun `submitVerificationRequest surfaces warm error message on failure`() = runTest {
        coEvery { shopRepository.submitVerificationRequest("shop-1", any()) } returns
            Result.failure(RuntimeException("UNAVAILABLE: network timeout"))
        val vm = ShopProfileViewModel(authRepository, shopRepository, productRepository, offerRepository)

        vm.submitVerificationRequest("")

        val state = vm.uiState.value
        assertFalse(state.isSubmittingVerification)
        assertNotNull(state.verificationErrorMessage)
        assertFalse(state.verificationErrorMessage!!.contains("UNAVAILABLE"))
    }
}
