package com.example

import android.app.PictureInPictureParams
import android.os.Build
import android.os.Bundle
import android.util.Rational
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import com.example.data.ComingSoonRequestRepository
import com.example.data.FlixoraAuthRepository
import com.example.data.FlixoraDownloadManager
import com.example.data.FlixoraHomeSection
import com.example.data.FlixoraMediaItem
import com.example.data.FlixoraRepository
import com.example.data.FlixoraRoute
import com.example.data.FlixoraTab
import com.example.data.OfflineConnectivity
import com.example.data.PlaybackSettingsRepository
import com.example.data.SavedMediaRepository
import com.example.data.WatchHistoryRepository
import com.example.ui.components.FlixoraGlassBottomNav
import com.example.ui.screens.BrowseSectorScreen
import com.example.ui.screens.ComingSoonScreen
import com.example.ui.screens.FlixoraDownloadsScreen
import com.example.ui.screens.FlixoraLoginScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.MeScreen
import com.example.ui.screens.MovieBoxPlayerScreen
import com.example.ui.screens.SavedLibraryScreen
import com.example.ui.screens.SearchScreen
import com.example.ui.theme.FlixoraBackground
import com.example.ui.theme.FlixoraTheme
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        FlixoraDownloadManager.init(applicationContext)
        setContent {
            FlixoraTheme {
                FlixoraApp(
                    onEnterPip = { enterFlixoraPip() }
                )
            }
        }
    }

    private fun enterFlixoraPip() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            runCatching {
                val params = PictureInPictureParams.Builder()
                    .setAspectRatio(Rational(16, 9))
                    .build()
                enterPictureInPictureMode(params)
            }
        }
    }
}

@Composable
private fun FlixoraApp(onEnterPip: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var authState by remember { mutableStateOf(FlixoraAuthRepository.currentState(context)) }
    var showLoginGate by remember { mutableStateOf(false) }

    var currentTab by remember { mutableStateOf(FlixoraTab.HOME) }
    var routeStack by remember { mutableStateOf<List<FlixoraRoute>>(emptyList()) }

    var homeSections by remember { mutableStateOf<List<FlixoraHomeSection>>(emptyList()) }
    var homeLoading by remember { mutableStateOf(true) }
    var homeError by remember { mutableStateOf<String?>(null) }
    var isOnline by remember { mutableStateOf(OfflineConnectivity.hasValidatedInternet(context)) }

    var savedItems by remember { mutableStateOf(SavedMediaRepository.load(context)) }
    var watchHistory by remember { mutableStateOf(WatchHistoryRepository.load(context)) }
    var settings by remember { mutableStateOf(PlaybackSettingsRepository.load(context)) }
    var requestedIds by remember { mutableStateOf(ComingSoonRequestRepository.localRequestedIds(context)) }
    val downloads by FlixoraDownloadManager.downloads.collectAsState()

    val savedIds = remember(savedItems) { savedItems.map { it.id }.toSet() }
    val allCatalogItems = remember(homeSections) {
        homeSections.flatMap { it.items }.distinctBy { it.id }
    }
    val comingSoonItems = remember(homeSections) {
        homeSections.filter {
            it.title.contains("coming soon", ignoreCase = true) ||
                it.title.contains("appointment", ignoreCase = true)
        }.flatMap { it.items }.distinctBy { it.id }
    }

    fun loadHome() {
        scope.launch {
            isOnline = OfflineConnectivity.hasValidatedInternet(context)
            homeLoading = true
            homeError = null
            val cached = FlixoraRepository.loadCachedHome(context)
            if (cached.isNotEmpty() && homeSections.isEmpty()) {
                homeSections = cached
            }
            if (isOnline) {
                runCatching {
                    val fresh = FlixoraRepository.refreshHome(context)
                    if (fresh.isNotEmpty()) {
                        homeSections = fresh
                    } else if (homeSections.isEmpty()) {
                        homeError = "Catalog returned no sections."
                    }
                }.onFailure {
                    if (homeSections.isEmpty()) {
                        homeError = it.message ?: "Unable to connect to MovieBox."
                    }
                }
            } else if (homeSections.isEmpty()) {
                homeError = "No internet connection."
            }
            homeLoading = false
        }
    }

    LaunchedEffect(Unit) {
        loadHome()
    }

    fun pushRoute(route: FlixoraRoute) {
        routeStack = routeStack + route
    }

    fun popRoute() {
        if (routeStack.isNotEmpty()) {
            routeStack = routeStack.dropLast(1)
        }
    }

    fun openPlayer(item: FlixoraMediaItem, localPath: String? = null, season: Int = 1, episode: Int = 1) {
        pushRoute(FlixoraRoute.Player(item, localPath, season, episode))
    }

    fun handleToggleSave(item: FlixoraMediaItem) {
        savedItems = SavedMediaRepository.toggle(context, item)
    }

    fun handleBellClick(item: FlixoraMediaItem) {
        scope.launch {
            runCatching { ComingSoonRequestRepository.submit(context, item.id) }
                .onSuccess { requestedIds = ComingSoonRequestRepository.localRequestedIds(context) }
        }
    }

    if (showLoginGate) {
        BackHandler { showLoginGate = false }
        FlixoraLoginScreen(
            onAuthenticated = { state ->
                authState = state
                showLoginGate = false
            },
            onContinueAsGuest = {
                authState = FlixoraAuthRepository.continueAsGuest(context)
                showLoginGate = false
            }
        )
        return
    }

    val activeRoute = routeStack.lastOrNull()

    Box(modifier = Modifier.fillMaxSize().background(FlixoraBackground)) {
        if (activeRoute != null) {
            when (activeRoute) {
                is FlixoraRoute.Search -> SearchScreen(
                    forYouItems = allCatalogItems,
                    onBack = { popRoute() },
                    onItemClick = { openPlayer(it) }
                )
                is FlixoraRoute.ComingSoon -> ComingSoonScreen(
                    items = comingSoonItems.ifEmpty { allCatalogItems.take(12) },
                    onBack = { popRoute() },
                    onItemClick = { openPlayer(it) }
                )
                is FlixoraRoute.Player -> MovieBoxPlayerScreen(
                    initialItem = activeRoute.item,
                    initialLocalPath = activeRoute.initialLocalPath,
                    initialSeason = activeRoute.initialSeason,
                    initialEpisode = activeRoute.initialEpisode,
                    isSaved = savedIds.contains(activeRoute.item.id),
                    settings = settings,
                    fallbackRecommended = allCatalogItems.filterNot { it.id == activeRoute.item.id }.take(16),
                    onToggleSave = ::handleToggleSave,
                    onHistoryUpdate = { entry ->
                        watchHistory = WatchHistoryRepository.upsert(context, entry)
                    },
                    onItemClick = { openPlayer(it) },
                    onEnterPip = onEnterPip,
                    onBack = { popRoute() }
                )
                else -> Unit
            }
        } else {
            when (currentTab) {
                FlixoraTab.HOME -> HomeScreen(
                    sections = homeSections,
                    savedIds = savedIds,
                    requestedIds = requestedIds,
                    isLoading = homeLoading,
                    isOnline = isOnline,
                    errorMessage = homeError,
                    onRetry = { loadHome() },
                    onOpenWifiSettings = { OfflineConnectivity.openWifiSettings(context) },
                    onSearchClick = { pushRoute(FlixoraRoute.Search) },
                    onComingSoonClick = { pushRoute(FlixoraRoute.ComingSoon) },
                    onItemClick = { openPlayer(it) },
                    onToggleSave = ::handleToggleSave,
                    onBellClick = ::handleBellClick
                )
                FlixoraTab.BROWSE -> BrowseSectorScreen(
                    seedItems = allCatalogItems,
                    onSearchClick = { pushRoute(FlixoraRoute.Search) },
                    onItemClick = { openPlayer(it) }
                )
                FlixoraTab.LIBRARY -> SavedLibraryScreen(
                    savedItems = savedItems,
                    history = watchHistory,
                    onItemClick = { openPlayer(it) },
                    onResumeHistory = { h -> openPlayer(h.item, season = h.season, episode = h.episode) },
                    onRemoveSaved = { id -> savedItems = SavedMediaRepository.remove(context, id) }
                )
                FlixoraTab.DOWNLOADS -> FlixoraDownloadsScreen(
                    downloads = downloads,
                    onPlayOffline = { entry ->
                        openPlayer(
                            item = entry.media,
                            localPath = entry.localPath,
                            season = entry.season.coerceAtLeast(1),
                            episode = entry.episode.coerceAtLeast(1)
                        )
                    },
                    onCancel = { id -> FlixoraDownloadManager.cancel(context, id) },
                    onDelete = { id -> FlixoraDownloadManager.delete(context, id) }
                )
                FlixoraTab.PROFILE -> MeScreen(
                    authState = authState,
                    savedCount = savedItems.size,
                    downloadsCount = downloads.size,
                    settings = settings,
                    onSettingsChange = { updated ->
                        settings = updated
                        PlaybackSettingsRepository.save(context, updated)
                    },
                    onOpenLibrary = { currentTab = FlixoraTab.LIBRARY },
                    onOpenDownloads = { currentTab = FlixoraTab.DOWNLOADS },
                    onOpenLogin = { showLoginGate = true },
                    onLogout = {
                        FlixoraAuthRepository.logout(context)
                        authState = null
                        showLoginGate = true
                    },
                    onAuthUpdated = { authState = it },
                    onCacheCleared = {
                        watchHistory = emptyList()
                        homeSections = emptyList()
                        loadHome()
                    }
                )
            }

            FlixoraGlassBottomNav(
                selectedTab = currentTab,
                onSelect = { currentTab = it },
                modifier = Modifier.align(Alignment.BottomCenter)
            )
        }
    }
}
