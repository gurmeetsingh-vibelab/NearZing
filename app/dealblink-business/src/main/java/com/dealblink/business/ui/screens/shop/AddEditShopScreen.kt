@file:OptIn(ExperimentalMaterial3Api::class)

package com.dealblink.business.ui.screens.shop

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.consumeWindowInsets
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberTimePickerState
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
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavHostController
import com.dealblink.business.navigation.MapSelectionResultKeys
import com.dealblink.business.ui.components.AppErrorCard
import com.dealblink.business.ui.components.ImageCropDialog
import com.dealblink.business.ui.components.SingleLineLabel
import com.dealblink.business.ui.components.SingleLinePlaceholder
import com.dealblink.business.ui.components.UploadProgressBar
import com.dealblink.business.ui.components.businessTextFieldColors
import com.dealblink.shared.core.data.model.BusinessDayHours
import com.dealblink.shared.core.data.model.Shop
import com.dealblink.shared.core.data.model.ShopCategories
import com.dealblink.shared.core.data.model.ShopCategory
import com.dealblink.shared.core.data.model.ShopType
import com.dealblink.shared.core.location.GeoUtils
import com.dealblink.shared.core.media.ImageUploadPolicy
import com.dealblink.shared.ui.components.AppPrimaryButton
import com.dealblink.shared.ui.components.NearZingAsyncImage
import java.util.Locale

@Composable
fun AddEditShopScreen(
    shopId: String? = null,
    shop: Shop? = null,
    navController: NavHostController? = null,
    onNavigateBack: () -> Unit,
    onShopSaved: () -> Unit,
    viewModel: AddEditShopViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    val keyboardController = LocalSoftwareKeyboardController.current

    LaunchedEffect(shop, shopId) {
        if (shop != null) {
            viewModel.initializeWithShop(shop)
        } else {
            viewModel.loadShop(shopId)
        }
    }

    LaunchedEffect(uiState.isSuccess) {
        if (uiState.isSuccess) {
            onShopSaved()
        }
    }

    val currentEntry = navController?.currentBackStackEntry
    val returnedLat = currentEntry?.savedStateHandle?.get<Double>(MapSelectionResultKeys.LAT)
    val returnedLng = currentEntry?.savedStateHandle?.get<Double>(MapSelectionResultKeys.LNG)
    LaunchedEffect(returnedLat, returnedLng) {
        val handle = currentEntry?.savedStateHandle ?: return@LaunchedEffect
        val lat = handle.get<Double>(MapSelectionResultKeys.LAT)
        val lng = handle.get<Double>(MapSelectionResultKeys.LNG)
        if (lat != null && lng != null) {
            val selection = SelectedMapLocation(
                formattedAddress = handle.get<String>(MapSelectionResultKeys.FORMATTED_ADDRESS).orEmpty(),
                street = handle.get<String>(MapSelectionResultKeys.STREET).orEmpty(),
                city = handle.get<String>(MapSelectionResultKeys.CITY).orEmpty(),
                state = handle.get<String>(MapSelectionResultKeys.STATE).orEmpty(),
                zipCode = handle.get<String>(MapSelectionResultKeys.ZIP_CODE).orEmpty(),
                country = handle.get<String>(MapSelectionResultKeys.COUNTRY).orEmpty(),
                latitude = lat,
                longitude = lng
            )
            viewModel.updateLocationFromMap(selection)
            handle.remove<String>(MapSelectionResultKeys.FORMATTED_ADDRESS)
            handle.remove<String>(MapSelectionResultKeys.STREET)
            handle.remove<String>(MapSelectionResultKeys.CITY)
            handle.remove<String>(MapSelectionResultKeys.STATE)
            handle.remove<String>(MapSelectionResultKeys.ZIP_CODE)
            handle.remove<String>(MapSelectionResultKeys.COUNTRY)
            handle.remove<Double>(MapSelectionResultKeys.LAT)
            handle.remove<Double>(MapSelectionResultKeys.LNG)
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = if (uiState.isEditMode) "Edit Shop" else "Create Shop",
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
            StorefrontMediaSection(
                uiState = uiState,
                onBannerSelected = viewModel::uploadBanner,
                onBannerRemoved = viewModel::removeBanner,
                onLogoSelected = viewModel::uploadLogo,
                onLogoRemoved = viewModel::removeLogo
            )

            ShopInformationSection(
                uiState = uiState,
                onNameChange = viewModel::updateName,
                onDescriptionChange = viewModel::updateDescription,
                onCategoryChange = viewModel::updateCategory,
                onSubcategoryChange = viewModel::updateSubcategory,
                onShopTypeChange = viewModel::updateShopType,
                onMallNameChange = viewModel::updateMallName,
                onFloorOrUnitChange = viewModel::updateFloorOrUnit
            )

            LocationPickerSection(
                currentAddress = uiState.formattedAddress.ifBlank {
                    listOf(uiState.street, uiState.city, uiState.state, uiState.country)
                        .filter { it.isNotBlank() }
                        .joinToString(", ")
                },
                latitude = uiState.latitude,
                longitude = uiState.longitude,
                isDetectingLocation = uiState.isDetectingLocation,
                locationError = uiState.locationError,
                onDetectLocation = viewModel::detectCurrentLocation,
                onNavigateToMap = {
                    val route = if (GeoUtils.isValidCoordinate(uiState.latitude, uiState.longitude)) {
                        "map_selection?lat=${uiState.latitude}&lng=${uiState.longitude}"
                    } else {
                        "map_selection"
                    }
                    navController?.navigate(route)
                }
            )

            AddressSection(
                uiState = uiState,
                onStreetChange = viewModel::updateStreet,
                onCityChange = viewModel::updateCity,
                onStateChange = viewModel::updateState,
                onZipCodeChange = viewModel::updateZipCode,
                onCountryChange = viewModel::updateCountry
            )

            ContactInformationSection(
                uiState = uiState,
                onPhoneChange = viewModel::updatePhone,
                onWhatsappChange = viewModel::updateWhatsappNumber,
                onEmailChange = viewModel::updateEmail,
                onWebsiteChange = viewModel::updateWebsite
            )

            BusinessHoursSection(
                uiState = uiState,
                onDayHoursChange = viewModel::updateDayHours,
                onApplyToAllDays = viewModel::applyDayHoursToAll,
                onTemporarilyClosedChange = viewModel::updateTemporarilyClosed
            )

            uiState.errorMessage?.let { errorMessage ->
                AppErrorCard(
                    message = errorMessage,
                    title = "Shop details need attention",
                    fallbackMessage = "We couldn't save your shop. Review the details and try again."
                )
            }

            AppPrimaryButton(
                text = if (uiState.isEditMode) "Save Shop Changes" else "Create Shop",
                onClick = {
                    keyboardController?.hide()
                    viewModel.saveShop()
                },
                modifier = Modifier.fillMaxWidth(),
                enabled = !uiState.isUploadingBanner && !uiState.isUploadingLogo,
                isLoading = uiState.isLoading,
                leadingIcon = Icons.Default.Check
            )

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
private fun StorefrontMediaSection(
    uiState: AddEditShopUiState,
    onBannerSelected: (Uri) -> Unit,
    onBannerRemoved: () -> Unit,
    onLogoSelected: (Uri) -> Unit,
    onLogoRemoved: () -> Unit
) {
    var pendingBannerUri by remember { mutableStateOf<Uri?>(null) }
    var pendingLogoUri by remember { mutableStateOf<Uri?>(null) }

    val bannerPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri -> pendingBannerUri = uri }

    val logoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri -> pendingLogoUri = uri }

    pendingBannerUri?.let { uri ->
        ImageCropDialog(
            sourceUri = uri,
            title = "Adjust Shop Banner",
            aspectRatioX = ImageUploadPolicy.PROMOTION_WIDTH_PX,
            aspectRatioY = ImageUploadPolicy.PROMOTION_HEIGHT_PX,
            targetWidth = ImageUploadPolicy.PROMOTION_WIDTH_PX,
            targetHeight = ImageUploadPolicy.PROMOTION_HEIGHT_PX,
            onDismiss = { pendingBannerUri = null },
            onImageReady = { cropped ->
                pendingBannerUri = null
                onBannerSelected(cropped)
            }
        )
    }

    pendingLogoUri?.let { uri ->
        ImageCropDialog(
            sourceUri = uri,
            title = "Adjust Shop Logo",
            aspectRatioX = 1,
            aspectRatioY = 1,
            targetWidth = ImageUploadPolicy.SHOP_LOGO_WIDTH_PX,
            targetHeight = ImageUploadPolicy.SHOP_LOGO_HEIGHT_PX,
            onDismiss = { pendingLogoUri = null },
            onImageReady = { cropped ->
                pendingLogoUri = null
                onLogoSelected(cropped)
            }
        )
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = "Storefront visuals",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                NearZingAsyncImage(
                    imageUrl = uiState.logoUrl,
                    contentDescription = "Shop logo",
                    modifier = Modifier
                        .size(52.dp)
                        .clickable(enabled = !uiState.isUploadingLogo) {
                            logoPicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                    shape = CircleShape,
                    fallbackIcon = Icons.Default.Storefront
                )
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "Shop logo",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "Square 1:1 logo shown on nearby shop cards",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (uiState.isUploadingLogo) {
                        UploadProgressBar(
                            progress = uiState.logoUploadProgress,
                            label = "Uploading logo (${(uiState.logoUploadProgress * 100).toInt()}%)…"
                        )
                    } else {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = {
                                    logoPicker.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                },
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Icon(Icons.Default.PhotoCamera, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = if (uiState.logoUrl.isBlank()) "Upload Logo" else "Change",
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            if (uiState.logoUrl.isNotBlank()) {
                                TextButton(onClick = onLogoRemoved) {
                                    Text(
                                        text = "Remove",
                                        color = MaterialTheme.colorScheme.error,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }
                        }
                    }
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            Text(
                text = "Shop banner",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold
            )

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(
                        ImageUploadPolicy.PROMOTION_WIDTH_PX.toFloat() /
                            ImageUploadPolicy.PROMOTION_HEIGHT_PX.toFloat()
                    )
                    .clickable(enabled = !uiState.isUploadingBanner) {
                        bannerPicker.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                contentAlignment = Alignment.Center
            ) {
                if (uiState.bannerUrl.isNotBlank()) {
                    NearZingAsyncImage(
                        imageUrl = uiState.bannerUrl,
                        contentDescription = "Shop banner",
                        modifier = Modifier.fillMaxSize(),
                        shape = RoundedCornerShape(12.dp),
                        fallbackIcon = Icons.Default.Storefront
                    )
                    Row(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(10.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            onClick = {
                                bannerPicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f)
                        ) {
                            Icon(
                                Icons.Default.Edit,
                                contentDescription = "Change banner",
                                modifier = Modifier
                                    .padding(8.dp)
                                    .size(18.dp),
                                tint = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Surface(
                            onClick = onBannerRemoved,
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.error
                        ) {
                            Icon(
                                Icons.Default.Delete,
                                contentDescription = "Remove banner",
                                modifier = Modifier
                                    .padding(8.dp)
                                    .size(18.dp),
                                tint = MaterialTheme.colorScheme.onError
                            )
                        }
                    }
                } else {
                    Surface(
                        modifier = Modifier.fillMaxSize(),
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant
                    ) {
                        Column(
                            modifier = Modifier.fillMaxSize(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                Icons.Default.AddPhotoAlternate,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(36.dp)
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "Tap to upload wide storefront banner",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            if (uiState.isUploadingBanner) {
                UploadProgressBar(
                    progress = uiState.bannerUploadProgress,
                    label = "Uploading banner (${(uiState.bannerUploadProgress * 100).toInt()}%)…"
                )
            }
        }
    }
}

@Composable
private fun ShopInformationSection(
    uiState: AddEditShopUiState,
    onNameChange: (String) -> Unit,
    onDescriptionChange: (String) -> Unit,
    onCategoryChange: (ShopCategory) -> Unit,
    onSubcategoryChange: (String) -> Unit,
    onShopTypeChange: (ShopType) -> Unit,
    onMallNameChange: (String) -> Unit,
    onFloorOrUnitChange: (String) -> Unit
) {
    val fieldColors = businessTextFieldColors()
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Shop information",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )

            OutlinedTextField(
                value = uiState.name,
                onValueChange = onNameChange,
                label = { SingleLineLabel("Shop name *") },
                placeholder = { SingleLinePlaceholder("e.g., Fresh Roast Coffee House") },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                colors = fieldColors,
                singleLine = true,
                isError = uiState.nameError != null,
                supportingText = uiState.nameError?.let { { Text(it) } },
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Words,
                    imeAction = ImeAction.Next
                )
            )

            OutlinedTextField(
                value = uiState.description,
                onValueChange = onDescriptionChange,
                label = { SingleLineLabel("About your shop") },
                placeholder = { SingleLinePlaceholder("Specialties, brands, parking…") },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                colors = fieldColors,
                minLines = 3,
                maxLines = 5,
                isError = uiState.descriptionError != null,
                supportingText = uiState.descriptionError?.let { { Text(it) } },
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences)
            )

            ShopTypeDropdown(
                selectedType = uiState.shopType,
                onTypeChange = onShopTypeChange
            )

            CategoryDropdown(
                selectedCategory = uiState.category,
                onCategoryChange = onCategoryChange
            )

            if (uiState.category.subcategories.isNotEmpty()) {
                SubcategoryDropdown(
                    selectedSubcategory = uiState.subcategory,
                    subcategories = uiState.category.subcategories,
                    onSubcategoryChange = onSubcategoryChange
                )
            }

            OutlinedTextField(
                value = uiState.mallName,
                onValueChange = onMallNameChange,
                label = { SingleLineLabel("Mall or complex (optional)") },
                placeholder = { SingleLinePlaceholder("e.g., Orion Mall") },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                colors = fieldColors,
                singleLine = true,
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Words,
                    imeAction = ImeAction.Next
                )
            )

            OutlinedTextField(
                value = uiState.floorOrUnit,
                onValueChange = onFloorOrUnitChange,
                label = { SingleLineLabel("Floor / Unit (optional)") },
                placeholder = { SingleLinePlaceholder("e.g., 2nd Floor, Shop 204") },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                colors = fieldColors,
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next)
            )
        }
    }
}

@Composable
private fun ShopTypeDropdown(
    selectedType: ShopType,
    onTypeChange: (ShopType) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }

    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { expanded = !expanded }
    ) {
        OutlinedTextField(
            value = selectedType.displayName(),
            onValueChange = {},
            readOnly = true,
            singleLine = true,
            label = { SingleLineLabel("Venue type") },
            modifier = Modifier
                .fillMaxWidth()
                .menuAnchor(MenuAnchorType.PrimaryNotEditable),
            shape = RoundedCornerShape(12.dp),
            colors = businessTextFieldColors(),
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) }
        )
        ExposedDropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false }
        ) {
            ShopType.entries.forEach { type ->
                DropdownMenuItem(
                    text = { Text(type.displayName(), maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    onClick = {
                        onTypeChange(type)
                        expanded = false
                    }
                )
            }
        }
    }
}

@Composable
private fun CategoryDropdown(
    selectedCategory: ShopCategory,
    onCategoryChange: (ShopCategory) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }

    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { expanded = !expanded }
    ) {
        OutlinedTextField(
            value = selectedCategory.name,
            onValueChange = {},
            readOnly = true,
            singleLine = true,
            label = { SingleLineLabel("Category *") },
            modifier = Modifier
                .fillMaxWidth()
                .menuAnchor(MenuAnchorType.PrimaryNotEditable),
            shape = RoundedCornerShape(12.dp),
            colors = businessTextFieldColors(),
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) }
        )

        ExposedDropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false }
        ) {
            ShopCategories.ALL_CATEGORIES.forEach { category ->
                DropdownMenuItem(
                    text = { Text(category.name, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    onClick = {
                        onCategoryChange(category)
                        expanded = false
                    }
                )
            }
        }
    }
}

@Composable
private fun SubcategoryDropdown(
    selectedSubcategory: String,
    subcategories: List<String>,
    onSubcategoryChange: (String) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }

    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { expanded = !expanded }
    ) {
        OutlinedTextField(
            value = selectedSubcategory.ifBlank { "Optional" },
            onValueChange = {},
            readOnly = true,
            singleLine = true,
            label = { SingleLineLabel("Subcategory") },
            modifier = Modifier
                .fillMaxWidth()
                .menuAnchor(MenuAnchorType.PrimaryNotEditable),
            shape = RoundedCornerShape(12.dp),
            colors = businessTextFieldColors(),
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) }
        )

        ExposedDropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false }
        ) {
            subcategories.forEach { subcategory ->
                DropdownMenuItem(
                    text = { Text(subcategory, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    onClick = {
                        onSubcategoryChange(subcategory)
                        expanded = false
                    }
                )
            }
        }
    }
}

@Composable
private fun AddressSection(
    uiState: AddEditShopUiState,
    onStreetChange: (String) -> Unit,
    onCityChange: (String) -> Unit,
    onStateChange: (String) -> Unit,
    onZipCodeChange: (String) -> Unit,
    onCountryChange: (String) -> Unit
) {
    val fieldColors = businessTextFieldColors()
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Address details",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )

            OutlinedTextField(
                value = uiState.street,
                onValueChange = onStreetChange,
                label = { SingleLineLabel("Street / Area *") },
                placeholder = { SingleLinePlaceholder("Building, road, landmark") },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                colors = fieldColors,
                singleLine = true,
                isError = uiState.streetError != null,
                supportingText = uiState.streetError?.let { { Text(it) } },
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Words,
                    imeAction = ImeAction.Next
                )
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = uiState.city,
                    onValueChange = onCityChange,
                    label = { SingleLineLabel("City *") },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp),
                    colors = fieldColors,
                    singleLine = true,
                    isError = uiState.cityError != null,
                    supportingText = uiState.cityError?.let { { Text(it) } },
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Words,
                        imeAction = ImeAction.Next
                    )
                )

                OutlinedTextField(
                    value = uiState.state,
                    onValueChange = onStateChange,
                    label = { SingleLineLabel("State") },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp),
                    colors = fieldColors,
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Words,
                        imeAction = ImeAction.Next
                    )
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = uiState.zipCode,
                    onValueChange = onZipCodeChange,
                    label = { SingleLineLabel("Pincode") },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp),
                    colors = fieldColors,
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Number,
                        imeAction = ImeAction.Next
                    )
                )

                OutlinedTextField(
                    value = uiState.country,
                    onValueChange = onCountryChange,
                    label = { SingleLineLabel("Country") },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp),
                    colors = fieldColors,
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Words,
                        imeAction = ImeAction.Next
                    )
                )
            }
        }
    }
}

@Composable
private fun ContactInformationSection(
    uiState: AddEditShopUiState,
    onPhoneChange: (String) -> Unit,
    onWhatsappChange: (String) -> Unit,
    onEmailChange: (String) -> Unit,
    onWebsiteChange: (String) -> Unit
) {
    val fieldColors = businessTextFieldColors()
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Contact information",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )

            OutlinedTextField(
                value = uiState.phone,
                onValueChange = onPhoneChange,
                label = { SingleLineLabel("Store phone *") },
                placeholder = { SingleLinePlaceholder("+91 98765 43210") },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                colors = fieldColors,
                singleLine = true,
                isError = uiState.phoneError != null,
                supportingText = uiState.phoneError?.let { { Text(it) } },
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Phone,
                    imeAction = ImeAction.Next
                )
            )

            OutlinedTextField(
                value = uiState.whatsappNumber,
                onValueChange = onWhatsappChange,
                label = { SingleLineLabel("WhatsApp (optional)") },
                placeholder = { SingleLinePlaceholder("+91 98765 43210") },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                colors = fieldColors,
                singleLine = true,
                isError = uiState.whatsappError != null,
                supportingText = uiState.whatsappError?.let { { Text(it) } },
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Phone,
                    imeAction = ImeAction.Next
                )
            )

            OutlinedTextField(
                value = uiState.email,
                onValueChange = onEmailChange,
                label = { SingleLineLabel("Email (optional)") },
                placeholder = { SingleLinePlaceholder("store@example.com") },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                colors = fieldColors,
                singleLine = true,
                isError = uiState.emailError != null,
                supportingText = uiState.emailError?.let { { Text(it) } },
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Email,
                    imeAction = ImeAction.Next
                )
            )

            OutlinedTextField(
                value = uiState.website,
                onValueChange = onWebsiteChange,
                label = { SingleLineLabel("Website / Instagram (optional)") },
                placeholder = { SingleLinePlaceholder("https://yourstore.in") },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                colors = fieldColors,
                singleLine = true,
                isError = uiState.websiteError != null,
                supportingText = uiState.websiteError?.let { { Text(it) } },
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Uri,
                    imeAction = ImeAction.Done
                )
            )
        }
    }
}

private data class TimePickerTarget(
    val day: String,
    val isOpening: Boolean,
    val currentTime: String
)

@Composable
private fun BusinessHoursSection(
    uiState: AddEditShopUiState,
    onDayHoursChange: (String, BusinessDayHours) -> Unit,
    onApplyToAllDays: (String) -> Unit,
    onTemporarilyClosedChange: (Boolean) -> Unit
) {
    var activePicker by remember { mutableStateOf<TimePickerTarget?>(null) }

    activePicker?.let { target ->
        val (initialHour, initialMinute) = parse24Hour(target.currentTime)
        val pickerState = rememberTimePickerState(
            initialHour = initialHour,
            initialMinute = initialMinute,
            is24Hour = false
        )
        AlertDialog(
            onDismissRequest = { activePicker = null },
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            title = {
                Text(
                    text = "${target.day} — ${if (target.isOpening) "Opens" else "Closes"}",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            },
            text = { TimePicker(state = pickerState) },
            confirmButton = {
                TextButton(
                    onClick = {
                        val formatted = String.format(Locale.US, "%02d:%02d", pickerState.hour, pickerState.minute)
                        val existing = uiState.businessHours[target.day] ?: BusinessDayHours()
                        val updated = if (target.isOpening) {
                            existing.copy(opensAt = formatted)
                        } else {
                            existing.copy(closesAt = formatted)
                        }
                        onDayHoursChange(target.day, updated)
                        activePicker = null
                    }
                ) {
                    Text("Set Time", maxLines = 1, softWrap = false)
                }
            },
            dismissButton = {
                TextButton(onClick = { activePicker = null }) {
                    Text("Cancel", maxLines = 1, softWrap = false)
                }
            }
        )
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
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
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        Icons.Default.Schedule,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = "Opening hours",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                TextButton(onClick = { onApplyToAllDays("Monday") }) {
                    Text(
                        text = "Copy Mon to all",
                        style = MaterialTheme.typography.labelMedium,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }

            SHOP_WEEK_DAYS.forEachIndexed { index, day ->
                val dayHours = uiState.businessHours[day] ?: BusinessDayHours()
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = day,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = if (dayHours.closed) "Closed" else "Open",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (dayHours.closed) {
                                    MaterialTheme.colorScheme.error
                                } else {
                                    MaterialTheme.colorScheme.primary
                                },
                                maxLines = 1,
                                softWrap = false
                            )
                            Switch(
                                checked = !dayHours.closed,
                                onCheckedChange = { open ->
                                    onDayHoursChange(day, dayHours.copy(closed = !open))
                                }
                            )
                        }
                    }

                    if (!dayHours.closed) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Surface(
                                onClick = {
                                    activePicker = TimePickerTarget(day, true, dayHours.opensAt)
                                },
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant
                            ) {
                                Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
                                    Text(
                                        text = "Opens",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                    Text(
                                        text = formatDisplay12Hour(dayHours.opensAt),
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }
                            Surface(
                                onClick = {
                                    activePicker = TimePickerTarget(day, false, dayHours.closesAt)
                                },
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant
                            ) {
                                Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
                                    Text(
                                        text = "Closes",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                    Text(
                                        text = formatDisplay12Hour(dayHours.closesAt),
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }
                        }
                    }
                }
                if (index < SHOP_WEEK_DAYS.lastIndex) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Temporarily closed",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "Show shoppers that the store is temporarily closed today.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = uiState.temporarilyClosed,
                    onCheckedChange = onTemporarilyClosedChange
                )
            }
        }
    }
}

private fun parse24Hour(value: String): Pair<Int, Int> {
    val parts = value.trim().split(":")
    val hour = parts.getOrNull(0)?.toIntOrNull()?.coerceIn(0, 23) ?: 9
    val minute = parts.getOrNull(1)?.toIntOrNull()?.coerceIn(0, 59) ?: 0
    return hour to minute
}

private fun formatDisplay12Hour(value24: String): String {
    val (hour24, minute) = parse24Hour(value24)
    val period = if (hour24 < 12) "AM" else "PM"
    val hour12 = when {
        hour24 == 0 -> 12
        hour24 > 12 -> hour24 - 12
        else -> hour24
    }
    return String.format(Locale.US, "%d:%02d %s", hour12, minute, period)
}
