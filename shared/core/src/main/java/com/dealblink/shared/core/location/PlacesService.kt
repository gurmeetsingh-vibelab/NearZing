package com.dealblink.shared.core.location

import android.content.Context
import android.content.pm.PackageManager
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import com.google.android.libraries.places.api.Places
import com.google.android.libraries.places.api.model.AutocompleteSessionToken
import com.google.android.libraries.places.api.model.Place
import com.google.android.libraries.places.api.net.FetchPlaceRequest
import com.google.android.libraries.places.api.net.FindAutocompletePredictionsRequest
import com.google.android.libraries.places.api.net.PlacesClient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

class PlacesService(private val context: Context) {

    @Volatile
    private var activeSessionToken: AutocompleteSessionToken? = null

    private fun currentOrCreateSessionToken(): AutocompleteSessionToken {
        return activeSessionToken ?: AutocompleteSessionToken.newInstance().also {
            activeSessionToken = it
        }
    }

    fun resetSession() {
        activeSessionToken = null
    }

    private val placesClient: PlacesClient by lazy {
        if (!Places.isInitialized()) {
            val applicationInfo = context.packageManager.getApplicationInfo(
                context.packageName,
                PackageManager.GET_META_DATA
            )
            val apiKey = applicationInfo.metaData?.getString("com.google.android.geo.API_KEY").orEmpty()
            require(apiKey.isNotBlank()) { "Google Maps API key is not configured" }
            Places.initialize(context.applicationContext, apiKey)
        }
        Places.createClient(context.applicationContext)
    }

    suspend fun getPlaceSuggestions(query: String): List<PlaceSuggestion> {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return emptyList()

        return withContext(Dispatchers.IO) {
            try {
                val token = currentOrCreateSessionToken()
                val request = FindAutocompletePredictionsRequest.builder()
                    .setQuery(trimmed)
                    .setSessionToken(token)
                    .build()

                suspendCancellableCoroutine { continuation ->
                    placesClient.findAutocompletePredictions(request)
                        .addOnSuccessListener { response ->
                            val suggestions = response.autocompletePredictions.map { prediction ->
                                PlaceSuggestion(
                                    id = prediction.placeId,
                                    name = prediction.getPrimaryText(null).toString(),
                                    address = prediction.getFullText(null).toString()
                                )
                            }
                            if (continuation.isActive) continuation.resume(suggestions)
                        }
                        .addOnFailureListener {
                            if (continuation.isActive) continuation.resume(emptyList())
                        }
                }
            } catch (_: Exception) {
                emptyList()
            }
        }
    }

    suspend fun getPlaceDetails(placeId: String): PlaceDetails? {
        return withContext(Dispatchers.IO) {
            try {
                val placeFields = listOf(
                    Place.Field.ID,
                    Place.Field.NAME,
                    Place.Field.ADDRESS,
                    Place.Field.LAT_LNG
                )

                val token = activeSessionToken
                val requestBuilder = FetchPlaceRequest.builder(placeId, placeFields)
                if (token != null) {
                    requestBuilder.setSessionToken(token)
                }
                val request = requestBuilder.build()

                val details = suspendCancellableCoroutine<PlaceDetails> { continuation ->
                    placesClient.fetchPlace(request)
                        .addOnSuccessListener { response ->
                            val place = response.place
                            val result = PlaceDetails(
                                id = place.id ?: "",
                                name = place.name ?: "",
                                address = place.address ?: "",
                                latitude = place.latLng?.latitude ?: 0.0,
                                longitude = place.latLng?.longitude ?: 0.0
                            )
                            if (continuation.isActive) continuation.resume(result)
                        }
                        .addOnFailureListener { exception ->
                            if (continuation.isActive) continuation.resumeWithException(exception)
                        }
                }
                // Conclude billing session after Place Details fetch succeeds
                activeSessionToken = null
                details
            } catch (_: Exception) {
                null
            }
        }
    }
}

data class PlaceSuggestion(
    val id: String,
    val name: String,
    val address: String,
    val latitude: Double = 0.0,
    val longitude: Double = 0.0
)

data class PlaceDetails(
    val id: String,
    val name: String,
    val address: String,
    val latitude: Double,
    val longitude: Double
)

@Composable
fun rememberPlacesService(context: Context): PlacesService {
    return remember { PlacesService(context) }
}
