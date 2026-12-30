package com.auraisland.dynamic.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.auraisland.dynamic.ui.components.GlassCard
import com.auraisland.dynamic.ui.components.StatusPill
import com.auraisland.dynamic.util.PermissionHelper

@Composable
fun PermissionsScreen() {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var snapshot by remember { mutableStateOf(PermissionHelper.snapshot(context)) }

    val runtimePermLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) {
        snapshot = PermissionHelper.snapshot(context)
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                snapshot = PermissionHelper.snapshot(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text(
                text = "Permission Manager",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground
            )
            Text(
                text = "AuraIsland only asks for permissions needed by the features you turn on. Nothing is ever enabled silently, and you can revoke any access anytime.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        item {
            PermissionCard(
                title = "Display Over Other Apps",
                tag = "REQUIRED",
                granted = snapshot.overlayGranted,
                reason = "Allows rendering the interactive Dynamic Island pill above the status bar area.",
                instruction = "Enable 'AuraIsland' under Appear on top / Display over other apps.",
                onAction = { context.startActivity(PermissionHelper.overlaySettingsIntent(context)) }
            )
        }

        item {
            PermissionCard(
                title = "Notification Access",
                tag = "REQUIRED",
                granted = snapshot.notificationListenerGranted,
                reason = "Reads active notifications and unlocks Android MediaSession playback data for Spotify, YouTube Music, Maps, Calls, Clock, and messaging apps.",
                instruction = "Toggle on 'AuraIsland Live Activities' inside Notification Access.",
                onAction = { context.startActivity(PermissionHelper.notificationListenerSettingsIntent()) }
            )
        }

        item {
            PermissionCard(
                title = "Post Notifications",
                tag = "RECOMMENDED",
                granted = snapshot.postNotificationsGranted,
                reason = "Required on Android 13+ so the foreground overlay service displays a quiet status notification with a quick Pause button.",
                instruction = "Grant Notifications in the prompt or app settings.",
                onAction = {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !snapshot.postNotificationsGranted) {
                        runtimePermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    } else {
                        context.startActivity(PermissionHelper.appDetailsSettingsIntent(context))
                    }
                }
            )
        }

        item {
            PermissionCard(
                title = "Bluetooth Devices (API 31+)",
                tag = "OPTIONAL",
                granted = snapshot.bluetoothConnectGranted,
                reason = "Displays the actual name of earbuds or speakers when they connect. Uses neverForLocation — no location access requested.",
                instruction = "Grant Nearby Devices only if you want device names shown.",
                onAction = {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !snapshot.bluetoothConnectGranted) {
                        runtimePermLauncher.launch(Manifest.permission.BLUETOOTH_CONNECT)
                    } else {
                        context.startActivity(PermissionHelper.appDetailsSettingsIntent(context))
                    }
                }
            )
        }

        item {
            PermissionCard(
                title = "Accessibility Gesture Actions",
                tag = "OPTIONAL",
                granted = snapshot.accessibilityGranted,
                reason = "Only needed if you bind a gesture to global Back, Recents, Lock Screen, Screenshot, or Notification Shade. AuraIsland sets canRetrieveWindowContent=false and never reads your screen.",
                instruction = "Optional: Enable 'AuraIsland Gesture Actions' in Accessibility settings.",
                onAction = { context.startActivity(PermissionHelper.accessibilitySettingsIntent()) }
            )
        }

        item {
            PermissionCard(
                title = "Battery Optimization Exemption",
                tag = "OPTIONAL",
                granted = snapshot.ignoringBatteryOptimizations,
                reason = "Prevents aggressive OEM task killers from terminating the overlay while idle. AuraIsland pauses animations automatically when your screen turns off.",
                instruction = "Select 'Unrestricted' for AuraIsland in Battery Optimization settings.",
                onAction = { context.startActivity(PermissionHelper.batteryOptimizationSettingsIntent()) }
            )
        }

        item { Spacer(Modifier.height(16.dp)) }
    }
}

@Composable
private fun PermissionCard(
    title: String,
    tag: String,
    granted: Boolean,
    reason: String,
    instruction: String,
    onAction: () -> Unit
) {
    GlassCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium)
                Text(
                    tag,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            StatusPill(label = if (granted) "GRANTED" else "OFF", active = granted)
        }
        Spacer(Modifier.height(8.dp))
        Text(
            text = reason,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurface
        )
        if (!granted) {
            Spacer(Modifier.height(4.dp))
            Text(
                text = instruction,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(Modifier.height(10.dp))
        if (granted) {
            OutlinedButton(
                onClick = onAction,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text("Manage / Revoke")
            }
        } else {
            Button(
                onClick = onAction,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text("Configure Permission")
            }
        }
    }
}
