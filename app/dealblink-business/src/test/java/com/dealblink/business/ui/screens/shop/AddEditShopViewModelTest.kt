package com.dealblink.business.ui.screens.shop

import com.dealblink.shared.core.data.model.BusinessDayHours
import com.dealblink.shared.core.data.model.Shop
import com.dealblink.shared.core.data.model.User
import com.dealblink.shared.core.data.model.UserType
import com.dealblink.shared.core.location.GeocodingService
import com.dealblink.shared.core.location.LocationService
import com.dealblink.shared.firebase.repository.AuthRepository
import com.dealblink.shared.firebase.repository.ImageRepository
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
class AddEditShopViewModelTest {

    private lateinit var authRepository: AuthRepository
    private lateinit var shopRepository: ShopRepository
    private lateinit var imageRepository: ImageRepository
    private lateinit var locationService: LocationService
    private lateinit var geocodingService: GeocodingService
    private lateinit var viewModel: AddEditShopViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        authRepository = mockk(relaxed = true)
        shopRepository = mockk(relaxed = true)
        imageRepository = mockk(relaxed = true)
        locationService = mockk(relaxed = true)
        geocodingService = mockk(relaxed = true)

        every { authRepository.currentUser } returns flowOf(
            User(id = "u1", name = "Riya", email = "riya@shop.in", phone = "+919876543210", userType = UserType.BUSINESS)
        )
        viewModel = AddEditShopViewModel(
            authRepository,
            shopRepository,
            imageRepository,
            locationService,
            geocodingService
        )
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `map selection populates structured address fields and enables save`() = runTest {
        coEvery { shopRepository.createShop(any()) } answers { Result.success(firstArg()) }

        viewModel.updateName("Riya Bakery")
        viewModel.updatePhone("+91 9876543210")
        viewModel.updateLocationFromMap(
            SelectedMapLocation(
                formattedAddress = "12 MG Road, Indiranagar, Bengaluru",
                street = "12 MG Road",
                city = "Bengaluru",
                state = "Karnataka",
                zipCode = "560038",
                country = "India",
                latitude = 12.9716,
                longitude = 77.5946
            )
        )

        val state = viewModel.uiState.value
        assertEquals("12 MG Road", state.street)
        assertEquals("Bengaluru", state.city)
        assertEquals("Karnataka", state.state)
        assertEquals("560038", state.zipCode)
        assertTrue(state.isFormValid)
        assertNull(state.locationError)

        viewModel.saveShop()
        assertTrue(viewModel.uiState.value.isSuccess)
        coVerify(exactly = 1) { shopRepository.createShop(any()) }
    }

    @Test
    fun `saveShop shows inline location error when GPS coordinates are missing`() = runTest {
        viewModel.updateName("Riya Bakery")
        viewModel.updateStreet("12 MG Road")
        viewModel.updateCity("Bengaluru")
        viewModel.updatePhone("+91 9876543210")

        viewModel.saveShop()

        val state = viewModel.uiState.value
        assertFalse(state.isSuccess)
        assertNotNull(state.locationError)
        coVerify(exactly = 0) { shopRepository.createShop(any()) }
    }

    @Test
    fun `applyDayHoursToAll copies Monday schedule across entire week`() {
        val custom = BusinessDayHours(closed = false, opensAt = "10:30", closesAt = "22:00")
        viewModel.updateDayHours("Monday", custom)
        viewModel.applyDayHoursToAll("Monday")

        val hours = viewModel.uiState.value.businessHours
        assertEquals(7, hours.size)
        SHOP_WEEK_DAYS.forEach { day ->
            assertEquals("10:30", hours[day]?.opensAt)
            assertEquals("22:00", hours[day]?.closesAt)
        }
    }

    @Test
    fun `loadShop by shopId sets edit mode correctly`() = runTest {
        val existing = Shop(id = "shop-42", ownerId = "u1", name = "Existing Store")
        coEvery { shopRepository.getShop("shop-42") } returns Result.success(existing)

        viewModel.loadShop("shop-42")

        assertTrue(viewModel.uiState.value.isEditMode)
        assertEquals("Existing Store", viewModel.uiState.value.name)
    }
}
