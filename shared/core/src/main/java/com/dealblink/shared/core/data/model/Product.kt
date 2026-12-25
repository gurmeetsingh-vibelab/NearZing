package com.dealblink.shared.core.data.model

import android.os.Parcelable
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.PropertyName
import kotlinx.parcelize.Parcelize
import kotlinx.parcelize.RawValue
import kotlin.math.roundToInt

@IgnoreExtraProperties
@Parcelize
data class Product(
    val id: String = "",
    val shopId: String = "",
    val name: String = "",
    val description: String = "",
    val price: Double = 0.0,
    val originalPrice: Double = 0.0,
    val category: String = "",
    val imageUrls: @RawValue List<String> = emptyList(),

    @get:PropertyName("available")
    @set:PropertyName("available")
    var isAvailable: Boolean = true,

    val stockQuantity: Int = 0,
    val tags: @RawValue List<String> = emptyList(),
    val searchKeywords: @RawValue List<String> = emptyList(),

    // Rating Info
    val rating: Double = 0.0,
    val reviewCount: Int = 0,

    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
) : Parcelable

fun Product.hasDiscount(): Boolean = originalPrice > price && originalPrice > 0.0

fun Product.savingsAmount(): Double =
    if (hasDiscount()) (originalPrice - price).coerceAtLeast(0.0) else 0.0

fun Product.discountPercentage(): Int =
    if (hasDiscount()) {
        (((originalPrice - price) / originalPrice) * 100.0).roundToInt().coerceIn(1, 99)
    } else {
        0
    }

fun Product.isInStock(): Boolean = isAvailable && stockQuantity > 0

fun Product.primaryImageUrl(): String = imageUrls.firstOrNull { it.isNotBlank() }.orEmpty()
