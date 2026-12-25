package com.dealblink.business.ui.screens.shop

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dealblink.shared.core.data.model.Address
import com.dealblink.shared.core.data.model.BusinessDayHours
import com.dealblink.shared.core.data.model.ContactInfo
import com.dealblink.shared.core.data.model.Shop
import com.dealblink.shared.core.data.model.ShopCategories
import com.dealblink.shared.core.data.model.ShopCategory
import com.dealblink.shared.core.data.model.ShopType
import com.dealblink.shared.core.error.userFacingMessage
import com.dealblink.shared.core.location.GeocodingService
import com.dealblink.shared.core.location.LocationService
import com.dealblink.shared.core.validation.ShopValidator
import com.dealblink.shared.firebase.repository.AuthRepository
import com.dealblink.shared.firebase.repository.ImageRepository
import com.dealblink.shared.firebase.repository.ShopRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.Locale
import javax.inject.Inject

val SHOP_WEEK_DAYS: List<String> = listOf(
    "Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday", "Sunday"
)

private fun defaultWeeklyHours(): Map<String, BusinessDayHours> =
    SHOP_WEEK_DAYS.associateWith { BusinessDayHours(closed = false, opensAt = "09:00", closesAt = "21:00") }

private fun normalizeWeeklyHours(source: Map<String, BusinessDayHours>): Map<String, BusinessDayHours> {
    if (source.isEmpty()) return defaultWeeklyHours()
    return SHOP_WEEK_DAYS.associateWith { day ->
        val lower = day.lowercase(Locale.ROOT)
        val short = lower.take(3)
        source.entries.firstOrNull { (k, _) ->
            val keyNorm = k.trim().lowercase(Locale.ROOT)
            keyNorm == lower || keyNorm == short
        }?.value ?: BusinessDayHours(closed = false, opensAt = "09:00", closesAt = "21:00")
    }
}

@HiltViewModel
class AddEditShopViewModel @Inject constructor(
    private val authRepository: AuthRepository,
    private val shopRepository: ShopRepository,
    private val imageRepository: ImageRepository,
    private val locationService: LocationService,
    private val geocodingService: GeocodingService
) : ViewModel() {

    private val _uiState = MutableStateFlow(AddEditShopUiState())
    val uiState: StateFlow<AddEditShopUiState> = _uiState.asStateFlow()

    private var hasInitialized = false

    fun initializeWithShop(shop: Shop) {
        hasInitialized = true
        _uiState.update {
            it.copy(
                name = shop.name,
                description = shop.description,
                category = ShopCategories.getCategoryById(shop.category.id) ?: shop.category,
                subcategory = shop.subcategory,
                shopType = shop.shopType,
                mallName = shop.mallName,
                floorOrUnit = shop.floorOrUnit,
                street = shop.address.street,
                city = shop.address.city,
                state = shop.address.state,
                zipCode = shop.address.zipCode,
                country = shop.address.country,
                phone = shop.contactInfo.phone,
                whatsappNumber = shop.whatsappNumber,
                email = shop.contactInfo.email,
                website = shop.contactInfo.website,
                logoUrl = shop.logoUrl,
                bannerUrl = shop.bannerUrl,
                latitude = shop.address.latitude,
                longitude = shop.address.longitude,
                formattedAddress = shop.address.formattedAddress,
                businessHours = normalizeWeeklyHours(shop.businessHours),
                temporarilyClosed = shop.temporarilyClosed,
                isEditMode = true,
                originalShop = shop,
                isLoading = false,
                errorMessage = null
            )
        }
        validateAll(showErrors = false)
    }

    fun loadShop(shopId: String? = null) {
        if (hasInitialized) return
        hasInitialized = true
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }

            val user = authRepository.currentUser.first()
            if (user == null) {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = "Your session has expired. Please sign in again."
                    )
                }
                return@launch
            }

            if (!shopId.isNullOrBlank()) {
                shopRepository.getShop(shopId)
                    .onSuccess { shop -> initializeWithShop(shop) }
                    .onFailure { err ->
                        _uiState.update {
                            it.copy(
                                isLoading = false,
                                errorMessage = err.userFacingMessage("We couldn't load your shop details.")
                            )
                        }
                    }
            } else {
                shopRepository.getShopByOwner(user.id)
                    .onSuccess { shop ->
                        if (shop != null) {
                            initializeWithShop(shop)
                        } else {
                            // Pre-fill owner contact details for brand-new shop onboarding
                            _uiState.update {
                                it.copy(
                                    isLoading = false,
                                    isEditMode = false,
                                    phone = it.phone.ifBlank { user.phone },
                                    email = it.email.ifBlank { user.email },
                                    country = it.country.ifBlank { "India" }
                                )
                            }
                            validateAll(showErrors = false)
                        }
                    }
                    .onFailure { err ->
                        _uiState.update {
                            it.copy(
                                isLoading = false,
                                errorMessage = err.userFacingMessage("We couldn't load your shop details.")
                            )
                        }
                    }
            }
        }
    }

    fun updateName(value: String) {
        _uiState.update { it.copy(name = value, errorMessage = null) }
        validateAll(showErrors = _uiState.value.hasAttemptedSave)
    }

    fun updateDescription(value: String) {
        _uiState.update { it.copy(description = value) }
        validateAll(showErrors = _uiState.value.hasAttemptedSave)
    }

    fun updateCategory(category: ShopCategory) {
        _uiState.update {
            it.copy(
                category = category,
                subcategory = if (it.subcategory in category.subcategories) it.subcategory else ""
            )
        }
        validateAll(showErrors = _uiState.value.hasAttemptedSave)
    }

    fun updateSubcategory(value: String) {
        _uiState.update { it.copy(subcategory = value) }
    }

    fun updateShopType(shopType: ShopType) {
        _uiState.update { it.copy(shopType = shopType) }
    }

    fun updateMallName(value: String) {
        _uiState.update { it.copy(mallName = value) }
    }

    fun updateFloorOrUnit(value: String) {
        _uiState.update { it.copy(floorOrUnit = value) }
    }

    fun updateStreet(value: String) {
        _uiState.update { it.copy(street = value) }
        validateAll(showErrors = _uiState.value.hasAttemptedSave)
    }

    fun updateCity(value: String) {
        _uiState.update { it.copy(city = value) }
        validateAll(showErrors = _uiState.value.hasAttemptedSave)
    }

    fun updateState(value: String) {
        _uiState.update { it.copy(state = value) }
    }

    fun updateZipCode(value: String) {
        _uiState.update { it.copy(zipCode = value) }
    }

    fun updateCountry(value: String) {
        _uiState.update { it.copy(country = value) }
        validateAll(showErrors = _uiState.value.hasAttemptedSave)
    }

    fun updatePhone(value: String) {
        _uiState.update { it.copy(phone = value) }
        validateAll(showErrors = _uiState.value.hasAttemptedSave)
    }

    fun updateWhatsappNumber(value: String) {
        _uiState.update { it.copy(whatsappNumber = value) }
        validateAll(showErrors = _uiState.value.hasAttemptedSave)
    }

    fun updateEmail(value: String) {
        _uiState.update { it.copy(email = value) }
        validateAll(showErrors = _uiState.value.hasAttemptedSave)
    }

    fun updateWebsite(value: String) {
        _uiState.update { it.copy(website = value) }
        validateAll(showErrors = _uiState.value.hasAttemptedSave)
    }

    fun updateTemporarilyClosed(value: Boolean) {
        _uiState.update { it.copy(temporarilyClosed = value) }
    }

    fun updateDayHours(day: String, hours: BusinessDayHours) {
        _uiState.update { state ->
            val updated = state.businessHours.toMutableMap()
            updated[day] = hours
            state.copy(businessHours = updated)
        }
    }

    fun applyDayHoursToAll(sourceDay: String) {
        val template = _uiState.value.businessHours[sourceDay] ?: return
        _uiState.update { state ->
            state.copy(businessHours = SHOP_WEEK_DAYS.associateWith { template })
        }
    }

    fun updateLocationFromMap(selection: SelectedMapLocation) {
        _uiState.update { state ->
            val fallbackStreet = selection.street.ifBlank {
                selection.formattedAddress.substringBefore(",").trim()
            }
            state.copy(
                formattedAddress = selection.formattedAddress,
                street = fallbackStreet.ifBlank { state.street },
                city = selection.city.ifBlank { state.city },
                state = selection.state.ifBlank { state.state },
                zipCode = selection.zipCode.ifBlank { state.zipCode },
                country = selection.country.ifBlank { state.country.ifBlank { "India" } },
                latitude = selection.latitude,
                longitude = selection.longitude,
                locationError = null
            )
        }
        validateAll(showErrors = _uiState.value.hasAttemptedSave)
    }

    fun detectCurrentLocation() {
        viewModelScope.launch {
            _uiState.update { it.copy(isDetectingLocation = true, locationError = null, errorMessage = null) }
            try {
                val location = locationService.getCurrentLocation()
                if (location == null) {
                    _uiState.update {
                        it.copy(
                            isDetectingLocation = false,
                            locationError = "Couldn't read GPS signal. Turn on location services or pick your shop on the map."
                        )
                    }
                    return@launch
                }

                val address = geocodingService.getAddressFromLocation(location.latitude, location.longitude)
                if (address != null) {
                    updateLocationFromMap(
                        SelectedMapLocation(
                            formattedAddress = address.formattedAddress.ifBlank {
                                String.format("%.5f, %.5f", location.latitude, location.longitude)
                            },
                            street = address.street,
                            city = address.city,
                            state = address.state,
                            zipCode = address.zipCode,
                            country = address.country,
                            latitude = location.latitude,
                            longitude = location.longitude
                        )
                    )
                } else {
                    _uiState.update {
                        it.copy(
                            latitude = location.latitude,
                            longitude = location.longitude,
                            formattedAddress = it.formattedAddress.ifBlank {
                                String.format("%.5f, %.5f", location.latitude, location.longitude)
                            },
                            locationError = null
                        )
                    }
                    validateAll(showErrors = _uiState.value.hasAttemptedSave)
                }
                _uiState.update { it.copy(isDetectingLocation = false) }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isDetectingLocation = false,
                        locationError = e.userFacingMessage("Could not detect current location. Please use Pick on Map.")
                    )
                }
            }
        }
    }

    fun uploadBanner(imageUri: Uri) {
        viewModelScope.launch {
            _uiState.update { it.copy(isUploadingBanner = true, bannerUploadProgress = 0f, errorMessage = null) }
            val shopId = _uiState.value.originalShop?.id.orEmpty()
            imageRepository.uploadShopBanner(shopId, imageUri) { progress ->
                _uiState.update { it.copy(bannerUploadProgress = progress) }
            }.onSuccess { imageUrl ->
                _uiState.update {
                    it.copy(
                        bannerUrl = imageUrl,
                        isUploadingBanner = false,
                        bannerUploadProgress = 0f
                    )
                }
            }.onFailure { exception ->
                _uiState.update {
                    it.copy(
                        isUploadingBanner = false,
                        bannerUploadProgress = 0f,
                        errorMessage = exception.userFacingMessage("Banner photo could not be uploaded. Please try again.")
                    )
                }
            }
        }
    }

    fun removeBanner() {
        _uiState.update { it.copy(bannerUrl = "") }
    }

    fun uploadLogo(imageUri: Uri) {
        viewModelScope.launch {
            _uiState.update { it.copy(isUploadingLogo = true, logoUploadProgress = 0f, errorMessage = null) }
            val shopId = _uiState.value.originalShop?.id.orEmpty()
            imageRepository.uploadShopLogo(shopId, imageUri) { progress ->
                _uiState.update { it.copy(logoUploadProgress = progress) }
            }.onSuccess { imageUrl ->
                _uiState.update {
                    it.copy(
                        logoUrl = imageUrl,
                        isUploadingLogo = false,
                        logoUploadProgress = 0f
                    )
                }
            }.onFailure { exception ->
                _uiState.update {
                    it.copy(
                        isUploadingLogo = false,
                        logoUploadProgress = 0f,
                        errorMessage = exception.userFacingMessage("Shop logo could not be uploaded. Please try again.")
                    )
                }
            }
        }
    }

    fun removeLogo() {
        _uiState.update { it.copy(logoUrl = "") }
    }

    private fun buildCandidateShop(ownerId: String): Shop {
        val s = _uiState.value
        val formatted = s.formattedAddress.ifBlank {
            listOf(s.street, s.city, s.state, s.zipCode, s.country)
                .filter { it.isNotBlank() }
                .joinToString(", ")
        }
        val address = Address(
            street = s.street.trim(),
            city = s.city.trim(),
            state = s.state.trim(),
            zipCode = s.zipCode.trim(),
            country = s.country.trim().ifBlank { "India" },
            latitude = s.latitude,
            longitude = s.longitude,
            formattedAddress = formatted
        )
        val contactInfo = ContactInfo(
            phone = s.phone.trim(),
            email = s.email.trim(),
            website = s.website.trim()
        )
        val hours = normalizeWeeklyHours(s.businessHours)

        return if (s.isEditMode && s.originalShop != null) {
            s.originalShop.copy(
                name = s.name.trim(),
                description = s.description.trim(),
                category = s.category,
                subcategory = s.subcategory.trim(),
                shopType = s.shopType,
                mallName = s.mallName.trim(),
                floorOrUnit = s.floorOrUnit.trim(),
                address = address,
                contactInfo = contactInfo,
                whatsappNumber = s.whatsappNumber.trim(),
                logoUrl = s.logoUrl,
                bannerUrl = s.bannerUrl,
                businessHours = hours,
                temporarilyClosed = s.temporarilyClosed
            )
        } else {
            Shop(
                ownerId = ownerId,
                name = s.name.trim(),
                description = s.description.trim(),
                category = s.category,
                subcategory = s.subcategory.trim(),
                shopType = s.shopType,
                mallName = s.mallName.trim(),
                floorOrUnit = s.floorOrUnit.trim(),
                address = address,
                contactInfo = contactInfo,
                whatsappNumber = s.whatsappNumber.trim(),
                logoUrl = s.logoUrl,
                bannerUrl = s.bannerUrl,
                businessHours = hours,
                temporarilyClosed = s.temporarilyClosed
            )
        }
    }

    private fun validateAll(showErrors: Boolean): Boolean {
        val s = _uiState.value
        val candidate = buildCandidateShop(ownerId = s.originalShop?.ownerId.orEmpty())
        val sharedResult = ShopValidator.validate(candidate)

        val extraErrors = linkedMapOf<String, String>()
        if (s.street.isBlank()) extraErrors["street"] = "Street address is required."
        if (s.city.isBlank()) extraErrors["city"] = "City is required."
        if (s.phone.isBlank()) extraErrors["phone"] = "Phone number is required."
        if (s.whatsappNumber.isNotBlank() && !PHONE_REGEX.matches(s.whatsappNumber.trim())) {
            extraErrors["whatsapp"] = "Enter a valid WhatsApp number."
        }
        if (s.website.isNotBlank() && !WEBSITE_REGEX.matches(s.website.trim())) {
            extraErrors["website"] = "Enter a valid website URL (e.g. https://yourshop.in)."
        }

        val merged = linkedMapOf<String, String>().apply {
            putAll(sharedResult.fieldErrors)
            extraErrors.forEach { (k, v) -> putIfAbsent(k, v) }
        }

        val isValid = merged.isEmpty()
        _uiState.update {
            it.copy(
                isFormValid = isValid,
                nameError = if (showErrors) merged["name"] else null,
                descriptionError = if (showErrors) merged["description"] else null,
                streetError = if (showErrors) (merged["street"] ?: merged["address"]) else null,
                cityError = if (showErrors) merged["city"] else null,
                locationError = if (showErrors) merged["location"] else null,
                phoneError = if (showErrors) merged["phone"] else null,
                whatsappError = if (showErrors) merged["whatsapp"] else null,
                emailError = if (showErrors) merged["email"] else null,
                websiteError = if (showErrors) merged["website"] else null
            )
        }
        return isValid
    }

    fun saveShop() {
        _uiState.update { it.copy(hasAttemptedSave = true, errorMessage = null) }
        if (!validateAll(showErrors = true)) {
            _uiState.update {
                it.copy(errorMessage = "Please fix the highlighted fields before saving.")
            }
            return
        }
        if (_uiState.value.isUploadingBanner || _uiState.value.isUploadingLogo) {
            _uiState.update {
                it.copy(errorMessage = "Please wait for photo upload to finish before saving.")
            }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            try {
                val user = authRepository.currentUser.first()
                if (user == null) {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = "Your session has expired. Please sign in again."
                        )
                    }
                    return@launch
                }

                val shop = buildCandidateShop(ownerId = user.id)
                val result = if (_uiState.value.isEditMode) {
                    shopRepository.updateShop(shop)
                } else {
                    shopRepository.createShop(shop)
                }

                result.onSuccess {
                    _uiState.update { it.copy(isLoading = false, isSuccess = true) }
                }.onFailure { exception ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = exception.userFacingMessage("We couldn't save your shop. Please try again.")
                        )
                    }
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = e.userFacingMessage("We couldn't save your shop. Please try again.")
                    )
                }
            }
        }
    }

    private companion object {
        val PHONE_REGEX = Regex("^[+]?[0-9\\s\\-()]{7,18}$")
        val WEBSITE_REGEX = Regex("^(https?://)?[\\da-zA-Z.-]+\\.[a-zA-Z]{2,}([/\\w .?=&%-]*)*/?$")
    }
}

data class AddEditShopUiState(
    val name: String = "",
    val description: String = "",
    val category: ShopCategory = ShopCategories.FOOD_BEVERAGES,
    val subcategory: String = "",
    val shopType: ShopType = ShopType.STORE,
    val mallName: String = "",
    val floorOrUnit: String = "",
    val street: String = "",
    val city: String = "",
    val state: String = "",
    val zipCode: String = "",
    val country: String = "India",
    val phone: String = "",
    val whatsappNumber: String = "",
    val email: String = "",
    val website: String = "",
    val logoUrl: String = "",
    val bannerUrl: String = "",
    val businessHours: Map<String, BusinessDayHours> = defaultWeeklyHours(),
    val temporarilyClosed: Boolean = false,

    val latitude: Double = 0.0,
    val longitude: Double = 0.0,
    val formattedAddress: String = "",

    val nameError: String? = null,
    val descriptionError: String? = null,
    val streetError: String? = null,
    val cityError: String? = null,
    val locationError: String? = null,
    val phoneError: String? = null,
    val whatsappError: String? = null,
    val emailError: String? = null,
    val websiteError: String? = null,

    val hasAttemptedSave: Boolean = false,
    val isLoading: Boolean = false,
    val isDetectingLocation: Boolean = false,
    val isFormValid: Boolean = false,
    val isEditMode: Boolean = false,
    val isSuccess: Boolean = false,
    val isUploadingBanner: Boolean = false,
    val bannerUploadProgress: Float = 0f,
    val isUploadingLogo: Boolean = false,
    val logoUploadProgress: Float = 0f,
    val errorMessage: String? = null,
    val originalShop: Shop? = null
)
