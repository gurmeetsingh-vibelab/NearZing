package com.dealblink.shared.core.data.model

import android.os.Parcelable
import com.dealblink.shared.core.location.GeoUtils
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.PropertyName
import kotlinx.parcelize.Parcelize

@IgnoreExtraProperties
@Parcelize
data class SavedAddress(
    val id: String = "",
    val userId: String = "",
    val addressType: AddressType = AddressType.HOME,
    val customLabel: String = "", // For "Other" type
    val flatNumber: String = "",
    val buildingName: String = "",
    val landmark: String = "",
    val street: String = "",
    val city: String = "",
    val state: String = "",
    val zipCode: String = "",
    val country: String = "",
    val latitude: Double = 0.0,
    val longitude: Double = 0.0,
    val formattedAddress: String = "",

    @get:PropertyName("isDefault")
    @set:PropertyName("isDefault")
    var isDefaultAddress: Boolean = false,

    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
) : Parcelable

enum class AddressType {
    HOME,
    WORK,
    FRIENDS_FAMILY,
    OTHER
}

fun AddressType.displayName(): String = when (this) {
    AddressType.HOME -> "Home"
    AddressType.WORK -> "Work"
    AddressType.FRIENDS_FAMILY -> "Friends & Family"
    AddressType.OTHER -> "Other"
}

fun SavedAddress.hasValidCoordinates(): Boolean =
    GeoUtils.isValidCoordinate(latitude, longitude)

fun SavedAddress.displayLabel(): String = when {
    addressType == AddressType.OTHER && customLabel.isNotBlank() -> customLabel
    else -> addressType.displayName()
}
