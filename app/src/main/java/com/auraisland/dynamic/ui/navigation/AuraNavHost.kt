package com.auraisland.dynamic.ui.navigation

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.auraisland.dynamic.data.SettingsRepository
import com.auraisland.dynamic.model.IslandSettings
import com.auraisland.dynamic.ui.screens.AppsIntegrationScreen
import com.auraisland.dynamic.ui.screens.CustomizationStudioScreen
import com.auraisland.dynamic.ui.screens.GesturesAndRulesScreen
import com.auraisland.dynamic.ui.screens.HomeDashboardScreen
import com.auraisland.dynamic.ui.screens.LivePreviewScreen
import com.auraisland.dynamic.ui.screens.NotificationsAndPrivacyScreen
import com.auraisland.dynamic.ui.screens.PermissionsScreen
import com.auraisland.dynamic.ui.screens.SettingsScreen

sealed class AuraRoute(val route: String, val label: String, val icon: ImageVector? = null) {
    data object Home : AuraRoute("home", "Home", Icons.Rounded.AutoAwesome)
    data object Studio : AuraRoute("studio", "Studio", Icons.Rounded.Palette)
    data object Apps : AuraRoute("apps", "Apps", Icons.Rounded.Apps)
    data object Settings : AuraRoute("settings", "Settings", Icons.Rounded.Settings)
    data object Preview : AuraRoute("preview", "Preview")
    data object Gestures : AuraRoute("gestures", "Gestures")
    data object Privacy : AuraRoute("privacy", "Privacy")
    data object Permissions : AuraRoute("permissions", "Permissions")
}

private val bottomDestinations = listOf(
    AuraRoute.Home,
    AuraRoute.Studio,
    AuraRoute.Apps,
    AuraRoute.Settings
)

@Composable
fun AuraNavHost(
    settingsRepository: SettingsRepository,
    onToggleOverlay: (Boolean) -> Unit
) {
    val navController = rememberNavController()
    val backStack by navController.currentBackStackEntryAsState()
    val currentRoute = backStack?.destination?.route
    val settings by settingsRepository.settingsFlow.collectAsState(initial = IslandSettings())

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                bottomDestinations.forEach { dest ->
                    NavigationBarItem(
                        selected = currentRoute == dest.route,
                        onClick = {
                            navController.navigate(dest.route) {
                                popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        icon = { Icon(dest.icon!!, contentDescription = dest.label) },
                        label = { Text(dest.label) }
                    )
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = AuraRoute.Home.route,
            modifier = Modifier.padding(innerPadding)
        ) {
            composable(AuraRoute.Home.route) {
                HomeDashboardScreen(
                    settings = settings,
                    settingsRepository = settingsRepository,
                    onToggleOverlay = onToggleOverlay,
                    onOpenPermissions = { navController.navigate(AuraRoute.Permissions.route) },
                    onOpenPreview = { navController.navigate(AuraRoute.Preview.route) },
                    onOpenStudio = { navController.navigate(AuraRoute.Studio.route) },
                    onOpenApps = { navController.navigate(AuraRoute.Apps.route) },
                    onOpenGestures = { navController.navigate(AuraRoute.Gestures.route) },
                    onOpenPrivacy = { navController.navigate(AuraRoute.Privacy.route) }
                )
            }
            composable(AuraRoute.Studio.route) {
                CustomizationStudioScreen(settings = settings, settingsRepository = settingsRepository)
            }
            composable(AuraRoute.Apps.route) {
                AppsIntegrationScreen(settings = settings, settingsRepository = settingsRepository)
            }
            composable(AuraRoute.Settings.route) {
                SettingsScreen(
                    settings = settings,
                    settingsRepository = settingsRepository,
                    onOpenPermissions = { navController.navigate(AuraRoute.Permissions.route) },
                    onOpenGestures = { navController.navigate(AuraRoute.Gestures.route) },
                    onOpenPrivacy = { navController.navigate(AuraRoute.Privacy.route) },
                    onOpenPreview = { navController.navigate(AuraRoute.Preview.route) }
                )
            }
            composable(AuraRoute.Preview.route) {
                LivePreviewScreen(settings = settings)
            }
            composable(AuraRoute.Gestures.route) {
                GesturesAndRulesScreen(settings = settings, settingsRepository = settingsRepository)
            }
            composable(AuraRoute.Privacy.route) {
                NotificationsAndPrivacyScreen(settings = settings, settingsRepository = settingsRepository)
            }
            composable(AuraRoute.Permissions.route) {
                PermissionsScreen()
            }
        }
    }
}
