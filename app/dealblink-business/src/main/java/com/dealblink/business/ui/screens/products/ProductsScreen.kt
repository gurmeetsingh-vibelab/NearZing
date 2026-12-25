@file:OptIn(ExperimentalMaterial3Api::class)

package com.dealblink.business.ui.screens.products

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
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
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.LocalOffer
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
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
import androidx.compose.runtime.LaunchedEffect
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
import com.dealblink.shared.core.data.model.Product
import com.dealblink.shared.core.data.model.isLive
import com.dealblink.shared.core.data.model.primaryImageUrl
import com.dealblink.shared.core.error.userFacingMessage
import com.dealblink.shared.firebase.repository.AuthRepository
import com.dealblink.shared.firebase.repository.OfferRepository
import com.dealblink.shared.firebase.repository.ProductRepository
import com.dealblink.shared.firebase.repository.ShopRepository
import com.dealblink.shared.ui.components.AppEmptyState
import com.dealblink.shared.ui.components.ConfirmDestructiveDialog
import com.dealblink.shared.ui.components.DealCardSkeleton
import com.dealblink.shared.ui.components.NearZingAsyncImage
import com.dealblink.shared.ui.components.PriceTag
import com.dealblink.shared.ui.components.SwipeableImageGallery
import com.dealblink.shared.ui.theme.NearZingTheme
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

enum class ProductFilterTab(val label: String) {
    ALL("All"),
    AVAILABLE("Available"),
    HIDDEN("Hidden"),
    OUT_OF_STOCK("Out of Stock")
}

@Composable
fun ProductsScreen(
    onNavigateBack: (() -> Unit)? = null,
    onNavigateToCreateShop: () -> Unit = {},
    onNavigateToAddProduct: () -> Unit,
    onNavigateToEditProduct: (String) -> Unit,
    onNavigateToAddOfferForProduct: (String) -> Unit,
    viewModel: ProductsViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    var searchQuery by remember { mutableStateOf("") }
    var selectedFilter by remember { mutableStateOf(ProductFilterTab.ALL) }
    var selectedProductForDetail by remember { mutableStateOf<Product?>(null) }
    var pendingDeleteProduct by remember { mutableStateOf<Product?>(null) }

    LaunchedEffect(Unit) {
        viewModel.loadProducts(isRefresh = false)
    }

    val filteredProducts = remember(uiState.products, searchQuery, selectedFilter) {
        val q = searchQuery.trim().lowercase(Locale.ROOT)
        uiState.products.filter { product ->
            val matchesFilter = when (selectedFilter) {
                ProductFilterTab.ALL -> true
                ProductFilterTab.AVAILABLE -> product.isAvailable
                ProductFilterTab.HIDDEN -> !product.isAvailable
                ProductFilterTab.OUT_OF_STOCK -> product.stockQuantity <= 0
            }
            val matchesQuery = q.isBlank() ||
                product.name.lowercase(Locale.ROOT).contains(q) ||
                product.category.lowercase(Locale.ROOT).contains(q) ||
                product.tags.any { it.lowercase(Locale.ROOT).contains(q) }
            matchesFilter && matchesQuery
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "Product Catalog",
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${uiState.products.size} items in catalog",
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
                    onClick = onNavigateToAddProduct,
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ) {
                    Icon(Icons.Default.Add, contentDescription = "Add product")
                }
            }
        },
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0)
    ) { paddingValues ->
        BusinessPullToRefreshBox(
            isRefreshing = uiState.isRefreshing,
            onRefresh = { viewModel.loadProducts(isRefresh = true) },
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                if (uiState.products.isNotEmpty() || searchQuery.isNotBlank()) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { SingleLinePlaceholder("Search products or categories…") },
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
                        items(ProductFilterTab.entries) { tab ->
                            FilterChip(
                                selected = selectedFilter == tab,
                                onClick = { selectedFilter = tab },
                                label = { Text(tab.label, maxLines = 1, softWrap = false) }
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                }

                uiState.errorMessage?.let { err ->
                    if (uiState.products.isNotEmpty()) {
                        AppErrorCard(
                            message = err,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
                            title = "Action couldn't be completed",
                            onRetry = { viewModel.loadProducts(isRefresh = true) }
                        )
                    }
                }

                when {
                    uiState.isLoading && uiState.products.isEmpty() -> {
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
                            message = "Create your shop profile to add products and showcase what you sell in-store.",
                            actionLabel = "Create Shop Profile",
                            onAction = onNavigateToCreateShop
                        )
                    }

                    uiState.errorMessage != null && uiState.products.isEmpty() -> {
                        AppErrorCard(
                            message = uiState.errorMessage,
                            modifier = Modifier.padding(16.dp),
                            title = "Product catalog is temporarily unavailable",
                            fallbackMessage = "Your products could not be loaded right now. Please try again.",
                            onRetry = { viewModel.loadProducts(isRefresh = false) }
                        )
                    }

                    uiState.products.isEmpty() -> {
                        AppEmptyState(
                            icon = Icons.Default.Inventory2,
                            title = "No products in your catalog yet",
                            message = "Showcase what you sell in-store so nearby shoppers can browse your items and spot product deals.",
                            actionLabel = "Add Your First Product",
                            onAction = onNavigateToAddProduct
                        )
                    }

                    filteredProducts.isEmpty() -> {
                        AppEmptyState(
                            icon = Icons.Default.Search,
                            title = "No matching products",
                            message = "Try adjusting your search or filter.",
                            actionLabel = "Show All",
                            onAction = {
                                selectedFilter = ProductFilterTab.ALL
                                searchQuery = ""
                            }
                        )
                    }

                    else -> {
                        LazyVerticalGrid(
                            columns = GridCells.Adaptive(minSize = 160.dp),
                            contentPadding = PaddingValues(start = 16.dp, top = 8.dp, end = 16.dp, bottom = 88.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            items(filteredProducts, key = { it.id }) { product ->
                                ProductManagementCard(
                                    product = product,
                                    offerCount = uiState.productOfferCountMap[product.id] ?: 0,
                                    onEdit = { onNavigateToEditProduct(product.id) },
                                    onAddPromotion = { onNavigateToAddOfferForProduct(product.id) },
                                    onToggle = { viewModel.toggleProductAvailability(product.id, !product.isAvailable) },
                                    onDeleteRequest = { pendingDeleteProduct = product },
                                    onClick = { selectedProductForDetail = product }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    selectedProductForDetail?.let { product ->
        val liveApplicableOffers = remember(uiState.allOffers, product.id) {
            uiState.allOffers.filter { it.isLive() && (it.productIds.contains(product.id) || it.productIds.isEmpty()) }
        }
        ProductDetailBottomSheet(
            product = product,
            applicableOffers = liveApplicableOffers,
            onEdit = {
                selectedProductForDetail = null
                onNavigateToEditProduct(product.id)
            },
            onCreateOffer = {
                selectedProductForDetail = null
                onNavigateToAddOfferForProduct(product.id)
            },
            onDismiss = { selectedProductForDetail = null }
        )
    }

    pendingDeleteProduct?.let { product ->
        ConfirmDestructiveDialog(
            title = "Delete product?",
            message = "Are you sure you want to permanently remove \"${product.name}\" from your catalog?",
            confirmLabel = "Delete",
            isLoading = uiState.isMutating,
            onConfirm = {
                val targetId = product.id
                pendingDeleteProduct = null
                viewModel.deleteProduct(targetId)
            },
            onDismiss = { pendingDeleteProduct = null }
        )
    }
}

@Composable
private fun ProductManagementCard(
    product: Product,
    offerCount: Int,
    onEdit: () -> Unit,
    onAddPromotion: () -> Unit,
    onToggle: () -> Unit,
    onDeleteRequest: () -> Unit,
    onClick: () -> Unit
) {
    var showMenu by remember { mutableStateOf(false) }
    val dealColors = NearZingTheme.colors

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(120.dp)
            ) {
                NearZingAsyncImage(
                    imageUrl = product.primaryImageUrl(),
                    contentDescription = product.name,
                    modifier = Modifier.fillMaxSize(),
                    shape = RoundedCornerShape(topStart = 14.dp, topEnd = 14.dp),
                    fallbackIcon = Icons.Default.Inventory2
                )

                Surface(
                    onClick = onToggle,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(8.dp),
                    color = if (product.isAvailable) dealColors.liveGreenContainer else dealColors.expiredContainer,
                    contentColor = if (product.isAvailable) dealColors.onLiveGreenContainer else dealColors.onExpiredContainer,
                    shape = RoundedCornerShape(20.dp)
                ) {
                    Text(
                        text = if (product.isAvailable) "Visible" else "Hidden",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }

                if (offerCount > 0) {
                    Surface(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(8.dp),
                        color = dealColors.flashSale,
                        contentColor = dealColors.onFlashSale,
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = "$offerCount Live ${if (offerCount == 1) "Offer" else "Offers"}",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                        )
                    }
                }
            }

            Column(
                modifier = Modifier.padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Text(
                    text = product.name,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    color = MaterialTheme.colorScheme.onSurface
                )

                if (product.category.isNotBlank()) {
                    Text(
                        text = product.category,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                PriceTag(
                    price = product.price,
                    originalPrice = product.originalPrice,
                    compact = true
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (product.stockQuantity > 0) "In stock: ${product.stockQuantity}" else "Out of stock",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (product.stockQuantity > 0) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.error
                    )

                    Box {
                        IconButton(onClick = { showMenu = true }, modifier = Modifier.size(28.dp)) {
                            Icon(
                                Icons.Default.MoreVert,
                                contentDescription = "Product options",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        DropdownMenu(expanded = showMenu, onDismissRequest = { showMenu = false }) {
                            DropdownMenuItem(
                                text = { Text("Edit details") },
                                onClick = {
                                    showMenu = false
                                    onEdit()
                                },
                                leadingIcon = { Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(18.dp)) }
                            )
                            DropdownMenuItem(
                                text = { Text("Create offer for product") },
                                onClick = {
                                    showMenu = false
                                    onAddPromotion()
                                },
                                leadingIcon = { Icon(Icons.Default.LocalOffer, contentDescription = null, modifier = Modifier.size(18.dp)) }
                            )
                            DropdownMenuItem(
                                text = { Text(if (product.isAvailable) "Hide from catalog" else "Show in catalog") },
                                onClick = {
                                    showMenu = false
                                    onToggle()
                                },
                                leadingIcon = {
                                    Icon(
                                        if (product.isAvailable) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            )
                            HorizontalDivider()
                            DropdownMenuItem(
                                text = { Text("Delete", color = MaterialTheme.colorScheme.error) },
                                onClick = {
                                    showMenu = false
                                    onDeleteRequest()
                                },
                                leadingIcon = {
                                    Icon(
                                        Icons.Default.Delete,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.error,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ProductDetailBottomSheet(
    product: Product,
    applicableOffers: List<Offer>,
    onEdit: () -> Unit,
    onCreateOffer: () -> Unit,
    onDismiss: () -> Unit
) {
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
            if (product.imageUrls.isNotEmpty()) {
                SwipeableImageGallery(
                    imageUrls = product.imageUrls,
                    contentDescription = product.name,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(230.dp),
                    cornerRadius = 16.dp
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = product.name,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                if (product.category.isNotBlank()) {
                    Text(
                        text = product.category,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            PriceTag(price = product.price, originalPrice = product.originalPrice)

            Text(
                text = if (product.stockQuantity > 0) {
                    "In-store stock: ${product.stockQuantity} · ${if (product.isAvailable) "Visible to nearby shoppers" else "Hidden from catalog"}"
                } else {
                    "Out of stock · ${if (product.isAvailable) "Visible" else "Hidden"}"
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            if (product.description.isNotBlank()) {
                Text(
                    text = product.description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (applicableOffers.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Live offers on this product",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    applicableOffers.forEach { offer ->
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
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
                                    text = offer.title,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onCreateOffer,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Default.LocalOffer, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Promote", maxLines = 1, softWrap = false)
                }
                Button(
                    onClick = onEdit,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Edit Product", maxLines = 1, softWrap = false)
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}

data class ProductsUiState(
    val isLoading: Boolean = true,
    val isRefreshing: Boolean = false,
    val isMutating: Boolean = false,
    val isMissingShop: Boolean = false,
    val products: List<Product> = emptyList(),
    val productOfferCountMap: Map<String, Int> = emptyMap(),
    val allOffers: List<Offer> = emptyList(),
    val shopWideOfferCount: Int = 0,
    val errorMessage: String? = null
)

@HiltViewModel
class ProductsViewModel @Inject constructor(
    private val authRepository: AuthRepository,
    private val shopRepository: ShopRepository,
    private val productRepository: ProductRepository,
    private val offerRepository: OfferRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(ProductsUiState())
    val uiState: StateFlow<ProductsUiState> = _uiState.asStateFlow()

    fun loadProducts(isRefresh: Boolean = false) {
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isLoading = !isRefresh && it.products.isEmpty(),
                    isRefreshing = isRefresh,
                    errorMessage = null
                )
            }

            try {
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
                            _uiState.update {
                                it.copy(
                                    isLoading = false,
                                    isRefreshing = false,
                                    isMissingShop = true,
                                    products = emptyList(),
                                    errorMessage = null
                                )
                            }
                            return@onSuccess
                        }

                        val (productsResult, offersResult) = coroutineScope {
                            val p = async { productRepository.getAllProductsByShop(shop.id) }
                            val o = async { offerRepository.getAllOffersByShop(shop.id) }
                            p.await() to o.await()
                        }

                        productsResult.onSuccess { products ->
                            val offers = offersResult.getOrDefault(emptyList())
                            val liveOffers = offers.filter { it.isLive() }
                            val productOfferCountMap = products.associate { product ->
                                val count = liveOffers.count { offer ->
                                    offer.productIds.contains(product.id)
                                }
                                product.id to count
                            }
                            val shopWideCount = liveOffers.count { it.productIds.isEmpty() }

                            _uiState.update {
                                it.copy(
                                    isLoading = false,
                                    isRefreshing = false,
                                    isMissingShop = false,
                                    products = products,
                                    allOffers = offers,
                                    productOfferCountMap = productOfferCountMap,
                                    shopWideOfferCount = shopWideCount,
                                    errorMessage = null
                                )
                            }
                        }.onFailure { e ->
                            _uiState.update {
                                it.copy(
                                    isLoading = false,
                                    isRefreshing = false,
                                    errorMessage = e.userFacingMessage("We couldn't load your products.")
                                )
                            }
                        }
                    }
                    .onFailure { e ->
                        _uiState.update {
                            it.copy(
                                isLoading = false,
                                isRefreshing = false,
                                errorMessage = e.userFacingMessage("We couldn't load your shop details.")
                            )
                        }
                    }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        isRefreshing = false,
                        errorMessage = e.userFacingMessage("We couldn't load your products.")
                    )
                }
            }
        }
    }

    fun deleteProduct(productId: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isMutating = true, errorMessage = null) }
            productRepository.deleteProduct(productId)
                .onSuccess {
                    _uiState.update { state ->
                        state.copy(
                            isMutating = false,
                            products = state.products.filterNot { it.id == productId }
                        )
                    }
                }
                .onFailure { e ->
                    _uiState.update {
                        it.copy(
                            isMutating = false,
                            errorMessage = e.userFacingMessage("This product could not be deleted.")
                        )
                    }
                }
        }
    }

    fun toggleProductAvailability(productId: String, isAvailable: Boolean) {
        viewModelScope.launch {
            val product = _uiState.value.products.find { it.id == productId } ?: return@launch
            val updatedProduct = product.copy(isAvailable = isAvailable)
            productRepository.updateProduct(updatedProduct)
                .onSuccess {
                    _uiState.update { state ->
                        state.copy(
                            products = state.products.map { if (it.id == productId) updatedProduct else it },
                            errorMessage = null
                        )
                    }
                }
                .onFailure { e ->
                    _uiState.update {
                        it.copy(
                            errorMessage = e.userFacingMessage("Could not update product visibility.")
                        )
                    }
                }
        }
    }
}
