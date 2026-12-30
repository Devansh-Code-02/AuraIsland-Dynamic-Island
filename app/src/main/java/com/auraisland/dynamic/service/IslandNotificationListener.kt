package com.auraisland.dynamic.service

import android.app.Notification
import android.content.ComponentName
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.graphics.drawable.Icon
import android.os.Build
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import com.auraisland.dynamic.AuraIslandApp
import com.auraisland.dynamic.data.IslandCommand
import com.auraisland.dynamic.data.IslandEventBus
import com.auraisland.dynamic.data.NotificationActionBundle
import com.auraisland.dynamic.engine.NotificationParser
import com.auraisland.dynamic.engine.RawNotification
import com.auraisland.dynamic.model.IslandActivity
import com.auraisland.dynamic.model.NotificationHistoryEntry
import com.auraisland.dynamic.model.SupportedApps
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

/**
 * Core Android NotificationListenerService that feeds real-time notifications, calls,
 * navigation updates, timers, downloads, and media sessions into the Dynamic Island.
 */
class IslandNotificationListener : NotificationListenerService() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val parser = NotificationParser()
    private lateinit var mediaController: MediaSessionController

    override fun onCreate() {
        super.onCreate()
        mediaController = MediaSessionController(this)
        scope.launch {
            IslandEventBus.commands.collectLatest { command ->
                handleCommand(command)
            }
        }
    }

    override fun onListenerConnected() {
        super.onListenerConnected()
        IslandEventBus.setListenerConnected(true)
        mediaController.start(ComponentName(this, IslandNotificationListener::class.java))
        // Hydrate currently active notifications (calls, navigation, timers, downloads)
        try {
            activeNotifications?.forEach { sbn ->
                processNotification(sbn, autoPeek = false)
            }
        } catch (_: SecurityException) {
            // Ignored if revoked mid-call
        }
    }

    override fun onListenerDisconnected() {
        super.onListenerDisconnected()
        IslandEventBus.setListenerConnected(false)
        mediaController.stop()
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        super.onNotificationPosted(sbn)
        sbn ?: return
        processNotification(sbn, autoPeek = true)
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification?) {
        super.onNotificationRemoved(sbn)
        sbn ?: return
        IslandEventBus.removeByNotificationKey(sbn.key)
        mediaController.refresh()
    }

    override fun onDestroy() {
        mediaController.stop()
        scope.cancel()
        super.onDestroy()
    }

    private fun processNotification(sbn: StatusBarNotification, autoPeek: Boolean) {
        if (sbn.packageName == packageName) return
        val n = sbn.notification ?: return
        val extras = n.extras ?: return

        val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString().orEmpty()
        val text = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString().orEmpty()
        val subText = extras.getCharSequence(Notification.EXTRA_SUB_TEXT)?.toString().orEmpty()
        val bigText = extras.getCharSequence(Notification.EXTRA_BIG_TEXT)?.toString().orEmpty()
        val progress = extras.getInt(Notification.EXTRA_PROGRESS, 0)
        val maxProgress = extras.getInt(Notification.EXTRA_PROGRESS_MAX, 0)
        val indeterminate = extras.getBoolean(Notification.EXTRA_PROGRESS_INDETERMINATE, false)
        val template = extras.getString(Notification.EXTRA_TEMPLATE).orEmpty()
        val showChronometer = extras.getBoolean(Notification.EXTRA_SHOW_CHRONOMETER, false)
        val chronometerCountDown = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            extras.getBoolean(Notification.EXTRA_CHRONOMETER_COUNT_DOWN, false)
        } else {
            false
        }

        val actions = n.actions.orEmpty()
        val replyAction = actions.firstOrNull { !it.remoteInputs.isNullOrEmpty() }
        val answerAction = actions.firstOrNull { action ->
            val label = action.title?.toString()?.lowercase().orEmpty()
            label.contains("answer") || label.contains("accept")
        }
        val declineAction = actions.firstOrNull { action ->
            val label = action.title?.toString()?.lowercase().orEmpty()
            label.contains("decline") || label.contains("reject") || label.contains("hang up") || label.contains("end")
        }

        val isCallStyle = template.contains("CallStyle", ignoreCase = true)
        val isMessagingStyle = template.contains("MessagingStyle", ignoreCase = true)
        val isMediaStyle = template.contains("MediaStyle", ignoreCase = true)

        val avatarBitmap = extractLargeIcon(n)
        val raw = RawNotification(
            key = sbn.key,
            packageName = sbn.packageName,
            appLabel = resolveAppLabel(sbn.packageName),
            title = title,
            text = text,
            subText = subText,
            bigText = bigText,
            androidCategory = n.category,
            isOngoing = sbn.isOngoing || (n.flags and Notification.FLAG_ONGOING_EVENT) != 0,
            isGroupSummary = (n.flags and Notification.FLAG_GROUP_SUMMARY) != 0,
            isCallStyle = isCallStyle,
            isMessagingStyle = isMessagingStyle,
            isMediaStyle = isMediaStyle,
            hasReplyAction = replyAction != null,
            hasAnswerAction = answerAction != null,
            hasDeclineAction = declineAction != null,
            hasAvatar = avatarBitmap != null,
            progress = progress,
            maxProgress = maxProgress,
            progressIndeterminate = indeterminate,
            timestampMs = sbn.postTime,
            chronometerActive = showChronometer,
            chronometerCountDown = chronometerCountDown,
            `when` = n.`when`,
            number = n.number
        )

        val parsed = parser.parse(raw) ?: return

        // Prefer real MediaSession data when already active for the same package
        if (parsed is IslandActivity.Music &&
            IslandEventBus.allActivities.value.any { it.id == "media_session_${parsed.packageName}" }
        ) {
            return
        }

        val shouldPeek = autoPeek && (
            parsed is IslandActivity.Call ||
                parsed is IslandActivity.Notification ||
                (parsed is IslandActivity.Timer && parsed.kind == IslandActivity.ClockKind.ALARM)
            )

        IslandEventBus.upsertActivity(
            activity = parsed,
            artworkOrAvatar = avatarBitmap,
            actions = NotificationActionBundle(
                contentIntent = n.contentIntent,
                answerAction = answerAction,
                declineAction = declineAction,
                replyAction = replyAction
            ),
            autoPeek = shouldPeek
        )

        // Persist opt-in privacy-respecting notification history
        if (parsed is IslandActivity.Notification && autoPeek) {
            val app = application as? AuraIslandApp
            app?.let {
                scope.launch(Dispatchers.IO) {
                    it.settingsRepository.recordHistoryEntry(
                        NotificationHistoryEntry(
                            id = parsed.id,
                            packageName = parsed.packageName,
                            appLabel = parsed.appLabel,
                            title = parsed.title,
                            preview = parsed.text,
                            timestampMs = parsed.timestampMs,
                            category = parsed.category
                        )
                    )
                }
            }
        }
    }

    private fun handleCommand(command: IslandCommand) {
        when (command) {
            is IslandCommand.MediaPlayPause -> mediaController.togglePlayPause()
            is IslandCommand.MediaNext -> mediaController.skipNext()
            is IslandCommand.MediaPrevious -> mediaController.skipPrevious()
            is IslandCommand.MediaSeek -> mediaController.seekTo(command.positionMs)
            is IslandCommand.AnswerCall -> CallActionHandler.answerCall(this, command.notificationKey)
            is IslandCommand.DeclineCall -> CallActionHandler.declineCall(this, command.notificationKey)
            is IslandCommand.SendReply -> CallActionHandler.sendQuickReply(this, command.notificationKey, command.text)
            is IslandCommand.OpenActivity -> {
                val handled = if (command.activity is IslandActivity.Music) {
                    mediaController.openActiveApp()
                } else {
                    CallActionHandler.openContentIntent(command.activity.notificationKey) ||
                        CallActionHandler.openPackage(this, command.activity.packageName)
                }
                if (!handled && command.activity.notificationKey != null) {
                    CallActionHandler.openPackage(this, command.activity.packageName)
                }
            }
            is IslandCommand.DismissActivity -> IslandEventBus.removeActivity(command.activityId)
            else -> Unit
        }
    }

    private fun extractLargeIcon(notification: Notification): Bitmap? {
        return try {
            val icon: Icon? = notification.getLargeIcon()
            val drawable = icon?.loadDrawable(this) ?: return null
            drawableToBitmap(drawable, maxSizePx = 160)
        } catch (_: Throwable) {
            null
        }
    }

    private fun drawableToBitmap(drawable: Drawable, maxSizePx: Int): Bitmap {
        if (drawable is BitmapDrawable && drawable.bitmap != null) {
            val bm = drawable.bitmap
            if (bm.width <= maxSizePx && bm.height <= maxSizePx) return bm
            return Bitmap.createScaledBitmap(bm, maxSizePx, maxSizePx, true)
        }
        val w = drawable.intrinsicWidth.coerceIn(1, maxSizePx)
        val h = drawable.intrinsicHeight.coerceIn(1, maxSizePx)
        val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        drawable.setBounds(0, 0, w, h)
        drawable.draw(canvas)
        return bitmap
    }

    private fun resolveAppLabel(pkg: String): String {
        val known = SupportedApps.profileFor(pkg)
        if (known.packageName != "*") return known.displayName
        return try {
            val info = packageManager.getApplicationInfo(pkg, PackageManager.ApplicationInfoFlags.of(0))
            packageManager.getApplicationLabel(info).toString()
        } catch (_: Throwable) {
            try {
                @Suppress("DEPRECATION")
                val info = packageManager.getApplicationInfo(pkg, 0)
                packageManager.getApplicationLabel(info).toString()
            } catch (_: Throwable) {
                pkg.substringAfterLast('.')
            }
        }
    }
}
