package com.auraisland.dynamic.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BatterySaver
import androidx.compose.material.icons.rounded.Gesture
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.ScreenRotation
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.auraisland.dynamic.data.SettingsRepository
import com.auraisland.dynamic.model.IslandSettings
import com.auraisland.dynamic.model.ThemeMode
import com.auraisland.dynamic.ui.components.GlassCard
import com.auraisland.dynamic.ui.components.LabeledSlider
import com.auraisland.dynamic.ui.components.NavActionRow
import com.auraisland.dynamic.ui.components.SectionHeader
import com.auraisland.dynamic.ui.components.ToggleRow
import kotlinx.coroutines.launch

@Composable
fun SettingsScreen(
    settings: IslandSettings,
    settingsRepository: SettingsRepository,
    onOpenPermissions: () -> Unit,
    onOpenGestures: () -> Unit,
    onOpenPrivacy: () -> Unit,
    onOpenPreview: () -> Unit
) {
    val scope = rememberCoroutineScope()
    var showResetDialog by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text(
                text = "Settings",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground
            )
            Text(
                text = "App appearance, orientation adaptation, battery efficiency, and resets.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        item {
            SectionHeader(title = "App Theme Mode")
            GlassCard {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ThemeMode.entries.forEach { mode ->
                        FilterChip(
                            selected = settings.themeMode == mode,
                            onClick = { scope.launch { settingsRepository.update { it.copy(themeMode = mode) } } },
                            label = { Text(mode.displayName) }
                        )
                    }
                }
            }
        }

        item {
            SectionHeader(title = "Display, Behavior & Battery")
            GlassCard {
                ToggleRow(
                    title = "Always-on compact pill",
                    subtitle = "Keep a subtle idle pill visible when no live activity is active",
                    checked = settings.alwaysOnCompact,
                    onCheckedChange = { c -> scope.launch { settingsRepository.update { it.copy(alwaysOnCompact = c) } } }
                )
                ToggleRow(
                    title = "Show in landscape mode",
                    subtitle = "Automatically scaled to avoid interfering with video or games",
                    checked = settings.showInLandscape,
                    icon = Icons.Rounded.ScreenRotation,
                    onCheckedChange = { c -> scope.launch { settingsRepository.update { it.copy(showInLandscape = c) } } }
                )
                if (settings.showInLandscape) {
                    LabeledSlider(
                        label = "Landscape Scale",
                        valueText = "${(settings.landscapeScale * 100).toInt()}%",
                        value = settings.landscapeScale,
                        range = 0.65f..1.0f,
                        onValueChange = { v -> scope.launch { settingsRepository.update { it.copy(landscapeScale = v) } } }
                    )
                }
                ToggleRow(
                    title = "Haptic feedback",
                    subtitle = "Subtle tactile confirmation on taps and swipes",
                    checked = settings.hapticsEnabled,
                    icon = Icons.Rounded.Vibration,
                    onCheckedChange = { c -> scope.launch { settingsRepository.update { it.copy(hapticsEnabled = c) } } }
                )
                ToggleRow(
                    title = "Battery Saver throttling",
                    subtitle = "Reduce background checks automatically in power-save mode",
                    checked = settings.batterySaverThrottle,
                    icon = Icons.Rounded.BatterySaver,
                    onCheckedChange = { c -> scope.launch { settingsRepository.update { it.copy(batterySaverThrottle = c) } } }
                )
            }
        }

        item {
            SectionHeader(title = "More Controls")
            GlassCard(contentPadding = 10) {
                NavActionRow("Gestures & Priority Rules", "Tap/swipe actions & multi-activity order", Icons.Rounded.Gesture, Color(0xFF9B6BFF), onClick = onOpenGestures)
                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
                NavActionRow("Notifications & Privacy", "Redaction, filters & opt-in history", Icons.Rounded.Security, Color(0xFF38BDF8), onClick = onOpenPrivacy)
                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
                NavActionRow("Permissions Manager", "Review or revoke Android permissions", Icons.Rounded.Shield, Color(0xFFFFB74D), onClick = onOpenPermissions)
                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
                NavActionRow("Interactive Preview Sandbox", "Preview all app themes safely", Icons.Rounded.PlayCircle, Color(0xFF1DB954), onClick = onOpenPreview)
            }
        }

        item {
            OutlinedButton(
                onClick = { showResetDialog = true },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFFF453A))
            ) {
                androidx.compose.material3.Icon(Icons.Rounded.RestartAlt, contentDescription = null)
                Text("  Reset All Settings to Defaults")
            }
        }

        item { Spacer(Modifier.height(16.dp)) }
    }

    if (showResetDialog) {
        AlertDialog(
            onDismissRequest = { showResetDialog = false },
            title = { Text("Reset AuraIsland?") },
            text = { Text("This restores default size, style, theme, gesture, and privacy settings. Your permissions remain unchanged.") },
            dismissButton = { TextButton(onClick = { showResetDialog = false }) { Text("Cancel") } },
            confirmButton = {
                TextButton(onClick = {
                    showResetDialog = false
                    scope.launch { settingsRepository.resetToDefaults() }
                }) { Text("Reset", color = Color(0xFFFF453A)) }
            }
        )
    }
}
