package com.dealblink.customer.ui.screens.map

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Directions
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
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
import com.dealblink.customer.ui.components.CustomerIntents
import com.dealblink.customer.ui.components.offerTag
import com.dealblink.shared.core.data.model.Offer
import com.dealblink.shared.core.data.model.Shop
import com.dealblink.shared.core.data.model.ShopCategories
import com.dealblink.shared.core.data.model.isFlashSale
import com.dealblink.shared.core.data.model.openStatus
import com.dealblink.shared.core.data.model.primaryImageUrl
import com.dealblink.shared.core.location.GeoUtils
import com.dealblink.shared.ui.components.AppErrorState
import com.dealblink.shared.ui.components.AppLoadingIndicator
import com.dealblink.shared.ui.components.DiscountBadge
import com.dealblink.shared.ui.components.DistanceBadge
import com.dealblink.shared.ui.components.NearZingAsyncImage
import com.dealblink.shared.ui.components.ShopStatusPill
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.android.gms.maps.model.MapStyleOptions
import com.google.maps.android.compose.GoogleMap
import com.google.maps.android.compose.MapProperties
import com.google.maps.android.compose.MapType
import com.google.maps.android.compose.MapUiSettings
import com.google.maps.android.compose.Marker
import com.google.maps.android.compose.MarkerState
import com.google.maps.android.compose.rememberCameraPositionState

internal const val DARK_MAP_STYLE_JSON = """
[
  {"elementType":"geometry","stylers":[{"color":"#18181b"}]},
  {"elementType":"labels.text.fill","stylers":[{"color":"#a1a1aa"}]},
  {"elementType":"labels.text.stroke","stylers":[{"color":"#18181b"}]},
  {"featureType":"road","elementType":"geometry","stylers":[{"color":"#27272a"}]},
  {"featureType":"road.highway","elementType":"geometry","stylers":[{"color":"#3f3f46"}]},
  {"featureType":"water","elementType":"geometry","stylers":[{"color":"#0e0e10"}]},
  {"featureType":"poi.park","elementType":"geometry","stylers":[{"color":"#1b241e"}]}
]
"""

private val MAP_RADIUS_OPTIONS = listOf(5.0, 10.0, 25.0)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MapViewScreen(
    darkTheme: Boolean,
    onNavigateBack: () -> Unit,
    onShopClick: (String) -> Unit,
    viewModel: MapViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    val context = LocalContext.current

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
        if (granted) {
            viewModel.loadMapData(forceGps = true)
        }
    }

    val defaultLocation = LatLng(28.6139, 77.2090)
    val initialCenter = uiState.currentLocation?.let { LatLng(it.latitude, it.longitude) } ?: defaultLocation

    val cameraPositionState = rememberCameraPositionState {
        position = CameraPosition.fromLatLngZoom(initialCenter, 13f)
    }

    val darkMapStyle = remember(darkTheme) {
        if (darkTheme) runCatching { MapStyleOptions(DARK_MAP_STYLE_JSON) }.getOrNull() else null
    }

    LaunchedEffect(Unit) {
        viewModel.loadMapData()
    }

    LaunchedEffect(uiState.currentLocation) {
        uiState.currentLocation?.let { loc ->
            cameraPositionState.animate(
                CameraUpdateFactory.newLatLngZoom(LatLng(loc.latitude, loc.longitude), 14f)
            )
        }
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background,
        contentColor = MaterialTheme.colorScheme.onBackground
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            TopAppBar(
                title = {
                    Column {
                        Text("Explore Map", fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
                        Text(
                            text = "${uiState.visibleShops.size} shops shown",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) {
                GoogleMap(
                    modifier = Modifier.fillMaxSize(),
                    properties = MapProperties(
                        isMyLocationEnabled = hasLocationPermission,
                        mapType = MapType.NORMAL,
                        mapStyleOptions = darkMapStyle
                    ),
                    uiSettings = MapUiSettings(
                        myLocationButtonEnabled = false,
                        zoomControlsEnabled = false,
                        compassEnabled = true
                    ),
                    cameraPositionState = cameraPositionState,
                    onMapClick = { viewModel.selectShop(null) }
                ) {
                    uiState.visibleShops.forEach { shop ->
                        Marker(
                            state = MarkerState(
                                position = LatLng(shop.address.latitude, shop.address.longitude)
                            ),
                            title = shop.name,
                            snippet = "${shop.category.name} · ${shop.address.city}",
                            onClick = {
                                viewModel.selectShop(shop)
                                true
                            }
                        )
                    }
                }

                // Category & radius filter bar overlaid at top
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.TopCenter)
                        .padding(top = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    val categories = listOf("All") + ShopCategories.ALL_CATEGORIES.map { it.name }
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        items(categories, key = { it }) { cat ->
                            FilterChip(
                                selected = uiState.selectedCategory == cat,
                                onClick = { viewModel.selectCategory(cat) },
                                label = { Text(cat.substringBefore(" &"), style = MaterialTheme.typography.labelSmall, maxLines = 1, softWrap = false) },
                                colors = FilterChipDefaults.filterChipColors(
                                    containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f)
                                )
                            )
                        }
                    }
                    if (uiState.currentLocation != null) {
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 12.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            items(MAP_RADIUS_OPTIONS, key = { it }) { radius ->
                                FilterChip(
                                    selected = uiState.radiusKm == radius,
                                    onClick = { viewModel.selectRadius(radius) },
                                    label = { Text("${radius.toInt()} km", style = MaterialTheme.typography.labelSmall, maxLines = 1, softWrap = false) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f)
                                    )
                                )
                            }
                        }
                    }
                }

                // Single clean My Location FAB (moves up when preview card is open)
                FloatingActionButton(
                    onClick = {
                        if (hasLocationPermission) {
                            viewModel.loadMapData(forceGps = true)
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
                        .align(Alignment.BottomEnd)
                        .navigationBarsPadding()
                        .padding(
                            end = 16.dp,
                            bottom = if (uiState.selectedShop != null) 216.dp else 20.dp
                        ),
                    containerColor = MaterialTheme.colorScheme.primary
                ) {
                    Icon(
                        Icons.Default.MyLocation,
                        contentDescription = "Center on my location",
                        tint = MaterialTheme.colorScheme.onPrimary
                    )
                }

                // Loading indicator pill
                if (uiState.isLoading) {
                    Surface(
                        modifier = Modifier.align(Alignment.Center),
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
                        shadowElevation = 4.dp
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            AppLoadingIndicator(size = 20.dp, strokeWidth = 2.5.dp)
                            Spacer(modifier = Modifier.width(10.dp))
                            Text("Loading nearby shops...", style = MaterialTheme.typography.bodyMedium, maxLines = 1, softWrap = false)
                        }
                    }
                }

                if (!uiState.isLoading && uiState.errorMessage != null) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(16.dp)
                    ) {
                        AppErrorState(
                            title = "Nearby shops unavailable",
                            message = uiState.errorMessage ?: "Please try again.",
                            onRetry = { viewModel.loadMapData() }
                        )
                    }
                } else if (!uiState.isLoading && uiState.visibleShops.isEmpty()) {
                    Surface(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .navigationBarsPadding()
                            .padding(16.dp),
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surface,
                        shadowElevation = 4.dp
                    ) {
                        Text(
                            text = "No shops match this filter in your selected radius.",
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }

                // Interactive Shop Preview Card on Marker Tap
                uiState.selectedShop?.let { shop ->
                    val offers = uiState.shopOffers[shop.id].orEmpty()
                    val distance = uiState.currentLocation?.let { loc ->
                        GeoUtils.distanceBetweenKm(
                            loc.latitude, loc.longitude,
                            shop.address.latitude, shop.address.longitude
                        ).takeIf { it < Double.MAX_VALUE }
                    }
                    MapShopPreviewCard(
                        shop = shop,
                        offers = offers,
                        distanceKm = distance,
                        onClose = { viewModel.selectShop(null) },
                        onDirections = {
                            CustomerIntents.openDirections(
                                context,
                                shop.address.latitude,
                                shop.address.longitude,
                                shop.name
                            )
                        },
                        onViewShop = { onShopClick(shop.id) },
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .navigationBarsPadding()
                            .padding(14.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun MapShopPreviewCard(
    shop: Shop,
    offers: List<Offer>,
    distanceKm: Double?,
    onClose: () -> Unit,
    onDirections: () -> Unit,
    onViewShop: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bestOffer = remember(offers) {
        offers.maxByOrNull { maxOf(it.discountPercentage, it.discountAmount) }
    }
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 6.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(verticalAlignment = Alignment.Top) {
                NearZingAsyncImage(
                    imageUrl = shop.primaryImageUrl(),
                    contentDescription = shop.name,
                    modifier = Modifier.size(58.dp),
                    shape = RoundedCornerShape(10.dp),
                    fallbackIcon = Icons.Outlined.Storefront
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = shop.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = shop.category.name,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ShopStatusPill(openStatus = shop.openStatus())
                        if (distanceKm != null) {
                            DistanceBadge(distanceKm = distanceKm)
                        }
                    }
                }
                IconButton(onClick = onClose, modifier = Modifier.size(30.dp)) {
                    Icon(Icons.Default.Close, contentDescription = "Close preview", modifier = Modifier.size(18.dp))
                }
            }

            bestOffer?.let { offer ->
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    DiscountBadge(text = offerTag(offer), isFlashSale = offer.isFlashSale())
                    Text(
                        text = offer.title,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(
                    onClick = onDirections,
                    modifier = Modifier.weight(1f).height(44.dp),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Default.Directions, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Directions", maxLines = 1, softWrap = false)
                }
                Button(
                    onClick = onViewShop,
                    modifier = Modifier.weight(1f).height(44.dp),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("View Shop", fontWeight = FontWeight.SemiBold, maxLines = 1, softWrap = false)
                }
            }
        }
    }
}
