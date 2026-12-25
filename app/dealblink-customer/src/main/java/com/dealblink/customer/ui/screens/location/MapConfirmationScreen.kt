package com.dealblink.customer.ui.screens.location

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dealblink.customer.data.CustomerPreferences
import com.dealblink.customer.ui.screens.map.DARK_MAP_STYLE_JSON
import com.dealblink.shared.core.data.model.Address
import com.dealblink.shared.core.location.GeoUtils
import com.dealblink.shared.core.location.GeocodingService
import com.dealblink.shared.core.location.LocationService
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
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MapConfirmationScreen(
    darkTheme: Boolean,
    onNavigateBack: () -> Unit,
    onUseAreaNow: () -> Unit,
    onSaveWithLabel: (String, Double, Double) -> Unit,
    viewModel: MapConfirmationViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsState()

    var hasLocationPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED ||
                ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
        )
    }

    val cameraPositionState = rememberCameraPositionState {
        position = CameraPosition.fromLatLngZoom(LatLng(uiState.latitude, uiState.longitude), 15f)
    }
    val markerState = rememberMarkerState(position = LatLng(uiState.latitude, uiState.longitude))
    val darkMapStyle = remember(darkTheme) {
        if (darkTheme) runCatching { MapStyleOptions(DARK_MAP_STYLE_JSON) }.getOrNull() else null
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        val granted = grants[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            grants[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        hasLocationPermission = granted
        if (granted) {
            viewModel.detectCurrentLocation()
        } else {
            viewModel.setError("Location permission denied. Tap anywhere on the map to choose your browsing area.")
        }
    }

    LaunchedEffect(Unit) {
        if (hasLocationPermission) {
            viewModel.detectCurrentLocation()
        } else {
            permissionLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                )
            )
        }
    }

    LaunchedEffect(uiState.latitude, uiState.longitude) {
        val target = LatLng(uiState.latitude, uiState.longitude)
        markerState.position = target
        cameraPositionState.animate(CameraUpdateFactory.newLatLngZoom(target, 16f))
    }

    // Track marker drag
    LaunchedEffect(markerState.position) {
        val lat = markerState.position.latitude
        val lng = markerState.position.longitude
        if (lat != uiState.latitude || lng != uiState.longitude) {
            viewModel.selectCoordinates(lat, lng)
        }
    }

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
                viewModel.selectCoordinates(latLng.latitude, latLng.longitude)
            }
        ) {
            Marker(
                state = markerState,
                title = "Selected Area",
                snippet = uiState.formattedAddress,
                draggable = true
            )
        }

        TopAppBar(
            title = {
                Text(
                    text = "Confirm Your Area",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )
            },
            navigationIcon = {
                IconButton(onClick = onNavigateBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(
                containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f)
            )
        )

        FloatingActionButton(
            onClick = {
                if (hasLocationPermission) {
                    viewModel.detectCurrentLocation()
                } else {
                    permissionLauncher.launch(
                        arrayOf(
                            Manifest.permission.ACCESS_FINE_LOCATION,
                            Manifest.permission.ACCESS_COARSE_LOCATION
                        )
                    )
                }
            },
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(end = 16.dp),
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            if (uiState.isDetectingGps) {
                AppLoadingIndicator(size = 20.dp, strokeWidth = 2.5.dp)
            } else {
                Icon(
                    Icons.Default.MyLocation,
                    contentDescription = "Detect my location",
                    tint = MaterialTheme.colorScheme.primary
                )
            }
        }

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
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Default.LocationOn,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (uiState.isLoadingAddress) "Finding area name..." else "Your Browsing Area",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (uiState.isLoadingAddress) {
                            AppLoadingIndicator(
                                modifier = Modifier.padding(top = 4.dp),
                                size = 18.dp,
                                strokeWidth = 2.dp
                            )
                        } else {
                            Text(
                                text = uiState.formattedAddress.ifBlank { "Tap on the map to place a pin" },
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }

                uiState.errorMessage?.let { err ->
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = err,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                Button(
                    onClick = {
                        viewModel.applyAreaLocally()
                        onUseAreaNow()
                    },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !uiState.isLoadingAddress && GeoUtils.isValidCoordinate(uiState.latitude, uiState.longitude),
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(vertical = 13.dp)
                ) {
                    Text("Use This Area", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
                }

                if (uiState.isSignedIn) {
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = {
                            onSaveWithLabel(
                                uiState.formattedAddress.ifBlank { "Selected Area" },
                                uiState.latitude,
                                uiState.longitude
                            )
                        },
                        modifier = Modifier.fillMaxWidth(),
                        enabled = !uiState.isLoadingAddress && GeoUtils.isValidCoordinate(uiState.latitude, uiState.longitude),
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(vertical = 12.dp)
                    ) {
                        Text("Save as Home / Work", style = MaterialTheme.typography.labelLarge, maxLines = 1, softWrap = false)
                    }
                }

                Text(
                    text = "Tap the map or drag the pin to fine-tune your browsing area.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 8.dp)
                )
            }
        }
    }
}

data class MapConfirmationUiState(
    val latitude: Double = 28.6139,
    val longitude: Double = 77.2090,
    val formattedAddress: String = "",
    val resolvedAddress: Address? = null,
    val isLoadingAddress: Boolean = false,
    val isDetectingGps: Boolean = false,
    val isSignedIn: Boolean = false,
    val errorMessage: String? = null
)

@HiltViewModel
class MapConfirmationViewModel @Inject constructor(
    private val locationService: LocationService,
    private val geocodingService: GeocodingService,
    private val authRepository: AuthRepository,
    private val customerPreferences: CustomerPreferences
) : ViewModel() {

    private val initial = customerPreferences.selectedLocation.value
    private val _uiState = MutableStateFlow(
        MapConfirmationUiState(
            latitude = initial?.latitude?.takeIf { it != 0.0 } ?: 28.6139,
            longitude = initial?.longitude?.takeIf { it != 0.0 } ?: 77.2090,
            formattedAddress = initial?.formattedAddress.orEmpty(),
            resolvedAddress = initial
        )
    )
    val uiState: StateFlow<MapConfirmationUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            val signedIn = authRepository.currentUser.first() != null
            _uiState.update { it.copy(isSignedIn = signedIn) }
        }
    }

    fun detectCurrentLocation() {
        viewModelScope.launch {
            _uiState.update { it.copy(isDetectingGps = true, errorMessage = null) }
            try {
                val gps = locationService.getCurrentLocation()
                if (gps != null) {
                    selectCoordinates(gps.latitude, gps.longitude)
                } else {
                    _uiState.update {
                        it.copy(errorMessage = "Could not detect GPS fix. Tap the map to choose your area.")
                    }
                }
            } catch (_: Exception) {
                _uiState.update {
                    it.copy(errorMessage = "Unable to read GPS right now. Tap the map to pick your area.")
                }
            } finally {
                _uiState.update { it.copy(isDetectingGps = false) }
            }
        }
    }

    fun selectCoordinates(lat: Double, lng: Double) {
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    latitude = lat,
                    longitude = lng,
                    isLoadingAddress = true,
                    errorMessage = null
                )
            }
            val resolved = runCatching { geocodingService.getAddressFromLocation(lat, lng) }.getOrNull()
            val fallbackLabel = "Selected area (${"%.4f".format(lat)}, ${"%.4f".format(lng)})"
            val finalAddress = resolved ?: Address(
                latitude = lat,
                longitude = lng,
                formattedAddress = fallbackLabel
            )
            _uiState.update {
                it.copy(
                    formattedAddress = finalAddress.formattedAddress.ifBlank { fallbackLabel },
                    resolvedAddress = finalAddress,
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

    fun setError(message: String) {
        _uiState.update { it.copy(errorMessage = message) }
    }
}
