package com.dealblink.shared.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dealblink.shared.core.data.model.Offer
import com.dealblink.shared.core.data.model.OfferStatus
import com.dealblink.shared.core.data.model.ShopOpenStatus
import com.dealblink.shared.core.data.model.VerificationStatus
import com.dealblink.shared.core.data.model.formattedCountdown
import com.dealblink.shared.core.data.model.remainingMillis
import com.dealblink.shared.core.format.CurrencyFormatter
import com.dealblink.shared.core.location.GeoUtils
import com.dealblink.shared.ui.theme.NearZingTheme
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

@Composable
fun DiscountBadge(
    text: String,
    modifier: Modifier = Modifier,
    isFlashSale: Boolean = false
) {
    if (text.isBlank()) return
    val dealColors = NearZingTheme.colors
    val bgColor = if (isFlashSale) dealColors.flashSale else dealColors.discountBadge
    val contentColor = if (isFlashSale) dealColors.onFlashSale else dealColors.onDiscountBadge

    Surface(
        modifier = modifier,
        color = bgColor,
        contentColor = contentColor,
        shape = RoundedCornerShape(7.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            if (isFlashSale) {
                Icon(
                    imageVector = Icons.Default.Bolt,
                    contentDescription = null,
                    modifier = Modifier.size(12.dp),
                    tint = contentColor
                )
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                fontWeight = FontWeight.Bold,
                color = contentColor,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun FlashSaleCountdownBadge(
    offer: Offer,
    modifier: Modifier = Modifier
) {
    var now by remember(offer.id, offer.endDate, offer.startDate) {
        mutableLongStateOf(System.currentTimeMillis())
    }

    LaunchedEffect(offer.id, offer.endDate, offer.startDate) {
        while (true) {
            val remaining = offer.remainingMillis(now)
            if (remaining <= 0L && now >= offer.startDate) break
            val intervalMs = if (remaining in 1L..86_400_000L) 1_000L else 30_000L
            delay(intervalMs)
            now = System.currentTimeMillis()
        }
    }

    val dealColors = NearZingTheme.colors
    val label = offer.formattedCountdown(now)
    val isUrgent = offer.remainingMillis(now) in 1L..(6L * 3_600_000L)
    val containerColor = if (isUrgent) dealColors.flashSaleContainer else MaterialTheme.colorScheme.surfaceContainerHigh
    val textColor = if (isUrgent) dealColors.onFlashSaleContainer else MaterialTheme.colorScheme.onSurfaceVariant

    Surface(
        modifier = modifier,
        color = containerColor,
        contentColor = textColor,
        shape = RoundedCornerShape(16.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Icon(
                imageVector = if (isUrgent) Icons.Default.Bolt else Icons.Default.Schedule,
                contentDescription = null,
                modifier = Modifier.size(12.dp),
                tint = textColor
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                fontWeight = FontWeight.Bold,
                color = textColor,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun ShopStatusPill(
    openStatus: ShopOpenStatus,
    modifier: Modifier = Modifier
) {
    ShopStatusPill(
        isOpen = openStatus.isOpen,
        label = openStatus.label,
        isTemporarilyClosed = openStatus.isTemporarilyClosed,
        modifier = modifier
    )
}

@Composable
fun ShopStatusPill(
    isOpen: Boolean,
    label: String,
    modifier: Modifier = Modifier,
    isTemporarilyClosed: Boolean = false
) {
    val dealColors = NearZingTheme.colors
    val (bg, fg, dot) = when {
        isTemporarilyClosed -> Triple(
            dealColors.warningAmberContainer,
            dealColors.onWarningAmberContainer,
            dealColors.warningAmber
        )
        isOpen -> Triple(
            dealColors.liveGreenContainer,
            dealColors.onLiveGreenContainer,
            dealColors.liveGreen
        )
        else -> Triple(
            dealColors.expiredContainer,
            dealColors.onExpiredContainer,
            dealColors.expiredNeutral
        )
    }

    Surface(
        modifier = modifier,
        color = bg,
        contentColor = fg,
        shape = RoundedCornerShape(16.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .clip(CircleShape)
                    .background(dot)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                fontWeight = FontWeight.Bold,
                color = fg,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun DistanceBadge(
    distanceKm: Double,
    modifier: Modifier = Modifier
) {
    val formatted = GeoUtils.formatDistance(distanceKm)
    if (formatted.isBlank()) return
    DistanceBadge(formattedDistance = formatted, modifier = modifier)
}

@Composable
fun DistanceBadge(
    formattedDistance: String,
    modifier: Modifier = Modifier
) {
    if (formattedDistance.isBlank()) return
    Surface(
        modifier = modifier,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
        shape = RoundedCornerShape(16.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Icon(
                imageVector = Icons.Default.LocationOn,
                contentDescription = null,
                modifier = Modifier.size(12.dp),
                tint = MaterialTheme.colorScheme.primary
            )
            Text(
                text = formattedDistance,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun VerificationStatusBadge(
    status: VerificationStatus,
    modifier: Modifier = Modifier
) {
    val dealColors = NearZingTheme.colors
    val (bg, fg, label) = when (status) {
        VerificationStatus.VERIFIED -> Triple(
            MaterialTheme.colorScheme.primaryContainer,
            MaterialTheme.colorScheme.onPrimaryContainer,
            "Verified"
        )
        VerificationStatus.PENDING -> Triple(
            dealColors.warningAmberContainer,
            dealColors.onWarningAmberContainer,
            "Pending Review"
        )
        VerificationStatus.REJECTED -> Triple(
            MaterialTheme.colorScheme.errorContainer,
            MaterialTheme.colorScheme.onErrorContainer,
            "Action Needed"
        )
        VerificationStatus.SUSPENDED -> Triple(
            dealColors.expiredContainer,
            dealColors.onExpiredContainer,
            "Suspended"
        )
    }

    Surface(
        modifier = modifier,
        color = bg,
        contentColor = fg,
        shape = RoundedCornerShape(16.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (status == VerificationStatus.VERIFIED) {
                Icon(
                    imageVector = Icons.Default.Verified,
                    contentDescription = null,
                    modifier = Modifier.size(12.dp),
                    tint = dealColors.verifiedBlue
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                fontWeight = FontWeight.Bold,
                color = fg,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun OfferStatusBadge(
    status: OfferStatus,
    modifier: Modifier = Modifier
) {
    val dealColors = NearZingTheme.colors
    val (bg, fg) = when (status) {
        OfferStatus.LIVE -> dealColors.liveGreenContainer to dealColors.onLiveGreenContainer
        OfferStatus.UPCOMING -> MaterialTheme.colorScheme.primaryContainer to MaterialTheme.colorScheme.onPrimaryContainer
        OfferStatus.PAUSED -> dealColors.warningAmberContainer to dealColors.onWarningAmberContainer
        OfferStatus.EXPIRED -> dealColors.expiredContainer to dealColors.onExpiredContainer
    }

    Surface(
        modifier = modifier,
        color = bg,
        contentColor = fg,
        shape = RoundedCornerShape(16.dp)
    ) {
        Text(
            text = status.displayName(),
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
            fontWeight = FontWeight.Bold,
            color = fg,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun PriceTag(
    price: Double,
    modifier: Modifier = Modifier,
    originalPrice: Double = 0.0,
    compact: Boolean = false
) {
    val hasDiscount = originalPrice > price && originalPrice > 0.0
    val discountPct = if (hasDiscount) {
        (((originalPrice - price) / originalPrice) * 100.0).roundToInt().coerceIn(1, 99)
    } else 0
    val dealColors = NearZingTheme.colors

    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Text(
            text = CurrencyFormatter.formatInr(price),
            style = if (compact) MaterialTheme.typography.titleSmall else MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis
        )
        if (hasDiscount) {
            Text(
                text = CurrencyFormatter.formatInr(originalPrice),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textDecoration = TextDecoration.LineThrough,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
            if (discountPct > 0) {
                Text(
                    text = "$discountPct% OFF",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                    fontWeight = FontWeight.Bold,
                    color = dealColors.liveGreen,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
