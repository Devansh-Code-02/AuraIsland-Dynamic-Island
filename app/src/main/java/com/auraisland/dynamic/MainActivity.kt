package com.auraisland.dynamic

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import com.auraisland.dynamic.model.IslandSettings
import com.auraisland.dynamic.service.IslandOverlayService
import com.auraisland.dynamic.ui.navigation.AuraNavHost
import com.auraisland.dynamic.ui.theme.AuraTheme
import com.auraisland.dynamic.util.PermissionHelper

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)

        val app = application as AuraIslandApp

        setContent {
            val settings by app.settingsRepository.settingsFlow.collectAsState(initial = IslandSettings())
            AuraTheme(themeMode = settings.themeMode) {
                AuraNavHost(
                    settingsRepository = app.settingsRepository,
                    onToggleOverlay = { enable ->
                        if (enable && PermissionHelper.snapshot(this).overlayGranted) {
                            IslandOverlayService.start(this)
                        } else if (!enable) {
                            IslandOverlayService.stop(this)
                        }
                    }
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        // Trigger recomposition checks when returning from Android Settings screens
        val app = application as AuraIslandApp
        if (PermissionHelper.snapshot(this).overlayGranted) {
            // Overlay starts only when masterEnabled is true in IslandOverlayService or toggled by user
            app.hashCode()
        }
    }
}
