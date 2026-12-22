package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Login
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Subtitles
import androidx.compose.material.icons.filled.VideoSettings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.FlixoraAuthRepository
import com.example.data.FlixoraAuthState
import com.example.data.FlixoraPlaybackSettings
import com.example.data.FlixoraRepository
import com.example.data.WatchHistoryRepository
import com.example.ui.components.FlixoraWordmark
import com.example.ui.theme.BlackOpsOneFamily
import com.example.ui.theme.FlixoraBackground
import com.example.ui.theme.FlixoraGold
import com.example.ui.theme.FlixoraGoldBright
import com.example.ui.theme.FlixoraGoldCream
import com.example.ui.theme.FlixoraMainText
import com.example.ui.theme.FlixoraMutedText
import com.example.ui.theme.FlixoraPanel
import com.example.ui.theme.FlixoraPanelElevated
import com.example.ui.theme.FlixoraSuccess
import com.example.ui.theme.RobotoSlabFamily
import kotlinx.coroutines.launch

@Composable
fun MeScreen(
    authState: FlixoraAuthState?,
    savedCount: Int,
    downloadsCount: Int,
    settings: FlixoraPlaybackSettings,
    onSettingsChange: (FlixoraPlaybackSettings) -> Unit,
    onOpenLibrary: () -> Unit,
    onOpenDownloads: () -> Unit,
    onOpenLogin: () -> Unit,
    onLogout: () -> Unit,
    onAuthUpdated: (FlixoraAuthState) -> Unit,
    onCacheCleared: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var showEditName by remember { mutableStateOf(false) }
    var draftName by remember { mutableStateOf(authState?.displayName.orEmpty()) }
    var statusMessage by remember { mutableStateOf<String?>(null) }

    val displayName = authState?.displayName ?: "Guest Viewer"
    val subtitle = if (authState?.isSignedIn == true) authState.email else "Browsing as Guest"

    LazyColumn(
        modifier = Modifier.fillMaxSize().background(FlixoraBackground),
        contentPadding = PaddingValues(bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item(key = "me_header") {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(226.dp)
            ) {
                Image(
                    painter = painterResource(R.drawable.me_header_background),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(Color(0x66080808), Color(0xBB080808), FlixoraBackground)
                            )
                        )
                )
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 18.dp, vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(62.dp)
                                .clip(CircleShape)
                                .background(
                                    Brush.linearGradient(listOf(FlixoraGoldCream, FlixoraGold))
                                )
                                .border(BorderStroke(2.dp, FlixoraBackground), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = displayName.take(1).uppercase(),
                                color = FlixoraBackground,
                                fontFamily = BlackOpsOneFamily,
                                fontSize = 26.sp
                            )
                        }
                        Spacer(Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = displayName,
                                    color = FlixoraMainText,
                                    fontFamily = RobotoSlabFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 20.sp
                                )
                                if (authState?.isSignedIn == true) {
                                    IconButton(onClick = {
                                        draftName = displayName
                                        showEditName = true
                                    }) {
                                        Icon(
                                            Icons.Filled.Edit,
                                            contentDescription = "Edit name",
                                            tint = FlixoraGoldCream,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                            Text(subtitle, color = FlixoraMutedText, fontSize = 12.sp)
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        StatTile(
                            label = "Library",
                            count = "$savedCount",
                            icon = Icons.Filled.Bookmark,
                            onClick = onOpenLibrary,
                            modifier = Modifier.weight(1f)
                        )
                        StatTile(
                            label = "Downloads",
                            count = "$downloadsCount",
                            icon = Icons.Filled.Download,
                            onClick = onOpenDownloads,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        statusMessage?.let { msg ->
            item {
                Text(
                    text = msg,
                    color = FlixoraSuccess,
                    fontSize = 12.sp,
                    modifier = Modifier.padding(horizontal = 18.dp)
                )
            }
        }

        item(key = "settings_playback") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(FlixoraPanel)
                    .border(BorderStroke(0.8.dp, Color.White.copy(alpha = 0.08f)), RoundedCornerShape(18.dp))
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.VideoSettings, contentDescription = null, tint = FlixoraGoldBright)
                    Spacer(Modifier.width(8.dp))
                    Text("Playback Preferences", color = FlixoraMainText, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Auto Quality (Default)", color = FlixoraMainText, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                        Text("Adapts smoothly to minimize buffering", color = FlixoraMutedText, fontSize = 11.sp)
                    }
                    Switch(
                        checked = settings.autoQuality,
                        onCheckedChange = { onSettingsChange(settings.copy(autoQuality = it)) },
                        colors = SwitchDefaults.colors(checkedTrackColor = FlixoraGold, checkedThumbColor = FlixoraBackground)
                    )
                }

                Column {
                    Text(
                        text = "Preferred Resolution: ${settings.preferredQuality}p",
                        color = FlixoraMainText,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(360, 480, 720, 1080).forEach { q ->
                            val selected = settings.preferredQuality == q
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(42.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (selected) FlixoraGold else FlixoraPanelElevated)
                                    .clickable {
                                        onSettingsChange(settings.copy(preferredQuality = q, autoQuality = false))
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "${q}p",
                                    color = if (selected) FlixoraBackground else FlixoraMainText,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(modifier = Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Shield, contentDescription = null, tint = FlixoraGold, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Column {
                            Text("Safe Content Filter", color = FlixoraMainText, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                            Text("Hides adult-rated titles", color = FlixoraMutedText, fontSize = 11.sp)
                        }
                    }
                    Switch(
                        checked = settings.blockAdult,
                        onCheckedChange = { onSettingsChange(settings.copy(blockAdult = it)) },
                        colors = SwitchDefaults.colors(checkedTrackColor = FlixoraGold, checkedThumbColor = FlixoraBackground)
                    )
                }

                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Subtitles, contentDescription = null, tint = FlixoraGold, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "Subtitle Size: ${settings.subtitleSizeSp.toInt()}sp",
                            color = FlixoraMainText,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                    Slider(
                        value = settings.subtitleSizeSp,
                        onValueChange = { onSettingsChange(settings.copy(subtitleSizeSp = it)) },
                        valueRange = 12f..24f,
                        colors = SliderDefaults.colors(
                            thumbColor = FlixoraGoldBright,
                            activeTrackColor = FlixoraGold
                        )
                    )
                }
            }
        }

        item(key = "settings_actions") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(FlixoraPanel)
                    .padding(vertical = 4.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            FlixoraRepository.clearHomeCache(context)
                            WatchHistoryRepository.clear(context)
                            onCacheCleared()
                            statusMessage = "Cache and watch history cleared."
                        }
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Filled.CleaningServices, contentDescription = null, tint = FlixoraGoldCream)
                    Spacer(Modifier.width(12.dp))
                    Text("Clear Catalog Cache & History", color = FlixoraMainText, fontSize = 14.sp)
                }

                if (authState?.isSignedIn == true) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(onClick = onLogout)
                            .padding(horizontal = 16.dp, vertical = 14.dp)
                            .testTag("me_logout_button"),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, tint = FlixoraGoldBright)
                        Spacer(Modifier.width(12.dp))
                        Text("Sign Out", color = FlixoraGoldBright, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                    }
                } else {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(onClick = onOpenLogin)
                            .padding(horizontal = 16.dp, vertical = 14.dp)
                            .testTag("me_signin_button"),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Filled.Login, contentDescription = null, tint = FlixoraGoldBright)
                        Spacer(Modifier.width(12.dp))
                        Text("Sign In or Create Account", color = FlixoraGoldBright, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }

        item(key = "me_footer") {
            Column(
                modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                FlixoraWordmark(fontSize = 18.sp)
                Spacer(Modifier.height(2.dp))
                Text("Flixora 2.0 • SparkBox Engine (Pure Kotlin)", color = FlixoraMutedText, fontSize = 11.sp)
            }
        }
    }

    if (showEditName) {
        AlertDialog(
            onDismissRequest = { showEditName = false },
            containerColor = FlixoraPanelElevated,
            title = { Text("Update Display Name", color = FlixoraMainText) },
            text = {
                OutlinedTextField(
                    value = draftName,
                    onValueChange = { draftName = it },
                    singleLine = true,
                    label = { Text("Name") }
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    scope.launch {
                        FlixoraAuthRepository.updateUsername(context, draftName)
                            .onSuccess { updated ->
                                authState?.let { onAuthUpdated(it.copy(username = updated)) }
                                statusMessage = "Display name updated."
                            }
                            .onFailure { statusMessage = it.message ?: "Update failed" }
                        showEditName = false
                    }
                }) {
                    Text("Save", color = FlixoraGoldBright)
                }
            },
            dismissButton = {
                TextButton(onClick = { showEditName = false }) {
                    Text("Cancel", color = FlixoraMutedText)
                }
            }
        )
    }
}

@Composable
private fun StatTile(
    label: String,
    count: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .height(50.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(Color(0xB3191919))
            .border(BorderStroke(0.8.dp, FlixoraGold.copy(alpha = 0.25f)), RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(icon, contentDescription = null, tint = FlixoraGoldBright, modifier = Modifier.size(18.dp))
        Text(label, color = FlixoraMainText, fontSize = 12.sp, fontWeight = FontWeight.Medium)
        Spacer(Modifier.weight(1f))
        Text(count, color = FlixoraGoldCream, fontSize = 14.sp, fontWeight = FontWeight.Bold)
    }
}
