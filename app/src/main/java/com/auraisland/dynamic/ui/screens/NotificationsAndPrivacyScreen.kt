package com.auraisland.dynamic.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Navigation
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.auraisland.dynamic.data.SettingsRepository
import com.auraisland.dynamic.model.IslandSettings
import com.auraisland.dynamic.ui.components.GlassCard
import com.auraisland.dynamic.ui.components.LabeledSlider
import com.auraisland.dynamic.ui.components.SectionHeader
import com.auraisland.dynamic.ui.components.ToggleRow
import kotlinx.coroutines.launch

@Composable
fun NotificationsAndPrivacyScreen(
    settings: IslandSettings,
    settingsRepository: SettingsRepository
) {
    val scope = rememberCoroutineScope()
    val history by settingsRepository.historyFlow.collectAsState(initial = emptyList())

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text(
                text = "Notifications & Privacy",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground
            )
            Text(
                text = "Control which events appear in the Dynamic Island and how sensitive text is protected.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        item {
            SectionHeader(title = "Privacy Protection")
            GlassCard {
                ToggleRow(
                    title = "Hide message previews",
                    subtitle = "Show only app name instead of sensitive message content",
                    checked = settings.privacy.hideMessagePreview,
                    icon = Icons.Rounded.VisibilityOff,
                    onCheckedChange = { c ->
                        scope.launch {
                            settingsRepository.update { it.copy(privacy = it.privacy.copy(hideMessagePreview = c)) }
                        }
                    }
                )
                ToggleRow(
                    title = "Hide content on lock screen",
                    subtitle = "Automatically redact previews while device is locked",
                    checked = settings.privacy.hideOnLockScreen,
                    icon = Icons.Rounded.Lock,
                    onCheckedChange = { c ->
                        scope.launch {
                            settingsRepository.update { it.copy(privacy = it.privacy.copy(hideOnLockScreen = c)) }
                        }
                    }
                )
                ToggleRow(
                    title = "Save notification history (local only)",
                    subtitle = "Off by default · Stored privately on this device",
                    checked = settings.privacy.saveNotificationHistory,
                    icon = Icons.Rounded.Notifications,
                    onCheckedChange = { c ->
                        scope.launch {
                            settingsRepository.update { it.copy(privacy = it.privacy.copy(saveNotificationHistory = c)) }
                        }
                    }
                )
            }
        }

        item {
            SectionHeader(title = "Active Activity Sources")
            GlassCard {
                ToggleRow("Music & Media", "Spotify, YouTube Music, YouTube", settings.enableMedia, { c -> scope.launch { settingsRepository.update { it.copy(enableMedia = c) } } }, Icons.Rounded.MusicNote)
                ToggleRow("Calls", "Incoming, ongoing & missed calls", settings.enableCalls, { c -> scope.launch { settingsRepository.update { it.copy(enableCalls = c) } } }, Icons.Rounded.Call)
                ToggleRow("Navigation", "Google Maps turn-by-turn & ETA", settings.enableNavigation, { c -> scope.launch { settingsRepository.update { it.copy(enableNavigation = c) } } }, Icons.Rounded.Navigation)
                ToggleRow("Timers & Alarms", "Countdown, stopwatch & alarm alerts", settings.enableTimers, { c -> scope.launch { settingsRepository.update { it.copy(enableTimers = c) } } }, Icons.Rounded.Timer)
                ToggleRow("Charging & Battery", "Plug-in animation, low & full alerts", settings.enableBattery, { c -> scope.launch { settingsRepository.update { it.copy(enableBattery = c) } } }, Icons.Rounded.BatteryChargingFull)
                ToggleRow("Bluetooth Status", "Headset & device connection banners", settings.enableBluetooth, { c -> scope.launch { settingsRepository.update { it.copy(enableBluetooth = c) } } }, Icons.Rounded.Bluetooth)
                ToggleRow("Wi-Fi Status", "Network connected/disconnected alerts", settings.enableWifi, { c -> scope.launch { settingsRepository.update { it.copy(enableWifi = c) } } }, Icons.Rounded.Wifi)
                ToggleRow("Camera Indicator", "Active camera privacy dot", settings.enableCameraIndicator, { c -> scope.launch { settingsRepository.update { it.copy(enableCameraIndicator = c) } } }, Icons.Rounded.Videocam)
                ToggleRow("Downloads & Transfers", "Live progress notifications", settings.enableDownloads, { c -> scope.launch { settingsRepository.update { it.copy(enableDownloads = c) } } }, Icons.Rounded.Download)
                ToggleRow("App Notifications", "Messages, social, email & system alerts", settings.enableNotifications, { c -> scope.launch { settingsRepository.update { it.copy(enableNotifications = c) } } }, Icons.Rounded.Notifications)
            }
        }

        item {
            SectionHeader(title = "Auto-Collapse Timers")
            GlassCard {
                LabeledSlider(
                    label = "Notification Display Time",
                    valueText = "${settings.notificationAutoDismissSec} s",
                    value = settings.notificationAutoDismissSec.toFloat(),
                    range = 3f..20f,
                    onValueChange = { v -> scope.launch { settingsRepository.update { it.copy(notificationAutoDismissSec = v.toInt()) } } }
                )
                LabeledSlider(
                    label = "Battery Alert Time",
                    valueText = "${settings.batteryAlertAutoDismissSec} s",
                    value = settings.batteryAlertAutoDismissSec.toFloat(),
                    range = 3f..15f,
                    onValueChange = { v -> scope.launch { settingsRepository.update { it.copy(batteryAlertAutoDismissSec = v.toInt()) } } }
                )
            }
        }

        if (settings.privacy.saveNotificationHistory) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SectionHeader(title = "Local History (${history.size})")
                    if (history.isNotEmpty()) {
                        TextButton(onClick = { scope.launch { settingsRepository.clearHistory() } }) {
                            Icon(Icons.Rounded.DeleteSweep, contentDescription = null)
                            Text(" Clear")
                        }
                    }
                }
            }
            if (history.isEmpty()) {
                item {
                    GlassCard {
                        Text(
                            "No notifications recorded yet.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                items(history, key = { "${it.id}_${it.timestampMs}" }) { entry ->
                    GlassCard(contentPadding = 12) {
                        Text(
                            "${entry.title} · ${entry.appLabel}",
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (entry.preview.isNotBlank()) {
                            Text(
                                entry.preview,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        item { Spacer(Modifier.height(16.dp)) }
    }
}
