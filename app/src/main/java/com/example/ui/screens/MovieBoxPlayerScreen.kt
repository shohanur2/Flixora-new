package com.example.ui.screens

import android.app.Activity
import android.content.pm.ActivityInfo
import android.net.Uri
import android.util.Log
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.activity.compose.BackHandler
import androidx.annotation.OptIn
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.datasource.HttpDataSource
import androidx.media3.datasource.okhttp.OkHttpDataSource
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.dash.DashMediaSource
import androidx.media3.exoplayer.hls.HlsMediaSource
import androidx.media3.exoplayer.source.ProgressiveMediaSource
import androidx.media3.exoplayer.upstream.DefaultLoadErrorHandlingPolicy
import androidx.media3.exoplayer.upstream.LoadErrorHandlingPolicy
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import coil.compose.AsyncImage
import com.example.data.FlixoraCastMember
import com.example.data.FlixoraDownloadManager
import com.example.data.FlixoraDub
import com.example.data.FlixoraMediaItem
import com.example.data.FlixoraPlaybackSettings
import com.example.data.FlixoraRepository
import com.example.data.FlixoraSeason
import com.example.data.FlixoraStreamLink
import com.example.data.FlixoraSubtitleLink
import com.example.data.SparkBoxClient
import com.example.data.SparkBoxConfig
import com.example.data.StreamKind
import com.example.data.SubtitleCue
import com.example.data.SubtitleParser
import com.example.data.WatchHistoryEntry
import com.example.ui.components.FlixoraContentRow
import com.example.ui.components.FlixoraGoldenRating
import com.example.ui.components.NetflixControlsOverlay
import com.example.ui.components.WebVideoController
import com.example.ui.components.WebVideoFallbackPlayer
import com.example.ui.theme.FlixoraBackground
import com.example.ui.theme.FlixoraError
import com.example.ui.theme.FlixoraGold
import com.example.ui.theme.FlixoraGoldBright
import com.example.ui.theme.FlixoraGoldCream
import com.example.ui.theme.FlixoraMainText
import com.example.ui.theme.FlixoraMutedText
import com.example.ui.theme.FlixoraPanel
import com.example.ui.theme.FlixoraPanelElevated
import com.example.ui.theme.FlixoraSuccess
import com.example.ui.theme.RobotoSlabFamily
import kotlinx.coroutines.delay
import java.io.File
import kotlin.math.abs

@OptIn(UnstableApi::class)
@Composable
fun MovieBoxPlayerScreen(
    initialItem: FlixoraMediaItem,
    initialLocalPath: String? = null,
    initialSeason: Int = 1,
    initialEpisode: Int = 1,
    isSaved: Boolean,
    settings: FlixoraPlaybackSettings,
    fallbackRecommended: List<FlixoraMediaItem>,
    onToggleSave: (FlixoraMediaItem) -> Unit,
    onHistoryUpdate: (WatchHistoryEntry) -> Unit,
    onItemClick: (FlixoraMediaItem) -> Unit,
    onEnterPip: () -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val activity = context as? Activity

    var item by remember(initialItem.id) { mutableStateOf(initialItem) }
    var dubs by remember(initialItem.id) { mutableStateOf<List<FlixoraDub>>(emptyList()) }
    var cast by remember(initialItem.id) { mutableStateOf<List<FlixoraCastMember>>(emptyList()) }
    var seasons by remember(initialItem.id) { mutableStateOf<List<FlixoraSeason>>(emptyList()) }
    var selectedSeason by remember(initialItem.id) { mutableIntStateOf(initialSeason.coerceAtLeast(1)) }
    var selectedEpisode by remember(initialItem.id) { mutableIntStateOf(initialEpisode.coerceAtLeast(1)) }

    var streams by remember(initialItem.id) { mutableStateOf<List<FlixoraStreamLink>>(emptyList()) }
    var subtitles by remember(initialItem.id) { mutableStateOf<List<FlixoraSubtitleLink>>(emptyList()) }
    var selectedStream by remember(initialItem.id) { mutableStateOf<FlixoraStreamLink?>(null) }
    var selectedSubtitle by remember(initialItem.id) { mutableStateOf<FlixoraSubtitleLink?>(null) }
    var activeCues by remember(initialItem.id) { mutableStateOf<List<SubtitleCue>>(emptyList()) }

    var isResolving by remember(initialItem.id) { mutableStateOf(initialLocalPath == null) }
    var streamError by remember(initialItem.id) { mutableStateOf<String?>(null) }
    var failedStreamUrls by remember(initialItem.id) { mutableStateOf<Set<String>>(emptySet()) }
    var headerProfileIndex by remember(initialItem.id) { mutableIntStateOf(0) }
    var useWebViewFallback by remember(initialItem.id) { mutableStateOf(false) }
    var webFallbackAttemptedUrls by remember(initialItem.id) { mutableStateOf<Set<String>>(emptySet()) }
    var retryNonce by remember(initialItem.id) { mutableIntStateOf(0) }
    var downloadNotice by remember(initialItem.id) { mutableStateOf<String?>(null) }
    var recommended by remember(initialItem.id) { mutableStateOf(fallbackRecommended) }

    var isFullscreen by remember { mutableStateOf(false) }
    var controlsVisible by remember { mutableStateOf(true) }
    var isScrubbing by remember { mutableStateOf(false) }
    var isPlaying by remember { mutableStateOf(false) }
    var isBuffering by remember { mutableStateOf(false) }
    var positionMs by remember { mutableLongStateOf(0L) }
    var bufferedMs by remember { mutableLongStateOf(0L) }
    var durationMs by remember { mutableLongStateOf(0L) }
    var playbackSpeed by remember { mutableFloatStateOf(1f) }
    var pendingSeekMs by remember { mutableLongStateOf(0L) }
    var doubleTapFeedback by remember { mutableStateOf<String?>(null) }

    var showQualityDialog by remember { mutableStateOf(false) }
    var showAudioSubDialog by remember { mutableStateOf(false) }
    var showSpeedDialog by remember { mutableStateOf(false) }
    var showEpisodesDialog by remember { mutableStateOf(false) }

    val exoPlayer = remember(context) { ExoPlayer.Builder(context).build() }
    val webVideoController = remember { WebVideoController() }

    val isSeriesContent = item.subjectType != 1 && (
        item.isSeries || seasons.any { it.se >= 1 || it.episodes.size > 1 }
    )
    val orderedEpisodes = remember(seasons) {
        seasons.flatMap { season -> season.episodes.map { ep -> season.se to ep } }
    }
    val currentEpIdx = remember(orderedEpisodes, selectedSeason, selectedEpisode) {
        orderedEpisodes.indexOfFirst { it.first == selectedSeason && it.second == selectedEpisode }
    }
    val hasPrevEpisode = isSeriesContent && currentEpIdx > 0
    val hasNextEpisode = isSeriesContent && currentEpIdx >= 0 && currentEpIdx < orderedEpisodes.lastIndex

    fun switchEpisode(se: Int, ep: Int) {
        if (se == selectedSeason && ep == selectedEpisode) return
        pendingSeekMs = 0L
        positionMs = 0L
        durationMs = 0L
        bufferedMs = 0L
        selectedSeason = se
        selectedEpisode = ep
        controlsVisible = true
    }

    fun stepEpisode(delta: Int) {
        val target = orderedEpisodes.getOrNull(currentEpIdx + delta) ?: return
        switchEpisode(target.first, target.second)
    }

    fun activePlayPause() {
        if (useWebViewFallback) {
            webVideoController.togglePlayPause()
        } else if (exoPlayer.isPlaying) {
            exoPlayer.pause()
        } else {
            exoPlayer.play()
        }
    }

    fun activeSeekTo(targetMs: Long) {
        val clamped = targetMs.coerceIn(0L, durationMs.coerceAtLeast(targetMs.coerceAtLeast(0L)))
        positionMs = clamped
        if (useWebViewFallback) {
            webVideoController.seekTo(clamped)
        } else {
            exoPlayer.seekTo(clamped)
        }
    }

    fun activeSetSpeed(speed: Float) {
        playbackSpeed = speed
        exoPlayer.setPlaybackSpeed(speed)
        if (useWebViewFallback) {
            webVideoController.setSpeed(speed)
        }
    }

    fun setImmersive(fullscreen: Boolean) {
        isFullscreen = fullscreen
        activity?.let { act ->
            act.requestedOrientation = if (fullscreen) {
                ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
            } else {
                ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
            }
            val controller = WindowCompat.getInsetsController(act.window, act.window.decorView)
            if (fullscreen) {
                controller.hide(WindowInsetsCompat.Type.systemBars())
                controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            } else {
                controller.show(WindowInsetsCompat.Type.systemBars())
            }
        }
    }

    BackHandler {
        if (isFullscreen) {
            setImmersive(false)
        } else {
            onBack()
        }
    }

    DisposableEffect(exoPlayer) {
        val listener = object : Player.Listener {
            override fun onIsPlayingChanged(playing: Boolean) {
                if (!useWebViewFallback) isPlaying = playing
            }

            override fun onPlaybackStateChanged(state: Int) {
                if (useWebViewFallback) return
                isBuffering = state == Player.STATE_BUFFERING
                if (state == Player.STATE_READY) {
                    durationMs = exoPlayer.duration.coerceAtLeast(0L)
                    if (pendingSeekMs > 0L) {
                        exoPlayer.seekTo(pendingSeekMs)
                        pendingSeekMs = 0L
                    }
                } else if (state == Player.STATE_ENDED && hasNextEpisode) {
                    stepEpisode(1)
                }
            }

            override fun onPlayerError(error: PlaybackException) {
                if (useWebViewFallback) return
                val httpCause = generateSequence<Throwable>(error) { it.cause }
                    .filterIsInstance<HttpDataSource.InvalidResponseCodeException>()
                    .firstOrNull()
                val failedUrl = selectedStream?.url.orEmpty()
                val host = runCatching { Uri.parse(failedUrl).host }.getOrNull().orEmpty()
                val bodySnippet = httpCause?.let {
                    runCatching {
                        it.responseBody.decodeToString()
                            .replace(Regex("""<[^>]*>"""), " ")
                            .replace(Regex("""\s+"""), " ")
                            .trim()
                            .take(120)
                    }.getOrNull().orEmpty()
                }.orEmpty()
                val diagHeaders = httpCause?.headerFields
                    ?.filterKeys { key ->
                        key != null && listOf("server", "eagleid", "x-ser", "via", "content-type", "x-oss-cdn-auth")
                            .any { it.equals(key, ignoreCase = true) }
                    }
                    ?.entries
                    ?.joinToString(", ") { (k, v) -> "$k=${v.joinToString(";")}" }
                    .orEmpty()
                val willRetry = httpCause != null && (headerProfileIndex < 2 || (httpCause.responseCode in listOf(403, 426, 428, 429) && failedUrl !in webFallbackAttemptedUrls))
                if (httpCause != null) {
                    val msg = "HTTP ${httpCause.responseCode} profile=$headerProfileIndex host=$host " +
                        "msg=${httpCause.responseMessage} body=$bodySnippet headers=[$diagHeaders]"
                    if (willRetry) Log.w("FLIXORA_PLAYER", msg) else Log.e("FLIXORA_PLAYER", msg)
                } else {
                    Log.e("FLIXORA_PLAYER", "Playback error profile=$headerProfileIndex host=$host", error)
                }

                // Try DefaultHttpDataSource (0) -> OkHttp HTTP/1.1 TLS 1.2 (1) -> Native UA (2)
                if (httpCause != null && headerProfileIndex < 2 && failedUrl.isNotBlank()) {
                    pendingSeekMs = exoPlayer.currentPosition.coerceAtLeast(0L)
                    headerProfileIndex += 1
                    streamError = null
                    return
                }

                // If CDN rejects ExoPlayer/Conscrypt TLS with 426/428/429/403, switch seamlessly to Chromium WebView engine
                val isCdnBlock = httpCause != null && httpCause.responseCode in listOf(403, 426, 428, 429)
                if (isCdnBlock && failedUrl.startsWith("http") && failedUrl !in webFallbackAttemptedUrls) {
                    Log.i("FLIXORA_PLAYER", "Switching to Chromium WebView fallback for $host (HTTP ${httpCause?.responseCode})")
                    pendingSeekMs = exoPlayer.currentPosition.coerceAtLeast(0L)
                    webFallbackAttemptedUrls = webFallbackAttemptedUrls + failedUrl
                    exoPlayer.stop()
                    streamError = null
                    isBuffering = true
                    useWebViewFallback = true
                    return
                }

                if (failedUrl.isNotBlank()) {
                    val updatedFailed = failedStreamUrls + failedUrl
                    failedStreamUrls = updatedFailed
                    val nextFallback = streams.firstOrNull { it.url.isNotBlank() && it.url !in updatedFailed }
                    if (nextFallback != null) {
                        pendingSeekMs = exoPlayer.currentPosition.coerceAtLeast(0L)
                        headerProfileIndex = 0
                        useWebViewFallback = false
                        streamError = null
                        selectedStream = nextFallback
                        return
                    }
                }

                streamError = if (httpCause != null) {
                    val detail = bodySnippet.ifBlank { error.errorCodeName }
                    val suffix = if (httpCause.responseCode == 426) " — CDN blocked this emulator/network" else ""
                    "HTTP ${httpCause.responseCode}${if (host.isNotBlank()) " ($host)" else ""}: $detail$suffix"
                } else {
                    "Playback error: ${error.errorCodeName}"
                }
                isBuffering = false
            }
        }
        exoPlayer.addListener(listener)
        onDispose {
            val pos = positionMs.coerceAtLeast(exoPlayer.currentPosition.coerceAtLeast(0L))
            val dur = durationMs.coerceAtLeast(exoPlayer.duration.coerceAtLeast(0L))
            if (pos > 3000L) {
                onHistoryUpdate(
                    WatchHistoryEntry(
                        item = item,
                        season = selectedSeason,
                        episode = selectedEpisode,
                        positionMs = pos,
                        durationMs = dur
                    )
                )
            }
            exoPlayer.removeListener(listener)
            exoPlayer.release()
            webVideoController.release()
            activity?.let { act ->
                act.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
                WindowCompat.getInsetsController(act.window, act.window.decorView)
                    .show(WindowInsetsCompat.Type.systemBars())
            }
        }
    }

    // Play local offline file directly
    LaunchedEffect(initialLocalPath) {
        if (!initialLocalPath.isNullOrBlank()) {
            useWebViewFallback = false
            val file = File(initialLocalPath)
            if (file.exists()) {
                val uri = Uri.fromFile(file)
                val mediaSource = ProgressiveMediaSource.Factory(DefaultDataSource.Factory(context))
                    .createMediaSource(MediaItem.fromUri(uri))
                exoPlayer.setMediaSource(mediaSource)
                exoPlayer.prepare()
                exoPlayer.playWhenReady = true
                isResolving = false
            } else {
                streamError = "Offline file not found."
                isResolving = false
            }
        }
    }

    // Fetch rich detail, seasons (only for Web Series / Drama / Anime / TV Shows — never movies), cast, and recommendations
    LaunchedEffect(initialItem.id) {
        runCatching {
            val rich = FlixoraRepository.detailRich(initialItem)
            item = rich.item
            dubs = rich.dubs
            cast = rich.cast
            val treatAsSeries = rich.item.subjectType != 1 && (rich.item.isSeries || rich.seasons.any { it.se >= 1 || it.episodes.size > 1 })
            if (treatAsSeries) {
                var loadedSeasons = rich.seasons.filter { it.se >= 1 || it.episodes.size > 1 }
                if (loadedSeasons.isEmpty()) {
                    loadedSeasons = FlixoraRepository.seasons(rich.item.id).filter { it.se >= 1 || it.episodes.size > 1 }
                }
                seasons = loadedSeasons
                if (loadedSeasons.isNotEmpty() && loadedSeasons.none { it.se == selectedSeason && selectedEpisode in it.episodes }) {
                    selectedSeason = loadedSeasons.first().se
                    selectedEpisode = loadedSeasons.first().episodes.firstOrNull() ?: 1
                }
            } else {
                seasons = emptyList()
            }
            val recQuery = rich.item.genre.substringBefore(',').trim().ifBlank { rich.item.title.substringBefore(' ') }
            if (recQuery.isNotBlank()) {
                val rec = FlixoraRepository.search(recQuery, page = 1, perPage = 16).items
                    .filterNot { it.id == rich.item.id }
                if (rec.isNotEmpty()) recommended = rec
            }
        }
    }

    // Resolve streams whenever item/season/episode changes
    LaunchedEffect(item.id, selectedSeason, selectedEpisode, initialLocalPath, retryNonce) {
        if (!initialLocalPath.isNullOrBlank()) return@LaunchedEffect
        isResolving = true
        streamError = null
        failedStreamUrls = emptySet()
        webFallbackAttemptedUrls = emptySet()
        useWebViewFallback = false
        headerProfileIndex = 0
        streams = emptyList()
        selectedStream = null
        exoPlayer.stop()
        runCatching {
            val resolveAsSeries = item.subjectType != 1 && (item.isSeries || seasons.any { it.se >= 1 || it.episodes.size > 1 })
            val detail = FlixoraRepository.playDetail(item)
            val result = FlixoraRepository.streams(
                detail = detail,
                dubs = dubs,
                season = if (resolveAsSeries) selectedSeason else 0,
                episode = if (resolveAsSeries) selectedEpisode else 0,
                isSeries = resolveAsSeries
            )
            streams = result.links
            subtitles = result.subtitles
            if (result.links.isEmpty()) {
                streamError = result.note.ifBlank { "No playable stream available for this title right now." }
            } else {
                val preferred = if (settings.autoQuality) {
                    result.links.firstOrNull { it.kind == StreamKind.HLS || it.kind == StreamKind.DASH }
                        ?: result.links.firstOrNull { it.quality in 480..720 }
                        ?: result.links.firstOrNull { it.quality in 360..1080 }
                        ?: result.links.first()
                } else {
                    result.links.minByOrNull { abs(it.quality - settings.preferredQuality) }
                        ?: result.links.first()
                }
                selectedStream = preferred
            }
        }.onFailure {
            streamError = it.message ?: "Could not load stream."
        }
        isResolving = false
    }

    // Load selected stream into ExoPlayer (skipped when WebView fallback is active for this stream)
    LaunchedEffect(selectedStream, headerProfileIndex, retryNonce, useWebViewFallback) {
        val stream = selectedStream ?: return@LaunchedEffect
        if (useWebViewFallback) return@LaunchedEffect
        streamError = null
        val baseProps = stream.headers.filterKeys {
            !it.equals("User-Agent", ignoreCase = true) &&
                !it.equals("Origin", ignoreCase = true) &&
                !it.equals("Referer", ignoreCase = true)
        }
        val useOkHttp = headerProfileIndex == 1
        val (ua, headers) = when (headerProfileIndex) {
            0 -> SparkBoxConfig.UA_DESKTOP to (baseProps + mapOf(
                "Referer" to "https://movie-box.co/",
                "Accept" to "*/*",
                "Accept-Language" to "en-US,en;q=0.9"
            ))
            1 -> SparkBoxConfig.UA_DESKTOP to (baseProps + mapOf(
                "Referer" to "https://movie-box.co/",
                "Accept" to "*/*",
                "Accept-Language" to "en-US,en;q=0.9",
                "Sec-Fetch-Dest" to "video",
                "Sec-Fetch-Mode" to "no-cors",
                "Sec-Fetch-Site" to "cross-site"
            ))
            else -> SparkBoxConfig.UA_V4 to (baseProps + mapOf(
                "Referer" to "https://movie-box.co/",
                "Accept" to "*/*"
            ))
        }
        val dataSourceFactory: HttpDataSource.Factory = if (useOkHttp) {
            OkHttpDataSource.Factory(SparkBoxClient.mediaHttp)
                .setUserAgent(ua)
                .setDefaultRequestProperties(headers)
        } else {
            DefaultHttpDataSource.Factory()
                .setAllowCrossProtocolRedirects(true)
                .setConnectTimeoutMs(15_000)
                .setReadTimeoutMs(25_000)
                .setUserAgent(ua)
                .setDefaultRequestProperties(headers)
        }
        // Fail fast on HTTP 4xx (except 408) so fallback switches immediately
        val loadErrorPolicy = object : DefaultLoadErrorHandlingPolicy() {
            override fun getRetryDelayMsFor(loadErrorInfo: LoadErrorHandlingPolicy.LoadErrorInfo): Long {
                val httpErr = generateSequence<Throwable>(loadErrorInfo.exception) { it.cause }
                    .filterIsInstance<HttpDataSource.InvalidResponseCodeException>()
                    .firstOrNull()
                if (httpErr != null && httpErr.responseCode in 400..499 && httpErr.responseCode != 408) {
                    return C.TIME_UNSET
                }
                return super.getRetryDelayMsFor(loadErrorInfo)
            }
        }
        val mediaItem = MediaItem.fromUri(stream.url)
        val source = when (stream.kind) {
            StreamKind.HLS -> HlsMediaSource.Factory(dataSourceFactory)
                .setLoadErrorHandlingPolicy(loadErrorPolicy)
                .createMediaSource(mediaItem)
            StreamKind.DASH -> DashMediaSource.Factory(dataSourceFactory)
                .setLoadErrorHandlingPolicy(loadErrorPolicy)
                .createMediaSource(mediaItem)
            StreamKind.MP4 -> ProgressiveMediaSource.Factory(dataSourceFactory)
                .setLoadErrorHandlingPolicy(loadErrorPolicy)
                .createMediaSource(mediaItem)
        }
        exoPlayer.setMediaSource(source)
        exoPlayer.setPlaybackSpeed(playbackSpeed)
        exoPlayer.prepare()
        exoPlayer.playWhenReady = true
    }

    // Load selected subtitle cues
    LaunchedEffect(selectedSubtitle) {
        val sub = selectedSubtitle
        activeCues = if (sub == null) {
            emptyList()
        } else {
            SubtitleParser.loadCues(sub.url, selectedStream?.headers.orEmpty())
        }
    }

    // Live ExoPlayer ticker & history save
    LaunchedEffect(exoPlayer, useWebViewFallback) {
        var tick = 0
        while (true) {
            if (!useWebViewFallback) {
                positionMs = exoPlayer.currentPosition.coerceAtLeast(0L)
                bufferedMs = exoPlayer.bufferedPosition.coerceAtLeast(0L)
                durationMs = exoPlayer.duration.coerceAtLeast(0L)
            }
            tick++
            if (tick % 20 == 0 && positionMs > 3000L) {
                onHistoryUpdate(
                    WatchHistoryEntry(
                        item = item,
                        season = selectedSeason,
                        episode = selectedEpisode,
                        positionMs = positionMs,
                        durationMs = durationMs
                    )
                )
            }
            delay(400L)
        }
    }

    // Auto-hide controls while playing (paused while scrubbing)
    LaunchedEffect(controlsVisible, isPlaying, isScrubbing) {
        if (controlsVisible && isPlaying && !isScrubbing) {
            delay(3600L)
            controlsVisible = false
        }
    }

    // Fade out double-tap indicator
    LaunchedEffect(doubleTapFeedback) {
        if (doubleTapFeedback != null) {
            delay(700L)
            doubleTapFeedback = null
        }
    }

    val currentCueText = remember(activeCues, positionMs) {
        activeCues.firstOrNull { positionMs in it.startMs..it.endMs }?.text.orEmpty()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(FlixoraBackground)
            .then(if (!isFullscreen) Modifier.statusBarsPadding() else Modifier)
    ) {
        // Player Viewport
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .then(if (isFullscreen) Modifier.fillMaxSize() else Modifier.aspectRatio(16f / 9f))
                .background(Color.Black)
                .pointerInput(durationMs, useWebViewFallback) {
                    detectTapGestures(
                        onTap = { controlsVisible = !controlsVisible },
                        onDoubleTap = { offset ->
                            if (offset.x < size.width / 2f) {
                                activeSeekTo((positionMs - 10_000L).coerceAtLeast(0L))
                                doubleTapFeedback = "-10s"
                            } else {
                                activeSeekTo((positionMs + 10_000L).coerceAtMost(durationMs.coerceAtLeast(positionMs + 10_000L)))
                                doubleTapFeedback = "+10s"
                            }
                        }
                    )
                }
        ) {
            if (useWebViewFallback && selectedStream != null) {
                WebVideoFallbackPlayer(
                    url = selectedStream!!.url,
                    startPositionMs = pendingSeekMs,
                    playbackSpeed = playbackSpeed,
                    controller = webVideoController,
                    onStateUpdate = { state ->
                        positionMs = state.positionMs
                        durationMs = state.durationMs
                        bufferedMs = state.bufferedMs
                        isPlaying = state.isPlaying
                        isBuffering = state.isBuffering
                        if (state.ended && hasNextEpisode) {
                            stepEpisode(1)
                        } else if (state.errorCode != 0) {
                            val failedUrl = selectedStream?.url.orEmpty()
                            val host = runCatching { Uri.parse(failedUrl).host }.getOrNull().orEmpty()
                            Log.e("FLIXORA_PLAYER", "WebView video error code=${state.errorCode} msg=${state.errorMessage} host=$host")
                            val updatedFailed = failedStreamUrls + failedUrl
                            failedStreamUrls = updatedFailed
                            val nextFallback = streams.firstOrNull { it.url.isNotBlank() && it.url !in updatedFailed }
                            if (nextFallback != null) {
                                pendingSeekMs = positionMs
                                headerProfileIndex = 0
                                useWebViewFallback = false
                                streamError = null
                                selectedStream = nextFallback
                            } else {
                                streamError = "Could not play from $host (${state.errorMessage})."
                                isBuffering = false
                            }
                        }
                    },
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                AndroidView(
                    factory = { ctx ->
                        PlayerView(ctx).apply {
                            useController = false
                            resizeMode = AspectRatioFrameLayout.RESIZE_MODE_FIT
                            layoutParams = FrameLayout.LayoutParams(
                                ViewGroup.LayoutParams.MATCH_PARENT,
                                ViewGroup.LayoutParams.MATCH_PARENT
                            )
                            player = exoPlayer
                        }
                    },
                    update = { it.player = exoPlayer },
                    modifier = Modifier.fillMaxSize()
                )
            }

            // Double-tap seek feedback pill
            doubleTapFeedback?.let { label ->
                Box(
                    modifier = Modifier
                        .align(if (label.startsWith("-")) Alignment.CenterStart else Alignment.CenterEnd)
                        .padding(horizontal = 36.dp)
                        .clip(CircleShape)
                        .background(Color(0xB3000000))
                        .padding(horizontal = 16.dp, vertical = 10.dp)
                ) {
                    Text(label, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                }
            }

            // Subtitle overlay
            if (currentCueText.isNotEmpty()) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(
                            bottom = if (controlsVisible) 98.dp else 18.dp,
                            start = 18.dp,
                            end = 18.dp
                        )
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color.Black.copy(alpha = settings.subtitleBgAlpha))
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = currentCueText,
                        color = Color.White,
                        fontSize = settings.subtitleSizeSp.sp,
                        textAlign = TextAlign.Center,
                        fontWeight = FontWeight.Medium
                    )
                }
            }

            if ((isResolving || isBuffering) && streamError == null) {
                CircularProgressIndicator(
                    color = FlixoraGoldBright,
                    strokeWidth = 3.dp,
                    modifier = Modifier.align(Alignment.Center).size(42.dp)
                )
            }

            if (streamError != null && !isResolving) {
                Column(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(horizontal = 20.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color(0xE6101010))
                        .border(BorderStroke(0.6.dp, Color.White.copy(alpha = 0.14f)), RoundedCornerShape(14.dp))
                        .padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = streamError.orEmpty(),
                        color = FlixoraError,
                        fontSize = 12.sp,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = "Retry",
                        color = FlixoraBackground,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(FlixoraGold)
                            .clickable {
                                streamError = null
                                retryNonce++
                            }
                            .padding(horizontal = 20.dp, vertical = 10.dp)
                    )
                }
            }

            NetflixControlsOverlay(
                visible = controlsVisible,
                title = item.title,
                isSeries = isSeriesContent,
                season = selectedSeason,
                episode = selectedEpisode,
                hasPrevEpisode = hasPrevEpisode,
                hasNextEpisode = hasNextEpisode,
                isPlaying = isPlaying,
                isFullscreen = isFullscreen,
                positionMs = positionMs,
                bufferedMs = bufferedMs,
                durationMs = durationMs,
                playbackSpeed = playbackSpeed,
                qualityLabel = selectedStream?.qualityLabel.orEmpty(),
                hasActiveSubtitle = selectedSubtitle != null,
                onBack = { if (isFullscreen) setImmersive(false) else onBack() },
                onPlayPause = ::activePlayPause,
                onSeekBack10 = { activeSeekTo((positionMs - 10_000L).coerceAtLeast(0L)) },
                onSeekForward10 = {
                    activeSeekTo((positionMs + 10_000L).coerceAtMost(durationMs.coerceAtLeast(positionMs + 10_000L)))
                },
                onSeekTo = ::activeSeekTo,
                onPrevEpisode = { stepEpisode(-1) },
                onNextEpisode = { stepEpisode(1) },
                onOpenEpisodes = { showEpisodesDialog = true },
                onOpenSpeed = { showSpeedDialog = true },
                onOpenAudioAndSubtitles = { showAudioSubDialog = true },
                onOpenQuality = { showQualityDialog = true },
                onEnterPip = onEnterPip,
                onToggleFullscreen = { setImmersive(!isFullscreen) },
                onScrubStateChange = { isScrubbing = it }
            )
        }

        if (!isFullscreen) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = 48.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                item(key = "metadata") {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = item.title,
                            color = FlixoraMainText,
                            fontFamily = RobotoSlabFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 22.sp
                        )

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FlixoraGoldenRating(rating = item.rating)
                            MetaChip(item.typeLabel, gold = true)
                            if (isSeriesContent) {
                                MetaChip("S$selectedSeason : E$selectedEpisode", gold = true)
                            }
                            if (item.year.isNotBlank()) MetaChip(item.year)
                            if (item.durationMin > 0) MetaChip("${item.durationMin}m")
                            if (item.country.isNotBlank()) MetaChip(item.country.substringBefore(','))
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            ActionPill(
                                label = if (isSaved) "Saved" else "Save",
                                icon = if (isSaved) Icons.Filled.Bookmark else Icons.Filled.BookmarkBorder,
                                highlighted = isSaved,
                                onClick = { onToggleSave(item) },
                                modifier = Modifier.weight(1f).testTag("player_save_button")
                            )
                            ActionPill(
                                label = "Download",
                                icon = Icons.Filled.Download,
                                highlighted = false,
                                onClick = {
                                    val stream = selectedStream ?: streams.firstOrNull()
                                    if (stream != null) {
                                        FlixoraDownloadManager.startDownload(
                                            context = context,
                                            item = item,
                                            stream = stream,
                                            season = if (isSeriesContent) selectedSeason else 0,
                                            episode = if (isSeriesContent) selectedEpisode else 0
                                        )
                                        downloadNotice = "Download started (${stream.qualityLabel})"
                                    } else {
                                        downloadNotice = "Wait for stream to load before downloading."
                                    }
                                },
                                modifier = Modifier.weight(1f).testTag("player_download_button")
                            )
                            ActionPill(
                                label = selectedStream?.qualityLabel ?: "Quality",
                                icon = Icons.Filled.Tune,
                                highlighted = false,
                                onClick = { showQualityDialog = true },
                                modifier = Modifier.weight(1f).testTag("player_quality_button")
                            )
                        }

                        downloadNotice?.let {
                            Text(it, color = FlixoraSuccess, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                        }

                        if (item.genre.isNotBlank() || item.language.isNotBlank()) {
                            Text(
                                text = listOfNotNull(
                                    item.genre.takeIf { it.isNotBlank() },
                                    item.language.takeIf { it.isNotBlank() }?.let { "Audio: $it" }
                                ).joinToString(" • "),
                                color = FlixoraGoldCream,
                                fontSize = 12.sp
                            )
                        }

                        if (item.description.isNotBlank()) {
                            Text(
                                text = item.description,
                                color = FlixoraMutedText,
                                fontSize = 13.sp,
                                lineHeight = 19.sp
                            )
                        }
                    }
                }

                // Seasons & Episodes section for Web Series, Drama, Anime, TV Shows
                if (isSeriesContent && seasons.isNotEmpty()) {
                    item(key = "episodes") {
                        val activeSeason = seasons.firstOrNull { it.se == selectedSeason } ?: seasons.first()
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "Episodes",
                                    color = FlixoraMainText,
                                    fontFamily = RobotoSlabFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 17.sp
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    EpisodeStepChip(
                                        label = "Prev",
                                        icon = Icons.Filled.SkipPrevious,
                                        enabled = hasPrevEpisode,
                                        onClick = { stepEpisode(-1) }
                                    )
                                    EpisodeStepChip(
                                        label = "Next",
                                        icon = Icons.Filled.SkipNext,
                                        enabled = hasNextEpisode,
                                        onClick = { stepEpisode(1) },
                                        highlighted = hasNextEpisode
                                    )
                                }
                            }

                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(seasons, key = { it.se }) { s ->
                                    val selected = s.se == selectedSeason
                                    Box(
                                        modifier = Modifier
                                            .height(48.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(if (selected) FlixoraGold else FlixoraPanel)
                                            .border(
                                                BorderStroke(0.7.dp, if (selected) FlixoraGoldBright else Color.White.copy(alpha = 0.12f)),
                                                RoundedCornerShape(10.dp)
                                            )
                                            .clickable {
                                                switchEpisode(s.se, s.episodes.firstOrNull() ?: 1)
                                            }
                                            .padding(horizontal = 16.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = "Season ${s.se}",
                                            color = if (selected) FlixoraBackground else FlixoraMainText,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }

                            // Netflix-style episode rows
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                activeSeason.episodes.forEach { ep ->
                                    val isCurrent = activeSeason.se == selectedSeason && ep == selectedEpisode
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(if (isCurrent) FlixoraGold.copy(alpha = 0.14f) else FlixoraPanel)
                                            .border(
                                                BorderStroke(0.7.dp, if (isCurrent) FlixoraGold.copy(alpha = 0.65f) else Color.White.copy(alpha = 0.08f)),
                                                RoundedCornerShape(12.dp)
                                            )
                                            .clickable { switchEpisode(activeSeason.se, ep) }
                                            .padding(horizontal = 12.dp, vertical = 12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(44.dp)
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(if (isCurrent) FlixoraGold else FlixoraPanelElevated),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            if (isCurrent) {
                                                Icon(
                                                    imageVector = Icons.Filled.PlayArrow,
                                                    contentDescription = "Playing",
                                                    tint = FlixoraBackground,
                                                    modifier = Modifier.size(22.dp)
                                                )
                                            } else {
                                                Text(
                                                    text = "$ep",
                                                    color = FlixoraMainText,
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 14.sp
                                                )
                                            }
                                        }
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "Episode $ep",
                                                color = if (isCurrent) FlixoraGoldBright else FlixoraMainText,
                                                fontWeight = FontWeight.SemiBold,
                                                fontSize = 14.sp
                                            )
                                            Text(
                                                text = "Season ${activeSeason.se} • E$ep",
                                                color = FlixoraMutedText,
                                                fontSize = 11.sp
                                            )
                                        }
                                        if (isCurrent) {
                                            Text(
                                                text = "PLAYING",
                                                color = FlixoraGoldBright,
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Bold,
                                                letterSpacing = 0.5.sp
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                if (cast.isNotEmpty()) {
                    item(key = "cast") {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = "Cast",
                                color = FlixoraMainText,
                                fontFamily = RobotoSlabFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 16.sp,
                                modifier = Modifier.padding(horizontal = 16.dp)
                            )
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = 16.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                items(cast, key = { "${it.name}_${it.role}" }) { member ->
                                    Column(
                                        modifier = Modifier.width(68.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        AsyncImage(
                                            model = member.avatar,
                                            contentDescription = member.name,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier
                                                .size(56.dp)
                                                .clip(CircleShape)
                                                .background(FlixoraPanel)
                                        )
                                        Spacer(Modifier.height(4.dp))
                                        Text(
                                            text = member.name,
                                            color = FlixoraMainText,
                                            fontSize = 10.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            textAlign = TextAlign.Center
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                if (recommended.isNotEmpty()) {
                    item(key = "recommended") {
                        FlixoraContentRow(
                            title = "Recommended",
                            items = recommended,
                            onItemClick = onItemClick
                        )
                    }
                }
            }
        }
    }

    if (showQualityDialog) {
        AlertDialog(
            onDismissRequest = { showQualityDialog = false },
            containerColor = FlixoraPanelElevated,
            title = { Text("Quality & Audio Source", color = FlixoraMainText) },
            text = {
                if (streams.isEmpty()) {
                    Text("No alternate streams loaded yet.", color = FlixoraMutedText)
                } else {
                    LazyColumn(
                        modifier = Modifier.height(260.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        items(streams, key = { it.url }) { stream ->
                            val selected = stream.url == selectedStream?.url
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (selected) FlixoraGold.copy(alpha = 0.22f) else FlixoraPanel)
                                    .clickable {
                                        pendingSeekMs = positionMs
                                        headerProfileIndex = 0
                                        useWebViewFallback = false
                                        streamError = null
                                        selectedStream = stream
                                        showQualityDialog = false
                                    }
                                    .padding(horizontal = 12.dp, vertical = 12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = stream.label,
                                    color = if (selected) FlixoraGoldBright else FlixoraMainText,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                                    fontSize = 13.sp
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showQualityDialog = false }) {
                    Text("Close", color = FlixoraGoldBright)
                }
            }
        )
    }

    if (showAudioSubDialog) {
        AlertDialog(
            onDismissRequest = { showAudioSubDialog = false },
            containerColor = FlixoraPanelElevated,
            title = { Text("Audio & Subtitles", color = FlixoraMainText) },
            text = {
                LazyColumn(
                    modifier = Modifier.height(320.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    item {
                        Text("Audio / Quality", color = FlixoraGoldCream, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                    items(streams, key = { "a_${it.url}" }) { stream ->
                        val selected = stream.url == selectedStream?.url
                        Text(
                            text = stream.label,
                            color = if (selected) FlixoraGoldBright else FlixoraMainText,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                            fontSize = 13.sp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (selected) FlixoraGold.copy(alpha = 0.22f) else FlixoraPanel)
                                .clickable {
                                    pendingSeekMs = positionMs
                                    headerProfileIndex = 0
                                    useWebViewFallback = false
                                    streamError = null
                                    selectedStream = stream
                                    showAudioSubDialog = false
                                }
                                .padding(12.dp)
                        )
                    }
                    item {
                        Spacer(Modifier.height(6.dp))
                        Text("Subtitles", color = FlixoraGoldCream, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                    item {
                        Text(
                            text = "Off",
                            color = if (selectedSubtitle == null) FlixoraGoldBright else FlixoraMainText,
                            fontWeight = if (selectedSubtitle == null) FontWeight.Bold else FontWeight.Normal,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (selectedSubtitle == null) FlixoraGold.copy(alpha = 0.22f) else FlixoraPanel)
                                .clickable {
                                    selectedSubtitle = null
                                    showAudioSubDialog = false
                                }
                                .padding(12.dp)
                        )
                    }
                    items(subtitles, key = { "s_${it.url}" }) { sub ->
                        val selected = sub.url == selectedSubtitle?.url
                        Text(
                            text = sub.label.ifBlank { sub.language },
                            color = if (selected) FlixoraGoldBright else FlixoraMainText,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (selected) FlixoraGold.copy(alpha = 0.22f) else FlixoraPanel)
                                .clickable {
                                    selectedSubtitle = sub
                                    showAudioSubDialog = false
                                }
                                .padding(12.dp)
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showAudioSubDialog = false }) {
                    Text("Close", color = FlixoraGoldBright)
                }
            }
        )
    }

    if (showSpeedDialog) {
        AlertDialog(
            onDismissRequest = { showSpeedDialog = false },
            containerColor = FlixoraPanelElevated,
            title = { Text("Playback Speed", color = FlixoraMainText) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(0.5f, 0.75f, 1f, 1.25f, 1.5f, 2f).forEach { speed ->
                        val selected = speed == playbackSpeed
                        Text(
                            text = "${speed}x",
                            color = if (selected) FlixoraGoldBright else FlixoraMainText,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (selected) FlixoraGold.copy(alpha = 0.22f) else FlixoraPanel)
                                .clickable {
                                    activeSetSpeed(speed)
                                    showSpeedDialog = false
                                }
                                .padding(12.dp)
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showSpeedDialog = false }) {
                    Text("Close", color = FlixoraGoldBright)
                }
            }
        )
    }

    if (showEpisodesDialog && isSeriesContent) {
        val dialogSeason = seasons.firstOrNull { it.se == selectedSeason } ?: seasons.firstOrNull()
        AlertDialog(
            onDismissRequest = { showEpisodesDialog = false },
            containerColor = FlixoraPanelElevated,
            title = {
                Text(
                    text = "Episodes • S$selectedSeason : E$selectedEpisode",
                    color = FlixoraMainText,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                if (seasons.isEmpty() || dialogSeason == null) {
                    Text("Loading seasons and episodes…", color = FlixoraMutedText)
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(seasons, key = { it.se }) { s ->
                                val selected = s.se == selectedSeason
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(if (selected) FlixoraGold else FlixoraPanel)
                                        .clickable {
                                            switchEpisode(s.se, s.episodes.firstOrNull() ?: 1)
                                        }
                                        .padding(horizontal = 12.dp, vertical = 8.dp)
                                ) {
                                    Text(
                                        text = "S${s.se}",
                                        color = if (selected) FlixoraBackground else FlixoraMainText,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.sp
                                    )
                                }
                            }
                        }
                        LazyColumn(
                            modifier = Modifier.height(240.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            items(dialogSeason.episodes, key = { it }) { ep ->
                                val selected = dialogSeason.se == selectedSeason && ep == selectedEpisode
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(if (selected) FlixoraGold.copy(alpha = 0.22f) else FlixoraPanel)
                                        .clickable {
                                            switchEpisode(dialogSeason.se, ep)
                                            showEpisodesDialog = false
                                        }
                                        .padding(horizontal = 12.dp, vertical = 12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Season ${dialogSeason.se} • Episode $ep",
                                        color = if (selected) FlixoraGoldBright else FlixoraMainText,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                                        fontSize = 13.sp
                                    )
                                    if (selected) {
                                        Text("Playing", color = FlixoraGoldBright, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showEpisodesDialog = false }) {
                    Text("Close", color = FlixoraGoldBright)
                }
            }
        )
    }
}

@Composable
private fun EpisodeStepChip(
    label: String,
    icon: ImageVector,
    enabled: Boolean,
    onClick: () -> Unit,
    highlighted: Boolean = false
) {
    Row(
        modifier = Modifier
            .height(48.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(
                when {
                    !enabled -> FlixoraPanel.copy(alpha = 0.5f)
                    highlighted -> FlixoraGold.copy(alpha = 0.22f)
                    else -> FlixoraPanel
                }
            )
            .border(
                BorderStroke(0.7.dp, if (enabled && highlighted) FlixoraGold else Color.White.copy(alpha = 0.1f)),
                RoundedCornerShape(10.dp)
            )
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = when {
                !enabled -> FlixoraMutedText.copy(alpha = 0.45f)
                highlighted -> FlixoraGoldBright
                else -> FlixoraMainText
            },
            modifier = Modifier.size(16.dp)
        )
        Text(
            text = label,
            color = when {
                !enabled -> FlixoraMutedText.copy(alpha = 0.45f)
                highlighted -> FlixoraGoldBright
                else -> FlixoraMainText
            },
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
private fun MetaChip(text: String, gold: Boolean = false) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(if (gold) FlixoraGold.copy(alpha = 0.18f) else FlixoraPanel)
            .border(BorderStroke(0.6.dp, if (gold) FlixoraGold.copy(alpha = 0.6f) else Color.White.copy(alpha = 0.1f)), RoundedCornerShape(8.dp))
            .padding(horizontal = 8.dp, vertical = 4.dp)
    ) {
        Text(
            text = text,
            color = if (gold) FlixoraGoldBright else FlixoraMainText,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
private fun ActionPill(
    label: String,
    icon: ImageVector,
    highlighted: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .height(48.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(if (highlighted) FlixoraGold.copy(alpha = 0.22f) else FlixoraPanel)
            .border(
                BorderStroke(0.8.dp, if (highlighted) FlixoraGold else Color.White.copy(alpha = 0.12f)),
                RoundedCornerShape(14.dp)
            )
            .clickable(onClick = onClick),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = if (highlighted) FlixoraGoldBright else FlixoraMainText,
            modifier = Modifier.size(18.dp)
        )
        Spacer(Modifier.width(6.dp))
        Text(
            text = label,
            color = if (highlighted) FlixoraGoldBright else FlixoraMainText,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1
        )
    }
}
