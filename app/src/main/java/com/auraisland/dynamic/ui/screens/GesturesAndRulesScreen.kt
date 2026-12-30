package com.auraisland.dynamic.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.auraisland.dynamic.data.SettingsRepository
import com.auraisland.dynamic.model.GestureAction
import com.auraisland.dynamic.model.GestureType
import com.auraisland.dynamic.model.IslandSettings
import com.auraisland.dynamic.ui.components.GlassCard
import com.auraisland.dynamic.ui.components.SectionHeader
import kotlinx.coroutines.launch

@Composable
fun GesturesAndRulesScreen(
    settings: IslandSettings,
    settingsRepository: SettingsRepository
) {
    val scope = rememberCoroutineScope()

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text(
                text = "Gestures & Priority Rules",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground
            )
            Text(
                text = "Customize every touch gesture and decide which live activity wins when multiple happen together.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        item {
            SectionHeader(title = "Interactive Gestures")
            GlassCard(contentPadding = 12) {
                GestureType.entries.forEachIndexed { idx, gesture ->
                    var expanded by remember { mutableStateOf(false) }
                    val currentAction = settings.gestures[gesture] ?: GestureAction.NONE

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { expanded = true }
                            .padding(vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = gesture.displayName,
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = currentAction.displayName,
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.primary
                            )
                            if (currentAction.requiresAccessibility) {
                                Text(
                                    text = "Requires optional Accessibility",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                                GestureAction.entries.forEach { action ->
                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                if (action.requiresAccessibility) "${action.displayName} *"
                                                else action.displayName
                                            )
                                        },
                                        onClick = {
                                            expanded = false
                                            scope.launch { settingsRepository.updateGesture(gesture, action) }
                                        }
                                    )
                                }
                            }
                        }
                    }
                    if (idx < GestureType.entries.lastIndex) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
                    }
                }
            }
        }

        item {
            SectionHeader(
                title = "Activity Priority Order",
                subtitle = "Higher items take priority inside the Dynamic Island"
            )
            GlassCard(contentPadding = 10) {
                settings.priorityOrder.forEachIndexed { index, category ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 6.dp, horizontal = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${index + 1}.",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = category.displayName,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier
                                .weight(1f)
                                .padding(horizontal = 10.dp)
                        )
                        IconButton(
                            enabled = index > 0,
                            onClick = {
                                val next = settings.priorityOrder.toMutableList()
                                val item = next.removeAt(index)
                                next.add(index - 1, item)
                                scope.launch { settingsRepository.updatePriorityOrder(next) }
                            }
                        ) {
                            Icon(Icons.Rounded.ArrowUpward, contentDescription = "Move up")
                        }
                        IconButton(
                            enabled = index < settings.priorityOrder.lastIndex,
                            onClick = {
                                val next = settings.priorityOrder.toMutableList()
                                val item = next.removeAt(index)
                                next.add(index + 1, item)
                                scope.launch { settingsRepository.updatePriorityOrder(next) }
                            }
                        ) {
                            Icon(Icons.Rounded.ArrowDownward, contentDescription = "Move down")
                        }
                    }
                    if (index < settings.priorityOrder.lastIndex) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))
                    }
                }
            }
        }

        item { Spacer(Modifier.height(16.dp)) }
    }
}
