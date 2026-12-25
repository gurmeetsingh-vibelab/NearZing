package com.dealblink.customer.ui.screens.shop

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Directions
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.LocalOffer
import androidx.compose.material.icons.outlined.ShoppingBag
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.dealblink.customer.ui.components.CustomerEmptyState
import com.dealblink.customer.ui.components.CustomerIntents
import com.dealblink.customer.ui.components.EventDiscoveryCard
import com.dealblink.customer.ui.components.OfferDiscoveryCard
import com.dealblink.customer.ui.components.offerTag
import com.dealblink.shared.core.config.AppConfig
import com.dealblink.shared.core.data.model.Event
import com.dealblink.shared.core.data.model.Offer
import com.dealblink.shared.core.data.model.Product
import com.dealblink.shared.core.data.model.Shop
import com.dealblink.shared.core.data.model.allImageUrls
import com.dealblink.shared.core.data.model.formattedWeeklyHours
import com.dealblink.shared.core.data.model.hasValidCoordinates
import com.dealblink.shared.core.data.model.isEndingSoon
import com.dealblink.shared.core.data.model.isFlashSale
import com.dealblink.shared.core.data.model.openStatus
import com.dealblink.shared.ui.components.AppErrorState
import com.dealblink.shared.ui.components.DealCardSkeleton
import com.dealblink.shared.ui.components.DiscountBadge
import com.dealblink.shared.ui.components.DistanceBadge
import com.dealblink.shared.ui.components.FlashSaleCountdownBadge
import com.dealblink.shared.ui.components.NearZingAsyncImage
import com.dealblink.shared.ui.components.PriceTag
import com.dealblink.shared.ui.components.ShopCardSkeleton
import com.dealblink.shared.ui.components.ShopStatusPill
import com.dealblink.shared.ui.components.SwipeableImageGallery
import com.dealblink.shared.ui.components.isCompactWidth
import com.dealblink.shared.ui.theme.NearZingTheme
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ShopDetailScreen(
    shopId: String,
    initialTab: Int = 0,
    highlightOfferId: String? = null,
    highlightProductId: String? = null,
    highlightEventId: String? = null,
    onNavigateBack: () -> Unit,
    onSignIn: () -> Unit,
    viewModel: ShopDetailViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    var selectedProduct by remember { mutableStateOf<Product?>(null) }
    var selectedOffer by remember { mutableStateOf<Offer?>(null) }
    var selectedEvent by remember { mutableStateOf<Event?>(null) }
    var deepLinkHandled by remember(shopId, highlightOfferId, highlightProductId, highlightEventId) {
        mutableStateOf(false)
    }
    var selectedTab by remember(shopId, initialTab) { mutableIntStateOf(initialTab.coerceIn(0, 2)) }
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current
    val compact = isCompactWidth()

    LaunchedEffect(shopId) {
        viewModel.loadShopDetails(shopId)
    }

    // Auto-open highlighted Offer / Product / Event once loaded
    LaunchedEffect(uiState.isLoading, uiState.offers, uiState.products, uiState.events) {
        if (!uiState.isLoading && !deepLinkHandled) {
            if (!highlightOfferId.isNullOrBlank()) {
                val found = uiState.offers.firstOrNull { it.id == highlightOfferId }
                if (found != null) {
                    selectedTab = 0
                    selectedOffer = found
                    deepLinkHandled = true
                }
            } else if (!highlightProductId.isNullOrBlank()) {
                val found = uiState.products.firstOrNull { it.id == highlightProductId }
                if (found != null) {
                    selectedTab = 1
                    selectedProduct = found
                    deepLinkHandled = true
                }
            } else if (!highlightEventId.isNullOrBlank()) {
                val found = uiState.events.firstOrNull { it.id == highlightEventId }
                if (found != null) {
                    selectedTab = 0
                    selectedEvent = found
                    deepLinkHandled = true
                }
            }
        }
    }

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
            onSignIn()
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        bottomBar = {
            uiState.shop?.let { shop ->
                val hasPhone = shop.contactInfo.phone.isNotBlank()
                val hasWhatsApp = shop.whatsappNumber.isNotBlank()
                val hasCoords = shop.hasValidCoordinates()
                if (hasPhone || hasWhatsApp || hasCoords) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shadowElevation = 12.dp,
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .navigationBarsPadding()
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (hasPhone) {
                                OutlinedButton(
                                    onClick = { CustomerIntents.dialPhone(context, shop.contactInfo.phone) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(44.dp),
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary)
                                ) {
                                    Icon(
                                        Icons.Default.Call,
                                        contentDescription = null,
                                        modifier = Modifier.size(17.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = if (compact) "Call" else "Call Shop",
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            if (hasWhatsApp) {
                                Surface(
                                    onClick = {
                                        CustomerIntents.openWhatsApp(
                                            context,
                                            shop.whatsappNumber,
                                            "Hi ${shop.name}, I saw your deals on ${AppConfig.APP_BRAND_NAME}!"
                                        )
                                    },
                                    modifier = Modifier.size(44.dp),
                                    shape = RoundedCornerShape(12.dp),
                                    color = NearZingTheme.colors.liveGreenContainer,
                                    border = BorderStroke(1.dp, NearZingTheme.colors.liveGreen.copy(alpha = 0.4f))
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            Icons.AutoMirrored.Filled.Chat,
                                            contentDescription = "WhatsApp",
                                            tint = NearZingTheme.colors.onLiveGreenContainer,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                            }
                            if (hasCoords) {
                                Button(
                                    onClick = {
                                        CustomerIntents.openDirections(
                                            context,
                                            shop.address.latitude,
                                            shop.address.longitude,
                                            shop.name
                                        )
                                    },
                                    modifier = Modifier
                                        .weight(1.35f)
                                        .height(44.dp),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Icon(
                                        Icons.Default.Directions,
                                        contentDescription = null,
                                        modifier = Modifier.size(17.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = if (compact) "Directions" else "Get Directions",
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
        },
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0)
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = paddingValues.calculateBottomPadding())
                .consumeWindowInsets(paddingValues)
        ) {
            when {
                uiState.isLoading && uiState.shop == null -> {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .statusBarsPadding(),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        item { ShopCardSkeleton() }
                        items(2) { DealCardSkeleton() }
                    }
                }
                uiState.errorMessage != null && uiState.shop == null -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .statusBarsPadding(),
                        contentAlignment = Alignment.Center
                    ) {
                        AppErrorState(
                            title = "Shop details unavailable",
                            message = uiState.errorMessage ?: "We couldn't load this shop.",
                            onRetry = { viewModel.loadShopDetails(shopId) }
                        )
                    }
                }
                else -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(bottom = 24.dp)
                    ) {
                        item {
                            ShopBannerHeader(
                                shop = uiState.shop,
                                distanceKm = uiState.distanceKm
                            )
                        }

                        item {
                            Column(modifier = Modifier.background(MaterialTheme.colorScheme.surface)) {
                                TabRow(
                                    selectedTabIndex = selectedTab,
                                    containerColor = MaterialTheme.colorScheme.surface,
                                    contentColor = MaterialTheme.colorScheme.primary,
                                    divider = {},
                                    indicator = { tabPositions ->
                                        TabRowDefaults.SecondaryIndicator(
                                            modifier = Modifier
                                                .tabIndicatorOffset(tabPositions[selectedTab])
                                                .height(3.dp),
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                ) {
                                    val tabs = listOf(
                                        "Deals (${uiState.offers.size + uiState.events.size})",
                                        "Products (${uiState.products.size})",
                                        "About"
                                    )
                                    tabs.forEachIndexed { index, label ->
                                        Tab(
                                            selected = selectedTab == index,
                                            onClick = { selectedTab = index },
                                            selectedContentColor = MaterialTheme.colorScheme.primary,
                                            unselectedContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                            text = {
                                                Text(
                                                    text = label,
                                                    style = if (compact) MaterialTheme.typography.labelSmall else MaterialTheme.typography.labelLarge,
                                                    fontWeight = if (selectedTab == index) FontWeight.Bold else FontWeight.Medium,
                                                    maxLines = 1,
                                                    softWrap = false,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        )
                                    }
                                }
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            }
                        }

                        when (selectedTab) {
                            0 -> offersSection(
                                shop = uiState.shop,
                                offers = uiState.offers,
                                events = uiState.events,
                                bookmarkedOfferIds = uiState.bookmarkedOfferIds,
                                onOfferClick = { selectedOffer = it },
                                onEventClick = { selectedEvent = it },
                                onBookmarkOffer = { viewModel.toggleOfferBookmark(it) },
                                onShareOffer = { offer ->
                                    CustomerIntents.shareOffer(context, offer, uiState.shop?.name.orEmpty(), uiState.shop)
                                },
                                onShareEvent = { event ->
                                    CustomerIntents.shareEvent(context, event, uiState.shop?.name.orEmpty())
                                }
                            )
                            1 -> productsSection(
                                products = uiState.products,
                                productOffers = uiState.productOffers,
                                onProductClick = { selectedProduct = it }
                            )
                            2 -> overviewSection(
                                shop = uiState.shop,
                                onDirectionsClick = { shop ->
                                    CustomerIntents.openDirections(
                                        context,
                                        shop.address.latitude,
                                        shop.address.longitude,
                                        shop.name
                                    )
                                },
                                onCallClick = { phone -> CustomerIntents.dialPhone(context, phone) },
                                onWebsiteClick = { url -> CustomerIntents.openUrl(context, url) },
                                onWhatsAppClick = { wa, name ->
                                    CustomerIntents.openWhatsApp(context, wa, "Hi $name, I found your shop on ${AppConfig.APP_BRAND_NAME}!")
                                }
                            )
                        }
                    }
                }
            }

            // Overlaid top bar buttons (theme-aware contrast in Light & Dark)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    onClick = onNavigateBack,
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.90f),
                    shadowElevation = 3.dp,
                    modifier = Modifier.size(40.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    uiState.shop?.let { shop ->
                        Surface(
                            onClick = { CustomerIntents.shareShop(context, shop) },
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.90f),
                            shadowElevation = 3.dp,
                            modifier = Modifier.size(40.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    Icons.Default.Share,
                                    contentDescription = "Share shop",
                                    tint = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }

                        Surface(
                            onClick = { viewModel.toggleBookmark(shop.id) },
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.90f),
                            shadowElevation = 3.dp,
                            modifier = Modifier.size(40.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = if (uiState.isBookmarked) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                                    contentDescription = if (uiState.isBookmarked) "Remove bookmark" else "Save shop",
                                    tint = if (uiState.isBookmarked) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        selectedProduct?.let { product ->
            ProductDetailBottomSheet(
                product = product,
                shopName = uiState.shop?.name.orEmpty(),
                applicableOffers = uiState.productOffers[product.id].orEmpty(),
                onShare = { CustomerIntents.shareProduct(context, product, uiState.shop?.name.orEmpty()) },
                onDismiss = { selectedProduct = null }
            )
        }

        selectedOffer?.let { offer ->
            OfferDetailBottomSheet(
                offer = offer,
                shop = uiState.shop,
                isBookmarked = offer.id in uiState.bookmarkedOfferIds,
                onToggleBookmark = { viewModel.toggleOfferBookmark(offer) },
                onShare = { CustomerIntents.shareOffer(context, offer, uiState.shop?.name.orEmpty(), uiState.shop) },
                onDirections = {
                    uiState.shop?.let { shop ->
                        CustomerIntents.openDirections(context, shop.address.latitude, shop.address.longitude, shop.name)
                    }
                },
                onDismiss = { selectedOffer = null }
            )
        }

        selectedEvent?.let { event ->
            EventDetailBottomSheet(
                event = event,
                shop = uiState.shop,
                onShare = { CustomerIntents.shareEvent(context, event, uiState.shop?.name.orEmpty()) },
                onDirections = {
                    uiState.shop?.let { shop ->
                        CustomerIntents.openDirections(context, shop.address.latitude, shop.address.longitude, shop.name)
                    }
                },
                onDismiss = { selectedEvent = null }
            )
        }
    }
}

@Composable
private fun ShopBannerHeader(shop: Shop?, distanceKm: Double?) {
    val dealColors = NearZingTheme.colors
    val openStatus = remember(shop) { shop?.openStatus() }

    Column {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(216.dp)
        ) {
            NearZingAsyncImage(
                imageUrl = shop?.bannerUrl?.ifBlank { shop.logoUrl },
                contentDescription = shop?.name,
                modifier = Modifier.fillMaxSize(),
                shape = RoundedCornerShape(0.dp),
                fallbackIcon = Icons.Outlined.Storefront
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colorStops = arrayOf(
                                0.0f to Color.Black.copy(alpha = 0.42f),
                                0.45f to Color.Transparent,
                                1.0f to Color.Black.copy(alpha = 0.55f)
                            )
                        )
                    )
            )
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surface)
                .padding(horizontal = 16.dp, vertical = 16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top
            ) {
                if (shop != null && shop.logoUrl.isNotBlank()) {
                    NearZingAsyncImage(
                        imageUrl = shop.logoUrl,
                        contentDescription = "${shop.name} logo",
                        modifier = Modifier.size(52.dp),
                        shape = RoundedCornerShape(14.dp),
                        fallbackIcon = Icons.Outlined.Storefront
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = shop?.name ?: "Loading...",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = listOfNotNull(
                            shop?.category?.name,
                            shop?.subcategory?.takeIf { it.isNotBlank() }
                        ).joinToString(" · "),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
                if (shop != null && shop.rating > 0) {
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(horizontalAlignment = Alignment.End) {
                        Surface(color = dealColors.liveGreenContainer, shape = RoundedCornerShape(10.dp)) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Default.Star, contentDescription = null, modifier = Modifier.size(14.dp), tint = dealColors.liveGreen)
                                Spacer(modifier = Modifier.width(3.dp))
                                Text(
                                    text = String.format(Locale.getDefault(), "%.1f", shop.rating),
                                    color = dealColors.onLiveGreenContainer,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                        if (shop.reviewCount > 0) {
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "${shop.reviewCount} reviews",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // Mall/floor + formatted address
            val venue = listOfNotNull(
                shop?.mallName?.takeIf { it.isNotBlank() },
                shop?.floorOrUnit?.takeIf { it.isNotBlank() },
                shop?.address?.formattedAddress?.takeIf { it.isNotBlank() }
            ).joinToString(" · ")
            if (venue.isNotBlank()) {
                Spacer(modifier = Modifier.height(10.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Default.LocationOn,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = venue,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.bodySmall,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                openStatus?.let { status ->
                    ShopStatusPill(openStatus = status)
                    if (status.detail.isNotBlank() && !status.isTemporarilyClosed) {
                        Text(
                            text = status.detail,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                if (distanceKm != null && distanceKm < Double.MAX_VALUE) {
                    DistanceBadge(distanceKm = distanceKm)
                }
            }
        }
    }
}

private fun LazyListScope.offersSection(
    shop: Shop?,
    offers: List<Offer>,
    events: List<Event>,
    bookmarkedOfferIds: Set<String>,
    onOfferClick: (Offer) -> Unit,
    onEventClick: (Event) -> Unit,
    onBookmarkOffer: (Offer) -> Unit,
    onShareOffer: (Offer) -> Unit,
    onShareEvent: (Event) -> Unit
) {
    if (offers.isEmpty() && events.isEmpty()) {
        item {
            CustomerEmptyState(
                icon = Icons.Outlined.LocalOffer,
                title = "No live deals right now",
                message = "Check back soon or save this shop to keep an eye on upcoming offers."
            )
        }
    } else {
        item {
            Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)) {
                Text(
                    text = "Live deals & events",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "Available in-store when you visit ${shop?.name ?: "this shop"}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        items(offers, key = { "offer_${it.id}" }) { offer ->
            OfferDiscoveryCard(
                offer = offer,
                shopName = shop?.name.orEmpty(),
                distanceKm = null,
                isBookmarked = offer.id in bookmarkedOfferIds,
                onBookmarkClick = { onBookmarkOffer(offer) },
                onShareClick = { onShareOffer(offer) },
                onClick = { onOfferClick(offer) },
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
            )
        }
        items(events, key = { "event_${it.id}" }) { event ->
            EventDiscoveryCard(
                event = event,
                shopName = shop?.name.orEmpty(),
                distanceKm = null,
                onShareClick = { onShareEvent(event) },
                onClick = { onEventClick(event) },
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
            )
        }
    }
}

private fun LazyListScope.productsSection(
    products: List<Product>,
    productOffers: Map<String, List<Offer>>,
    onProductClick: (Product) -> Unit
) {
    if (products.isEmpty()) {
        item {
            CustomerEmptyState(
                icon = Icons.Outlined.ShoppingBag,
                title = "No products listed yet",
                message = "Visit the store or check the Deals tab for current in-store offers."
            )
        }
    } else {
        val categories = products.groupBy { it.category.ifBlank { "Featured Products" } }
        categories.forEach { (category, productList) ->
            item(key = "cat_$category") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.background)
                        .padding(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 8.dp)
                ) {
                    Text(
                        text = category,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "${productList.size} ${if (productList.size == 1) "item" else "items"}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            itemsIndexed(productList, key = { _, p -> "prod_${p.id}" }) { index, product ->
                VisualProductItem(
                    product = product,
                    offers = productOffers[product.id].orEmpty(),
                    onClick = { onProductClick(product) }
                )
                if (index < productList.lastIndex) {
                    HorizontalDivider(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        color = MaterialTheme.colorScheme.outlineVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun VisualProductItem(
    product: Product,
    offers: List<Offer>,
    onClick: () -> Unit
) {
    Surface(color = MaterialTheme.colorScheme.surface) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onClick)
                .padding(horizontal = 16.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
        ) {
            Column(modifier = Modifier.weight(1f).padding(end = 14.dp)) {
                Text(
                    text = product.name,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                if (product.description.isNotBlank()) {
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = product.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                PriceTag(
                    price = product.price,
                    originalPrice = product.originalPrice,
                    compact = true
                )
                if (offers.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer,
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Text(
                            text = offerTag(offers.first()),
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            SwipeableImageGallery(
                imageUrls = product.imageUrls,
                contentDescription = product.name,
                modifier = Modifier.size(96.dp),
                cornerRadius = 12.dp,
                compact = true
            )
        }
    }
}

private fun LazyListScope.overviewSection(
    shop: Shop?,
    onDirectionsClick: (Shop) -> Unit,
    onCallClick: (String) -> Unit,
    onWebsiteClick: (String) -> Unit,
    onWhatsAppClick: (String, String) -> Unit
) {
    if (shop == null) return
    item(key = "about_shop") {
        val todayName = remember {
            when (Calendar.getInstance().get(Calendar.DAY_OF_WEEK)) {
                Calendar.MONDAY -> "Monday"
                Calendar.TUESDAY -> "Tuesday"
                Calendar.WEDNESDAY -> "Wednesday"
                Calendar.THURSDAY -> "Thursday"
                Calendar.FRIDAY -> "Friday"
                Calendar.SATURDAY -> "Saturday"
                else -> "Sunday"
            }
        }
        val weeklyHours = remember(shop) { shop.formattedWeeklyHours() }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surface)
                .padding(horizontal = 16.dp, vertical = 20.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            Column {
                Text(
                    text = "About this shop",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = shop.description.ifBlank { "No description provided yet." },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            // Address & Mall
            Column {
                Text(
                    text = "Location",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(8.dp))
                Surface(
                    onClick = { if (shop.hasValidCoordinates()) onDirectionsClick(shop) },
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Default.LocationOn,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            if (shop.mallName.isNotBlank()) {
                                val mallLine = listOf(shop.mallName, shop.floorOrUnit)
                                    .filter { it.isNotBlank() }
                                    .joinToString(" · ")
                                Text(
                                    text = mallLine,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            Text(
                                text = shop.address.formattedAddress.ifBlank {
                                    listOf(shop.address.street, shop.address.city, shop.address.state)
                                        .filter { it.isNotBlank() }
                                        .joinToString(", ")
                                        .ifBlank { "Address not listed" }
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (shop.hasValidCoordinates()) {
                            Icon(
                                Icons.Default.Directions,
                                contentDescription = "Directions",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }

            // Full 7-day weekly hours table
            if (shop.businessHours.isNotEmpty() || shop.temporarilyClosed) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Column {
                    Text(
                        text = "Store hours",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    if (shop.temporarilyClosed) {
                        Text(
                            text = "This shop is currently marked as temporarily closed.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.error,
                            fontWeight = FontWeight.Medium
                        )
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            weeklyHours.forEach { (day, hoursText) ->
                                val isToday = day.equals(todayName, ignoreCase = true)
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(
                                            if (isToday) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                                            else Color.Transparent,
                                            RoundedCornerShape(8.dp)
                                        )
                                        .padding(horizontal = 10.dp, vertical = 6.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = if (isToday) "$day (Today)" else day,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = if (isToday) FontWeight.Bold else FontWeight.Normal,
                                        color = if (isToday) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = hoursText,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = if (isToday) FontWeight.Bold else FontWeight.Normal,
                                        color = if (hoursText.equals("Closed", ignoreCase = true)) {
                                            MaterialTheme.colorScheme.error
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Contact Info
            val hasContact = shop.contactInfo.phone.isNotBlank() ||
                shop.contactInfo.email.isNotBlank() ||
                shop.contactInfo.website.isNotBlank() ||
                shop.whatsappNumber.isNotBlank()
            if (hasContact) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Contact",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    if (shop.contactInfo.phone.isNotBlank()) {
                        ContactRow(Icons.Default.Call, shop.contactInfo.phone) {
                            onCallClick(shop.contactInfo.phone)
                        }
                    }
                    if (shop.whatsappNumber.isNotBlank()) {
                        ContactRow(Icons.AutoMirrored.Filled.Chat, "WhatsApp: ${shop.whatsappNumber}") {
                            onWhatsAppClick(shop.whatsappNumber, shop.name)
                        }
                    }
                    if (shop.contactInfo.website.isNotBlank()) {
                        ContactRow(Icons.Default.Language, shop.contactInfo.website) {
                            onWebsiteClick(shop.contactInfo.website)
                        }
                    }
                    if (shop.contactInfo.email.isNotBlank()) {
                        ContactRow(Icons.Default.Email, shop.contactInfo.email, onClick = null)
                    }
                }
            }
        }
    }
}

@Composable
private fun ContactRow(
    icon: ImageVector,
    label: String,
    onClick: (() -> Unit)?
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp), tint = MaterialTheme.colorScheme.primary)
        Spacer(modifier = Modifier.width(10.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = if (onClick != null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

// ─────────────────── Detail Bottom Sheets ───────────────────

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun OfferDetailBottomSheet(
    offer: Offer,
    shop: Shop?,
    isBookmarked: Boolean,
    onToggleBookmark: () -> Unit,
    onShare: () -> Unit,
    onDirections: () -> Unit,
    onDismiss: () -> Unit
) {
    val mediaUrls = remember(offer) { offer.allImageUrls() }
    val dateFormat = remember { SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault()) }

    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = MaterialTheme.colorScheme.surface) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
        ) {
            if (mediaUrls.isNotEmpty()) {
                SwipeableImageGallery(
                    imageUrls = mediaUrls,
                    contentDescription = offer.title,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(220.dp),
                    cornerRadius = 16.dp
                )
                Spacer(modifier = Modifier.height(14.dp))
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                DiscountBadge(text = offerTag(offer), isFlashSale = offer.isFlashSale())
                if (offer.isFlashSale() || offer.isEndingSoon()) {
                    FlashSaleCountdownBadge(offer = offer)
                }
            }
            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = offer.title,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "${offer.offerType.displayName()}${shop?.name?.takeIf { it.isNotBlank() }?.let { " · $it" }.orEmpty()}",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary
            )
            if (offer.description.isNotBlank()) {
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = offer.description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(modifier = Modifier.height(14.dp))
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                shape = RoundedCornerShape(12.dp)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Valid: ${dateFormat.format(Date(offer.startDate))} – ${dateFormat.format(Date(offer.endDate))}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    if (offer.minimumPurchase > 0) {
                        Text(
                            text = "Minimum purchase: ₹${offer.minimumPurchase.toInt()}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (offer.eventTime.isNotBlank()) {
                        Text(
                            text = "Time: ${offer.eventTime}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (offer.eventLocation.isNotBlank()) {
                        Text(
                            text = "Venue: ${offer.eventLocation}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
            if (offer.termsAndConditions.isNotBlank()) {
                Spacer(modifier = Modifier.height(14.dp))
                Text(
                    text = "Terms & Conditions",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = offer.termsAndConditions,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(modifier = Modifier.height(18.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(
                    onClick = onToggleBookmark,
                    modifier = Modifier.weight(1f).height(46.dp),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(
                        if (isBookmarked) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (isBookmarked) "Saved" else "Save Deal")
                }
                OutlinedButton(
                    onClick = onShare,
                    modifier = Modifier.weight(1f).height(46.dp),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Share")
                }
            }
            if (shop?.hasValidCoordinates() == true) {
                Spacer(modifier = Modifier.height(10.dp))
                Button(
                    onClick = onDirections,
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Default.Directions, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Get Directions to Shop", fontWeight = FontWeight.SemiBold)
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EventDetailBottomSheet(
    event: Event,
    shop: Shop?,
    onShare: () -> Unit,
    onDirections: () -> Unit,
    onDismiss: () -> Unit
) {
    val mediaUrls = remember(event) {
        (listOf(event.bannerUrl, event.imageUrl) + event.imageUrls)
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .distinct()
    }
    val dateFormat = remember { SimpleDateFormat("dd MMM yyyy", Locale.getDefault()) }

    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = MaterialTheme.colorScheme.surface) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
        ) {
            if (mediaUrls.isNotEmpty()) {
                SwipeableImageGallery(
                    imageUrls = mediaUrls,
                    contentDescription = event.title,
                    modifier = Modifier.fillMaxWidth().height(220.dp),
                    cornerRadius = 16.dp
                )
                Spacer(modifier = Modifier.height(14.dp))
            }
            Text(
                text = event.title,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            if (event.description.isNotBlank()) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = event.description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(modifier = Modifier.height(14.dp))
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                shape = RoundedCornerShape(12.dp)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "${dateFormat.format(Date(event.startDate))} – ${dateFormat.format(Date(event.endDate))}",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    if (event.location.isNotBlank()) {
                        Text(
                            text = "Venue: ${event.location}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(18.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(
                    onClick = onShare,
                    modifier = Modifier.weight(1f).height(48.dp),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Share Event")
                }
                if (shop?.hasValidCoordinates() == true) {
                    Button(
                        onClick = onDirections,
                        modifier = Modifier.weight(1f).height(48.dp),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Default.Directions, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Directions")
                    }
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ProductDetailBottomSheet(
    product: Product,
    shopName: String,
    applicableOffers: List<Offer>,
    onShare: () -> Unit,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = MaterialTheme.colorScheme.surface) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
        ) {
            if (product.imageUrls.isNotEmpty()) {
                SwipeableImageGallery(
                    imageUrls = product.imageUrls,
                    contentDescription = product.name,
                    modifier = Modifier.fillMaxWidth().height(230.dp),
                    cornerRadius = 16.dp,
                    compact = false
                )
                Spacer(modifier = Modifier.height(14.dp))
            }
            Text(
                text = product.name,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            if (shopName.isNotBlank()) {
                Text(
                    text = "Available in-store at $shopName",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            if (product.description.isNotBlank()) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = product.description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Spacer(modifier = Modifier.height(16.dp))
            PriceTag(price = product.price, originalPrice = product.originalPrice)

            if (applicableOffers.isNotEmpty()) {
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = "Applicable in-store deals",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(6.dp))
                applicableOffers.forEach { offer ->
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Default.CheckCircle,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "${offerTag(offer)} — ${offer.title}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(
                    onClick = onShare,
                    modifier = Modifier.weight(1f).height(48.dp),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Share")
                }
                Button(
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f).height(48.dp),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("Close", fontWeight = FontWeight.SemiBold)
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}
