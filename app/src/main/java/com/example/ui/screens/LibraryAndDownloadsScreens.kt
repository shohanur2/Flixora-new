package com.example.ui.screens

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
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DownloadDone
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.data.DownloadStatus
import com.example.data.FlixoraDownloadEntry
import com.example.data.FlixoraMediaItem
import com.example.data.WatchHistoryEntry
import com.example.data.formatFileSize
import com.example.ui.components.FlixoraPosterCard
import com.example.ui.components.FlixoraSectionHeading
import com.example.ui.theme.FlixoraBackground
import com.example.ui.theme.FlixoraError
import com.example.ui.theme.FlixoraGold
import com.example.ui.theme.FlixoraGoldBright
import com.example.ui.theme.FlixoraMainText
import com.example.ui.theme.FlixoraMutedText
import com.example.ui.theme.FlixoraPanel
import com.example.ui.theme.FlixoraSuccess
import com.example.ui.theme.RobotoSlabFamily

@Composable
fun SavedLibraryScreen(
    savedItems: List<FlixoraMediaItem>,
    history: List<WatchHistoryEntry>,
    onItemClick: (FlixoraMediaItem) -> Unit,
    onResumeHistory: (WatchHistoryEntry) -> Unit,
    onRemoveSaved: (String) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(FlixoraBackground)
            .statusBarsPadding()
    ) {
        Text(
            text = "Library",
            color = FlixoraMainText,
            fontFamily = RobotoSlabFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 24.sp,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
        )

        if (savedItems.isEmpty() && history.isEmpty()) {
            Box(
                modifier = Modifier.fillMaxSize().padding(32.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Filled.BookmarkBorder,
                        contentDescription = null,
                        tint = FlixoraGold.copy(alpha = 0.6f),
                        modifier = Modifier.size(56.dp)
                    )
                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = "Your Library is Empty",
                        color = FlixoraMainText,
                        fontWeight = FontWeight.Bold,
                        fontSize = 17.sp
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "Save movies, anime, and series to watch anytime.",
                        color = FlixoraMutedText,
                        fontSize = 13.sp
                    )
                }
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(bottom = 112.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                if (history.isNotEmpty()) {
                    item(key = "history") {
                        Column {
                            FlixoraSectionHeading("Continue Watching")
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = 16.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                items(history, key = { it.item.id }) { entry ->
                                    Column(
                                        modifier = Modifier
                                            .width(154.dp)
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(FlixoraPanel)
                                            .clickable { onResumeHistory(entry) }
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(92.dp)
                                        ) {
                                            AsyncImage(
                                                model = entry.item.backdrop.ifBlank { entry.item.cover },
                                                contentDescription = entry.item.title,
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier.fillMaxSize()
                                            )
                                            Box(
                                                modifier = Modifier
                                                    .align(Alignment.Center)
                                                    .size(36.dp)
                                                    .clip(RoundedCornerShape(18.dp))
                                                    .background(Color(0xB3080808)),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(Icons.Filled.PlayArrow, contentDescription = "Resume", tint = FlixoraGoldBright)
                                            }
                                            if (entry.durationMs > 0L) {
                                                LinearProgressIndicator(
                                                    progress = { (entry.positionMs.toFloat() / entry.durationMs).coerceIn(0f, 1f) },
                                                    color = FlixoraGoldBright,
                                                    trackColor = Color.White.copy(alpha = 0.25f),
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .height(3.dp)
                                                        .align(Alignment.BottomCenter)
                                                )
                                            }
                                        }
                                        Column(modifier = Modifier.padding(8.dp)) {
                                            Text(
                                                text = entry.item.title,
                                                color = FlixoraMainText,
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            if (entry.item.isSeries) {
                                                Text(
                                                    text = "S${entry.season} • E${entry.episode}",
                                                    color = FlixoraMutedText,
                                                    fontSize = 10.sp
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                if (savedItems.isNotEmpty()) {
                    item(key = "saved_heading") {
                        FlixoraSectionHeading("Saved (${savedItems.size})")
                    }
                    item(key = "saved_grid") {
                        val rows = savedItems.chunked(3)
                        Column(
                            modifier = Modifier.padding(horizontal = 16.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            rows.forEach { rowItems ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    rowItems.forEach { item ->
                                        Box(modifier = Modifier.weight(1f)) {
                                            FlixoraPosterCard(
                                                item = item,
                                                onClick = { onItemClick(item) },
                                                cardWidth = 140.dp,
                                                modifier = Modifier.fillMaxWidth()
                                            )
                                            Box(
                                                modifier = Modifier
                                                    .align(Alignment.TopEnd)
                                                    .padding(4.dp)
                                                    .size(40.dp)
                                                    .clip(RoundedCornerShape(20.dp))
                                                    .background(Color(0xB3080808))
                                                    .clickable { onRemoveSaved(item.id) },
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Filled.Close,
                                                    contentDescription = "Unsave",
                                                    tint = FlixoraMainText,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                        }
                                    }
                                    repeat(3 - rowItems.size) {
                                        Spacer(Modifier.weight(1f))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun FlixoraDownloadsScreen(
    downloads: List<FlixoraDownloadEntry>,
    onPlayOffline: (FlixoraDownloadEntry) -> Unit,
    onCancel: (String) -> Unit,
    onDelete: (String) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(FlixoraBackground)
            .statusBarsPadding()
    ) {
        Text(
            text = "Downloads",
            color = FlixoraMainText,
            fontFamily = RobotoSlabFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 24.sp,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
        )

        if (downloads.isEmpty()) {
            Box(
                modifier = Modifier.fillMaxSize().padding(32.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Filled.DownloadDone,
                        contentDescription = null,
                        tint = FlixoraGold.copy(alpha = 0.6f),
                        modifier = Modifier.size(56.dp)
                    )
                    Spacer(Modifier.height(12.dp))
                    Text("No Downloads Yet", color = FlixoraMainText, fontWeight = FontWeight.Bold, fontSize = 17.sp)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "Tap Download on any movie or episode to watch offline.",
                        color = FlixoraMutedText,
                        fontSize = 13.sp
                    )
                }
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 112.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(downloads, key = { it.id }) { entry ->
                    DownloadCard(
                        entry = entry,
                        onPlay = { onPlayOffline(entry) },
                        onCancel = { onCancel(entry.id) },
                        onDelete = { onDelete(entry.id) }
                    )
                }
            }
        }
    }
}

@Composable
private fun DownloadCard(
    entry: FlixoraDownloadEntry,
    onPlay: () -> Unit,
    onCancel: () -> Unit,
    onDelete: () -> Unit
) {
    val completed = entry.status == DownloadStatus.COMPLETED
    val downloading = entry.status == DownloadStatus.DOWNLOADING
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(FlixoraPanel)
            .border(
                BorderStroke(0.8.dp, if (completed) FlixoraGold.copy(alpha = 0.35f) else Color.White.copy(alpha = 0.08f)),
                RoundedCornerShape(16.dp)
            )
            .clickable(enabled = completed, onClick = onPlay)
            .padding(10.dp)
            .testTag("download_card_${entry.id}"),
        verticalAlignment = Alignment.CenterVertically
    ) {
        AsyncImage(
            model = entry.media.cover.ifBlank { entry.media.backdrop },
            contentDescription = entry.media.title,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .width(66.dp)
                .height(94.dp)
                .clip(RoundedCornerShape(10.dp))
        )
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = entry.media.title,
                color = FlixoraMainText,
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            val meta = buildList {
                if (entry.media.isSeries && entry.season > 0) add("S${entry.season}E${entry.episode}")
                add(entry.qualityLabel)
                add(entry.language)
            }.joinToString(" • ")
            Text(meta, color = FlixoraMutedText, fontSize = 11.sp)

            when (entry.status) {
                DownloadStatus.DOWNLOADING -> {
                    LinearProgressIndicator(
                        progress = { entry.progress },
                        color = FlixoraGoldBright,
                        trackColor = Color.White.copy(alpha = 0.16f),
                        modifier = Modifier.fillMaxWidth().height(5.dp).clip(RoundedCornerShape(4.dp))
                    )
                    Text(
                        text = "Downloading ${(entry.progress * 100).toInt()}% • ${formatFileSize(entry.downloadedBytes)}",
                        color = FlixoraGoldBright,
                        fontSize = 11.sp
                    )
                }
                DownloadStatus.COMPLETED -> {
                    Text(
                        text = "Ready Offline • ${formatFileSize(entry.totalBytes)}",
                        color = FlixoraSuccess,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                DownloadStatus.FAILED -> {
                    Text(
                        text = entry.error.ifBlank { "Download failed" },
                        color = FlixoraError,
                        fontSize = 11.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                DownloadStatus.CANCELLED -> {
                    Text("Cancelled", color = FlixoraMutedText, fontSize = 11.sp)
                }
                DownloadStatus.QUEUED -> {
                    Text("Queued…", color = FlixoraMutedText, fontSize = 11.sp)
                }
            }
        }
        if (completed) {
            IconButton(onClick = onPlay) {
                Icon(Icons.Filled.PlayArrow, contentDescription = "Play offline", tint = FlixoraGoldBright)
            }
        }
        if (downloading) {
            IconButton(onClick = onCancel) {
                Icon(Icons.Filled.Close, contentDescription = "Cancel download", tint = FlixoraMutedText)
            }
        } else {
            IconButton(onClick = onDelete) {
                Icon(Icons.Filled.Delete, contentDescription = "Delete download", tint = FlixoraMutedText)
            }
        }
    }
}
