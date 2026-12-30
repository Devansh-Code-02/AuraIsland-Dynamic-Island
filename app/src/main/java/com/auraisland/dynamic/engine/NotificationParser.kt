package com.auraisland.dynamic.engine

import com.auraisland.dynamic.model.IslandActivity
import com.auraisland.dynamic.model.PriorityCategory
import com.auraisland.dynamic.model.SupportedApps

/**
 * Raw platform-agnostic notification payload extracted from Android's StatusBarNotification.
 * Separating this from Android classes keeps notification parsing 100% unit-testable.
 */
data class RawNotification(
    val key: String,
    val packageName: String,
    val appLabel: String,
    val title: String,
    val text: String,
    val subText: String = "",
    val bigText: String = "",
    val androidCategory: String? = null,
    val isOngoing: Boolean = false,
    val isGroupSummary: Boolean = false,
    val isCallStyle: Boolean = false,
    val isMessagingStyle: Boolean = false,
    val isMediaStyle: Boolean = false,
    val hasReplyAction: Boolean = false,
    val hasAnswerAction: Boolean = false,
    val hasDeclineAction: Boolean = false,
    val hasAvatar: Boolean = false,
    val progress: Int = 0,
    val maxProgress: Int = 0,
    val progressIndeterminate: Boolean = false,
    val timestampMs: Long = System.currentTimeMillis(),
    val chronometerActive: Boolean = false,
    val chronometerCountDown: Boolean = false,
    val `when`: Long = 0L,
    val number: Int = 0
)

/**
 * Converts real Android notification payloads into structured [IslandActivity] objects
 * for Spotify, YouTube Music, YouTube, WhatsApp, Instagram, Telegram, Gmail,
 * Google Maps, Google Clock, Calendar, Phone/Calls, Downloads, and generic apps.
 */
class NotificationParser {

    fun parse(raw: RawNotification): IslandActivity? {
        if (raw.isGroupSummary) return null
        if (raw.title.isBlank() && raw.text.isBlank() && raw.bigText.isBlank()) return null

        val effectiveText = raw.bigText.ifBlank { raw.text }.trim()
        val effectiveTitle = raw.title.trim()

        // 1. Calls (CallStyle, CATEGORY_CALL, or dialer notifications)
        if (raw.isCallStyle || raw.androidCategory == "call" || SupportedApps.isDialerApp(raw.packageName)) {
            parseCall(raw, effectiveTitle, effectiveText)?.let { return it }
        }

        // 2. Navigation (Google Maps, Waze, CATEGORY_NAVIGATION)
        if (SupportedApps.isNavigationApp(raw.packageName) || raw.androidCategory == "navigation") {
            parseNavigation(raw, effectiveTitle, effectiveText)?.let { return it }
        }

        // 3. Timers, Stopwatch & Alarms (Google Clock / AOSP Clock / CATEGORY_ALARM / CATEGORY_STOPWATCH)
        if (SupportedApps.isClockApp(raw.packageName) || raw.androidCategory == "alarm" || raw.androidCategory == "stopwatch") {
            parseClock(raw, effectiveTitle, effectiveText)?.let { return it }
        }

        // 4. Downloads & file transfers with progress bar
        if (raw.maxProgress > 0 || raw.progressIndeterminate || raw.androidCategory == "progress") {
            val pctSubtitle = if (raw.progressIndeterminate) {
                effectiveText.ifBlank { "In progress…" }
            } else {
                val pct = ((raw.progress.toFloat() / raw.maxProgress.coerceAtLeast(1)) * 100f).toInt().coerceIn(0, 100)
                if (effectiveText.isNotBlank()) "$pct% · $effectiveText" else "$pct% complete"
            }
            return IslandActivity.Download(
                id = "dl_${raw.key}",
                packageName = raw.packageName,
                appLabel = raw.appLabel,
                title = effectiveTitle.ifBlank { "Downloading" },
                subtitle = pctSubtitle,
                progress = raw.progress,
                maxProgress = raw.maxProgress.coerceAtLeast(100),
                indeterminate = raw.progressIndeterminate,
                timestampMs = raw.timestampMs,
                isOngoing = raw.isOngoing || raw.progress < raw.maxProgress,
                notificationKey = raw.key
            )
        }

        // 5. Fallback media notification (used only if MediaSessionController has no direct session)
        if (raw.isMediaStyle && SupportedApps.isMediaApp(raw.packageName)) {
            return IslandActivity.Music(
                id = "media_notif_${raw.packageName}",
                packageName = raw.packageName,
                appLabel = raw.appLabel,
                title = effectiveTitle.ifBlank { "Playing" },
                artist = effectiveText.ifBlank { raw.subText.ifBlank { raw.appLabel } },
                isPlaying = raw.isOngoing,
                positionMs = 0L,
                durationMs = 0L,
                hasArtwork = raw.hasAvatar,
                canSeek = false,
                timestampMs = raw.timestampMs,
                isOngoing = raw.isOngoing,
                notificationKey = raw.key
            )
        }

        // 6. Standard & communication notifications (WhatsApp, Instagram, Telegram, Gmail, Calendar, etc.)
        val isComm = raw.isMessagingStyle ||
            raw.androidCategory == "msg" ||
            SupportedApps.isCommunicationApp(raw.packageName)

        val isSensitive = isComm || raw.packageName == SupportedApps.GMAIL

        val resolvedCategory = when {
            raw.androidCategory == "err" || raw.androidCategory == "sys" -> PriorityCategory.SYSTEM_ALERT
            isComm -> PriorityCategory.COMMUNICATION
            else -> SupportedApps.profileFor(raw.packageName).defaultCategory
                .takeIf { it == PriorityCategory.COMMUNICATION || it == PriorityCategory.NOTIFICATION }
                ?: PriorityCategory.NOTIFICATION
        }

        return IslandActivity.Notification(
            id = "notif_${raw.key}",
            packageName = raw.packageName,
            appLabel = raw.appLabel,
            title = effectiveTitle.ifBlank { raw.appLabel },
            text = effectiveText.ifBlank { raw.subText },
            isCommunication = isComm,
            isSensitive = isSensitive,
            canReply = raw.hasReplyAction,
            hasAvatar = raw.hasAvatar,
            unreadCount = raw.number.coerceAtLeast(1),
            category = resolvedCategory,
            timestampMs = raw.timestampMs,
            isOngoing = raw.isOngoing && resolvedCategory == PriorityCategory.SYSTEM_ALERT,
            notificationKey = raw.key
        )
    }

    private fun parseCall(raw: RawNotification, title: String, text: String): IslandActivity.Call? {
        val combined = "$title $text ${raw.subText}".lowercase()
        val isMissed = raw.androidCategory == "missed_call" || combined.contains("missed call")
        val isIncoming = !isMissed && (
            raw.hasAnswerAction ||
                combined.contains("incoming") ||
                combined.contains("ringing")
            )
        val isOngoing = !isMissed && !isIncoming && (
            raw.isOngoing ||
                raw.chronometerActive ||
                combined.contains("ongoing") ||
                combined.contains("active call") ||
                combined.contains("in call") ||
                combined.contains("calling")
            )

        if (!isMissed && !isIncoming && !isOngoing) return null

        val state = when {
            isMissed -> IslandActivity.CallState.MISSED
            isIncoming -> IslandActivity.CallState.INCOMING
            else -> IslandActivity.CallState.ONGOING
        }

        val caller = if (title.equals("Missed call", ignoreCase = true) && text.isNotBlank()) {
            text
        } else {
            title.ifBlank { "Unknown Caller" }
        }

        val subtitle = when (state) {
            IslandActivity.CallState.INCOMING -> text.ifBlank { "Incoming call" }
            IslandActivity.CallState.ONGOING -> text.ifBlank { "Ongoing call" }
            IslandActivity.CallState.MISSED -> "Missed call"
        }

        return IslandActivity.Call(
            id = "call_${raw.packageName}_${state.name}",
            packageName = raw.packageName,
            appLabel = raw.appLabel,
            callerName = caller,
            subtitle = subtitle,
            state = state,
            startedAtMs = if (raw.`when` > 0L) raw.`when` else raw.timestampMs,
            hasAvatar = raw.hasAvatar,
            canAnswer = raw.hasAnswerAction,
            canDecline = raw.hasDeclineAction,
            timestampMs = raw.timestampMs,
            isOngoing = state != IslandActivity.CallState.MISSED,
            notificationKey = raw.key
        )
    }

    private fun parseNavigation(raw: RawNotification, title: String, text: String): IslandActivity.Navigation? {
        if (!raw.isOngoing && raw.androidCategory != "navigation") return null

        // Typical Google Maps notification patterns:
        // title = "250 m · Turn right onto MG Road" OR title = "Turn right onto MG Road", text = "250 m · 12 min · 10:42 AM"
        val combined = listOf(title, text, raw.subText).filter { it.isNotBlank() }.joinToString(" · ")
        val distanceRegex = Regex("""(\d+(?:[.,]\d+)?\s?(?:km|m|mi|ft|yd))""", RegexOption.IGNORE_CASE)
        val etaRegex = Regex("""(\d{1,2}:\d{2}(?:\s?[AP]M)?|\d+\s?(?:min|hr|h))""", RegexOption.IGNORE_CASE)

        val distance = distanceRegex.find(combined)?.value ?: ""
        val etaMatches = etaRegex.findAll(combined).map { it.value }.toList()
        val eta = etaMatches.joinToString(" · ").ifBlank { raw.subText }

        val cleanInstruction = title
            .replace(distanceRegex, "")
            .replace(Regex("""^\s*[·\-–|]+\s*"""), "")
            .trim()
            .ifBlank { text.ifBlank { "Navigating" } }

        val direction = detectTurnDirection(combined)

        return IslandActivity.Navigation(
            id = "nav_${raw.packageName}",
            packageName = raw.packageName,
            appLabel = raw.appLabel,
            nextTurn = cleanInstruction,
            distance = distance.ifBlank { "Ahead" },
            eta = eta.ifBlank { "Live route" },
            direction = direction,
            timestampMs = raw.timestampMs,
            isOngoing = true,
            notificationKey = raw.key
        )
    }

    private fun detectTurnDirection(text: String): IslandActivity.TurnDirection {
        val lower = text.lowercase()
        return when {
            lower.contains("u-turn") || lower.contains("u turn") -> IslandActivity.TurnDirection.U_TURN
            lower.contains("roundabout") || lower.contains("rotary") -> IslandActivity.TurnDirection.ROUNDABOUT
            lower.contains("slight left") || lower.contains("keep left") -> IslandActivity.TurnDirection.SLIGHT_LEFT
            lower.contains("slight right") || lower.contains("keep right") -> IslandActivity.TurnDirection.SLIGHT_RIGHT
            lower.contains("arrive") || lower.contains("destination") -> IslandActivity.TurnDirection.ARRIVE
            lower.contains("left") -> IslandActivity.TurnDirection.LEFT
            lower.contains("right") -> IslandActivity.TurnDirection.RIGHT
            else -> IslandActivity.TurnDirection.STRAIGHT
        }
    }

    private fun parseClock(raw: RawNotification, title: String, text: String): IslandActivity.Timer? {
        val combined = "$title $text ${raw.subText}".lowercase()
        val kind = when {
            raw.androidCategory == "stopwatch" || combined.contains("stopwatch") -> IslandActivity.ClockKind.STOPWATCH
            raw.androidCategory == "alarm" || combined.contains("alarm") -> IslandActivity.ClockKind.ALARM
            raw.chronometerCountDown || combined.contains("timer") -> IslandActivity.ClockKind.TIMER
            else -> return null
        }

        val isPaused = combined.contains("paused")
        val timeRegex = Regex("""\b(\d{1,2}:\d{2}(?::\d{2})?(?:\s?[AP]M)?)\b""", RegexOption.IGNORE_CASE)
        val parsedTime = timeRegex.find("$title $text")?.value ?: text.ifBlank { title }

        return IslandActivity.Timer(
            id = "clock_${raw.packageName}_${kind.name}",
            packageName = raw.packageName,
            appLabel = raw.appLabel,
            label = when (kind) {
                IslandActivity.ClockKind.TIMER -> title.ifBlank { "Timer" }
                IslandActivity.ClockKind.STOPWATCH -> if (isPaused) "Stopwatch Paused" else "Stopwatch"
                IslandActivity.ClockKind.ALARM -> title.ifBlank { "Upcoming Alarm" }
            },
            kind = kind,
            displayTime = parsedTime,
            targetEpochMs = if (kind == IslandActivity.ClockKind.TIMER && raw.chronometerCountDown && raw.`when` > 0L) raw.`when` else null,
            baseEpochMs = if (kind == IslandActivity.ClockKind.STOPWATCH && raw.chronometerActive && raw.`when` > 0L) raw.`when` else null,
            isPaused = isPaused,
            timestampMs = raw.timestampMs,
            isOngoing = kind != IslandActivity.ClockKind.ALARM || raw.isOngoing,
            notificationKey = raw.key
        )
    }
}
