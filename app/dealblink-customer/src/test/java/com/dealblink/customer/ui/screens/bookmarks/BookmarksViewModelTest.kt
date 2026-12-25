package com.dealblink.customer.ui.screens.bookmarks

import com.dealblink.customer.data.CustomerPreferences
import com.dealblink.shared.core.data.model.Address
import com.dealblink.shared.core.data.model.BookmarkType
import com.dealblink.shared.core.data.model.CustomerBookmark
import com.dealblink.shared.core.data.model.Offer
import com.dealblink.shared.core.data.model.Shop
import com.dealblink.shared.core.data.model.User
import com.dealblink.shared.firebase.repository.AddressRepository
import com.dealblink.shared.firebase.repository.AuthRepository
import com.dealblink.shared.firebase.repository.BookmarkRepository
import com.dealblink.shared.firebase.repository.OfferRepository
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
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class BookmarksViewModelTest {

    private val authRepository: AuthRepository = mockk()
    private val bookmarkRepository: BookmarkRepository = mockk()
    private val shopRepository: ShopRepository = mockk()
    private val offerRepository: OfferRepository = mockk()
    private val addressRepository: AddressRepository = mockk()
    private val customerPreferences: CustomerPreferences = mockk()

    @Before
    fun setUp() {
        every { customerPreferences.selectedLocation } returns MutableStateFlow<Address?>(null)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `reacts to auth changes and hydrates saved shops and deals via batch APIs`() = runTest {
        Dispatchers.setMain(UnconfinedTestDispatcher(testScheduler))
        val now = System.currentTimeMillis()
        val authFlow = MutableStateFlow<User?>(null)
        val user = User(id = "u1", name = "Ravi")
        val shop = Shop(id = "s1", name = "Trendy Threads")
        val offer = Offer(
            id = "o1",
            shopId = "s1",
            title = "Flat 40% Off",
            discountPercentage = 40.0,
            isActive = true,
            startDate = now - 60_000L,
            endDate = now + 86_400_000L
        )
        val bookmarks = listOf(
            CustomerBookmark(id = "b1", customerId = "u1", shopId = "s1", targetId = "s1", bookmarkType = BookmarkType.SHOP),
            CustomerBookmark(id = "b2", customerId = "u1", shopId = "s1", offerId = "o1", targetId = "o1", bookmarkType = BookmarkType.OFFER)
        )

        every { authRepository.currentUser } returns authFlow
        coEvery { addressRepository.getDefaultAddress("u1") } returns Result.success(null)
        every { bookmarkRepository.observeBookmarksByCustomer("u1") } returns flowOf(bookmarks)
        coEvery { offerRepository.getOffersByIds(listOf("o1")) } returns Result.success(listOf(offer))
        coEvery { offerRepository.getActiveOffers() } returns Result.success(listOf(offer))
        coEvery { shopRepository.getShopsByIds(listOf("s1")) } returns Result.success(listOf(shop))
        coEvery { bookmarkRepository.removeBookmark("u1", "s1") } returns Result.success(Unit)
        coEvery { bookmarkRepository.toggleBookmark("u1", "s1", BookmarkType.SHOP, "s1") } returns Result.success(true)

        val vm = BookmarksViewModel(
            authRepository, bookmarkRepository, shopRepository, offerRepository, addressRepository, customerPreferences
        )
        advanceUntilIdle()

        // Signed out initially
        assertTrue(vm.uiState.value.requiresSignIn)
        assertTrue(vm.uiState.value.bookmarkedShops.isEmpty())

        // User signs in -> reactive stream hydrates immediately!
        authFlow.value = user
        advanceUntilIdle()

        assertFalse(vm.uiState.value.requiresSignIn)
        assertEquals(1, vm.uiState.value.bookmarkedShops.size)
        assertEquals(1, vm.uiState.value.bookmarkedOffers.size)
        coVerify(exactly = 1) { shopRepository.getShopsByIds(listOf("s1")) }
        coVerify(exactly = 1) { offerRepository.getOffersByIds(listOf("o1")) }
        coVerify(exactly = 0) { shopRepository.getShop(any()) }

        // Test optimistic removal + undo
        val item = vm.uiState.value.bookmarkedShops.first()
        vm.removeShopBookmark(item)
        advanceUntilIdle()
        assertTrue(vm.uiState.value.bookmarkedShops.isEmpty())

        val undo = vm.uiState.value.undoEvent!!
        vm.undoLastRemoval(undo)
        advanceUntilIdle()
        assertEquals(1, vm.uiState.value.bookmarkedShops.size)
    }
}
