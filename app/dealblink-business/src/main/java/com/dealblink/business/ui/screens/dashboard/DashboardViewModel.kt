package com.dealblink.business.ui.screens.dashboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dealblink.shared.core.data.model.Offer
import com.dealblink.shared.core.data.model.OfferStatus
import com.dealblink.shared.core.data.model.Shop
import com.dealblink.shared.core.data.model.User
import com.dealblink.shared.core.data.model.isFlashSale
import com.dealblink.shared.core.data.model.status
import com.dealblink.shared.core.error.userFacingMessage
import com.dealblink.shared.firebase.repository.AuthRepository
import com.dealblink.shared.firebase.repository.OfferRepository
import com.dealblink.shared.firebase.repository.ProductRepository
import com.dealblink.shared.firebase.repository.ShopRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class DashboardUiState(
    val isLoading: Boolean = true,
    val isRefreshing: Boolean = false,
    val user: User? = null,
    val shop: Shop? = null,
    val productCount: Int = 0,
    val activeProductCount: Int = 0,
    val activeOffersCount: Int = 0,
    val liveFlashSalesCount: Int = 0,
    val scheduledPromotionsCount: Int = 0,
    val pausedPromotionsCount: Int = 0,
    val expiredPromotionsCount: Int = 0,
    val liveFlashSales: List<Offer> = emptyList(),
    val errorMessage: String? = null
)

@HiltViewModel
class DashboardViewModel @Inject constructor(
    private val authRepository: AuthRepository,
    private val shopRepository: ShopRepository,
    private val productRepository: ProductRepository,
    private val offerRepository: OfferRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(DashboardUiState())
    val uiState: StateFlow<DashboardUiState> = _uiState.asStateFlow()

    init {
        observeCurrentUser()
    }

    private fun observeCurrentUser() {
        viewModelScope.launch {
            authRepository.currentUser.collect { user ->
                _uiState.update { it.copy(user = user) }
                if (user != null) {
                    loadShopData(ownerId = user.id, showInitialLoader = _uiState.value.shop == null)
                } else {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            isRefreshing = false,
                            shop = null
                        )
                    }
                }
            }
        }
    }

    fun refresh() {
        viewModelScope.launch {
            val currentUser = _uiState.value.user ?: authRepository.currentUser.first()
            if (currentUser == null) {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        isRefreshing = false,
                        errorMessage = "Your session has expired. Please sign in again."
                    )
                }
                return@launch
            }
            _uiState.update { it.copy(isRefreshing = true, errorMessage = null) }
            loadShopData(ownerId = currentUser.id, showInitialLoader = false)
        }
    }

    fun loadDashboardData() {
        refresh()
    }

    private suspend fun loadShopData(ownerId: String, showInitialLoader: Boolean) {
        if (showInitialLoader) {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
        }
        try {
            shopRepository.getShopByOwner(ownerId)
                .onSuccess { shop ->
                    if (shop == null) {
                        _uiState.update {
                            it.copy(
                                isLoading = false,
                                isRefreshing = false,
                                shop = null,
                                productCount = 0,
                                activeProductCount = 0,
                                activeOffersCount = 0,
                                liveFlashSalesCount = 0,
                                scheduledPromotionsCount = 0,
                                pausedPromotionsCount = 0,
                                expiredPromotionsCount = 0,
                                liveFlashSales = emptyList(),
                                errorMessage = null
                            )
                        }
                    } else {
                        _uiState.update { it.copy(shop = shop, errorMessage = null) }
                        loadShopStatistics(shop.id)
                    }
                }
                .onFailure { exception ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            isRefreshing = false,
                            errorMessage = exception.userFacingMessage("We couldn't load your shop overview.")
                        )
                    }
                }
        } catch (e: Exception) {
            _uiState.update {
                it.copy(
                    isLoading = false,
                    isRefreshing = false,
                    errorMessage = e.userFacingMessage("We couldn't load your dashboard.")
                )
            }
        }
    }

    private suspend fun loadShopStatistics(shopId: String) {
        try {
            val (productsResult, offersResult) = coroutineScope {
                val productsDeferred = async { productRepository.getAllProductsByShop(shopId) }
                val offersDeferred = async { offerRepository.getAllOffersByShop(shopId) }
                productsDeferred.await() to offersDeferred.await()
            }

            val products = productsResult.getOrDefault(emptyList())
            val offers = offersResult.getOrDefault(emptyList())
            val now = System.currentTimeMillis()

            val liveOffers = offers.filter { it.status(now) == OfferStatus.LIVE }
            val liveFlashSales = liveOffers.filter { it.isFlashSale() }.sortedBy { it.endDate }
            val scheduledCount = offers.count { it.status(now) == OfferStatus.UPCOMING }
            val pausedCount = offers.count { it.status(now) == OfferStatus.PAUSED }
            val expiredCount = offers.count { it.status(now) == OfferStatus.EXPIRED }

            _uiState.update {
                it.copy(
                    isLoading = false,
                    isRefreshing = false,
                    productCount = products.size,
                    activeProductCount = products.count { p -> p.isAvailable },
                    activeOffersCount = liveOffers.size,
                    liveFlashSalesCount = liveFlashSales.size,
                    scheduledPromotionsCount = scheduledCount,
                    pausedPromotionsCount = pausedCount,
                    expiredPromotionsCount = expiredCount,
                    liveFlashSales = liveFlashSales,
                    errorMessage = null
                )
            }
        } catch (e: Exception) {
            _uiState.update {
                it.copy(
                    isLoading = false,
                    isRefreshing = false,
                    errorMessage = e.userFacingMessage("We couldn't load shop metrics.")
                )
            }
        }
    }
}
