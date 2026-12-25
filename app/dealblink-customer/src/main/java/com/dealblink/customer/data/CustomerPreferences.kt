package com.dealblink.customer.data

import android.content.Context
import com.dealblink.shared.core.config.AppConfig
import com.dealblink.shared.core.data.model.Address
import com.dealblink.shared.core.location.GeoUtils
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Local customer browsing preferences (guest/active area, radius, recent searches, permission prompt state).
 * Enables instant hyperlocal discovery without requiring sign-in.
 */
@Singleton
class CustomerPreferences @Inject constructor(
    @ApplicationContext context: Context
) {
    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _selectedLocation = MutableStateFlow(readStoredLocation())
    val selectedLocation: StateFlow<Address?> = _selectedLocation.asStateFlow()

    private val _radiusKm = MutableStateFlow(readStoredRadius())
    val radiusKm: StateFlow<Double> = _radiusKm.asStateFlow()

    private val _recentSearches = MutableStateFlow(readRecentSearches())
    val recentSearches: StateFlow<List<String>> = _recentSearches.asStateFlow()

    fun saveSelectedLocation(address: Address) {
        if (!GeoUtils.isValidCoordinate(address.latitude, address.longitude)) return
        prefs.edit()
            .putString(KEY_LOC_FORMATTED, address.formattedAddress)
            .putString(KEY_LOC_STREET, address.street)
            .putString(KEY_LOC_CITY, address.city)
            .putString(KEY_LOC_STATE, address.state)
            .putString(KEY_LOC_COUNTRY, address.country)
            .putString(KEY_LOC_ZIP, address.zipCode)
            .putLong(KEY_LOC_LAT, java.lang.Double.doubleToRawLongBits(address.latitude))
            .putLong(KEY_LOC_LNG, java.lang.Double.doubleToRawLongBits(address.longitude))
            .putBoolean(KEY_LOC_SET, true)
            .apply()
        _selectedLocation.value = address
    }

    fun clearSelectedLocation() {
        prefs.edit()
            .remove(KEY_LOC_SET)
            .remove(KEY_LOC_FORMATTED)
            .remove(KEY_LOC_STREET)
            .remove(KEY_LOC_CITY)
            .remove(KEY_LOC_STATE)
            .remove(KEY_LOC_COUNTRY)
            .remove(KEY_LOC_ZIP)
            .remove(KEY_LOC_LAT)
            .remove(KEY_LOC_LNG)
            .apply()
        _selectedLocation.value = null
    }

    fun setRadiusKm(radiusKm: Double) {
        val clamped = radiusKm.coerceIn(1.0, 50.0)
        prefs.edit().putFloat(KEY_RADIUS_KM, clamped.toFloat()).apply()
        _radiusKm.value = clamped
    }

    fun addRecentSearch(query: String) {
        val cleaned = query.trim()
        if (cleaned.length < 2) return
        val updated = (listOf(cleaned) + _recentSearches.value.filterNot { it.equals(cleaned, ignoreCase = true) })
            .take(MAX_RECENT_SEARCHES)
        persistRecentSearches(updated)
    }

    fun removeRecentSearch(query: String) {
        val updated = _recentSearches.value.filterNot { it.equals(query, ignoreCase = true) }
        persistRecentSearches(updated)
    }

    fun clearRecentSearches() {
        persistRecentSearches(emptyList())
    }

    fun isLocationPromptDismissed(): Boolean =
        prefs.getBoolean(KEY_LOCATION_PROMPT_DISMISSED, false)

    fun setLocationPromptDismissed(dismissed: Boolean) {
        prefs.edit().putBoolean(KEY_LOCATION_PROMPT_DISMISSED, dismissed).apply()
    }

    private fun readStoredLocation(): Address? {
        if (!prefs.getBoolean(KEY_LOC_SET, false)) return null
        val lat = java.lang.Double.longBitsToDouble(prefs.getLong(KEY_LOC_LAT, 0L))
        val lng = java.lang.Double.longBitsToDouble(prefs.getLong(KEY_LOC_LNG, 0L))
        if (!GeoUtils.isValidCoordinate(lat, lng)) return null
        return Address(
            street = prefs.getString(KEY_LOC_STREET, "").orEmpty(),
            city = prefs.getString(KEY_LOC_CITY, "").orEmpty(),
            state = prefs.getString(KEY_LOC_STATE, "").orEmpty(),
            zipCode = prefs.getString(KEY_LOC_ZIP, "").orEmpty(),
            country = prefs.getString(KEY_LOC_COUNTRY, "").orEmpty(),
            latitude = lat,
            longitude = lng,
            formattedAddress = prefs.getString(KEY_LOC_FORMATTED, "").orEmpty()
        )
    }

    private fun readStoredRadius(): Double {
        val value = prefs.getFloat(KEY_RADIUS_KM, AppConfig.DEFAULT_SEARCH_RADIUS_KM.toFloat()).toDouble()
        return value.coerceIn(1.0, 50.0)
    }

    private fun readRecentSearches(): List<String> {
        val raw = prefs.getString(KEY_RECENT_SEARCHES, "").orEmpty()
        if (raw.isBlank()) return emptyList()
        return raw.split(SEARCH_DELIMITER).map { it.trim() }.filter { it.isNotBlank() }.take(MAX_RECENT_SEARCHES)
    }

    private fun persistRecentSearches(items: List<String>) {
        prefs.edit().putString(KEY_RECENT_SEARCHES, items.joinToString(SEARCH_DELIMITER)).apply()
        _recentSearches.value = items
    }

    companion object {
        private const val PREFS_NAME = "dealblink_customer_prefs"
        private const val KEY_LOC_SET = "loc_set"
        private const val KEY_LOC_FORMATTED = "loc_formatted"
        private const val KEY_LOC_STREET = "loc_street"
        private const val KEY_LOC_CITY = "loc_city"
        private const val KEY_LOC_STATE = "loc_state"
        private const val KEY_LOC_COUNTRY = "loc_country"
        private const val KEY_LOC_ZIP = "loc_zip"
        private const val KEY_LOC_LAT = "loc_lat"
        private const val KEY_LOC_LNG = "loc_lng"
        private const val KEY_RADIUS_KM = "radius_km"
        private const val KEY_RECENT_SEARCHES = "recent_searches"
        private const val KEY_LOCATION_PROMPT_DISMISSED = "location_prompt_dismissed"
        private const val SEARCH_DELIMITER = "\u001F"
        private const val MAX_RECENT_SEARCHES = 8
    }
}
