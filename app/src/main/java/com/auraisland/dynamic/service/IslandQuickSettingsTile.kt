package com.auraisland.dynamic.service

import android.provider.Settings
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import com.auraisland.dynamic.AuraIslandApp
import com.auraisland.dynamic.data.IslandEventBus
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

/**
 * Android Quick Settings tile allowing one-tap toggle of the Dynamic Island overlay.
 */
class IslandQuickSettingsTile : TileService() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    override fun onStartListening() {
        super.onStartListening()
        refreshTile()
    }

    override fun onClick() {
        super.onClick()
        val tile = qsTile ?: return
        val currentlyRunning = IslandEventBus.overlayRunning.value
        val app = application as? AuraIslandApp ?: return

        if (currentlyRunning) {
            scope.launch {
                app.settingsRepository.update { it.copy(masterEnabled = false) }
                IslandOverlayService.stop(this@IslandQuickSettingsTile)
                tile.state = Tile.STATE_INACTIVE
                tile.updateTile()
            }
        } else if (Settings.canDrawOverlays(this)) {
            scope.launch {
                app.settingsRepository.update { it.copy(masterEnabled = true) }
                IslandOverlayService.start(this@IslandQuickSettingsTile)
                tile.state = Tile.STATE_ACTIVE
                tile.updateTile()
            }
        } else {
            tile.state = Tile.STATE_UNAVAILABLE
            tile.updateTile()
        }
    }

    override fun onDestroy() {
        scope.cancel()
        super.onDestroy()
    }

    private fun refreshTile() {
        val tile = qsTile ?: return
        tile.state = when {
            !Settings.canDrawOverlays(this) -> Tile.STATE_UNAVAILABLE
            IslandEventBus.overlayRunning.value -> Tile.STATE_ACTIVE
            else -> Tile.STATE_INACTIVE
        }
        tile.updateTile()
    }
}
