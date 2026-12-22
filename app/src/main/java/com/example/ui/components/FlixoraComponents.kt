package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.NotificationsNone
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.data.FlixoraMediaItem
import com.example.data.FlixoraTab
import com.example.ui.theme.BlackOpsOneFamily
import com.example.ui.theme.FlixoraBackground
import com.example.ui.theme.FlixoraGold
import com.example.ui.theme.FlixoraGoldBright
import com.example.ui.theme.FlixoraGoldCream
import com.example.ui.theme.FlixoraGoldDark
import com.example.ui.theme.FlixoraGoldDeep
import com.example.ui.theme.FlixoraGoldLight
import com.example.ui.theme.FlixoraMainText
import com.example.ui.theme.FlixoraMutedText
import com.example.ui.theme.FlixoraOfflineSurface
import com.example.ui.theme.FlixoraOfflineText
import com.example.ui.theme.FlixoraPanel
import com.example.ui.theme.RobotoSlabFamily

@Composable
fun FlixoraWordmark(fontSize: TextUnit = 26.sp, modifier: Modifier = Modifier) {
    val brush = Brush.linearGradient(
        colors = listOf(FlixoraGoldCream, FlixoraGoldBright, FlixoraGold, FlixoraGoldLight)
    )
    Text(
        text = "FLIXORA",
        style = MaterialTheme.typography.displayLarge.copy(
            fontFamily = BlackOpsOneFamily,
            fontSize = fontSize,
            letterSpacing = 2.5.sp,
            brush = brush
        ),
        maxLines = 1,
        modifier = modifier
    )
}

@Composable
fun FlixoraGoldenRating(
    rating: String,
    modifier: Modifier = Modifier,
    compact: Boolean = false
) {
    if (rating.isBlank() || rating == "0" || rating == "0.0") return
    val transition = rememberInfiniteTransition(label = "gold_shimmer")
    val shift by transition.animateFloat(
        initialValue = -80f,
        targetValue = 220f,
        animationSpec = infiniteRepeatable(
            animation = tween(2600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "gold_shift"
    )
    val shimmerBrush = Brush.linearGradient(
        colors = listOf(
            FlixoraGoldDark,
            FlixoraGoldBright,
            FlixoraGoldCream,
            FlixoraGold,
            FlixoraGoldDeep
        ),
        start = Offset(shift, 0f),
        end = Offset(shift + 90f, 60f)
    )
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(Color(0xD9100E08))
            .border(BorderStroke(0.8.dp, FlixoraGold.copy(alpha = 0.65f)), RoundedCornerShape(8.dp))
            .padding(horizontal = if (compact) 5.dp else 7.dp, vertical = if (compact) 2.dp else 3.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Icon(
            imageVector = Icons.Filled.Star,
            contentDescription = "Rating",
            tint = FlixoraGoldBright,
            modifier = Modifier.size(if (compact) 11.dp else 13.dp)
        )
        Text(
            text = rating,
            style = MaterialTheme.typography.labelMedium.copy(
                fontWeight = FontWeight.Bold,
                fontSize = if (compact) 10.sp else 11.sp,
                brush = shimmerBrush
            ),
            maxLines = 1
        )
    }
}

@Composable
fun FlixoraGlassBottomNav(
    selectedTab: FlixoraTab,
    onSelect: (FlixoraTab) -> Unit,
    modifier: Modifier = Modifier
) {
    val glassShape = RoundedCornerShape(32.dp)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 14.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(64.dp)
                .shadow(
                    elevation = 14.dp,
                    shape = glassShape,
                    ambientColor = Color.White.copy(alpha = 0.08f),
                    spotColor = Color.Black.copy(alpha = 0.55f)
                )
                .clip(glassShape)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color(0xE6222222),
                            Color(0xE6141414),
                            Color(0xEB1A1A1A)
                        )
                    )
                )
                .border(
                    width = 1.dp,
                    brush = Brush.verticalGradient(
                        listOf(
                            Color.White.copy(alpha = 0.30f),
                            FlixoraGold.copy(alpha = 0.14f)
                        )
                    ),
                    shape = glassShape
                )
                .padding(horizontal = 6.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            FlixoraTab.entries.forEach { tab ->
                val selected = tab == selectedTab
                val scale by animateFloatAsState(
                    targetValue = if (selected) 1.08f else 0.96f,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioMediumBouncy,
                        stiffness = Spring.StiffnessMedium
                    ),
                    label = "tab_scale_${tab.name}"
                )
                val pillWidth by animateDpAsState(
                    targetValue = if (selected) 26.dp else 0.dp,
                    animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                    label = "tab_pill_${tab.name}"
                )
                val tint by animateColorAsState(
                    targetValue = if (selected) FlixoraGoldBright else Color.White.copy(alpha = 0.65f),
                    label = "tab_tint_${tab.name}"
                )
                val icon = when (tab) {
                    FlixoraTab.HOME -> if (selected) Icons.Filled.Home else Icons.Outlined.Home
                    FlixoraTab.BROWSE -> if (selected) Icons.Filled.Explore else Icons.Outlined.Explore
                    FlixoraTab.LIBRARY -> if (selected) Icons.Filled.Bookmark else Icons.Filled.BookmarkBorder
                    FlixoraTab.DOWNLOADS -> if (selected) Icons.Filled.Download else Icons.Outlined.Download
                    FlixoraTab.PROFILE -> if (selected) Icons.Filled.Person else Icons.Outlined.Person
                }
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .height(56.dp)
                        .clip(RoundedCornerShape(26.dp))
                        .background(
                            if (selected) {
                                Brush.verticalGradient(
                                    listOf(
                                        FlixoraGold.copy(alpha = 0.20f),
                                        FlixoraGold.copy(alpha = 0.06f)
                                    )
                                )
                            } else {
                                SolidColor(Color.Transparent)
                            }
                        )
                        .clickable { onSelect(tab) }
                        .testTag("nav_tab_${tab.name.lowercase()}"),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = tab.label,
                        tint = tint,
                        modifier = Modifier
                            .size(22.dp)
                            .scale(scale)
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = tab.label,
                        color = tint,
                        fontSize = 10.sp,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        maxLines = 1
                    )
                    if (pillWidth > 0.dp) {
                        Spacer(Modifier.height(2.dp))
                        Box(
                            modifier = Modifier
                                .width(pillWidth)
                                .height(2.5.dp)
                                .clip(CircleShape)
                                .background(
                                    Brush.horizontalGradient(
                                        listOf(FlixoraGoldDark, FlixoraGoldBright, FlixoraGoldDark)
                                    )
                                )
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun FlixoraSectionHeading(
    title: String,
    actionLabel: String? = null,
    onActionClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .width(3.5.dp)
                    .height(18.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.verticalGradient(listOf(FlixoraGoldCream, FlixoraGold))
                    )
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = title,
                color = FlixoraMainText,
                fontFamily = RobotoSlabFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 17.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (actionLabel != null && onActionClick != null) {
            Text(
                text = actionLabel,
                color = FlixoraGoldLight,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(onClick = onActionClick)
                    .padding(horizontal = 10.dp, vertical = 8.dp)
            )
        }
    }
}

@Composable
fun FlixoraPosterCard(
    item: FlixoraMediaItem,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    rank: Int? = null,
    isComingSoon: Boolean = false,
    isRequested: Boolean = false,
    onBellClick: (() -> Unit)? = null,
    cardWidth: androidx.compose.ui.unit.Dp = 126.dp
) {
    Column(
        modifier = modifier
            .width(cardWidth)
            .clickable(onClick = onClick)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(0.68f)
                .clip(RoundedCornerShape(14.dp))
                .background(FlixoraPanel)
                .border(
                    BorderStroke(0.6.dp, Color.White.copy(alpha = 0.09f)),
                    RoundedCornerShape(14.dp)
                )
        ) {
            val imageUrl = item.cover.ifBlank { item.backdrop }
            if (imageUrl.isNotBlank()) {
                AsyncImage(
                    model = imageUrl,
                    contentDescription = item.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = item.title.take(1).uppercase(),
                        color = FlixoraGold.copy(alpha = 0.45f),
                        fontFamily = BlackOpsOneFamily,
                        fontSize = 36.sp
                    )
                }
            }

            // Subtle bottom vignette for crisp badges
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .align(Alignment.BottomCenter)
                    .background(
                        Brush.verticalGradient(
                            listOf(Color.Transparent, Color.Black.copy(alpha = 0.72f))
                        )
                    )
            )

            // Rating badge top-left
            if (item.rating.isNotBlank() && item.rating != "0") {
                FlixoraGoldenRating(
                    rating = item.rating,
                    compact = true,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(6.dp)
                )
            }

            // Coming soon bell or type pill top-right
            if (isComingSoon && onBellClick != null) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(4.dp)
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(Color(0xCC111111))
                        .clickable(onClick = onBellClick),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isRequested) Icons.Filled.NotificationsActive else Icons.Filled.NotificationsNone,
                        contentDescription = if (isRequested) "Requested" else "Notify me",
                        tint = if (isRequested) FlixoraGoldBright else Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                }
            } else {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(6.dp)
                        .clip(RoundedCornerShape(5.dp))
                        .background(Color(0xCC121212))
                        .padding(horizontal = 5.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = item.typeLabel,
                        color = if (item.isSeries) FlixoraGoldLight else Color.White.copy(alpha = 0.85f),
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            if (rank != null) {
                Text(
                    text = "$rank",
                    color = FlixoraGoldCream,
                    fontFamily = BlackOpsOneFamily,
                    fontSize = 36.sp,
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .offset(x = 6.dp, y = 2.dp)
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        Text(
            text = item.title,
            color = FlixoraMainText,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        val subtitle = listOfNotNull(
            item.year.takeIf { it.isNotBlank() },
            item.genre.substringBefore(',').trim().takeIf { it.isNotBlank() }
        ).joinToString(" • ")
        if (subtitle.isNotBlank()) {
            Text(
                text = subtitle,
                color = FlixoraMutedText,
                fontSize = 10.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun FlixoraContentRow(
    title: String,
    items: List<FlixoraMediaItem>,
    onItemClick: (FlixoraMediaItem) -> Unit,
    ranked: Boolean = false,
    isComingSoon: Boolean = false,
    requestedIds: Set<String> = emptySet(),
    onBellClick: ((FlixoraMediaItem) -> Unit)? = null,
    onSeeAll: (() -> Unit)? = null
) {
    if (items.isEmpty()) return
    Column(modifier = Modifier.fillMaxWidth()) {
        FlixoraSectionHeading(
            title = title,
            actionLabel = if (onSeeAll != null) "See All" else null,
            onActionClick = onSeeAll
        )
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            itemsIndexed(items, key = { idx, it -> "${title}_${it.id}_$idx" }) { index, item ->
                FlixoraPosterCard(
                    item = item,
                    onClick = { onItemClick(item) },
                    rank = if (ranked) index + 1 else null,
                    isComingSoon = isComingSoon,
                    isRequested = requestedIds.contains(item.id),
                    onBellClick = if (onBellClick != null) ({ onBellClick(item) }) else null
                )
            }
        }
    }
}

@Composable
fun OfflineStatusBanner(
    onRetry: () -> Unit,
    onSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp),
        color = FlixoraOfflineSurface,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, FlixoraGold.copy(alpha = 0.45f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Filled.WifiOff,
                contentDescription = "Offline",
                tint = FlixoraGoldBright,
                modifier = Modifier.size(20.dp)
            )
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "You're offline",
                    color = FlixoraMainText,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp
                )
                Text(
                    text = "Showing cached library & downloads",
                    color = FlixoraOfflineText,
                    fontSize = 11.sp
                )
            }
            Text(
                text = "Wi-Fi",
                color = FlixoraGoldLight,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(onClick = onSettings)
                    .padding(horizontal = 10.dp, vertical = 10.dp)
            )
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(
                        Brush.linearGradient(listOf(FlixoraGoldCream, FlixoraGold, FlixoraGoldDark))
                    )
                    .clickable(onClick = onRetry)
                    .padding(horizontal = 12.dp, vertical = 10.dp)
            ) {
                Text(
                    text = "Retry",
                    color = FlixoraBackground,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}
