package com.dealblink.shared.ui.components

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

private val PhotoScrim = Color(0xB30E0E10)
private val PhotoIndicatorScrim = Color(0x660E0E10)

@Composable
fun SwipeableImageGallery(
    imageUrls: List<String>,
    contentDescription: String,
    modifier: Modifier,
    cornerRadius: Dp = 16.dp,
    compact: Boolean = false,
    showPlaceholder: Boolean = true,
    onImageClick: ((Int) -> Unit)? = null
) {
    val images = imageUrls.map { it.trim() }.filter { it.isNotBlank() }.distinct()
    val shape = RoundedCornerShape(cornerRadius)

    if (images.isEmpty()) {
        if (showPlaceholder) {
            Box(
                modifier = modifier
                    .clip(shape)
                    .background(MaterialTheme.colorScheme.surfaceVariant),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Outlined.Image,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                )
            }
        }
        return
    }

    val pagerState = rememberPagerState(pageCount = { images.size })
    Box(
        modifier = modifier
            .clip(shape)
            .background(MaterialTheme.colorScheme.surfaceVariant)
    ) {
        HorizontalPager(
            state = pagerState,
            modifier = Modifier.fillMaxSize(),
            key = { page -> images[page] }
        ) { page ->
            val pageModifier = if (onImageClick != null) {
                Modifier
                    .fillMaxSize()
                    .clickable { onImageClick(page) }
            } else {
                Modifier.fillMaxSize()
            }
            NearZingAsyncImage(
                imageUrl = images[page],
                contentDescription = "$contentDescription photo ${page + 1} of ${images.size}",
                modifier = pageModifier,
                contentScale = ContentScale.Crop,
                shape = RoundedCornerShape(0.dp)
            )
        }

        if (images.size > 1) {
            Surface(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(if (compact) 6.dp else 10.dp),
                color = PhotoScrim,
                contentColor = Color.White,
                shape = RoundedCornerShape(20.dp)
            ) {
                Text(
                    text = "${pagerState.currentPage + 1}/${images.size}",
                    modifier = Modifier.padding(
                        horizontal = if (compact) 7.dp else 10.dp,
                        vertical = if (compact) 2.dp else 4.dp
                    ),
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Clip
                )
            }

            Row(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = if (compact) 6.dp else 10.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(PhotoIndicatorScrim)
                    .padding(horizontal = 6.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(if (compact) 4.dp else 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                images.indices.forEach { page ->
                    val isSelected = page == pagerState.currentPage
                    val dotWidth by animateDpAsState(
                        targetValue = when {
                            isSelected && compact -> 14.dp
                            isSelected -> 18.dp
                            compact -> 5.dp
                            else -> 6.dp
                        },
                        label = "pagerIndicatorWidth"
                    )
                    val dotHeight = if (compact) 5.dp else 6.dp
                    Box(
                        modifier = Modifier
                            .width(dotWidth)
                            .height(dotHeight)
                            .clip(CircleShape)
                            .background(
                                if (isSelected) Color.White else Color.White.copy(alpha = 0.55f)
                            )
                    )
                }
            }
        }
    }
}
