package com.dealblink.customer.ui.screens.search

import com.dealblink.customer.data.CustomerPreferences
import com.dealblink.shared.core.data.model.Address
import com.dealblink.shared.core.data.model.Event
import com.dealblink.shared.core.data.model.Offer
import com.dealblink.shared.core.data.model.Product
import com.dealblink.shared.core.data.model.Shop
import com.dealblink.shared.core.location.GeocodingService
import com.dealblink.shared.core.location.LocationService
import com.dealblink.shared.firebase.repository.AddressRepository
import com.dealblink.shared.firebase.repository.AuthRepository
import com.dealblink.shared.firebase.repository.EventRepository
import com.dealblink.shared.firebase.repository.OfferRepository
import com.dealblink.shared.firebase.repository.ProductRepository
import com.dealblink.shared.firebase.repository.ShopRepository
import io.mockk.coEvery
import io.mockk.coVerify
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
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class SearchViewModelTest {

    private val authRepository: AuthRepository = mockk()
    private val addressRepository: AddressRepository = mockk()
    private val shopRepository: ShopRepository = mockk()
    private val offerRepository: OfferRepository = mockk()
    private val productRepository: ProductRepository = mockk()
    private val eventRepository: EventRepository = mockk()
    private val locationService: LocationService = mockk()
    private val geocodingService: GeocodingService = mockk()
    private val customerPreferences: CustomerPreferences = mockk(relaxed = true)

    @Before
    fun setUp() {
        every { authRepository.currentUser } returns flowOf(null)
        coEvery { locationService.getCurrentLocation() } returns null
        every { customerPreferences.selectedLocation } returns MutableStateFlow<Address?>(null)
        every { customerPreferences.radiusKm } returns MutableStateFlow(25.0)
        every { customerPreferences.recentSearches } returns MutableStateFlow(emptyList())
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `typing multiple queries filters locally without refetching repositories`() = runTest {
        Dispatchers.setMain(UnconfinedTestDispatcher(testScheduler))
        val now = System.currentTimeMillis()
        val shop = Shop(id = "s1", name = "Glow Electronics")
        val offer = Offer(
            id = "o1",
            shopId = "s1",
            title = "Headphones Sale",
            discountPercentage = 30.0,
            isActive = true,
            startDate = now - 60_000L,
            endDate = now + 86_400_000L
        )
        val product = Product(id = "p1", shopId = "s1", name = "Wireless Earbuds", price = 1499.0, isAvailable = true)
        val event = Event(id = "e1", shopId = "s1", title = "Tech Expo Weekend", isActive = true)

        coEvery { shopRepository.getAllShops() } returns Result.success(listOf(shop))
        coEvery { offerRepository.getActiveOffers() } returns Result.success(listOf(offer))
        coEvery { productRepository.searchProducts("") } returns Result.success(listOf(product))
        coEvery { eventRepository.getActiveEvents() } returns Result.success(listOf(event))

        val vm = SearchViewModel(
            authRepository, addressRepository, shopRepository, offerRepository,
            productRepository, eventRepository, locationService, geocodingService, customerPreferences
        )
        vm.ensureCatalogLoaded()
        advanceUntilIdle()

        vm.onQueryChanged("earbuds")
        assertEquals(1, vm.uiState.value.productResults.size)

        vm.onQueryChanged("expo")
        assertEquals(1, vm.uiState.value.eventResults.size)

        vm.onQueryChanged("headphones")
        assertEquals(1, vm.uiState.value.offerResults.size)

        // Verified: Firestore only hit ONCE for catalog load despite 3 query changes!
        coVerify(exactly = 1) { shopRepository.getAllShops() }
        coVerify(exactly = 1) { offerRepository.getActiveOffers() }
        coVerify(exactly = 1) { productRepository.searchProducts("") }
        coVerify(exactly = 1) { eventRepository.getActiveEvents() }
    }
}
