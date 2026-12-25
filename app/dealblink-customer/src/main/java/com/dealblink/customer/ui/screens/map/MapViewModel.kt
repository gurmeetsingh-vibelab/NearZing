package com.dealblink.customer.ui.screens.map

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dealblink.customer.data.CustomerPreferences
import com.dealblink.shared.core.config.AppConfig
import com.dealblink.shared.core.data.model.Address
import com.dealblink.shared.core.data.model.Offer
import com.dealblink.shared.core.data.model.Shop
import com.dealblink.shared.core.data.model.ShopCategories
import com.dealblink.shared.core.data.model.isLive
import com.dealblink.shared.core.error.UserFacingError
import com.dealblink.shared.core.location.GeoUtils
import com.dealblink.shared.core.location.GeocodingService
import com.dealblink.shared.core.location.LocationService
import com.dealblink.shared.firebase.repository.AddressRepository
import com.dealblink.shared.firebase.repository.AuthRepository
import com.dealblink.shared.firebase.repository.OfferRepository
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

@HiltViewModel
class MapViewModel @Inject constructor(
    private val shopRepository: ShopRepository,
    private val offerRepository: OfferRepository,
    private val authRepository: AuthRepository,
    private val addressRepository: AddressRepository,
    private val locationService: LocationService,
    private val geocodingService: GeocodingService,
    private val customerPreferences: CustomerPreferences
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        MapUiState(
            radiusKm = customerPreferences.radiusKm.value,
            currentLocation = customerPreferences.selectedLocation.value
        )
    )
    val uiState: StateFlow<MapUiState> = _uiState.asStateFlow()

    fun loadMapData(forceGps: Boolean = false) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            try {
                val resolvedAddress = resolveLocation(forceGps)
                val radiusKm = maxOf(_uiState.value.radiusKm, 25.0)

                val (shops, offersByShop) = coroutineScope {
                    val shopsDef = async {
                        if (resolvedAddress != null && GeoUtils.isValidCoordinate(resolvedAddress.latitude, resolvedAddress.longitude)) {
                            shopRepository.getNearbyShops(
                                resolvedAddress.latitude,
                                resolvedAddress.longitude,
                                radiusKm = radiusKm
                            ).getOrElse { throw it }
                        } else {
                            shopRepository.getAllShops().getOrElse { throw it }
                        }
                    }
                    val offersDef = async {
                        offerRepository.getActiveOffers()
                            .getOrElse { emptyList() }
                            .filter { it.isLive() }
                            .groupBy { it.shopId }
                    }
                    shopsDef.await() to offersDef.await()
                }

                _uiState.update {
                    it.copy(
                        isLoading = false,
                        currentLocation = resolvedAddress,
                        allShops = shops.filter { s -> GeoUtils.isValidCoordinate(s.address.latitude, s.address.longitude) },
                        shopOffers = offersByShop,
                        errorMessage = null
                    )
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = UserFacingError.from(
                            e,
                            "We couldn't load nearby shops on the map right now. Please try again."
                        )
                    )
                }
            }
        }
    }

    fun selectCategory(category: String) {
        _uiState.update { it.copy(selectedCategory = category, selectedShop = null) }
    }

    fun selectRadius(radiusKm: Double) {
        customerPreferences.setRadiusKm(radiusKm)
        _uiState.update { it.copy(radiusKm = radiusKm, selectedShop = null) }
    }

    fun selectShop(shop: Shop?) {
        _uiState.update { it.copy(selectedShop = shop) }
    }

    private suspend fun resolveLocation(forceGps: Boolean): Address? {
        if (forceGps) {
            val gps = locationService.getCurrentLocation()
            if (gps != null) {
                return geocodingService.getAddressFromLocation(gps.latitude, gps.longitude)
                    ?: Address(latitude = gps.latitude, longitude = gps.longitude, formattedAddress = "Current location")
            }
        }
        customerPreferences.selectedLocation.value?.let { return it }

        val user = authRepository.currentUser.first()
        if (user != null) {
            addressRepository.getDefaultAddress(user.id).getOrNull()?.let { saved ->
                return Address(
                    street = saved.street,
                    city = saved.city,
                    state = saved.state,
                    zipCode = saved.zipCode,
                    country = saved.country,
                    latitude = saved.latitude,
                    longitude = saved.longitude,
                    formattedAddress = saved.formattedAddress
                )
            }
        }

        val gps = locationService.getCurrentLocation() ?: return null
        return geocodingService.getAddressFromLocation(gps.latitude, gps.longitude)
            ?: Address(latitude = gps.latitude, longitude = gps.longitude, formattedAddress = "Current location")
    }
}

data class MapUiState(
    val isLoading: Boolean = false,
    val allShops: List<Shop> = emptyList(),
    val shopOffers: Map<String, List<Offer>> = emptyMap(),
    val selectedCategory: String = "All",
    val radiusKm: Double = AppConfig.DEFAULT_SEARCH_RADIUS_KM,
    val selectedShop: Shop? = null,
    val currentLocation: Address? = null,
    val errorMessage: String? = null
) {
    val visibleShops: List<Shop>
        get() {
            val cat = if (selectedCategory == "All") null else ShopCategories.getCategoryByName(selectedCategory)
            val loc = currentLocation
            return allShops.filter { shop ->
                val matchesCat = cat == null || shop.category.id == cat.id
                val matchesRadius = if (loc != null && GeoUtils.isValidCoordinate(loc.latitude, loc.longitude)) {
                    GeoUtils.distanceBetweenKm(
                        loc.latitude, loc.longitude,
                        shop.address.latitude, shop.address.longitude
                    ) <= radiusKm
                } else true
                matchesCat && matchesRadius
            }
        }
}
