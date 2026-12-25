package com.dealblink.customer.ui.screens.search

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.exclude
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.outlined.SearchOff
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dealblink.customer.data.CustomerPreferences
import com.dealblink.customer.ui.components.CompactFilterBar
import com.dealblink.customer.ui.components.CompactFilterPill
import com.dealblink.customer.ui.components.CustomerEmptyState
import com.dealblink.customer.ui.components.CustomerIntents
import com.dealblink.customer.ui.components.DiscoveryFilterSheet
import com.dealblink.customer.ui.components.DiscoverySearchField
import com.dealblink.customer.ui.components.EventDiscoveryCard
import com.dealblink.customer.ui.components.OfferDiscoveryCard
import com.dealblink.customer.ui.components.ShopDiscoveryCard
import com.dealblink.customer.ui.components.offerTag
import com.dealblink.shared.core.config.AppConfig
import com.dealblink.shared.core.data.model.Address
import com.dealblink.shared.core.data.model.Event
import com.dealblink.shared.core.data.model.Offer
import com.dealblink.shared.core.data.model.Product
import com.dealblink.shared.core.data.model.SavedAddress
import com.dealblink.shared.core.data.model.Shop
import com.dealblink.shared.core.data.model.isFlashSale
import com.dealblink.shared.core.data.model.isLive
import com.dealblink.shared.core.data.model.isOpenNow
import com.dealblink.shared.core.error.UserFacingError
import com.dealblink.shared.core.location.GeoUtils
import com.dealblink.shared.core.location.GeocodingService
import com.dealblink.shared.core.location.LocationService
import com.dealblink.shared.firebase.repository.AddressRepository
import com.dealblink.shared.firebase.repository.AuthRepository
import com.dealblink.shared.firebase.repository.EventRepository
import com.dealblink.shared.firebase.repository.OfferRepository
import com.dealblink.shared.firebase.repository.ProductRepository
import com.dealblink.shared.firebase.repository.ShopRepository
import com.dealblink.shared.ui.components.AppErrorState
import com.dealblink.shared.ui.components.PriceTag
import com.dealblink.shared.ui.components.ShopCardSkeleton
import com.dealblink.shared.ui.components.SwipeableImageGallery
import com.dealblink.shared.ui.components.isCompactWidth
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.Locale
import javax.inject.Inject

enum class SearchFilter(val label: String) {
    ALL("All"),
    SHOPS("Shops"),
    OFFERS("Deals"),
    PRODUCTS("Products"),
    EVENTS("Events")
}

enum class SearchSort(val label: String, val shortLabel: String = label) {
    RELEVANCE("Relevance", "Relevance"),
    NEAREST("Nearest", "Nearest"),
    BIGGEST_DISCOUNT("Biggest Discount", "Top Deals"),
    OPEN_NOW("Open Now", "Open Now")
}

@Composable
fun SearchScreen(
    onNavigateBack: () -> Unit,
    onNavigateToLocationSelection: () -> Unit,
    onNavigateToShopDetail: (
        shopId: String,
        tab: Int,
        offerId: String?,
        productId: String?,
        eventId: String?
    ) -> Unit,
    viewModel: SearchViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    var showFilterSheet by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        viewModel.ensureCatalogLoaded()
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background,
        contentColor = MaterialTheme.colorScheme.onBackground
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing.exclude(WindowInsets.ime))
                .imePadding()
        ) {
            DiscoverySearchField(
                value = uiState.query,
                onValueChange = viewModel::onQueryChanged,
                onBack = {
                    focusManager.clearFocus()
                    onNavigateBack()
                },
                onSearchAction = {
                    viewModel.commitCurrentQuery()
                    focusManager.clearFocus()
                },
                placeholder = "Search shops, deals, products or events",
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
            )

            // Type tabs
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(SearchFilter.entries, key = { it.name }) { filter ->
                    CompactFilterPill(
                        label = filter.label,
                        selected = uiState.selectedFilter == filter,
                        onClick = { viewModel.selectFilter(filter) }
                    )
                }
            }

            // Compact Sort / Distance / Quick Filter Bar
            CompactFilterBar(
                activeFilterCount = uiState.activeFilterCount,
                sortLabel = uiState.selectedSort.shortLabel,
                radiusKm = uiState.radiusKm,
                hasLocation = uiState.currentLocation != null,
                openNowOnly = uiState.openNowOnly,
                flashSalesOnly = uiState.flashSalesOnly,
                onOpenFilterSheet = { showFilterSheet = true },
                onToggleOpenNow = { viewModel.toggleOpenNowOnly() },
                onToggleFlashSales = { viewModel.toggleFlashSalesOnly() }
            )

            // Location bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onNavigateToLocationSelection)
                    .padding(horizontal = 18.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    Icons.Default.LocationOn,
                    contentDescription = "Search location",
                    modifier = Modifier.size(16.dp),
                    tint = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.width(6.dp))
                val locText = uiState.currentLocation?.let { loc ->
                    val label = loc.city.ifBlank { loc.formattedAddress.ifBlank { "selected area" } }
                    "Searching within ${uiState.radiusKm.toInt()} km of $label"
                } ?: "Searching all verified locations"
                Text(
                    text = locText,
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "Change",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            // Recent searches when query is empty
            if (uiState.query.isBlank() && uiState.recentSearches.isNotEmpty()) {
                Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Recent searches",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        TextButton(onClick = viewModel::clearRecentSearches) {
                            Text("Clear", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(uiState.recentSearches, key = { it }) { recent ->
                            InputChip(
                                selected = false,
                                onClick = { viewModel.onQueryChanged(recent) },
                                label = { Text(recent, style = MaterialTheme.typography.labelSmall, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis) },
                                leadingIcon = {
                                    Icon(Icons.Default.History, contentDescription = null, modifier = Modifier.size(16.dp))
                                },
                                trailingIcon = {
                                    IconButton(
                                        onClick = { viewModel.removeRecentSearch(recent) },
                                        modifier = Modifier.size(18.dp)
                                    ) {
                                        Icon(Icons.Default.Close, contentDescription = "Remove", modifier = Modifier.size(14.dp))
                                    }
                                }
                            )
                        }
                    }
                }
            }

            val resultCount = when (uiState.selectedFilter) {
                SearchFilter.ALL -> uiState.shopResults.size + uiState.offerResults.size +
                    uiState.productResults.size + uiState.eventResults.size
                SearchFilter.SHOPS -> uiState.shopResults.size
                SearchFilter.OFFERS -> uiState.offerResults.size
                SearchFilter.PRODUCTS -> uiState.productResults.size
                SearchFilter.EVENTS -> uiState.eventResults.size
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) {
                when {
                    uiState.isLoading -> {
                        LazyColumn(
                            contentPadding = PaddingValues(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            items(3) { ShopCardSkeleton() }
                        }
                    }
                    uiState.errorMessage != null && resultCount == 0 -> {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            AppErrorState(
                                title = "Search is temporarily unavailable",
                                message = uiState.errorMessage ?: "Please check your connection and try again.",
                                onRetry = { viewModel.refresh() }
                            )
                        }
                    }
                    resultCount == 0 -> {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            CustomerEmptyState(
                                icon = Icons.Outlined.SearchOff,
                                title = if (uiState.query.isBlank()) "Nothing found nearby" else "No matches for \"${uiState.query}\"",
                                message = if (uiState.query.isBlank()) {
                                    "Try widening your radius or changing your browsing area."
                                } else {
                                    "Try another keyword, check spelling, or clear your active filters."
                                }
                            )
                        }
                    }
                    else -> {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            item {
                                Text(
                                    text = "$resultCount ${if (resultCount == 1) "result" else "results"}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            when (uiState.selectedFilter) {
                                SearchFilter.ALL -> {
                                    if (uiState.shopResults.isNotEmpty()) {
                                        item {
                                            SearchSectionHeader(
                                                title = "Shops",
                                                count = uiState.shopResults.size,
                                                onSeeAll = { viewModel.selectFilter(SearchFilter.SHOPS) }
                                            )
                                        }
                                        items(uiState.shopResults.take(3), key = { "s_${it.shop.id}" }) { result ->
                                            ShopDiscoveryCard(
                                                shop = result.shop,
                                                offers = result.offers,
                                                distanceKm = result.distanceKm,
                                                matchedProductCount = result.matchedProductCount,
                                                onClick = {
                                                    viewModel.commitCurrentQuery()
                                                    onNavigateToShopDetail(result.shop.id, 0, null, null, null)
                                                }
                                            )
                                        }
                                    }
                                    if (uiState.offerResults.isNotEmpty()) {
                                        item {
                                            SearchSectionHeader(
                                                title = "Deals & Offers",
                                                count = uiState.offerResults.size,
                                                onSeeAll = { viewModel.selectFilter(SearchFilter.OFFERS) }
                                            )
                                        }
                                        items(uiState.offerResults.take(3), key = { "o_${it.offer.id}" }) { result ->
                                            OfferDiscoveryCard(
                                                offer = result.offer,
                                                shopName = result.shop.name,
                                                distanceKm = result.distanceKm,
                                                onShareClick = {
                                                    CustomerIntents.shareOffer(context, result.offer, result.shop.name, result.shop)
                                                },
                                                onClick = {
                                                    viewModel.commitCurrentQuery()
                                                    onNavigateToShopDetail(result.shop.id, 0, result.offer.id, null, null)
                                                }
                                            )
                                        }
                                    }
                                    if (uiState.productResults.isNotEmpty()) {
                                        item {
                                            SearchSectionHeader(
                                                title = "Products",
                                                count = uiState.productResults.size,
                                                onSeeAll = { viewModel.selectFilter(SearchFilter.PRODUCTS) }
                                            )
                                        }
                                        items(uiState.productResults.take(3), key = { "p_${it.product.id}" }) { result ->
                                            ProductSearchCard(result) {
                                                viewModel.commitCurrentQuery()
                                                onNavigateToShopDetail(result.shop.id, 1, null, result.product.id, null)
                                            }
                                        }
                                    }
                                    if (uiState.eventResults.isNotEmpty()) {
                                        item {
                                            SearchSectionHeader(
                                                title = "Events",
                                                count = uiState.eventResults.size,
                                                onSeeAll = { viewModel.selectFilter(SearchFilter.EVENTS) }
                                            )
                                        }
                                        items(uiState.eventResults.take(3), key = { "e_${it.event.id}" }) { result ->
                                            EventDiscoveryCard(
                                                event = result.event,
                                                shopName = result.shop.name,
                                                distanceKm = result.distanceKm,
                                                onShareClick = {
                                                    CustomerIntents.shareEvent(context, result.event, result.shop.name)
                                                },
                                                onClick = {
                                                    viewModel.commitCurrentQuery()
                                                    onNavigateToShopDetail(result.shop.id, 0, null, null, result.event.id)
                                                }
                                            )
                                        }
                                    }
                                }
                                SearchFilter.SHOPS -> items(uiState.shopResults, key = { "s_${it.shop.id}" }) { result ->
                                    ShopDiscoveryCard(
                                        shop = result.shop,
                                        offers = result.offers,
                                        distanceKm = result.distanceKm,
                                        matchedProductCount = result.matchedProductCount,
                                        onClick = {
                                            viewModel.commitCurrentQuery()
                                            onNavigateToShopDetail(result.shop.id, 0, null, null, null)
                                        }
                                    )
                                }
                                SearchFilter.OFFERS -> items(uiState.offerResults, key = { "o_${it.offer.id}" }) { result ->
                                    OfferDiscoveryCard(
                                        offer = result.offer,
                                        shopName = result.shop.name,
                                        distanceKm = result.distanceKm,
                                        onShareClick = {
                                            CustomerIntents.shareOffer(context, result.offer, result.shop.name, result.shop)
                                        },
                                        onClick = {
                                            viewModel.commitCurrentQuery()
                                            onNavigateToShopDetail(result.shop.id, 0, result.offer.id, null, null)
                                        }
                                    )
                                }
                                SearchFilter.PRODUCTS -> items(uiState.productResults, key = { "p_${it.product.id}" }) { result ->
                                    ProductSearchCard(result) {
                                        viewModel.commitCurrentQuery()
                                        onNavigateToShopDetail(result.shop.id, 1, null, result.product.id, null)
                                    }
                                }
                                SearchFilter.EVENTS -> items(uiState.eventResults, key = { "e_${it.event.id}" }) { result ->
                                    EventDiscoveryCard(
                                        event = result.event,
                                        shopName = result.shop.name,
                                        distanceKm = result.distanceKm,
                                        onShareClick = {
                                            CustomerIntents.shareEvent(context, result.event, result.shop.name)
                                        },
                                        onClick = {
                                            viewModel.commitCurrentQuery()
                                            onNavigateToShopDetail(result.shop.id, 0, null, null, result.event.id)
                                        }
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
            sortOptions = SearchSort.entries.map { it.label },
            selectedSortIndex = SearchSort.entries.indexOf(uiState.selectedSort).coerceAtLeast(0),
            showOpenNowToggle = true,
            initialOpenNowOnly = uiState.openNowOnly,
            showFlashSalesToggle = true,
            initialFlashSalesOnly = uiState.flashSalesOnly,
            onApply = { radius, sortIdx, openNow, flashOnly ->
                val sort = SearchSort.entries.getOrElse(sortIdx) { SearchSort.RELEVANCE }
                viewModel.applyFilters(radius, sort, openNow, flashOnly)
            },
            onReset = { viewModel.resetFilters() },
            onDismiss = { showFilterSheet = false }
        )
    }
}

@Composable
private fun SearchSectionHeader(
    title: String,
    count: Int,
    onSeeAll: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground
            )
            Text(
                text = "$count ${if (count == 1) "match" else "matches"}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        TextButton(onClick = onSeeAll) {
            Text("See all", fontWeight = FontWeight.SemiBold, maxLines = 1, softWrap = false)
        }
    }
}

@Composable
private fun ProductSearchCard(
    result: ProductSearchResult,
    onClick: () -> Unit
) {
    val product = result.product
    val compact = isCompactWidth()
    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            SwipeableImageGallery(
                imageUrls = product.imageUrls,
                contentDescription = product.name,
                modifier = Modifier.size(if (compact) 86.dp else 104.dp),
                cornerRadius = 12.dp,
                compact = true
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = product.name,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = result.shop.name,
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(6.dp))
                PriceTag(
                    price = product.price,
                    originalPrice = product.originalPrice,
                    compact = true
                )
                val detailLine = buildList {
                    result.distanceKm?.takeIf { it < Double.MAX_VALUE }?.let { add(GeoUtils.formatDistance(it)) }
                    result.shop.address.city.takeIf { it.isNotBlank() }?.let(::add)
                }.joinToString(" · ")
                if (detailLine.isNotBlank()) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = detailLine,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                result.applicableOffers.firstOrNull()?.let { offer ->
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = offerTag(offer),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }
    }
}

// ─────────────────── State & ViewModel ───────────────────

data class SearchUiState(
    val query: String = "",
    val selectedFilter: SearchFilter = SearchFilter.ALL,
    val selectedSort: SearchSort = SearchSort.RELEVANCE,
    val radiusKm: Double = AppConfig.DEFAULT_SEARCH_RADIUS_KM,
    val openNowOnly: Boolean = false,
    val flashSalesOnly: Boolean = false,
    val isLoading: Boolean = false,
    val currentLocation: Address? = null,
    val recentSearches: List<String> = emptyList(),
    val shopResults: List<ShopSearchResult> = emptyList(),
    val offerResults: List<OfferSearchResult> = emptyList(),
    val productResults: List<ProductSearchResult> = emptyList(),
    val eventResults: List<EventSearchResult> = emptyList(),
    val errorMessage: String? = null
) {
    val activeFilterCount: Int
        get() {
            var count = 0
            if (radiusKm < 25.0 && currentLocation != null) count++
            if (selectedSort != SearchSort.RELEVANCE) count++
            if (openNowOnly) count++
            if (flashSalesOnly) count++
            return count
        }
}

data class ShopSearchResult(
    val shop: Shop,
    val offers: List<Offer>,
    val activeOfferCount: Int,
    val matchedProductCount: Int,
    val distanceKm: Double?,
    val relevanceScore: Int
)

data class OfferSearchResult(
    val offer: Offer,
    val shop: Shop,
    val distanceKm: Double?,
    val relevanceScore: Int
)

data class ProductSearchResult(
    val product: Product,
    val shop: Shop,
    val applicableOffers: List<Offer>,
    val distanceKm: Double?,
    val relevanceScore: Int
)

data class EventSearchResult(
    val event: Event,
    val shop: Shop,
    val distanceKm: Double?,
    val relevanceScore: Int
)

@HiltViewModel
class SearchViewModel @Inject constructor(
    private val authRepository: AuthRepository,
    private val addressRepository: AddressRepository,
    private val shopRepository: ShopRepository,
    private val offerRepository: OfferRepository,
    private val productRepository: ProductRepository,
    private val eventRepository: EventRepository,
    private val locationService: LocationService,
    private val geocodingService: GeocodingService,
    private val customerPreferences: CustomerPreferences
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        SearchUiState(
            radiusKm = customerPreferences.radiusKm.value,
            currentLocation = customerPreferences.selectedLocation.value,
            recentSearches = customerPreferences.recentSearches.value
        )
    )
    val uiState: StateFlow<SearchUiState> = _uiState.asStateFlow()

    // In-memory catalog cache: fetched once per session/refresh, filtered instantly on every keystroke!
    private var catalogLoaded = false
    private var cachedShops: List<Shop> = emptyList()
    private var cachedOffers: List<Offer> = emptyList()
    private var cachedProducts: List<Product> = emptyList()
    private var cachedEvents: List<Event> = emptyList()

    init {
        viewModelScope.launch {
            customerPreferences.recentSearches.collect { recent ->
                _uiState.update { it.copy(recentSearches = recent) }
            }
        }
        viewModelScope.launch {
            customerPreferences.selectedLocation.collect { addr ->
                if (addr != null && addr != _uiState.value.currentLocation) {
                    _uiState.update { it.copy(currentLocation = addr) }
                    if (catalogLoaded) refresh()
                }
            }
        }
    }

    fun ensureCatalogLoaded() {
        if (!catalogLoaded) {
            refresh()
        }
    }

    fun refresh() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            try {
                val currentLocation = resolveCurrentLocation()
                coroutineScope {
                    val shopsDeferred = async {
                        if (currentLocation != null && GeoUtils.isValidCoordinate(currentLocation.latitude, currentLocation.longitude)) {
                            shopRepository.getNearbyShops(
                                latitude = currentLocation.latitude,
                                longitude = currentLocation.longitude,
                                radiusKm = maxOf(_uiState.value.radiusKm, 25.0)
                            ).getOrElse { throw it }
                        } else {
                            shopRepository.getAllShops().getOrElse { throw it }
                        }
                    }
                    val offersDeferred = async { offerRepository.getActiveOffers().getOrElse { emptyList() } }
                    val productsDeferred = async { productRepository.searchProducts("").getOrElse { emptyList() } }
                    val eventsDeferred = async { eventRepository.getActiveEvents().getOrElse { emptyList() } }

                    cachedShops = shopsDeferred.await()
                    cachedOffers = offersDeferred.await().filter { it.isLive() }
                    cachedProducts = productsDeferred.await().filter { it.isAvailable }
                    cachedEvents = eventsDeferred.await()
                    catalogLoaded = true
                }
                applyLocalFilter()
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = UserFacingError.from(e, "We couldn't refresh search right now. Please try again.")
                    )
                }
            }
        }
    }

    fun onQueryChanged(value: String) {
        _uiState.update { it.copy(query = value) }
        if (catalogLoaded) applyLocalFilter()
    }

    fun commitCurrentQuery() {
        val q = _uiState.value.query.trim()
        if (q.length >= 2) {
            customerPreferences.addRecentSearch(q)
        }
    }

    fun removeRecentSearch(query: String) {
        customerPreferences.removeRecentSearch(query)
    }

    fun clearRecentSearches() {
        customerPreferences.clearRecentSearches()
    }

    fun selectFilter(filter: SearchFilter) {
        _uiState.update { it.copy(selectedFilter = filter) }
    }

    fun selectSort(sort: SearchSort) {
        _uiState.update { it.copy(selectedSort = sort) }
        if (catalogLoaded) applyLocalFilter()
    }

    fun selectRadius(radiusKm: Double) {
        customerPreferences.setRadiusKm(radiusKm)
        _uiState.update { it.copy(radiusKm = radiusKm) }
        if (catalogLoaded) applyLocalFilter()
    }

    fun toggleOpenNowOnly() {
        _uiState.update { it.copy(openNowOnly = !it.openNowOnly) }
        if (catalogLoaded) applyLocalFilter()
    }

    fun toggleFlashSalesOnly() {
        _uiState.update { it.copy(flashSalesOnly = !it.flashSalesOnly) }
        if (catalogLoaded) applyLocalFilter()
    }

    fun applyFilters(
        radiusKm: Double,
        sort: SearchSort,
        openNowOnly: Boolean,
        flashSalesOnly: Boolean
    ) {
        customerPreferences.setRadiusKm(radiusKm)
        _uiState.update {
            it.copy(
                radiusKm = radiusKm,
                selectedSort = sort,
                openNowOnly = openNowOnly,
                flashSalesOnly = flashSalesOnly
            )
        }
        if (catalogLoaded) applyLocalFilter()
    }

    fun resetFilters() {
        customerPreferences.setRadiusKm(25.0)
        _uiState.update {
            it.copy(
                radiusKm = 25.0,
                selectedSort = SearchSort.RELEVANCE,
                openNowOnly = false,
                flashSalesOnly = false
            )
        }
        if (catalogLoaded) applyLocalFilter()
    }

    private fun applyLocalFilter() {
        val state = _uiState.value
        val normalizedQuery = state.query.trim().lowercase(Locale.getDefault())
        val location = state.currentLocation
        val radiusKm = state.radiusKm
        val sort = state.selectedSort

        fun distanceFor(shop: Shop): Double? {
            if (location == null || !GeoUtils.isValidCoordinate(location.latitude, location.longitude)) return null
            return GeoUtils.distanceBetweenKm(
                location.latitude,
                location.longitude,
                shop.address.latitude,
                shop.address.longitude
            ).takeIf { it < Double.MAX_VALUE }
        }

        val shopsInRange = cachedShops.filter { shop ->
            val dist = distanceFor(shop)
            val withinRadius = dist == null || dist <= radiusKm
            val matchesOpen = (!state.openNowOnly && sort != SearchSort.OPEN_NOW) || shop.isOpenNow()
            withinRadius && matchesOpen
        }

        val shopsById = shopsInRange.associateBy { it.id }
        val filteredOffersPool = if (state.flashSalesOnly) cachedOffers.filter { it.isFlashSale() } else cachedOffers
        val offersByShop = filteredOffersPool.groupBy { it.shopId }
        val productsByShop = cachedProducts.groupBy { it.shopId }

        fun shopMatches(shop: Shop): Boolean = normalizedQuery.isBlank() ||
            shop.name.contains(normalizedQuery, ignoreCase = true) ||
            shop.description.contains(normalizedQuery, ignoreCase = true) ||
            shop.category.name.contains(normalizedQuery, ignoreCase = true) ||
            shop.subcategory.contains(normalizedQuery, ignoreCase = true) ||
            shop.mallName.contains(normalizedQuery, ignoreCase = true) ||
            shop.address.city.contains(normalizedQuery, ignoreCase = true)

        fun offerMatches(offer: Offer): Boolean = normalizedQuery.isBlank() ||
            offer.title.contains(normalizedQuery, ignoreCase = true) ||
            offer.description.contains(normalizedQuery, ignoreCase = true) ||
            offer.offerType.displayName().contains(normalizedQuery, ignoreCase = true)

        fun productMatches(product: Product): Boolean = normalizedQuery.isBlank() ||
            product.name.contains(normalizedQuery, ignoreCase = true) ||
            product.description.contains(normalizedQuery, ignoreCase = true) ||
            product.category.contains(normalizedQuery, ignoreCase = true) ||
            product.tags.any { it.contains(normalizedQuery, ignoreCase = true) }

        fun eventMatches(event: Event): Boolean = normalizedQuery.isBlank() ||
            event.title.contains(normalizedQuery, ignoreCase = true) ||
            event.description.contains(normalizedQuery, ignoreCase = true) ||
            event.location.contains(normalizedQuery, ignoreCase = true)

        val shopResults = shopsInRange.mapNotNull { shop ->
            val directShopMatch = shopMatches(shop)
            val shopOffers = offersByShop[shop.id].orEmpty()
            val matchedOffers = shopOffers.filter(::offerMatches)
            val matchedProducts = productsByShop[shop.id].orEmpty().filter(::productMatches)
            if (!directShopMatch && matchedOffers.isEmpty() && matchedProducts.isEmpty()) return@mapNotNull null

            val distance = distanceFor(shop)
            ShopSearchResult(
                shop = shop,
                offers = shopOffers,
                activeOfferCount = shopOffers.size,
                matchedProductCount = matchedProducts.size,
                distanceKm = distance,
                relevanceScore = computeShopScore(
                    query = normalizedQuery,
                    isShopMatch = directShopMatch,
                    matchedOfferCount = matchedOffers.size,
                    matchedProductCount = matchedProducts.size,
                    distanceKm = distance
                )
            )
        }.let { list ->
            when (sort) {
                SearchSort.NEAREST -> list.sortedBy { it.distanceKm ?: Double.MAX_VALUE }
                SearchSort.BIGGEST_DISCOUNT -> list.sortedByDescending { res ->
                    res.offers.maxOfOrNull { maxOf(it.discountPercentage, it.discountAmount) } ?: 0.0
                }
                SearchSort.OPEN_NOW, SearchSort.RELEVANCE -> list.sortedByDescending { it.relevanceScore }
            }
        }

        val offerResults = filteredOffersPool.mapNotNull { offer ->
            val shop = shopsById[offer.shopId] ?: return@mapNotNull null
            val directOffer = offerMatches(offer)
            val directShop = shopMatches(shop)
            if (!directOffer && !directShop) return@mapNotNull null
            val distance = distanceFor(shop)
            OfferSearchResult(
                offer = offer,
                shop = shop,
                distanceKm = distance,
                relevanceScore = (if (directOffer) 80 else 0) +
                    (if (directShop) 35 else 0) +
                    (distance?.let { (30 - it).toInt().coerceAtLeast(0) } ?: 0)
            )
        }.let { list ->
            when (sort) {
                SearchSort.NEAREST -> list.sortedBy { it.distanceKm ?: Double.MAX_VALUE }
                SearchSort.BIGGEST_DISCOUNT -> list.sortedByDescending {
                    maxOf(it.offer.discountPercentage, it.offer.discountAmount)
                }
                SearchSort.OPEN_NOW, SearchSort.RELEVANCE -> list.sortedByDescending { it.relevanceScore }
            }
        }

        val productResults = cachedProducts.mapNotNull { product ->
            val shop = shopsById[product.shopId] ?: return@mapNotNull null
            val directProduct = productMatches(product)
            val directShop = shopMatches(shop)
            if (!directProduct && !directShop) return@mapNotNull null
            val distance = distanceFor(shop)
            val applicableOffers = offersByShop[shop.id].orEmpty().filter { offer ->
                offer.productIds.isEmpty() || product.id in offer.productIds
            }
            ProductSearchResult(
                product = product,
                shop = shop,
                applicableOffers = applicableOffers,
                distanceKm = distance,
                relevanceScore = (if (directProduct) 80 else 0) +
                    (if (directShop) 35 else 0) +
                    (applicableOffers.size * 10) +
                    (distance?.let { (30 - it).toInt().coerceAtLeast(0) } ?: 0)
            )
        }.let { list ->
            when (sort) {
                SearchSort.NEAREST -> list.sortedBy { it.distanceKm ?: Double.MAX_VALUE }
                SearchSort.BIGGEST_DISCOUNT -> list.sortedByDescending {
                    if (it.product.originalPrice > it.product.price) it.product.originalPrice - it.product.price else 0.0
                }
                SearchSort.OPEN_NOW, SearchSort.RELEVANCE -> list.sortedByDescending { it.relevanceScore }
            }
        }

        val eventResults = cachedEvents.mapNotNull { event ->
            val shop = shopsById[event.shopId] ?: return@mapNotNull null
            val directEvent = eventMatches(event)
            val directShop = shopMatches(shop)
            if (!directEvent && !directShop) return@mapNotNull null
            val distance = distanceFor(shop)
            EventSearchResult(
                event = event,
                shop = shop,
                distanceKm = distance,
                relevanceScore = (if (directEvent) 80 else 0) +
                    (if (directShop) 35 else 0) +
                    (distance?.let { (30 - it).toInt().coerceAtLeast(0) } ?: 0)
            )
        }.let { list ->
            when (sort) {
                SearchSort.NEAREST -> list.sortedBy { it.distanceKm ?: Double.MAX_VALUE }
                else -> list.sortedByDescending { it.relevanceScore }
            }
        }

        _uiState.update {
            it.copy(
                isLoading = false,
                shopResults = shopResults,
                offerResults = offerResults,
                productResults = productResults,
                eventResults = eventResults,
                errorMessage = null
            )
        }
    }

    private suspend fun resolveCurrentLocation(): Address? {
        customerPreferences.selectedLocation.value?.let {
            _uiState.update { state -> state.copy(currentLocation = it) }
            return it
        }
        _uiState.value.currentLocation?.let { return it }

        var resolved: Address? = null
        val user = authRepository.currentUser.first()
        if (user != null) {
            addressRepository.getDefaultAddress(user.id).onSuccess { saved ->
                resolved = saved?.toAddress()
            }
        }
        if (resolved == null) {
            locationService.getCurrentLocation()?.let { gps ->
                resolved = geocodingService.getAddressFromLocation(gps.latitude, gps.longitude)
                    ?: Address(latitude = gps.latitude, longitude = gps.longitude, formattedAddress = "Current location")
            }
        }
        _uiState.update { it.copy(currentLocation = resolved) }
        return resolved
    }

    private fun computeShopScore(
        query: String,
        isShopMatch: Boolean,
        matchedOfferCount: Int,
        matchedProductCount: Int,
        distanceKm: Double?
    ): Int {
        if (query.isBlank()) {
            val distanceScore = distanceKm?.let { (50 - it).toInt().coerceAtLeast(0) } ?: 0
            return (matchedOfferCount * 10) + distanceScore
        }
        var score = 0
        if (isShopMatch) score += 60
        score += matchedOfferCount * 20
        score += matchedProductCount * 15
        score += distanceKm?.let { (30 - it).toInt().coerceAtLeast(0) } ?: 0
        return score
    }

    private fun SavedAddress.toAddress(): Address = Address(
        street = street,
        city = city,
        state = state,
        zipCode = zipCode,
        country = country,
        latitude = latitude,
        longitude = longitude,
        formattedAddress = formattedAddress
    )
}
