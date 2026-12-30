package com.auraisland.dynamic.service

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import com.auraisland.dynamic.data.IslandEventBus
import com.auraisland.dynamic.model.ExtractedPalette
import com.auraisland.dynamic.model.IslandActivity
import com.auraisland.dynamic.model.SupportedApps
import com.auraisland.dynamic.util.PaletteExtractor

/**
 * Real Android MediaSession integration for Spotify, YouTube Music, YouTube, and any
 * compatible media player exposing a MediaSession.
 *
 * Reads live metadata, album artwork, playback state, duration, and position,
 * extracts dynamic album-art palettes automatically, and routes Play/Pause/Next/Prev/Seek
 * commands directly to [MediaController.TransportControls].
 */
class MediaSessionController(private val context: Context) {

    private val handler = Handler(Looper.getMainLooper())
    private val sessionManager = context.getSystemService(Context.MEDIA_SESSION_SERVICE) as? MediaSessionManager
    private var activeController: MediaController? = null
    private var activeControllersListener: MediaSessionManager.OnActiveSessionsChangedListener? = null
    private var listenerComponent: ComponentName? = null

    private var lastArtKey: String? = null
    private var cachedPalette: ExtractedPalette? = null
    private var cachedArtwork: Bitmap? = null
    private var artVersion: Long = 0L

    private val positionTicker = object : Runnable {
        override fun run() {
            val controller = activeController ?: return
            if (!IslandEventBus.isScreenOn.value) return
            val state = controller.playbackState
            if (state?.state == PlaybackState.STATE_PLAYING) {
                publishControllerState(controller)
                handler.postDelayed(this, 1000L)
            }
        }
    }

    private val controllerCallback = object : MediaController.Callback() {
        override fun onPlaybackStateChanged(state: PlaybackState?) {
            val controller = activeController ?: return
            publishControllerState(controller)
            restartTickerIfNeeded(state)
        }

        override fun onMetadataChanged(metadata: MediaMetadata?) {
            val controller = activeController ?: return
            publishControllerState(controller)
        }

        override fun onSessionDestroyed() {
            detachActiveController()
            IslandEventBus.removeByPrefix("media_session_")
        }
    }

    fun start(component: ComponentName) {
        listenerComponent = component
        val mgr = sessionManager ?: return
        stop()
        val listener = MediaSessionManager.OnActiveSessionsChangedListener { controllers ->
            selectBestController(controllers.orEmpty())
        }
        activeControllersListener = listener
        try {
            mgr.addOnActiveSessionsChangedListener(listener, component, handler)
            selectBestController(mgr.getActiveSessions(component))
        } catch (_: SecurityException) {
            // Notification listener permission revoked or not yet bound.
        }
    }

    fun stop() {
        handler.removeCallbacks(positionTicker)
        detachActiveController()
        val listener = activeControllersListener
        if (listener != null) {
            try {
                sessionManager?.removeOnActiveSessionsChangedListener(listener)
            } catch (_: Exception) {
                // Safe teardown
            }
            activeControllersListener = null
        }
    }

    fun refresh() {
        val component = listenerComponent ?: return
        try {
            val list = sessionManager?.getActiveSessions(component).orEmpty()
            selectBestController(list)
        } catch (_: SecurityException) {
            // Ignore until permission granted
        }
    }

    fun togglePlayPause() {
        val controller = activeController ?: return
        val state = controller.playbackState?.state
        if (state == PlaybackState.STATE_PLAYING || state == PlaybackState.STATE_BUFFERING) {
            controller.transportControls.pause()
        } else {
            controller.transportControls.play()
        }
    }

    fun skipNext() {
        activeController?.transportControls?.skipToNext()
    }

    fun skipPrevious() {
        activeController?.transportControls?.skipToPrevious()
    }

    fun seekTo(positionMs: Long) {
        activeController?.transportControls?.seekTo(positionMs.coerceAtLeast(0L))
    }

    fun openActiveApp(): Boolean {
        val pkg = activeController?.packageName ?: return false
        val intent = context.packageManager.getLaunchIntentForPackage(pkg) ?: return false
        intent.addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
        return try {
            context.startActivity(intent)
            true
        } catch (_: Exception) {
            false
        }
    }

    private fun selectBestController(controllers: List<MediaController>) {
        val valid = controllers.filter { ctrl ->
            val pkg = ctrl.packageName
            pkg != context.packageName && ctrl.metadata != null
        }
        val best = valid.firstOrNull { it.playbackState?.state == PlaybackState.STATE_PLAYING }
            ?: valid.firstOrNull { it.playbackState?.state == PlaybackState.STATE_BUFFERING }
            ?: valid.firstOrNull { it.playbackState?.state == PlaybackState.STATE_PAUSED }
            ?: valid.firstOrNull()

        if (best == null) {
            detachActiveController()
            IslandEventBus.removeByPrefix("media_session_")
            return
        }

        if (activeController?.sessionToken != best.sessionToken) {
            detachActiveController()
            activeController = best
            best.registerCallback(controllerCallback, handler)
        }
        publishControllerState(best)
        restartTickerIfNeeded(best.playbackState)
    }

    private fun detachActiveController() {
        handler.removeCallbacks(positionTicker)
        activeController?.let {
            try {
                it.unregisterCallback(controllerCallback)
            } catch (_: Exception) {
                // Already unregistered
            }
        }
        activeController = null
    }

    private fun restartTickerIfNeeded(state: PlaybackState?) {
        handler.removeCallbacks(positionTicker)
        if (state?.state == PlaybackState.STATE_PLAYING && IslandEventBus.isScreenOn.value) {
            handler.postDelayed(positionTicker, 1000L)
        }
    }

    private fun publishControllerState(controller: MediaController) {
        val metadata = controller.metadata ?: return
        val pbState = controller.playbackState
        val pkg = controller.packageName
        val appLabel = resolveAppLabel(pkg)

        val title = metadata.getString(MediaMetadata.METADATA_KEY_TITLE)
            ?: metadata.getString(MediaMetadata.METADATA_KEY_DISPLAY_TITLE)
            ?: "Unknown Track"
        val artist = metadata.getString(MediaMetadata.METADATA_KEY_ARTIST)
            ?: metadata.getString(MediaMetadata.METADATA_KEY_ALBUM_ARTIST)
            ?: metadata.getString(MediaMetadata.METADATA_KEY_DISPLAY_SUBTITLE)
            ?: appLabel
        val album = metadata.getString(MediaMetadata.METADATA_KEY_ALBUM).orEmpty()
        val duration = metadata.getLong(MediaMetadata.METADATA_KEY_DURATION).coerceAtLeast(0L)

        val isPlaying = pbState?.state == PlaybackState.STATE_PLAYING ||
            pbState?.state == PlaybackState.STATE_BUFFERING

        val position = if (pbState != null) {
            val raw = if (pbState.state == PlaybackState.STATE_PLAYING) {
                val elapsed = SystemClock.elapsedRealtime() - pbState.lastPositionUpdateTime
                pbState.position + (elapsed * pbState.playbackSpeed).toLong()
            } else {
                pbState.position
            }
            if (duration > 0L) raw.coerceIn(0L, duration) else raw.coerceAtLeast(0L)
        } else {
            0L
        }

        val art = metadata.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART)
            ?: metadata.getBitmap(MediaMetadata.METADATA_KEY_ART)
            ?: metadata.getBitmap(MediaMetadata.METADATA_KEY_DISPLAY_ICON)

        val artKey = "$pkg|$title|$artist|$album"
        if (artKey != lastArtKey || (art != null && cachedArtwork == null)) {
            lastArtKey = artKey
            artVersion += 1L
            cachedArtwork = art
            val fallbackAccent = SupportedApps.profileFor(pkg).accentArgb
            cachedPalette = if (art != null) {
                PaletteExtractor.extract(art, fallbackAccent)
            } else {
                null
            }
        }

        val actionsMask = pbState?.actions ?: 0L
        val activity = IslandActivity.Music(
            id = "media_session_$pkg",
            packageName = pkg,
            appLabel = appLabel,
            title = title,
            artist = artist,
            album = album,
            isPlaying = isPlaying,
            positionMs = position,
            durationMs = duration,
            hasArtwork = cachedArtwork != null,
            artVersion = artVersion,
            palette = cachedPalette,
            canSeek = (actionsMask and PlaybackState.ACTION_SEEK_TO) != 0L || duration > 0L,
            canSkipNext = (actionsMask and PlaybackState.ACTION_SKIP_TO_NEXT) != 0L || true,
            canSkipPrevious = (actionsMask and PlaybackState.ACTION_SKIP_TO_PREVIOUS) != 0L || true,
            timestampMs = System.currentTimeMillis(),
            isOngoing = isPlaying
        )

        IslandEventBus.removeByPrefix("media_notif_$pkg")
        IslandEventBus.upsertActivity(activity, artworkOrAvatar = cachedArtwork)
    }

    private fun resolveAppLabel(pkg: String): String {
        val known = SupportedApps.profileFor(pkg)
        if (known.packageName != "*") return known.displayName
        return try {
            val info = context.packageManager.getApplicationInfo(pkg, PackageManager.ApplicationInfoFlags.of(0))
            context.packageManager.getApplicationLabel(info).toString()
        } catch (_: Throwable) {
            try {
                @Suppress("DEPRECATION")
                val info = context.packageManager.getApplicationInfo(pkg, 0)
                context.packageManager.getApplicationLabel(info).toString()
            } catch (_: Throwable) {
                pkg.substringAfterLast('.')
            }
        }
    }
}
