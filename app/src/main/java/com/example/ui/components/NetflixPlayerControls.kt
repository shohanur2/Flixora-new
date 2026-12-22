package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Forward10
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.FullscreenExit
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PictureInPictureAlt
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Replay10
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Subtitles
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.FlixoraGold
import com.example.ui.theme.FlixoraGoldBright
import com.example.ui.theme.FlixoraGoldCream
import kotlin.math.roundToInt

@Composable
fun NetflixControlsOverlay(
    visible: Boolean,
    title: String,
    isSeries: Boolean,
    season: Int,
    episode: Int,
    hasPrevEpisode: Boolean,
    hasNextEpisode: Boolean,
    isPlaying: Boolean,
    isFullscreen: Boolean,
    positionMs: Long,
    bufferedMs: Long,
    durationMs: Long,
    playbackSpeed: Float,
    qualityLabel: String,
    hasActiveSubtitle: Boolean,
    onBack: () -> Unit,
    onPlayPause: () -> Unit,
    onSeekBack10: () -> Unit,
    onSeekForward10: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onPrevEpisode: () -> Unit,
    onNextEpisode: () -> Unit,
    onOpenEpisodes: () -> Unit,
    onOpenSpeed: () -> Unit,
    onOpenAudioAndSubtitles: () -> Unit,
    onOpenQuality: () -> Unit,
    onEnterPip: () -> Unit,
    onToggleFullscreen: () -> Unit,
    onScrubStateChange: (Boolean) -> Unit = {}
) {
    var showRemainingTime by remember { mutableStateOf(true) }

    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(),
        exit = fadeOut(),
        modifier = Modifier.fillMaxSize()
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colorStops = arrayOf(
                            0.0f to Color(0xCC000000),
                            0.25f to Color(0x33000000),
                            0.5f to Color(0x44000000),
                            0.72f to Color(0x55000000),
                            1.0f to Color(0xE0000000)
                        )
                    )
                )
        ) {
            // Top bar: Back + Title + S#:E# badge + PiP + Quality badge
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.TopCenter)
                    .padding(horizontal = if (isFullscreen) 12.dp else 4.dp, vertical = if (isFullscreen) 8.dp else 2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("player_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = Color.White,
                        modifier = Modifier.size(24.dp)
                    )
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 6.dp)
                ) {
                    Text(
                        text = title,
                        color = Color.White,
                        fontSize = if (isFullscreen) 16.sp else 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (isSeries) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(FlixoraGold.copy(alpha = 0.24f))
                                    .padding(horizontal = 5.dp, vertical = 1.dp)
                            ) {
                                Text(
                                    text = "S$season : E$episode",
                                    color = FlixoraGoldBright,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.4.sp
                                )
                            }
                            Text(
                                text = "Season $season • Episode $episode",
                                color = Color.White.copy(alpha = 0.78f),
                                fontSize = 11.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                // Compact quality chip (tappable)
                if (qualityLabel.isNotBlank()) {
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(6.dp))
                            .background(Color.White.copy(alpha = 0.14f))
                            .clickable(onClick = onOpenQuality)
                            .padding(horizontal = 8.dp, vertical = 5.dp)
                            .testTag("player_top_quality_chip")
                    ) {
                        Text(
                            text = qualityLabel,
                            color = FlixoraGoldCream,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                IconButton(onClick = onEnterPip) {
                    Icon(
                        imageVector = Icons.Filled.PictureInPictureAlt,
                        contentDescription = "Picture in picture",
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            // Center controls — Netflix-proportioned minimal airy transport
            Row(
                modifier = Modifier.align(Alignment.Center),
                horizontalArrangement = Arrangement.spacedBy(if (isFullscreen) 32.dp else 18.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (isSeries) {
                    IconButton(
                        onClick = onPrevEpisode,
                        enabled = hasPrevEpisode,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("player_prev_episode_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.SkipPrevious,
                            contentDescription = "Previous episode",
                            tint = Color.White.copy(alpha = if (hasPrevEpisode) 0.92f else 0.30f),
                            modifier = Modifier.size(if (isFullscreen) 34.dp else 28.dp)
                        )
                    }
                }

                IconButton(
                    onClick = onSeekBack10,
                    modifier = Modifier.size(if (isFullscreen) 56.dp else 48.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Replay10,
                        contentDescription = "Rewind 10 seconds",
                        tint = Color.White,
                        modifier = Modifier.size(if (isFullscreen) 40.dp else 32.dp)
                    )
                }

                Box(
                    modifier = Modifier
                        .size(if (isFullscreen) 72.dp else 56.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.28f))
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = onPlayPause
                        )
                        .semantics { contentDescription = if (isPlaying) "Pause" else "Play" }
                        .testTag("player_play_pause_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                        contentDescription = if (isPlaying) "Pause" else "Play",
                        tint = Color.White,
                        modifier = Modifier.size(if (isFullscreen) 54.dp else 42.dp)
                    )
                }

                IconButton(
                    onClick = onSeekForward10,
                    modifier = Modifier.size(if (isFullscreen) 56.dp else 48.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Forward10,
                        contentDescription = "Forward 10 seconds",
                        tint = Color.White,
                        modifier = Modifier.size(if (isFullscreen) 40.dp else 32.dp)
                    )
                }

                if (isSeries) {
                    IconButton(
                        onClick = onNextEpisode,
                        enabled = hasNextEpisode,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("player_next_episode_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.SkipNext,
                            contentDescription = "Next episode",
                            tint = Color.White.copy(alpha = if (hasNextEpisode) 0.92f else 0.30f),
                            modifier = Modifier.size(if (isFullscreen) 34.dp else 28.dp)
                        )
                    }
                }
            }

            // Bottom seek bar + Netflix-style action bar
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.BottomCenter)
                    .padding(horizontal = if (isFullscreen) 20.dp else 10.dp, vertical = if (isFullscreen) 8.dp else 2.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    NetflixSeekBar(
                        positionMs = positionMs,
                        bufferedMs = bufferedMs,
                        durationMs = durationMs,
                        onSeekTo = onSeekTo,
                        onScrubStateChange = onScrubStateChange,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("player_seek_bar")
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = if (showRemainingTime && durationMs > 0L) {
                            formatRemainingTime(positionMs, durationMs)
                        } else {
                            "${formatPlayerTime(positionMs)} / ${formatPlayerTime(durationMs)}"
                        },
                        color = Color.White.copy(alpha = 0.92f),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        style = TextStyle(fontFeatureSettings = "tnum"),
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .clickable { showRemainingTime = !showRemainingTime }
                            .padding(horizontal = 4.dp, vertical = 4.dp)
                    )
                }

                // Bottom action strip (Netflix-style)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = if (isFullscreen) 4.dp else 2.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (isSeries) {
                        NetflixBottomAction(
                            icon = Icons.Filled.VideoLibrary,
                            label = "Episodes",
                            onClick = onOpenEpisodes,
                            modifier = Modifier.testTag("player_episodes_button")
                        )
                        if (hasNextEpisode) {
                            NetflixBottomAction(
                                icon = Icons.Filled.SkipNext,
                                label = "Next Ep",
                                onClick = onNextEpisode,
                                tint = FlixoraGoldBright,
                                modifier = Modifier.testTag("player_bottom_next_ep_button")
                            )
                        }
                    }

                    NetflixBottomAction(
                        icon = Icons.Filled.Speed,
                        label = if (playbackSpeed == 1f) "Speed (1x)" else "${playbackSpeed}x",
                        onClick = onOpenSpeed
                    )

                    NetflixBottomAction(
                        icon = Icons.Filled.Subtitles,
                        label = "Audio & Sub",
                        tint = if (hasActiveSubtitle) FlixoraGoldBright else Color.White,
                        onClick = onOpenAudioAndSubtitles
                    )

                    NetflixBottomAction(
                        icon = if (isFullscreen) Icons.Filled.FullscreenExit else Icons.Filled.Fullscreen,
                        label = if (isFullscreen) "Exit" else "Full",
                        onClick = onToggleFullscreen,
                        modifier = Modifier.testTag("player_fullscreen_button")
                    )
                }
            }
        }
    }
}

@Composable
private fun NetflixBottomAction(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tint: Color = Color.White
) {
    Row(
        modifier = modifier
            .height(48.dp)
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = tint,
            modifier = Modifier.size(18.dp)
        )
        Text(
            text = label,
            color = tint.copy(alpha = 0.94f),
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1
        )
    }
}

@Composable
fun NetflixSeekBar(
    positionMs: Long,
    bufferedMs: Long,
    durationMs: Long,
    onSeekTo: (Long) -> Unit,
    onScrubStateChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    var isDragging by remember { mutableStateOf(false) }
    var dragFraction by remember { mutableFloatStateOf(0f) }

    val safeDuration = durationMs.coerceAtLeast(1L)
    val playedFraction = if (isDragging) {
        dragFraction
    } else if (durationMs > 0L) {
        (positionMs.toFloat() / safeDuration).coerceIn(0f, 1f)
    } else {
        0f
    }
    val bufferedFraction = if (durationMs > 0L) {
        (bufferedMs.toFloat() / safeDuration).coerceIn(playedFraction, 1f)
    } else {
        0f
    }

    val trackHeight by animateDpAsState(targetValue = if (isDragging) 5.dp else 3.dp, label = "trackHeight")
    val thumbSize by animateDpAsState(targetValue = if (isDragging) 16.dp else 12.dp, label = "thumbSize")

    BoxWithConstraints(
        modifier = modifier.height(48.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        val trackWidthPx = constraints.maxWidth.toFloat().coerceAtLeast(1f)

        // Visual Netflix-style track (unplayed + buffered + played + circular thumb)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(trackHeight)
                .clip(RoundedCornerShape(50))
                .background(Color.White.copy(alpha = 0.28f))
        ) {
            if (bufferedFraction > 0f) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(bufferedFraction)
                        .height(trackHeight)
                        .background(Color.White.copy(alpha = 0.48f))
                )
            }
            if (playedFraction > 0f) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(playedFraction)
                        .height(trackHeight)
                        .background(
                            Brush.horizontalGradient(
                                listOf(FlixoraGold, FlixoraGoldBright)
                            )
                        )
                )
            }
        }

        // Thumb indicator
        Box(
            modifier = Modifier
                .offset {
                    val x = (playedFraction * trackWidthPx - thumbSize.toPx() / 2f)
                        .coerceIn(0f, (trackWidthPx - thumbSize.toPx()).coerceAtLeast(0f))
                    IntOffset(x.roundToInt(), 0)
                }
                .size(thumbSize)
                .shadow(4.dp, CircleShape)
                .clip(CircleShape)
                .background(FlixoraGoldBright)
        )

        // Floating time bubble while scrubbing
        if (isDragging && durationMs > 0L) {
            val previewMs = (dragFraction * durationMs).toLong()
            Box(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .offset {
                        val center = (dragFraction * trackWidthPx)
                        val x = (center - 28.dp.toPx()).coerceIn(0f, (trackWidthPx - 56.dp.toPx()).coerceAtLeast(0f))
                        IntOffset(x.roundToInt(), (-24).dp.roundToPx())
                    }
                    .clip(RoundedCornerShape(6.dp))
                    .background(Color(0xE6141414))
                    .padding(horizontal = 8.dp, vertical = 3.dp)
            ) {
                Text(
                    text = formatPlayerTime(previewMs),
                    color = Color.White,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    style = TextStyle(fontFeatureSettings = "tnum")
                )
            }
        }

        // Transparent Material Slider for accurate drag & accessibility semantics
        Slider(
            value = playedFraction,
            onValueChange = { frac ->
                if (!isDragging) {
                    isDragging = true
                    onScrubStateChange(true)
                }
                dragFraction = frac.coerceIn(0f, 1f)
            },
            onValueChangeFinished = {
                if (durationMs > 0L) {
                    onSeekTo((dragFraction * durationMs).toLong())
                }
                isDragging = false
                onScrubStateChange(false)
            },
            colors = SliderDefaults.colors(
                thumbColor = Color.Transparent,
                activeTrackColor = Color.Transparent,
                inactiveTrackColor = Color.Transparent,
                activeTickColor = Color.Transparent,
                inactiveTickColor = Color.Transparent
            ),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
        )
    }
}

fun formatPlayerTime(ms: Long): String {
    val totalSec = (ms / 1000L).coerceAtLeast(0L)
    val h = totalSec / 3600L
    val m = (totalSec % 3600L) / 60L
    val s = totalSec % 60L
    return if (h > 0) String.format("%d:%02d:%02d", h, m, s) else String.format("%02d:%02d", m, s)
}

fun formatRemainingTime(posMs: Long, durMs: Long): String {
    val rem = (durMs - posMs).coerceAtLeast(0L)
    return "-${formatPlayerTime(rem)}"
}
