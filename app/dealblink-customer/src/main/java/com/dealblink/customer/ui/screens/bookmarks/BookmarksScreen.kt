package com.dealblink.customer.ui.screens.bookmarks

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.LocalOffer
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dealblink.customer.data.CustomerPreferences
import com.dealblink.customer.ui.components.CustomerEmptyState
import com.dealblink.customer.ui.components.CustomerIntents
import com.dealblink.customer.ui.components.OfferDiscoveryCard
import com.dealblink.customer.ui.components.ShopDiscoveryCard
import com.dealblink.shared.core.data.model.Address
import com.dealblink.shared.core.data.model.BookmarkType
import com.dealblink.shared.core.data.model.CustomerBookmark
import com.dealblink.shared.core.data.model.Offer
import com.dealblink.shared.core.data.model.Shop
import com.dealblink.shared.core.data.model.isLive
import com.dealblink.shared.core.data.model.resolvedTargetId
import com.dealblink.shared.core.error.UserFacingError
import com.dealblink.shared.core.location.GeoUtils
import com.dealblink.shared.firebase.repository.AddressRepository
import com.dealblink.shared.firebase.repository.AuthRepository
import com.dealblink.shared.firebase.repository.BookmarkRepository
import com.dealblink.shared.firebase.repository.OfferRepository
import com.dealblink.shared.firebase.repository.ShopRepository
import com.dealblink.shared.ui.components.AppErrorState
import com.dealblink.shared.ui.components.DealCardSkeleton
import com.dealblink.shared.ui.components.ShopCardSkeleton
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BookmarksScreen(
    onSignIn: () -> Unit,
    onExploreDeals: () -> Unit,
    onNavigateToShopDetail: (shopId: String, offerId: String?) -> Unit,
    viewModel: BookmarksViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    var selectedTab by remember { mutableIntStateOf(0) }
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current

    LaunchedEffect(uiState.undoEvent) {
        val undo = uiState.undoEvent ?: return@LaunchedEffect
        val result = snackbarHostState.showSnackbar(
            message = undo.message,
            actionLabel = "Undo",
            duration = SnackbarDuration.Short
        )
        viewModel.clearUndoEvent()
        if (result == SnackbarResult.ActionPerformed) {
            viewModel.undoLastRemoval(undo)
        }
    }

    LaunchedEffect(uiState.snackbarMessage) {
        val msg = uiState.snackbarMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(message = msg, duration = SnackbarDuration.Short)
        viewModel.clearSnackbar()
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Saved", fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false) },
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
            if (!uiState.requiresSignIn) {
                TabRow(
                    selectedTabIndex = selectedTab,
                    containerColor = MaterialTheme.colorScheme.surface
                ) {
                    Tab(
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0 },
                        text = {
                            Text(
                                text = "Shops (${uiState.bookmarkedShops.size})",
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    )
                    Tab(
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 },
                        text = {
                            Text(
                                text = "Deals (${uiState.bookmarkedOffers.size})",
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    )
                }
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
                            items(3) {
                                if (selectedTab == 0) ShopCardSkeleton() else DealCardSkeleton()
                            }
                        }
                    }

                    uiState.requiresSignIn -> {
                        Column(
                            modifier = Modifier
                                .align(Alignment.Center)
                                .padding(28.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                Icons.Default.Bookmark,
                                contentDescription = null,
                                modifier = Modifier.size(56.dp),
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.height(14.dp))
                            Text(
                                text = "Sign in to save shops & deals",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "Keep your favorite local stores and flash deals synced across your devices.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(18.dp))
                            Button(onClick = onSignIn) {
                                Text("Sign in", maxLines = 1, softWrap = false)
                            }
                        }
                    }

                    uiState.errorMessage != null &&
                        uiState.bookmarkedShops.isEmpty() &&
                        uiState.bookmarkedOffers.isEmpty() -> {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            AppErrorState(
                                title = "Saved items unavailable",
                                message = uiState.errorMessage ?: "We couldn't load your saved items.",
                                onRetry = { viewModel.loadBookmarks() }
                            )
                        }
                    }

                    selectedTab == 0 -> {
                        if (uiState.bookmarkedShops.isEmpty()) {
                            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                CustomerEmptyState(
                                    icon = Icons.Outlined.BookmarkBorder,
                                    title = "No saved shops yet",
                                    message = "Tap the bookmark icon on any shop to quickly revisit its latest offers and hours.",
                                    actionLabel = "Explore nearby deals",
                                    onAction = onExploreDeals
                                )
                            }
                        } else {
                            LazyColumn(
                                modifier = Modifier.fillMaxSize(),
                                contentPadding = PaddingValues(16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                items(uiState.bookmarkedShops, key = { it.shop.id }) { item ->
                                    ShopDiscoveryCard(
                                        shop = item.shop,
                                        offers = item.offers,
                                        distanceKm = item.distanceKm,
                                        isBookmarked = true,
                                        onBookmarkClick = { viewModel.removeShopBookmark(item) },
                                        onClick = { onNavigateToShopDetail(item.shop.id, null) }
                                    )
                                }
                            }
                        }
                    }

                    else -> {
                        if (uiState.bookmarkedOffers.isEmpty()) {
                            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                CustomerEmptyState(
                                    icon = Icons.Outlined.LocalOffer,
                                    title = "No saved deals yet",
                                    message = "Save flash sales and in-store discounts so you never miss them when visiting.",
                                    actionLabel = "Browse deals",
                                    onAction = onExploreDeals
                                )
                            }
                        } else {
                            LazyColumn(
                                modifier = Modifier.fillMaxSize(),
                                contentPadding = PaddingValues(16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                items(uiState.bookmarkedOffers, key = { it.offer.id }) { item ->
                                    OfferDiscoveryCard(
                                        offer = item.offer,
                                        shopName = item.shop.name,
                                        distanceKm = item.distanceKm,
                                        isBookmarked = true,
                                        onBookmarkClick = { viewModel.removeOfferBookmark(item) },
                                        onShareClick = {
                                            CustomerIntents.shareOffer(context, item.offer, item.shop.name, item.shop)
                                        },
                                        onClick = { onNavigateToShopDetail(item.shop.id, item.offer.id) }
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

data class UndoBookmarkEvent(
    val message: String,
    val type: BookmarkType,
    val itemId: String,
    val shopId: String,
    val shopItem: BookmarkedShopUi? = null,
    val offerItem: BookmarkedOfferUi? = null
)

data class BookmarksUiState(
    val isLoading: Boolean = true,
    val bookmarkedShops: List<BookmarkedShopUi> = emptyList(),
    val bookmarkedOffers: List<BookmarkedOfferUi> = emptyList(),
    val requiresSignIn: Boolean = false,
    val errorMessage: String? = null,
    val undoEvent: UndoBookmarkEvent? = null,
    val snackbarMessage: String? = null
)

data class BookmarkedShopUi(
    val shop: Shop,
    val offers: List<Offer>,
    val distanceKm: Double? = null
)

data class BookmarkedOfferUi(
    val offer: Offer,
    val shop: Shop,
    val distanceKm: Double? = null
)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class BookmarksViewModel @Inject constructor(
    private val authRepository: AuthRepository,
    private val bookmarkRepository: BookmarkRepository,
    private val shopRepository: ShopRepository,
    private val offerRepository: OfferRepository,
    private val addressRepository: AddressRepository,
    private val customerPreferences: CustomerPreferences
) : ViewModel() {

    private val _uiState = MutableStateFlow(BookmarksUiState())
    val uiState: StateFlow<BookmarksUiState> = _uiState.asStateFlow()

    private val refreshTrigger = MutableStateFlow(0)

    init {
        observeBookmarksReactively()
    }

    private fun observeBookmarksReactively() {
        viewModelScope.launch {
            combine(
                authRepository.currentUser,
                customerPreferences.selectedLocation,
                refreshTrigger
            ) { user, location, _ -> user to location }
                .flatMapLatest { (user, localLocation) ->
                    if (user == null) {
                        flowOf(BookmarkStreamEvent.SignedOut)
                    } else {
                        _uiState.update {
                            it.copy(
                                isLoading = it.bookmarkedShops.isEmpty() && it.bookmarkedOffers.isEmpty(),
                                requiresSignIn = false,
                                errorMessage = null
                            )
                        }
                        bookmarkRepository.observeBookmarksByCustomer(user.id)
                            .map<List<CustomerBookmark>, BookmarkStreamEvent> { list ->
                                BookmarkStreamEvent.Loaded(user.id, localLocation, list)
                            }
                            .catch { err ->
                                emit(BookmarkStreamEvent.Error(err))
                            }
                    }
                }
                .collect { event ->
                    when (event) {
                        BookmarkStreamEvent.SignedOut -> {
                            _uiState.update {
                                it.copy(
                                    isLoading = false,
                                    bookmarkedShops = emptyList(),
                                    bookmarkedOffers = emptyList(),
                                    requiresSignIn = true,
                                    errorMessage = null
                                )
                            }
                        }
                        is BookmarkStreamEvent.Error -> {
                            _uiState.update {
                                it.copy(
                                    isLoading = false,
                                    errorMessage = UserFacingError.from(
                                        event.throwable,
                                        "We couldn't load your saved items right now. Please try again."
                                    )
                                )
                            }
                        }
                        is BookmarkStreamEvent.Loaded -> {
                            hydrateBookmarks(
                                userId = event.userId,
                                localLocation = event.localLocation,
                                allBookmarks = event.bookmarks
                            )
                        }
                    }
                }
        }
    }

    fun loadBookmarks() {
        refreshTrigger.update { it + 1 }
    }

    private suspend fun hydrateBookmarks(
        userId: String,
        localLocation: Address?,
        allBookmarks: List<CustomerBookmark>
    ) {
        try {
            val activeLocation = localLocation ?: resolveFallbackAddress(userId)

            val shopBookmarks = allBookmarks
                .filter { it.bookmarkType == BookmarkType.SHOP }
                .sortedByDescending { it.createdAt }
            val offerBookmarks = allBookmarks
                .filter { it.bookmarkType == BookmarkType.OFFER }
                .sortedByDescending { it.createdAt }

            val shopIdsFromShopBookmarks = shopBookmarks
                .map { it.resolvedTargetId().ifBlank { it.shopId } }
                .filter { it.isNotBlank() }
                .distinct()
            val offerIds = offerBookmarks
                .map { it.resolvedTargetId() }
                .filter { it.isNotBlank() }
                .distinct()

            if (shopIdsFromShopBookmarks.isEmpty() && offerIds.isEmpty()) {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        bookmarkedShops = emptyList(),
                        bookmarkedOffers = emptyList(),
                        requiresSignIn = false,
                        errorMessage = null
                    )
                }
                return
            }

            val (savedOffers, activeOffers) = coroutineScope {
                val savedOffersDef = async {
                    if (offerIds.isNotEmpty()) {
                        offerRepository.getOffersByIds(offerIds).getOrElse { emptyList() }
                    } else emptyList()
                }
                val activeOffersDef = async {
                    if (shopIdsFromShopBookmarks.isNotEmpty()) {
                        offerRepository.getActiveOffers().getOrElse { emptyList() }.filter { it.isLive() }
                    } else emptyList()
                }
                savedOffersDef.await() to activeOffersDef.await()
            }

            val allShopIds = (shopIdsFromShopBookmarks +
                savedOffers.map { it.shopId } +
                offerBookmarks.map { it.shopId })
                .filter { it.isNotBlank() }
                .distinct()

            val shopsById = if (allShopIds.isNotEmpty()) {
                shopRepository.getShopsByIds(allShopIds).getOrElse { emptyList() }.associateBy { it.id }
            } else {
                emptyMap()
            }

            val activeOffersByShop = activeOffers.groupBy { it.shopId }
            val savedOffersById = savedOffers.associateBy { it.id }

            fun distanceFor(shop: Shop): Double? {
                if (activeLocation == null || !GeoUtils.isValidCoordinate(activeLocation.latitude, activeLocation.longitude)) {
                    return null
                }
                return GeoUtils.distanceBetweenKm(
                    activeLocation.latitude, activeLocation.longitude,
                    shop.address.latitude, shop.address.longitude
                ).takeIf { it < Double.MAX_VALUE }
            }

            val bookmarkedShops = shopIdsFromShopBookmarks.mapNotNull { shopId ->
                val shop = shopsById[shopId] ?: return@mapNotNull null
                BookmarkedShopUi(
                    shop = shop,
                    offers = activeOffersByShop[shop.id].orEmpty(),
                    distanceKm = distanceFor(shop)
                )
            }

            val bookmarkedOffers = offerIds.mapNotNull { offerId ->
                val offer = savedOffersById[offerId] ?: return@mapNotNull null
                val shop = shopsById[offer.shopId] ?: Shop(id = offer.shopId, name = "Local Shop")
                BookmarkedOfferUi(
                    offer = offer,
                    shop = shop,
                    distanceKm = distanceFor(shop)
                )
            }

            _uiState.update {
                it.copy(
                    isLoading = false,
                    bookmarkedShops = bookmarkedShops,
                    bookmarkedOffers = bookmarkedOffers,
                    requiresSignIn = false,
                    errorMessage = null
                )
            }
        } catch (e: Exception) {
            _uiState.update {
                it.copy(
                    isLoading = false,
                    errorMessage = UserFacingError.from(
                        e,
                        "We couldn't load your saved items right now. Please try again."
                    )
                )
            }
        }
    }

    fun removeShopBookmark(item: BookmarkedShopUi) {
        viewModelScope.launch {
            val user = authRepository.currentUser.first() ?: return@launch
            _uiState.update { state ->
                state.copy(
                    bookmarkedShops = state.bookmarkedShops.filterNot { it.shop.id == item.shop.id },
                    undoEvent = UndoBookmarkEvent(
                        message = "Removed ${item.shop.name}",
                        type = BookmarkType.SHOP,
                        itemId = item.shop.id,
                        shopId = item.shop.id,
                        shopItem = item
                    )
                )
            }
            bookmarkRepository.removeBookmark(user.id, item.shop.id)
                .onFailure { err ->
                    _uiState.update { state ->
                        val restored = if (state.bookmarkedShops.none { it.shop.id == item.shop.id }) {
                            listOf(item) + state.bookmarkedShops
                        } else state.bookmarkedShops
                        state.copy(
                            bookmarkedShops = restored,
                            undoEvent = null,
                            snackbarMessage = UserFacingError.from(err, "We couldn't update your saved shops right now.")
                        )
                    }
                }
        }
    }

    fun removeOfferBookmark(item: BookmarkedOfferUi) {
        viewModelScope.launch {
            val user = authRepository.currentUser.first() ?: return@launch
            _uiState.update { state ->
                state.copy(
                    bookmarkedOffers = state.bookmarkedOffers.filterNot { it.offer.id == item.offer.id },
                    undoEvent = UndoBookmarkEvent(
                        message = "Removed ${item.offer.title}",
                        type = BookmarkType.OFFER,
                        itemId = item.offer.id,
                        shopId = item.offer.shopId,
                        offerItem = item
                    )
                )
            }
            bookmarkRepository.toggleBookmark(
                userId = user.id,
                itemId = item.offer.id,
                type = BookmarkType.OFFER,
                shopId = item.offer.shopId
            ).onFailure { err ->
                _uiState.update { state ->
                    val restored = if (state.bookmarkedOffers.none { it.offer.id == item.offer.id }) {
                        listOf(item) + state.bookmarkedOffers
                    } else state.bookmarkedOffers
                    state.copy(
                        bookmarkedOffers = restored,
                        undoEvent = null,
                        snackbarMessage = UserFacingError.from(err, "We couldn't update your saved deals right now.")
                    )
                }
            }
        }
    }

    fun undoLastRemoval(event: UndoBookmarkEvent) {
        viewModelScope.launch {
            val user = authRepository.currentUser.first() ?: return@launch
            bookmarkRepository.toggleBookmark(
                userId = user.id,
                itemId = event.itemId,
                type = event.type,
                shopId = event.shopId
            ).onSuccess {
                _uiState.update { state ->
                    when (event.type) {
                        BookmarkType.SHOP -> {
                            val restored = event.shopItem
                            if (restored != null && state.bookmarkedShops.none { it.shop.id == restored.shop.id }) {
                                state.copy(bookmarkedShops = listOf(restored) + state.bookmarkedShops)
                            } else state
                        }
                        BookmarkType.OFFER -> {
                            val restored = event.offerItem
                            if (restored != null && state.bookmarkedOffers.none { it.offer.id == restored.offer.id }) {
                                state.copy(bookmarkedOffers = listOf(restored) + state.bookmarkedOffers)
                            } else state
                        }
                        BookmarkType.EVENT -> state
                    }
                }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(snackbarMessage = UserFacingError.from(err, "We couldn't restore that item right now."))
                }
            }
        }
    }

    fun clearUndoEvent() {
        _uiState.update { it.copy(undoEvent = null) }
    }

    fun clearSnackbar() {
        _uiState.update { it.copy(snackbarMessage = null) }
    }

    private suspend fun resolveFallbackAddress(userId: String): Address? {
        return addressRepository.getDefaultAddress(userId).getOrNull()?.let { saved ->
            Address(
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

    private sealed class BookmarkStreamEvent {
        data object SignedOut : BookmarkStreamEvent()
        data class Error(val throwable: Throwable) : BookmarkStreamEvent()
        data class Loaded(
            val userId: String,
            val localLocation: Address?,
            val bookmarks: List<CustomerBookmark>
        ) : BookmarkStreamEvent()
    }
}
