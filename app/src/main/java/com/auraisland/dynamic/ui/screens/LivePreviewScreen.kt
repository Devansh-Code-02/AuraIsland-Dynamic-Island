package com.auraisland.dynamic.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.auraisland.dynamic.data.IslandCommand
import com.auraisland.dynamic.engine.DynamicThemeEngine
import com.auraisland.dynamic.engine.IslandGeometryEngine
import com.auraisland.dynamic.model.GestureAction
import com.auraisland.dynamic.model.IslandActivity
import com.auraisland.dynamic.model.IslandExpansionState
import com.auraisland.dynamic.model.IslandSettings
import com.auraisland.dynamic.model.SupportedApps
import com.auraisland.dynamic.ui.components.GlassCard
import com.auraisland.dynamic.ui.components.SectionHeader
import com.auraisland.dynamic.ui.island.DynamicIslandView

/**
 * Interactive Preview Sandbox — strictly for previewing how your current customization,
 * animations, and automatic app themes behave across scenarios. Real overlay events come
 * exclusively from NotificationListenerService, MediaSessionManager, and SystemMonitor.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LivePreviewScreen(settings: IslandSettings) {
    val geometry = remember { IslandGeometryEngine() }
    val themeEngine = remember { DynamicThemeEngine() }

    val scenarios = remember {
        listOf(
            "Spotify (Green)" to IslandActivity.Music(
                id = "sim_spotify",
                packageName = SupportedApps.SPOTIFY,
                appLabel = "Spotify",
                title = "Neon Skyline",
                artist = "The Midnight",
                album = "Sample Preview",
                isPlaying = true,
                positionMs = 88_000L,
                durationMs = 240_000L,
                palette = themeEngine.paletteFromSeed(0xFF1DB954L)
            ),
            "Spotify (Violet Art)" to IslandActivity.Music(
                id = "sim_spotify_violet",
                packageName = SupportedApps.SPOTIFY,
                appLabel = "Spotify",
                title = "Starlight Drift",
                artist = "Nova Pulse",
                album = "Album Art Palette",
                isPlaying = true,
                positionMs = 122_000L,
                durationMs = 204_000L,
                palette = themeEngine.paletteFromSeed(0xFF9B6BFFL)
            ),
            "YouTube Music" to IslandActivity.Music(
                id = "sim_ytm",
                packageName = SupportedApps.YOUTUBE_MUSIC,
                appLabel = "YouTube Music",
                title = "Solaris",
                artist = "Studio Session",
                isPlaying = true,
                positionMs = 42_000L,
                durationMs = 195_000L
            ),
            "Incoming Call" to IslandActivity.Call(
                id = "sim_call_in",
                packageName = SupportedApps.GOOGLE_DIALER,
                appLabel = "Phone",
                callerName = "Aarav Mehta",
                subtitle = "Mobile · Incoming call",
                state = IslandActivity.CallState.INCOMING,
                canAnswer = true,
                canDecline = true
            ),
            "Google Maps" to IslandActivity.Navigation(
                id = "sim_maps",
                packageName = SupportedApps.GOOGLE_MAPS,
                appLabel = "Google Maps",
                nextTurn = "Turn right onto Indiranagar 100ft Rd",
                distance = "350 m",
                eta = "11 min · 9:42 PM",
                direction = IslandActivity.TurnDirection.RIGHT
            ),
            "Clock Timer" to IslandActivity.Timer(
                id = "sim_timer",
                packageName = SupportedApps.GOOGLE_CLOCK,
                appLabel = "Google Clock",
                label = "Focus Timer",
                kind = IslandActivity.ClockKind.TIMER,
                displayTime = "14:52"
            ),
            "Charging" to IslandActivity.Battery(
                percent = 84,
                state = IslandActivity.BatteryAlertState.CHARGING,
                chargingSource = IslandActivity.ChargingSource.AC,
                statusLabel = "Charging (AC)"
            ),
            "WhatsApp" to IslandActivity.Notification(
                id = "sim_wa",
                packageName = SupportedApps.WHATSAPP,
                appLabel = "WhatsApp",
                title = "Priya Sharma",
                text = "Preview message inside your Dynamic Island",
                isCommunication = true,
                isSensitive = true,
                canReply = true
            ),
            "Instagram" to IslandActivity.Notification(
                id = "sim_ig",
                packageName = SupportedApps.INSTAGRAM,
                appLabel = "Instagram",
                title = "design.daily",
                text = "Shared a new reel with you",
                isCommunication = true,
                isSensitive = true
            ),
            "Bluetooth" to IslandActivity.DeviceStatus(
                id = "sim_bt",
                kind = IslandActivity.DeviceKind.BLUETOOTH,
                title = "Wireless Earbuds",
                subtitle = "Connected",
                isConnected = true
            ),
            "Download" to IslandActivity.Download(
                id = "sim_dl",
                packageName = "com.android.chrome",
                appLabel = "Downloads",
                title = "update-package.zip",
                subtitle = "64% · 128 MB / 200 MB",
                progress = 64,
                maxProgress = 100,
                indeterminate = false
            )
        )
    }

    var selectedIdx by remember { mutableIntStateOf(0) }
    var expansion by remember { mutableStateOf(IslandExpansionState.EXPANDED) }
    var isPlayingOverride by remember { mutableStateOf(true) }

    val baseActivity = scenarios[selectedIdx].second
    val active = if (baseActivity is IslandActivity.Music) {
        baseActivity.copy(isPlaying = isPlayingOverride)
    } else {
        baseActivity
    }
    val palette = themeEngine.resolvePalette(active, settings)
    val bounds = geometry.computeBounds(
        settings = settings,
        expansionState = expansion,
        screenWidthDp = 380f,
        screenHeightDp = 820f,
        isLandscape = false,
        cutoutTopDp = 0f,
        cutoutCenterOffsetXDp = 0f,
        statusBarHeightDp = 24f
    )

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text(
                text = "Preview Sandbox",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground
            )
            Text(
                text = "Sample states strictly for testing themes and animations before going live.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(250.dp)
                    .clip(RoundedCornerShape(28.dp))
                    .background(
                        Brush.verticalGradient(
                            listOf(Color(0xFF0A0D18), Color(palette.accentArgb).copy(alpha = 0.2f), Color(0xFF0B0E18))
                        )
                    )
                    .border(0.8.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(28.dp)),
                contentAlignment = Alignment.TopCenter
            ) {
                Column(
                    modifier = Modifier.padding(top = 20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    DynamicIslandView(
                        activity = active,
                        allActivities = scenarios.take(4).map { it.second },
                        palette = palette,
                        settings = settings,
                        expansionState = expansion,
                        bounds = bounds,
                        onGestureAction = { action ->
                            when (action) {
                                GestureAction.EXPAND_TOGGLE -> expansion = if (expansion == IslandExpansionState.COMPACT) IslandExpansionState.EXPANDED else IslandExpansionState.COMPACT
                                GestureAction.OPEN_FULL -> expansion = IslandExpansionState.FULL
                                GestureAction.COLLAPSE -> expansion = IslandExpansionState.COMPACT
                                GestureAction.NEXT_ACTIVITY -> selectedIdx = (selectedIdx + 1) % scenarios.size
                                GestureAction.PREV_ACTIVITY -> selectedIdx = (selectedIdx - 1 + scenarios.size) % scenarios.size
                                else -> Unit
                            }
                        },
                        onCommand = { cmd ->
                            when (cmd) {
                                IslandCommand.MediaPlayPause -> isPlayingOverride = !isPlayingOverride
                                IslandCommand.MediaNext -> selectedIdx = (selectedIdx + 1) % scenarios.size
                                IslandCommand.MediaPrevious -> selectedIdx = (selectedIdx - 1 + scenarios.size) % scenarios.size
                                else -> Unit
                            }
                        }
                    )
                    Spacer(Modifier.height(14.dp))
                    Text(
                        text = "Tap, double-tap, or swipe left/right on the pill",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.55f)
                    )
                }
            }
        }

        item {
            GlassCard {
                SectionHeader(title = "Expansion State")
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(
                        IslandExpansionState.COMPACT to "Compact",
                        IslandExpansionState.EXPANDED to "Expanded",
                        IslandExpansionState.FULL to "Full View"
                    ).forEach { (state, label) ->
                        FilterChip(
                            selected = expansion == state,
                            onClick = { expansion = state },
                            label = { Text(label) }
                        )
                    }
                }
            }
        }

        item {
            GlassCard {
                SectionHeader(title = "Test App Theme & Activity")
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    scenarios.forEachIndexed { idx, (label, _) ->
                        FilterChip(
                            selected = selectedIdx == idx,
                            onClick = { selectedIdx = idx },
                            label = { Text(label) }
                        )
                    }
                }
            }
        }
    }
}
