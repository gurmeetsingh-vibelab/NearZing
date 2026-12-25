package com.dealblink.business.ui.screens.offers

import com.dealblink.shared.core.data.model.Offer
import com.dealblink.shared.core.data.model.OfferType
import com.dealblink.shared.core.data.model.Shop
import com.dealblink.shared.core.data.model.User
import com.dealblink.shared.core.data.model.UserType
import com.dealblink.shared.firebase.repository.AuthRepository
import com.dealblink.shared.firebase.repository.ImageRepository
import com.dealblink.shared.firebase.repository.OfferRepository
import com.dealblink.shared.firebase.repository.ProductRepository
import com.dealblink.shared.firebase.repository.ShopRepository
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import io.mockk.slot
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
class AddEditOfferViewModelTest {

    private lateinit var authRepository: AuthRepository
    private lateinit var shopRepository: ShopRepository
    private lateinit var offerRepository: OfferRepository
    private lateinit var productRepository: ProductRepository
    private lateinit var imageRepository: ImageRepository
    private lateinit var viewModel: AddEditOfferViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        authRepository = mockk(relaxed = true)
        shopRepository = mockk(relaxed = true)
        offerRepository = mockk(relaxed = true)
        productRepository = mockk(relaxed = true)
        imageRepository = mockk(relaxed = true)

        every { authRepository.currentUser } returns flowOf(
            User(id = "owner-1", name = "Meera", userType = UserType.BUSINESS)
        )
        coEvery { shopRepository.getShopByOwner("owner-1") } returns Result.success(
            Shop(id = "shop-1", ownerId = "owner-1", name = "Meera Boutique")
        )
        coEvery { productRepository.getAllProductsByShop("shop-1") } returns Result.success(emptyList())

        viewModel = AddEditOfferViewModel(
            authRepository,
            shopRepository,
            offerRepository,
            productRepository,
            imageRepository
        )
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `flash sale preset preserves exact 4 hour duration on save`() = runTest {
        val capturedOffer = slot<Offer>()
        coEvery { offerRepository.createOffer(capture(capturedOffer)) } answers { Result.success(firstArg()) }

        val baseTime = 1_750_000_000_000L
        viewModel.applyFlashSalePreset(FlashSalePreset.FOUR_HOURS, nowMillis = baseTime)
        viewModel.updateTitle("Evening Flash Drop")
        viewModel.updateDiscountPercentageInput("35")

        viewModel.saveOffer()

        assertTrue(viewModel.uiState.value.isSuccess)
        assertEquals(OfferType.FLASH_SALE, capturedOffer.captured.offerType)
        assertEquals(baseTime, capturedOffer.captured.startDate)
        assertEquals(baseTime + 4L * 3_600_000L, capturedOffer.captured.endDate)
        assertEquals(35.0, capturedOffer.captured.discountPercentage, 0.01)
    }

    @Test
    fun `discounted special event keeps optional discount percentage on save`() = runTest {
        val capturedOffer = slot<Offer>()
        coEvery { offerRepository.createOffer(capture(capturedOffer)) } answers { Result.success(firstArg()) }

        viewModel.updateOfferType(OfferType.SPECIAL_EVENT)
        viewModel.updateTitle("Weekend Mall Fest")
        viewModel.updateEventLocation("Ground Floor Atrium")
        viewModel.updateDiscountPercentageInput("25")

        viewModel.saveOffer()

        assertTrue(viewModel.uiState.value.isSuccess)
        assertEquals(OfferType.SPECIAL_EVENT, capturedOffer.captured.offerType)
        assertEquals(25.0, capturedOffer.captured.discountPercentage, 0.01)
        assertEquals("Ground Floor Atrium", capturedOffer.captured.eventLocation)
    }

    @Test
    fun `saveOffer recovers cleanly when getShopByOwner fails`() = runTest {
        coEvery { shopRepository.getShopByOwner("owner-1") } returns Result.failure(RuntimeException("Network down"))

        viewModel.updateTitle("Flat 20% Off")
        viewModel.updateDiscountPercentageInput("20")
        viewModel.saveOffer()

        val state = viewModel.uiState.value
        assertFalse(state.isLoading)
        assertFalse(state.isSuccess)
        assertNotNull(state.errorMessage)
    }
}
