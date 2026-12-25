package com.dealblink.shared.core.data.model

import android.os.Parcelable
import com.dealblink.shared.core.format.CurrencyFormatter
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.PropertyName
import kotlinx.parcelize.Parcelize
import kotlinx.parcelize.RawValue
import java.util.Calendar
import java.util.Locale

@IgnoreExtraProperties
@Parcelize
data class Offer(
    val id: String = "",
    val shopId: String = "",
    val title: String = "",
    val description: String = "",
    val offerType: OfferType = OfferType.DISCOUNT,
    val discountPercentage: Double = 0.0,
    val discountAmount: Double = 0.0,
    val minimumPurchase: Double = 0.0,
    val productIds: @RawValue List<String> = emptyList(),
    val imageUrls: @RawValue List<String> = emptyList(),
    val imageUrl: String = "",
    val bannerUrl: String = "",

    @get:PropertyName("active")
    @set:PropertyName("active")
    var isActive: Boolean = true,

    val startDate: Long = System.currentTimeMillis(),
    val endDate: Long = System.currentTimeMillis(),
    val eventTime: String = "",
    val eventLocation: String = "",
    val termsAndConditions: String = "",
    val searchKeywords: @RawValue List<String> = emptyList(),
    val featured: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
) : Parcelable

@Parcelize
enum class OfferStatus : Parcelable {
    LIVE,
    UPCOMING,
    PAUSED,
    EXPIRED;

    fun displayName(): String = when (this) {
        LIVE -> "Live"
        UPCOMING -> "Scheduled"
        PAUSED -> "Paused"
        EXPIRED -> "Expired"
    }
}

@Parcelize
enum class OfferType : Parcelable {
    DISCOUNT,
    BULK_SALE,
    SPECIAL_EVENT,
    CLEARANCE,
    SEASONAL,
    SALE,
    FLASH_SALE,
    PRODUCT_DEAL,
    RESTAURANT_SPECIAL;

    fun displayName(): String = when (this) {
        DISCOUNT -> "Offer"
        BULK_SALE -> "Bulk Sale"
        SPECIAL_EVENT -> "In-Store Event"
        CLEARANCE -> "Clearance Sale"
        SEASONAL -> "Seasonal Sale"
        SALE -> "Sale"
        FLASH_SALE -> "Flash Sale"
        PRODUCT_DEAL -> "Product Deal"
        RESTAURANT_SPECIAL -> "Restaurant Special"
    }

    fun requiresEventDetails(): Boolean = this == SPECIAL_EVENT

    fun requiresDiscount(): Boolean = when (this) {
        SPECIAL_EVENT, RESTAURANT_SPECIAL -> false
        else -> true
    }

    /** Events and specials still allow optional discounts (e.g. discounted events). */
    fun supportsDiscount(): Boolean = true
}

fun Offer.isLive(now: Long = System.currentTimeMillis()): Boolean =
    isActive && startDate <= now && inclusiveEndDate() >= now

fun Offer.isUpcoming(now: Long = System.currentTimeMillis()): Boolean =
    isActive && startDate > now

fun Offer.isExpired(now: Long = System.currentTimeMillis()): Boolean =
    inclusiveEndDate() < now

fun Offer.status(now: Long = System.currentTimeMillis()): OfferStatus = when {
    isExpired(now) -> OfferStatus.EXPIRED
    !isActive -> OfferStatus.PAUSED
    startDate > now -> OfferStatus.UPCOMING
    else -> OfferStatus.LIVE
}

fun Offer.isFlashSale(): Boolean = offerType == OfferType.FLASH_SALE

fun Offer.hasDiscount(): Boolean = discountPercentage > 0.0 || discountAmount > 0.0

fun Offer.remainingMillis(now: Long = System.currentTimeMillis()): Long =
    (inclusiveEndDate() - now).coerceAtLeast(0L)

fun Offer.isEndingSoon(
    now: Long = System.currentTimeMillis(),
    thresholdHours: Long = 6L
): Boolean {
    if (!isLive(now)) return false
    val remaining = remainingMillis(now)
    return remaining in 1L..(thresholdHours * 3_600_000L)
}

fun Offer.formattedCountdown(now: Long = System.currentTimeMillis()): String {
    if (isUpcoming(now)) {
        val untilStart = (startDate - now).coerceAtLeast(0L)
        val hours = untilStart / 3_600_000L
        val days = hours / 24L
        return when {
            days >= 1L -> "Starts in ${days}d ${hours % 24L}h"
            hours >= 1L -> "Starts in ${hours}h ${(untilStart % 3_600_000L) / 60_000L}m"
            else -> "Starts in ${(untilStart / 60_000L).coerceAtLeast(1L)}m"
        }
    }
    val remaining = remainingMillis(now)
    if (remaining <= 0L) return "Ended"
    val totalSeconds = remaining / 1000L
    val days = totalSeconds / 86_400L
    val hours = (totalSeconds % 86_400L) / 3600L
    val minutes = (totalSeconds % 3600L) / 60L
    val seconds = totalSeconds % 60L
    return when {
        days >= 1L -> "${days}d ${hours}h left"
        hours >= 1L -> String.format(Locale.US, "%02dh %02dm %02ds", hours, minutes, seconds)
        minutes >= 1L -> String.format(Locale.US, "%02dm %02ds left", minutes, seconds)
        else -> "${seconds}s left"
    }
}

fun Offer.discountBadgeText(): String {
    val discount = CurrencyFormatter.formatDiscount(discountPercentage, discountAmount)
    if (discount.isNotBlank()) return discount
    return when (offerType) {
        OfferType.FLASH_SALE -> "FLASH SALE"
        OfferType.SPECIAL_EVENT -> "IN-STORE EVENT"
        OfferType.RESTAURANT_SPECIAL -> "SPECIAL"
        OfferType.CLEARANCE -> "CLEARANCE"
        else -> offerType.displayName().uppercase(Locale.ROOT)
    }
}

/** Alias for [discountBadgeText] for customer-app ergonomics. */
fun Offer.formattedDiscountTag(): String = discountBadgeText()

fun Offer.allImageUrls(): List<String> =
    (listOf(bannerUrl, imageUrl) + imageUrls)
        .map { it.trim() }
        .filter { it.isNotBlank() }
        .distinct()

fun Offer.primaryImageUrl(): String = allImageUrls().firstOrNull().orEmpty()

/**
 * Older business-app releases stored date-only end dates at 00:00:00.000.
 * Treat those legacy non-flash entries as inclusive through 23:59:59.999 of that day.
 * Flash sales always preserve their exact configured end timestamp.
 */
fun Offer.inclusiveEndDate(): Long {
    if (offerType == OfferType.FLASH_SALE) return endDate
    val calendar = Calendar.getInstance().apply { timeInMillis = endDate }
    val isStartOfDay = calendar.get(Calendar.HOUR_OF_DAY) == 0 &&
        calendar.get(Calendar.MINUTE) == 0 &&
        calendar.get(Calendar.SECOND) == 0 &&
        calendar.get(Calendar.MILLISECOND) == 0

    return if (isStartOfDay) endDate + 86_400_000L - 1L else endDate
}

fun Offer.audienceLabel(): String =
    if (productIds.isEmpty()) "Entire shop" else "${productIds.size} selected product${if (productIds.size == 1) "" else "s"}"
