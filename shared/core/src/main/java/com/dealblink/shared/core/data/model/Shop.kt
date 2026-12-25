package com.dealblink.shared.core.data.model

import android.os.Parcelable
import com.dealblink.shared.core.config.AppConfig
import com.dealblink.shared.core.location.GeoUtils
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.PropertyName
import kotlinx.parcelize.Parcelize
import kotlinx.parcelize.RawValue
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone

@IgnoreExtraProperties
@Parcelize
data class Shop(
    val id: String = "",
    val ownerId: String = "",
    val name: String = "",
    val description: String = "",
    val category: ShopCategory = ShopCategories.FOOD_BEVERAGES,
    val subcategory: String = "",
    val address: Address = Address(),
    val contactInfo: ContactInfo = ContactInfo(),
    val logoUrl: String = "",
    val bannerUrl: String = "",
    val businessHours: @RawValue Map<String, BusinessDayHours> = emptyMap(),
    val timeZoneId: String = AppConfig.DEFAULT_TIMEZONE_ID,
    val temporarilyClosed: Boolean = false,
    val verificationStatus: VerificationStatus = VerificationStatus.PENDING,
    val searchKeywords: @RawValue List<String> = emptyList(),

    @get:PropertyName("active")
    @set:PropertyName("active")
    var isActive: Boolean = true,

    val rating: Double = 0.0,
    val reviewCount: Int = 0,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),

    // Hyperlocal venue & contact extensions (all optional with defaults for Firestore compatibility)
    val mallName: String = "",
    val floorOrUnit: String = "",
    val shopType: ShopType = ShopType.STORE,
    val whatsappNumber: String = "",

    // Merchant verification workflow fields (all optional with defaults for Firestore compatibility)
    val businessRegistrationNumber: String = "",
    val verificationSubmittedAt: Long = 0L,
    val verificationNote: String = ""
) : Parcelable

data class VerificationCheckItem(
    val label: String,
    val isComplete: Boolean
)

@Parcelize
enum class ShopType : Parcelable {
    STORE,
    MALL,
    RESTAURANT,
    SERVICE,
    SUPERMARKET;

    fun displayName(): String = when (this) {
        STORE -> "Local Store"
        MALL -> "Mall / Plaza"
        RESTAURANT -> "Restaurant / Cafe"
        SERVICE -> "Service Provider"
        SUPERMARKET -> "Supermarket"
    }
}

@IgnoreExtraProperties
@Parcelize
data class BusinessDayHours(
    val closed: Boolean = false,
    val opensAt: String = "09:00",
    val closesAt: String = "21:00"
) : Parcelable

@Parcelize
enum class VerificationStatus : Parcelable {
    PENDING,
    VERIFIED,
    REJECTED,
    SUSPENDED
}

@IgnoreExtraProperties
@Parcelize
data class Address(
    val street: String = "",
    val city: String = "",
    val state: String = "",
    val zipCode: String = "",
    val country: String = "",
    val latitude: Double = 0.0,
    val longitude: Double = 0.0,
    val formattedAddress: String = ""
) : Parcelable

@IgnoreExtraProperties
@Parcelize
data class ContactInfo(
    val phone: String = "",
    val email: String = "",
    val website: String = "",
    val socialMedia: @RawValue Map<String, String> = emptyMap()
) : Parcelable

@IgnoreExtraProperties
@Parcelize
data class ShopCategory(
    val id: String = "",
    val name: String = "",
    val subcategories: List<String> = emptyList()
) : Parcelable

data class ShopOpenStatus(
    val isOpen: Boolean,
    val label: String,
    val detail: String = "",
    val isTemporarilyClosed: Boolean = false
)

object ShopCategories {
    val FOOD_BEVERAGES = ShopCategory(
        id = "food_beverages",
        name = "Food & Beverages",
        subcategories = listOf("Restaurants", "Cafes", "Bakeries", "Juice Bars", "Fast Food", "Sweets & Snacks")
    )

    val GROCERY_SUPERMARKET = ShopCategory(
        id = "grocery_supermarket",
        name = "Grocery & Supermarket",
        subcategories = listOf("Supermarkets", "Fresh Produce", "Organic", "Dairy & Bakery", "Daily Essentials")
    )

    val MALLS_PLAZAS = ShopCategory(
        id = "malls_plazas",
        name = "Malls & Plazas",
        subcategories = listOf("Shopping Malls", "Department Stores", "Factory Outlets", "Hypermarkets")
    )

    val FASHION_APPAREL = ShopCategory(
        id = "fashion_apparel",
        name = "Fashion & Apparel",
        subcategories = listOf("Men's", "Women's", "Kids", "Footwear", "Accessories", "Jewellery")
    )

    val ELECTRONICS_GADGETS = ShopCategory(
        id = "electronics_gadgets",
        name = "Electronics & Gadgets",
        subcategories = listOf("Mobiles", "Computers", "Audio", "Home Appliances", "Repair & Accessories")
    )

    val HOME_LIFESTYLE = ShopCategory(
        id = "home_lifestyle",
        name = "Home & Lifestyle",
        subcategories = listOf("Furniture", "Home Decor", "Kitchenware", "Garden", "Hardware")
    )

    val HEALTH_BEAUTY = ShopCategory(
        id = "health_beauty",
        name = "Health & Beauty",
        subcategories = listOf("Pharmacy", "Salon & Spa", "Skincare", "Makeup", "Fragrance", "Wellness")
    )

    val SPORTS_FITNESS = ShopCategory(
        id = "sports_fitness",
        name = "Sports & Fitness",
        subcategories = listOf("Sports Equipment", "Gym & Fitness", "Outdoor Gear", "Athletic Wear")
    )

    val BOOKS_EDUCATION = ShopCategory(
        id = "books_education",
        name = "Books & Education",
        subcategories = listOf("Books", "Educational Materials", "Stationery", "Art Supplies")
    )

    val AUTOMOTIVE = ShopCategory(
        id = "automotive",
        name = "Automotive",
        subcategories = listOf("Car Parts", "Accessories", "Services", "Motorcycles", "Car Wash")
    )

    val PET_SUPPLIES = ShopCategory(
        id = "pet_supplies",
        name = "Pet Supplies",
        subcategories = listOf("Pet Food", "Toys", "Accessories", "Veterinary & Grooming")
    )

    val SERVICES = ShopCategory(
        id = "services",
        name = "Services",
        subcategories = listOf("Salon & Spa", "Laundry & Dry Cleaning", "Repair Services", "Professional Services", "Maintenance", "Consulting", "Other")
    )

    val ALL_CATEGORIES = listOf(
        FOOD_BEVERAGES,
        GROCERY_SUPERMARKET,
        MALLS_PLAZAS,
        FASHION_APPAREL,
        ELECTRONICS_GADGETS,
        HOME_LIFESTYLE,
        HEALTH_BEAUTY,
        SPORTS_FITNESS,
        BOOKS_EDUCATION,
        AUTOMOTIVE,
        PET_SUPPLIES,
        SERVICES
    )

    fun getCategoryById(id: String): ShopCategory? {
        return ALL_CATEGORIES.find { it.id == id }
    }

    fun getCategoryByName(name: String): ShopCategory? {
        return ALL_CATEGORIES.find { it.name.equals(name, ignoreCase = true) }
    }
}

private val ORDERED_DAYS = listOf(
    "Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday", "Sunday"
)

private fun parseTimeToMinutes(time24: String): Int? {
    val parts = time24.trim().split(":")
    if (parts.size != 2) return null
    val hour = parts[0].toIntOrNull() ?: return null
    val minute = parts[1].toIntOrNull() ?: return null
    if (hour !in 0..23 || minute !in 0..59) return null
    return hour * 60 + minute
}

private fun formatMinutesTo12Hour(totalMinutes: Int): String {
    val hour24 = (totalMinutes / 60) % 24
    val minute = totalMinutes % 60
    val period = if (hour24 < 12) "AM" else "PM"
    val hour12 = when {
        hour24 == 0 -> 12
        hour24 > 12 -> hour24 - 12
        else -> hour24
    }
    return if (minute == 0) "$hour12:00 $period" else String.format(Locale.US, "%d:%02d %s", hour12, minute, period)
}

private fun Map<String, BusinessDayHours>.hoursForDayName(dayName: String): BusinessDayHours? {
    val lower = dayName.lowercase(Locale.ROOT)
    val short = lower.take(3)
    return entries.firstOrNull { (k, _) ->
        val normalized = k.trim().lowercase(Locale.ROOT)
        normalized == lower || normalized == short
    }?.value
}

private fun calendarDayToName(calendarDayOfWeek: Int): String = when (calendarDayOfWeek) {
    Calendar.MONDAY -> "Monday"
    Calendar.TUESDAY -> "Tuesday"
    Calendar.WEDNESDAY -> "Wednesday"
    Calendar.THURSDAY -> "Thursday"
    Calendar.FRIDAY -> "Friday"
    Calendar.SATURDAY -> "Saturday"
    Calendar.SUNDAY -> "Sunday"
    else -> "Monday"
}

fun Shop.isPubliclyVisible(): Boolean =
    isActive && verificationStatus == VerificationStatus.VERIFIED

fun Shop.hasValidCoordinates(): Boolean =
    GeoUtils.isValidCoordinate(address.latitude, address.longitude)

fun Shop.primaryImageUrl(): String =
    bannerUrl.ifBlank { logoUrl }

fun Shop.verificationChecklist(): List<VerificationCheckItem> = listOf(
    VerificationCheckItem(
        label = "Shop name & category",
        isComplete = name.trim().length >= 2 && category.id.isNotBlank()
    ),
    VerificationCheckItem(
        label = "Storefront banner photo",
        isComplete = bannerUrl.isNotBlank()
    ),
    VerificationCheckItem(
        label = "Exact map location pin",
        isComplete = hasValidCoordinates()
    ),
    VerificationCheckItem(
        label = "Contact phone number",
        isComplete = contactInfo.phone.trim().length >= 7
    ),
    VerificationCheckItem(
        label = "Business opening hours",
        isComplete = businessHours.isNotEmpty()
    )
)

fun Shop.isReadyForVerification(): Boolean =
    verificationChecklist().all { it.isComplete }

fun Shop.hasSubmittedVerification(): Boolean =
    verificationSubmittedAt > 0L

fun Shop.openStatus(nowMillis: Long = System.currentTimeMillis()): ShopOpenStatus {
    if (temporarilyClosed) {
        return ShopOpenStatus(
            isOpen = false,
            label = "Temporarily Closed",
            detail = "Check back soon",
            isTemporarilyClosed = true
        )
    }
    if (businessHours.isEmpty()) {
        return ShopOpenStatus(
            isOpen = true,
            label = "Open",
            detail = "Hours not listed"
        )
    }

    val tz = runCatching { TimeZone.getTimeZone(timeZoneId.ifBlank { AppConfig.DEFAULT_TIMEZONE_ID }) }
        .getOrDefault(TimeZone.getDefault())
    val cal = Calendar.getInstance(tz).apply { timeInMillis = nowMillis }
    val currentMinutes = cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)
    val todayName = calendarDayToName(cal.get(Calendar.DAY_OF_WEEK))
    val yesterdayCal = (cal.clone() as Calendar).apply { add(Calendar.DAY_OF_WEEK, -1) }
    val yesterdayName = calendarDayToName(yesterdayCal.get(Calendar.DAY_OF_WEEK))

    // 1. Check overnight carry-over from yesterday (e.g., 18:00 -> 02:00)
    val yesterdayHours = businessHours.hoursForDayName(yesterdayName)
    if (yesterdayHours != null && !yesterdayHours.closed) {
        val openMin = parseTimeToMinutes(yesterdayHours.opensAt)
        val closeMin = parseTimeToMinutes(yesterdayHours.closesAt)
        if (openMin != null && closeMin != null && closeMin < openMin && currentMinutes < closeMin) {
            return ShopOpenStatus(
                isOpen = true,
                label = "Open Now",
                detail = "Closes at ${formatMinutesTo12Hour(closeMin)}"
            )
        }
    }

    // 2. Check today's hours
    val todayHours = businessHours.hoursForDayName(todayName)
        ?: return ShopOpenStatus(isOpen = false, label = "Closed", detail = "Closed today")
    if (todayHours.closed) {
        return ShopOpenStatus(isOpen = false, label = "Closed Today", detail = "")
    }
    val openMin = parseTimeToMinutes(todayHours.opensAt)
        ?: return ShopOpenStatus(isOpen = true, label = "Open", detail = "")
    val closeMin = parseTimeToMinutes(todayHours.closesAt)
        ?: return ShopOpenStatus(isOpen = true, label = "Open", detail = "")

    val isOvernight = closeMin < openMin
    val is24Hours = openMin == closeMin
    val isCurrentlyOpen = when {
        is24Hours -> true
        isOvernight -> currentMinutes >= openMin
        else -> currentMinutes in openMin until closeMin
    }

    return if (isCurrentlyOpen) {
        val detail = if (is24Hours) "Open 24 hours" else "Closes at ${formatMinutesTo12Hour(closeMin)}"
        ShopOpenStatus(isOpen = true, label = "Open Now", detail = detail)
    } else {
        val detail = if (currentMinutes < openMin) {
            "Opens at ${formatMinutesTo12Hour(openMin)}"
        } else {
            "Closed for today"
        }
        ShopOpenStatus(isOpen = false, label = "Closed", detail = detail)
    }
}

fun Shop.isOpenNow(nowMillis: Long = System.currentTimeMillis()): Boolean =
    openStatus(nowMillis).isOpen

fun Shop.openStatusLabel(nowMillis: Long = System.currentTimeMillis()): String {
    val status = openStatus(nowMillis)
    return if (status.detail.isNotBlank() && !status.isTemporarilyClosed) {
        "${status.label} · ${status.detail}"
    } else {
        status.label
    }
}

fun Shop.formattedWeeklyHours(): List<Pair<String, String>> {
    return ORDERED_DAYS.map { day ->
        val hours = businessHours.hoursForDayName(day)
        val formatted = when {
            hours == null -> "Not set"
            hours.closed -> "Closed"
            else -> {
                val openMin = parseTimeToMinutes(hours.opensAt)
                val closeMin = parseTimeToMinutes(hours.closesAt)
                if (openMin != null && closeMin != null) {
                    if (openMin == closeMin) "Open 24 hours"
                    else "${formatMinutesTo12Hour(openMin)} – ${formatMinutesTo12Hour(closeMin)}"
                } else {
                    "${hours.opensAt} – ${hours.closesAt}"
                }
            }
        }
        day to formatted
    }
}
