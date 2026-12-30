package com.auraisland.dynamic.engine

import com.auraisland.dynamic.model.IslandActivity

/**
 * Snapshot of real Android BatteryManager values.
 * Deliberately excludes fabricated charging wattage or unverified battery health estimates.
 */
data class RawBatterySnapshot(
    val level: Int,
    val scale: Int,
    val isCharging: Boolean,
    val isFull: Boolean,
    val pluggedType: Int, // 1=AC, 2=USB, 4=WIRELESS, 8=DOCK, 0=NONE
    val isPowerSaveMode: Boolean
) {
    val percent: Int
        get() = if (scale > 0) ((level * 100f) / scale).toInt().coerceIn(0, 100) else 0

    val source: IslandActivity.ChargingSource
        get() = when (pluggedType) {
            1 -> IslandActivity.ChargingSource.AC
            2 -> IslandActivity.ChargingSource.USB
            4 -> IslandActivity.ChargingSource.WIRELESS
            8 -> IslandActivity.ChargingSource.DOCK
            else -> IslandActivity.ChargingSource.NONE
        }
}

/**
 * Detects meaningful battery state transitions (charging started/stopped, full, low <= 15%,
 * battery saver toggled) so the Dynamic Island animates cleanly without spamming alerts.
 */
class BatteryEvaluator(
    private val lowBatteryThreshold: Int = 15,
    private val criticalBatteryThreshold: Int = 5
) {
    private var previous: RawBatterySnapshot? = null
    private var lastLowAlertLevel: Int = 101
    private var fullAlertShown: Boolean = false

    fun evaluate(current: RawBatterySnapshot, nowMs: Long = System.currentTimeMillis()): IslandActivity.Battery? {
        val prev = previous
        previous = current

        val chargingStarted = (prev == null && current.isCharging) || (prev != null && !prev.isCharging && current.isCharging)
        val chargingStopped = prev != null && prev.isCharging && !current.isCharging
        val saverChanged = prev != null && !prev.isPowerSaveMode && current.isPowerSaveMode

        if (current.percent > lowBatteryThreshold) {
            lastLowAlertLevel = 101
        }
        if (!current.isFull && current.percent < 99) {
            fullAlertShown = false
        }

        val state: IslandActivity.BatteryAlertState
        val label: String
        val ongoing: Boolean

        when {
            current.isCharging && (current.isFull || current.percent >= 100) && !fullAlertShown -> {
                fullAlertShown = true
                state = IslandActivity.BatteryAlertState.FULL
                label = "Fully Charged"
                ongoing = false
            }
            chargingStarted -> {
                state = IslandActivity.BatteryAlertState.CHARGING
                label = when (current.source) {
                    IslandActivity.ChargingSource.WIRELESS -> "Wireless Charging"
                    IslandActivity.ChargingSource.AC -> "Charging (AC)"
                    IslandActivity.ChargingSource.USB -> "Charging (USB)"
                    IslandActivity.ChargingSource.DOCK -> "Charging (Dock)"
                    IslandActivity.ChargingSource.NONE -> "Charging"
                }
                ongoing = false
            }
            chargingStopped -> {
                state = IslandActivity.BatteryAlertState.UNPLUGGED
                label = "Charger Disconnected"
                ongoing = false
            }
            saverChanged -> {
                state = IslandActivity.BatteryAlertState.BATTERY_SAVER
                label = "Battery Saver On"
                ongoing = false
            }
            !current.isCharging && current.percent <= criticalBatteryThreshold && lastLowAlertLevel > criticalBatteryThreshold -> {
                lastLowAlertLevel = current.percent
                state = IslandActivity.BatteryAlertState.LOW_BATTERY
                label = "Critical Battery"
                ongoing = false
            }
            !current.isCharging && current.percent <= lowBatteryThreshold && lastLowAlertLevel > lowBatteryThreshold -> {
                lastLowAlertLevel = current.percent
                state = IslandActivity.BatteryAlertState.LOW_BATTERY
                label = "Low Battery"
                ongoing = false
            }
            else -> return null
        }

        return IslandActivity.Battery(
            percent = current.percent,
            state = state,
            chargingSource = current.source,
            isBatterySaver = current.isPowerSaveMode,
            statusLabel = label,
            timestampMs = nowMs,
            isOngoing = ongoing
        )
    }

    fun reset() {
        previous = null
        lastLowAlertLevel = 101
        fullAlertShown = false
    }
}
