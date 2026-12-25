@file:OptIn(ExperimentalMaterial3Api::class)

package com.dealblink.business.ui.screens.shop

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.GpsFixed
import androidx.compose.material.icons.filled.GpsOff
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.LocalOffer
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.SupportAgent
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.NavController
import com.dealblink.business.ui.components.AppErrorCard
import com.dealblink.business.ui.components.BusinessPullToRefreshBox
import com.dealblink.business.ui.components.SingleLineLabel
import com.dealblink.business.ui.components.SingleLinePlaceholder
import com.dealblink.business.ui.components.businessTextFieldColors
import com.dealblink.shared.core.config.AppConfig
import com.dealblink.shared.core.data.model.Shop
import com.dealblink.shared.core.data.model.VerificationStatus
import com.dealblink.shared.core.data.model.formattedWeeklyHours
import com.dealblink.shared.core.data.model.hasSubmittedVerification
import com.dealblink.shared.core.data.model.hasValidCoordinates
import com.dealblink.shared.core.data.model.isLive
import com.dealblink.shared.core.data.model.isReadyForVerification
import com.dealblink.shared.core.data.model.isUpcoming
import com.dealblink.shared.core.data.model.openStatus
import com.dealblink.shared.core.data.model.verificationChecklist
import com.dealblink.shared.core.error.userFacingMessage
import com.dealblink.shared.core.validation.UrlUtils
import com.dealblink.shared.firebase.repository.AuthRepository
import com.dealblink.shared.firebase.repository.OfferRepository
import com.dealblink.shared.firebase.repository.ProductRepository
import com.dealblink.shared.firebase.repository.ShopRepository
import com.dealblink.shared.ui.components.AppEmptyState
import com.dealblink.shared.ui.components.AppPrimaryButton
import com.dealblink.shared.ui.components.NearZingAsyncImage
import com.dealblink.shared.ui.components.ShopCardSkeleton
import com.dealblink.shared.ui.components.ShopStatusPill
import com.dealblink.shared.ui.components.VerificationStatusBadge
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
import javax.inject.Inject

@Composable
fun ShopProfileScreen(
    navController: NavController,
    onNavigateBack: (() -> Unit)? = null,
    onNavigateToAddEditShop: (Shop?) -> Unit,
    onNavigateToProducts: () -> Unit = { navController.navigate("products") },
    onNavigateToOffers: () -> Unit = { navController.navigate("offers") },
    viewModel: ShopProfileViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    var showVerificationSheet by rememberSaveable { mutableStateOf(false) }

    DisposableEffect(navController) {
        val listener = NavController.OnDestinationChangedListener { _, destination, _ ->
            if (destination.route == "shop_profile") {
                viewModel.loadShopData(isRefresh = false)
            }
        }
        navController.addOnDestinationChangedListener(listener)
        onDispose { navController.removeOnDestinationChangedListener(listener) }
    }

    fun launchSupportVerificationEmail(shop: Shop, regNumber: String) {
        val subject = "Shop Verification Request: ${shop.name}"
        val body = buildString {
            appendLine("Hello ${AppConfig.PARTNER_BRAND_NAME} Team,")
            appendLine()
            appendLine("Please verify my shop listing so our offers go live to nearby shoppers:")
            appendLine("Shop Name: ${shop.name}")
            appendLine("Shop ID: ${shop.id}")
            appendLine("Category: ${shop.category.name}")
            appendLine("City: ${shop.address.city.ifBlank { "Not set" }}")
            appendLine("Phone: ${shop.contactInfo.phone.ifBlank { "Not set" }}")
            if (regNumber.isNotBlank()) {
                appendLine("Business Registration / GSTIN / Udyam: $regNumber")
            }
        }
        val mailUri = Uri.parse(
            "mailto:${AppConfig.SUPPORT_EMAIL}?subject=${Uri.encode(subject)}&body=${Uri.encode(body)}"
        )
        runCatching {
            context.startActivity(Intent(Intent.ACTION_SENDTO, mailUri))
        }
    }

    fun openSafeWebsite(rawUrl: String) {
        val safeUrl = UrlUtils.normalizeSafeWebsiteUrl(rawUrl) ?: return
        runCatching {
            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(safeUrl)))
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Shop Profile",
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                navigationIcon = {
                    if (onNavigateBack != null) {
                        IconButton(onClick = onNavigateBack) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                        }
                    }
                },
                actions = {
                    uiState.shop?.let { shop ->
                        IconButton(onClick = { onNavigateToAddEditShop(shop) }) {
                            Icon(Icons.Default.Edit, contentDescription = "Edit shop")
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        },
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0)
    ) { paddingValues ->
        BusinessPullToRefreshBox(
            isRefreshing = uiState.isRefreshing,
            onRefresh = { viewModel.loadShopData(isRefresh = true) },
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, top = 12.dp, end = 16.dp, bottom = 20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                when {
                    uiState.isLoading && uiState.shop == null -> {
                        item { ShopCardSkeleton() }
                    }

                    uiState.errorMessage != null && uiState.shop == null -> {
                        item {
                            AppErrorCard(
                                message = uiState.errorMessage,
                                title = "Shop profile is temporarily unavailable",
                                fallbackMessage = "We couldn't load your shop profile right now.",
                                onRetry = { viewModel.loadShopData(isRefresh = false) }
                            )
                        }
                    }

                    uiState.shop != null -> {
                        val shop = uiState.shop!!
                        uiState.errorMessage?.let { err ->
                            item {
                                AppErrorCard(
                                    message = err,
                                    title = "Update couldn't be saved",
                                    onRetry = { viewModel.loadShopData(isRefresh = true) }
                                )
                            }
                        }

                        uiState.verificationSuccessMessage?.let { successMsg ->
                            item {
                                val dealColors = NearZingTheme.colors
                                Surface(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(14.dp),
                                    color = dealColors.liveGreenContainer,
                                    contentColor = dealColors.onLiveGreenContainer
                                ) {
                                    Row(
                                        modifier = Modifier.padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Icon(
                                            Icons.Default.CheckCircle,
                                            contentDescription = null,
                                            tint = dealColors.liveGreen,
                                            modifier = Modifier.size(20.dp)
                                        )
                                        Text(
                                            text = successMsg,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = dealColors.onLiveGreenContainer
                                        )
                                    }
                                }
                            }
                        }

                        item {
                            ShopVerificationCard(
                                shop = shop,
                                onCompleteProfile = { onNavigateToAddEditShop(shop) },
                                onOpenVerificationSheet = {
                                    viewModel.clearVerificationMessages()
                                    showVerificationSheet = true
                                }
                            )
                        }

                        item {
                            StorefrontPreviewCard(
                                shop = shop,
                                isUpdatingClosure = uiState.isUpdatingClosure,
                                onToggleTemporarilyClosed = viewModel::toggleTemporarilyClosed,
                                onEditClick = { onNavigateToAddEditShop(shop) }
                            )
                        }

                        item {
                            VisibilitySnapshotCard(
                                productCount = uiState.productCount,
                                activeProductCount = uiState.activeProductCount,
                                livePromotionCount = uiState.livePromotionCount,
                                scheduledPromotionCount = uiState.scheduledPromotionCount,
                                productSpecificPromotionCount = uiState.productSpecificPromotionCount,
                                shopWidePromotionCount = uiState.shopWidePromotionCount,
                                onOpenProducts = onNavigateToProducts,
                                onOpenPromotions = onNavigateToOffers
                            )
                        }

                        item {
                            StoreDetailsCard(
                                shop = shop,
                                onWebsiteClick = ::openSafeWebsite
                            )
                        }

                        item {
                            WeeklyHoursCard(shop = shop)
                        }
                    }

                    else -> {
                        item {
                            AppEmptyState(
                                icon = Icons.Default.Storefront,
                                title = "Create your shop profile",
                                message = "Add your storefront location, opening hours, contact info, and banner so nearby shoppers can find your deals.",
                                actionLabel = "Create Shop",
                                onAction = { onNavigateToAddEditShop(null) }
                            )
                        }
                    }
                }
            }
        }
    }

    if (showVerificationSheet) {
        uiState.shop?.let { shop ->
            VerificationRequestBottomSheet(
                shop = shop,
                isSubmitting = uiState.isSubmittingVerification,
                errorMessage = uiState.verificationErrorMessage,
                onDismiss = {
                    if (!uiState.isSubmittingVerification) showVerificationSheet = false
                },
                onSubmit = { regNumber ->
                    viewModel.submitVerificationRequest(regNumber) {
                        showVerificationSheet = false
                    }
                },
                onFastTrackEmail = { regNumber ->
                    launchSupportVerificationEmail(shop, regNumber)
                }
            )
        }
    }
}

@Composable
private fun ShopVerificationCard(
    shop: Shop,
    onCompleteProfile: () -> Unit,
    onOpenVerificationSheet: () -> Unit
) {
    val dealColors = NearZingTheme.colors
    val checklist = remember(shop) { shop.verificationChecklist() }
    val isReady = remember(shop) { shop.isReadyForVerification() }
    val hasSubmitted = shop.hasSubmittedVerification()

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(
            width = 1.dp,
            color = if (shop.verificationStatus == VerificationStatus.VERIFIED) {
                dealColors.liveGreen.copy(alpha = 0.4f)
            } else {
                MaterialTheme.colorScheme.outlineVariant
            }
        )
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Default.VerifiedUser,
                        contentDescription = null,
                        tint = if (shop.verificationStatus == VerificationStatus.VERIFIED) {
                            dealColors.liveGreen
                        } else {
                            MaterialTheme.colorScheme.primary
                        },
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = "Shop verification",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                VerificationStatusBadge(status = shop.verificationStatus)
            }

            val statusMessage = when (shop.verificationStatus) {
                VerificationStatus.VERIFIED ->
                    "Verified Partner — Your shop and live offers are visible to nearby shoppers on ${AppConfig.APP_BRAND_NAME}."
                VerificationStatus.PENDING -> if (hasSubmitted) {
                    "Verification Requested — In Review (typically 2–4 hrs). Once approved by the ${AppConfig.APP_BRAND_NAME} team, your shop and live deals appear automatically to nearby shoppers."
                } else {
                    "Under Review (typically 2–4 hrs) — Complete the checklist below and submit your shop so the ${AppConfig.APP_BRAND_NAME} team can approve your storefront."
                }
                VerificationStatus.REJECTED ->
                    shop.verificationNote.ifBlank {
                        "Your previous verification needs an update. Please review your shop details, map pin, and phone number, then resubmit."
                    }
                VerificationStatus.SUSPENDED ->
                    shop.verificationNote.ifBlank {
                        "Your shop listing is currently suspended. Please reach out to ${AppConfig.SUPPORT_EMAIL} for assistance."
                    }
            }

            Text(
                text = statusMessage,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            if (shop.verificationStatus != VerificationStatus.VERIFIED) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "Verification checklist (${checklist.count { it.isComplete }}/${checklist.size})",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        checklist.forEach { item ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = if (item.isComplete) {
                                        Icons.Default.CheckCircle
                                    } else {
                                        Icons.Default.RadioButtonUnchecked
                                    },
                                    contentDescription = null,
                                    tint = if (item.isComplete) {
                                        dealColors.liveGreen
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = item.label,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (item.isComplete) {
                                        MaterialTheme.colorScheme.onSurface
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    }
                                )
                            }
                        }
                    }
                }

                if (shop.businessRegistrationNumber.isNotBlank()) {
                    Text(
                        text = "Registration ID on file: ${shop.businessRegistrationNumber}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (!isReady) {
                        OutlinedButton(
                            onClick = onCompleteProfile,
                            modifier = Modifier
                                .weight(1f)
                                .height(44.dp),
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp)
                        ) {
                            Text(
                                text = "Complete Profile",
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Button(
                        onClick = onOpenVerificationSheet,
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp),
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp)
                    ) {
                        val ctaLabel = when {
                            shop.verificationStatus == VerificationStatus.REJECTED -> "Update & Resubmit"
                            hasSubmitted -> "View / Fast-Track"
                            else -> "Request Verification"
                        }
                        Text(
                            text = ctaLabel,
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

@Composable
private fun VerificationRequestBottomSheet(
    shop: Shop,
    isSubmitting: Boolean,
    errorMessage: String?,
    onDismiss: () -> Unit,
    onSubmit: (String) -> Unit,
    onFastTrackEmail: (String) -> Unit
) {
    var registrationNumber by rememberSaveable(shop.id, shop.businessRegistrationNumber) {
        mutableStateOf(shop.businessRegistrationNumber)
    }
    val dealColors = NearZingTheme.colors
    val isReady = remember(shop) { shop.isReadyForVerification() }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .imePadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Submit shop for verification",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )

            Text(
                text = "Our team checks your shop location, storefront photo, and phone number to keep ${AppConfig.APP_BRAND_NAME} trustworthy for nearby shoppers (usually within 2–4 hours).",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            if (!isReady) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    color = dealColors.warningAmberContainer
                ) {
                    Text(
                        text = "Tip: Adding a storefront banner, map pin, phone number, and opening hours helps us approve your shop much faster.",
                        style = MaterialTheme.typography.bodySmall,
                        color = dealColors.onWarningAmberContainer,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }

            OutlinedTextField(
                value = registrationNumber,
                onValueChange = { if (it.length <= 40) registrationNumber = it },
                label = { SingleLineLabel("GSTIN / Shop Act / Udyam (optional)") },
                placeholder = { SingleLinePlaceholder("e.g., 29ABCDE1234F1Z5") },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                colors = businessTextFieldColors(),
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Characters,
                    imeAction = ImeAction.Done
                ),
                modifier = Modifier.fillMaxWidth()
            )

            errorMessage?.let { err ->
                AppErrorCard(
                    message = err,
                    title = "Couldn't submit right now"
                )
            }

            AppPrimaryButton(
                text = if (shop.hasSubmittedVerification()) "Update & Resubmit Request" else "Submit for Verification",
                onClick = { onSubmit(registrationNumber.trim()) },
                modifier = Modifier.fillMaxWidth(),
                isLoading = isSubmitting,
                leadingIcon = Icons.Default.VerifiedUser
            )

            OutlinedButton(
                onClick = { onFastTrackEmail(registrationNumber.trim()) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp),
                enabled = !isSubmitting,
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(
                    Icons.Default.SupportAgent,
                    contentDescription = null,
                    modifier = Modifier.size(17.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Fast-Track via Partner Support",
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}

@Composable
private fun StorefrontPreviewCard(
    shop: Shop,
    isUpdatingClosure: Boolean,
    onToggleTemporarilyClosed: (Boolean) -> Unit,
    onEditClick: () -> Unit
) {
    val openStatus = shop.openStatus()
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(144.dp)
            ) {
                NearZingAsyncImage(
                    imageUrl = shop.bannerUrl,
                    contentDescription = "${shop.name} banner",
                    modifier = Modifier.fillMaxSize(),
                    shape = RoundedCornerShape(topStart = 14.dp, topEnd = 14.dp),
                    fallbackIcon = Icons.Default.Storefront
                )
                Row(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    VerificationStatusBadge(status = shop.verificationStatus)
                }
            }

            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    NearZingAsyncImage(
                        imageUrl = shop.logoUrl,
                        contentDescription = "${shop.name} logo",
                        modifier = Modifier.size(44.dp),
                        shape = CircleShape,
                        fallbackIcon = Icons.Default.Storefront
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = shop.name,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        val categoryText = buildString {
                            append(shop.category.name)
                            if (shop.subcategory.isNotBlank()) append(" · ${shop.subcategory}")
                            append(" · ${shop.shopType.displayName()}")
                        }
                        Text(
                            text = categoryText,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ShopStatusPill(openStatus = openStatus)
                    if (openStatus.detail.isNotBlank() && !openStatus.isTemporarilyClosed) {
                        Text(
                            text = openStatus.detail,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                if (shop.description.isNotBlank()) {
                    Text(
                        text = shop.description,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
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
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = if (shop.temporarilyClosed) {
                                "Shoppers currently see your store as closed"
                            } else {
                                "Switch on anytime you close unexpectedly"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = shop.temporarilyClosed,
                        onCheckedChange = onToggleTemporarilyClosed,
                        enabled = !isUpdatingClosure
                    )
                }

                Button(
                    onClick = onEditClick,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(17.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Edit Shop Details", fontWeight = FontWeight.SemiBold, maxLines = 1, softWrap = false)
                }
            }
        }
    }
}

@Composable
private fun StoreDetailsCard(
    shop: Shop,
    onWebsiteClick: (String) -> Unit
) {
    val dealColors = NearZingTheme.colors
    val fullAddress = shop.address.formattedAddress.ifBlank {
        listOf(shop.address.street, shop.address.city, shop.address.state, shop.address.zipCode, shop.address.country)
            .filter { it.isNotBlank() }
            .joinToString(", ")
    }
    val venueLine = listOf(shop.mallName, shop.floorOrUnit)
        .filter { it.isNotBlank() }
        .joinToString(" · ")

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "Location & contact",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )

            DetailInfoRow(
                icon = Icons.Default.LocationOn,
                label = "Address",
                value = fullAddress.ifBlank { "Address not set" }
            )

            if (venueLine.isNotBlank()) {
                DetailInfoRow(
                    icon = Icons.Default.Storefront,
                    label = "Mall / Unit",
                    value = venueLine
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val pinned = shop.hasValidCoordinates()
                Icon(
                    imageVector = if (pinned) Icons.Default.GpsFixed else Icons.Default.GpsOff,
                    contentDescription = null,
                    tint = if (pinned) dealColors.liveGreen else MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(17.dp)
                )
                Text(
                    text = if (pinned) {
                        "GPS pin verified (${String.format("%.4f", shop.address.latitude)}, ${String.format("%.4f", shop.address.longitude)})"
                    } else {
                        "GPS pin missing — edit shop to pin on map"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = if (pinned) dealColors.liveGreen else MaterialTheme.colorScheme.error,
                    fontWeight = FontWeight.Medium
                )
            }

            if (shop.contactInfo.phone.isNotBlank()) {
                DetailInfoRow(
                    icon = Icons.Default.Call,
                    label = "Phone",
                    value = shop.contactInfo.phone
                )
            }
            if (shop.whatsappNumber.isNotBlank()) {
                DetailInfoRow(
                    icon = Icons.AutoMirrored.Filled.Chat,
                    label = "WhatsApp",
                    value = shop.whatsappNumber
                )
            }
            if (shop.contactInfo.email.isNotBlank()) {
                DetailInfoRow(
                    icon = Icons.Default.Email,
                    label = "Email",
                    value = shop.contactInfo.email
                )
            }
            if (shop.contactInfo.website.isNotBlank()) {
                val safeWebsite = UrlUtils.normalizeSafeWebsiteUrl(shop.contactInfo.website)
                DetailInfoRow(
                    icon = Icons.Default.Language,
                    label = "Website",
                    value = shop.contactInfo.website,
                    onClick = if (safeWebsite != null) {
                        { onWebsiteClick(safeWebsite) }
                    } else null
                )
            }
        }
    }
}

@Composable
private fun DetailInfoRow(
    icon: ImageVector,
    label: String,
    value: String,
    onClick: (() -> Unit)? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(18.dp)
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = value,
                style = MaterialTheme.typography.bodyMedium,
                color = if (onClick != null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
private fun WeeklyHoursCard(shop: Shop) {
    val weeklyHours = shop.formattedWeeklyHours()
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Schedule,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = "Weekly opening hours",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            weeklyHours.forEach { (day, hoursText) ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = day,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = hoursText,
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (hoursText == "Closed") {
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

@Composable
fun VisibilitySnapshotCard(
    productCount: Int,
    activeProductCount: Int,
    livePromotionCount: Int,
    scheduledPromotionCount: Int,
    productSpecificPromotionCount: Int,
    shopWidePromotionCount: Int,
    onOpenProducts: () -> Unit,
    onOpenPromotions: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface,
            contentColor = MaterialTheme.colorScheme.onSurface
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "Visibility snapshot",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Max),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    onClick = onOpenProducts,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Inventory2, contentDescription = null, modifier = Modifier.size(15.dp), tint = MaterialTheme.colorScheme.primary)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Products", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurface, maxLines = 1)
                        }
                        Text(
                            text = "$activeProductCount active / $productCount total",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Manage catalog",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }

                Surface(
                    onClick = onOpenPromotions,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.LocalOffer, contentDescription = null, modifier = Modifier.size(15.dp), tint = MaterialTheme.colorScheme.primary)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Promotions", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurface, maxLines = 1)
                        }
                        Text(
                            text = "$livePromotionCount live · $scheduledPromotionCount scheduled",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "$shopWidePromotionCount shop-wide, $productSpecificPromotionCount product",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

data class ShopProfileUiState(
    val isLoading: Boolean = true,
    val isRefreshing: Boolean = false,
    val isUpdatingClosure: Boolean = false,
    val isSubmittingVerification: Boolean = false,
    val errorMessage: String? = null,
    val verificationErrorMessage: String? = null,
    val verificationSuccessMessage: String? = null,
    val shop: Shop? = null,
    val productCount: Int = 0,
    val activeProductCount: Int = 0,
    val livePromotionCount: Int = 0,
    val scheduledPromotionCount: Int = 0,
    val productSpecificPromotionCount: Int = 0,
    val shopWidePromotionCount: Int = 0
)

@HiltViewModel
class ShopProfileViewModel @Inject constructor(
    private val authRepository: AuthRepository,
    private val shopRepository: ShopRepository,
    private val productRepository: ProductRepository,
    private val offerRepository: OfferRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(ShopProfileUiState())
    val uiState: StateFlow<ShopProfileUiState> = _uiState.asStateFlow()

    init {
        loadShopData(isRefresh = false)
    }

    fun clearVerificationMessages() {
        _uiState.update { it.copy(verificationErrorMessage = null, verificationSuccessMessage = null) }
    }

    fun loadShopData(isRefresh: Boolean = false) {
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isLoading = !isRefresh && it.shop == null,
                    isRefreshing = isRefresh,
                    errorMessage = null
                )
            }

            val user = authRepository.currentUser.first()
            if (user == null) {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        isRefreshing = false,
                        errorMessage = "Please sign in to continue."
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
                                shop = null,
                                productCount = 0,
                                activeProductCount = 0,
                                livePromotionCount = 0,
                                scheduledPromotionCount = 0,
                                productSpecificPromotionCount = 0,
                                shopWidePromotionCount = 0
                            )
                        }
                        return@onSuccess
                    }

                    val (products, offers) = coroutineScope {
                        val productsDeferred = async { productRepository.getAllProductsByShop(shop.id).getOrDefault(emptyList()) }
                        val offersDeferred = async { offerRepository.getAllOffersByShop(shop.id).getOrDefault(emptyList()) }
                        productsDeferred.await() to offersDeferred.await()
                    }

                    val activeProductsCount = products.count { it.isAvailable }
                    val livePromotions = offers.filter { it.isLive() }
                    val scheduledPromotions = offers.filter { it.isUpcoming() }
                    val visiblePromotions = livePromotions + scheduledPromotions
                    val productSpecificPromotionCount = visiblePromotions.count { it.productIds.isNotEmpty() }
                    val shopWidePromotionCount = visiblePromotions.count { it.productIds.isEmpty() }

                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            isRefreshing = false,
                            shop = shop,
                            productCount = products.size,
                            activeProductCount = activeProductsCount,
                            livePromotionCount = livePromotions.size,
                            scheduledPromotionCount = scheduledPromotions.size,
                            productSpecificPromotionCount = productSpecificPromotionCount,
                            shopWidePromotionCount = shopWidePromotionCount
                        )
                    }
                }
                .onFailure { exception ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            isRefreshing = false,
                            errorMessage = exception.userFacingMessage("We couldn't load your shop profile.")
                        )
                    }
                }
        }
    }

    fun toggleTemporarilyClosed(closed: Boolean) {
        val currentShop = _uiState.value.shop ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(isUpdatingClosure = true, errorMessage = null) }
            shopRepository.updateShop(currentShop.copy(temporarilyClosed = closed))
                .onSuccess { updatedShop ->
                    _uiState.update {
                        it.copy(
                            isUpdatingClosure = false,
                            shop = updatedShop
                        )
                    }
                }
                .onFailure { exception ->
                    _uiState.update {
                        it.copy(
                            isUpdatingClosure = false,
                            errorMessage = exception.userFacingMessage("Could not update store status.")
                        )
                    }
                }
        }
    }

    fun submitVerificationRequest(registrationNumber: String, onSuccess: () -> Unit = {}) {
        val currentShop = _uiState.value.shop ?: return
        val trimmedReg = registrationNumber.trim()
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isSubmittingVerification = true,
                    verificationErrorMessage = null,
                    verificationSuccessMessage = null
                )
            }
            shopRepository.submitVerificationRequest(currentShop.id, trimmedReg)
                .onSuccess {
                    val now = System.currentTimeMillis()
                    _uiState.update { state ->
                        state.copy(
                            isSubmittingVerification = false,
                            shop = state.shop?.copy(
                                businessRegistrationNumber = trimmedReg,
                                verificationSubmittedAt = now
                            ),
                            verificationSuccessMessage = "Verification request submitted! Our team typically reviews shops within 2–4 hours."
                        )
                    }
                    onSuccess()
                }
                .onFailure { exception ->
                    _uiState.update {
                        it.copy(
                            isSubmittingVerification = false,
                            verificationErrorMessage = exception.userFacingMessage(
                                "We couldn't submit your verification request right now. Please try again."
                            )
                        )
                    }
                }
        }
    }
}
