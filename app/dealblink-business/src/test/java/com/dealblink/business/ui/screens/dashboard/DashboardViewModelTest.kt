package com.dealblink.business.ui.screens.dashboard

import com.dealblink.shared.core.data.model.Offer
import com.dealblink.shared.core.data.model.OfferType
import com.dealblink.shared.core.data.model.Product
import com.dealblink.shared.core.data.model.Shop
import com.dealblink.shared.core.data.model.User
import com.dealblink.shared.core.data.model.UserType
import com.dealblink.shared.firebase.repository.AuthRepository
import com.dealblink.shared.firebase.repository.OfferRepository
import com.dealblink.shared.firebase.repository.ProductRepository
import com.dealblink.shared.firebase.repository.ShopRepository
import io.mockk.coEvery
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
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class DashboardViewModelTest {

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
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `dashboard computes live, flash, scheduled, paused, expired and total products`() = runTest {
        val now = System.currentTimeMillis()
        val user = User(id = "owner-1", name = "Aarav", userType = UserType.BUSINESS)
        val shop = Shop(id = "shop-1", ownerId = "owner-1", name = "Aarav Mart")
        val products = listOf(
            Product(id = "p1", shopId = "shop-1", name = "Coffee", price = 150.0, isAvailable = true),
            Product(id = "p2", shopId = "shop-1", name = "Tea", price = 80.0, isAvailable = false)
        )
        val offers = listOf(
            Offer(
                id = "o1",
                shopId = "shop-1",
                title = "Flash Drop",
                offerType = OfferType.FLASH_SALE,
                discountPercentage = 30.0,
                isActive = true,
                startDate = now - 60_000L,
                endDate = now + 3_600_000L
            ),
            Offer(
                id = "o2",
                shopId = "shop-1",
                title = "Upcoming Deal",
                offerType = OfferType.DISCOUNT,
                discountPercentage = 15.0,
                isActive = true,
                startDate = now + 86_400_000L,
                endDate = now + 172_800_000L
            ),
            Offer(
                id = "o3",
                shopId = "shop-1",
                title = "Paused Deal",
                offerType = OfferType.DISCOUNT,
                discountPercentage = 10.0,
                isActive = false,
                startDate = now - 60_000L,
                endDate = now + 86_400_000L
            ),
            Offer(
                id = "o4",
                shopId = "shop-1",
                title = "Expired Deal",
                offerType = OfferType.FLASH_SALE,
                discountPercentage = 40.0,
                isActive = true,
                startDate = now - 7_200_000L,
                endDate = now - 3_600_000L
            )
        )

        every { authRepository.currentUser } returns flowOf(user)
        coEvery { shopRepository.getShopByOwner("owner-1") } returns Result.success(shop)
        coEvery { productRepository.getAllProductsByShop("shop-1") } returns Result.success(products)
        coEvery { offerRepository.getAllOffersByShop("shop-1") } returns Result.success(offers)

        val vm = DashboardViewModel(authRepository, shopRepository, productRepository, offerRepository)
        val state = vm.uiState.value

        assertFalse(state.isLoading)
        assertEquals(2, state.productCount)
        assertEquals(1, state.activeProductCount)
        assertEquals(1, state.activeOffersCount)
        assertEquals(1, state.liveFlashSalesCount)
        assertEquals(1, state.scheduledPromotionsCount)
        assertEquals(1, state.pausedPromotionsCount)
        assertEquals(1, state.expiredPromotionsCount)
    }

    @Test
    fun `dashboard clears loading state cleanly when user is null`() = runTest {
        every { authRepository.currentUser } returns flowOf(null)

        val vm = DashboardViewModel(authRepository, shopRepository, productRepository, offerRepository)

        assertFalse(vm.uiState.value.isLoading)
        assertNull(vm.uiState.value.shop)
    }
}
