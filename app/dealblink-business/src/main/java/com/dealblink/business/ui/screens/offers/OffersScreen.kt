@file:OptIn(ExperimentalMaterial3Api::class)

package com.dealblink.business.ui.screens.offers

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.LocalOffer
import androidx.compose.material.icons.filled.PauseCircle
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dealblink.business.ui.components.AppErrorCard
import com.dealblink.business.ui.components.BusinessPullToRefreshBox
import com.dealblink.business.ui.components.SingleLinePlaceholder
import com.dealblink.business.ui.components.businessTextFieldColors
import com.dealblink.shared.core.data.model.Offer
import com.dealblink.shared.core.data.model.OfferStatus
import com.dealblink.shared.core.data.model.OfferType
import com.dealblink.shared.core.data.model.allImageUrls
import com.dealblink.shared.core.data.model.audienceLabel
import com.dealblink.shared.core.data.model.discountBadgeText
import com.dealblink.shared.core.data.model.isFlashSale
import com.dealblink.shared.core.data.model.status
import com.dealblink.shared.core.error.userFacingMessage
import com.dealblink.shared.core.format.CurrencyFormatter
import com.dealblink.shared.firebase.repository.AuthRepository
import com.dealblink.shared.firebase.repository.OfferRepository
import com.dealblink.shared.firebase.repository.ShopRepository
import com.dealblink.shared.ui.components.AppEmptyState
import com.dealblink.shared.ui.components.ConfirmDestructiveDialog
import com.dealblink.shared.ui.components.DealCardSkeleton
import com.dealblink.shared.ui.components.DiscountBadge
import com.dealblink.shared.ui.components.FlashSaleCountdownBadge
import com.dealblink.shared.ui.components.OfferStatusBadge
import com.dealblink.shared.ui.components.SwipeableImageGallery
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import javax.inject.Inject

enum class OfferFilterTab(val label: String) {
    ALL("All"),
    LIVE("Live"),
    FLASH_SALES("Flash Sales"),
    EVENTS("Events"),
    SCHEDULED("Scheduled"),
    PAUSED("Paused"),
    EXPIRED("Expired")
}

@Composable
fun OffersScreen(
    onNavigateBack: (() -> Unit)? = null,
    onNavigateToCreateShop: () -> Unit = {},
    onNavigateToAddOffer: (OfferType?) -> Unit,
    onNavigateToEditOffer: (String) -> Unit,
    viewModel: OffersViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    var selectedFilter by remember { mutableStateOf(OfferFilterTab.ALL) }
    var searchQuery by remember { mutableStateOf("") }
    var selectedOffer by remember { mutableStateOf<Offer?>(null) }
    var pendingDeleteOffer by remember { mutableStateOf<Offer?>(null) }

    val filteredOffers = remember(uiState.offers, selectedFilter, searchQuery) {
        val now = System.currentTimeMillis()
        val q = searchQuery.trim().lowercase(Locale.ROOT)
        uiState.offers.filter { offer ->
            val matchesFilter = when (selectedFilter) {
                OfferFilterTab.ALL -> true
                OfferFilterTab.LIVE -> offer.status(now) == OfferStatus.LIVE
                OfferFilterTab.FLASH_SALES -> offer.offerType == OfferType.FLASH_SALE
                OfferFilterTab.EVENTS -> offer.offerType == OfferType.SPECIAL_EVENT
                OfferFilterTab.SCHEDULED -> offer.status(now) == OfferStatus.UPCOMING
                OfferFilterTab.PAUSED -> offer.status(now) == OfferStatus.PAUSED
                OfferFilterTab.EXPIRED -> offer.status(now) == OfferStatus.EXPIRED
            }
            val matchesQuery = q.isBlank() ||
                offer.title.lowercase(Locale.ROOT).contains(q) ||
                offer.description.lowercase(Locale.ROOT).contains(q) ||
                offer.offerType.displayName().lowercase(Locale.ROOT).contains(q)
            matchesFilter && matchesQuery
        }.sortedWith(
            compareBy<Offer> {
                when (it.status(now)) {
                    OfferStatus.LIVE -> 0
                    OfferStatus.UPCOMING -> 1
                    OfferStatus.PAUSED -> 2
                    OfferStatus.EXPIRED -> 3
                }
            }.thenByDescending { it.updatedAt }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "Promotions",
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${uiState.offers.size} total promotions",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                },
                navigationIcon = {
                    if (onNavigateBack != null) {
                        IconButton(onClick = onNavigateBack) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        },
        floatingActionButton = {
            if (!uiState.isMissingShop) {
                FloatingActionButton(
                    onClick = {
                        val defaultType = when (selectedFilter) {
                            OfferFilterTab.FLASH_SALES -> OfferType.FLASH_SALE
                            OfferFilterTab.EVENTS -> OfferType.SPECIAL_EVENT
                            else -> null
                        }
                        onNavigateToAddOffer(defaultType)
                    },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ) {
                    Icon(Icons.Default.Add, contentDescription = "Create promotion")
                }
            }
        },
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0)
    ) { paddingValues ->
        BusinessPullToRefreshBox(
            isRefreshing = uiState.isRefreshing,
            onRefresh = viewModel::refresh,
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Search & Filter Bar
                if (uiState.offers.isNotEmpty() || searchQuery.isNotBlank()) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { SingleLinePlaceholder("Search offers, flash sales, events…") },
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                        trailingIcon = {
                            if (searchQuery.isNotEmpty()) {
                                IconButton(onClick = { searchQuery = "" }) {
                                    Icon(Icons.Default.Close, contentDescription = "Clear search")
                                }
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        shape = RoundedCornerShape(12.dp),
                        colors = businessTextFieldColors(),
                        singleLine = true
                    )

                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(OfferFilterTab.entries) { tab ->
                            FilterChip(
                                selected = selectedFilter == tab,
                                onClick = { selectedFilter = tab },
                                label = { Text(tab.label, maxLines = 1, softWrap = false) }
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                }

                when {
                    uiState.isLoading && uiState.offers.isEmpty() -> {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            items(3) { DealCardSkeleton() }
                        }
                    }

                    uiState.isMissingShop -> {
                        AppEmptyState(
                            icon = Icons.Default.Storefront,
                            title = "Set up your shop first",
                            message = "Create your shop profile to publish offers, flash sales, and in-store events for nearby shoppers.",
                            actionLabel = "Create Shop Profile",
                            onAction = onNavigateToCreateShop
                        )
                    }

                    uiState.errorMessage != null && uiState.offers.isEmpty() -> {
                        AppErrorCard(
                            message = uiState.errorMessage,
                            modifier = Modifier.padding(16.dp),
                            title = "Promotions are temporarily unavailable",
                            fallbackMessage = "We couldn't load your promotions right now.",
                            onRetry = viewModel::refresh
                        )
                    }

                    uiState.offers.isEmpty() -> {
                        AppEmptyState(
                            icon = Icons.Default.LocalOffer,
                            title = "No promotions yet",
                            message = "Publish an offer, timed flash sale, product deal, or discounted in-store event to attract nearby shoppers.",
                            actionLabel = "Create First Promotion",
                            onAction = { onNavigateToAddOffer(null) }
                        )
                    }

                    filteredOffers.isEmpty() -> {
                        AppEmptyState(
                            icon = Icons.Default.Search,
                            title = "No matching promotions",
                            message = "Try a different filter or search keyword.",
                            actionLabel = "Show All",
                            onAction = {
                                selectedFilter = OfferFilterTab.ALL
                                searchQuery = ""
                            }
                        )
                    }

                    else -> {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(start = 16.dp, top = 8.dp, end = 16.dp, bottom = 88.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            uiState.errorMessage?.let { errorMessage ->
                                item {
                                    AppErrorCard(
                                        message = errorMessage,
                                        title = "Action couldn't be completed",
                                        onRetry = viewModel::refresh
                                    )
                                }
                            }

                            items(filteredOffers, key = { it.id }) { offer ->
                                OfferCard(
                                    offer = offer,
                                    onCardClick = { selectedOffer = offer },
                                    onEditClick = { onNavigateToEditOffer(offer.id) },
                                    onToggleActive = { viewModel.toggleOfferStatus(offer) },
                                    onDeleteRequest = { pendingDeleteOffer = offer }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    selectedOffer?.let { offer ->
        BusinessPromotionDetailBottomSheet(
            offer = offer,
            onDismiss = { selectedOffer = null },
            onToggleActive = {
                selectedOffer = null
                viewModel.toggleOfferStatus(offer)
            },
            onEdit = {
                selectedOffer = null
                onNavigateToEditOffer(offer.id)
            },
            onDeleteRequest = {
                selectedOffer = null
                pendingDeleteOffer = offer
            }
        )
    }

    pendingDeleteOffer?.let { offer ->
        ConfirmDestructiveDialog(
            title = "Delete promotion?",
            message = "Are you sure you want to permanently delete \"${offer.title}\"? Shoppers will no longer see it.",
            confirmLabel = "Delete",
            isLoading = uiState.isMutating,
            onConfirm = {
                val targetId = offer.id
                pendingDeleteOffer = null
                viewModel.deleteOffer(targetId)
            },
            onDismiss = { pendingDeleteOffer = null }
        )
    }
}

@Composable
private fun OfferCard(
    offer: Offer,
    onCardClick: () -> Unit,
    onEditClick: () -> Unit,
    onToggleActive: () -> Unit,
    onDeleteRequest: () -> Unit
) {
    val status = offer.status()
    val dateFormat = remember { SimpleDateFormat("dd MMM yyyy", Locale.getDefault()) }
    val dateTimeFormat = remember { SimpleDateFormat("dd MMM, hh:mm a", Locale.getDefault()) }
    val mediaUrls = remember(offer) { offer.allImageUrls() }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onCardClick),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (mediaUrls.isNotEmpty()) {
                SwipeableImageGallery(
                    imageUrls = mediaUrls,
                    contentDescription = offer.title,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(140.dp),
                    cornerRadius = 10.dp,
                    compact = true
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OfferStatusBadge(status = status)
                    DiscountBadge(
                        text = offer.discountBadgeText(),
                        isFlashSale = offer.isFlashSale()
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (status != OfferStatus.EXPIRED) {
                        IconButton(onClick = onToggleActive, modifier = Modifier.size(34.dp)) {
                            Icon(
                                imageVector = if (offer.isActive) Icons.Default.PauseCircle else Icons.Default.PlayCircle,
                                contentDescription = if (offer.isActive) "Pause promotion" else "Resume promotion",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(21.dp)
                            )
                        }
                    }
                    IconButton(onClick = onEditClick, modifier = Modifier.size(34.dp)) {
                        Icon(
                            imageVector = Icons.Default.Edit,
                            contentDescription = "Edit promotion",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    IconButton(onClick = onDeleteRequest, modifier = Modifier.size(34.dp)) {
                        Icon(
                            imageVector = Icons.Default.Delete,
                            contentDescription = "Delete promotion",
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    text = offer.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = offer.offerType.displayName(),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            if (offer.description.isNotBlank()) {
                Text(
                    text = offer.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (offer.isFlashSale() && (status == OfferStatus.LIVE || status == OfferStatus.UPCOMING)) {
                FlashSaleCountdownBadge(offer = offer)
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.CheckCircle,
                        contentDescription = null,
                        modifier = Modifier.size(14.dp),
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = offer.audienceLabel(),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                val scheduleText = if (offer.isFlashSale()) {
                    "Ends ${dateTimeFormat.format(Date(offer.endDate))}"
                } else {
                    "${dateFormat.format(Date(offer.startDate))} – ${dateFormat.format(Date(offer.endDate))}"
                }
                Text(
                    text = scheduleText,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun BusinessPromotionDetailBottomSheet(
    offer: Offer,
    onDismiss: () -> Unit,
    onToggleActive: () -> Unit,
    onEdit: () -> Unit,
    onDeleteRequest: () -> Unit
) {
    val dateFormat = remember { SimpleDateFormat("dd MMM yyyy", Locale.getDefault()) }
    val dateTimeFormat = remember { SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault()) }
    val mediaUrls = remember(offer) { offer.allImageUrls() }
    val status = offer.status()

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (mediaUrls.isNotEmpty()) {
                SwipeableImageGallery(
                    imageUrls = mediaUrls,
                    contentDescription = offer.title,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(210.dp),
                    cornerRadius = 16.dp
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OfferStatusBadge(status = status)
                DiscountBadge(text = offer.discountBadgeText(), isFlashSale = offer.isFlashSale())
            }

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = offer.title,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = offer.offerType.displayName(),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            if (offer.isFlashSale() && (status == OfferStatus.LIVE || status == OfferStatus.UPCOMING)) {
                FlashSaleCountdownBadge(offer = offer)
            }

            if (offer.description.isNotBlank()) {
                Text(
                    text = offer.description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = MaterialTheme.colorScheme.surfaceVariant,
                shape = RoundedCornerShape(14.dp)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    val scheduleRange = if (offer.isFlashSale()) {
                        "${dateTimeFormat.format(Date(offer.startDate))} to ${dateTimeFormat.format(Date(offer.endDate))}"
                    } else {
                        "${dateFormat.format(Date(offer.startDate))} to ${dateFormat.format(Date(offer.endDate))}"
                    }
                    Text(
                        text = "Schedule: $scheduleRange",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Applies to: ${offer.audienceLabel()}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (offer.minimumPurchase > 0.0) {
                        Text(
                            text = "Minimum purchase: ${CurrencyFormatter.formatInr(offer.minimumPurchase)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (offer.eventTime.isNotBlank()) {
                        Text(
                            text = "Event hours: ${offer.eventTime}",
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
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "Terms & conditions",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = offer.termsAndConditions,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (status != OfferStatus.EXPIRED) {
                    OutlinedButton(
                        onClick = onToggleActive,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(
                            if (offer.isActive) Icons.Default.PauseCircle else Icons.Default.PlayCircle,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (offer.isActive) "Pause" else "Resume", maxLines = 1, softWrap = false)
                    }
                }
                Button(
                    onClick = onEdit,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Edit", maxLines = 1, softWrap = false)
                }
            }

            OutlinedButton(
                onClick = onDeleteRequest,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.error)
            ) {
                Icon(
                    Icons.Default.Delete,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text("Delete Promotion", color = MaterialTheme.colorScheme.error, maxLines = 1, softWrap = false)
            }

            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}

data class OffersUiState(
    val isLoading: Boolean = true,
    val isRefreshing: Boolean = false,
    val isMutating: Boolean = false,
    val isMissingShop: Boolean = false,
    val offers: List<Offer> = emptyList(),
    val errorMessage: String? = null
)

@HiltViewModel
class OffersViewModel @Inject constructor(
    private val authRepository: AuthRepository,
    private val shopRepository: ShopRepository,
    private val offerRepository: OfferRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(OffersUiState())
    val uiState: StateFlow<OffersUiState> = _uiState.asStateFlow()

    private var observeJob: Job? = null
    private var currentShopId: String? = null

    init {
        startObservingOffers()
    }

    private fun startObservingOffers() {
        observeJob?.cancel()
        observeJob = viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            val user = authRepository.currentUser.first()
            if (user == null) {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        isRefreshing = false,
                        errorMessage = "Your session has expired. Please sign in again."
                    )
                }
                return@launch
            }

            shopRepository.getShopByOwner(user.id)
                .onSuccess { shop ->
                    if (shop == null) {
                        currentShopId = null
                        _uiState.update {
                            it.copy(
                                isLoading = false,
                                isRefreshing = false,
                                isMissingShop = true,
                                offers = emptyList(),
                                errorMessage = null
                            )
                        }
                        return@onSuccess
                    }

                    currentShopId = shop.id
                    _uiState.update { it.copy(isMissingShop = false) }

                    offerRepository.observeAllOffersByShop(shop.id)
                        .catch { error ->
                            _uiState.update {
                                it.copy(
                                    isLoading = false,
                                    isRefreshing = false,
                                    errorMessage = error.userFacingMessage("We couldn't load your promotions.")
                                )
                            }
                        }
                        .collect { offers ->
                            _uiState.update {
                                it.copy(
                                    isLoading = false,
                                    isRefreshing = false,
                                    offers = offers,
                                    errorMessage = null
                                )
                            }
                        }
                }
                .onFailure { exception ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            isRefreshing = false,
                            errorMessage = exception.userFacingMessage("We couldn't load your shop details.")
                        )
                    }
                }
        }
    }

    fun refresh() {
        val shopId = currentShopId
        if (shopId == null) {
            startObservingOffers()
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isRefreshing = true, errorMessage = null) }
            offerRepository.getAllOffersByShop(shopId)
                .onSuccess { offers ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            isRefreshing = false,
                            offers = offers,
                            errorMessage = null
                        )
                    }
                }
                .onFailure { exception ->
                    _uiState.update {
                        it.copy(
                            isRefreshing = false,
                            errorMessage = exception.userFacingMessage("We couldn't refresh your promotions.")
                        )
                    }
                }
        }
    }

    fun deleteOffer(offerId: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isMutating = true, errorMessage = null) }
            offerRepository.deleteOffer(offerId)
                .onSuccess {
                    _uiState.update { state ->
                        state.copy(
                            isMutating = false,
                            offers = state.offers.filterNot { it.id == offerId }
                        )
                    }
                }
                .onFailure { e ->
                    _uiState.update {
                        it.copy(
                            isMutating = false,
                            errorMessage = e.userFacingMessage("This promotion could not be deleted.")
                        )
                    }
                }
        }
    }

    fun toggleOfferStatus(offer: Offer) {
        if (offer.status() == OfferStatus.EXPIRED) return
        viewModelScope.launch {
            val nextActive = !offer.isActive
            offerRepository.setOfferActive(offer.id, nextActive)
                .onSuccess {
                    _uiState.update { state ->
                        state.copy(
                            offers = state.offers.map {
                                if (it.id == offer.id) it.copy(isActive = nextActive) else it
                            }
                        )
                    }
                }
                .onFailure { exception ->
                    _uiState.update {
                        it.copy(
                            errorMessage = exception.userFacingMessage("Could not update promotion status.")
                        )
                    }
                }
        }
    }
}
