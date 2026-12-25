package com.dealblink.shared.core.validation

import com.dealblink.shared.core.data.model.Offer
import com.dealblink.shared.core.data.model.Product
import com.dealblink.shared.core.data.model.Shop
import com.dealblink.shared.core.location.GeoUtils

data class ValidationResult(
    val isValid: Boolean,
    val fieldErrors: Map<String, String> = emptyMap()
) {
    val firstError: String? get() = fieldErrors.values.firstOrNull()

    companion object {
        fun valid(): ValidationResult = ValidationResult(true)
        fun invalid(errors: Map<String, String>): ValidationResult =
            ValidationResult(errors.isEmpty(), errors)
    }
}

object ShopValidator {
    private val phoneRegex = Regex("^[+]?[0-9\\s\\-()]{7,18}$")
    private val emailRegex = Regex("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")

    fun validate(shop: Shop): ValidationResult {
        val errors = linkedMapOf<String, String>()
        val trimmedName = shop.name.trim()
        if (trimmedName.length < 2) {
            errors["name"] = "Shop name must be at least 2 characters."
        } else if (trimmedName.length > 120) {
            errors["name"] = "Shop name must be 120 characters or fewer."
        }
        if (shop.description.trim().length > 2000) {
            errors["description"] = "Description must be 2000 characters or fewer."
        }
        if (!GeoUtils.isValidCoordinate(shop.address.latitude, shop.address.longitude)) {
            errors["location"] = "Please pick your shop location on the map."
        }
        if (shop.address.street.isBlank() && shop.address.formattedAddress.isBlank()) {
            errors["address"] = "Please enter the shop address."
        }
        if (shop.contactInfo.phone.isNotBlank() && !phoneRegex.matches(shop.contactInfo.phone.trim())) {
            errors["phone"] = "Please enter a valid phone number."
        }
        if (shop.contactInfo.email.isNotBlank() && !emailRegex.matches(shop.contactInfo.email.trim())) {
            errors["email"] = "Please enter a valid email address."
        }
        return ValidationResult.invalid(errors)
    }
}

object OfferValidator {
    fun validate(offer: Offer): ValidationResult {
        val errors = linkedMapOf<String, String>()
        val trimmedTitle = offer.title.trim()
        if (trimmedTitle.length < 3) {
            errors["title"] = "Title must be at least 3 characters."
        } else if (trimmedTitle.length > 100) {
            errors["title"] = "Title must be 100 characters or fewer."
        }
        if (offer.description.trim().length > 500) {
            errors["description"] = "Description must be 500 characters or fewer."
        }
        if (offer.discountPercentage < 0.0 || offer.discountPercentage > 100.0) {
            errors["discountPercentage"] = "Discount percentage must be between 0 and 100."
        }
        if (offer.discountAmount < 0.0) {
            errors["discountAmount"] = "Discount amount cannot be negative."
        }
        if (offer.offerType.requiresDiscount() && offer.discountPercentage <= 0.0 && offer.discountAmount <= 0.0) {
            errors["discount"] = "Please enter a percentage or flat discount."
        }
        if (offer.discountPercentage > 0.0 && offer.discountAmount > 0.0) {
            errors["discount"] = "Choose either percentage off or flat amount off, not both."
        }
        if (offer.minimumPurchase < 0.0) {
            errors["minimumPurchase"] = "Minimum purchase cannot be negative."
        }
        if (offer.startDate >= offer.endDate) {
            errors["dates"] = "End date and time must be after the start date and time."
        }
        if (offer.productIds.size > 100) {
            errors["productIds"] = "Select at most 100 products per promotion."
        }
        if (offer.imageUrls.size > 5) {
            errors["imageUrls"] = "You can upload up to 5 images per promotion."
        }
        return ValidationResult.invalid(errors)
    }
}

object ProductValidator {
    fun validate(product: Product): ValidationResult {
        val errors = linkedMapOf<String, String>()
        val trimmedName = product.name.trim()
        if (trimmedName.length < 2) {
            errors["name"] = "Product name must be at least 2 characters."
        } else if (trimmedName.length > 160) {
            errors["name"] = "Product name must be 160 characters or fewer."
        }
        if (product.description.trim().length > 2000) {
            errors["description"] = "Description must be 2000 characters or fewer."
        }
        if (product.price < 0.0) {
            errors["price"] = "Selling price cannot be negative."
        }
        if (product.originalPrice < product.price) {
            errors["originalPrice"] = "MRP must be greater than or equal to selling price."
        }
        if (product.stockQuantity < 0) {
            errors["stockQuantity"] = "Stock quantity cannot be negative."
        }
        if (product.imageUrls.size > 5) {
            errors["imageUrls"] = "You can upload up to 5 product images."
        }
        return ValidationResult.invalid(errors)
    }
}
