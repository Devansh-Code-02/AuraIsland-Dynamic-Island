package com.auraisland.dynamic.data

import android.app.PendingIntent
import android.graphics.Bitmap
import com.auraisland.dynamic.engine.ActivityPriorityEngine
import com.auraisland.dynamic.engine.DynamicThemeEngine
import com.auraisland.dynamic.engine.PrivacyFilter
import com.auraisland.dynamic.model.ExtractedPalette
import com.auraisland.dynamic.model.IslandActivity
import com.auraisland.dynamic.model.IslandExpansionState
import com.auraisland.dynamic.model.IslandSettings
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.concurrent.ConcurrentHashMap

/**
 * Actions dispatched from the Dynamic Island overlay or preview UI to the real Android services.
 */
sealed class IslandCommand {
    data object MediaPlayPause : IslandCommand()
    data object MediaNext : IslandCommand()
    data object MediaPrevious : IslandCommand()
    data class MediaSeek(val positionMs: Long) : IslandCommand()
    data class AnswerCall(val notificationKey: String?) : IslandCommand()
    data class DeclineCall(val notificationKey: String?) : IslandCommand()
    data class OpenActivity(val activity: IslandActivity) : IslandCommand()
    data class DismissActivity(val activityId: String) : IslandCommand()
    data class SendReply(val notificationKey: String, val text: String) : IslandCommand()
    data class CycleActivity(val step: Int) : IslandCommand()
    data object ToggleExpand : IslandCommand()
    data object OpenFull : IslandCommand()
    data object Collapse : IslandCommand()
    data class GlobalAction(val actionId: Int) : IslandCommand()
}

data class NotificationActionBundle(
    val contentIntent: PendingIntent? = null,
    val answerAction: android.app.Notification.Action? = null,
    val declineAction: android.app.Notification.Action? = null,
    val replyAction: android.app.Notification.Action? = null
)

/**
 * Process-wide reactive coordinator shared between NotificationListenerService,
 * MediaSessionController, SystemMonitor, IslandOverlayService, and Jetpack Compose screens.
 */
object IslandEventBus {
    val priorityEngine = ActivityPriorityEngine()
    val themeEngine = DynamicThemeEngine()
    val privacyFilter = PrivacyFilter()

    private val rawActivities = ConcurrentHashMap<String, IslandActivity>()
    val bitmaps = ConcurrentHashMap<String, Bitmap>()
    val notificationActions = ConcurrentHashMap<String, NotificationActionBundle>()

    private val _allActivities = MutableStateFlow<List<IslandActivity>>(emptyList())
    val allActivities: StateFlow<List<IslandActivity>> = _allActivities.asStateFlow()

    private val _activeActivity = MutableStateFlow<IslandActivity?>(null)
    val activeActivity: StateFlow<IslandActivity?> = _activeActivity.asStateFlow()

    private val _activePalette = MutableStateFlow<ExtractedPalette>(
        themeEngine.resolvePalette(null, IslandSettings())
    )
    val activePalette: StateFlow<ExtractedPalette> = _activePalette.asStateFlow()

    private val _expansionState = MutableStateFlow(IslandExpansionState.COMPACT)
    val expansionState: StateFlow<IslandExpansionState> = _expansionState.asStateFlow()

    private val _isDeviceLocked = MutableStateFlow(false)
    val isDeviceLocked: StateFlow<Boolean> = _isDeviceLocked.asStateFlow()

    private val _isScreenOn = MutableStateFlow(true)
    val isScreenOn: StateFlow<Boolean> = _isScreenOn.asStateFlow()

    private val _listenerConnected = MutableStateFlow(false)
    val listenerConnected: StateFlow<Boolean> = _listenerConnected.asStateFlow()

    private val _overlayRunning = MutableStateFlow(false)
    val overlayRunning: StateFlow<Boolean> = _overlayRunning.asStateFlow()

    private val _repositionMode = MutableStateFlow(false)
    val repositionMode: StateFlow<Boolean> = _repositionMode.asStateFlow()

    private val _commands = MutableSharedFlow<IslandCommand>(extraBufferCapacity = 32)
    val commands: SharedFlow<IslandCommand> = _commands.asSharedFlow()

    @Volatile
    private var currentSettings: IslandSettings = IslandSettings()

    @Volatile
    private var selectedActivityId: String? = null

    fun updateSettings(settings: IslandSettings) {
        currentSettings = settings
        recomputeState()
    }

    fun setDeviceLocked(locked: Boolean) {
        if (_isDeviceLocked.value != locked) {
            _isDeviceLocked.value = locked
            recomputeState()
        }
    }

    fun setScreenOn(on: Boolean) {
        _isScreenOn.value = on
    }

    fun setListenerConnected(connected: Boolean) {
        _listenerConnected.value = connected
    }

    fun setOverlayRunning(running: Boolean) {
        _overlayRunning.value = running
    }

    fun setRepositionMode(enabled: Boolean) {
        _repositionMode.value = enabled
        if (enabled && _expansionState.value == IslandExpansionState.HIDDEN) {
            _expansionState.value = IslandExpansionState.COMPACT
        }
    }

    fun setExpansionState(state: IslandExpansionState) {
        _expansionState.value = state
    }

    fun emitCommand(command: IslandCommand) {
        _commands.tryEmit(command)
    }

    fun upsertActivity(
        activity: IslandActivity,
        artworkOrAvatar: Bitmap? = null,
        actions: NotificationActionBundle? = null,
        autoPeek: Boolean = false
    ) {
        if (privacyFilter.shouldBlockPackage(activity.packageName, currentSettings)) return
        if (!isCategoryEnabled(activity, currentSettings)) return

        rawActivities[activity.id] = activity
        if (artworkOrAvatar != null) {
            bitmaps[activity.id] = artworkOrAvatar
        }
        if (actions != null && activity.notificationKey != null) {
            notificationActions[activity.notificationKey!!] = actions
        }

        recomputeState()

        if (autoPeek && _activeActivity.value?.id == activity.id &&
            _expansionState.value != IslandExpansionState.FULL
        ) {
            _expansionState.value = IslandExpansionState.EXPANDED
        }
    }

    fun removeActivity(id: String) {
        val removed = rawActivities.remove(id)
        bitmaps.remove(id)
        removed?.notificationKey?.let { key ->
            if (rawActivities.values.none { it.notificationKey == key }) {
                notificationActions.remove(key)
            }
        }
        if (selectedActivityId == id) {
            selectedActivityId = null
        }
        recomputeState()
    }

    fun removeByNotificationKey(notificationKey: String) {
        val toRemove = rawActivities.values
            .filter { it.notificationKey == notificationKey }
            .map { it.id }
        toRemove.forEach { id ->
            rawActivities.remove(id)
            bitmaps.remove(id)
            if (selectedActivityId == id) selectedActivityId = null
        }
        notificationActions.remove(notificationKey)
        recomputeState()
    }

    fun removeByPrefix(prefix: String) {
        val toRemove = rawActivities.keys.filter { it.startsWith(prefix) }
        toRemove.forEach { removeActivity(it) }
    }

    fun clearAll() {
        rawActivities.clear()
        bitmaps.clear()
        notificationActions.clear()
        selectedActivityId = null
        recomputeState()
    }

    fun cycleSelection(step: Int) {
        val next = priorityEngine.cycleSelection(_allActivities.value, selectedActivityId ?: _activeActivity.value?.id, step)
        selectedActivityId = next?.id
        recomputeState()
    }

    fun pruneExpired(nowMs: Long = System.currentTimeMillis()) {
        val notifTtl = currentSettings.notificationAutoDismissSec.coerceIn(2, 60) * 1000L
        val batteryTtl = currentSettings.batteryAlertAutoDismissSec.coerceIn(2, 60) * 1000L
        val keep = priorityEngine.pruneExpired(
            activities = rawActivities.values.toList(),
            nowMs = nowMs,
            notificationTtlMs = notifTtl,
            batteryTtlMs = batteryTtl
        ).mapTo(HashSet()) { it.id }

        var changed = false
        val iterator = rawActivities.keys.iterator()
        while (iterator.hasNext()) {
            val key = iterator.next()
            if (key !in keep) {
                val removed = rawActivities.remove(key)
                bitmaps.remove(key)
                removed?.notificationKey?.let { nKey ->
                    if (rawActivities.values.none { it.notificationKey == nKey }) {
                        notificationActions.remove(nKey)
                    }
                }
                if (selectedActivityId == key) selectedActivityId = null
                changed = true
            }
        }
        if (changed) {
            recomputeState()
            if (_activeActivity.value == null && _expansionState.value != IslandExpansionState.COMPACT) {
                _expansionState.value = IslandExpansionState.COMPACT
            }
        }
    }

    fun getBitmap(activityId: String?): Bitmap? = if (activityId == null) null else bitmaps[activityId]

    private fun recomputeState() {
        val filtered = rawActivities.values
            .filter { !privacyFilter.shouldBlockPackage(it.packageName, currentSettings) }
            .filter { isCategoryEnabled(it, currentSettings) }
            .map { privacyFilter.redact(it, currentSettings, _isDeviceLocked.value) }

        val sorted = priorityEngine.sort(filtered, currentSettings.priorityOrder)
        _allActivities.value = sorted

        val active = priorityEngine.selectActive(sorted, selectedActivityId)
        _activeActivity.value = active
        _activePalette.value = themeEngine.resolvePalette(active, currentSettings)

        if (active == null && !currentSettings.alwaysOnCompact) {
            _expansionState.value = IslandExpansionState.HIDDEN
        } else if (active != null && _expansionState.value == IslandExpansionState.HIDDEN) {
            _expansionState.value = IslandExpansionState.COMPACT
        }
    }

    private fun isCategoryEnabled(activity: IslandActivity, s: IslandSettings): Boolean = when (activity) {
        is IslandActivity.Music -> s.enableMedia
        is IslandActivity.Call -> s.enableCalls
        is IslandActivity.Navigation -> s.enableNavigation
        is IslandActivity.Timer -> s.enableTimers
        is IslandActivity.Battery -> s.enableBattery
        is IslandActivity.DeviceStatus -> when (activity.kind) {
            IslandActivity.DeviceKind.BLUETOOTH -> s.enableBluetooth
            IslandActivity.DeviceKind.WIFI -> s.enableWifi
            IslandActivity.DeviceKind.CAMERA -> s.enableCameraIndicator
        }
        is IslandActivity.Download -> s.enableDownloads
        is IslandActivity.Notification -> s.enableNotifications
    }
}
