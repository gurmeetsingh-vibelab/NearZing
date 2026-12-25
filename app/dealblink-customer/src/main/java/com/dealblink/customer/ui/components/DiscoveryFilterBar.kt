package com.dealblink.customer.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.dealblink.shared.ui.theme.NearZingTheme
import kotlin.math.roundToInt

private val DISTANCE_PRESETS = listOf(2, 5, 10, 15, 25)

@Composable
fun CompactFilterPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    leadingIcon: ImageVector? = null,
    showDropdownCaret: Boolean = false,
    badgeCount: Int = 0,
    flashAccent: Boolean = false
) {
    val dealColors = NearZingTheme.colors
    val containerColor = when {
        selected && flashAccent -> dealColors.flashSaleContainer
        selected -> MaterialTheme.colorScheme.primaryContainer
        else -> MaterialTheme.colorScheme.surface
    }
    val contentColor = when {
        selected && flashAccent -> dealColors.onFlashSaleContainer
        selected -> MaterialTheme.colorScheme.onPrimaryContainer
        else -> MaterialTheme.colorScheme.onSurface
    }
    val borderColor = when {
        selected && flashAccent -> dealColors.flashSale.copy(alpha = 0.6f)
        selected -> MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)
        else -> MaterialTheme.colorScheme.outlineVariant
    }

    Surface(
        onClick = onClick,
        modifier = modifier.height(33.dp),
        shape = RoundedCornerShape(10.dp),
        color = containerColor,
        contentColor = contentColor,
        border = BorderStroke(1.dp, borderColor)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (leadingIcon != null) {
                Icon(
                    imageVector = leadingIcon,
                    contentDescription = null,
                    modifier = Modifier.size(14.dp),
                    tint = if (selected && flashAccent) dealColors.flashSale else contentColor
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = contentColor,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
            if (badgeCount > 0) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(16.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = badgeCount.toString(),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimary,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }
            if (showDropdownCaret) {
                Icon(
                    imageVector = Icons.Default.KeyboardArrowDown,
                    contentDescription = null,
                    modifier = Modifier.size(15.dp),
                    tint = contentColor
                )
            }
        }
    }
}

@Composable
fun CompactFilterBar(
    activeFilterCount: Int,
    sortLabel: String,
    radiusKm: Double,
    hasLocation: Boolean,
    openNowOnly: Boolean? = null,
    flashSalesOnly: Boolean? = null,
    onOpenFilterSheet: () -> Unit,
    onToggleOpenNow: (() -> Unit)? = null,
    onToggleFlashSales: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    LazyRow(
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        item(key = "filters_btn") {
            CompactFilterPill(
                label = "Filters",
                selected = activeFilterCount > 0,
                leadingIcon = Icons.Default.Tune,
                badgeCount = activeFilterCount,
                onClick = onOpenFilterSheet
            )
        }
        item(key = "sort_btn") {
            CompactFilterPill(
                label = sortLabel,
                selected = false,
                leadingIcon = Icons.Default.SwapVert,
                showDropdownCaret = true,
                onClick = onOpenFilterSheet
            )
        }
        if (hasLocation) {
            item(key = "distance_btn") {
                CompactFilterPill(
                    label = "${radiusKm.roundToInt()} km",
                    selected = radiusKm < 25.0,
                    leadingIcon = Icons.Default.LocationOn,
                    showDropdownCaret = true,
                    onClick = onOpenFilterSheet
                )
            }
        }
        if (openNowOnly != null && onToggleOpenNow != null) {
            item(key = "open_now_btn") {
                CompactFilterPill(
                    label = "Open Now",
                    selected = openNowOnly,
                    leadingIcon = Icons.Default.Schedule,
                    onClick = onToggleOpenNow
                )
            }
        }
        if (flashSalesOnly != null && onToggleFlashSales != null) {
            item(key = "flash_sales_btn") {
                CompactFilterPill(
                    label = "Flash Sales",
                    selected = flashSalesOnly,
                    leadingIcon = Icons.Default.Bolt,
                    flashAccent = true,
                    onClick = onToggleFlashSales
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun DiscoveryFilterSheet(
    initialRadiusKm: Double,
    hasLocation: Boolean,
    sortOptions: List<String>,
    selectedSortIndex: Int,
    showOpenNowToggle: Boolean = true,
    initialOpenNowOnly: Boolean = false,
    showFlashSalesToggle: Boolean = true,
    initialFlashSalesOnly: Boolean = false,
    onApply: (radiusKm: Double, sortIndex: Int, openNowOnly: Boolean, flashSalesOnly: Boolean) -> Unit,
    onReset: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var sliderRadius by remember(initialRadiusKm) {
        mutableFloatStateOf(initialRadiusKm.toFloat().coerceIn(1f, 25f))
    }
    var pickedSortIndex by remember(selectedSortIndex) { mutableStateOf(selectedSortIndex) }
    var openNow by remember(initialOpenNowOnly) { mutableStateOf(initialOpenNowOnly) }
    var flashOnly by remember(initialFlashSalesOnly) { mutableStateOf(initialFlashSalesOnly) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
        contentColor = MaterialTheme.colorScheme.onSurface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Filters & Sort",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    softWrap = false
                )
                IconButton(onClick = onDismiss, modifier = Modifier.size(34.dp)) {
                    Icon(
                        Icons.Default.Close,
                        contentDescription = "Close",
                        modifier = Modifier.size(20.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Spacer(modifier = Modifier.height(14.dp))

            // Distance Radius Section
            if (hasLocation) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Distance Radius",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Within ${sliderRadius.roundToInt()} km",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                Slider(
                    value = sliderRadius,
                    onValueChange = { sliderRadius = it },
                    valueRange = 1f..25f,
                    colors = SliderDefaults.colors(
                        thumbColor = MaterialTheme.colorScheme.primary,
                        activeTrackColor = MaterialTheme.colorScheme.primary,
                        inactiveTrackColor = MaterialTheme.colorScheme.surfaceContainerHighest
                    )
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    DISTANCE_PRESETS.forEach { preset ->
                        val active = sliderRadius.roundToInt() == preset
                        Surface(
                            onClick = { sliderRadius = preset.toFloat() },
                            modifier = Modifier
                                .weight(1f)
                                .height(32.dp),
                            shape = RoundedCornerShape(9.dp),
                            color = if (active) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                            border = BorderStroke(
                                1.dp,
                                if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                            )
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = "${preset} km",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                    color = if (active) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(16.dp))
            }

            // Sort By Section
            if (sortOptions.isNotEmpty()) {
                Text(
                    text = "Sort By",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(8.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    sortOptions.forEachIndexed { index, label ->
                        CompactFilterPill(
                            label = label,
                            selected = pickedSortIndex == index,
                            onClick = { pickedSortIndex = index }
                        )
                    }
                }
                Spacer(modifier = Modifier.height(16.dp))
            }

            // Quick Filters
            if (showOpenNowToggle || showFlashSalesToggle) {
                Text(
                    text = "Quick Filters",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(8.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (showOpenNowToggle) {
                        CompactFilterPill(
                            label = "Open Now Only",
                            selected = openNow,
                            leadingIcon = Icons.Default.Schedule,
                            onClick = { openNow = !openNow }
                        )
                    }
                    if (showFlashSalesToggle) {
                        CompactFilterPill(
                            label = "Flash Sales Only",
                            selected = flashOnly,
                            leadingIcon = Icons.Default.Bolt,
                            flashAccent = true,
                            onClick = { flashOnly = !flashOnly }
                        )
                    }
                }
                Spacer(modifier = Modifier.height(18.dp))
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Spacer(modifier = Modifier.height(12.dp))

            // Sticky Footer
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        onReset()
                        onDismiss()
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(44.dp),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("Reset", maxLines = 1, softWrap = false)
                }
                Button(
                    onClick = {
                        onApply(sliderRadius.roundToInt().toDouble(), pickedSortIndex, openNow, flashOnly)
                        onDismiss()
                    },
                    modifier = Modifier
                        .weight(1.6f)
                        .height(44.dp),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("Apply Filters", fontWeight = FontWeight.SemiBold, maxLines = 1, softWrap = false)
                }
            }
        }
    }
}
