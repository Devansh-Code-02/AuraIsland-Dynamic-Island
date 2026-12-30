package com.auraisland.dynamic.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Gesture
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.OpenWith
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.auraisland.dynamic.data.IslandEventBus
import com.auraisland.dynamic.data.SettingsRepository
import com.auraisland.dynamic.engine.IslandGeometryEngine
import com.auraisland.dynamic.model.IslandExpansionState
import com.auraisland.dynamic.model.IslandSettings
import com.auraisland.dynamic.model.IslandStylePreset
import com.auraisland.dynamic.ui.components.GlassCard
import com.auraisland.dynamic.ui.components.NavActionRow
import com.auraisland.dynamic.ui.components.SectionHeader
import com.auraisland.dynamic.ui.components.StatusPill
import com.auraisland.dynamic.ui.island.DynamicIslandView
import com.auraisland.dynamic.util.PermissionHelper
import kotlinx.coroutines.launch

@Composable
fun HomeDashboardScreen(
    settings: IslandSettings,
    settingsRepository: SettingsRepository,
    onToggleOverlay: (Boolean) -> Unit,
    onOpenPermissions: () -> Unit,
    onOpenPreview: () -> Unit,
    onOpenStudio: () -> Unit,
    onOpenApps: () -> Unit,
    onOpenGestures: () -> Unit,
    onOpenPrivacy: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val lifecycleOwner = LocalLifecycleOwner.current
    var permissions by remember { mutableStateOf(PermissionHelper.snapshot(context)) }
    val overlayRunning by IslandEventBus.overlayRunning.collectAsState()
    val listenerConnected by IslandEventBus.listenerConnected.collectAsState()
    val activeActivity by IslandEventBus.activeActivity.collectAsState()
    val allActivities by IslandEventBus.allActivities.collectAsState()
    val palette by IslandEventBus.activePalette.collectAsState()
    var previewState by remember { mutableStateOf(IslandExpansionState.COMPACT) }
    val geometry = remember { IslandGeometryEngine() }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                permissions = PermissionHelper.snapshot(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "AuraIsland",
                        style = MaterialTheme.typography.headlineLarge,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "Intelligent Dynamic Island for Android",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                StatusPill(
                    label = if (overlayRunning) "ACTIVE" else "STANDBY",
                    active = overlayRunning
                )
            }
        }

        // Live island showcase banner
        item {
            val bounds = geometry.computeBounds(
                settings = settings,
                expansionState = previewState,
                screenWidthDp = 360f,
                screenHeightDp = 780f,
                isLandscape = false,
                cutoutTopDp = 0f,
                cutoutCenterOffsetXDp = 0f,
                statusBarHeightDp = 24f
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(26.dp))
                    .background(
                        Brush.linearGradient(
                            listOf(
                                Color(0xFF0E1324),
                                Color(0xFF15192E),
                                Color(palette.accentArgb).copy(alpha = 0.2f)
                            )
                        )
                    )
                    .border(0.8.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(26.dp))
                    .padding(vertical = 20.dp, horizontal = 12.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    DynamicIslandView(
                        activity = activeActivity,
                        allActivities = allActivities,
                        palette = palette,
                        settings = settings,
                        expansionState = previewState,
                        bounds = bounds,
                        artwork = IslandEventBus.getBitmap(activeActivity?.id),
                        onGestureAction = {
                            previewState = when (previewState) {
                                IslandExpansionState.COMPACT -> IslandExpansionState.EXPANDED
                                IslandExpansionState.EXPANDED -> IslandExpansionState.FULL
                                else -> IslandExpansionState.COMPACT
                            }
                        }
                    )
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = activeActivity?.let { "Showing live: ${it.appLabel}" }
                            ?: "Tap pill to preview expansion · Style: ${settings.stylePreset.displayName}",
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White.copy(alpha = 0.68f)
                    )
                }
            }
        }

        // Master Switch Card
        item {
            GlassCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Dynamic Island Overlay",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = when {
                                !permissions.overlayGranted -> "Overlay permission required to draw above apps"
                                !permissions.notificationListenerGranted -> "Enable Notification Access for live activities"
                                settings.masterEnabled -> "Running · ${allActivities.size} active event(s)"
                                else -> "Ready to launch"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Switch(
                        checked = settings.masterEnabled && permissions.overlayGranted,
                        onCheckedChange = { enable ->
                            if (enable && !permissions.overlayGranted) {
                                onOpenPermissions()
                            } else {
                                scope.launch {
                                    settingsRepository.update { it.copy(masterEnabled = enable) }
                                    onToggleOverlay(enable)
                                }
                            }
                        },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color.White,
                            checkedTrackColor = MaterialTheme.colorScheme.primary
                        )
                    )
                }

                if (!permissions.coreReady) {
                    Spacer(Modifier.height(12.dp))
                    Button(
                        onClick = onOpenPermissions,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                    ) {
                        Text("Complete Permission Setup (${permissions.grantedCount}/6)")
                    }
                } else if (settings.masterEnabled && permissions.overlayGranted) {
                    val repositionMode by IslandEventBus.repositionMode.collectAsState()
                    Spacer(Modifier.height(12.dp))
                    if (repositionMode) {
                        Button(
                            onClick = { IslandEventBus.setRepositionMode(false) },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF30D158))
                        ) {
                            Icon(Icons.Rounded.Lock, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text("Lock Island Position (Done Moving)")
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "Drag the glowing pill anywhere on your screen, or double-tap it to lock.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    } else {
                        OutlinedButton(
                            onClick = { IslandEventBus.setRepositionMode(true) },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Icon(Icons.Rounded.OpenWith, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text("Move Island Anywhere on Screen")
                        }
                    }
                }
            }
        }

        // Style Preset Strip
        item {
            SectionHeader(
                title = "Signature Styles",
                subtitle = "Inspired by iOS, HyperOS, ColorOS, and AMOLED interfaces"
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                IslandStylePreset.entries.forEach { preset ->
                    val selected = settings.stylePreset == preset
                    val shape = RoundedCornerShape(18.dp)
                    Column(
                        modifier = Modifier
                            .width(128.dp)
                            .clip(shape)
                            .background(
                                if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.18f)
                                else MaterialTheme.colorScheme.surface
                            )
                            .border(
                                width = if (selected) 1.5.dp else 0.7.dp,
                                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                                shape = shape
                            )
                            .clickable {
                                scope.launch { settingsRepository.applyStylePreset(preset) }
                            }
                            .padding(12.dp)
                    ) {
                        Text(
                            text = preset.displayName,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = preset.description,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2
                        )
                    }
                }
            }
        }

        // Quick Actions
        item {
            SectionHeader(title = "Control Center")
            GlassCard(contentPadding = 10) {
                NavActionRow(
                    title = "Live Customization Studio",
                    subtitle = "Size, shape, colors, glow, animations, presets",
                    icon = Icons.Rounded.Palette,
                    iconTint = Color(0xFF6C8CFF),
                    onClick = onOpenStudio
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
                NavActionRow(
                    title = "Interactive Preview Sandbox",
                    subtitle = "Test Spotify, Maps, Calls, Charging & Timers",
                    icon = Icons.Rounded.PlayCircle,
                    iconTint = Color(0xFF1DB954),
                    onClick = onOpenPreview
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
                NavActionRow(
                    title = "App Integrations & Auto-Themes",
                    subtitle = "Per-app switches & custom color profiles",
                    icon = Icons.Rounded.Apps,
                    iconTint = Color(0xFFE1306C),
                    onClick = onOpenApps
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
                NavActionRow(
                    title = "Gestures & Priority Rules",
                    subtitle = "Configure tap/swipe actions & event ordering",
                    icon = Icons.Rounded.Gesture,
                    iconTint = Color(0xFF9B6BFF),
                    onClick = onOpenGestures
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
                NavActionRow(
                    title = "Notifications & Privacy",
                    subtitle = "Lock-screen redaction, filters & history",
                    icon = Icons.Rounded.Security,
                    iconTint = Color(0xFF38BDF8),
                    onClick = onOpenPrivacy
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
                NavActionRow(
                    title = "Permissions & System Health",
                    subtitle = if (listenerConnected) "Listener connected · ${permissions.grantedCount}/6 granted" else "Manage required Android accesses",
                    icon = Icons.Rounded.Shield,
                    iconTint = Color(0xFFFFB74D),
                    trailing = {
                        StatusPill(
                            label = if (permissions.coreReady) "OK" else "SETUP",
                            active = permissions.coreReady
                        )
                    },
                    onClick = onOpenPermissions
                )
            }
        }

        item { Spacer(Modifier.height(16.dp)) }
    }
}
