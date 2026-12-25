@file:OptIn(ExperimentalMaterial3Api::class)

package com.dealblink.business.ui.screens.shop

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.GpsFixed
import androidx.compose.material.icons.filled.GpsNotFixed
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.dealblink.business.ui.components.SingleLinePlaceholder
import com.dealblink.business.ui.components.businessTextFieldColors
import com.dealblink.shared.core.location.GeoUtils
import com.dealblink.shared.core.location.GeocodingService
import com.dealblink.shared.core.location.LocationService
import com.dealblink.shared.core.location.PlaceSuggestion
import com.dealblink.shared.core.location.PlacesService
import com.dealblink.shared.ui.components.AppButtonProgressIndicator
import com.dealblink.shared.ui.components.AppLoadingIndicator
import com.dealblink.shared.ui.theme.NearZingTheme
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.android.gms.maps.model.MapStyleOptions
import com.google.maps.android.compose.GoogleMap
import com.google.maps.android.compose.MapProperties
import com.google.maps.android.compose.MapType
import com.google.maps.android.compose.MapUiSettings
import com.google.maps.android.compose.Marker
import com.google.maps.android.compose.rememberCameraPositionState
import com.google.maps.android.compose.rememberMarkerState
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

data class SelectedMapLocation(
    val formattedAddress: String,
    val street: String = "",
    val city: String = "",
    val state: String = "",
    val zipCode: String = "",
    val country: String = "",
    val latitude: Double,
    val longitude: Double
)

@Composable
fun LocationPickerSection(
    currentAddress: String,
    latitude: Double,
    longitude: Double,
    isDetectingLocation: Boolean,
    locationError: String?,
    onDetectLocation: () -> Unit,
    onNavigateToMap: () -> Unit
) {
    val context = LocalContext.current
    val dealColors = NearZingTheme.colors
    val hasValidPin = GeoUtils.isValidCoordinate(latitude, longitude)
    var permissionDeniedNote by remember { mutableStateOf<String?>(null) }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        val granted = grants[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            grants[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (granted) {
            permissionDeniedNote = null
            onDetectLocation()
        } else {
            permissionDeniedNote = "Location permission was denied. You can still pin your shop on the map."
        }
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(
            width = 1.dp,
            color = if (locationError != null) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.outlineVariant
        )
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Map pin (GPS) *",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = if (hasValidPin) dealColors.liveGreenContainer else dealColors.warningAmberContainer
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = if (hasValidPin) Icons.Default.GpsFixed else Icons.Default.GpsNotFixed,
                            contentDescription = null,
                            modifier = Modifier.size(13.dp),
                            tint = if (hasValidPin) dealColors.onLiveGreenContainer else dealColors.onWarningAmberContainer
                        )
                        Text(
                            text = if (hasValidPin) "Pinned" else "Required",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = if (hasValidPin) dealColors.onLiveGreenContainer else dealColors.onWarningAmberContainer,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }

            if (currentAddress.isNotBlank() || hasValidPin) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.LocationOn,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            if (currentAddress.isNotBlank()) {
                                Text(
                                    text = currentAddress,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            if (hasValidPin) {
                                Text(
                                    text = "Coordinates: ${String.format("%.5f", latitude)}, ${String.format("%.5f", longitude)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }

            (locationError ?: permissionDeniedNote)?.let { errorMsg ->
                Text(
                    text = errorMsg,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        val hasFine = ContextCompat.checkSelfPermission(
                            context,
                            Manifest.permission.ACCESS_FINE_LOCATION
                        ) == PackageManager.PERMISSION_GRANTED
                        val hasCoarse = ContextCompat.checkSelfPermission(
                            context,
                            Manifest.permission.ACCESS_COARSE_LOCATION
                        ) == PackageManager.PERMISSION_GRANTED

                        if (hasFine || hasCoarse) {
                            permissionDeniedNote = null
                            onDetectLocation()
                        } else {
                            locationPermissionLauncher.launch(
                                arrayOf(
                                    Manifest.permission.ACCESS_FINE_LOCATION,
                                    Manifest.permission.ACCESS_COARSE_LOCATION
                                )
                            )
                        }
                    },
                    modifier = Modifier.weight(1f),
                    enabled = !isDetectingLocation,
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 12.dp)
                ) {
                    if (isDetectingLocation) {
                        AppButtonProgressIndicator(size = 16.dp)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Detecting…", maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                    } else {
                        Icon(
                            imageVector = Icons.Default.MyLocation,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Auto-detect", maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                    }
                }

                Button(
                    onClick = onNavigateToMap,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Map,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Pick on Map", maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}

@Composable
fun MapSelectionScreen(
    initialLat: Double? = null,
    initialLng: Double? = null,
    onNavigateBack: () -> Unit,
    onLocationSelected: (SelectedMapLocation) -> Unit
) {
    val context = LocalContext.current
    val geocodingService = remember { GeocodingService(context) }
    val placesService = remember { PlacesService(context) }
    val locationService = remember { LocationService(context) }
    val scope = rememberCoroutineScope()

    val startLat = initialLat?.takeIf { GeoUtils.isValidCoordinate(it, initialLng ?: 0.0) } ?: 28.6139
    val startLng = initialLng?.takeIf { GeoUtils.isValidCoordinate(initialLat ?: 0.0, it) } ?: 77.2090

    var searchQuery by remember { mutableStateOf("") }
    var suggestions by remember { mutableStateOf<List<PlaceSuggestion>>(emptyList()) }
    var isSearching by remember { mutableStateOf(false) }
    var showSuggestions by remember { mutableStateOf(false) }

    var selectedLat by remember { mutableDoubleStateOf(startLat) }
    var selectedLng by remember { mutableDoubleStateOf(startLng) }
    var selectedLocation by remember {
        mutableStateOf(
            SelectedMapLocation(
                formattedAddress = "",
                latitude = startLat,
                longitude = startLng
            )
        )
    }
    var isLoadingAddress by remember { mutableStateOf(false) }
    var isLocatingUser by remember { mutableStateOf(false) }

    val cameraPositionState = rememberCameraPositionState {
        position = CameraPosition.fromLatLngZoom(LatLng(startLat, startLng), 15f)
    }
    val markerState = rememberMarkerState(position = LatLng(startLat, startLng))

    fun resolveCoordinates(lat: Double, lng: Double, animateCamera: Boolean = false) {
        selectedLat = lat
        selectedLng = lng
        markerState.position = LatLng(lat, lng)
        scope.launch {
            if (animateCamera) {
                cameraPositionState.animate(
                    CameraUpdateFactory.newLatLngZoom(LatLng(lat, lng), 16f)
                )
            }
            isLoadingAddress = true
            val geocoded = runCatching {
                geocodingService.getAddressFromLocation(lat, lng)
            }.getOrNull()
            selectedLocation = if (geocoded != null) {
                SelectedMapLocation(
                    formattedAddress = geocoded.formattedAddress.ifBlank {
                        listOf(geocoded.street, geocoded.city, geocoded.state, geocoded.country)
                            .filter { it.isNotBlank() }
                            .joinToString(", ")
                            .ifBlank { String.format("%.5f, %.5f", lat, lng) }
                    },
                    street = geocoded.street,
                    city = geocoded.city,
                    state = geocoded.state,
                    zipCode = geocoded.zipCode,
                    country = geocoded.country,
                    latitude = lat,
                    longitude = lng
                )
            } else {
                SelectedMapLocation(
                    formattedAddress = String.format("%.5f, %.5f", lat, lng),
                    latitude = lat,
                    longitude = lng
                )
            }
            isLoadingAddress = false
        }
    }

    fun jumpToCurrentLocation() {
        scope.launch {
            isLocatingUser = true
            val current = runCatching { locationService.getCurrentLocation() }.getOrNull()
            isLocatingUser = false
            if (current != null) {
                resolveCoordinates(current.latitude, current.longitude, animateCamera = true)
            }
        }
    }

    val myLocationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        val granted = grants[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            grants[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (granted) {
            jumpToCurrentLocation()
        }
    }

    LaunchedEffect(Unit) {
        if (initialLat != null && initialLng != null && GeoUtils.isValidCoordinate(initialLat, initialLng)) {
            resolveCoordinates(initialLat, initialLng, animateCamera = false)
        } else if (locationService.hasLocationPermission()) {
            jumpToCurrentLocation()
        } else {
            resolveCoordinates(startLat, startLng, animateCamera = false)
        }
    }

    LaunchedEffect(markerState.position) {
        val markerLat = markerState.position.latitude
        val markerLng = markerState.position.longitude
        if (markerLat != selectedLat || markerLng != selectedLng) {
            resolveCoordinates(markerLat, markerLng, animateCamera = false)
        }
    }

    LaunchedEffect(searchQuery) {
        if (searchQuery.trim().length >= 2) {
            isSearching = true
            showSuggestions = true
            delay(300)
            suggestions = runCatching { placesService.getPlaceSuggestions(searchQuery.trim()) }
                .getOrDefault(emptyList())
            isSearching = false
        } else {
            suggestions = emptyList()
            showSuggestions = false
            isSearching = false
        }
    }

    val isDarkMap = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val darkMapStyle = remember(isDarkMap) {
        if (isDarkMap) MapStyleOptions(CARBON_DARK_MAP_STYLE_JSON) else null
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            GoogleMap(
                modifier = Modifier.fillMaxSize(),
                properties = MapProperties(
                    mapType = MapType.NORMAL,
                    isMyLocationEnabled = false,
                    mapStyleOptions = darkMapStyle
                ),
                uiSettings = MapUiSettings(
                    zoomControlsEnabled = false,
                    myLocationButtonEnabled = false,
                    compassEnabled = true,
                    mapToolbarEnabled = false
                ),
                cameraPositionState = cameraPositionState,
                onMapClick = { latLng ->
                    showSuggestions = false
                    resolveCoordinates(latLng.latitude, latLng.longitude, animateCamera = false)
                }
            ) {
                Marker(
                    state = markerState,
                    title = "Shop Location",
                    snippet = selectedLocation.formattedAddress.ifBlank { "Drag to adjust" },
                    draggable = true
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 12.dp)
                    .align(Alignment.TopStart),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    elevation = CardDefaults.cardElevation(defaultElevation = 6.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 6.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = onNavigateBack) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                        }

                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            placeholder = { SingleLinePlaceholder("Search area, street, or mall…") },
                            modifier = Modifier.weight(1f),
                            leadingIcon = {
                                Icon(
                                    Icons.Default.Search,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            },
                            trailingIcon = {
                                if (isSearching) {
                                    AppLoadingIndicator(size = 20.dp, strokeWidth = 2.dp)
                                } else if (searchQuery.isNotEmpty()) {
                                    IconButton(onClick = {
                                        searchQuery = ""
                                        showSuggestions = false
                                    }) {
                                        Icon(Icons.Default.Close, contentDescription = "Clear search")
                                    }
                                }
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            colors = businessTextFieldColors()
                        )
                    }
                }

                if (showSuggestions && !isSearching && suggestions.isNotEmpty()) {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 320.dp),
                        shape = RoundedCornerShape(16.dp),
                        elevation = CardDefaults.cardElevation(defaultElevation = 6.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        LazyColumn(
                            modifier = Modifier.fillMaxWidth(),
                            contentPadding = PaddingValues(vertical = 6.dp)
                        ) {
                            items(suggestions) { suggestion ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            searchQuery = suggestion.name
                                            showSuggestions = false
                                            scope.launch {
                                                val details = runCatching {
                                                    placesService.getPlaceDetails(suggestion.id)
                                                }.getOrNull()
                                                if (details != null) {
                                                    resolveCoordinates(details.latitude, details.longitude, animateCamera = true)
                                                } else {
                                                    val coords = runCatching {
                                                        geocodingService.getLocationFromAddress(suggestion.address)
                                                    }.getOrNull()
                                                    if (coords != null) {
                                                        resolveCoordinates(coords.first, coords.second, animateCamera = true)
                                                    }
                                                }
                                            }
                                        }
                                        .padding(horizontal = 14.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        Icons.Default.LocationOn,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = suggestion.name,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = suggestion.address,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Icon(
                                        Icons.AutoMirrored.Filled.ArrowForward,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                if (suggestion != suggestions.last()) {
                                    HorizontalDivider(
                                        modifier = Modifier.padding(horizontal = 14.dp),
                                        color = MaterialTheme.colorScheme.outlineVariant
                                    )
                                }
                            }
                        }
                    }
                } else if (showSuggestions && !isSearching && suggestions.isEmpty() && searchQuery.trim().length >= 2) {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Text(
                            text = "No matching places found. Tap anywhere on the map or drag the pin directly.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(14.dp)
                        )
                    }
                }
            }

            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                horizontalAlignment = Alignment.End
            ) {
                FloatingActionButton(
                    onClick = {
                        if (locationService.hasLocationPermission()) {
                            jumpToCurrentLocation()
                        } else {
                            myLocationPermissionLauncher.launch(
                                arrayOf(
                                    Manifest.permission.ACCESS_FINE_LOCATION,
                                    Manifest.permission.ACCESS_COARSE_LOCATION
                                )
                            )
                        }
                    },
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    contentColor = MaterialTheme.colorScheme.primary
                ) {
                    if (isLocatingUser) {
                        AppLoadingIndicator(size = 20.dp, strokeWidth = 2.dp)
                    } else {
                        Icon(Icons.Default.MyLocation, contentDescription = "My current location")
                    }
                }

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    elevation = CardDefaults.cardElevation(defaultElevation = 8.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Default.LocationOn,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Selected shop pin",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1
                                )
                                Text(
                                    text = if (isLoadingAddress) {
                                        "Finding address…"
                                    } else {
                                        selectedLocation.formattedAddress.ifBlank {
                                            "Tap on the map or drag the pin"
                                        }
                                    },
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Medium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            if (isLoadingAddress) {
                                AppLoadingIndicator(size = 20.dp, strokeWidth = 2.dp)
                            }
                        }

                        Button(
                            onClick = { onLocationSelected(selectedLocation) },
                            enabled = !isLoadingAddress && GeoUtils.isValidCoordinate(selectedLat, selectedLng),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(44.dp),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(17.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Confirm Shop Location",
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

private const val CARBON_DARK_MAP_STYLE_JSON = """
[
  {"elementType":"geometry","stylers":[{"color":"#18181B"}]},
  {"elementType":"labels.icon","stylers":[{"visibility":"off"}]},
  {"elementType":"labels.text.fill","stylers":[{"color":"#A1A1AA"}]},
  {"elementType":"labels.text.stroke","stylers":[{"color":"#0E0E10"}]},
  {"featureType":"administrative.locality","elementType":"labels.text.fill","stylers":[{"color":"#D4D4D8"}]},
  {"featureType":"poi","elementType":"geometry","stylers":[{"color":"#1F1F23"}]},
  {"featureType":"poi.park","elementType":"geometry","stylers":[{"color":"#1A221D"}]},
  {"featureType":"road","elementType":"geometry","stylers":[{"color":"#27272A"}]},
  {"featureType":"road","elementType":"geometry.stroke","stylers":[{"color":"#18181B"}]},
  {"featureType":"road.highway","elementType":"geometry","stylers":[{"color":"#3F3F46"}]},
  {"featureType":"road.highway","elementType":"geometry.stroke","stylers":[{"color":"#27272A"}]},
  {"featureType":"transit","elementType":"geometry","stylers":[{"color":"#222226"}]},
  {"featureType":"water","elementType":"geometry","stylers":[{"color":"#0E0E10"}]},
  {"featureType":"water","elementType":"labels.text.fill","stylers":[{"color":"#71717A"}]}
]
"""
