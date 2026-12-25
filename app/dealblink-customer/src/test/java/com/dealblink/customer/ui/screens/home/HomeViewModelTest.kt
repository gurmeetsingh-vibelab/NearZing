package com.dealblink.customer.ui.screens.home

import com.dealblink.customer.data.CustomerPreferences
import com.dealblink.shared.core.data.model.Address
import com.dealblink.shared.core.data.model.BookmarkType
import com.dealblink.shared.core.data.model.Event
import com.dealblink.shared.core.data.model.Offer
import com.dealblink.shared.core.data.model.OfferType
import com.dealblink.shared.core.data.model.Shop
import com.dealblink.shared.core.data.model.ShopCategories
import com.dealblink.shared.core.data.model.User
import com.dealblink.shared.core.location.GeocodingService
import com.dealblink.shared.core.location.LocationService
import com.dealblink.shared.firebase.repository.AddressRepository
import com.dealblink.shared.firebase.repository.AuthRepository
import com.dealblink.shared.firebase.repository.BookmarkRepository
import com.dealblink.shared.firebase.repository.EventRepository
import com.dealblink.shared.firebase.repository.OfferRepository
import com.dealblink.shared.firebase.repository.ShopRepository
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flow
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
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class HomeViewModelTest {

    private val authRepository: AuthRepository = mockk()
    private val shopRepository: ShopRepository = mockk()
    private val offerRepository: OfferRepository = mockk()
    private val eventRepository: EventRepository = mockk()
    private val bookmarkRepository: BookmarkRepository = mockk(relaxed = true)
    private val locationService: LocationService = mockk()
    private val geocodingService: GeocodingService = mockk()
    private val addressRepository: AddressRepository = mockk()
    private val customerPreferences: CustomerPreferences = mockk(relaxed = true)

    private val selectedLocationFlow = MutableStateFlow<Address?>(null)
    private val radiusFlow = MutableStateFlow(25.0)

    @Before
    fun setUp() {
        every { authRepository.currentUser } returns flowOf(null)
        coEvery { locationService.getCurrentLocation() } returns null
        coEvery { shopRepository.getAllShops() } returns Result.success(emptyList())
        every { eventRepository.observeActiveEvents() } returns flowOf(emptyList())
        every { bookmarkRepository.observeBookmarkedShopIds(any()) } returns flowOf(emptySet())
        every { bookmarkRepository.observeBookmarkedOfferIds(any()) } returns flowOf(emptySet())
        every { customerPreferences.selectedLocation } returns selectedLocationFlow
        every { customerPreferences.radiusKm } returns radiusFlow
        every { customerPreferences.isLocationPromptDismissed() } returns false
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `permission denied promotion listener does not crash`() = runTest {
        Dispatchers.setMain(UnconfinedTestDispatcher(testScheduler))
        every { offerRepository.observeActiveOffers() } returns flow {
            throw IllegalStateException("PERMISSION_DENIED: Missing or insufficient permissions")
        }
        val viewModel = createViewModel()

        viewModel.loadHomeData()
        advanceUntilIdle()

        verify(exactly = 1) { offerRepository.observeActiveOffers() }
        assertNull(viewModel.uiState.value.errorMessage)
    }

    @Test
    fun `legacy event listener failure is optional and does not fail discovery`() = runTest {
        Dispatchers.setMain(UnconfinedTestDispatcher(testScheduler))
        every { offerRepository.observeActiveOffers() } returns flowOf(emptyList())
        every { eventRepository.observeActiveEvents() } returns flow {
            throw IllegalStateException("PERMISSION_DENIED: Missing or insufficient permissions")
        }
        val viewModel = createViewModel()

        viewModel.loadHomeData()
        advanceUntilIdle()

        assertFalse(viewModel.uiState.value.isLoading)
        assertNull(viewModel.uiState.value.errorMessage)
    }

    @Test
    fun `live spotlights, flash sales, and events populate cleanly and fall back empty when none live`() = runTest {
        Dispatchers.setMain(UnconfinedTestDispatcher(testScheduler))
        val now = System.currentTimeMillis()
        val foodShop = Shop(id = "s1", name = "Cafe Bloom", category = ShopCategories.FOOD_BEVERAGES, rating = 4.6)
        val fashionShop = Shop(id = "s2", name = "Urban Style", category = ShopCategories.FASHION_APPAREL, rating = 4.9)
        val flashOffer = Offer(
            id = "o1",
            shopId = "s1",
            title = "50% Off Coffee",
            offerType = OfferType.FLASH_SALE,
            discountPercentage = 50.0,
            isActive = true,
            startDate = now - 60_000L,
            endDate = now + 3_600_000L
        )
        val specialEventOffer = Offer(
            id = "o2",
            shopId = "s2",
            title = "Weekend Fashion Pop-Up",
            offerType = OfferType.SPECIAL_EVENT,
            discountPercentage = 20.0,
            isActive = true,
            startDate = now - 60_000L,
            endDate = now + 7_200_000L
        )
        val legacyEvent = Event(
            id = "e1",
            shopId = "s1",
            title = "Live Acoustic Evening",
            isActive = true,
            startDate = now - 60_000L,
            endDate = now + 7_200_000L
        )

        val offersFlow = MutableStateFlow(listOf(flashOffer, specialEventOffer))
        val eventsFlow = MutableStateFlow(listOf(legacyEvent))
        coEvery { shopRepository.getAllShops() } returns Result.success(listOf(foodShop, fashionShop))
        every { offerRepository.observeActiveOffers() } returns offersFlow
        every { eventRepository.observeActiveEvents() } returns eventsFlow

        val viewModel = createViewModel()
        viewModel.loadHomeData()
        advanceUntilIdle()

        assertEquals(1, viewModel.uiState.value.flashSales.size)
        assertEquals(2, viewModel.uiState.value.liveEvents.size)
        assertEquals(3, viewModel.uiState.value.spotlightPromos.size)
        assertTrue(viewModel.uiState.value.spotlightPromos.first().isFlashSale)

        // Category + sort + flashSalesOnly filter check
        viewModel.selectCategory(ShopCategories.FASHION_APPAREL.name)
        assertEquals(listOf("s2"), viewModel.uiState.value.displayedShops.map { it.id })

        viewModel.selectCategory("All")
        viewModel.selectSort(HomeSortOption.TOP_RATED)
        assertEquals(listOf("s2", "s1"), viewModel.uiState.value.displayedShops.map { it.id })

        viewModel.toggleFlashSalesOnly()
        assertEquals(listOf("s1"), viewModel.uiState.value.displayedShops.map { it.id })
        assertEquals(2, viewModel.uiState.value.activeFilterCount)

        viewModel.resetFilters()
        assertEquals(0, viewModel.uiState.value.activeFilterCount)

        // Clean empty fallback when live promos end/pause
        offersFlow.value = emptyList()
        eventsFlow.value = emptyList()
        advanceUntilIdle()

        assertTrue(viewModel.uiState.value.spotlightPromos.isEmpty())
        assertTrue(viewModel.uiState.value.flashSales.isEmpty())
        assertTrue(viewModel.uiState.value.liveEvents.isEmpty())
    }

    @Test
    fun `guest bookmark tap prompts sign in via snackbar`() = runTest {
        Dispatchers.setMain(UnconfinedTestDispatcher(testScheduler))
        every { offerRepository.observeActiveOffers() } returns flowOf(emptyList())
        val viewModel = createViewModel()

        viewModel.toggleShopBookmark("shop_1")
        advanceUntilIdle()

        assertTrue(viewModel.uiState.value.snackbarRequiresSignIn)
        assertNotNull(viewModel.uiState.value.snackbarMessage)
    }

    @Test
    fun `offer bookmark toggles optimistically and rolls back cleanly on failure`() = runTest {
        Dispatchers.setMain(UnconfinedTestDispatcher(testScheduler))
        val user = User(id = "u1", name = "Asha")
        val offer = Offer(id = "o1", shopId = "s1", title = "Flash Coffee")
        every { authRepository.currentUser } returns flowOf(user)
        coEvery { addressRepository.getDefaultAddress("u1") } returns Result.success(null)
        every { offerRepository.observeActiveOffers() } returns flowOf(emptyList())
        coEvery {
            bookmarkRepository.toggleBookmark("u1", "o1", BookmarkType.OFFER, "s1")
        } returns Result.failure(IllegalStateException("PERMISSION_DENIED"))

        val viewModel = createViewModel()
        viewModel.toggleOfferBookmark(offer)
        advanceUntilIdle()

        assertFalse("o1" in viewModel.uiState.value.bookmarkedOfferIds)
        assertNotNull(viewModel.uiState.value.snackbarMessage)
        assertFalse(viewModel.uiState.value.snackbarMessage!!.contains("PERMISSION_DENIED"))
    }

    private fun createViewModel() = HomeViewModel(
        authRepository = authRepository,
        shopRepository = shopRepository,
        offerRepository = offerRepository,
        eventRepository = eventRepository,
        bookmarkRepository = bookmarkRepository,
        locationService = locationService,
        geocodingService = geocodingService,
        addressRepository = addressRepository,
        customerPreferences = customerPreferences
    )
}
