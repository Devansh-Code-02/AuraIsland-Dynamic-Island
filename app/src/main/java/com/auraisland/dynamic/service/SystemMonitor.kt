package com.auraisland.dynamic.service

import android.Manifest
import android.annotation.SuppressLint
import android.app.KeyguardManager
import android.bluetooth.BluetoothDevice
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.hardware.camera2.CameraManager
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import android.os.BatteryManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import com.auraisland.dynamic.data.IslandEventBus
import com.auraisland.dynamic.engine.BatteryEvaluator
import com.auraisland.dynamic.engine.RawBatterySnapshot
import com.auraisland.dynamic.model.IslandActivity

/**
 * Monitors real Android hardware & system signals efficiently:
 * - Battery level, AC/USB/Wireless charging, full charge, low battery, and battery saver.
 * - Bluetooth ACL device connections/disconnections (respects BLUETOOTH_CONNECT on API 31+).
 * - Wi-Fi connectivity status via ConnectivityManager.NetworkCallback.
 * - Active camera availability indicator (privacy dot without requesting CAMERA permission).
 * - Screen ON/OFF and lock-screen privacy state.
 */
class SystemMonitor(private val context: Context) {

    private val handler = Handler(Looper.getMainLooper())
    private val batteryEvaluator = BatteryEvaluator()
    private val powerManager = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
    private val keyguardManager = context.getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager
    private val connectivityManager = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
    private val cameraManager = context.getSystemService(Context.CAMERA_SERVICE) as? CameraManager

    private var registered = false
    private var wifiCallbackRegistered = false
    private var cameraCallbackRegistered = false
    private var lastWifiConnected: Boolean? = null

    private val systemReceiver = object : BroadcastReceiver() {
        override fun onReceive(ctx: Context?, intent: Intent?) {
            when (intent?.action) {
                Intent.ACTION_BATTERY_CHANGED -> handleBatteryIntent(intent)
                PowerManager.ACTION_POWER_SAVE_MODE_CHANGED -> queryCurrentBattery()
                Intent.ACTION_SCREEN_OFF -> IslandEventBus.setScreenOn(false)
                Intent.ACTION_SCREEN_ON -> {
                    IslandEventBus.setScreenOn(true)
                    IslandEventBus.setDeviceLocked(keyguardManager?.isKeyguardLocked == true)
                }
                Intent.ACTION_USER_PRESENT -> IslandEventBus.setDeviceLocked(false)
                BluetoothDevice.ACTION_ACL_CONNECTED -> handleBluetooth(intent, connected = true)
                BluetoothDevice.ACTION_ACL_DISCONNECTED -> handleBluetooth(intent, connected = false)
            }
        }
    }

    private val wifiCallback = object : ConnectivityManager.NetworkCallback() {
        override fun onAvailable(network: Network) {
            if (lastWifiConnected == true) return
            lastWifiConnected = true
            IslandEventBus.upsertActivity(
                IslandActivity.DeviceStatus(
                    id = "device_wifi",
                    kind = IslandActivity.DeviceKind.WIFI,
                    title = "Wi-Fi Connected",
                    subtitle = "Network ready",
                    isConnected = true
                ),
                autoPeek = false
            )
        }

        override fun onLost(network: Network) {
            if (lastWifiConnected == false) return
            lastWifiConnected = false
            IslandEventBus.upsertActivity(
                IslandActivity.DeviceStatus(
                    id = "device_wifi",
                    kind = IslandActivity.DeviceKind.WIFI,
                    title = "Wi-Fi Disconnected",
                    subtitle = "No Wi-Fi network",
                    isConnected = false
                ),
                autoPeek = false
            )
        }
    }

    private val cameraCallback = object : CameraManager.AvailabilityCallback() {
        override fun onCameraUnavailable(cameraId: String) {
            IslandEventBus.upsertActivity(
                IslandActivity.DeviceStatus(
                    id = "device_camera_$cameraId",
                    kind = IslandActivity.DeviceKind.CAMERA,
                    title = "Camera Active",
                    subtitle = "In use by an app",
                    isConnected = true,
                    isOngoing = true
                ),
                autoPeek = false
            )
        }

        override fun onCameraAvailable(cameraId: String) {
            IslandEventBus.removeActivity("device_camera_$cameraId")
        }
    }

    fun start() {
        if (registered) return
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_BATTERY_CHANGED)
            addAction(PowerManager.ACTION_POWER_SAVE_MODE_CHANGED)
            addAction(Intent.ACTION_SCREEN_OFF)
            addAction(Intent.ACTION_SCREEN_ON)
            addAction(Intent.ACTION_USER_PRESENT)
            addAction(BluetoothDevice.ACTION_ACL_CONNECTED)
            addAction(BluetoothDevice.ACTION_ACL_DISCONNECTED)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            context.registerReceiver(systemReceiver, filter, Context.RECEIVER_NOT_EXPORTED)
        } else {
            @Suppress("UnspecifiedRegisterReceiverFlag")
            context.registerReceiver(systemReceiver, filter)
        }
        registered = true

        IslandEventBus.setDeviceLocked(keyguardManager?.isKeyguardLocked == true)
        IslandEventBus.setScreenOn(powerManager?.isInteractive != false)
        queryCurrentBattery()

        try {
            val request = NetworkRequest.Builder()
                .addTransportType(NetworkCapabilities.TRANSPORT_WIFI)
                .build()
            connectivityManager?.registerNetworkCallback(request, wifiCallback)
            wifiCallbackRegistered = true
        } catch (_: SecurityException) {
            // Skip silently if network state permission unavailable
        }

        try {
            cameraManager?.registerAvailabilityCallback(cameraCallback, handler)
            cameraCallbackRegistered = true
        } catch (_: Throwable) {
            // Some OEM devices restrict camera availability callbacks
        }
    }

    fun stop() {
        if (registered) {
            try {
                context.unregisterReceiver(systemReceiver)
            } catch (_: IllegalArgumentException) {
                // Already unregistered
            }
            registered = false
        }
        if (wifiCallbackRegistered) {
            try {
                connectivityManager?.unregisterNetworkCallback(wifiCallback)
            } catch (_: Exception) {
                // Safe teardown
            }
            wifiCallbackRegistered = false
        }
        if (cameraCallbackRegistered) {
            try {
                cameraManager?.unregisterAvailabilityCallback(cameraCallback)
            } catch (_: Exception) {
                // Safe teardown
            }
            cameraCallbackRegistered = false
        }
        batteryEvaluator.reset()
    }

    private fun queryCurrentBattery() {
        val intent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED)) ?: return
        handleBatteryIntent(intent)
    }

    private fun handleBatteryIntent(intent: Intent) {
        val level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
        val scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, 100)
        val status = intent.getIntExtra(BatteryManager.EXTRA_STATUS, BatteryManager.BATTERY_STATUS_UNKNOWN)
        val plugged = intent.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0)
        val isCharging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
            status == BatteryManager.BATTERY_STATUS_FULL ||
            plugged != 0
        val isFull = status == BatteryManager.BATTERY_STATUS_FULL

        val snapshot = RawBatterySnapshot(
            level = level.coerceAtLeast(0),
            scale = scale.coerceAtLeast(1),
            isCharging = isCharging,
            isFull = isFull,
            pluggedType = plugged,
            isPowerSaveMode = powerManager?.isPowerSaveMode == true
        )

        val alert = batteryEvaluator.evaluate(snapshot) ?: return
        IslandEventBus.upsertActivity(alert, autoPeek = true)
    }

    @SuppressLint("MissingPermission")
    private fun handleBluetooth(intent: Intent, connected: Boolean) {
        val hasPerm = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            context.checkSelfPermission(Manifest.permission.BLUETOOTH_CONNECT) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }

        val deviceName = if (hasPerm) {
            val device: BluetoothDevice? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE, BluetoothDevice::class.java)
            } else {
                @Suppress("DEPRECATION")
                intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE)
            }
            device?.name ?: "Bluetooth Device"
        } else {
            "Bluetooth Device"
        }

        IslandEventBus.upsertActivity(
            IslandActivity.DeviceStatus(
                id = "device_bt_$deviceName",
                kind = IslandActivity.DeviceKind.BLUETOOTH,
                title = deviceName,
                subtitle = if (connected) "Connected" else "Disconnected",
                isConnected = connected
            ),
            autoPeek = true
        )
    }
}
