package com.dealblink.shared.core.location

import android.content.Context
import android.location.Address
import android.location.Geocoder
import android.os.Build
import com.dealblink.shared.core.data.model.Address as AppAddress
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.util.Locale
import kotlin.coroutines.resume

class GeocodingService(private val context: Context) {
    private val geocoder: Geocoder by lazy { Geocoder(context, Locale.getDefault()) }

    suspend fun getAddressFromLocation(latitude: Double, longitude: Double): AppAddress? {
        if (!GeoUtils.isValidCoordinate(latitude, longitude)) return null
        if (!Geocoder.isPresent()) return null

        return withContext(Dispatchers.IO) {
            try {
                val addresses = fetchFromLocation(latitude, longitude)
                val address = addresses.firstOrNull() ?: return@withContext null
                val formatted = address.getAddressLine(0).orEmpty()
                val street = listOfNotNull(
                    address.subThoroughfare?.takeIf { it.isNotBlank() },
                    address.thoroughfare?.takeIf { it.isNotBlank() },
                    address.subLocality?.takeIf { it.isNotBlank() }
                ).joinToString(", ").ifBlank { formatted }

                AppAddress(
                    street = street,
                    city = address.locality ?: address.subAdminArea ?: "",
                    state = address.adminArea ?: "",
                    zipCode = address.postalCode ?: "",
                    country = address.countryName ?: "",
                    latitude = latitude,
                    longitude = longitude,
                    formattedAddress = formatted
                )
            } catch (_: Exception) {
                null
            }
        }
    }

    suspend fun getLocationFromAddress(addressString: String): Pair<Double, Double>? {
        if (addressString.isBlank() || !Geocoder.isPresent()) return null
        return withContext(Dispatchers.IO) {
            try {
                val addresses = fetchFromLocationName(addressString)
                val address = addresses.firstOrNull() ?: return@withContext null
                Pair(address.latitude, address.longitude)
            } catch (_: Exception) {
                null
            }
        }
    }

    fun calculateDistance(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double =
        GeoUtils.distanceKm(lat1, lon1, lat2, lon2)

    private suspend fun fetchFromLocation(latitude: Double, longitude: Double): List<Address> {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            suspendCancellableCoroutine { continuation ->
                geocoder.getFromLocation(
                    latitude,
                    longitude,
                    1,
                    object : Geocoder.GeocodeListener {
                        override fun onGeocode(addresses: MutableList<Address>) {
                            if (continuation.isActive) continuation.resume(addresses)
                        }

                        override fun onError(errorMessage: String?) {
                            if (continuation.isActive) continuation.resume(emptyList())
                        }
                    }
                )
            }
        } else {
            @Suppress("DEPRECATION")
            geocoder.getFromLocation(latitude, longitude, 1).orEmpty()
        }
    }

    private suspend fun fetchFromLocationName(query: String): List<Address> {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            suspendCancellableCoroutine { continuation ->
                geocoder.getFromLocationName(
                    query,
                    1,
                    object : Geocoder.GeocodeListener {
                        override fun onGeocode(addresses: MutableList<Address>) {
                            if (continuation.isActive) continuation.resume(addresses)
                        }

                        override fun onError(errorMessage: String?) {
                            if (continuation.isActive) continuation.resume(emptyList())
                        }
                    }
                )
            }
        } else {
            @Suppress("DEPRECATION")
            geocoder.getFromLocationName(query, 1).orEmpty()
        }
    }
}
