package com.dealblink.customer.ui.screens.home

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.collectIsDraggedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.NavController
import com.dealblink.customer.data.CustomerPreferences
import com.dealblink.customer.ui.components.CompactFilterBar
import com.dealblink.customer.ui.components.CustomerEmptyState
import com.dealblink.customer.ui.components.DiscoveryFilterSheet
import com.dealblink.customer.ui.components.DiscoverySearchButton
import com.dealblink.customer.ui.components.DiscoverySectionHeader
import com.dealblink.customer.ui.components.FlashSaleCard
import com.dealblink.customer.ui.components.ShopDiscoveryCard
import com.dealblink.customer.ui.components.categoryIcon
import com.dealblink.customer.ui.components.offerTag
import com.dealblink.shared.core.data.model.Address
import com.dealblink.shared.core.data.model.BookmarkType
import com.dealblink.shared.core.data.model.Event
import com.dealblink.shared.core.data.model.Offer
import com.dealblink.shared.core.data.model.OfferType
import com.dealblink.shared.core.data.model.SavedAddress
import com.dealblink.shared.core.data.model.Shop
import com.dealblink.shared.core.data.model.ShopCategories
import com.dealblink.shared.core.data.model.User
import com.dealblink.shared.core.data.model.hasDiscount
import com.dealblink.shared.core.data.model.isEndingSoon
import com.dealblink.shared.core.data.model.isFlashSale
import com.dealblink.shared.core.data.model.isLive
import com.dealblink.shared.core.data.model.isOpenNow
import com.dealblink.shared.core.data.model.primaryImageUrl
import com.dealblink.shared.core.error.UserFacingError
import com.dealblink.shared.core.location.GeoUtils
import com.dealblink.shared.core.location.GeocodingService
import com.dealblink.shared.core.location.LocationService
import com.dealblink.shared.firebase.repository.AddressRepository
import com.dealblink.shared.firebase.repository.AuthRepository
import com.dealblink.shared.firebase.repository.BookmarkRepository
import com.dealblink.shared.firebase.repository.EventRepository
import com.dealblink.shared.firebase.repository.OfferRepository
import com.dealblink.shared.firebase.repository.ShopRepository
import com.dealblink.shared.ui.components.AppErrorState
import com.dealblink.shared.ui.components.DealCardSkeleton
import com.dealblink.shared.ui.components.DiscountBadge
import com.dealblink.shared.ui.components.FlashSaleCountdownBadge
import com.dealblink.shared.ui.components.NearZingAsyncImage
import com.dealblink.shared.ui.components.ShopCardSkeleton
import com.dealblink.shared.ui.components.isCompactWidth
import com.dealblink.shared.ui.theme.NearZingTheme
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.retryWhen
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import javax.inject.Inject

// ─────────────────────────── Sort & Live Spotlight Models ───────────────────────────

enum class HomeSortOption(val label: String, val shortLabel: String = label) {
    NEAREST("Nearest", "Nearest"),
    BIGGEST_DISCOUNT("Biggest Discount", "Top Deals"),
    OPEN_NOW("Open Now", "Open Now"),
    TOP_RATED("Top Rated", "Top Rated")
}

data class OfferWithShop(
    val offer: Offer,
    val shop: Shop,
    val distanceKm: Double?
)

data class HomeEventItem(
    val key: String,
    val title: String,
    val description: String,
    val shopId: String,
    val shopName: String,
    val imageUrl: String,
    val dateLabel: String,
    val timeOrVenue: String,
    val discountTag: String?,
    val distanceKm: Double?,
    val offerId: String? = null,
    val eventId: String? = null
)

data class HomeSpotlightItem(
    val key: String,
    val title: String,
    val subtitle: String,
    val shopId: String,
    val shopName: String,
    val imageUrl: String,
    val distanceKm: Double?,
    val isFlashSale: Boolean,
    val isEvent: Boolean,
    val liveTag: String,
    val discountTag: String?,
    val offer: Offer? = null,
    val eventId: String? = null
)

// ─────────────────────────── Screen ───────────────────────────

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    navController: NavController,
    onNavigateToShopDetail: (shopId: String, tab: Int, offerId: String?, eventId: String?) -> Unit,
    onNavigateToSearch: () -> Unit,
    onNavigateToProfile: () -> Unit,
    onNavigateToSignIn: () -> Unit,
    onNavigateToMap: () -> Unit,
    onNavigateToLocationSelection: () -> Unit,
    onNavigateToOffersList: () -> Unit,
    viewModel: HomeViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    var showFilterSheet by remember { mutableStateOf(false) }

    var hasLocationPermission by remember {
        mutableStateOf(checkLocationPermission(context))
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        val granted = grants[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            grants[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        hasLocationPermission = granted
        if (granted) {
            viewModel.detectCurrentGpsLocation()
        }
    }

    LaunchedEffect(Unit) {
        viewModel.ensureLoaded()
    }

    LaunchedEffect(navController.currentBackStackEntry) {
        val shouldRefresh = navController.currentBackStackEntry
            ?.savedStateHandle?.get<Boolean>("should_refresh_location") ?: false
        if (shouldRefresh) {
            navController.currentBackStackEntry?.savedStateHandle?.set("should_refresh_location", false)
            viewModel.refreshLocationAndShops()
        }
    }

    LaunchedEffect(uiState.snackbarMessage) {
        val message = uiState.snackbarMessage ?: return@LaunchedEffect
        val action = if (uiState.snackbarRequiresSignIn) "Sign in" else null
        val result = snackbarHostState.showSnackbar(
            message = message,
            actionLabel = action,
            duration = SnackbarDuration.Short
        )
        viewModel.clearSnackbar()
        if (result == SnackbarResult.ActionPerformed && uiState.snackbarRequiresSignIn) {
            onNavigateToSignIn()
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        contentWindowInsets = WindowInsets(0, 0, 0, 0)
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .padding(paddingValues)
        ) {
            AddressBar(
                address = uiState.currentLocation?.let { loc ->
                    loc.formattedAddress.ifBlank { loc.city.ifBlank { "Current location" } }
                } ?: "Select your area",
                userName = uiState.user?.name,
                onLocationClick = onNavigateToLocationSelection,
                onProfileClick = onNavigateToProfile
            )

            DiscoverySearchButton(
                onClick = onNavigateToSearch,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
            )

            val pullToRefreshState = rememberPullToRefreshState()
            PullToRefreshBox(
                isRefreshing = uiState.isRefreshing,
                onRefresh = { viewModel.refresh() },
                state = pullToRefreshState,
                indicator = {
                    PullToRefreshDefaults.Indicator(
                        state = pullToRefreshState,
                        isRefreshing = uiState.isRefreshing,
                        modifier = Modifier.align(Alignment.TopCenter),
                        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                        color = MaterialTheme.colorScheme.primary
                    )
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) {
                when {
                    uiState.isLoading && uiState.allShops.isEmpty() -> {
                        HomeShimmerContent()
                    }
                    uiState.errorMessage != null && uiState.allShops.isEmpty() -> {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            AppErrorState(
                                title = "Couldn't load nearby shops",
                                message = uiState.errorMessage ?: "Please check your connection and try again.",
                                onRetry = { viewModel.retry() }
                            )
                        }
                    }
                    else -> {
                        val spotlights = uiState.spotlightPromos
                        val flashSales = uiState.flashSales
                        val liveEvents = uiState.liveEvents
                        val displayedShops = uiState.displayedShops

                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(bottom = 24.dp)
                        ) {
                            // Polite location permission banner when GPS is off & no area chosen yet
                            if (!hasLocationPermission && !uiState.locationPromptDismissed && uiState.currentLocation == null) {
                                item(key = "location_banner") {
                                    LocationPermissionBanner(
                                        onEnableGps = {
                                            permissionLauncher.launch(
                                                arrayOf(
                                                    Manifest.permission.ACCESS_FINE_LOCATION,
                                                    Manifest.permission.ACCESS_COARSE_LOCATION
                                                )
                                            )
                                        },
                                        onPickManually = onNavigateToLocationSelection,
                                        onDismiss = { viewModel.dismissLocationPrompt() }
                                    )
                                }
                            }

                            // Slot 1: Zomato-style Live Spotlight Carousel (emitted ONLY when active promos exist)
                            if (spotlights.isNotEmpty()) {
                                item(key = "live_spotlight_carousel") {
                                    LiveSpotlightCarousel(
                                        items = spotlights,
                                        onItemClick = { item ->
                                            onNavigateToShopDetail(item.shopId, 0, item.offer?.id, item.eventId)
                                        }
                                    )
                                }
                            }

                            // Slot 2: Live Flash Sales horizontal strip (emitted ONLY when live flash sales exist)
                            if (flashSales.isNotEmpty()) {
                                item(key = "live_flash_sales") {
                                    LiveFlashSalesSection(
                                        items = flashSales,
                                        bookmarkedOfferIds = uiState.bookmarkedOfferIds,
                                        onOfferClick = { entry ->
                                            onNavigateToShopDetail(entry.shop.id, 0, entry.offer.id, null)
                                        },
                                        onBookmarkClick = { offer ->
                                            viewModel.toggleOfferBookmark(offer)
                                        },
                                        onViewAllClick = onNavigateToOffersList
                                    )
                                }
                            }

                            // Slot 3: Live Events & Specials strip (emitted ONLY when live events exist)
                            if (liveEvents.isNotEmpty()) {
                                item(key = "live_events_section") {
                                    LiveEventsSection(
                                        items = liveEvents,
                                        onEventClick = { item ->
                                            onNavigateToShopDetail(item.shopId, 0, item.offerId, item.eventId)
                                        },
                                        onViewAllClick = onNavigateToOffersList
                                    )
                                }
                            }

                            // Category chips row
                            item(key = "categories") {
                                CategoryChipRow(
                                    categories = listOf("All") + ShopCategories.ALL_CATEGORIES.map { it.name },
                                    selectedCategory = uiState.selectedCategory,
                                    onCategoryClick = { viewModel.selectCategory(it) }
                                )
                            }

                            // Compact Filter Bar (Filters sheet, Sort, Distance, Open Now, Flash Sales)
                            item(key = "radius_sort") {
                                CompactFilterBar(
                                    activeFilterCount = uiState.activeFilterCount,
                                    sortLabel = uiState.sortOption.shortLabel,
                                    radiusKm = uiState.radiusKm,
                                    hasLocation = uiState.currentLocation != null,
                                    openNowOnly = uiState.openNowOnly,
                                    flashSalesOnly = uiState.flashSalesOnly,
                                    onOpenFilterSheet = { showFilterSheet = true },
                                    onToggleOpenNow = { viewModel.toggleOpenNowOnly() },
                                    onToggleFlashSales = { viewModel.toggleFlashSalesOnly() }
                                )
                            }

                            // Nearby Shops header (contextual Map action stays ONLY here!)
                            item(key = "nearby_header") {
                                val subtitle = if (uiState.currentLocation != null) {
                                    "${displayedShops.size} ${if (displayedShops.size == 1) "place" else "places"} within ${uiState.radiusKm.toInt()} km"
                                } else {
                                    "${displayedShops.size} verified ${if (displayedShops.size == 1) "shop" else "shops"} available"
                                }
                                DiscoverySectionHeader(
                                    title = "Nearby Shops",
                                    subtitle = subtitle,
                                    modifier = Modifier.padding(start = 16.dp, top = 10.dp, end = 8.dp, bottom = 4.dp),
                                    actionLabel = "Map",
                                    onAction = onNavigateToMap
                                )
                            }

                            if (displayedShops.isEmpty()) {
                                item(key = "empty_shops") {
                                    val hasFilters = uiState.selectedCategory != "All" || uiState.activeFilterCount > 0
                                    CustomerEmptyState(
                                        icon = Icons.Outlined.Storefront,
                                        title = "No shops match right now",
                                        message = if (hasFilters) {
                                            "Try widening your search radius or switching back to all categories."
                                        } else {
                                            "Change your browsing area or check back soon for new local shops."
                                        },
                                        actionLabel = if (hasFilters) "Reset filters" else "Change area",
                                        onAction = {
                                            if (hasFilters) viewModel.resetFilters()
                                            else onNavigateToLocationSelection()
                                        }
                                    )
                                }
                            } else {
                                items(displayedShops, key = { "shop_${it.id}" }) { shop ->
                                    val distance = uiState.currentLocation?.let { loc ->
                                        GeoUtils.distanceBetweenKm(
                                            loc.latitude,
                                            loc.longitude,
                                            shop.address.latitude,
                                            shop.address.longitude
                                        ).takeIf { it < Double.MAX_VALUE }
                                    }
                                    ShopDiscoveryCard(
                                        shop = shop,
                                        offers = uiState.shopOffers[shop.id].orEmpty(),
                                        distanceKm = distance,
                                        isBookmarked = shop.id in uiState.bookmarkedShopIds,
                                        onBookmarkClick = { viewModel.toggleShopBookmark(shop.id) },
                                        onClick = { onNavigateToShopDetail(shop.id, 0, null, null) },
                                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showFilterSheet) {
        DiscoveryFilterSheet(
            initialRadiusKm = uiState.radiusKm,
            hasLocation = uiState.currentLocation != null,
            sortOptions = HomeSortOption.entries.map { it.label },
            selectedSortIndex = HomeSortOption.entries.indexOf(uiState.sortOption).coerceAtLeast(0),
            showOpenNowToggle = true,
            initialOpenNowOnly = uiState.openNowOnly,
            showFlashSalesToggle = true,
            initialFlashSalesOnly = uiState.flashSalesOnly,
            onApply = { radius, sortIdx, openNow, flashOnly ->
                val sort = HomeSortOption.entries.getOrElse(sortIdx) { HomeSortOption.NEAREST }
                viewModel.applyFilters(radius, sort, openNow, flashOnly)
            },
            onReset = { viewModel.resetFilters() },
            onDismiss = { showFilterSheet = false }
        )
    }
}

private fun checkLocationPermission(context: android.content.Context): Boolean {
    return ContextCompat.checkSelfPermission(
        context,
        Manifest.permission.ACCESS_FINE_LOCATION
    ) == PackageManager.PERMISSION_GRANTED || ContextCompat.checkSelfPermission(
        context,
        Manifest.permission.ACCESS_COARSE_LOCATION
    ) == PackageManager.PERMISSION_GRANTED
}

// ─────────────────── Top Bar & Live Spotlight Sections ───────────────────

@Composable
private fun PulsingLiveDot(
    color: Color,
    modifier: Modifier = Modifier
) {
    val transition = rememberInfiniteTransition(label = "live_dot")
    val alpha by transition.animateFloat(
        initialValue = 1f,
        targetValue = 0.35f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 850, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "live_dot_alpha"
    )
    Box(
        modifier = modifier
            .size(7.dp)
            .alpha(alpha)
            .clip(CircleShape)
            .background(color)
    )
}

@Composable
private fun AddressBar(
    address: String,
    userName: String?,
    onLocationClick: () -> Unit,
    onProfileClick: () -> Unit
) {
    val compact = isCompactWidth()
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            modifier = Modifier
                .weight(1f)
                .clip(RoundedCornerShape(10.dp))
                .clickable(onClick = onLocationClick)
                .padding(vertical = 3.dp, horizontal = 2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                modifier = Modifier.size(32.dp),
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primaryContainer
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        Icons.Default.LocationOn,
                        contentDescription = "Change location",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.width(9.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (userName.isNullOrBlank()) "Explore nearby" else "Hi, ${userName.substringBefore(' ')}",
                    style = if (compact) MaterialTheme.typography.titleSmall else MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = address,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    Icon(
                        Icons.Default.KeyboardArrowDown,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.width(8.dp))
        Surface(
            onClick = onProfileClick,
            shape = CircleShape,
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.size(36.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    Icons.Default.Person,
                    contentDescription = "Profile",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(19.dp)
                )
            }
        }
    }
}

@Composable
private fun LocationPermissionBanner(
    onEnableGps: () -> Unit,
    onPickManually: () -> Unit,
    onDismiss: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f))
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top
            ) {
                Icon(
                    Icons.Default.MyLocation,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Find deals closest to you",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "Allow location access to sort nearby shops by distance, or pick your area manually.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = onDismiss, modifier = Modifier.size(26.dp)) {
                    Icon(
                        Icons.Default.Close,
                        contentDescription = "Dismiss",
                        modifier = Modifier.size(16.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = onEnableGps,
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
                ) {
                    Text("Use GPS", style = MaterialTheme.typography.labelMedium, maxLines = 1, softWrap = false)
                }
                OutlinedButton(
                    onClick = onPickManually,
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
                ) {
                    Text("Pick area", style = MaterialTheme.typography.labelMedium, maxLines = 1, softWrap = false)
                }
            }
        }
    }
}

@Composable
private fun LiveSpotlightCarousel(
    items: List<HomeSpotlightItem>,
    onItemClick: (HomeSpotlightItem) -> Unit
) {
    if (items.isEmpty()) return
    val pagerState = rememberPagerState(pageCount = { items.size })
    val isDragged by pagerState.interactionSource.collectIsDraggedAsState()
    val dealColors = NearZingTheme.colors

    LaunchedEffect(items.size, isDragged) {
        if (items.size <= 1 || isDragged) return@LaunchedEffect
        while (true) {
            delay(5000)
            val next = (pagerState.currentPage + 1) % items.size
            pagerState.animateScrollToPage(next)
        }
    }

    Column(modifier = Modifier.padding(top = 6.dp, bottom = 4.dp)) {
        HorizontalPager(
            state = pagerState,
            contentPadding = PaddingValues(horizontal = 16.dp),
            pageSpacing = 10.dp,
            key = { page -> items[page].key },
            modifier = Modifier
                .fillMaxWidth()
                .height(148.dp)
        ) { page ->
            val item = items[page]
            Card(
                onClick = { onItemClick(item) },
                modifier = Modifier.fillMaxSize(),
                shape = RoundedCornerShape(14.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f))
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    NearZingAsyncImage(
                        imageUrl = item.imageUrl,
                        contentDescription = item.title,
                        modifier = Modifier.fillMaxSize(),
                        shape = RoundedCornerShape(14.dp)
                    )

                    // Pure neutral carbon scrim (zero blue tint)
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    colorStops = arrayOf(
                                        0.0f to Color(0x330E0E10),
                                        0.42f to Color(0x140E0E10),
                                        1.0f to Color(0xD90E0E10)
                                    )
                                )
                            )
                    )

                    // Top-start: Pulsing Live pill + Discount/Countdown badge
                    Row(
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(10.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val dotColor = when {
                            item.isFlashSale -> dealColors.flashSale
                            item.isEvent -> dealColors.eventPurple
                            else -> dealColors.liveGreen
                        }
                        Surface(
                            color = Color(0xCC0E0E10),
                            shape = RoundedCornerShape(20.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                PulsingLiveDot(color = dotColor)
                                Text(
                                    text = item.liveTag,
                                    color = Color.White,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }

                        if (!item.discountTag.isNullOrBlank()) {
                            DiscountBadge(
                                text = item.discountTag,
                                isFlashSale = item.isFlashSale
                            )
                        }
                    }

                    // Top-end: Live countdown for flash/ending-soon deals, or distance pill
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(10.dp)
                    ) {
                        val offer = item.offer
                        if (offer != null && (offer.isFlashSale() || offer.isEndingSoon())) {
                            FlashSaleCountdownBadge(offer = offer)
                        } else if (item.distanceKm != null && item.distanceKm < Double.MAX_VALUE) {
                            Surface(
                                color = Color(0xCC0E0E10),
                                shape = RoundedCornerShape(20.dp)
                            ) {
                                Text(
                                    text = GeoUtils.formatDistance(item.distanceKm),
                                    color = Color.White,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    softWrap = false,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }

                    // Bottom content: Title + Shop name & distance
                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = item.title,
                            color = Color.White,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        val metaLine = buildList {
                            if (item.shopName.isNotBlank()) add(item.shopName)
                            item.distanceKm?.takeIf { it < Double.MAX_VALUE }?.let { add(GeoUtils.formatDistance(it)) }
                            if (item.subtitle.isNotBlank() && size < 2) add(item.subtitle)
                        }.joinToString(" · ")
                        if (metaLine.isNotBlank()) {
                            Text(
                                text = metaLine,
                                color = Color.White.copy(alpha = 0.88f),
                                style = MaterialTheme.typography.bodySmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        if (items.size > 1) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                repeat(items.size) { i ->
                    val active = pagerState.currentPage == i
                    Box(
                        modifier = Modifier
                            .padding(horizontal = 2.5.dp)
                            .clip(CircleShape)
                            .background(
                                if (active) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.outlineVariant
                            )
                            .width(if (active) 14.dp else 5.dp)
                            .height(5.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun LiveFlashSalesSection(
    items: List<OfferWithShop>,
    bookmarkedOfferIds: Set<String>,
    onOfferClick: (OfferWithShop) -> Unit,
    onBookmarkClick: (Offer) -> Unit,
    onViewAllClick: () -> Unit
) {
    val dealColors = NearZingTheme.colors
    Column(modifier = Modifier.padding(top = 8.dp, bottom = 4.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                PulsingLiveDot(color = dealColors.flashSale)
                Text(
                    text = "Live Flash Sales",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 1,
                    softWrap = false
                )
                Surface(
                    color = dealColors.flashSaleContainer,
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text(
                        text = items.size.toString(),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = dealColors.onFlashSaleContainer,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
            TextButton(onClick = onViewAllClick) {
                Text("See all", fontWeight = FontWeight.SemiBold, maxLines = 1, softWrap = false)
            }
        }

        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(items, key = { "flash_${it.offer.id}" }) { entry ->
                FlashSaleCard(
                    offer = entry.offer,
                    shopName = entry.shop.name,
                    distanceKm = entry.distanceKm,
                    isBookmarked = entry.offer.id in bookmarkedOfferIds,
                    onBookmarkClick = { onBookmarkClick(entry.offer) },
                    onClick = { onOfferClick(entry) }
                )
            }
        }
    }
}

@Composable
private fun LiveEventsSection(
    items: List<HomeEventItem>,
    onEventClick: (HomeEventItem) -> Unit,
    onViewAllClick: () -> Unit
) {
    val dealColors = NearZingTheme.colors
    Column(modifier = Modifier.padding(top = 8.dp, bottom = 4.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                Icon(
                    Icons.Default.Event,
                    contentDescription = null,
                    tint = dealColors.eventPurple,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = "Live Events & Specials",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 1,
                    softWrap = false
                )
            }
            TextButton(onClick = onViewAllClick) {
                Text("See all", fontWeight = FontWeight.SemiBold, maxLines = 1, softWrap = false)
            }
        }

        val eventCardWidth = if (isCompactWidth()) 218.dp else 240.dp
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(items, key = { it.key }) { item ->
                Card(
                    onClick = { onEventClick(item) },
                    modifier = Modifier.width(eventCardWidth),
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, dealColors.eventPurple.copy(alpha = 0.35f)),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                ) {
                    Column {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(100.dp)
                        ) {
                            NearZingAsyncImage(
                                imageUrl = item.imageUrl,
                                contentDescription = item.title,
                                modifier = Modifier.fillMaxSize(),
                                shape = RoundedCornerShape(topStart = 14.dp, topEnd = 14.dp),
                                fallbackIcon = Icons.Default.Event
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(
                                        Brush.verticalGradient(
                                            listOf(Color.Transparent, Color(0x990E0E10))
                                        )
                                    )
                            )
                            Surface(
                                color = dealColors.eventPurpleContainer,
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier
                                    .align(Alignment.TopStart)
                                    .padding(8.dp)
                            ) {
                                Text(
                                    text = item.dateLabel,
                                    color = dealColors.onEventPurpleContainer,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    softWrap = false,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                                )
                            }
                            if (!item.discountTag.isNullOrBlank()) {
                                DiscountBadge(
                                    text = item.discountTag,
                                    modifier = Modifier
                                        .align(Alignment.BottomStart)
                                        .padding(8.dp)
                                )
                            }
                        }
                        Column(modifier = Modifier.padding(10.dp)) {
                            Text(
                                text = item.title,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.height(3.dp))
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = item.shopName.ifBlank { "Nearby event" },
                                    modifier = Modifier.weight(1f),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (item.distanceKm != null && item.distanceKm < Double.MAX_VALUE) {
                                    Text(
                                        text = GeoUtils.formatDistance(item.distanceKm),
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.primary,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CategoryChipRow(
    categories: List<String>,
    selectedCategory: String,
    onCategoryClick: (String) -> Unit
) {
    LazyRow(
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items(categories, key = { it }) { category ->
            val selected = category == selectedCategory
            Column(
                modifier = Modifier
                    .widthIn(min = 60.dp, max = 72.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .clickable { onCategoryClick(category) }
                    .padding(vertical = 2.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Surface(
                    modifier = Modifier.size(42.dp),
                    shape = CircleShape,
                    color = if (selected) MaterialTheme.colorScheme.primaryContainer
                    else MaterialTheme.colorScheme.surface,
                    border = BorderStroke(
                        width = if (selected) 1.5.dp else 1.dp,
                        color = if (selected) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.outlineVariant
                    ),
                    shadowElevation = if (selected) 1.dp else 0.dp
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = categoryIcon(category),
                            contentDescription = category,
                            modifier = Modifier.size(19.dp),
                            tint = if (selected) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = category.substringBefore(" &"),
                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun HomeShimmerContent() {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item { DealCardSkeleton() }
        items(3) { ShopCardSkeleton() }
    }
}

// ─────────────────── State & ViewModel ───────────────────

data class HomeUiState(
    val isLoading: Boolean = false,
    val isRefreshing: Boolean = false,
    val user: User? = null,
    val allShops: List<Shop> = emptyList(),
    val selectedCategory: String = "All",
    val radiusKm: Double = 25.0,
    val sortOption: HomeSortOption = HomeSortOption.NEAREST,
    val openNowOnly: Boolean = false,
    val flashSalesOnly: Boolean = false,
    val shopOffers: Map<String, List<Offer>> = emptyMap(),
    val allActiveOffers: List<Offer> = emptyList(),
    val allActiveEvents: List<Event> = emptyList(),
    val bookmarkedShopIds: Set<String> = emptySet(),
    val bookmarkedOfferIds: Set<String> = emptySet(),
    val currentLocation: Address? = null,
    val savedAddress: SavedAddress? = null,
    val locationPromptDismissed: Boolean = false,
    val errorMessage: String? = null,
    val snackbarMessage: String? = null,
    val snackbarRequiresSignIn: Boolean = false
) {
    val activeFilterCount: Int
        get() {
            var count = 0
            if (radiusKm < 25.0 && currentLocation != null) count++
            if (sortOption != HomeSortOption.NEAREST) count++
            if (openNowOnly) count++
            if (flashSalesOnly) count++
            return count
        }

    val shopById: Map<String, Shop>
        get() = allShops.associateBy { it.id }

    val shopNames: Map<String, String>
        get() = allShops.associate { it.id to it.name }

    private fun distanceFor(shop: Shop): Double? {
        val loc = currentLocation ?: return null
        if (!GeoUtils.isValidCoordinate(loc.latitude, loc.longitude)) return null
        return GeoUtils.distanceBetweenKm(
            loc.latitude, loc.longitude,
            shop.address.latitude, shop.address.longitude
        ).takeIf { it < Double.MAX_VALUE }
    }

    /** Shops filtered by category, radius, open-now, flash-sales, and sort order. */
    val displayedShops: List<Shop>
        get() {
            val selectedCat = if (selectedCategory == "All") null else ShopCategories.getCategoryByName(selectedCategory)
            val loc = currentLocation
            val filtered = allShops.filter { shop ->
                val matchesCategory = selectedCat == null || shop.category.id == selectedCat.id
                val matchesRadius = if (loc != null && GeoUtils.isValidCoordinate(loc.latitude, loc.longitude)) {
                    GeoUtils.distanceBetweenKm(
                        loc.latitude,
                        loc.longitude,
                        shop.address.latitude,
                        shop.address.longitude
                    ) <= radiusKm
                } else {
                    true
                }
                val matchesOpen = if (openNowOnly || sortOption == HomeSortOption.OPEN_NOW) shop.isOpenNow() else true
                val matchesFlash = if (flashSalesOnly) {
                    shopOffers[shop.id].orEmpty().any { it.isLive() && it.isFlashSale() }
                } else {
                    true
                }
                matchesCategory && matchesRadius && matchesOpen && matchesFlash
            }

            return when (sortOption) {
                HomeSortOption.NEAREST -> if (loc != null) {
                    filtered.sortedBy {
                        GeoUtils.distanceBetweenKm(
                            loc.latitude,
                            loc.longitude,
                            it.address.latitude,
                            it.address.longitude
                        )
                    }
                } else {
                    filtered
                }
                HomeSortOption.BIGGEST_DISCOUNT -> filtered.sortedByDescending { shop ->
                    shopOffers[shop.id].orEmpty()
                        .filter { it.isLive() }
                        .maxOfOrNull { maxOf(it.discountPercentage, it.discountAmount) }
                        ?: 0.0
                }
                HomeSortOption.OPEN_NOW -> filtered.sortedByDescending { shop ->
                    shopOffers[shop.id].orEmpty().count { it.isLive() }
                }
                HomeSortOption.TOP_RATED -> filtered.sortedByDescending { it.rating }
            }
        }

    val shops: List<Shop>
        get() = displayedShops

    /** Live nearby FLASH_SALE offers sorted soonest-ending first. */
    val flashSales: List<OfferWithShop>
        get() {
            val shopsMap = shopById
            return allActiveOffers
                .filter { it.isLive() && it.isFlashSale() && it.shopId in shopsMap }
                .distinctBy { it.id }
                .sortedBy { it.endDate }
                .mapNotNull { offer ->
                    val shop = shopsMap[offer.shopId] ?: return@mapNotNull null
                    OfferWithShop(offer = offer, shop = shop, distanceKm = distanceFor(shop))
                }
        }

    // Backwards-compatible alias for unit tests
    val flashSaleOffers: List<Offer>
        get() = flashSales.map { it.offer }

    /** Live SPECIAL_EVENT offers + legacy active Events from nearby shops. */
    val liveEvents: List<HomeEventItem>
        get() {
            val shopsMap = shopById
            val dateFmt = SimpleDateFormat("dd MMM", Locale.getDefault())
            val eventOffers = allActiveOffers
                .filter { it.isLive() && it.offerType == OfferType.SPECIAL_EVENT && it.shopId in shopsMap }
                .distinctBy { it.id }
                .mapNotNull { offer ->
                    val shop = shopsMap[offer.shopId] ?: return@mapNotNull null
                    HomeEventItem(
                        key = "evt_offer_${offer.id}",
                        title = offer.title,
                        description = offer.description,
                        shopId = shop.id,
                        shopName = shop.name,
                        imageUrl = offer.primaryImageUrl().ifBlank { shop.primaryImageUrl() },
                        dateLabel = dateFmt.format(Date(offer.startDate)),
                        timeOrVenue = offer.eventTime.ifBlank { offer.eventLocation },
                        discountTag = if (offer.hasDiscount()) offerTag(offer) else null,
                        distanceKm = distanceFor(shop),
                        offerId = offer.id
                    )
                }

            val legacyEvents = allActiveEvents
                .filter { it.shopId in shopsMap }
                .distinctBy { it.id }
                .mapNotNull { event ->
                    val shop = shopsMap[event.shopId] ?: return@mapNotNull null
                    val img = event.bannerUrl.ifBlank {
                        event.imageUrls.firstOrNull().orEmpty().ifBlank { event.imageUrl }
                    }.ifBlank { shop.primaryImageUrl() }
                    HomeEventItem(
                        key = "evt_legacy_${event.id}",
                        title = event.title,
                        description = event.description,
                        shopId = shop.id,
                        shopName = shop.name,
                        imageUrl = img,
                        dateLabel = dateFmt.format(Date(event.startDate)),
                        timeOrVenue = event.location,
                        discountTag = null,
                        distanceKm = distanceFor(shop),
                        eventId = event.id
                    )
                }

            return (eventOffers + legacyEvents).distinctBy { it.key }
        }

    /** Up to 5 top live highlights (prioritizing Flash Sales, Events, then Top Discounts). */
    val spotlightPromos: List<HomeSpotlightItem>
        get() {
            val shopsMap = shopById
            val seenIds = mutableSetOf<String>()
            val result = mutableListOf<HomeSpotlightItem>()

            // 1. Live Flash Sales first
            flashSales.forEach { entry ->
                if (result.size >= 5) return@forEach
                if (seenIds.add("offer_${entry.offer.id}")) {
                    result.add(
                        HomeSpotlightItem(
                            key = "spot_offer_${entry.offer.id}",
                            title = entry.offer.title,
                            subtitle = entry.offer.description,
                            shopId = entry.shop.id,
                            shopName = entry.shop.name,
                            imageUrl = entry.offer.primaryImageUrl().ifBlank { entry.shop.primaryImageUrl() },
                            distanceKm = entry.distanceKm,
                            isFlashSale = true,
                            isEvent = false,
                            liveTag = "FLASH SALE",
                            discountTag = offerTag(entry.offer),
                            offer = entry.offer
                        )
                    )
                }
            }

            // 2. Live Events next
            liveEvents.forEach { ev ->
                if (result.size >= 5) return@forEach
                val dedupKey = ev.offerId?.let { "offer_$it" } ?: "event_${ev.eventId}"
                if (seenIds.add(dedupKey)) {
                    val linkedOffer = ev.offerId?.let { id -> allActiveOffers.firstOrNull { it.id == id } }
                    result.add(
                        HomeSpotlightItem(
                            key = "spot_${ev.key}",
                            title = ev.title,
                            subtitle = ev.description,
                            shopId = ev.shopId,
                            shopName = ev.shopName,
                            imageUrl = ev.imageUrl,
                            distanceKm = ev.distanceKm,
                            isFlashSale = false,
                            isEvent = true,
                            liveTag = "LIVE EVENT",
                            discountTag = ev.discountTag,
                            offer = linkedOffer,
                            eventId = ev.eventId
                        )
                    )
                }
            }

            // 3. Top-discount active offers
            allActiveOffers
                .filter { it.isLive() && it.shopId in shopsMap && !it.isFlashSale() && it.offerType != OfferType.SPECIAL_EVENT }
                .sortedByDescending { maxOf(it.discountPercentage, it.discountAmount) }
                .forEach { offer ->
                    if (result.size >= 5) return@forEach
                    val shop = shopsMap[offer.shopId] ?: return@forEach
                    if (seenIds.add("offer_${offer.id}")) {
                        result.add(
                            HomeSpotlightItem(
                                key = "spot_offer_${offer.id}",
                                title = offer.title,
                                subtitle = offer.description,
                                shopId = shop.id,
                                shopName = shop.name,
                                imageUrl = offer.primaryImageUrl().ifBlank { shop.primaryImageUrl() },
                                distanceKm = distanceFor(shop),
                                isFlashSale = false,
                                isEvent = false,
                                liveTag = "HOT DEAL",
                                discountTag = offerTag(offer),
                                offer = offer
                            )
                        )
                    }
                }

            return result
        }
}

@HiltViewModel
class HomeViewModel @Inject constructor(
    private val authRepository: AuthRepository,
    private val shopRepository: ShopRepository,
    private val offerRepository: OfferRepository,
    private val eventRepository: EventRepository,
    private val bookmarkRepository: BookmarkRepository,
    private val locationService: LocationService,
    private val geocodingService: GeocodingService,
    private val addressRepository: AddressRepository,
    private val customerPreferences: CustomerPreferences
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        HomeUiState(
            radiusKm = customerPreferences.radiusKm.value,
            currentLocation = customerPreferences.selectedLocation.value,
            locationPromptDismissed = customerPreferences.isLocationPromptDismissed()
        )
    )
    val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()

    private var hasLoadedOnce = false
    private var offersJob: Job? = null
    private var legacyEventsJob: Job? = null
    private var shopBookmarksJob: Job? = null
    private var offerBookmarksJob: Job? = null
    private var authObserverJob: Job? = null
    private var locationObserverJob: Job? = null

    init {
        observeAuthAndBookmarks()
        observeLocalLocationChanges()
    }

    private fun observeAuthAndBookmarks() {
        authObserverJob?.cancel()
        authObserverJob = viewModelScope.launch {
            authRepository.currentUser
                .catch { }
                .collect { user ->
                    _uiState.update { it.copy(user = user) }
                    observeBookmarksForUser(user)
                }
        }
    }

    private fun observeLocalLocationChanges() {
        locationObserverJob?.cancel()
        locationObserverJob = viewModelScope.launch {
            customerPreferences.selectedLocation.collect { localAddress ->
                if (localAddress != null && localAddress != _uiState.value.currentLocation) {
                    _uiState.update { it.copy(currentLocation = localAddress) }
                    if (hasLoadedOnce) {
                        loadShops()
                    }
                }
            }
        }
    }

    fun ensureLoaded() {
        if (!hasLoadedOnce) {
            loadHomeData()
        }
    }

    fun loadHomeData() {
        hasLoadedOnce = true
        viewModelScope.launch {
            val initialLoad = _uiState.value.allShops.isEmpty()
            _uiState.update {
                it.copy(
                    isLoading = initialLoad,
                    isRefreshing = !initialLoad,
                    errorMessage = null
                )
            }

            try {
                val user = authRepository.currentUser.first()
                _uiState.update { it.copy(user = user) }

                val localLocation = customerPreferences.selectedLocation.value
                if (localLocation != null) {
                    _uiState.update { it.copy(currentLocation = localLocation) }
                } else if (user != null) {
                    loadDefaultAddressInternal(user.id)
                }

                if (_uiState.value.currentLocation == null) {
                    resolveDeviceGpsLocation()
                }

                loadShops()
                observeOffersAndEvents()
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        isRefreshing = false,
                        errorMessage = discoveryErrorMessage(e)
                    )
                }
            }
        }
    }

    fun refresh() {
        loadHomeData()
    }

    fun retry() {
        loadHomeData()
    }

    fun refreshLocationAndShops() {
        viewModelScope.launch {
            val localLocation = customerPreferences.selectedLocation.value
            if (localLocation != null) {
                _uiState.update { it.copy(currentLocation = localLocation) }
            } else {
                val user = authRepository.currentUser.first()
                if (user != null) {
                    loadDefaultAddressInternal(user.id)
                }
            }
            loadShops()
        }
    }

    fun detectCurrentGpsLocation() {
        viewModelScope.launch {
            val resolved = resolveDeviceGpsLocation()
            if (resolved != null) {
                customerPreferences.saveSelectedLocation(resolved)
                loadShops()
            }
        }
    }

    fun dismissLocationPrompt() {
        customerPreferences.setLocationPromptDismissed(true)
        _uiState.update { it.copy(locationPromptDismissed = true) }
    }

    fun selectCategory(category: String) {
        _uiState.update { it.copy(selectedCategory = category) }
    }

    fun selectRadius(radiusKm: Double) {
        customerPreferences.setRadiusKm(radiusKm)
        _uiState.update { it.copy(radiusKm = radiusKm) }
    }

    fun selectSort(sortOption: HomeSortOption) {
        _uiState.update { it.copy(sortOption = sortOption) }
    }

    fun toggleOpenNowOnly() {
        _uiState.update { it.copy(openNowOnly = !it.openNowOnly) }
    }

    fun toggleFlashSalesOnly() {
        _uiState.update { it.copy(flashSalesOnly = !it.flashSalesOnly) }
    }

    fun applyFilters(
        radiusKm: Double,
        sortOption: HomeSortOption,
        openNowOnly: Boolean,
        flashSalesOnly: Boolean
    ) {
        customerPreferences.setRadiusKm(radiusKm)
        _uiState.update {
            it.copy(
                radiusKm = radiusKm,
                sortOption = sortOption,
                openNowOnly = openNowOnly,
                flashSalesOnly = flashSalesOnly
            )
        }
    }

    fun resetFilters() {
        customerPreferences.setRadiusKm(25.0)
        _uiState.update {
            it.copy(
                selectedCategory = "All",
                radiusKm = 25.0,
                sortOption = HomeSortOption.NEAREST,
                openNowOnly = false,
                flashSalesOnly = false
            )
        }
    }

    fun toggleShopBookmark(shopId: String) {
        viewModelScope.launch {
            val user = authRepository.currentUser.first()
            if (user == null) {
                _uiState.update {
                    it.copy(
                        snackbarMessage = "Sign in to save shops across your devices.",
                        snackbarRequiresSignIn = true
                    )
                }
                return@launch
            }
            val wasBookmarked = shopId in _uiState.value.bookmarkedShopIds
            val optimistic = if (wasBookmarked) {
                _uiState.value.bookmarkedShopIds - shopId
            } else {
                _uiState.value.bookmarkedShopIds + shopId
            }
            _uiState.update { it.copy(bookmarkedShopIds = optimistic) }

            bookmarkRepository.toggleBookmark(
                userId = user.id,
                itemId = shopId,
                type = BookmarkType.SHOP,
                shopId = shopId
            ).onSuccess { isNowBookmarked ->
                _uiState.update { state ->
                    val synced = if (isNowBookmarked) {
                        state.bookmarkedShopIds + shopId
                    } else {
                        state.bookmarkedShopIds - shopId
                    }
                    state.copy(
                        bookmarkedShopIds = synced,
                        snackbarMessage = if (isNowBookmarked) "Shop saved" else "Removed from saved",
                        snackbarRequiresSignIn = false
                    )
                }
            }.onFailure { err ->
                _uiState.update { state ->
                    val rolledBack = if (wasBookmarked) {
                        state.bookmarkedShopIds + shopId
                    } else {
                        state.bookmarkedShopIds - shopId
                    }
                    state.copy(
                        bookmarkedShopIds = rolledBack,
                        snackbarMessage = UserFacingError.from(err, "We couldn't update saved shops right now."),
                        snackbarRequiresSignIn = false
                    )
                }
            }
        }
    }

    fun toggleOfferBookmark(offer: Offer) {
        viewModelScope.launch {
            val user = authRepository.currentUser.first()
            if (user == null) {
                _uiState.update {
                    it.copy(
                        snackbarMessage = "Sign in to save deals for later.",
                        snackbarRequiresSignIn = true
                    )
                }
                return@launch
            }
            val wasBookmarked = offer.id in _uiState.value.bookmarkedOfferIds
            val optimistic = if (wasBookmarked) {
                _uiState.value.bookmarkedOfferIds - offer.id
            } else {
                _uiState.value.bookmarkedOfferIds + offer.id
            }
            _uiState.update { it.copy(bookmarkedOfferIds = optimistic) }

            bookmarkRepository.toggleBookmark(
                userId = user.id,
                itemId = offer.id,
                type = BookmarkType.OFFER,
                shopId = offer.shopId
            ).onSuccess { isNowBookmarked ->
                _uiState.update { state ->
                    val synced = if (isNowBookmarked) {
                        state.bookmarkedOfferIds + offer.id
                    } else {
                        state.bookmarkedOfferIds - offer.id
                    }
                    state.copy(
                        bookmarkedOfferIds = synced,
                        snackbarMessage = if (isNowBookmarked) "Deal saved" else "Removed from saved deals",
                        snackbarRequiresSignIn = false
                    )
                }
            }.onFailure { err ->
                _uiState.update { state ->
                    val rolledBack = if (wasBookmarked) {
                        state.bookmarkedOfferIds + offer.id
                    } else {
                        state.bookmarkedOfferIds - offer.id
                    }
                    state.copy(
                        bookmarkedOfferIds = rolledBack,
                        snackbarMessage = UserFacingError.from(err, "We couldn't update saved deals right now."),
                        snackbarRequiresSignIn = false
                    )
                }
            }
        }
    }

    fun clearSnackbar() {
        _uiState.update { it.copy(snackbarMessage = null, snackbarRequiresSignIn = false) }
    }

    private fun observeBookmarksForUser(user: User?) {
        shopBookmarksJob?.cancel()
        offerBookmarksJob?.cancel()
        if (user == null) {
            _uiState.update { it.copy(bookmarkedShopIds = emptySet(), bookmarkedOfferIds = emptySet()) }
            return
        }
        shopBookmarksJob = viewModelScope.launch {
            bookmarkRepository.observeBookmarkedShopIds(user.id)
                .catch { }
                .collect { ids ->
                    _uiState.update { it.copy(bookmarkedShopIds = ids) }
                }
        }
        offerBookmarksJob = viewModelScope.launch {
            bookmarkRepository.observeBookmarkedOfferIds(user.id)
                .catch { }
                .collect { ids ->
                    _uiState.update { it.copy(bookmarkedOfferIds = ids) }
                }
        }
    }

    private suspend fun resolveDeviceGpsLocation(): Address? {
        val deviceLocation = locationService.getCurrentLocation() ?: return null
        val resolved = geocodingService.getAddressFromLocation(
            deviceLocation.latitude,
            deviceLocation.longitude
        ) ?: Address(
            latitude = deviceLocation.latitude,
            longitude = deviceLocation.longitude,
            formattedAddress = "Current location"
        )
        _uiState.update { it.copy(currentLocation = resolved) }
        return resolved
    }

    private suspend fun loadDefaultAddressInternal(userId: String) {
        addressRepository.getDefaultAddress(userId)
            .onSuccess { savedAddress ->
                if (savedAddress != null) {
                    val addr = Address(
                        street = savedAddress.street,
                        city = savedAddress.city,
                        state = savedAddress.state,
                        zipCode = savedAddress.zipCode,
                        country = savedAddress.country,
                        latitude = savedAddress.latitude,
                        longitude = savedAddress.longitude,
                        formattedAddress = savedAddress.formattedAddress
                    )
                    _uiState.update {
                        it.copy(currentLocation = addr, savedAddress = savedAddress)
                    }
                }
            }
    }

    private fun observeOffersAndEvents() {
        offersJob?.cancel()
        legacyEventsJob?.cancel()

        offersJob = viewModelScope.launch {
            offerRepository.observeActiveOffers()
                .retryWhen { _, attempt ->
                    delay(((attempt + 1).coerceAtMost(6)) * 1_000L)
                    attempt < 5
                }
                .catch {
                    _uiState.update {
                        it.copy(allActiveOffers = emptyList(), shopOffers = emptyMap())
                    }
                }
                .collect { offers ->
                    _uiState.update {
                        it.copy(
                            allActiveOffers = offers,
                            shopOffers = offers.groupBy { offer -> offer.shopId }
                        )
                    }
                }
        }

        legacyEventsJob = viewModelScope.launch {
            eventRepository.observeActiveEvents()
                .retryWhen { _, attempt ->
                    delay(((attempt + 1).coerceAtMost(6)) * 1_000L)
                    attempt < 5
                }
                .catch {
                    _uiState.update { it.copy(allActiveEvents = emptyList()) }
                }
                .collect { events ->
                    _uiState.update { it.copy(allActiveEvents = events) }
                }
        }
    }

    private suspend fun loadShops() {
        val location = _uiState.value.currentLocation
        val fetchRadius = maxOf(_uiState.value.radiusKm, 25.0)
        val shopsResult = if (location != null && GeoUtils.isValidCoordinate(location.latitude, location.longitude)) {
            shopRepository.getNearbyShops(location.latitude, location.longitude, radiusKm = fetchRadius)
        } else {
            shopRepository.getAllShops()
        }
        shopsResult
            .onSuccess { shops ->
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        isRefreshing = false,
                        allShops = shops,
                        errorMessage = null
                    )
                }
            }
            .onFailure { e ->
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        isRefreshing = false,
                        errorMessage = discoveryErrorMessage(e)
                    )
                }
            }
    }

    private fun discoveryErrorMessage(error: Throwable): String =
        UserFacingError.from(
            error,
            "We couldn't refresh nearby shops right now. Please check your connection and try again."
        )
}
