package com.example.ui.screens

import androidx.compose.animation.animateColorAsState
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.NotificationsNone
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.data.FlixoraHomeSection
import com.example.data.FlixoraMediaItem
import com.example.ui.components.FlixoraContentRow
import com.example.ui.components.FlixoraGoldenRating
import com.example.ui.components.FlixoraWordmark
import com.example.ui.components.OfflineStatusBanner
import com.example.ui.theme.FlixoraBackground
import com.example.ui.theme.FlixoraGold
import com.example.ui.theme.FlixoraGoldBright
import com.example.ui.theme.FlixoraGoldCream
import com.example.ui.theme.FlixoraGoldDark
import com.example.ui.theme.FlixoraMainText
import com.example.ui.theme.FlixoraMutedText
import com.example.ui.theme.FlixoraPanel
import com.example.ui.theme.RobotoSlabFamily
import kotlinx.coroutines.delay

private val homeCategories = listOf("All", "Movies", "Anime", "Web Series", "Drama", "TV Shows")

@Composable
fun HomeScreen(
    sections: List<FlixoraHomeSection>,
    savedIds: Set<String>,
    requestedIds: Set<String>,
    isLoading: Boolean,
    isOnline: Boolean,
    errorMessage: String?,
    onRetry: () -> Unit,
    onOpenWifiSettings: () -> Unit,
    onSearchClick: () -> Unit,
    onComingSoonClick: () -> Unit,
    onItemClick: (FlixoraMediaItem) -> Unit,
    onToggleSave: (FlixoraMediaItem) -> Unit,
    onBellClick: (FlixoraMediaItem) -> Unit
) {
    var selectedCategory by remember { mutableStateOf("All") }

    val filteredSections = remember(sections, selectedCategory) {
        if (selectedCategory == "All") {
            sections
        } else {
            sections.mapNotNull { section ->
                val matches = section.items.filter { item -> matchesCategory(item, selectedCategory) }
                if (matches.isNotEmpty()) section.copy(items = matches) else null
            }
        }
    }

    val heroItems = remember(filteredSections) {
        val banner = filteredSections.firstOrNull { it.isBanner }?.items.orEmpty()
        val fallback = filteredSections.flatMap { it.items }.distinctBy { it.id }
        banner.ifEmpty { fallback }.take(6)
    }

    val railSections = remember(filteredSections) {
        filteredSections.filterNot { it.isBanner }
    }

    Box(modifier = Modifier.fillMaxSize().background(FlixoraBackground)) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 112.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            item(key = "header") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.verticalGradient(
                                listOf(Color(0xFF14110A), FlixoraBackground)
                            )
                        )
                        .statusBarsPadding()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        FlixoraWordmark(fontSize = 26.sp)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = onComingSoonClick,
                                modifier = Modifier.testTag("home_coming_soon_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.NotificationsNone,
                                    contentDescription = "Coming Soon",
                                    tint = FlixoraGoldCream
                                )
                            }
                            IconButton(
                                onClick = onSearchClick,
                                modifier = Modifier.testTag("home_search_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Search,
                                    contentDescription = "Search",
                                    tint = FlixoraMainText
                                )
                            }
                        }
                    }

                    // Category chips
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(homeCategories) { category ->
                            val selected = category == selectedCategory
                            val bg by animateColorAsState(
                                if (selected) FlixoraGold else FlixoraPanel,
                                label = "cat_bg_$category"
                            )
                            val fg by animateColorAsState(
                                if (selected) FlixoraBackground else FlixoraMainText,
                                label = "cat_fg_$category"
                            )
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(20.dp))
                                    .background(bg)
                                    .border(
                                        BorderStroke(
                                            0.8.dp,
                                            if (selected) FlixoraGoldBright else Color.White.copy(alpha = 0.12f)
                                        ),
                                        RoundedCornerShape(20.dp)
                                    )
                                    .clickable { selectedCategory = category }
                                    .padding(horizontal = 14.dp, vertical = 10.dp)
                                    .testTag("category_chip_${category.lowercase().replace(" ", "_")}")
                            ) {
                                Text(
                                    text = category,
                                    color = fg,
                                    fontSize = 12.sp,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                }
            }

            if (!isOnline) {
                item(key = "offline_banner") {
                    OfflineStatusBanner(
                        onRetry = onRetry,
                        onSettings = onOpenWifiSettings
                    )
                }
            }

            if (heroItems.isNotEmpty()) {
                item(key = "hero_slider") {
                    FlixoraHeroSlider(
                        items = heroItems,
                        savedIds = savedIds,
                        onWatch = onItemClick,
                        onToggleSave = onToggleSave,
                        onInfo = onItemClick
                    )
                }
            }

            if (isLoading && sections.isEmpty()) {
                item(key = "loading") {
                    Box(
                        modifier = Modifier.fillMaxWidth().height(260.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            CircularProgressIndicator(color = FlixoraGoldBright, strokeWidth = 3.dp)
                            Spacer(Modifier.height(12.dp))
                            Text("Loading MovieBox catalog…", color = FlixoraMutedText, fontSize = 13.sp)
                        }
                    }
                }
            } else if (sections.isEmpty() && errorMessage != null) {
                item(key = "error_state") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 24.dp, vertical = 48.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "Could not load catalog",
                            color = FlixoraMainText,
                            fontWeight = FontWeight.Bold,
                            fontSize = 17.sp
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = errorMessage,
                            color = FlixoraMutedText,
                            fontSize = 13.sp
                        )
                        Spacer(Modifier.height(16.dp))
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(14.dp))
                                .background(
                                    Brush.linearGradient(listOf(FlixoraGoldCream, FlixoraGold, FlixoraGoldDark))
                                )
                                .clickable(onClick = onRetry)
                                .padding(horizontal = 20.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Filled.Refresh, contentDescription = null, tint = FlixoraBackground, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Retry", color = FlixoraBackground, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            items(
                items = railSections,
                key = { "${selectedCategory}_${it.title}" }
            ) { section ->
                val isComingSoon = section.title.contains("coming soon", ignoreCase = true) ||
                    section.title.contains("appointment", ignoreCase = true)
                FlixoraContentRow(
                    title = section.title,
                    items = section.items,
                    onItemClick = onItemClick,
                    ranked = section.ranked,
                    isComingSoon = isComingSoon,
                    requestedIds = requestedIds,
                    onBellClick = if (isComingSoon) onBellClick else null,
                    onSeeAll = if (isComingSoon) onComingSoonClick else null
                )
            }
        }
    }
}

@Composable
private fun FlixoraHeroSlider(
    items: List<FlixoraMediaItem>,
    savedIds: Set<String>,
    onWatch: (FlixoraMediaItem) -> Unit,
    onToggleSave: (FlixoraMediaItem) -> Unit,
    onInfo: (FlixoraMediaItem) -> Unit
) {
    val pagerState = rememberPagerState(pageCount = { items.size })

    LaunchedEffect(items.size) {
        if (items.size <= 1) return@LaunchedEffect
        while (true) {
            delay(5000L)
            val next = (pagerState.currentPage + 1) % items.size
            pagerState.animateScrollToPage(next)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(340.dp)
                .clip(RoundedCornerShape(22.dp))
                .border(BorderStroke(1.dp, FlixoraGold.copy(alpha = 0.35f)), RoundedCornerShape(22.dp))
        ) {
            HorizontalPager(state = pagerState, modifier = Modifier.fillMaxSize()) { page ->
                val item = items[page]
                val isSaved = savedIds.contains(item.id)
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clickable { onWatch(item) }
                ) {
                    AsyncImage(
                        model = item.backdrop.ifBlank { item.cover },
                        contentDescription = item.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(
                                        Color(0x22080808),
                                        Color(0x44080808),
                                        Color(0xE6080808),
                                        Color(0xFF080808)
                                    )
                                )
                            )
                    )
                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .fillMaxWidth()
                            .padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FlixoraGoldenRating(rating = item.rating)
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(Color(0xCC202020))
                                    .padding(horizontal = 7.dp, vertical = 3.dp)
                            ) {
                                Text(
                                    text = item.typeLabel,
                                    color = FlixoraGoldCream,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            if (item.year.isNotBlank()) {
                                Text(item.year, color = Color.White.copy(alpha = 0.8f), fontSize = 12.sp)
                            }
                        }

                        Text(
                            text = item.title,
                            color = FlixoraMainText,
                            fontFamily = RobotoSlabFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 23.sp,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )

                        if (item.genre.isNotBlank()) {
                            Text(
                                text = item.genre.split(',').take(3).joinToString(" • ") { it.trim() },
                                color = Color.White.copy(alpha = 0.72f),
                                fontSize = 12.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(
                                        Brush.linearGradient(listOf(FlixoraGoldCream, FlixoraGold, FlixoraGoldDark))
                                    )
                                    .clickable { onWatch(item) }
                                    .testTag("hero_watch_button"),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.PlayArrow,
                                    contentDescription = "Watch",
                                    tint = FlixoraBackground,
                                    modifier = Modifier.size(22.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = "Watch",
                                    color = FlixoraBackground,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(Color(0x991C1C1C))
                                    .border(BorderStroke(1.dp, Color.White.copy(alpha = 0.2f)), RoundedCornerShape(14.dp))
                                    .clickable { onToggleSave(item) }
                                    .testTag("hero_save_button"),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (isSaved) Icons.Filled.Bookmark else Icons.Filled.BookmarkBorder,
                                    contentDescription = if (isSaved) "Remove from Library" else "Save to Library",
                                    tint = if (isSaved) FlixoraGoldBright else FlixoraMainText
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(Color(0x991C1C1C))
                                    .border(BorderStroke(1.dp, Color.White.copy(alpha = 0.2f)), RoundedCornerShape(14.dp))
                                    .clickable { onInfo(item) }
                                    .testTag("hero_info_button"),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Info,
                                    contentDescription = "Info",
                                    tint = FlixoraMainText
                                )
                            }
                        }
                    }
                }
            }
        }

        if (items.size > 1) {
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                repeat(items.size) { idx ->
                    val active = idx == pagerState.currentPage
                    Box(
                        modifier = Modifier
                            .height(4.dp)
                            .width(if (active) 22.dp else 7.dp)
                            .clip(CircleShape)
                            .background(if (active) FlixoraGoldBright else Color.White.copy(alpha = 0.28f))
                    )
                }
            }
        }
    }
}

private fun matchesCategory(item: FlixoraMediaItem, category: String): Boolean {
    val g = "${item.genre} ${item.sourceSection} ${item.title}".lowercase()
    return when (category) {
        "Movies" -> !item.isSeries && !g.contains("anime")
        "Anime" -> g.contains("anime") || g.contains("animation")
        "Web Series" -> item.isSeries && !g.contains("anime")
        "Drama" -> g.contains("drama") || g.contains("kdrama") || g.contains("c-drama")
        "TV Shows" -> item.isSeries || g.contains("tv") || g.contains("show")
        else -> true
    }
}
