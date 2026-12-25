@file:OptIn(ExperimentalMaterial3Api::class)

package com.dealblink.business.ui.screens.dashboard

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddBox
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Celebration
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.LocalOffer
import androidx.compose.material.icons.filled.PauseCircleOutline
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.outlined.HourglassEmpty
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.LocalOffer
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.dealblink.business.ui.components.AppErrorCard
import com.dealblink.business.ui.components.BusinessPullToRefreshBox
import com.dealblink.shared.core.config.AppConfig
import com.dealblink.shared.core.data.model.Offer
import com.dealblink.shared.core.data.model.OfferType
import com.dealblink.shared.core.data.model.Shop
import com.dealblink.shared.core.data.model.VerificationStatus
import com.dealblink.shared.core.data.model.discountBadgeText
import com.dealblink.shared.core.data.model.hasSubmittedVerification
import com.dealblink.shared.core.data.model.isReadyForVerification
import com.dealblink.shared.core.data.model.openStatus
import com.dealblink.shared.ui.components.DiscountBadge
import com.dealblink.shared.ui.components.FlashSaleCountdownBadge
import com.dealblink.shared.ui.components.NearZingAsyncImage
import com.dealblink.shared.ui.components.SectionHeader
import com.dealblink.shared.ui.components.ShimmerBox
import com.dealblink.shared.ui.components.ShopStatusPill
import com.dealblink.shared.ui.components.VerificationStatusBadge
import com.dealblink.shared.ui.theme.NearZingTheme

@Composable
fun DashboardScreen(
    onNavigateToProfile: () -> Unit,
    onNavigateToShopProfile: () -> Unit,
    onNavigateToCreateShop: () -> Unit,
    onNavigateToProducts: () -> Unit,
    onNavigateToAddProduct: () -> Unit,
    onNavigateToOffers: () -> Unit,
    onNavigateToAddOffer: (OfferType?) -> Unit,
    viewModel: DashboardViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()

    Scaffold(
        topBar = {
            DashboardTopBar(
                shop = uiState.shop,
                ownerName = uiState.user?.name.orEmpty(),
                onProfileClick = onNavigateToProfile
            )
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
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    start = 16.dp,
                    top = 12.dp,
                    end = 16.dp,
                    bottom = 20.dp
                ),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (uiState.isLoading && uiState.shop == null) {
                    item { DashboardSkeleton() }
                    return@LazyColumn
                }

                uiState.errorMessage?.let { errorMessage ->
                    item {
                        AppErrorCard(
                            message = errorMessage,
                            title = "Business overview is temporarily unavailable",
                            fallbackMessage = "We couldn't load your business overview.",
                            onRetry = viewModel::refresh
                        )
                    }
                }

                val shop = uiState.shop
                if (shop == null && !uiState.isLoading && uiState.errorMessage == null) {
                    item {
                        ShopSetupCard(onCreateShop = onNavigateToCreateShop)
                    }
                } else if (shop != null) {
                    if (shop.verificationStatus != VerificationStatus.VERIFIED) {
                        item {
                            VerificationNoticeBanner(
                                shop = shop,
                                onReviewShop = onNavigateToShopProfile
                            )
                        }
                    }

                    item {
                        SectionHeader(
                            title = "Quick create",
                            subtitle = "Publish a deal or product in seconds"
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        QuickCreateGrid(
                            onNewFlashSale = { onNavigateToAddOffer(OfferType.FLASH_SALE) },
                            onNewOffer = { onNavigateToAddOffer(OfferType.DISCOUNT) },
                            onNewEvent = { onNavigateToAddOffer(OfferType.SPECIAL_EVENT) },
                            onNewProduct = onNavigateToAddProduct
                        )
                    }

                    item {
                        SectionHeader(
                            title = "Store performance",
                            subtitle = "Live status of your listings"
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        KpiOverviewGrid(
                            uiState = uiState,
                            onProductsClick = onNavigateToProducts,
                            onOffersClick = onNavigateToOffers
                        )
                    }

                    if (uiState.liveFlashSales.isNotEmpty()) {
                        item {
                            SectionHeader(
                                title = "Active flash sales",
                                actionLabel = "Manage all",
                                onActionClick = onNavigateToOffers
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                uiState.liveFlashSales.take(3).forEach { offer ->
                                    LiveFlashSaleRow(offer = offer, onClick = onNavigateToOffers)
                                }
                            }
                        }
                    }

                    item {
                        SectionHeader(title = "Manage your shop")
                        Spacer(modifier = Modifier.height(10.dp))
                        ManagementList(
                            shop = shop,
                            uiState = uiState,
                            onProductsClick = onNavigateToProducts,
                            onPromotionsClick = onNavigateToOffers,
                            onEditShop = onNavigateToShopProfile
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DashboardTopBar(
    shop: Shop?,
    ownerName: String,
    onProfileClick: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
        shadowElevation = 1.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (shop != null && shop.logoUrl.isNotBlank()) {
                    NearZingAsyncImage(
                        imageUrl = shop.logoUrl,
                        contentDescription = shop.name,
                        modifier = Modifier.size(36.dp),
                        shape = CircleShape,
                        fallbackIcon = Icons.Default.Storefront
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = shop?.name?.ifBlank { AppConfig.PARTNER_BRAND_NAME }
                            ?: if (ownerName.isNotBlank()) "Hi, $ownerName" else AppConfig.PARTNER_BRAND_NAME,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    if (shop != null) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            VerificationStatusBadge(status = shop.verificationStatus)
                            ShopStatusPill(openStatus = shop.openStatus())
                        }
                    } else {
                        Text(
                            text = "Complete shop setup to go live",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            Surface(
                onClick = onProfileClick,
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier
                    .padding(start = 10.dp)
                    .size(36.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Default.Person,
                        contentDescription = "Account and settings",
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun VerificationNoticeBanner(
    shop: Shop,
    onReviewShop: () -> Unit
) {
    val dealColors = NearZingTheme.colors
    val (bg, fg, icon, title, message) = when (shop.verificationStatus) {
        VerificationStatus.PENDING -> when {
            shop.hasSubmittedVerification() -> Quintuple(
                dealColors.warningAmberContainer,
                dealColors.onWarningAmberContainer,
                Icons.Outlined.Info,
                "Verification request in review",
                "Submitted to the ${AppConfig.APP_BRAND_NAME} team (typically 2–4 hrs). Tap to check status or fast-track via support."
            )
            shop.isReadyForVerification() -> Quintuple(
                MaterialTheme.colorScheme.primaryContainer,
                MaterialTheme.colorScheme.onPrimaryContainer,
                Icons.Outlined.Info,
                "Ready to verify your shop",
                "Your shop profile is complete. Tap to submit for verification so nearby shoppers can discover your deals."
            )
            else -> Quintuple(
                dealColors.warningAmberContainer,
                dealColors.onWarningAmberContainer,
                Icons.Outlined.Info,
                "Complete shop verification",
                "Finish your shop checklist and submit for review. Once verified, your shop & offers go live to nearby shoppers."
            )
        }
        VerificationStatus.REJECTED -> Quintuple(
            MaterialTheme.colorScheme.errorContainer,
            MaterialTheme.colorScheme.onErrorContainer,
            Icons.Outlined.WarningAmber,
            "Verification needs attention",
            shop.verificationNote.ifBlank {
                "Please review your shop address, map pin, and contact details, then resubmit for verification."
            }
        )
        VerificationStatus.SUSPENDED -> Quintuple(
            dealColors.expiredContainer,
            dealColors.onExpiredContainer,
            Icons.Outlined.WarningAmber,
            "Shop temporarily suspended",
            shop.verificationNote.ifBlank {
                "Your shop is currently hidden from shoppers. Check your shop profile or contact ${AppConfig.SUPPORT_EMAIL}."
            }
        )
        VerificationStatus.VERIFIED -> return
    }

    Surface(
        onClick = onReviewShop,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = bg,
        contentColor = fg
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.Top
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = fg,
                modifier = Modifier.size(22.dp)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = fg
                )
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodySmall,
                    color = fg.copy(alpha = 0.9f)
                )
            }
            Icon(
                imageVector = Icons.Default.ChevronRight,
                contentDescription = null,
                tint = fg
            )
        }
    }
}

private data class Quintuple<A, B, C, D, E>(
    val first: A,
    val second: B,
    val third: C,
    val fourth: D,
    val fifth: E
)

@Composable
private fun QuickCreateGrid(
    onNewFlashSale: () -> Unit,
    onNewOffer: () -> Unit,
    onNewEvent: () -> Unit,
    onNewProduct: () -> Unit
) {
    val dealColors = NearZingTheme.colors
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            QuickActionTile(
                modifier = Modifier.weight(1f),
                title = "Flash Sale",
                subtitle = "Timed urgency drop",
                icon = Icons.Default.Bolt,
                containerColor = dealColors.flashSaleContainer,
                contentColor = dealColors.onFlashSaleContainer,
                onClick = onNewFlashSale
            )
            QuickActionTile(
                modifier = Modifier.weight(1f),
                title = "New Offer",
                subtitle = "% or flat ₹ off",
                icon = Icons.Default.LocalOffer,
                containerColor = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                onClick = onNewOffer
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            QuickActionTile(
                modifier = Modifier.weight(1f),
                title = "In-Store Event",
                subtitle = "Promo or sale event",
                icon = Icons.Default.Celebration,
                containerColor = dealColors.eventPurpleContainer,
                contentColor = dealColors.onEventPurpleContainer,
                onClick = onNewEvent
            )
            QuickActionTile(
                modifier = Modifier.weight(1f),
                title = "Add Product",
                subtitle = "Update catalog",
                icon = Icons.Default.AddBox,
                containerColor = dealColors.liveGreenContainer,
                contentColor = dealColors.onLiveGreenContainer,
                onClick = onNewProduct
            )
        }
    }
}

@Composable
private fun QuickActionTile(
    modifier: Modifier,
    title: String,
    subtitle: String,
    icon: ImageVector,
    containerColor: Color,
    contentColor: Color,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = containerColor,
        contentColor = contentColor
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(19.dp)
            )
            Spacer(modifier = Modifier.width(9.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = contentColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = contentColor.copy(alpha = 0.8f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun KpiOverviewGrid(
    uiState: DashboardUiState,
    onProductsClick: () -> Unit,
    onOffersClick: () -> Unit
) {
    val dealColors = NearZingTheme.colors
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            KpiCard(
                modifier = Modifier.weight(1f),
                label = "Live Offers",
                value = uiState.activeOffersCount.toString(),
                footnote = if (uiState.liveFlashSalesCount > 0) {
                    "${uiState.liveFlashSalesCount} flash live"
                } else {
                    "Visible now"
                },
                icon = Icons.Default.LocalOffer,
                accentColor = dealColors.liveGreen,
                onClick = onOffersClick
            )
            KpiCard(
                modifier = Modifier.weight(1f),
                label = "Products",
                value = uiState.productCount.toString(),
                footnote = "${uiState.activeProductCount} available",
                icon = Icons.Default.Inventory2,
                accentColor = MaterialTheme.colorScheme.primary,
                onClick = onProductsClick
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            MiniKpiPill(
                modifier = Modifier.weight(1f),
                label = "Scheduled",
                count = uiState.scheduledPromotionsCount,
                icon = Icons.Default.Schedule,
                tint = MaterialTheme.colorScheme.primary,
                onClick = onOffersClick
            )
            MiniKpiPill(
                modifier = Modifier.weight(1f),
                label = "Paused",
                count = uiState.pausedPromotionsCount,
                icon = Icons.Default.PauseCircleOutline,
                tint = dealColors.warningAmber,
                onClick = onOffersClick
            )
            MiniKpiPill(
                modifier = Modifier.weight(1f),
                label = "Expired",
                count = uiState.expiredPromotionsCount,
                icon = Icons.Outlined.HourglassEmpty,
                tint = dealColors.expiredNeutral,
                onClick = onOffersClick
            )
        }
    }
}

@Composable
private fun KpiCard(
    modifier: Modifier,
    label: String,
    value: String,
    footnote: String,
    icon: ImageVector,
    accentColor: Color,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(18.dp)
                )
            }
            Text(
                text = value,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = footnote,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun MiniKpiPill(
    modifier: Modifier,
    label: String,
    count: Int,
    icon: ImageVector,
    tint: Color,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(15.dp))
                Text(
                    text = count.toString(),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun LiveFlashSaleRow(
    offer: Offer,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            DiscountBadge(text = offer.discountBadgeText(), isFlashSale = true)
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = offer.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(4.dp))
                FlashSaleCountdownBadge(offer = offer)
            }
            Icon(
                imageVector = Icons.Default.ChevronRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun ManagementList(
    shop: Shop,
    uiState: DashboardUiState,
    onProductsClick: () -> Unit,
    onPromotionsClick: () -> Unit,
    onEditShop: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column {
            ManagementRow(
                title = "Promotions & Events",
                subtitle = "${uiState.activeOffersCount} live · ${uiState.scheduledPromotionsCount} scheduled",
                icon = Icons.Outlined.LocalOffer,
                onClick = onPromotionsClick
            )
            HorizontalDivider(
                modifier = Modifier.padding(start = 64.dp),
                color = MaterialTheme.colorScheme.outlineVariant
            )
            ManagementRow(
                title = "Product Catalog",
                subtitle = "${uiState.activeProductCount} of ${uiState.productCount} items visible in-store",
                icon = Icons.Outlined.Inventory2,
                onClick = onProductsClick
            )
            HorizontalDivider(
                modifier = Modifier.padding(start = 64.dp),
                color = MaterialTheme.colorScheme.outlineVariant
            )
            ManagementRow(
                title = "Shop Profile & Hours",
                subtitle = shop.address.city.ifBlank { "Location, hours, banner & contact info" },
                icon = Icons.Outlined.Storefront,
                onClick = onEditShop
            )
        }
    }
}

@Composable
private fun ShopSetupCard(onCreateShop: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
        shape = RoundedCornerShape(18.dp)
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Icons.Default.Storefront,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(32.dp)
            )
            Text(
                text = "Set up your shop to go live",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onPrimaryContainer
            )
            Text(
                text = "Pin your shop location, add opening hours, contact info, and a storefront banner so nearby shoppers can discover your offers.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
            )
            Spacer(modifier = Modifier.height(4.dp))
            Button(
                onClick = onCreateShop,
                modifier = Modifier.height(44.dp),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text("Create Shop Profile", fontWeight = FontWeight.SemiBold, maxLines = 1, softWrap = false)
            }
        }
    }
}

@Composable
private fun ManagementRow(
    title: String,
    subtitle: String,
    icon: ImageVector,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(
            modifier = Modifier.size(34.dp),
            shape = RoundedCornerShape(9.dp),
            color = MaterialTheme.colorScheme.primaryContainer
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.padding(8.dp)
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Icon(
            imageVector = Icons.Default.ChevronRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun DashboardSkeleton() {
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            ShimmerBox(modifier = Modifier.weight(1f).height(76.dp), shape = RoundedCornerShape(14.dp))
            ShimmerBox(modifier = Modifier.weight(1f).height(76.dp), shape = RoundedCornerShape(14.dp))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            ShimmerBox(modifier = Modifier.weight(1f).height(106.dp), shape = RoundedCornerShape(16.dp))
            ShimmerBox(modifier = Modifier.weight(1f).height(106.dp), shape = RoundedCornerShape(16.dp))
        }
        ShimmerBox(modifier = Modifier.fillMaxWidth().height(180.dp), shape = RoundedCornerShape(16.dp))
    }
}
