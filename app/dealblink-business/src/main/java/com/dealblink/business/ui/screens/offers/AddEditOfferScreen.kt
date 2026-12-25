@file:OptIn(ExperimentalMaterial3Api::class)

package com.dealblink.business.ui.screens.offers

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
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
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.exclude
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDatePickerState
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.hilt.navigation.compose.hiltViewModel
import coil.compose.AsyncImage
import com.dealblink.business.ui.components.AppErrorCard
import com.dealblink.business.ui.components.ImageCropDialog
import com.dealblink.business.ui.components.SingleLineLabel
import com.dealblink.business.ui.components.SingleLinePlaceholder
import com.dealblink.business.ui.components.UploadProgressBar
import com.dealblink.business.ui.components.businessTextFieldColors
import com.dealblink.shared.core.data.model.Offer
import com.dealblink.shared.core.data.model.OfferType
import com.dealblink.shared.core.data.model.Product
import com.dealblink.shared.core.format.CurrencyFormatter
import com.dealblink.shared.core.media.ImageUploadPolicy
import com.dealblink.shared.ui.components.AppLoadingIndicator
import com.dealblink.shared.ui.components.AppPrimaryButton
import com.dealblink.shared.ui.components.NearZingAsyncImage
import com.dealblink.shared.ui.theme.NearZingTheme
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

@Composable
fun AddEditOfferScreen(
    offer: Offer? = null,
    offerId: String? = null,
    preselectedProductId: String? = null,
    initialOfferType: OfferType? = null,
    onNavigateBack: () -> Unit,
    onOfferSaved: () -> Unit,
    viewModel: AddEditOfferViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    val keyboardController = LocalSoftwareKeyboardController.current
    val isEditMode = offer != null || !offerId.isNullOrBlank() || uiState.isEditMode
    var selectedBannerForAdjustment by remember { mutableStateOf<Uri?>(null) }

    val bannerLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri -> selectedBannerForAdjustment = uri }

    selectedBannerForAdjustment?.let { selectedUri ->
        ImageCropDialog(
            sourceUri = selectedUri,
            title = "Adjust Promotion Poster",
            aspectRatioX = ImageUploadPolicy.PROMOTION_WIDTH_PX,
            aspectRatioY = ImageUploadPolicy.PROMOTION_HEIGHT_PX,
            targetWidth = ImageUploadPolicy.PROMOTION_WIDTH_PX,
            targetHeight = ImageUploadPolicy.PROMOTION_HEIGHT_PX,
            onDismiss = { selectedBannerForAdjustment = null },
            onImageReady = { adjustedUri ->
                selectedBannerForAdjustment = null
                viewModel.onBannerSelected(adjustedUri)
            }
        )
    }

    LaunchedEffect(offer, offerId, preselectedProductId, initialOfferType) {
        when {
            offer != null -> viewModel.initializeWithOffer(offer)
            !offerId.isNullOrBlank() -> viewModel.loadOfferForEdit(offerId)
            else -> {
                if (initialOfferType != null) viewModel.applyInitialOfferType(initialOfferType)
                if (!preselectedProductId.isNullOrBlank()) viewModel.setPreselectedProduct(preselectedProductId)
            }
        }
    }

    LaunchedEffect(uiState.isSuccess) {
        if (uiState.isSuccess) {
            onOfferSaved()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = if (isEditMode) "Edit Promotion" else "Create Promotion",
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
            // Promotion Banner
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Promotion poster (optional)",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(
                            ImageUploadPolicy.PROMOTION_WIDTH_PX.toFloat() /
                                ImageUploadPolicy.PROMOTION_HEIGHT_PX.toFloat()
                        )
                        .clip(RoundedCornerShape(14.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                        .clickable {
                            bannerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                    contentAlignment = Alignment.Center
                ) {
                    val bannerModel: Any? = uiState.selectedBannerUri ?: uiState.bannerUrl.takeIf { it.isNotBlank() }
                    if (bannerModel != null) {
                        AsyncImage(
                            model = bannerModel,
                            contentDescription = "Promotion banner",
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop
                        )
                        Row(
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .padding(10.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Surface(
                                onClick = {
                                    bannerLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                },
                                color = Color.Black.copy(alpha = 0.65f),
                                shape = CircleShape
                            ) {
                                Icon(
                                    Icons.Default.Edit,
                                    contentDescription = "Change poster",
                                    tint = Color.White,
                                    modifier = Modifier.padding(8.dp).size(18.dp)
                                )
                            }
                            Surface(
                                onClick = viewModel::removeBanner,
                                color = MaterialTheme.colorScheme.error,
                                shape = CircleShape
                            ) {
                                Icon(
                                    Icons.Default.Delete,
                                    contentDescription = "Remove poster",
                                    tint = MaterialTheme.colorScheme.onError,
                                    modifier = Modifier.padding(8.dp).size(18.dp)
                                )
                            }
                        }
                    } else {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                Icons.Default.AddPhotoAlternate,
                                contentDescription = null,
                                modifier = Modifier.size(34.dp),
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = "Add wide promotion banner (1.91:1)",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Pinch & crop for crisp display",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
                if (uiState.isUploadingBanner) {
                    UploadProgressBar(
                        progress = uiState.bannerUploadProgress,
                        label = "Uploading poster (${(uiState.bannerUploadProgress * 100).toInt()}%)…"
                    )
                }
            }

            // Basic Details & Type
            OfferInformationSection(
                uiState = uiState,
                onTitleChange = viewModel::updateTitle,
                onDescriptionChange = viewModel::updateDescription,
                onOfferTypeChange = viewModel::updateOfferType
            )

            // Discount Details (available for ALL types — optional for Special Events & Restaurant Specials!)
            DiscountDetailsSection(
                uiState = uiState,
                onDiscountModeChange = viewModel::updateDiscountMode,
                onDiscountPercentageChange = viewModel::updateDiscountPercentageInput,
                onDiscountAmountChange = viewModel::updateDiscountAmountInput,
                onMinimumPurchaseChange = viewModel::updateMinimumPurchaseInput
            )

            // Schedule Section (Flash Sale exact date+time + presets, Event date/time/venue, or standard Validity)
            when {
                uiState.offerType == OfferType.FLASH_SALE -> {
                    FlashSaleScheduleSection(
                        uiState = uiState,
                        onApplyPreset = viewModel::applyFlashSalePreset,
                        onStartDateChange = viewModel::updateStartDate,
                        onEndDateChange = viewModel::updateEndDate,
                        onStartTimeChange = viewModel::updateStartTime,
                        onEndTimeChange = viewModel::updateEndTime
                    )
                }

                uiState.offerType.requiresEventDetails() -> {
                    SpecialEventDetailsSection(
                        uiState = uiState,
                        onTimeChange = viewModel::updateEventTime,
                        onLocationChange = viewModel::updateEventLocation,
                        onStartDateChange = viewModel::updateStartDate,
                        onEndDateChange = viewModel::updateEndDate
                    )
                }

                else -> {
                    ValidityPeriodSection(
                        uiState = uiState,
                        onStartDateChange = viewModel::updateStartDate,
                        onEndDateChange = viewModel::updateEndDate
                    )
                }
            }

            // Product Selection Section
            ProductSelectionSection(
                uiState = uiState,
                onApplyToAll = viewModel::applyToAllProducts,
                onApplyToSpecific = viewModel::applyToSpecificProducts,
                onSetSelectedProducts = viewModel::setSelectedProducts
            )

            // Terms & Conditions
            OutlinedTextField(
                value = uiState.termsAndConditions,
                onValueChange = viewModel::updateTermsAndConditions,
                label = { SingleLineLabel("Terms & conditions (optional)") },
                supportingText = {
                    Text(
                        uiState.termsError ?: "Add exclusions, minimum bill rules, or in-store redemption details."
                    )
                },
                isError = uiState.termsError != null,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                colors = businessTextFieldColors(),
                minLines = 2,
                maxLines = 4
            )

            uiState.errorMessage?.let { errorMessage ->
                AppErrorCard(
                    message = errorMessage,
                    title = "Promotion details need attention",
                    fallbackMessage = "We couldn't save this promotion. Review the details and try again."
                )
            }

            AppPrimaryButton(
                text = if (isEditMode) "Save Changes" else "Publish Promotion",
                onClick = {
                    keyboardController?.hide()
                    viewModel.saveOffer()
                },
                modifier = Modifier.fillMaxWidth(),
                isLoading = uiState.isLoading,
                leadingIcon = Icons.Default.Check
            )

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
private fun OfferInformationSection(
    uiState: AddEditOfferUiState,
    onTitleChange: (String) -> Unit,
    onDescriptionChange: (String) -> Unit,
    onOfferTypeChange: (OfferType) -> Unit
) {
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
                text = "Promotion details",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )

            var offerTypeExpanded by remember { mutableStateOf(false) }
            ExposedDropdownMenuBox(
                expanded = offerTypeExpanded,
                onExpandedChange = { offerTypeExpanded = !offerTypeExpanded }
            ) {
                OutlinedTextField(
                    value = uiState.offerType.displayName(),
                    onValueChange = {},
                    readOnly = true,
                    singleLine = true,
                    label = { SingleLineLabel("Promotion type *") },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = offerTypeExpanded) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .menuAnchor(MenuAnchorType.PrimaryNotEditable),
                    shape = RoundedCornerShape(12.dp),
                    colors = businessTextFieldColors()
                )
                ExposedDropdownMenu(
                    expanded = offerTypeExpanded,
                    onDismissRequest = { offerTypeExpanded = false }
                ) {
                    OfferType.entries.forEach { type ->
                        DropdownMenuItem(
                            text = { Text(type.displayName(), maxLines = 1, overflow = TextOverflow.Ellipsis) },
                            onClick = {
                                onOfferTypeChange(type)
                                offerTypeExpanded = false
                            }
                        )
                    }
                }
            }

            OutlinedTextField(
                value = uiState.title,
                onValueChange = onTitleChange,
                label = { SingleLineLabel("Promotion title *") },
                placeholder = {
                    SingleLinePlaceholder(
                        when (uiState.offerType) {
                            OfferType.FLASH_SALE -> "e.g., 4-Hour Happy Hour Flash Sale"
                            OfferType.SPECIAL_EVENT -> "e.g., Weekend Clearance & Music Fest"
                            else -> "e.g., Flat 30% Off Winter Collection"
                        }
                    )
                },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                colors = businessTextFieldColors(),
                singleLine = true,
                isError = uiState.titleError != null,
                supportingText = uiState.titleError?.let { { Text(it) } },
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words)
            )

            OutlinedTextField(
                value = uiState.description,
                onValueChange = onDescriptionChange,
                label = { SingleLineLabel("Description") },
                placeholder = { SingleLinePlaceholder("Tell nearby shoppers what's included in-store…") },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                colors = businessTextFieldColors(),
                minLines = 2,
                maxLines = 4,
                isError = uiState.descriptionError != null,
                supportingText = uiState.descriptionError?.let { { Text(it) } },
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences)
            )
        }
    }
}

@Composable
private fun DiscountDetailsSection(
    uiState: AddEditOfferUiState,
    onDiscountModeChange: (DiscountMode) -> Unit,
    onDiscountPercentageChange: (String) -> Unit,
    onDiscountAmountChange: (String) -> Unit,
    onMinimumPurchaseChange: (String) -> Unit
) {
    val isOptional = !uiState.offerType.requiresDiscount()
    val availableModes = if (isOptional) {
        listOf(DiscountMode.PERCENTAGE, DiscountMode.FLAT_AMOUNT, DiscountMode.NONE)
    } else {
        listOf(DiscountMode.PERCENTAGE, DiscountMode.FLAT_AMOUNT)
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
            Text(
                text = if (isOptional) "Discount (optional)" else "Discount & pricing *",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )

            LazyRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(availableModes) { mode ->
                    FilterChip(
                        selected = uiState.discountMode == mode,
                        onClick = { onDiscountModeChange(mode) },
                        label = { Text(mode.label, maxLines = 1, softWrap = false) }
                    )
                }
            }

            AnimatedVisibility(
                visible = uiState.discountMode != DiscountMode.NONE,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    if (uiState.discountMode == DiscountMode.PERCENTAGE) {
                        OutlinedTextField(
                            value = uiState.discountPercentageInput,
                            onValueChange = onDiscountPercentageChange,
                            label = { SingleLineLabel("Discount (%) *") },
                            placeholder = { SingleLinePlaceholder("e.g., 25") },
                            trailingIcon = { Text("% OFF", style = MaterialTheme.typography.labelLarge, maxLines = 1, softWrap = false) },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            colors = businessTextFieldColors(),
                            singleLine = true,
                            isError = uiState.discountError != null,
                            supportingText = uiState.discountError?.let { { Text(it) } },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
                        )
                    } else if (uiState.discountMode == DiscountMode.FLAT_AMOUNT) {
                        OutlinedTextField(
                            value = uiState.discountAmountInput,
                            onValueChange = onDiscountAmountChange,
                            label = { SingleLineLabel("Flat discount (₹) *") },
                            placeholder = { SingleLinePlaceholder("e.g., 250") },
                            leadingIcon = { Text("₹", style = MaterialTheme.typography.bodyLarge) },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            colors = businessTextFieldColors(),
                            singleLine = true,
                            isError = uiState.discountError != null,
                            supportingText = uiState.discountError?.let { { Text(it) } },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
                        )
                    }

                    OutlinedTextField(
                        value = uiState.minimumPurchaseInput,
                        onValueChange = onMinimumPurchaseChange,
                        label = { SingleLineLabel("Min purchase (optional)") },
                        leadingIcon = { Text("₹", style = MaterialTheme.typography.bodyLarge) },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        colors = businessTextFieldColors(),
                        singleLine = true,
                        isError = uiState.minimumPurchaseError != null,
                        supportingText = uiState.minimumPurchaseError?.let { { Text(it) } },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
                    )
                }
            }
        }
    }
}

@Composable
private fun FlashSaleScheduleSection(
    uiState: AddEditOfferUiState,
    onApplyPreset: (FlashSalePreset) -> Unit,
    onStartDateChange: (Long) -> Unit,
    onEndDateChange: (Long) -> Unit,
    onStartTimeChange: (Int, Int) -> Unit,
    onEndTimeChange: (Int, Int) -> Unit
) {
    val dealColors = NearZingTheme.colors
    val dateFormat = remember { SimpleDateFormat("dd MMM yyyy", Locale.getDefault()) }
    val timeFormat = remember { SimpleDateFormat("hh:mm a", Locale.getDefault()) }
    var showStartDatePicker by remember { mutableStateOf(false) }
    var showEndDatePicker by remember { mutableStateOf(false) }
    var showStartTimePicker by remember { mutableStateOf(false) }
    var showEndTimePicker by remember { mutableStateOf(false) }

    if (showStartDatePicker) {
        val state = rememberDatePickerState(initialSelectedDateMillis = uiState.startDate)
        DatePickerDialog(
            onDismissRequest = { showStartDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    state.selectedDateMillis?.let(onStartDateChange)
                    showStartDatePicker = false
                }) { Text("OK") }
            },
            dismissButton = {
                TextButton(onClick = { showStartDatePicker = false }) { Text("Cancel") }
            }
        ) { DatePicker(state = state) }
    }

    if (showEndDatePicker) {
        val state = rememberDatePickerState(initialSelectedDateMillis = uiState.endDate)
        DatePickerDialog(
            onDismissRequest = { showEndDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    state.selectedDateMillis?.let(onEndDateChange)
                    showEndDatePicker = false
                }) { Text("OK") }
            },
            dismissButton = {
                TextButton(onClick = { showEndDatePicker = false }) { Text("Cancel") }
            }
        ) { DatePicker(state = state) }
    }

    if (showStartTimePicker) {
        val cal = remember(uiState.startDate) { Calendar.getInstance().apply { timeInMillis = uiState.startDate } }
        val pickerState = rememberTimePickerState(
            initialHour = cal.get(Calendar.HOUR_OF_DAY),
            initialMinute = cal.get(Calendar.MINUTE),
            is24Hour = false
        )
        AlertDialog(
            onDismissRequest = { showStartTimePicker = false },
            title = { Text("Flash Sale start time", fontWeight = FontWeight.Bold) },
            text = { TimePicker(state = pickerState) },
            confirmButton = {
                TextButton(onClick = {
                    onStartTimeChange(pickerState.hour, pickerState.minute)
                    showStartTimePicker = false
                }) { Text("Set Time") }
            },
            dismissButton = {
                TextButton(onClick = { showStartTimePicker = false }) { Text("Cancel") }
            }
        )
    }

    if (showEndTimePicker) {
        val cal = remember(uiState.endDate) { Calendar.getInstance().apply { timeInMillis = uiState.endDate } }
        val pickerState = rememberTimePickerState(
            initialHour = cal.get(Calendar.HOUR_OF_DAY),
            initialMinute = cal.get(Calendar.MINUTE),
            is24Hour = false
        )
        AlertDialog(
            onDismissRequest = { showEndTimePicker = false },
            title = { Text("Flash Sale end time", fontWeight = FontWeight.Bold) },
            text = { TimePicker(state = pickerState) },
            confirmButton = {
                TextButton(onClick = {
                    onEndTimeChange(pickerState.hour, pickerState.minute)
                    showEndTimePicker = false
                }) { Text("Set Time") }
            },
            dismissButton = {
                TextButton(onClick = { showEndTimePicker = false }) { Text("Cancel") }
            }
        )
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, dealColors.flashSale.copy(alpha = 0.4f))
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(Icons.Default.Bolt, contentDescription = null, tint = dealColors.flashSale, modifier = Modifier.size(20.dp))
                Text(
                    text = "Flash sale timing *",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }
            Text(
                text = "Set exact start and end times so shoppers see a live countdown timer.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(FlashSalePreset.entries) { preset ->
                    AssistChip(
                        onClick = { onApplyPreset(preset) },
                        label = { Text(preset.label, maxLines = 1, softWrap = false) }
                    )
                }
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                PickerInputBox(
                    value = dateFormat.format(Date(uiState.startDate)),
                    label = "Start date",
                    icon = Icons.Default.CalendarMonth,
                    modifier = Modifier.weight(1f),
                    onClick = { showStartDatePicker = true }
                )
                PickerInputBox(
                    value = timeFormat.format(Date(uiState.startDate)),
                    label = "Start time",
                    icon = Icons.Default.AccessTime,
                    modifier = Modifier.weight(1f),
                    onClick = { showStartTimePicker = true }
                )
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                PickerInputBox(
                    value = dateFormat.format(Date(uiState.endDate)),
                    label = "End date",
                    icon = Icons.Default.Event,
                    modifier = Modifier.weight(1f),
                    onClick = { showEndDatePicker = true }
                )
                PickerInputBox(
                    value = timeFormat.format(Date(uiState.endDate)),
                    label = "End time",
                    icon = Icons.Default.AccessTime,
                    modifier = Modifier.weight(1f),
                    onClick = { showEndTimePicker = true }
                )
            }

            uiState.datesError?.let { err ->
                Text(err, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
            }
        }
    }
}

@Composable
private fun SpecialEventDetailsSection(
    uiState: AddEditOfferUiState,
    onTimeChange: (String) -> Unit,
    onLocationChange: (String) -> Unit,
    onStartDateChange: (Long) -> Unit,
    onEndDateChange: (Long) -> Unit
) {
    val dateFormat = remember { SimpleDateFormat("dd MMM yyyy", Locale.getDefault()) }
    val parsedTimeRange = remember(uiState.eventTime) { parseEventTimeRange(uiState.eventTime) }
    var showStartDatePicker by remember { mutableStateOf(false) }
    var showEndDatePicker by remember { mutableStateOf(false) }
    var showStartTimePicker by remember { mutableStateOf(false) }
    var showEndTimePicker by remember { mutableStateOf(false) }

    if (showStartDatePicker) {
        val state = rememberDatePickerState(initialSelectedDateMillis = uiState.startDate)
        DatePickerDialog(
            onDismissRequest = { showStartDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    state.selectedDateMillis?.let(onStartDateChange)
                    showStartDatePicker = false
                }) { Text("OK") }
            },
            dismissButton = {
                TextButton(onClick = { showStartDatePicker = false }) { Text("Cancel") }
            }
        ) { DatePicker(state = state) }
    }

    if (showEndDatePicker) {
        val state = rememberDatePickerState(initialSelectedDateMillis = uiState.endDate)
        DatePickerDialog(
            onDismissRequest = { showEndDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    state.selectedDateMillis?.let(onEndDateChange)
                    showEndDatePicker = false
                }) { Text("OK") }
            },
            dismissButton = {
                TextButton(onClick = { showEndDatePicker = false }) { Text("Cancel") }
            }
        ) { DatePicker(state = state) }
    }

    if (showStartTimePicker) {
        val state = rememberTimePickerState(
            initialHour = parsedTimeRange.startHour,
            initialMinute = parsedTimeRange.startMinute,
            is24Hour = false
        )
        AlertDialog(
            onDismissRequest = { showStartTimePicker = false },
            title = { Text("Event start time", fontWeight = FontWeight.Bold) },
            text = { TimePicker(state = state) },
            confirmButton = {
                TextButton(onClick = {
                    onTimeChange(
                        formatEventTimeRange(state.hour, state.minute, parsedTimeRange.endHour, parsedTimeRange.endMinute)
                    )
                    showStartTimePicker = false
                }) { Text("Set Time") }
            },
            dismissButton = {
                TextButton(onClick = { showStartTimePicker = false }) { Text("Cancel") }
            }
        )
    }

    if (showEndTimePicker) {
        val state = rememberTimePickerState(
            initialHour = parsedTimeRange.endHour,
            initialMinute = parsedTimeRange.endMinute,
            is24Hour = false
        )
        AlertDialog(
            onDismissRequest = { showEndTimePicker = false },
            title = { Text("Event end time", fontWeight = FontWeight.Bold) },
            text = { TimePicker(state = state) },
            confirmButton = {
                TextButton(onClick = {
                    onTimeChange(
                        formatEventTimeRange(parsedTimeRange.startHour, parsedTimeRange.startMinute, state.hour, state.minute)
                    )
                    showEndTimePicker = false
                }) { Text("Set Time") }
            },
            dismissButton = {
                TextButton(onClick = { showEndTimePicker = false }) { Text("Cancel") }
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
            Text(
                text = "Event schedule & venue *",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                PickerInputBox(
                    value = dateFormat.format(Date(uiState.startDate)),
                    label = "Start date",
                    icon = Icons.Default.CalendarMonth,
                    modifier = Modifier.weight(1f),
                    onClick = { showStartDatePicker = true }
                )
                PickerInputBox(
                    value = formatEventTime(parsedTimeRange.startHour, parsedTimeRange.startMinute),
                    label = "Start time",
                    icon = Icons.Default.AccessTime,
                    modifier = Modifier.weight(1f),
                    onClick = { showStartTimePicker = true }
                )
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                PickerInputBox(
                    value = dateFormat.format(Date(uiState.endDate)),
                    label = "End date",
                    icon = Icons.Default.Event,
                    modifier = Modifier.weight(1f),
                    onClick = { showEndDatePicker = true }
                )
                PickerInputBox(
                    value = formatEventTime(parsedTimeRange.endHour, parsedTimeRange.endMinute),
                    label = "End time",
                    icon = Icons.Default.AccessTime,
                    modifier = Modifier.weight(1f),
                    onClick = { showEndTimePicker = true }
                )
            }

            (uiState.datesError ?: uiState.eventTimeError)?.let { msg ->
                Text(msg, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
            }

            OutlinedTextField(
                value = uiState.eventLocation,
                onValueChange = onLocationChange,
                label = { SingleLineLabel("Event venue *") },
                placeholder = { SingleLinePlaceholder("e.g., Ground Floor Atrium or Main Storefront") },
                leadingIcon = { Icon(Icons.Default.Place, contentDescription = null) },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                colors = businessTextFieldColors(),
                singleLine = true,
                isError = uiState.eventLocationError != null,
                supportingText = uiState.eventLocationError?.let { { Text(it) } }
            )
        }
    }
}

@Composable
private fun ValidityPeriodSection(
    uiState: AddEditOfferUiState,
    onStartDateChange: (Long) -> Unit,
    onEndDateChange: (Long) -> Unit
) {
    val dateFormat = remember { SimpleDateFormat("dd MMM yyyy", Locale.getDefault()) }
    var showStartDatePicker by remember { mutableStateOf(false) }
    var showEndDatePicker by remember { mutableStateOf(false) }

    if (showStartDatePicker) {
        val state = rememberDatePickerState(initialSelectedDateMillis = uiState.startDate)
        DatePickerDialog(
            onDismissRequest = { showStartDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    state.selectedDateMillis?.let(onStartDateChange)
                    showStartDatePicker = false
                }) { Text("OK") }
            },
            dismissButton = {
                TextButton(onClick = { showStartDatePicker = false }) { Text("Cancel") }
            }
        ) { DatePicker(state = state) }
    }

    if (showEndDatePicker) {
        val state = rememberDatePickerState(initialSelectedDateMillis = uiState.endDate)
        DatePickerDialog(
            onDismissRequest = { showEndDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    state.selectedDateMillis?.let(onEndDateChange)
                    showEndDatePicker = false
                }) { Text("OK") }
            },
            dismissButton = {
                TextButton(onClick = { showEndDatePicker = false }) { Text("Cancel") }
            }
        ) { DatePicker(state = state) }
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
            Text(
                text = "Validity dates *",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                PickerInputBox(
                    value = dateFormat.format(Date(uiState.startDate)),
                    label = "Start date",
                    icon = Icons.Default.CalendarMonth,
                    modifier = Modifier.weight(1f),
                    onClick = { showStartDatePicker = true }
                )
                PickerInputBox(
                    value = dateFormat.format(Date(uiState.endDate)),
                    label = "End date",
                    icon = Icons.Default.Event,
                    modifier = Modifier.weight(1f),
                    onClick = { showEndDatePicker = true }
                )
            }
            uiState.datesError?.let { err ->
                Text(err, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
            }
        }
    }
}

@Composable
private fun PickerInputBox(
    value: String,
    label: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Box(modifier = modifier.clickable(onClick = onClick)) {
        OutlinedTextField(
            value = value,
            onValueChange = {},
            label = { SingleLineLabel(label) },
            leadingIcon = { Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp)) },
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            readOnly = true,
            enabled = false,
            singleLine = true,
            colors = businessTextFieldColors()
        )
    }
}

@Composable
private fun ProductSelectionSection(
    uiState: AddEditOfferUiState,
    onApplyToAll: () -> Unit,
    onApplyToSpecific: () -> Unit,
    onSetSelectedProducts: (Set<String>) -> Unit
) {
    var showProductPicker by remember { mutableStateOf(false) }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "Applies to",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onApplyToAll),
                verticalAlignment = Alignment.CenterVertically
            ) {
                RadioButton(selected = uiState.appliesToAllProducts, onClick = onApplyToAll)
                Text("Entire shop", style = MaterialTheme.typography.bodyMedium)
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(enabled = uiState.availableProducts.isNotEmpty()) {
                        onApplyToSpecific()
                        showProductPicker = true
                    },
                verticalAlignment = Alignment.CenterVertically
            ) {
                RadioButton(
                    selected = !uiState.appliesToAllProducts,
                    onClick = {
                        onApplyToSpecific()
                        showProductPicker = true
                    },
                    enabled = uiState.availableProducts.isNotEmpty()
                )
                Text("Specific products", style = MaterialTheme.typography.bodyMedium)
            }

            when {
                uiState.isProductsLoading -> Row(verticalAlignment = Alignment.CenterVertically) {
                    AppLoadingIndicator(size = 18.dp, strokeWidth = 2.dp)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Loading products…", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }

                uiState.productsError != null -> Text(
                    text = uiState.productsError,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )

                uiState.availableProducts.isEmpty() -> Text(
                    text = "Add products to your catalog to attach product-specific offers.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                !uiState.appliesToAllProducts -> {
                    OutlinedButton(
                        onClick = { showProductPicker = true },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Default.Inventory2, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            if (uiState.selectedProductIds.isEmpty()) {
                                "Select products"
                            } else {
                                "${uiState.selectedProductIds.size} products selected"
                            }
                        )
                    }
                }
            }

            uiState.selectedProductsError?.let { err ->
                Text(err, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
            }
        }
    }

    if (showProductPicker) {
        ProductPickerDialog(
            products = uiState.availableProducts,
            initialSelectedIds = uiState.selectedProductIds.toSet(),
            onDismiss = { showProductPicker = false },
            onApply = { selectedIds ->
                onSetSelectedProducts(selectedIds)
                showProductPicker = false
            }
        )
    }
}

@Composable
private fun ProductPickerDialog(
    products: List<Product>,
    initialSelectedIds: Set<String>,
    onDismiss: () -> Unit,
    onApply: (Set<String>) -> Unit
) {
    var query by remember { mutableStateOf("") }
    var draftSelection by remember(initialSelectedIds, products) {
        mutableStateOf(initialSelectedIds)
    }
    val visibleProducts = remember(query, products) {
        val q = query.trim()
        if (q.isBlank()) products else products.filter { p ->
            p.name.contains(q, ignoreCase = true) || p.category.contains(q, ignoreCase = true)
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background,
            contentColor = MaterialTheme.colorScheme.onBackground
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .imePadding()
            ) {
                TopAppBar(
                    modifier = Modifier.statusBarsPadding(),
                    title = {
                        Column {
                            Text("Select Products", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text(
                                "${draftSelection.size} selected",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    },
                    navigationIcon = {
                        IconButton(onClick = onDismiss) {
                            Icon(Icons.Default.Close, contentDescription = "Close")
                        }
                    }
                )

                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    placeholder = { SingleLinePlaceholder("Search catalog…") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    shape = RoundedCornerShape(12.dp),
                    colors = businessTextFieldColors(),
                    singleLine = true
                )

                Spacer(modifier = Modifier.height(10.dp))

                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(bottom = 16.dp)
                ) {
                    items(visibleProducts, key = { it.id }) { product ->
                        val selected = product.id in draftSelection
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    draftSelection = if (selected) draftSelection - product.id else draftSelection + product.id
                                },
                            shape = RoundedCornerShape(12.dp),
                            color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                NearZingAsyncImage(
                                    imageUrl = product.imageUrls.firstOrNull(),
                                    contentDescription = product.name,
                                    modifier = Modifier.size(44.dp),
                                    shape = RoundedCornerShape(10.dp),
                                    fallbackIcon = Icons.Default.Inventory2
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = product.name,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = buildString {
                                            append(CurrencyFormatter.formatInr(product.price))
                                            if (product.category.isNotBlank()) append(" · ${product.category}")
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Checkbox(
                                    checked = selected,
                                    onCheckedChange = {
                                        draftSelection = if (selected) draftSelection - product.id else draftSelection + product.id
                                    }
                                )
                            }
                        }
                    }
                }

                Surface(
                    tonalElevation = 4.dp,
                    shadowElevation = 6.dp,
                    color = MaterialTheme.colorScheme.surface
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .padding(16.dp)
                    ) {
                        AppPrimaryButton(
                            text = "Apply Selected Products (${draftSelection.size})",
                            onClick = { onApply(draftSelection) },
                            enabled = draftSelection.isNotEmpty(),
                            modifier = Modifier.fillMaxWidth(),
                            leadingIcon = Icons.Default.Check
                        )
                    }
                }
            }
        }
    }
}

private data class EventTimeRange(
    val startHour: Int,
    val startMinute: Int,
    val endHour: Int,
    val endMinute: Int
)

private fun parseEventTimeRange(value: String): EventTimeRange {
    val matches = Regex("(\\d{1,2}):(\\d{2})\\s*([AaPp][Mm])").findAll(value).toList()
    if (matches.size < 2) return EventTimeRange(9, 0, 17, 0)

    fun parse(match: MatchResult): Pair<Int, Int> {
        val hour12 = match.groupValues[1].toIntOrNull()?.coerceIn(1, 12) ?: 9
        val minute = match.groupValues[2].toIntOrNull()?.coerceIn(0, 59) ?: 0
        val isPm = match.groupValues[3].equals("pm", ignoreCase = true)
        val hour24 = when {
            isPm && hour12 < 12 -> hour12 + 12
            !isPm && hour12 == 12 -> 0
            else -> hour12
        }
        return hour24 to minute
    }

    val start = parse(matches[0])
    val end = parse(matches[1])
    return EventTimeRange(start.first, start.second, end.first, end.second)
}

private fun formatEventTimeRange(
    startHour: Int,
    startMinute: Int,
    endHour: Int,
    endMinute: Int
): String = "${formatEventTime(startHour, startMinute)} - ${formatEventTime(endHour, endMinute)}"

private fun formatEventTime(hour: Int, minute: Int): String {
    val suffix = if (hour >= 12) "PM" else "AM"
    val displayHour = when (val normalized = hour % 12) {
        0 -> 12
        else -> normalized
    }
    return String.format(Locale.US, "%02d:%02d %s", displayHour, minute, suffix)
}
