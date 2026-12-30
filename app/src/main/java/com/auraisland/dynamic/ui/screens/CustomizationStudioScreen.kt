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
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.auraisland.dynamic.data.SettingsRepository
import com.auraisland.dynamic.engine.DynamicThemeEngine
import com.auraisland.dynamic.engine.IslandGeometryEngine
import com.auraisland.dynamic.model.AnimationStyle
import com.auraisland.dynamic.model.FontFamilyChoice
import com.auraisland.dynamic.model.IslandActivity
import com.auraisland.dynamic.model.IslandAlignment
import com.auraisland.dynamic.model.IslandExpansionState
import com.auraisland.dynamic.model.IslandSettings
import com.auraisland.dynamic.model.IslandStylePreset
import com.auraisland.dynamic.model.SupportedApps
import com.auraisland.dynamic.ui.components.ColorSwatchPicker
import com.auraisland.dynamic.ui.components.GlassCard
import com.auraisland.dynamic.ui.components.LabeledSlider
import com.auraisland.dynamic.ui.components.SectionHeader
import com.auraisland.dynamic.ui.components.ToggleRow
import com.auraisland.dynamic.ui.island.DynamicIslandView
import kotlinx.coroutines.launch

@Composable
fun CustomizationStudioScreen(
    settings: IslandSettings,
    settingsRepository: SettingsRepository
) {
    val scope = rememberCoroutineScope()
    val geometry = remember { IslandGeometryEngine() }
    val themeEngine = remember { DynamicThemeEngine() }

    var selectedTab by remember { mutableIntStateOf(0) }
    var previewExpansion by remember { mutableStateOf(IslandExpansionState.EXPANDED) }
    var presetName by remember { mutableStateOf("") }

    val previewMusic = remember {
        IslandActivity.Music(
            id = "studio_preview_spotify",
            packageName = SupportedApps.SPOTIFY,
            appLabel = "Spotify",
            title = "Midnight Horizon",
            artist = "Aura Ensemble",
            album = "Studio Preview",
            isPlaying = true,
            positionMs = 94_000L,
            durationMs = 218_000L
        )
    }

    val resolvedPalette = remember(settings, previewMusic) {
        themeEngine.resolvePalette(previewMusic, settings)
    }

    val bounds = geometry.computeBounds(
        settings = settings,
        expansionState = previewExpansion,
        screenWidthDp = 380f,
        screenHeightDp = 820f,
        isLandscape = false,
        cutoutTopDp = 0f,
        cutoutCenterOffsetXDp = 0f,
        statusBarHeightDp = 24f
    )

    val tabs = listOf("Shape", "Colors", "Motion", "Text", "Presets")

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Sticky Live Preview Header
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        listOf(Color(0xFF0A0D18), MaterialTheme.colorScheme.background)
                    )
                )
                .padding(top = 18.dp, bottom = 10.dp, start = 16.dp, end = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Customization Studio",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(
                        IslandExpansionState.COMPACT to "Pill",
                        IslandExpansionState.EXPANDED to "Card",
                        IslandExpansionState.FULL to "Full"
                    ).forEach { (state, label) ->
                        FilterChip(
                            selected = previewExpansion == state,
                            onClick = { previewExpansion = state },
                            label = { Text(label, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(if (previewExpansion == IslandExpansionState.FULL) 220.dp else 134.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .background(Color(0xFF101320))
                    .border(0.7.dp, Color.White.copy(alpha = 0.1f), RoundedCornerShape(24.dp)),
                contentAlignment = Alignment.Center
            ) {
                DynamicIslandView(
                    activity = previewMusic,
                    allActivities = listOf(previewMusic),
                    palette = resolvedPalette,
                    settings = settings,
                    expansionState = previewExpansion,
                    bounds = bounds,
                    onGestureAction = {
                        previewExpansion = when (previewExpansion) {
                            IslandExpansionState.COMPACT -> IslandExpansionState.EXPANDED
                            IslandExpansionState.EXPANDED -> IslandExpansionState.FULL
                            else -> IslandExpansionState.COMPACT
                        }
                    }
                )
            }
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                tabs.forEachIndexed { idx, label ->
                    FilterChip(
                        selected = selectedTab == idx,
                        onClick = { selectedTab = idx },
                        label = { Text(label) }
                    )
                }
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            when (selectedTab) {
                0 -> item {
                    GlassCard {
                        SectionHeader(title = "Dimensions & Corner Radius")
                        LabeledSlider(
                            label = "Compact Width",
                            valueText = "${settings.compactWidthDp.toInt()} dp",
                            value = settings.compactWidthDp,
                            range = 96f..240f,
                            onValueChange = { v -> scope.launch { settingsRepository.update { it.copy(compactWidthDp = v) } } }
                        )
                        LabeledSlider(
                            label = "Compact Height",
                            valueText = "${settings.compactHeightDp.toInt()} dp",
                            value = settings.compactHeightDp,
                            range = 28f..56f,
                            onValueChange = { v -> scope.launch { settingsRepository.update { it.copy(compactHeightDp = v) } } }
                        )
                        LabeledSlider(
                            label = "Expanded Width",
                            valueText = "${settings.expandedWidthDp.toInt()} dp",
                            value = settings.expandedWidthDp,
                            range = 260f..400f,
                            onValueChange = { v -> scope.launch { settingsRepository.update { it.copy(expandedWidthDp = v) } } }
                        )
                        LabeledSlider(
                            label = "Expanded Height",
                            valueText = "${settings.expandedHeightDp.toInt()} dp",
                            value = settings.expandedHeightDp,
                            range = 76f..150f,
                            onValueChange = { v -> scope.launch { settingsRepository.update { it.copy(expandedHeightDp = v) } } }
                        )
                        LabeledSlider(
                            label = "Full View Height",
                            valueText = "${settings.fullHeightDp.toInt()} dp",
                            value = settings.fullHeightDp,
                            range = 150f..260f,
                            onValueChange = { v -> scope.launch { settingsRepository.update { it.copy(fullHeightDp = v) } } }
                        )
                        LabeledSlider(
                            label = "Corner Radius",
                            valueText = "${settings.cornerRadiusDp.toInt()} dp",
                            value = settings.cornerRadiusDp,
                            range = 10f..42f,
                            onValueChange = { v -> scope.launch { settingsRepository.update { it.copy(cornerRadiusDp = v) } } }
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    GlassCard {
                        SectionHeader(title = "Position & Camera Cutout")
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            IslandAlignment.entries.forEach { align ->
                                FilterChip(
                                    selected = settings.alignment == align,
                                    onClick = { scope.launch { settingsRepository.update { it.copy(alignment = align) } } },
                                    label = { Text(align.displayName.removePrefix("Top ")) }
                                )
                            }
                        }
                        LabeledSlider(
                            label = "Horizontal Offset",
                            valueText = "${settings.offsetXDp.toInt()} dp",
                            value = settings.offsetXDp,
                            range = -90f..90f,
                            onValueChange = { v -> scope.launch { settingsRepository.update { it.copy(offsetXDp = v) } } }
                        )
                        LabeledSlider(
                            label = "Vertical Offset",
                            valueText = "${settings.offsetYDp.toInt()} dp",
                            value = settings.offsetYDp,
                            range = 0f..56f,
                            onValueChange = { v -> scope.launch { settingsRepository.update { it.copy(offsetYDp = v) } } }
                        )
                        ToggleRow(
                            title = "Adapt to camera cutout",
                            subtitle = "Automatically aligns with DisplayCutout punch-holes",
                            checked = settings.adaptToCutout,
                            onCheckedChange = { c -> scope.launch { settingsRepository.update { it.copy(adaptToCutout = c) } } }
                        )
                    }
                }

                1 -> item {
                    GlassCard {
                        SectionHeader(title = "Automatic Theming")
                        ToggleRow(
                            title = "Automatic app themes",
                            subtitle = "Switch colors for Spotify, Maps, WhatsApp, Instagram, etc.",
                            checked = settings.autoAppTheming,
                            onCheckedChange = { c -> scope.launch { settingsRepository.update { it.copy(autoAppTheming = c) } } }
                        )
                        ToggleRow(
                            title = "Dynamic album art colors",
                            subtitle = "Extract dominant gradients from the playing track",
                            checked = settings.autoAlbumArtColors,
                            onCheckedChange = { c -> scope.launch { settingsRepository.update { it.copy(autoAlbumArtColors = c) } } }
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    GlassCard {
                        SectionHeader(title = "Surface, Gradient & Border")
                        ColorSwatchPicker(
                            label = "Background Start Color",
                            selectedArgb = settings.backgroundStartArgb,
                            onSelect = { argb -> scope.launch { settingsRepository.update { it.copy(backgroundStartArgb = argb) } } }
                        )
                        ColorSwatchPicker(
                            label = "Background End Color",
                            selectedArgb = settings.backgroundEndArgb,
                            onSelect = { argb -> scope.launch { settingsRepository.update { it.copy(backgroundEndArgb = argb) } } }
                        )
                        ColorSwatchPicker(
                            label = "Accent Color",
                            selectedArgb = settings.accentArgb,
                            onSelect = { argb -> scope.launch { settingsRepository.update { it.copy(accentArgb = argb) } } }
                        )
                        LabeledSlider(
                            label = "Opacity",
                            valueText = "${(settings.transparency * 100).toInt()}%",
                            value = settings.transparency,
                            range = 0.25f..1.0f,
                            onValueChange = { v -> scope.launch { settingsRepository.update { it.copy(transparency = v) } } }
                        )
                        LabeledSlider(
                            label = "Border Width",
                            valueText = "${"%.1f".format(settings.borderWidthDp)} dp",
                            value = settings.borderWidthDp,
                            range = 0f..3f,
                            onValueChange = { v -> scope.launch { settingsRepository.update { it.copy(borderWidthDp = v) } } }
                        )
                        LabeledSlider(
                            label = "Shadow Elevation",
                            valueText = "${settings.shadowElevationDp.toInt()} dp",
                            value = settings.shadowElevationDp,
                            range = 0f..26f,
                            onValueChange = { v -> scope.launch { settingsRepository.update { it.copy(shadowElevationDp = v) } } }
                        )
                    }
                }

                2 -> item {
                    GlassCard {
                        SectionHeader(title = "Edge Glow & Effects")
                        ToggleRow(
                            title = "Dynamic edge glow",
                            subtitle = "Luminous accent aura around active activities",
                            checked = settings.edgeGlowEnabled,
                            onCheckedChange = { c -> scope.launch { settingsRepository.update { it.copy(edgeGlowEnabled = c) } } }
                        )
                        LabeledSlider(
                            label = "Glow Intensity",
                            valueText = "${(settings.edgeGlowIntensity * 100).toInt()}%",
                            value = settings.edgeGlowIntensity,
                            range = 0.1f..1.0f,
                            onValueChange = { v -> scope.launch { settingsRepository.update { it.copy(edgeGlowIntensity = v) } } }
                        )
                        ToggleRow(
                            title = "Sound-reactive equalizer",
                            subtitle = "Animated playback bars inside music island",
                            checked = settings.soundReactiveEnabled,
                            onCheckedChange = { c -> scope.launch { settingsRepository.update { it.copy(soundReactiveEnabled = c) } } }
                        )
                        ToggleRow(
                            title = "Animated album artwork",
                            subtitle = "Gentle breathing motion while music plays",
                            checked = settings.animatedArtworkEnabled,
                            onCheckedChange = { c -> scope.launch { settingsRepository.update { it.copy(animatedArtworkEnabled = c) } } }
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    GlassCard {
                        SectionHeader(title = "Expansion & Collapse Motion")
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            AnimationStyle.entries.forEach { anim ->
                                FilterChip(
                                    selected = settings.animationStyle == anim,
                                    onClick = { scope.launch { settingsRepository.update { it.copy(animationStyle = anim) } } },
                                    label = { Text(anim.displayName) }
                                )
                            }
                        }
                        LabeledSlider(
                            label = "Animation Speed",
                            valueText = "${"%.2f".format(settings.animationSpeed)}×",
                            value = settings.animationSpeed,
                            range = 0.5f..2.0f,
                            onValueChange = { v -> scope.launch { settingsRepository.update { it.copy(animationSpeed = v) } } }
                        )
                    }
                }

                3 -> item {
                    GlassCard {
                        SectionHeader(title = "Typography & Spacing")
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FontFamilyChoice.entries.forEach { choice ->
                                FilterChip(
                                    selected = settings.fontFamily == choice,
                                    onClick = { scope.launch { settingsRepository.update { it.copy(fontFamily = choice) } } },
                                    label = { Text(choice.displayName) }
                                )
                            }
                        }
                        LabeledSlider(
                            label = "Text Size",
                            valueText = "${(settings.textScale * 100).toInt()}%",
                            value = settings.textScale,
                            range = 0.8f..1.25f,
                            onValueChange = { v -> scope.launch { settingsRepository.update { it.copy(textScale = v) } } }
                        )
                        LabeledSlider(
                            label = "Icon Size",
                            valueText = "${settings.iconSizeDp.toInt()} dp",
                            value = settings.iconSizeDp,
                            range = 14f..26f,
                            onValueChange = { v -> scope.launch { settingsRepository.update { it.copy(iconSizeDp = v) } } }
                        )
                        LabeledSlider(
                            label = "Album Artwork Size",
                            valueText = "${settings.artworkSizeDp.toInt()} dp",
                            value = settings.artworkSizeDp,
                            range = 34f..64f,
                            onValueChange = { v -> scope.launch { settingsRepository.update { it.copy(artworkSizeDp = v) } } }
                        )
                        LabeledSlider(
                            label = "Horizontal Padding",
                            valueText = "${settings.horizontalPaddingDp.toInt()} dp",
                            value = settings.horizontalPaddingDp,
                            range = 8f..24f,
                            onValueChange = { v -> scope.launch { settingsRepository.update { it.copy(horizontalPaddingDp = v) } } }
                        )
                        LabeledSlider(
                            label = "Item Spacing",
                            valueText = "${settings.itemSpacingDp.toInt()} dp",
                            value = settings.itemSpacingDp,
                            range = 4f..20f,
                            onValueChange = { v -> scope.launch { settingsRepository.update { it.copy(itemSpacingDp = v) } } }
                        )
                    }
                }

                4 -> item {
                    GlassCard {
                        SectionHeader(title = "Save Current Look as Preset")
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = presetName,
                                onValueChange = { presetName = it },
                                placeholder = { Text("e.g. Emerald Glass") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            Button(
                                onClick = {
                                    scope.launch {
                                        settingsRepository.saveCustomPreset(presetName)
                                        presetName = ""
                                    }
                                },
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Icon(Icons.Rounded.BookmarkAdd, contentDescription = null)
                                Spacer(Modifier.width(4.dp))
                                Text("Save")
                            }
                        }
                    }

                    Spacer(Modifier.height(10.dp))
                    SectionHeader(title = "Built-in Style Presets")
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        IslandStylePreset.entries.forEach { preset ->
                            FilterChip(
                                selected = settings.stylePreset == preset,
                                onClick = { scope.launch { settingsRepository.applyStylePreset(preset) } },
                                label = { Text(preset.displayName) }
                            )
                        }
                    }

                    if (settings.savedPresets.isNotEmpty()) {
                        Spacer(Modifier.height(10.dp))
                        SectionHeader(title = "Your Saved Presets")
                        settings.savedPresets.forEach { saved ->
                            GlassCard(
                                contentPadding = 12,
                                onClick = { scope.launch { settingsRepository.applySavedPreset(saved) } }
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text(saved.name, style = MaterialTheme.typography.titleMedium)
                                        Text(
                                            "${saved.stylePreset.displayName} · Radius ${saved.cornerRadiusDp.toInt()}dp",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    IconButton(onClick = { scope.launch { settingsRepository.deleteSavedPreset(saved.id) } }) {
                                        Icon(Icons.Rounded.Delete, contentDescription = "Delete preset")
                                    }
                                }
                            }
                            Spacer(Modifier.height(8.dp))
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(24.dp)) }
        }
    }
}
