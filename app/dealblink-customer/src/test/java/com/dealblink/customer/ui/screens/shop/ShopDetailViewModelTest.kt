package com.dealblink.customer.ui.screens.shop

import com.dealblink.customer.data.CustomerPreferences
import com.dealblink.shared.core.data.model.Address
import com.dealblink.shared.core.data.model.BookmarkType
import com.dealblink.shared.core.data.model.Offer
import com.dealblink.shared.core.data.model.Product
import com.dealblink.shared.core.data.model.Shop
import com.dealblink.shared.core.data.model.User
import com.dealblink.shared.core.location.LocationService
import com.dealblink.shared.firebase.repository.AddressRepository
import com.dealblink.shared.firebase.repository.AuthRepository
import com.dealblink.shared.firebase.repository.BookmarkRepository
import com.dealblink.shared.firebase.repository.EventRepository
import com.dealblink.shared.firebase.repository.OfferRepository
import com.dealblink.shared.firebase.repository.ProductRepository
import com.dealblink.shared.firebase.repository.ShopRepository
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ShopDetailViewModelTest {

    private val authRepository: AuthRepository = mockk()
    private val shopRepository: ShopRepository = mockk()
    private val offerRepository: OfferRepository = mockk()
    private val eventRepository: EventRepository = mockk()
    private val productRepository: ProductRepository = mockk()
    private val bookmarkRepository: BookmarkRepository = mockk()
    private val addressRepository: AddressRepository = mockk()
    private val locationService: LocationService = mockk()
    private val customerPreferences: CustomerPreferences = mockk()

    @Before
    fun setUp() {
        every { customerPreferences.selectedLocation } returns MutableStateFlow<Address?>(null)
        coEvery { locationService.getCurrentLocation() } returns null
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `loadShopDetails loads live offers, products, and supports offer bookmarking`() = runTest {
        Dispatchers.setMain(UnconfinedTestDispatcher(testScheduler))
        val now = System.currentTimeMillis()
        val user = User(id = "u1", name = "Asha")
        val shop = Shop(id = "s1", name = "Fresh Mart")
        val offer = Offer(
            id = "o1",
            shopId = "s1",
            title = "20% Off Groceries",
            discountPercentage = 20.0,
            isActive = true,
            startDate = now - 60_000L,
            endDate = now + 86_400_000L
        )
        val product = Product(id = "p1", shopId = "s1", name = "Organic Honey", price = 350.0)

        every { authRepository.currentUser } returns flowOf(user)
        coEvery { addressRepository.getDefaultAddress("u1") } returns Result.success(null)
        coEvery { shopRepository.getShop("s1") } returns Result.success(shop)
        coEvery { offerRepository.getOffersByShop("s1") } returns Result.success(listOf(offer))
        coEvery { eventRepository.getEventsByShop("s1") } returns Result.success(emptyList())
        coEvery { productRepository.getProductsByShop("s1") } returns Result.success(listOf(product))
        coEvery { bookmarkRepository.isShopBookmarked("u1", "s1") } returns Result.success(false)
        every { offerRepository.observeOffersByShop("s1") } returns flowOf(listOf(offer))
        every { productRepository.observeProductsByShop("s1") } returns flowOf(listOf(product))
        every { bookmarkRepository.observeBookmarkedShopIds("u1") } returns flowOf(emptySet())
        every { bookmarkRepository.observeBookmarkedOfferIds("u1") } returns flowOf(emptySet())
        coEvery {
            bookmarkRepository.toggleBookmark("u1", "o1", BookmarkType.OFFER, "s1")
        } returns Result.success(true)

        val vm = ShopDetailViewModel(
            authRepository, shopRepository, offerRepository, eventRepository,
            productRepository, bookmarkRepository, addressRepository, locationService, customerPreferences
        )

        vm.loadShopDetails("s1")
        advanceUntilIdle()

        assertEquals("Fresh Mart", vm.uiState.value.shop?.name)
        assertEquals(1, vm.uiState.value.offers.size)
        assertEquals(1, vm.uiState.value.productOffers["p1"]?.size)

        vm.toggleOfferBookmark(offer)
        advanceUntilIdle()

        assertTrue("o1" in vm.uiState.value.bookmarkedOfferIds)
    }
}
