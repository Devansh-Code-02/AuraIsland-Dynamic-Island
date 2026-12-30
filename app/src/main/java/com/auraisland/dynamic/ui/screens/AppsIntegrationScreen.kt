package com.auraisland.dynamic.ui.screens

import android.content.pm.PackageManager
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.auraisland.dynamic.data.SettingsRepository
import com.auraisland.dynamic.model.AppProfile
import com.auraisland.dynamic.model.AppThemeConfig
import com.auraisland.dynamic.model.IslandSettings
import com.auraisland.dynamic.model.SupportedApps
import com.auraisland.dynamic.ui.components.ColorSwatchPicker
import com.auraisland.dynamic.ui.components.GlassCard
import com.auraisland.dynamic.ui.components.StatusPill
import com.auraisland.dynamic.ui.components.ToggleRow
import kotlinx.coroutines.launch

@Composable
fun AppsIntegrationScreen(
    settings: IslandSettings,
    settingsRepository: SettingsRepository
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var editingProfile by remember { mutableStateOf<AppProfile?>(null) }

    val installedSet = remember(context) {
        val pm = context.packageManager
        SupportedApps.catalog.filter { profile ->
            if (profile.packageName.startsWith("android.")) true
            else try {
                pm.getPackageInfo(profile.packageName, PackageManager.PackageInfoFlags.of(0))
                true
            } catch (_: Throwable) {
                try {
                    @Suppress("DEPRECATION")
                    pm.getPackageInfo(profile.packageName, 0)
                    true
                } catch (_: Throwable) {
                    false
                }
            }
        }.map { it.packageName }.toSet()
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Text(
                text = "App Themes & Integrations",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground
            )
            Text(
                text = "Tap any app to customize its theme colors, album-art extraction, or privacy.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(6.dp))
        }

        items(SupportedApps.catalog, key = { it.packageName }) { profile ->
            val override = settings.appThemes[profile.packageName] ?: AppThemeConfig(profile.packageName)
            val accent = Color(override.customAccentArgb ?: profile.accentArgb)
            val bgStart = Color(override.customBackgroundStartArgb ?: profile.backgroundStartArgb)
            val isInstalled = profile.packageName in installedSet
            val isSystem = profile.packageName.startsWith("android.")

            GlassCard(
                contentPadding = 12,
                onClick = { editingProfile = profile }
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(RoundedCornerShape(13.dp))
                            .background(Brush.linearGradient(listOf(bgStart, accent.copy(alpha = 0.85f))))
                            .border(0.8.dp, accent.copy(alpha = 0.6f), RoundedCornerShape(13.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(12.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.9f))
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = profile.displayName,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            if (isInstalled && !isSystem) {
                                Spacer(Modifier.width(6.dp))
                                StatusPill(label = "INSTALLED", active = true)
                            }
                        }
                        Text(
                            text = "${profile.categoryLabel} · ${if (override.customAccentArgb != null) "Custom theme" else "Auto theme"}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = override.enabled,
                        onCheckedChange = { enabled ->
                            scope.launch {
                                settingsRepository.updateAppTheme(override.copy(enabled = enabled))
                            }
                        }
                    )
                }
            }
        }
        item { Spacer(Modifier.height(16.dp)) }
    }

    editingProfile?.let { profile ->
        val current = settings.appThemes[profile.packageName] ?: AppThemeConfig(profile.packageName)
        var draft by remember(profile.packageName) { mutableStateOf(current) }

        AlertDialog(
            onDismissRequest = { editingProfile = null },
            title = { Text("${profile.displayName} Theme", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    ToggleRow(
                        title = "Enable in Dynamic Island",
                        checked = draft.enabled,
                        onCheckedChange = { draft = draft.copy(enabled = it) }
                    )
                    if (profile.supportsAlbumArtTheme) {
                        ToggleRow(
                            title = "Auto album-art colors",
                            subtitle = "Match song cover palette automatically",
                            checked = draft.useAutoAlbumColors,
                            onCheckedChange = { draft = draft.copy(useAutoAlbumColors = it) }
                        )
                    }
                    ToggleRow(
                        title = "Hide sensitive previews",
                        subtitle = "Redact message text from this app",
                        checked = draft.hideSensitiveContent,
                        onCheckedChange = { draft = draft.copy(hideSensitiveContent = it) }
                    )
                    ColorSwatchPicker(
                        label = "Accent Color",
                        selectedArgb = draft.customAccentArgb ?: profile.accentArgb,
                        onSelect = { draft = draft.copy(customAccentArgb = it) }
                    )
                    ColorSwatchPicker(
                        label = "Background Tint",
                        selectedArgb = draft.customBackgroundStartArgb ?: profile.backgroundStartArgb,
                        onSelect = {
                            draft = draft.copy(
                                customBackgroundStartArgb = it,
                                customBackgroundEndArgb = 0xFF06070AL
                            )
                        }
                    )
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        scope.launch {
                            settingsRepository.updateAppTheme(AppThemeConfig(profile.packageName))
                            editingProfile = null
                        }
                    }
                ) { Text("Reset Auto") }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        scope.launch {
                            settingsRepository.updateAppTheme(draft)
                            editingProfile = null
                        }
                    }
                ) { Text("Save Theme") }
            }
        )
    }
}
