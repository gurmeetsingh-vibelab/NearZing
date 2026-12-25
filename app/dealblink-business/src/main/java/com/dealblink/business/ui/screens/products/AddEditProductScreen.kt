@file:OptIn(ExperimentalMaterial3Api::class)

package com.dealblink.business.ui.screens.products

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.exclude
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Discount
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dealblink.business.ui.components.AppErrorCard
import com.dealblink.business.ui.components.ImageCropDialog
import com.dealblink.business.ui.components.SingleLineLabel
import com.dealblink.business.ui.components.SingleLinePlaceholder
import com.dealblink.business.ui.components.UploadProgressBar
import com.dealblink.business.ui.components.businessTextFieldColors
import com.dealblink.shared.core.data.model.Product
import com.dealblink.shared.core.error.userFacingMessage
import com.dealblink.shared.core.format.CurrencyFormatter
import com.dealblink.shared.core.media.ImageUploadPolicy
import com.dealblink.shared.core.validation.ProductValidator
import com.dealblink.shared.firebase.repository.AuthRepository
import com.dealblink.shared.firebase.repository.ImageRepository
import com.dealblink.shared.firebase.repository.ProductRepository
import com.dealblink.shared.firebase.repository.ShopRepository
import com.dealblink.shared.ui.components.AppPrimaryButton
import com.dealblink.shared.ui.components.NearZingAsyncImage
import com.dealblink.shared.ui.theme.NearZingTheme
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.Locale
import javax.inject.Inject
import kotlin.math.abs
import kotlin.math.roundToInt

@Composable
fun AddEditProductScreen(
    productId: String = "",
    onNavigateBack: () -> Unit,
    onProductSaved: () -> Unit,
    viewModel: AddEditProductViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    val keyboardController = LocalSoftwareKeyboardController.current

    LaunchedEffect(productId) {
        if (productId.isNotBlank()) {
            viewModel.loadProduct(productId)
        }
    }

    LaunchedEffect(uiState.isSaved) {
        if (uiState.isSaved) {
            onProductSaved()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = if (productId.isEmpty()) "Add Product" else "Edit Product",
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
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        },
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.safeDrawing.exclude(WindowInsets.ime)
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .consumeWindowInsets(paddingValues)
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            BasicInformationSection(
                uiState = uiState,
                onNameChange = viewModel::updateName,
                onDescriptionChange = viewModel::updateDescription,
                onCategoryChange = viewModel::updateCategory
            )

            PricingSection(
                uiState = uiState,
                onOriginalPriceChange = viewModel::updateOriginalPriceInput,
                onPriceChange = viewModel::updatePriceInput
            )

            InventorySection(
                uiState = uiState,
                onStockQuantityChange = viewModel::updateStockInput,
                onAvailabilityChange = viewModel::updateAvailability
            )

            ImagesSection(
                uiState = uiState,
                onImageSelected = viewModel::addImage,
                onImageRemoved = viewModel::removeImage
            )

            TagsSection(
                uiState = uiState,
                onTagAdded = viewModel::addTag,
                onTagRemoved = viewModel::removeTag
            )

            uiState.errorMessage?.let { error ->
                AppErrorCard(
                    message = error,
                    title = if (error.contains("image", ignoreCase = true) ||
                        error.contains("photo", ignoreCase = true)
                    ) {
                        "Photo upload unsuccessful"
                    } else {
                        "Product details need attention"
                    },
                    fallbackMessage = "We couldn't save this product. Review the details and try again."
                )
            }

            AppPrimaryButton(
                text = if (productId.isEmpty()) "Add Product" else "Save Changes",
                onClick = {
                    keyboardController?.hide()
                    viewModel.saveProduct()
                },
                modifier = Modifier.fillMaxWidth(),
                enabled = !uiState.isUploadingImage,
                isLoading = uiState.isLoading,
                leadingIcon = Icons.Default.Check
            )

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
private fun BasicInformationSection(
    uiState: AddEditProductUiState,
    onNameChange: (String) -> Unit,
    onDescriptionChange: (String) -> Unit,
    onCategoryChange: (String) -> Unit
) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Basic information",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )

            if (uiState.shopCategoryName.isNotBlank()) {
                Text(
                    text = "Shop category: ${uiState.shopCategoryName}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            OutlinedTextField(
                value = uiState.name,
                onValueChange = onNameChange,
                label = { SingleLineLabel("Product name *") },
                placeholder = { SingleLinePlaceholder("e.g., Fresh Sourdough Loaf, Running Shoes") },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                colors = businessTextFieldColors(),
                singleLine = true,
                isError = uiState.nameError != null,
                supportingText = uiState.nameError?.let { { Text(it) } },
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words)
            )

            OutlinedTextField(
                value = uiState.description,
                onValueChange = onDescriptionChange,
                label = { SingleLineLabel("Description") },
                placeholder = { SingleLinePlaceholder("Sizes, highlights, materials, or flavor notes…") },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                colors = businessTextFieldColors(),
                minLines = 3,
                maxLines = 5,
                isError = uiState.descriptionError != null,
                supportingText = uiState.descriptionError?.let { { Text(it) } },
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences)
            )

            if (uiState.categorySuggestions.isNotEmpty()) {
                Text(
                    text = "Quick categories",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(uiState.categorySuggestions) { suggestion ->
                        FilterChip(
                            selected = uiState.category.equals(suggestion, ignoreCase = true),
                            onClick = { onCategoryChange(suggestion) },
                            label = { Text(suggestion, maxLines = 1, softWrap = false) }
                        )
                    }
                }
            }

            OutlinedTextField(
                value = uiState.category,
                onValueChange = onCategoryChange,
                label = { SingleLineLabel("Item category") },
                placeholder = { SingleLinePlaceholder("e.g., Bakery, Footwear, Smartphones") },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                colors = businessTextFieldColors(),
                singleLine = true,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words)
            )
        }
    }
}

@Composable
private fun PricingSection(
    uiState: AddEditProductUiState,
    onOriginalPriceChange: (String) -> Unit,
    onPriceChange: (String) -> Unit
) {
    val dealColors = NearZingTheme.colors
    val sellingPrice = uiState.priceInput.toDoubleOrNull() ?: 0.0
    val mrp = uiState.originalPriceInput.toDoubleOrNull() ?: 0.0
    val discountPercent = calculateProductDiscountPercent(
        originalPrice = mrp,
        sellingPrice = sellingPrice
    )

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Pricing (INR)",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = uiState.originalPriceInput,
                    onValueChange = onOriginalPriceChange,
                    label = { SingleLineLabel("MRP (₹)") },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp),
                    colors = businessTextFieldColors(),
                    singleLine = true,
                    leadingIcon = { Text("₹", style = MaterialTheme.typography.bodyLarge) },
                    isError = uiState.originalPriceError != null,
                    supportingText = uiState.originalPriceError?.let { { Text(it) } },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
                )

                OutlinedTextField(
                    value = uiState.priceInput,
                    onValueChange = onPriceChange,
                    label = { SingleLineLabel("Price (₹) *") },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp),
                    colors = businessTextFieldColors(),
                    singleLine = true,
                    leadingIcon = { Text("₹", style = MaterialTheme.typography.bodyLarge) },
                    isError = uiState.priceError != null,
                    supportingText = uiState.priceError?.let { { Text(it) } },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
                )
            }

            if (discountPercent > 0) {
                Surface(
                    color = dealColors.liveGreenContainer,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Default.Discount,
                            contentDescription = null,
                            tint = dealColors.liveGreen,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "$discountPercent% OFF — Shoppers save ${CurrencyFormatter.formatInr(mrp - sellingPrice)}",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
                            color = dealColors.onLiveGreenContainer
                        )
                    }
                }
            }
        }
    }
}

internal fun calculateProductDiscountPercent(originalPrice: Double, sellingPrice: Double): Int =
    if (originalPrice > 0 && sellingPrice > 0 && originalPrice > sellingPrice) {
        ((originalPrice - sellingPrice) / originalPrice * 100).toInt()
    } else {
        0
    }

@Composable
private fun InventorySection(
    uiState: AddEditProductUiState,
    onStockQuantityChange: (String) -> Unit,
    onAvailabilityChange: (Boolean) -> Unit
) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "In-store availability",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )

            OutlinedTextField(
                value = uiState.stockInput,
                onValueChange = onStockQuantityChange,
                label = { SingleLineLabel("In-store stock quantity") },
                placeholder = { SingleLinePlaceholder("e.g., 25") },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                colors = businessTextFieldColors(),
                singleLine = true,
                isError = uiState.stockError != null,
                supportingText = uiState.stockError?.let { { Text(it) } },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Show in catalog",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = if (uiState.isAvailable) {
                            "Visible to nearby shoppers in-store"
                        } else {
                            "Hidden from nearby shoppers"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = uiState.isAvailable,
                    onCheckedChange = onAvailabilityChange
                )
            }
        }
    }
}

@Composable
private fun ImagesSection(
    uiState: AddEditProductUiState,
    onImageSelected: (Uri) -> Unit,
    onImageRemoved: (Int) -> Unit
) {
    var selectedImageForAdjustment by remember { mutableStateOf<Uri?>(null) }
    val imagePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        selectedImageForAdjustment = uri
    }

    selectedImageForAdjustment?.let { selectedUri ->
        ImageCropDialog(
            sourceUri = selectedUri,
            title = "Adjust Product Photo",
            aspectRatioX = 1,
            aspectRatioY = 1,
            targetWidth = ImageUploadPolicy.PRODUCT_WIDTH_PX,
            targetHeight = ImageUploadPolicy.PRODUCT_HEIGHT_PX,
            onDismiss = { selectedImageForAdjustment = null },
            onImageReady = { adjustedUri ->
                selectedImageForAdjustment = null
                onImageSelected(adjustedUri)
            }
        )
    }

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Product photos",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Square 1:1 · up to 5 photos",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Text(
                    text = "${uiState.imageUrls.size}/5",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            if (uiState.imageUrls.isNotEmpty()) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    itemsIndexed(uiState.imageUrls) { index, imageUrl ->
                        Box {
                            NearZingAsyncImage(
                                imageUrl = imageUrl,
                                contentDescription = "Product image ${index + 1}",
                                modifier = Modifier.size(84.dp),
                                shape = RoundedCornerShape(10.dp)
                            )

                            IconButton(
                                onClick = { onImageRemoved(index) },
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .size(28.dp)
                                    .offset(x = 4.dp, y = (-4).dp)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = MaterialTheme.colorScheme.error
                                ) {
                                    Icon(
                                        Icons.Default.Close,
                                        contentDescription = "Remove photo",
                                        tint = MaterialTheme.colorScheme.onError,
                                        modifier = Modifier
                                            .size(20.dp)
                                            .padding(2.dp)
                                    )
                                }
                            }

                            if (index == 0) {
                                Surface(
                                    modifier = Modifier
                                        .align(Alignment.BottomStart)
                                        .padding(4.dp),
                                    color = MaterialTheme.colorScheme.primary,
                                    shape = RoundedCornerShape(6.dp)
                                ) {
                                    Text(
                                        text = "Main",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onPrimary,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (uiState.isUploadingImage) {
                UploadProgressBar(
                    progress = uiState.uploadProgress,
                    label = "Uploading photo (${(uiState.uploadProgress * 100).toInt()}%)…"
                )
            }

            Button(
                onClick = {
                    imagePickerLauncher.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                    )
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp),
                enabled = uiState.imageUrls.size < 5 && !uiState.isUploadingImage,
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(Icons.Default.PhotoCamera, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (uiState.imageUrls.isEmpty()) "Add Product Photo" else "Add Another Photo",
                    maxLines = 1,
                    softWrap = false
                )
            }
        }
    }
}

@Composable
private fun TagsSection(
    uiState: AddEditProductUiState,
    onTagAdded: (String) -> Unit,
    onTagRemoved: (String) -> Unit
) {
    var newTag by remember { mutableStateOf("") }

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Tags (optional)",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = newTag,
                    onValueChange = { newTag = it },
                    label = { SingleLineLabel("Add tag") },
                    placeholder = { SingleLinePlaceholder("e.g., Bestseller, New Arrival") },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp),
                    colors = businessTextFieldColors(),
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words)
                )

                IconButton(
                    onClick = {
                        if (newTag.isNotBlank()) {
                            onTagAdded(newTag.trim())
                            newTag = ""
                        }
                    },
                    enabled = newTag.isNotBlank()
                ) {
                    Icon(Icons.Default.Add, contentDescription = "Add tag")
                }
            }

            if (uiState.tags.isNotEmpty()) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(uiState.tags) { tag ->
                        FilterChip(
                            selected = true,
                            onClick = { onTagRemoved(tag) },
                            label = { Text(tag, maxLines = 1, softWrap = false) },
                            trailingIcon = {
                                Icon(
                                    Icons.Default.Close,
                                    contentDescription = "Remove tag",
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        )
                    }
                }
            }
        }
    }
}

@HiltViewModel
class AddEditProductViewModel @Inject constructor(
    private val authRepository: AuthRepository,
    private val shopRepository: ShopRepository,
    private val productRepository: ProductRepository,
    private val imageRepository: ImageRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(AddEditProductUiState())
    val uiState: StateFlow<AddEditProductUiState> = _uiState.asStateFlow()

    private var cachedShopId: String? = null

    init {
        loadShopContext()
    }

    private fun loadShopContext() {
        viewModelScope.launch {
            val user = authRepository.currentUser.first() ?: return@launch
            shopRepository.getShopByOwner(user.id)
                .onSuccess { shop ->
                    if (shop != null) {
                        cachedShopId = shop.id
                        _uiState.update {
                            it.copy(
                                shopCategoryName = shop.category.name,
                                categorySuggestions = shop.category.subcategories
                            )
                        }
                    }
                }
        }
    }

    fun loadProduct(productId: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            productRepository.getProduct(productId)
                .onSuccess { product ->
                    _uiState.update {
                        it.copy(
                            name = product.name,
                            description = product.description,
                            category = product.category,
                            priceInput = formatDecimalInput(product.price),
                            originalPriceInput = if (product.originalPrice > product.price) {
                                formatDecimalInput(product.originalPrice)
                            } else "",
                            stockInput = if (product.stockQuantity > 0) product.stockQuantity.toString() else "",
                            isAvailable = product.isAvailable,
                            imageUrls = product.imageUrls,
                            tags = product.tags,
                            isEditMode = true,
                            originalProduct = product,
                            isLoading = false
                        )
                    }
                    validateAll(showErrors = false)
                }
                .onFailure { e ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = e.userFacingMessage("We couldn't load this product.")
                        )
                    }
                }
        }
    }

    fun updateName(value: String) {
        _uiState.update { it.copy(name = value, errorMessage = null) }
        validateAll(showErrors = _uiState.value.hasAttemptedSave)
    }

    fun updateDescription(value: String) {
        _uiState.update { it.copy(description = value) }
        validateAll(showErrors = _uiState.value.hasAttemptedSave)
    }

    fun updateCategory(value: String) {
        _uiState.update { it.copy(category = value) }
    }

    fun updatePriceInput(raw: String) {
        _uiState.update { it.copy(priceInput = sanitizeDecimalInput(raw)) }
        validateAll(showErrors = _uiState.value.hasAttemptedSave)
    }

    fun updateOriginalPriceInput(raw: String) {
        _uiState.update { it.copy(originalPriceInput = sanitizeDecimalInput(raw)) }
        validateAll(showErrors = _uiState.value.hasAttemptedSave)
    }

    fun updateStockInput(raw: String) {
        val digits = raw.filter { it.isDigit() }.take(7)
        _uiState.update { it.copy(stockInput = digits) }
        validateAll(showErrors = _uiState.value.hasAttemptedSave)
    }

    fun updateAvailability(value: Boolean) {
        _uiState.update { it.copy(isAvailable = value) }
    }

    fun addImage(uri: Uri) {
        viewModelScope.launch {
            _uiState.update { it.copy(isUploadingImage = true, uploadProgress = 0.05f, errorMessage = null) }
            val uploadKey = _uiState.value.originalProduct?.id?.ifBlank { cachedShopId ?: "product" }
                ?: cachedShopId
                ?: "product"

            imageRepository.uploadProductImage(uploadKey, uri) { progress ->
                _uiState.update { it.copy(uploadProgress = progress) }
            }.onSuccess { imageUrl ->
                _uiState.update { state ->
                    state.copy(
                        imageUrls = state.imageUrls + imageUrl,
                        isUploadingImage = false,
                        uploadProgress = 0f
                    )
                }
            }.onFailure { e ->
                _uiState.update {
                    it.copy(
                        isUploadingImage = false,
                        uploadProgress = 0f,
                        errorMessage = e.userFacingMessage("Photo upload failed. Please try again.")
                    )
                }
            }
        }
    }

    fun removeImage(index: Int) {
        _uiState.update { state ->
            if (index !in state.imageUrls.indices) state
            else state.copy(imageUrls = state.imageUrls.filterIndexed { i, _ -> i != index })
        }
    }

    fun addTag(tag: String) {
        val clean = tag.trim()
        if (clean.isEmpty()) return
        _uiState.update { state ->
            if (state.tags.any { it.equals(clean, ignoreCase = true) }) state
            else state.copy(tags = state.tags + clean)
        }
    }

    fun removeTag(tag: String) {
        _uiState.update { state -> state.copy(tags = state.tags - tag) }
    }

    private fun buildCandidateProduct(shopId: String): Product {
        val s = _uiState.value
        val sellingPrice = s.priceInput.toDoubleOrNull() ?: 0.0
        val enteredMrp = s.originalPriceInput.toDoubleOrNull()
        val effectiveOriginalPrice = enteredMrp ?: sellingPrice
        val stock = s.stockInput.toIntOrNull() ?: 0

        return if (s.isEditMode && s.originalProduct != null) {
            s.originalProduct.copy(
                name = s.name.trim(),
                description = s.description.trim(),
                category = s.category.trim(),
                price = sellingPrice,
                originalPrice = effectiveOriginalPrice,
                stockQuantity = stock,
                isAvailable = s.isAvailable,
                imageUrls = s.imageUrls,
                tags = s.tags
            )
        } else {
            Product(
                shopId = shopId,
                name = s.name.trim(),
                description = s.description.trim(),
                category = s.category.trim(),
                price = sellingPrice,
                originalPrice = effectiveOriginalPrice,
                stockQuantity = stock,
                isAvailable = s.isAvailable,
                imageUrls = s.imageUrls,
                tags = s.tags
            )
        }
    }

    private fun validateAll(showErrors: Boolean): Boolean {
        val s = _uiState.value
        val sellingPrice = s.priceInput.toDoubleOrNull()
        val mrp = s.originalPriceInput.toDoubleOrNull()
        val candidate = buildCandidateProduct(shopId = cachedShopId.orEmpty())
        val shared = ProductValidator.validate(candidate)
        val errors = linkedMapOf<String, String>().apply {
            putAll(shared.fieldErrors)
        }

        if (sellingPrice == null || sellingPrice <= 0.0) {
            errors["price"] = "Selling price must be greater than ₹0."
        }
        if (mrp != null && sellingPrice != null && mrp > 0.0 && mrp < sellingPrice) {
            errors["originalPrice"] = "MRP must be greater than or equal to selling price."
        }

        val isValid = errors.isEmpty()
        _uiState.update {
            it.copy(
                isFormValid = isValid,
                nameError = if (showErrors) errors["name"] else null,
                descriptionError = if (showErrors) errors["description"] else null,
                priceError = if (showErrors) errors["price"] else null,
                originalPriceError = if (showErrors) errors["originalPrice"] else null,
                stockError = if (showErrors) errors["stockQuantity"] else null
            )
        }
        return isValid
    }

    fun saveProduct() {
        _uiState.update { it.copy(hasAttemptedSave = true, errorMessage = null) }
        if (!validateAll(showErrors = true)) {
            _uiState.update {
                it.copy(errorMessage = "Please fix the highlighted fields before saving.")
            }
            return
        }
        if (_uiState.value.isUploadingImage) {
            _uiState.update {
                it.copy(errorMessage = "Please wait for photo upload to finish before saving.")
            }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            try {
                val user = authRepository.currentUser.first()
                if (user == null) {
                    _uiState.update {
                        it.copy(isLoading = false, errorMessage = "Your session has expired. Please sign in again.")
                    }
                    return@launch
                }

                shopRepository.getShopByOwner(user.id)
                    .onSuccess { shop ->
                        if (shop == null) {
                            _uiState.update {
                                it.copy(isLoading = false, errorMessage = "Please create a shop profile first.")
                            }
                            return@onSuccess
                        }
                        val product = buildCandidateProduct(shopId = shop.id)
                        val result = if (_uiState.value.isEditMode) {
                            productRepository.updateProduct(product)
                        } else {
                            productRepository.createProduct(product)
                        }

                        result.onSuccess {
                            _uiState.update { it.copy(isLoading = false, isSaved = true) }
                        }.onFailure { e ->
                            _uiState.update {
                                it.copy(
                                    isLoading = false,
                                    errorMessage = e.userFacingMessage("Could not save this product.")
                                )
                            }
                        }
                    }
                    .onFailure { e ->
                        _uiState.update {
                            it.copy(
                                isLoading = false,
                                errorMessage = e.userFacingMessage("We couldn't load your shop details.")
                            )
                        }
                    }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = e.userFacingMessage("Could not save this product.")
                    )
                }
            }
        }
    }

    private fun sanitizeDecimalInput(raw: String): String {
        val filtered = buildString {
            var dotSeen = false
            for (ch in raw) {
                when {
                    ch.isDigit() -> append(ch)
                    ch == '.' && !dotSeen -> {
                        dotSeen = true
                        append(ch)
                    }
                }
            }
        }
        return filtered.take(10)
    }

    private fun formatDecimalInput(value: Double): String {
        if (value <= 0.0) return ""
        val rounded = value.roundToInt()
        return if (abs(value - rounded) < 0.005) rounded.toString() else String.format(Locale.US, "%.2f", value)
    }
}

data class AddEditProductUiState(
    val name: String = "",
    val description: String = "",
    val category: String = "",
    val priceInput: String = "",
    val originalPriceInput: String = "",
    val stockInput: String = "",
    val isAvailable: Boolean = true,
    val imageUrls: List<String> = emptyList(),
    val tags: List<String> = emptyList(),
    val shopCategoryName: String = "",
    val categorySuggestions: List<String> = emptyList(),

    val nameError: String? = null,
    val descriptionError: String? = null,
    val priceError: String? = null,
    val originalPriceError: String? = null,
    val stockError: String? = null,

    val hasAttemptedSave: Boolean = false,
    val isLoading: Boolean = false,
    val isFormValid: Boolean = false,
    val isEditMode: Boolean = false,
    val isSaved: Boolean = false,
    val isUploadingImage: Boolean = false,
    val uploadProgress: Float = 0f,
    val errorMessage: String? = null,
    val originalProduct: Product? = null
)
