package com.auraisland.dynamic.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.provider.Settings
import com.auraisland.dynamic.AuraIslandApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * Restores the Dynamic Island overlay after reboot or app update ONLY if the user
 * had previously enabled the master switch and overlay permission remains granted.
 */
class BootCompletedReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action ?: return
        if (action != Intent.ACTION_BOOT_COMPLETED && action != Intent.ACTION_MY_PACKAGE_REPLACED) return
        if (!Settings.canDrawOverlays(context)) return

        val pendingResult = goAsync()
        val app = context.applicationContext as? AuraIslandApp
        if (app == null) {
            pendingResult.finish()
            return
        }
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val settings = app.settingsRepository.settingsFlow.first()
                if (settings.masterEnabled) {
                    IslandOverlayService.start(context)
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}
