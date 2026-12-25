package com.dealblink.business.ui.screens.offers

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dealblink.shared.core.data.model.Offer
import com.dealblink.shared.core.data.model.OfferType
import com.dealblink.shared.core.data.model.Product
import com.dealblink.shared.core.error.userFacingMessage
import com.dealblink.shared.core.validation.OfferValidator
import com.dealblink.shared.firebase.repository.AuthRepository
import com.dealblink.shared.firebase.repository.ImageRepository
import com.dealblink.shared.firebase.repository.OfferRepository
import com.dealblink.shared.firebase.repository.ProductRepository
import com.dealblink.shared.firebase.repository.ShopRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.Calendar
import java.util.Locale
import javax.inject.Inject
import kotlin.math.abs
import kotlin.math.roundToInt

enum class DiscountMode(val label: String) {
    PERCENTAGE("% Off"),
    FLAT_AMOUNT("Flat ₹ Off"),
    NONE("No Discount")
}

enum class FlashSalePreset(val label: String) {
    TWO_HOURS("2 hrs"),
    FOUR_HOURS("4 hrs"),
    SIX_HOURS("6 hrs"),
    TODAY_ONLY("Today Only"),
    WEEKEND("Weekend")
}

@HiltViewModel
class AddEditOfferViewModel @Inject constructor(
    private val authRepository: AuthRepository,
    private val shopRepository: ShopRepository,
    private val offerRepository: OfferRepository,
    private val productRepository: ProductRepository,
    private val imageRepository: ImageRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(AddEditOfferUiState())
    val uiState: StateFlow<AddEditOfferUiState> = _uiState.asStateFlow()
    private var pendingPreselectedProductId: String? = null
    private var hasAppliedInitialType = false

    init {
        loadProducts()
    }

    fun applyInitialOfferType(offerType: OfferType?) {
        if (offerType == null || hasAppliedInitialType || _uiState.value.isEditMode) return
        hasAppliedInitialType = true
        updateOfferType(offerType)
        if (offerType == OfferType.FLASH_SALE) {
            applyFlashSalePreset(FlashSalePreset.FOUR_HOURS)
        }
    }

    fun initializeWithOffer(offer: Offer) {
        pendingPreselectedProductId = null
        hasAppliedInitialType = true
        val mode = when {
            offer.discountPercentage > 0.0 -> DiscountMode.PERCENTAGE
            offer.discountAmount > 0.0 -> DiscountMode.FLAT_AMOUNT
            offer.offerType.requiresDiscount() -> DiscountMode.PERCENTAGE
            else -> DiscountMode.NONE
        }
        _uiState.update {
            it.copy(
                title = offer.title,
                description = offer.description,
                offerType = offer.offerType,
                discountMode = mode,
                discountPercentageInput = formatNumericInput(offer.discountPercentage),
                discountAmountInput = formatNumericInput(offer.discountAmount),
                minimumPurchaseInput = formatNumericInput(offer.minimumPurchase),
                startDate = offer.startDate,
                endDate = offer.endDate,
                eventTime = if (offer.offerType.requiresEventDetails()) {
                    offer.eventTime.ifBlank { DEFAULT_EVENT_TIME_RANGE }
                } else {
                    offer.eventTime
                },
                eventLocation = offer.eventLocation,
                termsAndConditions = offer.termsAndConditions,
                imageUrl = offer.imageUrl,
                bannerUrl = offer.bannerUrl,
                selectedProductIds = offer.productIds,
                appliesToAllProducts = offer.productIds.isEmpty(),
                isEditMode = true,
                originalOffer = offer,
                isLoading = false
            )
        }
        validateAll(showErrors = false)
    }

    fun loadProducts() {
        viewModelScope.launch {
            _uiState.update { it.copy(isProductsLoading = true, productsError = null) }
            try {
                val user = authRepository.currentUser.first()
                if (user == null) {
                    _uiState.update {
                        it.copy(isProductsLoading = false, productsError = "Sign in to select products.")
                    }
                    return@launch
                }
                shopRepository.getShopByOwner(user.id)
                    .onSuccess { shop ->
                        if (shop == null) {
                            _uiState.update {
                                it.copy(
                                    isProductsLoading = false,
                                    productsError = "Create your shop before selecting products."
                                )
                            }
                            return@onSuccess
                        }
                        productRepository.getAllProductsByShop(shop.id)
                            .onSuccess { products ->
                                _uiState.update {
                                    it.copy(
                                        availableProducts = products,
                                        isProductsLoading = false,
                                        productsError = null
                                    )
                                }
                                applyPendingPreselectedProductIfNeeded(products)
                            }
                            .onFailure {
                                _uiState.update { state ->
                                    state.copy(
                                        isProductsLoading = false,
                                        productsError = "Products could not be loaded."
                                    )
                                }
                            }
                    }
                    .onFailure {
                        _uiState.update { state ->
                            state.copy(
                                isProductsLoading = false,
                                productsError = "Shop details could not be loaded."
                            )
                        }
                    }
            } catch (_: Exception) {
                _uiState.update {
                    it.copy(isProductsLoading = false, productsError = "Products could not be loaded.")
                }
            }
        }
    }

    fun setPreselectedProduct(productId: String) {
        val productExists = _uiState.value.availableProducts.any { it.id == productId }
        if (productExists) {
            _uiState.update {
                it.copy(selectedProductIds = listOf(productId), appliesToAllProducts = false)
            }
            pendingPreselectedProductId = null
        } else {
            pendingPreselectedProductId = productId
        }
        validateAll(showErrors = _uiState.value.hasAttemptedSave)
    }

    private fun applyPendingPreselectedProductIfNeeded(products: List<Product>) {
        val preselectedId = pendingPreselectedProductId ?: return
        if (products.any { it.id == preselectedId }) {
            _uiState.update {
                it.copy(selectedProductIds = listOf(preselectedId), appliesToAllProducts = false)
            }
            pendingPreselectedProductId = null
            validateAll(showErrors = _uiState.value.hasAttemptedSave)
        }
    }

    fun applyToAllProducts() {
        _uiState.update { it.copy(selectedProductIds = emptyList(), appliesToAllProducts = true) }
        validateAll(showErrors = _uiState.value.hasAttemptedSave)
    }

    fun applyToSpecificProducts() {
        _uiState.update { it.copy(appliesToAllProducts = false) }
        validateAll(showErrors = _uiState.value.hasAttemptedSave)
    }

    fun setSelectedProducts(productIds: Set<String>) {
        _uiState.update { state ->
            val availableIds = state.availableProducts.mapTo(hashSetOf()) { it.id }
            state.copy(
                appliesToAllProducts = false,
                selectedProductIds = productIds.filter { it in availableIds }
            )
        }
        validateAll(showErrors = _uiState.value.hasAttemptedSave)
    }

    fun loadOfferForEdit(offerId: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            offerRepository.getOffer(offerId)
                .onSuccess { offer -> initializeWithOffer(offer) }
                .onFailure { exception ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = exception.userFacingMessage("We couldn't load this promotion.")
                        )
                    }
                }
        }
    }

    fun updateTitle(value: String) {
        _uiState.update { it.copy(title = value, errorMessage = null) }
        validateAll(showErrors = _uiState.value.hasAttemptedSave)
    }

    fun updateDescription(value: String) {
        _uiState.update { it.copy(description = value) }
        validateAll(showErrors = _uiState.value.hasAttemptedSave)
    }

    fun updateOfferType(offerType: OfferType) {
        _uiState.update { state ->
            val adjustedDiscountMode = if (offerType.requiresDiscount() && state.discountMode == DiscountMode.NONE) {
                DiscountMode.PERCENTAGE
            } else {
                state.discountMode
            }
            val now = System.currentTimeMillis()
            val (nextStart, nextEnd) = if (offerType == OfferType.FLASH_SALE && !state.isEditMode) {
                now to (now + 4L * 3_600_000L)
            } else {
                state.startDate to state.endDate
            }
            state.copy(
                offerType = offerType,
                discountMode = adjustedDiscountMode,
                startDate = nextStart,
                endDate = nextEnd,
                eventTime = if (offerType.requiresEventDetails() && state.eventTime.isBlank()) {
                    DEFAULT_EVENT_TIME_RANGE
                } else {
                    state.eventTime
                }
            )
        }
        validateAll(showErrors = _uiState.value.hasAttemptedSave)
    }

    fun updateDiscountMode(mode: DiscountMode) {
        _uiState.update { state ->
            state.copy(
                discountMode = mode,
                discountPercentageInput = if (mode == DiscountMode.PERCENTAGE) state.discountPercentageInput else "",
                discountAmountInput = if (mode == DiscountMode.FLAT_AMOUNT) state.discountAmountInput else ""
            )
        }
        validateAll(showErrors = _uiState.value.hasAttemptedSave)
    }

    fun updateDiscountPercentageInput(raw: String) {
        val sanitized = sanitizeDecimalInput(raw)
        _uiState.update { it.copy(discountPercentageInput = sanitized, discountMode = DiscountMode.PERCENTAGE) }
        validateAll(showErrors = _uiState.value.hasAttemptedSave)
    }

    fun updateDiscountAmountInput(raw: String) {
        val sanitized = sanitizeDecimalInput(raw)
        _uiState.update { it.copy(discountAmountInput = sanitized, discountMode = DiscountMode.FLAT_AMOUNT) }
        validateAll(showErrors = _uiState.value.hasAttemptedSave)
    }

    fun updateMinimumPurchaseInput(raw: String) {
        _uiState.update { it.copy(minimumPurchaseInput = sanitizeDecimalInput(raw)) }
        validateAll(showErrors = _uiState.value.hasAttemptedSave)
    }

    fun updateEventTime(value: String) {
        _uiState.update { it.copy(eventTime = value) }
        validateAll(showErrors = _uiState.value.hasAttemptedSave)
    }

    fun updateEventLocation(value: String) {
        _uiState.update { it.copy(eventLocation = value) }
        validateAll(showErrors = _uiState.value.hasAttemptedSave)
    }

    fun updateTermsAndConditions(value: String) {
        _uiState.update { it.copy(termsAndConditions = value) }
        validateAll(showErrors = _uiState.value.hasAttemptedSave)
    }

    fun applyFlashSalePreset(preset: FlashSalePreset, nowMillis: Long = System.currentTimeMillis()) {
        val (start, end) = when (preset) {
            FlashSalePreset.TWO_HOURS -> nowMillis to (nowMillis + 2L * 3_600_000L)
            FlashSalePreset.FOUR_HOURS -> nowMillis to (nowMillis + 4L * 3_600_000L)
            FlashSalePreset.SIX_HOURS -> nowMillis to (nowMillis + 6L * 3_600_000L)
            FlashSalePreset.TODAY_ONLY -> {
                val endOfToday = normalizeToEndOfDay(nowMillis)
                nowMillis to maxOf(endOfToday, nowMillis + 3_600_000L)
            }
            FlashSalePreset.WEEKEND -> {
                val cal = Calendar.getInstance().apply { timeInMillis = nowMillis }
                val dayOfWeek = cal.get(Calendar.DAY_OF_WEEK)
                val daysUntilSat = when (dayOfWeek) {
                    Calendar.SATURDAY, Calendar.SUNDAY -> 0
                    else -> (Calendar.SATURDAY - dayOfWeek + 7) % 7
                }
                val startCal = Calendar.getInstance().apply {
                    timeInMillis = nowMillis
                    if (daysUntilSat > 0) {
                        add(Calendar.DAY_OF_YEAR, daysUntilSat)
                        set(Calendar.HOUR_OF_DAY, 10)
                        set(Calendar.MINUTE, 0)
                        set(Calendar.SECOND, 0)
                        set(Calendar.MILLISECOND, 0)
                    }
                }
                val endCal = Calendar.getInstance().apply {
                    timeInMillis = startCal.timeInMillis
                    val addDays = if (startCal.get(Calendar.DAY_OF_WEEK) == Calendar.SUNDAY) 0 else 1
                    add(Calendar.DAY_OF_YEAR, addDays)
                    set(Calendar.HOUR_OF_DAY, 22)
                    set(Calendar.MINUTE, 0)
                    set(Calendar.SECOND, 0)
                    set(Calendar.MILLISECOND, 0)
                }
                val finalEnd = maxOf(endCal.timeInMillis, startCal.timeInMillis + 2L * 3_600_000L)
                startCal.timeInMillis to finalEnd
            }
        }
        _uiState.update {
            it.copy(
                offerType = OfferType.FLASH_SALE,
                startDate = start,
                endDate = end
            )
        }
        validateAll(showErrors = _uiState.value.hasAttemptedSave)
    }

    fun updateStartDate(selectedDateMillis: Long) {
        _uiState.update { state ->
            val updatedStart = if (state.offerType == OfferType.FLASH_SALE) {
                mergeDateWithExistingTime(selectedDateMillis, state.startDate)
            } else {
                normalizeToStartOfDay(selectedDateMillis)
            }
            val updatedEnd = if (state.endDate <= updatedStart) {
                if (state.offerType == OfferType.FLASH_SALE) {
                    updatedStart + 2L * 3_600_000L
                } else {
                    normalizeToEndOfDay(updatedStart)
                }
            } else {
                state.endDate
            }
            state.copy(startDate = updatedStart, endDate = updatedEnd)
        }
        validateAll(showErrors = _uiState.value.hasAttemptedSave)
    }

    fun updateEndDate(selectedDateMillis: Long) {
        _uiState.update { state ->
            val updatedEnd = if (state.offerType == OfferType.FLASH_SALE) {
                mergeDateWithExistingTime(selectedDateMillis, state.endDate)
            } else {
                normalizeToEndOfDay(selectedDateMillis)
            }
            state.copy(endDate = updatedEnd)
        }
        validateAll(showErrors = _uiState.value.hasAttemptedSave)
    }

    fun updateStartTime(hour: Int, minute: Int) {
        _uiState.update { state ->
            val updatedStart = applyTimeToDate(state.startDate, hour, minute)
            val updatedEnd = if (state.endDate <= updatedStart) {
                updatedStart + 2L * 3_600_000L
            } else {
                state.endDate
            }
            state.copy(startDate = updatedStart, endDate = updatedEnd)
        }
        validateAll(showErrors = _uiState.value.hasAttemptedSave)
    }

    fun updateEndTime(hour: Int, minute: Int) {
        _uiState.update { state ->
            val updatedEnd = applyTimeToDate(state.endDate, hour, minute)
            state.copy(endDate = updatedEnd)
        }
        validateAll(showErrors = _uiState.value.hasAttemptedSave)
    }

    fun onBannerSelected(uri: Uri) {
        _uiState.update { it.copy(selectedBannerUri = uri, errorMessage = null) }
    }

    fun removeBanner() {
        _uiState.update { it.copy(selectedBannerUri = null, bannerUrl = "") }
    }

    private fun buildCandidateOffer(shopId: String, finalBannerUrl: String): Offer {
        val s = _uiState.value
        val discountPct = if (s.discountMode == DiscountMode.PERCENTAGE) {
            s.discountPercentageInput.toDoubleOrNull() ?: 0.0
        } else 0.0
        val discountAmt = if (s.discountMode == DiscountMode.FLAT_AMOUNT) {
            s.discountAmountInput.toDoubleOrNull() ?: 0.0
        } else 0.0
        val minPurchase = s.minimumPurchaseInput.toDoubleOrNull() ?: 0.0

        val startMillis = if (s.offerType == OfferType.FLASH_SALE) {
            s.startDate
        } else {
            normalizeToStartOfDay(s.startDate)
        }
        val endMillis = if (s.offerType == OfferType.FLASH_SALE) {
            s.endDate
        } else {
            normalizeToEndOfDay(s.endDate)
        }

        val keywords = buildSearchKeywords(s.title, s.description, s.offerType.displayName())
        val targetProductIds = if (s.appliesToAllProducts) emptyList() else s.selectedProductIds
        val now = System.currentTimeMillis()

        return if (s.isEditMode && s.originalOffer != null) {
            s.originalOffer.copy(
                title = s.title.trim(),
                description = s.description.trim(),
                offerType = s.offerType,
                discountPercentage = discountPct,
                discountAmount = discountAmt,
                minimumPurchase = minPurchase,
                startDate = startMillis,
                endDate = endMillis,
                eventTime = s.eventTime.trim(),
                eventLocation = s.eventLocation.trim(),
                termsAndConditions = s.termsAndConditions.trim(),
                searchKeywords = keywords,
                imageUrl = s.imageUrl,
                bannerUrl = finalBannerUrl,
                productIds = targetProductIds,
                updatedAt = now
            )
        } else {
            Offer(
                shopId = shopId,
                title = s.title.trim(),
                description = s.description.trim(),
                offerType = s.offerType,
                discountPercentage = discountPct,
                discountAmount = discountAmt,
                minimumPurchase = minPurchase,
                startDate = startMillis,
                endDate = endMillis,
                eventTime = s.eventTime.trim(),
                eventLocation = s.eventLocation.trim(),
                termsAndConditions = s.termsAndConditions.trim(),
                searchKeywords = keywords,
                imageUrl = s.imageUrl,
                bannerUrl = finalBannerUrl,
                productIds = targetProductIds,
                isActive = true,
                createdAt = now,
                updatedAt = now
            )
        }
    }

    private fun validateAll(showErrors: Boolean): Boolean {
        val s = _uiState.value
        val candidate = buildCandidateOffer(
            shopId = s.originalOffer?.shopId.orEmpty(),
            finalBannerUrl = s.bannerUrl
        )
        val shared = OfferValidator.validate(candidate)
        val errors = linkedMapOf<String, String>().apply {
            putAll(shared.fieldErrors)
        }

        if (s.termsAndConditions.length > 1000) {
            errors["terms"] = "Terms and conditions must be 1000 characters or fewer."
        }
        if (s.offerType.requiresEventDetails()) {
            if (s.eventLocation.isBlank()) {
                errors["eventLocation"] = "Event venue is required."
            }
            if (s.eventTime.isBlank()) {
                errors["eventTime"] = "Event time range is required."
            } else if (!isEventTimeRangeValid(s.eventTime, s.startDate, s.endDate)) {
                errors["eventTime"] = "End time must be after start time for a same-day event."
            }
        }
        if (!s.appliesToAllProducts && s.selectedProductIds.isEmpty()) {
            errors["products"] = "Select at least one product or switch to All products."
        }

        val isValid = errors.isEmpty()
        _uiState.update {
            it.copy(
                isFormValid = isValid,
                titleError = if (showErrors) errors["title"] else null,
                descriptionError = if (showErrors) errors["description"] else null,
                discountError = if (showErrors) {
                    errors["discount"] ?: errors["discountPercentage"] ?: errors["discountAmount"]
                } else null,
                minimumPurchaseError = if (showErrors) errors["minimumPurchase"] else null,
                datesError = if (showErrors) errors["dates"] else null,
                eventTimeError = if (showErrors) errors["eventTime"] else null,
                eventLocationError = if (showErrors) errors["eventLocation"] else null,
                selectedProductsError = if (showErrors) errors["products"] else null,
                termsError = if (showErrors) errors["terms"] else null
            )
        }
        return isValid
    }

    fun saveOffer() {
        _uiState.update { it.copy(hasAttemptedSave = true, errorMessage = null) }
        if (!validateAll(showErrors = true)) {
            _uiState.update {
                it.copy(errorMessage = "Please fix the highlighted fields before publishing.")
            }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, isUploadingBanner = false, bannerUploadProgress = 0f, errorMessage = null) }
            try {
                val user = authRepository.currentUser.first()
                if (user == null) {
                    _uiState.update {
                        it.copy(isLoading = false, errorMessage = "Your session has expired. Please sign in again.")
                    }
                    return@launch
                }

                shopRepository.getShopByOwner(user.id)
                    .onSuccess { shop ->
                        if (shop == null) {
                            _uiState.update {
                                it.copy(isLoading = false, errorMessage = "Please create a shop profile first.")
                            }
                            return@onSuccess
                        }

                        var finalBannerUrl = _uiState.value.bannerUrl
                        val pendingUri = _uiState.value.selectedBannerUri
                        if (pendingUri != null) {
                            _uiState.update { it.copy(isUploadingBanner = true, bannerUploadProgress = 0.05f) }
                            val uploadKey = _uiState.value.originalOffer?.id?.ifBlank { shop.id } ?: shop.id
                            val uploadResult = imageRepository.uploadOfferImage(uploadKey, pendingUri) { progress ->
                                _uiState.update { it.copy(bannerUploadProgress = progress) }
                            }
                            if (uploadResult.isFailure) {
                                _uiState.update {
                                    it.copy(
                                        isLoading = false,
                                        isUploadingBanner = false,
                                        bannerUploadProgress = 0f,
                                        errorMessage = uploadResult.exceptionOrNull()
                                            ?.userFacingMessage("Banner upload failed. Please try again.")
                                            ?: "Banner upload failed. Please try again."
                                    )
                                }
                                return@onSuccess
                            }
                            finalBannerUrl = uploadResult.getOrThrow()
                            _uiState.update { it.copy(isUploadingBanner = false, bannerUploadProgress = 1f) }
                        }

                        val offer = buildCandidateOffer(shopId = shop.id, finalBannerUrl = finalBannerUrl)
                        val result = if (_uiState.value.isEditMode) {
                            offerRepository.updateOffer(offer)
                        } else {
                            offerRepository.createOffer(offer)
                        }

                        result.onSuccess {
                            _uiState.update { it.copy(isLoading = false, isSuccess = true) }
                        }.onFailure { exception ->
                            _uiState.update {
                                it.copy(
                                    isLoading = false,
                                    errorMessage = exception.userFacingMessage("Could not save this promotion.")
                                )
                            }
                        }
                    }
                    .onFailure { exception ->
                        _uiState.update {
                            it.copy(
                                isLoading = false,
                                errorMessage = exception.userFacingMessage("Could not verify your shop details.")
                            )
                        }
                    }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        isUploadingBanner = false,
                        errorMessage = e.userFacingMessage("Could not save this promotion.")
                    )
                }
            }
        }
    }

    private fun normalizeToStartOfDay(timestampMillis: Long): Long =
        Calendar.getInstance().apply {
            timeInMillis = timestampMillis
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis

    private fun normalizeToEndOfDay(timestampMillis: Long): Long =
        Calendar.getInstance().apply {
            timeInMillis = timestampMillis
            set(Calendar.HOUR_OF_DAY, 23)
            set(Calendar.MINUTE, 59)
            set(Calendar.SECOND, 59)
            set(Calendar.MILLISECOND, 999)
        }.timeInMillis

    private fun mergeDateWithExistingTime(newDateMillis: Long, existingMillis: Long): Long {
        val existingCal = Calendar.getInstance().apply { timeInMillis = existingMillis }
        return Calendar.getInstance().apply {
            timeInMillis = newDateMillis
            set(Calendar.HOUR_OF_DAY, existingCal.get(Calendar.HOUR_OF_DAY))
            set(Calendar.MINUTE, existingCal.get(Calendar.MINUTE))
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    private fun applyTimeToDate(dateMillis: Long, hour: Int, minute: Int): Long =
        Calendar.getInstance().apply {
            timeInMillis = dateMillis
            set(Calendar.HOUR_OF_DAY, hour.coerceIn(0, 23))
            set(Calendar.MINUTE, minute.coerceIn(0, 59))
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis

    private fun sanitizeDecimalInput(raw: String): String {
        val filtered = buildString {
            var dotSeen = false
            for (ch in raw) {
                when {
                    ch.isDigit() -> append(ch)
                    ch == '.' && !dotSeen -> {
                        dotSeen = true
                        append(ch)
                    }
                }
            }
        }
        return filtered.take(9)
    }

    private fun formatNumericInput(value: Double): String {
        if (value <= 0.0) return ""
        val rounded = value.roundToInt()
        return if (abs(value - rounded) < 0.005) rounded.toString() else String.format(Locale.US, "%.2f", value)
    }

    private fun isEventTimeRangeValid(value: String, startDate: Long, endDate: Long): Boolean {
        val matches = Regex("(\\d{1,2}):(\\d{2})\\s*([AaPp][Mm])").findAll(value).toList()
        if (matches.size < 2) return false
        if (!isSameCalendarDay(startDate, endDate)) return true

        fun minutesFromMidnight(match: MatchResult): Int {
            val hour12 = match.groupValues[1].toIntOrNull()?.coerceIn(1, 12) ?: return -1
            val minute = match.groupValues[2].toIntOrNull()?.coerceIn(0, 59) ?: return -1
            val isPm = match.groupValues[3].equals("pm", ignoreCase = true)
            val hour24 = when {
                isPm && hour12 < 12 -> hour12 + 12
                !isPm && hour12 == 12 -> 0
                else -> hour12
            }
            return hour24 * 60 + minute
        }

        val startMinutes = minutesFromMidnight(matches[0])
        val endMinutes = minutesFromMidnight(matches[1])
        return startMinutes >= 0 && endMinutes > startMinutes
    }

    private fun isSameCalendarDay(first: Long, second: Long): Boolean {
        val firstDay = Calendar.getInstance().apply { timeInMillis = first }
        val secondDay = Calendar.getInstance().apply { timeInMillis = second }
        return firstDay.get(Calendar.ERA) == secondDay.get(Calendar.ERA) &&
            firstDay.get(Calendar.YEAR) == secondDay.get(Calendar.YEAR) &&
            firstDay.get(Calendar.DAY_OF_YEAR) == secondDay.get(Calendar.DAY_OF_YEAR)
    }

    private fun buildSearchKeywords(vararg values: String): List<String> = values
        .flatMap { value -> value.lowercase(Locale.ROOT).split(Regex("[^a-z0-9]+")) }
        .filter { it.length >= 2 }
        .distinct()
        .take(50)

    private companion object {
        const val DEFAULT_EVENT_TIME_RANGE = "09:00 AM - 05:00 PM"
    }
}

data class AddEditOfferUiState(
    val title: String = "",
    val description: String = "",
    val offerType: OfferType = OfferType.DISCOUNT,
    val discountMode: DiscountMode = DiscountMode.PERCENTAGE,
    val discountPercentageInput: String = "",
    val discountAmountInput: String = "",
    val minimumPurchaseInput: String = "",
    val eventTime: String = "",
    val eventLocation: String = "",
    val termsAndConditions: String = "",
    val startDate: Long = System.currentTimeMillis(),
    val endDate: Long = System.currentTimeMillis() + (7L * 24L * 60L * 60L * 1000L),
    val imageUrl: String = "",
    val bannerUrl: String = "",
    val selectedBannerUri: Uri? = null,
    val availableProducts: List<Product> = emptyList(),
    val selectedProductIds: List<String> = emptyList(),
    val appliesToAllProducts: Boolean = true,
    val isProductsLoading: Boolean = false,
    val productsError: String? = null,
    val titleError: String? = null,
    val descriptionError: String? = null,
    val discountError: String? = null,
    val minimumPurchaseError: String? = null,
    val datesError: String? = null,
    val eventTimeError: String? = null,
    val eventLocationError: String? = null,
    val selectedProductsError: String? = null,
    val termsError: String? = null,
    val hasAttemptedSave: Boolean = false,
    val isLoading: Boolean = false,
    val isUploadingBanner: Boolean = false,
    val bannerUploadProgress: Float = 0f,
    val isFormValid: Boolean = false,
    val isEditMode: Boolean = false,
    val isSuccess: Boolean = false,
    val errorMessage: String? = null,
    val originalOffer: Offer? = null
)
