package com.dealblink.customer.ui.screens.shop

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dealblink.customer.data.CustomerPreferences
import com.dealblink.shared.core.data.model.BookmarkType
import com.dealblink.shared.core.data.model.Event
import com.dealblink.shared.core.data.model.Offer
import com.dealblink.shared.core.data.model.Product
import com.dealblink.shared.core.data.model.Shop
import com.dealblink.shared.core.data.model.isLive
import com.dealblink.shared.core.error.UserFacingError
import com.dealblink.shared.core.location.GeoUtils
import com.dealblink.shared.core.location.LocationService
import com.dealblink.shared.firebase.repository.AddressRepository
import com.dealblink.shared.firebase.repository.AuthRepository
import com.dealblink.shared.firebase.repository.BookmarkRepository
import com.dealblink.shared.firebase.repository.EventRepository
import com.dealblink.shared.firebase.repository.OfferRepository
import com.dealblink.shared.firebase.repository.ProductRepository
import com.dealblink.shared.firebase.repository.ShopRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.retryWhen
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class ShopDetailViewModel @Inject constructor(
    private val authRepository: AuthRepository,
    private val shopRepository: ShopRepository,
    private val offerRepository: OfferRepository,
    private val eventRepository: EventRepository,
    private val productRepository: ProductRepository,
    private val bookmarkRepository: BookmarkRepository,
    private val addressRepository: AddressRepository,
    private val locationService: LocationService,
    private val customerPreferences: CustomerPreferences
) : ViewModel() {

    private val _uiState = MutableStateFlow(ShopDetailUiState())
    val uiState: StateFlow<ShopDetailUiState> = _uiState.asStateFlow()

    private var offersJob: Job? = null
    private var productsJob: Job? = null
    private var savedShopsJob: Job? = null
    private var savedOffersJob: Job? = null

    fun loadShopDetails(shopId: String) {
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isLoading = true,
                    errorMessage = null
                )
            }

            try {
                val shop = shopRepository.getShop(shopId).getOrElse { throw it }
                val offers = offerRepository.getOffersByShop(shopId)
                    .getOrElse { emptyList() }
                    .filter { it.isLive() }
                val events = eventRepository.getEventsByShop(shopId)
                    .getOrElse { emptyList() }
                val products = productRepository.getProductsByShop(shopId)
                    .getOrElse { emptyList() }

                val user = authRepository.currentUser.first()
                val isBookmarked = if (user != null) {
                    bookmarkRepository.isShopBookmarked(user.id, shopId).getOrDefault(false)
                } else {
                    false
                }
                val distanceKm = computeDistanceToShop(shop, user?.id)
                val productOffers = buildProductOffersMap(products, offers)

                _uiState.update {
                    it.copy(
                        isLoading = false,
                        shop = shop,
                        offers = offers,
                        events = events,
                        products = products,
                        productOffers = productOffers,
                        distanceKm = distanceKm,
                        isBookmarked = isBookmarked,
                        errorMessage = null
                    )
                }
                observeLiveShopContent(shopId, user?.id)
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = UserFacingError.from(
                            e,
                            "We couldn't load this shop right now. Please try again."
                        )
                    )
                }
            }
        }
    }

    private suspend fun computeDistanceToShop(shop: Shop, userId: String?): Double? {
        if (!GeoUtils.isValidCoordinate(shop.address.latitude, shop.address.longitude)) return null
        val local = customerPreferences.selectedLocation.value
        if (local != null && GeoUtils.isValidCoordinate(local.latitude, local.longitude)) {
            return GeoUtils.distanceBetweenKm(
                local.latitude, local.longitude,
                shop.address.latitude, shop.address.longitude
            ).takeIf { it < Double.MAX_VALUE }
        }
        if (userId != null) {
            val saved = addressRepository.getDefaultAddress(userId).getOrNull()
            if (saved != null && GeoUtils.isValidCoordinate(saved.latitude, saved.longitude)) {
                return GeoUtils.distanceBetweenKm(
                    saved.latitude, saved.longitude,
                    shop.address.latitude, shop.address.longitude
                ).takeIf { it < Double.MAX_VALUE }
            }
        }
        val gps = locationService.getCurrentLocation() ?: return null
        return GeoUtils.distanceBetweenKm(
            gps.latitude, gps.longitude,
            shop.address.latitude, shop.address.longitude
        ).takeIf { it < Double.MAX_VALUE }
    }

    private fun observeLiveShopContent(shopId: String, userId: String?) {
        offersJob?.cancel()
        productsJob?.cancel()
        savedShopsJob?.cancel()
        savedOffersJob?.cancel()

        offersJob = viewModelScope.launch {
            offerRepository.observeOffersByShop(shopId)
                .retryWhen { _, attempt ->
                    delay(((attempt + 1).coerceAtMost(6)) * 1_000L)
                    attempt < 5
                }
                .catch { }
                .collect { offers ->
                    val liveOffers = offers.filter { it.isLive() }
                    _uiState.update { state ->
                        state.copy(
                            offers = liveOffers,
                            productOffers = buildProductOffersMap(state.products, liveOffers)
                        )
                    }
                }
        }

        productsJob = viewModelScope.launch {
            productRepository.observeProductsByShop(shopId)
                .retryWhen { _, attempt ->
                    delay(((attempt + 1).coerceAtMost(6)) * 1_000L)
                    attempt < 5
                }
                .catch { }
                .collect { products ->
                    _uiState.update { state ->
                        state.copy(
                            products = products,
                            productOffers = buildProductOffersMap(products, state.offers)
                        )
                    }
                }
        }

        if (userId != null) {
            savedShopsJob = viewModelScope.launch {
                bookmarkRepository.observeBookmarkedShopIds(userId)
                    .catch { }
                    .collect { ids ->
                        _uiState.update { it.copy(isBookmarked = shopId in ids) }
                    }
            }
            savedOffersJob = viewModelScope.launch {
                bookmarkRepository.observeBookmarkedOfferIds(userId)
                    .catch { }
                    .collect { ids ->
                        _uiState.update { it.copy(bookmarkedOfferIds = ids) }
                    }
            }
        }
    }

    private fun buildProductOffersMap(
        products: List<Product>,
        offers: List<Offer>
    ): Map<String, List<Offer>> {
        if (products.isEmpty()) return emptyMap()
        return products.associate { product ->
            val applicable = offers.filter { offer ->
                offer.productIds.isEmpty() || offer.productIds.contains(product.id)
            }
            product.id to applicable
        }
    }

    fun toggleBookmark(shopId: String) {
        viewModelScope.launch {
            val user = authRepository.currentUser.first()
            if (user == null) {
                _uiState.update {
                    it.copy(
                        snackbarMessage = "Sign in to save this shop across your devices.",
                        snackbarRequiresSignIn = true
                    )
                }
                return@launch
            }
            val wasBookmarked = _uiState.value.isBookmarked
            _uiState.update { it.copy(isBookmarked = !wasBookmarked) }

            bookmarkRepository.toggleBookmark(
                userId = user.id,
                itemId = shopId,
                type = BookmarkType.SHOP,
                shopId = shopId
            ).onSuccess { saved ->
                _uiState.update {
                    it.copy(
                        isBookmarked = saved,
                        snackbarMessage = if (saved) "Shop saved" else "Removed from saved shops",
                        snackbarRequiresSignIn = false
                    )
                }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        isBookmarked = wasBookmarked,
                        snackbarMessage = UserFacingError.from(err, "We couldn't update saved shops right now."),
                        snackbarRequiresSignIn = false
                    )
                }
            }
        }
    }

    fun toggleOfferBookmark(offer: Offer) {
        viewModelScope.launch {
            val user = authRepository.currentUser.first()
            if (user == null) {
                _uiState.update {
                    it.copy(
                        snackbarMessage = "Sign in to save deals for later.",
                        snackbarRequiresSignIn = true
                    )
                }
                return@launch
            }
            val wasBookmarked = offer.id in _uiState.value.bookmarkedOfferIds
            val optimistic = if (wasBookmarked) {
                _uiState.value.bookmarkedOfferIds - offer.id
            } else {
                _uiState.value.bookmarkedOfferIds + offer.id
            }
            _uiState.update { it.copy(bookmarkedOfferIds = optimistic) }

            bookmarkRepository.toggleBookmark(
                userId = user.id,
                itemId = offer.id,
                type = BookmarkType.OFFER,
                shopId = offer.shopId
            ).onSuccess { saved ->
                _uiState.update { state ->
                    val synced = if (saved) state.bookmarkedOfferIds + offer.id else state.bookmarkedOfferIds - offer.id
                    state.copy(
                        bookmarkedOfferIds = synced,
                        snackbarMessage = if (saved) "Deal saved" else "Removed from saved deals",
                        snackbarRequiresSignIn = false
                    )
                }
            }.onFailure { err ->
                _uiState.update { state ->
                    val rolledBack = if (wasBookmarked) state.bookmarkedOfferIds + offer.id else state.bookmarkedOfferIds - offer.id
                    state.copy(
                        bookmarkedOfferIds = rolledBack,
                        snackbarMessage = UserFacingError.from(err, "We couldn't update saved deals right now."),
                        snackbarRequiresSignIn = false
                    )
                }
            }
        }
    }

    fun clearSnackbar() {
        _uiState.update { it.copy(snackbarMessage = null, snackbarRequiresSignIn = false) }
    }
}

data class ShopDetailUiState(
    val isLoading: Boolean = false,
    val shop: Shop? = null,
    val offers: List<Offer> = emptyList(),
    val events: List<Event> = emptyList(),
    val products: List<Product> = emptyList(),
    val productOffers: Map<String, List<Offer>> = emptyMap(),
    val distanceKm: Double? = null,
    val isBookmarked: Boolean = false,
    val bookmarkedOfferIds: Set<String> = emptySet(),
    val errorMessage: String? = null,
    val snackbarMessage: String? = null,
    val snackbarRequiresSignIn: Boolean = false
)
