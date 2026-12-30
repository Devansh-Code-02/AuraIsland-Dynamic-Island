package com.auraisland.dynamic.service

import android.accessibilityservice.AccessibilityService
import android.app.Notification
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.graphics.PixelFormat
import android.os.Build
import android.provider.Settings
import android.view.Gravity
import android.view.WindowInsets
import android.view.WindowManager
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.core.app.NotificationCompat
import androidx.lifecycle.LifecycleService
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.lifecycle.setViewTreeViewModelStoreOwner
import androidx.savedstate.SavedStateRegistry
import androidx.savedstate.SavedStateRegistryController
import androidx.savedstate.SavedStateRegistryOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import com.auraisland.dynamic.AuraIslandApp
import com.auraisland.dynamic.MainActivity
import com.auraisland.dynamic.R
import com.auraisland.dynamic.data.IslandCommand
import com.auraisland.dynamic.data.IslandEventBus
import com.auraisland.dynamic.engine.IslandGeometryEngine
import com.auraisland.dynamic.model.GestureAction
import com.auraisland.dynamic.model.IslandExpansionState
import com.auraisland.dynamic.model.IslandSettings
import com.auraisland.dynamic.ui.island.DynamicIslandView
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * Foreground overlay service that hosts the real floating Jetpack Compose Dynamic Island
 * inside a [WindowManager] `TYPE_APPLICATION_OVERLAY` window, adapting seamlessly to
 * screen sizes, DisplayCutouts, portrait/landscape orientations, and system power states.
 */
class IslandOverlayService : LifecycleService(), SavedStateRegistryOwner, ViewModelStoreOwner {

    private val savedStateRegistryController = SavedStateRegistryController.create(this)
    private val serviceViewModelStore = ViewModelStore()
    private val geometryEngine = IslandGeometryEngine()

    private lateinit var windowManager: WindowManager
    private lateinit var systemMonitor: SystemMonitor
    private var overlayView: ComposeView? = null
    private var layoutParams: WindowManager.LayoutParams? = null
    private var currentSettings: IslandSettings = IslandSettings()

    override val savedStateRegistry: SavedStateRegistry
        get() = savedStateRegistryController.savedStateRegistry

    override val viewModelStore: ViewModelStore
        get() = serviceViewModelStore

    override fun onCreate() {
        savedStateRegistryController.performRestore(null)
        super.onCreate()

        if (!Settings.canDrawOverlays(this)) {
            stopSelf()
            return
        }

        windowManager = getSystemService(Context.WINDOW_SERVICE) as WindowManager
        systemMonitor = SystemMonitor(this)
        systemMonitor.start()

        startForeground(NOTIFICATION_ID, buildForegroundNotification())
        IslandEventBus.setOverlayRunning(true)

        val app = application as AuraIslandApp
        lifecycleScope.launch {
            app.settingsRepository.settingsFlow.collectLatest { settings ->
                currentSettings = settings
                IslandEventBus.updateSettings(settings)
                if (!settings.masterEnabled) {
                    stopSelf()
                } else {
                    updateWindowGeometry(settings, IslandEventBus.expansionState.value)
                }
            }
        }

        lifecycleScope.launch {
            IslandEventBus.expansionState.collectLatest { expansion ->
                updateWindowGeometry(currentSettings, expansion)
            }
        }

        lifecycleScope.launch {
            IslandEventBus.commands.collectLatest { cmd ->
                handleOverlayCommand(cmd)
            }
        }

        // Lightweight expiry sweeper: sleeps longer when screen is off to save battery
        lifecycleScope.launch {
            while (isActive) {
                if (IslandEventBus.isScreenOn.value) {
                    IslandEventBus.pruneExpired()
                    delay(1_500L)
                } else {
                    delay(10_000L)
                }
            }
        }

        attachOverlay()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        super.onStartCommand(intent, flags, startId)
        if (intent?.action == ACTION_STOP) {
            lifecycleScope.launch {
                (application as AuraIslandApp).settingsRepository.update { it.copy(masterEnabled = false) }
                stopSelf()
            }
            return START_NOT_STICKY
        }
        return START_STICKY
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        updateWindowGeometry(currentSettings, IslandEventBus.expansionState.value)
    }

    override fun onDestroy() {
        detachOverlay()
        if (::systemMonitor.isInitialized) {
            systemMonitor.stop()
        }
        IslandEventBus.setOverlayRunning(false)
        serviceViewModelStore.clear()
        super.onDestroy()
    }

    private fun attachOverlay() {
        if (overlayView != null) return

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                layoutInDisplayCutoutMode =
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                        WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
                    } else {
                        WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
                    }
            }
        }
        layoutParams = params

        val view = ComposeView(this).apply {
            setViewTreeLifecycleOwner(this@IslandOverlayService)
            setViewTreeSavedStateRegistryOwner(this@IslandOverlayService)
            setViewTreeViewModelStoreOwner(this@IslandOverlayService)
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
            setContent {
                val settings by (application as AuraIslandApp).settingsRepository.settingsFlow
                    .collectAsState(initial = currentSettings)
                val activity by IslandEventBus.activeActivity.collectAsState()
                val allActivities by IslandEventBus.allActivities.collectAsState()
                val palette by IslandEventBus.activePalette.collectAsState()
                val expansion by IslandEventBus.expansionState.collectAsState()
                val screenOn by IslandEventBus.isScreenOn.collectAsState()
                val repositionMode by IslandEventBus.repositionMode.collectAsState()

                if (screenOn) {
                    val metrics = computeDisplayMetrics()
                    val bounds = geometryEngine.computeBounds(
                        settings = settings,
                        expansionState = expansion,
                        screenWidthDp = metrics.widthDp,
                        screenHeightDp = metrics.heightDp,
                        isLandscape = metrics.isLandscape,
                        cutoutTopDp = metrics.cutoutTopDp,
                        cutoutCenterOffsetXDp = metrics.cutoutOffsetXDp,
                        statusBarHeightDp = metrics.statusBarHeightDp
                    )
                    if (bounds.visible) {
                        DynamicIslandView(
                            activity = activity,
                            allActivities = allActivities,
                            palette = palette,
                            settings = settings,
                            expansionState = expansion,
                            bounds = bounds,
                            artwork = IslandEventBus.getBitmap(activity?.id),
                            isInteractive = true,
                            isRepositionMode = repositionMode,
                            onDragDelta = { dxPx, dyPx ->
                                applyLiveDragDelta(dxPx, dyPx, bounds.widthDp, bounds.heightDp)
                            },
                            onDragEnd = {
                                persistDraggedPosition(bounds.widthDp, bounds.heightDp)
                            },
                            onFinishReposition = {
                                persistDraggedPosition(bounds.widthDp, bounds.heightDp)
                                IslandEventBus.setRepositionMode(false)
                            },
                            onGestureAction = { action -> executeGestureAction(action) },
                            onCommand = { cmd -> IslandEventBus.emitCommand(cmd) }
                        )
                    }
                }
            }
        }

        overlayView = view
        try {
            windowManager.addView(view, params)
            updateWindowGeometry(currentSettings, IslandEventBus.expansionState.value)
        } catch (_: Throwable) {
            stopSelf()
        }
    }

    private fun applyLiveDragDelta(dxPx: Float, dyPx: Float, pillWidthDp: Float, pillHeightDp: Float) {
        val view = overlayView ?: return
        val params = layoutParams ?: return
        val metrics = computeDisplayMetrics()
        val density = resources.displayMetrics.density
        val padPx = (10f * density)
        val maxXPx = (((metrics.widthDp - pillWidthDp) / 2f) * density).coerceAtLeast(0f).toInt()
        val minYPx = (-padPx).toInt()
        val maxYPx = ((metrics.heightDp - pillHeightDp) * density - padPx).coerceAtLeast(0f).toInt()

        params.x = (params.x + dxPx.toInt()).coerceIn(-maxXPx, maxXPx)
        params.y = (params.y + dyPx.toInt()).coerceIn(minYPx, maxYPx)
        try {
            windowManager.updateViewLayout(view, params)
        } catch (_: IllegalArgumentException) {
            // View not currently attached
        }
    }

    private fun persistDraggedPosition(pillWidthDp: Float, pillHeightDp: Float) {
        val params = layoutParams ?: return
        val metrics = computeDisplayMetrics()
        val density = resources.displayMetrics.density.coerceAtLeast(1f)
        val padDp = 10f
        val (xFrac, yFrac) = geometryEngine.fractionsFromOffset(
            horizontalOffsetDp = params.x / density,
            topMarginDp = (params.y / density) + padDp,
            pillWidthDp = pillWidthDp,
            pillHeightDp = pillHeightDp,
            screenWidthDp = metrics.widthDp,
            screenHeightDp = metrics.heightDp
        )
        val app = application as AuraIslandApp
        lifecycleScope.launch {
            app.settingsRepository.update {
                it.copy(
                    freePositionEnabled = true,
                    positionXFraction = xFrac,
                    positionYFraction = yFrac,
                    offsetXDp = 0f
                )
            }
        }
    }

    private fun detachOverlay() {
        overlayView?.let { view ->
            try {
                windowManager.removeView(view)
            } catch (_: Throwable) {
                // Already detached
            }
        }
        overlayView = null
        layoutParams = null
    }

    private fun updateWindowGeometry(settings: IslandSettings, expansion: IslandExpansionState) {
        val view = overlayView ?: return
        val params = layoutParams ?: return
        val metrics = computeDisplayMetrics()
        val bounds = geometryEngine.computeBounds(
            settings = settings,
            expansionState = expansion,
            screenWidthDp = metrics.widthDp,
            screenHeightDp = metrics.heightDp,
            isLandscape = metrics.isLandscape,
            cutoutTopDp = metrics.cutoutTopDp,
            cutoutCenterOffsetXDp = metrics.cutoutOffsetXDp,
            statusBarHeightDp = metrics.statusBarHeightDp
        )
        val density = resources.displayMetrics.density
        val padPx = (10f * density).toInt()
        params.x = (bounds.horizontalOffsetDp * density).toInt()
        params.y = (bounds.topMarginDp * density).toInt() - padPx
        params.width = WindowManager.LayoutParams.WRAP_CONTENT
        params.height = WindowManager.LayoutParams.WRAP_CONTENT
        try {
            windowManager.updateViewLayout(view, params)
        } catch (_: IllegalArgumentException) {
            // View not currently attached
        }
    }

    private fun executeGestureAction(action: GestureAction) {
        val current = IslandEventBus.expansionState.value
        val active = IslandEventBus.activeActivity.value
        when (action) {
            GestureAction.EXPAND_TOGGLE -> {
                val next = if (current == IslandExpansionState.COMPACT) IslandExpansionState.EXPANDED else IslandExpansionState.COMPACT
                IslandEventBus.setExpansionState(next)
            }
            GestureAction.OPEN_FULL -> IslandEventBus.setExpansionState(
                if (current == IslandExpansionState.COMPACT) IslandExpansionState.EXPANDED else IslandExpansionState.FULL
            )
            GestureAction.COLLAPSE -> IslandEventBus.setExpansionState(IslandExpansionState.COMPACT)
            GestureAction.NEXT_ACTIVITY -> IslandEventBus.cycleSelection(+1)
            GestureAction.PREV_ACTIVITY -> IslandEventBus.cycleSelection(-1)
            GestureAction.OPEN_SOURCE_APP -> active?.let { IslandEventBus.emitCommand(IslandCommand.OpenActivity(it)) }
            GestureAction.PLAY_PAUSE_MEDIA -> IslandEventBus.emitCommand(IslandCommand.MediaPlayPause)
            GestureAction.DISMISS_ACTIVITY -> active?.let { IslandEventBus.emitCommand(IslandCommand.DismissActivity(it.id)) }
            GestureAction.GLOBAL_BACK -> IslandAccessibilityService.perform(AccessibilityService.GLOBAL_ACTION_BACK)
            GestureAction.GLOBAL_NOTIFICATIONS -> IslandAccessibilityService.perform(AccessibilityService.GLOBAL_ACTION_NOTIFICATIONS)
            GestureAction.GLOBAL_RECENTS -> IslandAccessibilityService.perform(AccessibilityService.GLOBAL_ACTION_RECENTS)
            GestureAction.GLOBAL_LOCK -> {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    IslandAccessibilityService.perform(AccessibilityService.GLOBAL_ACTION_LOCK_SCREEN)
                }
            }
            GestureAction.GLOBAL_SCREENSHOT -> {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    IslandAccessibilityService.perform(AccessibilityService.GLOBAL_ACTION_TAKE_SCREENSHOT)
                }
            }
            GestureAction.NONE -> Unit
        }
    }

    private fun handleOverlayCommand(command: IslandCommand) {
        when (command) {
            is IslandCommand.CycleActivity -> IslandEventBus.cycleSelection(command.step)
            is IslandCommand.ToggleExpand -> executeGestureAction(GestureAction.EXPAND_TOGGLE)
            is IslandCommand.OpenFull -> executeGestureAction(GestureAction.OPEN_FULL)
            is IslandCommand.Collapse -> executeGestureAction(GestureAction.COLLAPSE)
            is IslandCommand.GlobalAction -> IslandAccessibilityService.perform(command.actionId)
            else -> Unit
        }
    }

    private data class DisplayInfoDp(
        val widthDp: Float,
        val heightDp: Float,
        val isLandscape: Boolean,
        val cutoutTopDp: Float,
        val cutoutOffsetXDp: Float,
        val statusBarHeightDp: Float
    )

    private fun computeDisplayMetrics(): DisplayInfoDp {
        val dm = resources.displayMetrics
        val density = dm.density.coerceAtLeast(1f)
        val widthPx: Int
        val heightPx: Int
        var cutoutTopPx = 0
        var cutoutOffsetXPx = 0f
        var statusBarPx = (24f * density).toInt()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val metrics = windowManager.currentWindowMetrics
            widthPx = metrics.bounds.width()
            heightPx = metrics.bounds.height()
            val insets = metrics.windowInsets
            val cutout = insets.displayCutout
            if (cutout != null) {
                cutoutTopPx = cutout.safeInsetTop
                val topRect = cutout.boundingRectTop
                if (!topRect.isEmpty) {
                    cutoutOffsetXPx = topRect.exactCenterX() - (widthPx / 2f)
                }
            }
            statusBarPx = insets.getInsetsIgnoringVisibility(WindowInsets.Type.statusBars()).top
        } else {
            widthPx = dm.widthPixels
            heightPx = dm.heightPixels
            val resId = resources.getIdentifier("status_bar_height", "dimen", "android")
            if (resId > 0) statusBarPx = resources.getDimensionPixelSize(resId)
        }

        return DisplayInfoDp(
            widthDp = widthPx / density,
            heightDp = heightPx / density,
            isLandscape = resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE,
            cutoutTopDp = cutoutTopPx / density,
            cutoutOffsetXDp = cutoutOffsetXPx / density,
            statusBarHeightDp = statusBarPx / density
        )
    }

    private fun buildForegroundNotification(): Notification {
        val openAppIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val pauseIntent = PendingIntent.getService(
            this,
            1,
            Intent(this, IslandOverlayService::class.java).setAction(ACTION_STOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        return NotificationCompat.Builder(this, AuraIslandApp.CHANNEL_OVERLAY)
            .setSmallIcon(R.drawable.ic_stat_island)
            .setContentTitle(getString(R.string.overlay_notif_title))
            .setContentText(getString(R.string.overlay_notif_text))
            .setContentIntent(openAppIntent)
            .setOngoing(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .addAction(0, getString(R.string.overlay_notif_pause), pauseIntent)
            .build()
    }

    companion object {
        const val NOTIFICATION_ID = 4107
        const val ACTION_STOP = "com.auraisland.dynamic.ACTION_STOP_OVERLAY"

        fun start(context: Context) {
            if (!Settings.canDrawOverlays(context)) return
            val intent = Intent(context, IslandOverlayService::class.java)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }

        fun stop(context: Context) {
            context.stopService(Intent(context, IslandOverlayService::class.java))
        }
    }
}
