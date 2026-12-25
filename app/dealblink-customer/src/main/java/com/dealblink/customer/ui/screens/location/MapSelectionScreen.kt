package com.dealblink.customer.ui.screens.location

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dealblink.customer.data.CustomerPreferences
import com.dealblink.customer.ui.components.DiscoverySearchField
import com.dealblink.customer.ui.screens.map.DARK_MAP_STYLE_JSON
import com.dealblink.shared.core.data.model.Address
import com.dealblink.shared.core.location.GeoUtils
import com.dealblink.shared.core.location.GeocodingService
import com.dealblink.shared.core.location.LocationService
import com.dealblink.shared.core.location.PlaceSuggestion
import com.dealblink.shared.core.location.PlacesService
import com.dealblink.shared.firebase.repository.AuthRepository
import com.dealblink.shared.ui.components.AppLoadingIndicator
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
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@Composable
fun MapSelectionScreen(
    darkTheme: Boolean,
    onNavigateBack: () -> Unit,
    onUseAreaNow: () -> Unit,
    onSaveWithLabel: (String, Double, Double) -> Unit,
    viewModel: MapSelectionViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    val uiState by viewModel.uiState.collectAsState()

    var hasLocationPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED ||
                ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
        )
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        val granted = grants[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            grants[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        hasLocationPermission = granted
        if (granted) viewModel.detectGpsLocation()
    }

    val cameraPositionState = rememberCameraPositionState {
        position = CameraPosition.fromLatLngZoom(LatLng(uiState.latitude, uiState.longitude), 15f)
    }
    val markerState = rememberMarkerState(position = LatLng(uiState.latitude, uiState.longitude))
    val darkMapStyle = remember(darkTheme) {
        if (darkTheme) runCatching { MapStyleOptions(DARK_MAP_STYLE_JSON) }.getOrNull() else null
    }

    LaunchedEffect(uiState.latitude, uiState.longitude) {
        val target = LatLng(uiState.latitude, uiState.longitude)
        markerState.position = target
        cameraPositionState.animate(CameraUpdateFactory.newLatLngZoom(target, 15f))
    }

    LaunchedEffect(markerState.position) {
        val lat = markerState.position.latitude
        val lng = markerState.position.longitude
        if (lat != uiState.latitude || lng != uiState.longitude) {
            viewModel.selectCoordinates(lat, lng)
        }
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
                    isMyLocationEnabled = hasLocationPermission,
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
                    focusManager.clearFocus()
                    viewModel.dismissSuggestions()
                    viewModel.selectCoordinates(latLng.latitude, latLng.longitude)
                }
            ) {
                Marker(
                    state = markerState,
                    title = "Selected Area",
                    snippet = uiState.formattedAddress.ifBlank { "Drag to adjust position" },
                    draggable = true
                )
            }

            // Top search bar + autocomplete dropdown
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .imePadding()
                    .align(Alignment.TopStart)
            ) {
                DiscoverySearchField(
                    value = uiState.searchQuery,
                    onValueChange = viewModel::onSearchQueryChanged,
                    onBack = {
                        focusManager.clearFocus()
                        onNavigateBack()
                    },
                    onSearchAction = { focusManager.clearFocus() },
                    placeholder = "Search area, neighborhood or landmark",
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
                )

                if (uiState.showSuggestions) {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 280.dp)
                            .padding(horizontal = 16.dp),
                        elevation = CardDefaults.cardElevation(defaultElevation = 8.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        when {
                            uiState.isSearchingPlaces -> {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(20.dp),
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    AppLoadingIndicator(size = 20.dp, strokeWidth = 2.5.dp)
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Text("Searching places...", style = MaterialTheme.typography.bodyMedium, maxLines = 1, softWrap = false)
                                }
                            }
                            uiState.suggestions.isEmpty() -> {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(20.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Icon(
                                        Icons.Default.Search,
                                        contentDescription = null,
                                        modifier = Modifier.size(34.dp),
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = uiState.searchError ?: "No matching places found",
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = "Try another term or tap directly on the map.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            else -> {
                                LazyColumn(contentPadding = PaddingValues(vertical = 4.dp)) {
                                    items(uiState.suggestions, key = { it.id }) { suggestion ->
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clickable {
                                                    focusManager.clearFocus()
                                                    viewModel.selectSuggestion(suggestion)
                                                }
                                                .padding(horizontal = 14.dp, vertical = 12.dp),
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
                                        HorizontalDivider(
                                            modifier = Modifier.padding(horizontal = 14.dp),
                                            color = MaterialTheme.colorScheme.outlineVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // My Location FAB
            FloatingActionButton(
                onClick = {
                    if (hasLocationPermission) viewModel.detectGpsLocation()
                    else permissionLauncher.launch(
                        arrayOf(
                            Manifest.permission.ACCESS_FINE_LOCATION,
                            Manifest.permission.ACCESS_COARSE_LOCATION
                        )
                    )
                },
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .padding(end = 16.dp),
                containerColor = MaterialTheme.colorScheme.surface
            ) {
                Icon(
                    Icons.Default.MyLocation,
                    contentDescription = "My location",
                    tint = MaterialTheme.colorScheme.primary
                )
            }

            // Bottom action card (hidden while autocomplete suggestions are open so the keyboard & dropdown never collide)
            if (!uiState.showSuggestions) {
                Card(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 8.dp),
                    shape = RoundedCornerShape(18.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Default.LocationOn,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Selected Browsing Area",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = uiState.formattedAddress.ifBlank { "Tap on the map or search above" },
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            if (uiState.isLoadingAddress) {
                                AppLoadingIndicator(size = 20.dp, strokeWidth = 2.5.dp)
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))
                        Button(
                            onClick = {
                                focusManager.clearFocus()
                                viewModel.applyAreaLocally()
                                onUseAreaNow()
                            },
                            modifier = Modifier.fillMaxWidth(),
                            enabled = !uiState.isLoadingAddress && GeoUtils.isValidCoordinate(uiState.latitude, uiState.longitude),
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(vertical = 13.dp)
                        ) {
                            Text("Use This Area", fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
                        }

                        if (uiState.isSignedIn) {
                            Spacer(modifier = Modifier.height(8.dp))
                            OutlinedButton(
                                onClick = {
                                    focusManager.clearFocus()
                                    onSaveWithLabel(
                                        uiState.formattedAddress.ifBlank { "Selected Area" },
                                        uiState.latitude,
                                        uiState.longitude
                                    )
                                },
                                modifier = Modifier.fillMaxWidth(),
                                enabled = !uiState.isLoadingAddress && GeoUtils.isValidCoordinate(uiState.latitude, uiState.longitude),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text("Save as Home / Work", maxLines = 1, softWrap = false)
                            }
                        }
                    }
                }
            }
        }
    }
}

data class MapSelectionUiState(
    val searchQuery: String = "",
    val suggestions: List<PlaceSuggestion> = emptyList(),
    val showSuggestions: Boolean = false,
    val isSearchingPlaces: Boolean = false,
    val searchError: String? = null,
    val latitude: Double = 28.6139,
    val longitude: Double = 77.2090,
    val formattedAddress: String = "",
    val resolvedAddress: Address? = null,
    val isLoadingAddress: Boolean = false,
    val isSignedIn: Boolean = false
)

@HiltViewModel
class MapSelectionViewModel @Inject constructor(
    private val placesService: PlacesService,
    private val geocodingService: GeocodingService,
    private val locationService: LocationService,
    private val authRepository: AuthRepository,
    private val customerPreferences: CustomerPreferences
) : ViewModel() {

    private val initial = customerPreferences.selectedLocation.value
    private val _uiState = MutableStateFlow(
        MapSelectionUiState(
            latitude = initial?.latitude?.takeIf { it != 0.0 } ?: 28.6139,
            longitude = initial?.longitude?.takeIf { it != 0.0 } ?: 77.2090,
            formattedAddress = initial?.formattedAddress.orEmpty(),
            resolvedAddress = initial
        )
    )
    val uiState: StateFlow<MapSelectionUiState> = _uiState.asStateFlow()
    private var searchJob: Job? = null

    init {
        viewModelScope.launch {
            val signedIn = authRepository.currentUser.first() != null
            _uiState.update { it.copy(isSignedIn = signedIn) }
        }
    }

    fun onSearchQueryChanged(query: String) {
        _uiState.update { it.copy(searchQuery = query, searchError = null) }
        searchJob?.cancel()
        if (query.trim().length < 2) {
            _uiState.update { it.copy(suggestions = emptyList(), showSuggestions = false, isSearchingPlaces = false) }
            return
        }
        searchJob = viewModelScope.launch {
            _uiState.update { it.copy(isSearchingPlaces = true, showSuggestions = true) }
            delay(280)
            try {
                val results = placesService.getPlaceSuggestions(query.trim())
                _uiState.update { it.copy(suggestions = results, isSearchingPlaces = false) }
            } catch (_: Exception) {
                _uiState.update {
                    it.copy(
                        suggestions = emptyList(),
                        isSearchingPlaces = false,
                        searchError = "Place search unavailable right now"
                    )
                }
            }
        }
    }

    fun dismissSuggestions() {
        _uiState.update { it.copy(showSuggestions = false) }
    }

    fun selectSuggestion(suggestion: PlaceSuggestion) {
        _uiState.update { it.copy(searchQuery = suggestion.name, showSuggestions = false) }
        viewModelScope.launch {
            val details = runCatching { placesService.getPlaceDetails(suggestion.id) }.getOrNull()
            if (details != null) {
                selectCoordinates(details.latitude, details.longitude)
            } else {
                val coords = runCatching { geocodingService.getLocationFromAddress(suggestion.address) }.getOrNull()
                if (coords != null) {
                    selectCoordinates(coords.first, coords.second)
                }
            }
        }
    }

    fun detectGpsLocation() {
        viewModelScope.launch {
            val gps = runCatching { locationService.getCurrentLocation() }.getOrNull()
            if (gps != null) {
                selectCoordinates(gps.latitude, gps.longitude)
            }
        }
    }

    fun selectCoordinates(lat: Double, lng: Double) {
        viewModelScope.launch {
            _uiState.update { it.copy(latitude = lat, longitude = lng, isLoadingAddress = true) }
            val resolved = runCatching { geocodingService.getAddressFromLocation(lat, lng) }.getOrNull()
            val fallback = "Selected area (${"%.4f".format(lat)}, ${"%.4f".format(lng)})"
            val finalAddr = resolved ?: Address(latitude = lat, longitude = lng, formattedAddress = fallback)
            _uiState.update {
                it.copy(
                    formattedAddress = finalAddr.formattedAddress.ifBlank { fallback },
                    resolvedAddress = finalAddr,
                    isLoadingAddress = false
                )
            }
        }
    }

    fun applyAreaLocally() {
        val state = _uiState.value
        val addr = state.resolvedAddress ?: Address(
            latitude = state.latitude,
            longitude = state.longitude,
            formattedAddress = state.formattedAddress.ifBlank { "Selected area" }
        )
        customerPreferences.saveSelectedLocation(addr)
    }
}
