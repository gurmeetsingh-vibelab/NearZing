package com.dealblink.shared.core.location

import android.net.Uri
import java.util.Locale
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

object GeoUtils {
    private const val EARTH_RADIUS_KM = 6371.0

    fun isValidCoordinate(latitude: Double, longitude: Double): Boolean {
        return !latitude.isNaN() &&
            !longitude.isNaN() &&
            latitude in -90.0..90.0 &&
            longitude in -180.0..180.0 &&
            !(latitude == 0.0 && longitude == 0.0)
    }

    /** Haversine great-circle distance in kilometers. */
    fun distanceKm(
        lat1: Double,
        lon1: Double,
        lat2: Double,
        lon2: Double
    ): Double {
        if (!isValidCoordinate(lat1, lon1) || !isValidCoordinate(lat2, lon2)) {
            return Double.MAX_VALUE
        }
        val dLat = Math.toRadians(lat2 - lat1)
        val dLon = Math.toRadians(lon2 - lon1)
        val sinLat = sin(dLat / 2.0)
        val sinLon = sin(dLon / 2.0)
        val a = sinLat * sinLat +
            cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) *
            sinLon * sinLon
        val c = 2.0 * atan2(sqrt(a), sqrt((1.0 - a).coerceAtLeast(0.0)))
        return EARTH_RADIUS_KM * c
    }

    /** Alias for [distanceKm] for readability in UI/ViewModels. */
    fun distanceBetweenKm(
        lat1: Double,
        lon1: Double,
        lat2: Double,
        lon2: Double
    ): Double = distanceKm(lat1, lon1, lat2, lon2)

    fun formatDistance(distanceKm: Double): String {
        if (distanceKm.isNaN() || distanceKm.isInfinite() || distanceKm < 0.0) return ""
        return when {
            distanceKm < 0.05 -> "Nearby"
            distanceKm < 1.0 -> {
                val meters = ((distanceKm * 1000.0) / 10.0).roundToInt() * 10
                "$meters m"
            }
            distanceKm < 10.0 -> String.format(Locale.US, "%.1f km", distanceKm)
            else -> "${distanceKm.roundToInt()} km"
        }
    }

    fun googleMapsDirectionsUri(
        latitude: Double,
        longitude: Double,
        label: String = ""
    ): String {
        val encodedLabel = if (label.isNotBlank()) Uri.encode(label) else ""
        return if (encodedLabel.isNotBlank()) {
            "geo:$latitude,$longitude?q=$latitude,$longitude($encodedLabel)"
        } else {
            "google.navigation:q=$latitude,$longitude"
        }
    }

    fun googleMapsWebDirectionsUri(latitude: Double, longitude: Double): String =
        "https://www.google.com/maps/dir/?api=1&destination=$latitude,$longitude"
}
