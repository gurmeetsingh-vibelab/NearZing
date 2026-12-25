package com.dealblink.customer.ui.screens.offers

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.outlined.LocalOffer
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dealblink.customer.data.CustomerPreferences
import com.dealblink.customer.ui.components.CompactFilterPill
import com.dealblink.customer.ui.components.CustomerEmptyState
import com.dealblink.customer.ui.components.CustomerIntents
import com.dealblink.customer.ui.components.DiscoveryFilterSheet
import com.dealblink.customer.ui.components.EventDiscoveryCard
import com.dealblink.customer.ui.components.OfferDiscoveryCard
import com.dealblink.shared.core.config.AppConfig
import com.dealblink.shared.core.data.model.Address
import com.dealblink.shared.core.data.model.BookmarkType
import com.dealblink.shared.core.data.model.Event as LocalEvent
import com.dealblink.shared.core.data.model.Offer
import com.dealblink.shared.core.data.model.OfferType
import com.dealblink.shared.core.data.model.Shop
import com.dealblink.shared.core.data.model.ShopCategories
import com.dealblink.shared.core.data.model.isFlashSale
import com.dealblink.shared.core.data.model.isLive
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
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

enum class DealTypeFilter(val label: String) {
    ALL("All"),
    FLASH_SALES("Flash Sales"),
    DISCOUNTS("Discounts"),
    EVENTS("Events")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OffersListScreen(
    onNavigateToSearch: () -> Unit,
    onNavigateToMap: () -> Unit,
    onNavigateToSignIn: () -> Unit,
    onNavigateToShopDetail: (shopId: String, offerId: String?, eventId: String?) -> Unit,
    viewModel: OffersListViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    var showFilterSheet by remember { mutableStateOf(false) }

    LaunchedEffect(uiState.snackbarMessage) {
        val msg = uiState.snackbarMessage ?: return@LaunchedEffect
        val action = if (uiState.snackbarRequiresSignIn) "Sign in" else null
        val result = snackbarHostState.showSnackbar(
            message = msg,
            actionLabel = action,
            duration = SnackbarDuration.Short
        )
        viewModel.clearSnackbar()
        if (result == SnackbarResult.ActionPerformed && uiState.snackbarRequiresSignIn) {
            onNavigateToSignIn()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "Explore Deals",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                        uiState.currentLocation?.let { loc ->
                            val area = loc.city.ifBlank { loc.formattedAddress }
                            if (area.isNotBlank()) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        Icons.Default.LocationOn,
                                        contentDescription = null,
                                        modifier = Modifier.size(13.dp),
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                    Spacer(modifier = Modifier.width(3.dp))
                                    Text(
                                        text = "Near $area",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                },
                actions = {
                    IconButton(onClick = onNavigateToSearch) {
                        Icon(Icons.Default.Search, contentDescription = "Search deals")
                    }
                    IconButton(onClick = onNavigateToMap) {
                        Icon(Icons.Default.Map, contentDescription = "Map view")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        },
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0)
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            // Compact Type + Distance Filter Strip
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (uiState.currentLocation != null) {
                    item(key = "distance_pill") {
                        CompactFilterPill(
                            label = "${uiState.radiusKm.toInt()} km",
                            selected = uiState.radiusKm < 25.0,
                            leadingIcon = Icons.Default.Tune,
                            showDropdownCaret = true,
                            onClick = { showFilterSheet = true }
                        )
                    }
                }
                items(DealTypeFilter.entries, key = { it.name }) { filter ->
                    CompactFilterPill(
                        label = filter.label,
                        selected = uiState.selectedType == filter,
                        flashAccent = filter == DealTypeFilter.FLASH_SALES,
                        onClick = { viewModel.selectType(filter) }
                    )
                }
            }

            // Compact Category Filter Strip
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val categories = listOf("All") + ShopCategories.ALL_CATEGORIES.map { it.name }
                items(categories, key = { it }) { cat ->
                    CompactFilterPill(
                        label = cat.substringBefore(" &"),
                        selected = uiState.selectedCategory == cat,
                        onClick = { viewModel.selectCategory(cat) }
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            val pullToRefreshState = rememberPullToRefreshState()
            PullToRefreshBox(
                isRefreshing = uiState.isRefreshing,
                onRefresh = { viewModel.loadData(isRefresh = true) },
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
                val filteredItems = uiState.filteredItems
                when {
                    uiState.isLoading && uiState.allItems.isEmpty() -> {
                        LazyColumn(
                            contentPadding = PaddingValues(16.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            items(4) { DealCardSkeleton() }
                        }
                    }
                    uiState.errorMessage != null && uiState.allItems.isEmpty() -> {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            AppErrorState(
                                title = "Deals are temporarily unavailable",
                                message = uiState.errorMessage ?: "We couldn't load nearby deals.",
                                onRetry = { viewModel.loadData() }
                            )
                        }
                    }
                    filteredItems.isEmpty() -> {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            val hasFilter = uiState.selectedType != DealTypeFilter.ALL ||
                                uiState.selectedCategory != "All" ||
                                uiState.radiusKm < 25.0
                            CustomerEmptyState(
                                icon = Icons.Outlined.LocalOffer,
                                title = if (hasFilter) "No matching deals right now" else "No live deals nearby yet",
                                message = if (hasFilter) {
                                    "Try switching filters to see all nearby offers and events."
                                } else {
                                    "New offers, flash sales, and local events will appear here when shops publish them."
                                },
                                actionLabel = if (hasFilter) "Show all deals" else null,
                                onAction = if (hasFilter) viewModel::resetFilters else null
                            )
                        }
                    }
                    else -> {
                        LazyColumn(
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            items(filteredItems, key = { it.key }) { item ->
                                when (item) {
                                    is FeedItem.OfferItem -> {
                                        OfferDiscoveryCard(
                                            offer = item.offer,
                                            shopName = item.shop.name,
                                            distanceKm = item.distanceKm,
                                            isBookmarked = item.offer.id in uiState.bookmarkedOfferIds,
                                            onBookmarkClick = { viewModel.toggleOfferBookmark(item.offer) },
                                            onShareClick = {
                                                CustomerIntents.shareOffer(context, item.offer, item.shop.name, item.shop)
                                            },
                                            onClick = {
                                                onNavigateToShopDetail(item.offer.shopId, item.offer.id, null)
                                            }
                                        )
                                    }
                                    is FeedItem.EventItem -> {
                                        EventDiscoveryCard(
                                            event = item.event,
                                            shopName = item.shop.name,
                                            distanceKm = item.distanceKm,
                                            onShareClick = {
                                                CustomerIntents.shareEvent(context, item.event, item.shop.name)
                                            },
                                            onClick = {
                                                onNavigateToShopDetail(item.event.shopId, null, item.event.id)
                                            }
                                        )
                                    }
                                }
                            }
                            item { Spacer(modifier = Modifier.height(12.dp)) }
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
            sortOptions = DealTypeFilter.entries.map { it.label },
            selectedSortIndex = DealTypeFilter.entries.indexOf(uiState.selectedType).coerceAtLeast(0),
            showOpenNowToggle = false,
            showFlashSalesToggle = false,
            onApply = { radius, typeIdx, _, _ ->
                val type = DealTypeFilter.entries.getOrElse(typeIdx) { DealTypeFilter.ALL }
                viewModel.applyFilterSheet(radius, type)
            },
            onReset = { viewModel.resetFilters() },
            onDismiss = { showFilterSheet = false }
        )
    }
}

sealed class FeedItem {
    abstract val key: String
    abstract val shop: Shop
    abstract val distanceKm: Double?
    abstract val createdAt: Long

    data class OfferItem(
        val offer: Offer,
        override val shop: Shop,
        override val distanceKm: Double?
    ) : FeedItem() {
        override val key: String = "offer_${offer.id}"
        override val createdAt: Long = offer.createdAt
    }

    data class EventItem(
        val event: LocalEvent,
        override val shop: Shop,
        override val distanceKm: Double?
    ) : FeedItem() {
        override val key: String = "event_${event.id}"
        override val createdAt: Long = event.createdAt
    }
}

data class OffersListUiState(
    val isLoading: Boolean = false,
    val isRefreshing: Boolean = false,
    val allItems: List<FeedItem> = emptyList(),
    val selectedType: DealTypeFilter = DealTypeFilter.ALL,
    val selectedCategory: String = "All",
    val radiusKm: Double = AppConfig.DEFAULT_SEARCH_RADIUS_KM,
    val currentLocation: Address? = null,
    val bookmarkedOfferIds: Set<String> = emptySet(),
    val errorMessage: String? = null,
    val snackbarMessage: String? = null,
    val snackbarRequiresSignIn: Boolean = false
) {
    val filteredItems: List<FeedItem>
        get() {
            val cat = if (selectedCategory == "All") null else ShopCategories.getCategoryByName(selectedCategory)
            return allItems.filter { item ->
                val matchesCat = cat == null || item.shop.category.id == cat.id
                val matchesRadius = item.distanceKm == null || item.distanceKm!! <= radiusKm
                val matchesType = when (selectedType) {
                    DealTypeFilter.ALL -> true
                    DealTypeFilter.FLASH_SALES -> item is FeedItem.OfferItem && item.offer.isFlashSale()
                    DealTypeFilter.DISCOUNTS -> item is FeedItem.OfferItem &&
                        item.offer.offerType != OfferType.SPECIAL_EVENT
                    DealTypeFilter.EVENTS -> item is FeedItem.EventItem ||
                        (item is FeedItem.OfferItem && item.offer.offerType == OfferType.SPECIAL_EVENT)
                }
                matchesCat && matchesRadius && matchesType
            }
        }
}

@HiltViewModel
class OffersListViewModel @Inject constructor(
    private val authRepository: AuthRepository,
    private val offerRepository: OfferRepository,
    private val eventRepository: EventRepository,
    private val shopRepository: ShopRepository,
    private val bookmarkRepository: BookmarkRepository,
    private val addressRepository: AddressRepository,
    private val locationService: LocationService,
    private val geocodingService: GeocodingService,
    private val customerPreferences: CustomerPreferences
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        OffersListUiState(
            radiusKm = customerPreferences.radiusKm.value,
            currentLocation = customerPreferences.selectedLocation.value
        )
    )
    val uiState: StateFlow<OffersListUiState> = _uiState.asStateFlow()
    private var bookmarksJob: Job? = null

    init {
        loadData()
        observeLocationChanges()
    }

    private fun observeLocationChanges() {
        viewModelScope.launch {
            customerPreferences.selectedLocation.collect { addr ->
                if (addr != null && addr != _uiState.value.currentLocation) {
                    _uiState.update { it.copy(currentLocation = addr) }
                    loadData(isRefresh = true)
                }
            }
        }
    }

    fun selectType(type: DealTypeFilter) {
        _uiState.update { it.copy(selectedType = type) }
    }

    fun selectCategory(category: String) {
        _uiState.update { it.copy(selectedCategory = category) }
    }

    fun applyFilterSheet(radiusKm: Double, type: DealTypeFilter) {
        customerPreferences.setRadiusKm(radiusKm)
        _uiState.update { it.copy(radiusKm = radiusKm, selectedType = type) }
    }

    fun resetFilters() {
        customerPreferences.setRadiusKm(25.0)
        _uiState.update {
            it.copy(
                selectedType = DealTypeFilter.ALL,
                selectedCategory = "All",
                radiusKm = 25.0
            )
        }
    }

    fun clearSnackbar() {
        _uiState.update { it.copy(snackbarMessage = null, snackbarRequiresSignIn = false) }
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
            ).onSuccess { saved ->
                _uiState.update { state ->
                    val synced = if (saved) state.bookmarkedOfferIds + offer.id else state.bookmarkedOfferIds - offer.id
                    state.copy(
                        bookmarkedOfferIds = synced,
                        snackbarMessage = if (saved) "Deal saved" else "Removed from saved deals",
                        snackbarRequiresSignIn = false
                    )
                }
            }.onFailure { err ->
                _uiState.update { state ->
                    val rolledBack = if (wasBookmarked) state.bookmarkedOfferIds + offer.id else state.bookmarkedOfferIds - offer.id
                    state.copy(
                        bookmarkedOfferIds = rolledBack,
                        snackbarMessage = UserFacingError.from(err, "We couldn't update saved deals right now."),
                        snackbarRequiresSignIn = false
                    )
                }
            }
        }
    }

    fun loadData(isRefresh: Boolean = false) {
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isLoading = !isRefresh && it.allItems.isEmpty(),
                    isRefreshing = isRefresh,
                    errorMessage = null
                )
            }

            try {
                val user = authRepository.currentUser.first()
                observeSavedOffers(user?.id)

                val location = resolveActiveLocation(user?.id)
                _uiState.update { it.copy(currentLocation = location) }

                val radiusKm = maxOf(customerPreferences.radiusKm.value, 25.0)
                val shopsDeferred = async {
                    if (location != null && GeoUtils.isValidCoordinate(location.latitude, location.longitude)) {
                        shopRepository.getNearbyShops(location.latitude, location.longitude, radiusKm)
                    } else {
                        shopRepository.getAllShops()
                    }
                }
                val offersDeferred = async { offerRepository.getActiveOffers() }
                val eventsDeferred = async { eventRepository.getActiveEvents() }

                val shops = shopsDeferred.await().getOrElse { throw it }
                val offersResult = offersDeferred.await()
                val eventsResult = eventsDeferred.await()
                val offers = offersResult.getOrElse { emptyList() }.filter { it.isLive() }
                val events = eventsResult.getOrElse { emptyList() }

                if (offersResult.isFailure && events.isEmpty()) {
                    throw offersResult.exceptionOrNull()
                        ?: IllegalStateException("Deals are temporarily unavailable.")
                }

                val shopsById = shops.associateBy { it.id }

                fun distanceFor(shop: Shop): Double? = location?.let { loc ->
                    GeoUtils.distanceBetweenKm(
                        loc.latitude,
                        loc.longitude,
                        shop.address.latitude,
                        shop.address.longitude
                    ).takeIf { it < Double.MAX_VALUE }
                }

                val feedItems = buildList<FeedItem> {
                    offers.forEach { offer ->
                        val shop = shopsById[offer.shopId] ?: return@forEach
                        add(FeedItem.OfferItem(offer, shop, distanceFor(shop)))
                    }
                    events.forEach { event ->
                        val shop = shopsById[event.shopId] ?: return@forEach
                        add(FeedItem.EventItem(event, shop, distanceFor(shop)))
                    }
                }.sortedWith(
                    compareByDescending<FeedItem> { it is FeedItem.OfferItem && it.offer.isFlashSale() }
                        .thenBy { it.distanceKm ?: Double.MAX_VALUE }
                        .thenByDescending { it.createdAt }
                )

                _uiState.update {
                    it.copy(
                        isLoading = false,
                        isRefreshing = false,
                        allItems = feedItems,
                        errorMessage = null
                    )
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        isRefreshing = false,
                        errorMessage = UserFacingError.from(e, "We couldn't load nearby deals right now. Please try again.")
                    )
                }
            }
        }
    }

    private fun observeSavedOffers(userId: String?) {
        bookmarksJob?.cancel()
        if (userId == null) {
            _uiState.update { it.copy(bookmarkedOfferIds = emptySet()) }
            return
        }
        bookmarksJob = viewModelScope.launch {
            bookmarkRepository.observeBookmarkedOfferIds(userId)
                .catch { }
                .collect { ids ->
                    _uiState.update { it.copy(bookmarkedOfferIds = ids) }
                }
        }
    }

    private suspend fun resolveActiveLocation(userId: String?): Address? {
        customerPreferences.selectedLocation.value?.let { return it }
        if (userId != null) {
            addressRepository.getDefaultAddress(userId).getOrNull()?.let { saved ->
                return Address(
                    street = saved.street,
                    city = saved.city,
                    state = saved.state,
                    zipCode = saved.zipCode,
                    country = saved.country,
                    latitude = saved.latitude,
                    longitude = saved.longitude,
                    formattedAddress = saved.formattedAddress
                )
            }
        }
        val gps = locationService.getCurrentLocation() ?: return null
        return geocodingService.getAddressFromLocation(gps.latitude, gps.longitude)
            ?: Address(latitude = gps.latitude, longitude = gps.longitude, formattedAddress = "Current location")
    }
}
