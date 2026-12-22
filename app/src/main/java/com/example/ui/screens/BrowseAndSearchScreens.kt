package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.NotificationsNone
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.data.ComingSoonRequestRepository
import com.example.data.ComingSoonRequestStatus
import com.example.data.FlixoraMediaItem
import com.example.data.FlixoraRepository
import com.example.ui.components.FlixoraContentRow
import com.example.ui.components.FlixoraGoldenRating
import com.example.ui.components.FlixoraPosterCard
import com.example.ui.theme.FlixoraBackground
import com.example.ui.theme.FlixoraError
import com.example.ui.theme.FlixoraGold
import com.example.ui.theme.FlixoraGoldBright
import com.example.ui.theme.FlixoraGoldCream
import com.example.ui.theme.FlixoraMainText
import com.example.ui.theme.FlixoraMutedText
import com.example.ui.theme.FlixoraPanel
import com.example.ui.theme.FlixoraPanelElevated
import com.example.ui.theme.FlixoraWarning
import com.example.ui.theme.RobotoSlabFamily
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private val browseTypes = listOf("All", "Movies", "Web Series", "Anime", "Drama", "TV Shows")
private val browseLanguages = listOf("All", "Hindi", "Bangla", "English", "Korean", "Japanese")
private val sortModes = listOf("Trending", "Top Rated", "Newest")

@Composable
fun BrowseSectorScreen(
    seedItems: List<FlixoraMediaItem>,
    onSearchClick: () -> Unit,
    onItemClick: (FlixoraMediaItem) -> Unit
) {
    var selectedType by remember { mutableStateOf("All") }
    var selectedLang by remember { mutableStateOf("All") }
    var selectedSort by remember { mutableStateOf("Trending") }
    var showSortMenu by remember { mutableStateOf(false) }

    var remoteItems by remember { mutableStateOf<List<FlixoraMediaItem>>(emptyList()) }
    var isLoading by remember { mutableStateOf(false) }
    var page by remember { mutableIntStateOf(1) }
    var hasMore by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    LaunchedEffect(selectedType, selectedLang) {
        isLoading = true
        page = 1
        val query = buildString {
            if (selectedLang != "All") append(selectedLang).append(" ")
            when (selectedType) {
                "Movies" -> append("movie")
                "Web Series" -> append("series")
                "Anime" -> append("anime")
                "Drama" -> append("drama")
                "TV Shows" -> append("tv show")
            }
        }.trim()
        runCatching {
            if (query.isEmpty()) {
                val trending = FlixoraRepository.trending(30)
                remoteItems = trending.ifEmpty { seedItems }
                hasMore = true
            } else {
                val res = FlixoraRepository.search(query, page = 1, perPage = 30)
                remoteItems = res.items
                hasMore = res.hasMore
            }
        }.onFailure {
            remoteItems = seedItems
            hasMore = false
        }
        isLoading = false
    }

    val displayed = remember(remoteItems, seedItems, selectedSort) {
        val base = remoteItems.ifEmpty { seedItems }.distinctBy { it.id }
        when (selectedSort) {
            "Top Rated" -> base.sortedByDescending { it.rating.toDoubleOrNull() ?: 0.0 }
            "Newest" -> base.sortedByDescending { it.releaseDate.ifBlank { it.year } }
            else -> base
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(FlixoraBackground)
            .statusBarsPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "Browse OTT",
                color = FlixoraMainText,
                fontFamily = RobotoSlabFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 24.sp
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box {
                    Text(
                        text = "$selectedSort ▾",
                        color = FlixoraGoldCream,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(FlixoraPanel)
                            .border(BorderStroke(0.8.dp, FlixoraGold.copy(alpha = 0.4f)), RoundedCornerShape(12.dp))
                            .clickable { showSortMenu = true }
                            .padding(horizontal = 12.dp, vertical = 10.dp)
                    )
                    DropdownMenu(
                        expanded = showSortMenu,
                        onDismissRequest = { showSortMenu = false },
                        containerColor = FlixoraPanelElevated
                    ) {
                        sortModes.forEach { mode ->
                            DropdownMenuItem(
                                text = { Text(mode, color = if (mode == selectedSort) FlixoraGoldBright else FlixoraMainText) },
                                onClick = {
                                    selectedSort = mode
                                    showSortMenu = false
                                }
                            )
                        }
                    }
                }
                IconButton(onClick = onSearchClick) {
                    Icon(Icons.Filled.Search, contentDescription = "Search", tint = FlixoraMainText)
                }
            }
        }

        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(browseTypes) { type ->
                FilterPill(label = type, selected = type == selectedType) { selectedType = type }
            }
        }
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(browseLanguages) { lang ->
                FilterPill(label = lang, selected = lang == selectedLang, goldOutline = true) { selectedLang = lang }
            }
        }

        Spacer(Modifier.height(6.dp))

        if (isLoading && displayed.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = FlixoraGoldBright)
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 112.dp),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 112.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(displayed, key = { it.id }) { item ->
                    FlixoraPosterCard(
                        item = item,
                        onClick = { onItemClick(item) },
                        cardWidth = 140.dp
                    )
                }
                if (hasMore && !isLoading) {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Load more",
                                color = FlixoraBackground,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(FlixoraGold)
                                    .clickable {
                                        scope.launch {
                                            isLoading = true
                                            val nextPage = page + 1
                                            val query = buildString {
                                                if (selectedLang != "All") append(selectedLang).append(" ")
                                                if (selectedType != "All") append(selectedType)
                                            }.trim()
                                            runCatching {
                                                val res = FlixoraRepository.search(query, page = nextPage, perPage = 30)
                                                remoteItems = (remoteItems + res.items).distinctBy { it.id }
                                                page = nextPage
                                                hasMore = res.hasMore
                                            }
                                            isLoading = false
                                        }
                                    }
                                    .padding(horizontal = 24.dp, vertical = 12.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FilterPill(
    label: String,
    selected: Boolean,
    goldOutline: Boolean = false,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(18.dp))
            .background(if (selected) FlixoraGold else FlixoraPanel)
            .border(
                BorderStroke(
                    0.8.dp,
                    when {
                        selected -> FlixoraGoldBright
                        goldOutline -> FlixoraGold.copy(alpha = 0.35f)
                        else -> Color.White.copy(alpha = 0.12f)
                    }
                ),
                RoundedCornerShape(18.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 13.dp, vertical = 9.dp)
    ) {
        Text(
            text = label,
            color = if (selected) FlixoraBackground else FlixoraMainText,
            fontSize = 12.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            maxLines = 1
        )
    }
}

@Composable
fun SearchScreen(
    forYouItems: List<FlixoraMediaItem>,
    onBack: () -> Unit,
    onItemClick: (FlixoraMediaItem) -> Unit
) {
    BackHandler(onBack = onBack)
    var query by remember { mutableStateOf("") }
    var suggestions by remember { mutableStateOf<List<String>>(emptyList()) }
    var results by remember { mutableStateOf<List<FlixoraMediaItem>>(emptyList()) }
    var isSearching by remember { mutableStateOf(false) }
    var searchError by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()

    fun runSearch(text: String) {
        val cleaned = text.trim()
        if (cleaned.isEmpty()) {
            results = emptyList()
            searchError = null
            return
        }
        scope.launch {
            isSearching = true
            searchError = null
            suggestions = emptyList()
            runCatching {
                val res = FlixoraRepository.search(cleaned, page = 1, perPage = 30)
                results = res.items.sortedByDescending { searchScore(cleaned, it.title) }
            }.onFailure {
                searchError = it.message ?: "Search failed"
            }
            isSearching = false
        }
    }

    LaunchedEffect(query) {
        val cleaned = query.trim()
        if (cleaned.length < 2) {
            suggestions = emptyList()
            return@LaunchedEffect
        }
        delay(280L)
        suggestions = runCatching { FlixoraRepository.suggest(cleaned) }.getOrDefault(emptyList())
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(FlixoraBackground)
            .statusBarsPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack, modifier = Modifier.testTag("search_back_button")) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = FlixoraMainText)
            }
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Search movies, anime, series…", color = FlixoraMutedText, fontSize = 14.sp) },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(onClick = {
                            query = ""
                            results = emptyList()
                            suggestions = emptyList()
                        }) {
                            Icon(Icons.Filled.Close, contentDescription = "Clear", tint = FlixoraMutedText)
                        }
                    }
                },
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { runSearch(query) }),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = FlixoraGold,
                    unfocusedBorderColor = Color.White.copy(alpha = 0.2f),
                    focusedTextColor = FlixoraMainText,
                    unfocusedTextColor = FlixoraMainText,
                    cursorColor = FlixoraGoldBright,
                    focusedContainerColor = FlixoraPanel,
                    unfocusedContainerColor = FlixoraPanel
                ),
                modifier = Modifier
                    .weight(1f)
                    .testTag("search_input")
            )
            Spacer(Modifier.width(6.dp))
            Box(
                modifier = Modifier
                    .height(48.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(FlixoraGold)
                    .clickable { runSearch(query) }
                    .padding(horizontal = 14.dp)
                    .testTag("search_go_button"),
                contentAlignment = Alignment.Center
            ) {
                Text("Go", color = FlixoraBackground, fontWeight = FontWeight.Bold, fontSize = 13.sp)
            }
        }

        if (suggestions.isNotEmpty() && results.isEmpty()) {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(suggestions) { word ->
                    Text(
                        text = word,
                        color = FlixoraGoldCream,
                        fontSize = 12.sp,
                        modifier = Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .background(FlixoraPanel)
                            .border(BorderStroke(0.8.dp, FlixoraGold.copy(alpha = 0.3f)), RoundedCornerShape(14.dp))
                            .clickable {
                                query = word
                                runSearch(word)
                            }
                            .padding(horizontal = 12.dp, vertical = 10.dp)
                    )
                }
            }
        }

        if (searchError != null) {
            Text(
                text = searchError.orEmpty(),
                color = FlixoraWarning,
                fontSize = 12.sp,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
            )
        }

        if (isSearching) {
            Box(modifier = Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = FlixoraGoldBright)
            }
        } else if (results.isNotEmpty()) {
            LazyColumn(
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 100.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(results, key = { it.id }) { item ->
                    SearchResultRow(item = item, onClick = { onItemClick(item) })
                }
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(top = 12.dp, bottom = 100.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                item {
                    FlixoraContentRow(
                        title = "For You",
                        items = forYouItems.take(14),
                        onItemClick = onItemClick
                    )
                }
                item {
                    FlixoraContentRow(
                        title = "Popular Movies",
                        items = forYouItems.filterNot { it.isSeries }.take(14),
                        onItemClick = onItemClick
                    )
                }
                item {
                    FlixoraContentRow(
                        title = "Top Series",
                        items = forYouItems.filter { it.isSeries }.take(14),
                        onItemClick = onItemClick
                    )
                }
            }
        }
    }
}

@Composable
private fun SearchResultRow(item: FlixoraMediaItem, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(FlixoraPanel)
            .clickable(onClick = onClick)
            .padding(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        AsyncImage(
            model = item.cover.ifBlank { item.backdrop },
            contentDescription = item.title,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .width(64.dp)
                .height(92.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(Color(0xFF252525))
        )
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = item.title,
                color = FlixoraMainText,
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = listOfNotNull(item.typeLabel, item.year.takeIf { it.isNotBlank() }).joinToString(" • "),
                    color = FlixoraGoldLightOr,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold
                )
                FlixoraGoldenRating(rating = item.rating, compact = true)
            }
            if (item.genre.isNotBlank()) {
                Text(
                    text = item.genre,
                    color = FlixoraMutedText,
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun ComingSoonScreen(
    items: List<FlixoraMediaItem>,
    onBack: () -> Unit,
    onItemClick: (FlixoraMediaItem) -> Unit
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var statuses by remember { mutableStateOf<Map<String, ComingSoonRequestStatus>>(emptyMap()) }
    var errors by remember { mutableStateOf<Map<String, String>>(emptyMap()) }

    LaunchedEffect(items) {
        items.take(15).forEach { item ->
            runCatching {
                ComingSoonRequestRepository.getStatus(context, item.id)
            }.onSuccess { status ->
                statuses = statuses + (item.id to status)
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(FlixoraBackground)
            .statusBarsPadding()
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = FlixoraMainText)
            }
            Text(
                text = "Coming Soon",
                color = FlixoraMainText,
                fontFamily = RobotoSlabFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 22.sp
            )
        }
        LazyColumn(
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 100.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (items.isEmpty()) {
                item {
                    Box(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 80.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("No upcoming releases announced yet.", color = FlixoraMutedText)
                    }
                }
            }
            items(items, key = { it.id }) { item ->
                val status = statuses[item.id]
                val requested = status?.requested ?: false
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(FlixoraPanel)
                        .border(BorderStroke(0.8.dp, FlixoraGold.copy(alpha = 0.25f)), RoundedCornerShape(16.dp))
                        .clickable { onItemClick(item) }
                        .padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AsyncImage(
                        model = item.cover.ifBlank { item.backdrop },
                        contentDescription = item.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .width(74.dp)
                            .height(106.dp)
                            .clip(RoundedCornerShape(10.dp))
                    )
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        Text(
                            text = item.title,
                            color = FlixoraMainText,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = item.releaseDate.ifBlank { item.year.ifBlank { "Release date TBA" } },
                            color = FlixoraGoldLightOr,
                            fontSize = 12.sp
                        )
                        if (status != null && status.requestCount > 0L) {
                            Text(
                                text = "${status.requestCount} requests",
                                color = FlixoraMutedText,
                                fontSize = 11.sp
                            )
                        }
                        errors[item.id]?.let {
                            Text(it, color = FlixoraError, fontSize = 11.sp)
                        }
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (requested) Color(0xFF38332A) else FlixoraGold)
                                .border(BorderStroke(1.dp, FlixoraGold), RoundedCornerShape(12.dp))
                                .clickable {
                                    scope.launch {
                                        errors = errors - item.id
                                        runCatching { ComingSoonRequestRepository.submit(context, item.id) }
                                            .onSuccess { statuses = statuses + (item.id to it) }
                                            .onFailure { errors = errors + (item.id to (it.message ?: "Request failed")) }
                                    }
                                }
                                .padding(horizontal = 12.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = if (requested) Icons.Filled.NotificationsActive else Icons.Filled.NotificationsNone,
                                contentDescription = null,
                                tint = if (requested) FlixoraGoldBright else FlixoraBackground,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = if (requested) "Requested" else "Notify Me",
                                color = if (requested) FlixoraGoldBright else FlixoraBackground,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }
}

private val FlixoraGoldLightOr = Color(0xFFF2CF75)

private fun searchScore(query: String, title: String): Int {
    val q = query.lowercase().trim()
    val t = title.lowercase().trim()
    return when {
        t == q -> 1000
        t.startsWith(q) -> 800
        t.contains(q) -> 600
        else -> 100 - levenshtein(q, t.take(q.length + 6)).coerceAtMost(99)
    }
}

private fun levenshtein(a: String, b: String): Int {
    if (a == b) return 0
    if (a.isEmpty()) return b.length
    if (b.isEmpty()) return a.length
    val dp = IntArray(b.length + 1) { it }
    for (i in 1..a.length) {
        var prev = dp[0]
        dp[0] = i
        for (j in 1..b.length) {
            val temp = dp[j]
            val cost = if (a[i - 1] == b[j - 1]) 0 else 1
            dp[j] = minOf(dp[j] + 1, dp[j - 1] + 1, prev + cost)
            prev = temp
        }
    }
    return dp[b.length]
}
