package com.auraisland.dynamic

import com.auraisland.dynamic.engine.ActivityPriorityEngine
import com.auraisland.dynamic.engine.BatteryEvaluator
import com.auraisland.dynamic.engine.DynamicThemeEngine
import com.auraisland.dynamic.engine.GestureEngine
import com.auraisland.dynamic.engine.IslandGeometryEngine
import com.auraisland.dynamic.engine.JsonCodec
import com.auraisland.dynamic.engine.NotificationParser
import com.auraisland.dynamic.engine.PrivacyFilter
import com.auraisland.dynamic.engine.RawBatterySnapshot
import com.auraisland.dynamic.engine.RawNotification
import com.auraisland.dynamic.model.AppThemeConfig
import com.auraisland.dynamic.model.GestureAction
import com.auraisland.dynamic.model.GestureType
import com.auraisland.dynamic.model.IslandActivity
import com.auraisland.dynamic.model.IslandAlignment
import com.auraisland.dynamic.model.IslandExpansionState
import com.auraisland.dynamic.model.IslandSettings
import com.auraisland.dynamic.model.IslandStylePreset
import com.auraisland.dynamic.model.NotificationHistoryEntry
import com.auraisland.dynamic.model.PriorityCategory
import com.auraisland.dynamic.model.PrivacySettings
import com.auraisland.dynamic.model.SavedPreset
import com.auraisland.dynamic.model.SupportedApps
import com.auraisland.dynamic.model.AnimationStyle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DynamicIslandEngineTest {

    private val priorityEngine = ActivityPriorityEngine()
    private val themeEngine = DynamicThemeEngine()
    private val parser = NotificationParser()
    private val geometryEngine = IslandGeometryEngine()
    private val gestureEngine = GestureEngine()
    private val privacyFilter = PrivacyFilter()

    @Test
    fun priorityEngine_incomingCallBeatsNavigationAndMusic() {
        val music = IslandActivity.Music(
            id = "m1",
            packageName = SupportedApps.SPOTIFY,
            appLabel = "Spotify",
            title = "Song",
            artist = "Artist",
            isPlaying = true,
            positionMs = 10_000,
            durationMs = 180_000,
            timestampMs = 300
        )
        val nav = IslandActivity.Navigation(
            id = "n1",
            packageName = SupportedApps.GOOGLE_MAPS,
            appLabel = "Google Maps",
            nextTurn = "Turn right",
            distance = "200 m",
            eta = "8 min",
            timestampMs = 200
        )
        val call = IslandActivity.Call(
            id = "c1",
            packageName = SupportedApps.GOOGLE_DIALER,
            appLabel = "Phone",
            callerName = "Maya",
            subtitle = "Incoming",
            state = IslandActivity.CallState.INCOMING,
            timestampMs = 100
        )
        val sorted = priorityEngine.sort(listOf(music, nav, call), IslandSettings().priorityOrder)
        assertEquals(listOf("c1", "n1", "m1"), sorted.map { it.id })
        // Even if user pinned music, incoming call overrides foreground
        assertEquals("c1", priorityEngine.selectActive(sorted, selectedId = "m1")?.id)
    }

    @Test
    fun priorityEngine_cyclesAndPrunesExpired() {
        val a = IslandActivity.Notification(
            id = "a", packageName = SupportedApps.WHATSAPP, appLabel = "WhatsApp",
            title = "A", text = "Hello", isCommunication = true, timestampMs = 1_000L, isOngoing = false
        )
        val b = IslandActivity.Music(
            id = "b", packageName = SupportedApps.SPOTIFY, appLabel = "Spotify",
            title = "Track", artist = "Band", isPlaying = true, positionMs = 0, durationMs = 1000,
            timestampMs = 1_000L, isOngoing = true
        )
        val next = priorityEngine.cycleSelection(listOf(b, a), currentId = "b", step = 1)
        assertEquals("a", next?.id)
        val prev = priorityEngine.cycleSelection(listOf(b, a), currentId = "b", step = -1)
        assertEquals("a", prev?.id)

        val kept = priorityEngine.pruneExpired(listOf(a, b), nowMs = 10_000L, notificationTtlMs = 5_000L, batteryTtlMs = 5_000L)
        assertEquals(listOf("b"), kept.map { it.id })
    }

    @Test
    fun notificationParser_parsesCallsNavigationTimersDownloadsAndMessages() {
        val call = parser.parse(
            RawNotification(
                key = "k_call",
                packageName = SupportedApps.GOOGLE_DIALER,
                appLabel = "Phone",
                title = "Rohan Kapoor",
                text = "Incoming call",
                androidCategory = "call",
                isCallStyle = true,
                hasAnswerAction = true,
                hasDeclineAction = true
            )
        ) as? IslandActivity.Call
        assertNotNull(call)
        assertEquals(IslandActivity.CallState.INCOMING, call?.state)
        assertTrue(call?.canAnswer == true && call.canDecline)

        val nav = parser.parse(
            RawNotification(
                key = "k_nav",
                packageName = SupportedApps.GOOGLE_MAPS,
                appLabel = "Google Maps",
                title = "450 m · Turn left onto MG Road",
                text = "14 min · 10:18 AM",
                androidCategory = "navigation",
                isOngoing = true
            )
        ) as? IslandActivity.Navigation
        assertNotNull(nav)
        assertEquals("450 m", nav?.distance)
        assertEquals(IslandActivity.TurnDirection.LEFT, nav?.direction)

        val timer = parser.parse(
            RawNotification(
                key = "k_timer",
                packageName = SupportedApps.GOOGLE_CLOCK,
                appLabel = "Google Clock",
                title = "Timer",
                text = "04:30",
                chronometerCountDown = true,
                isOngoing = true
            )
        ) as? IslandActivity.Timer
        assertNotNull(timer)
        assertEquals(IslandActivity.ClockKind.TIMER, timer?.kind)
        assertEquals("04:30", timer?.displayTime)

        val dl = parser.parse(
            RawNotification(
                key = "k_dl",
                packageName = "com.android.chrome",
                appLabel = "Chrome",
                title = "archive.zip",
                text = "45 MB / 100 MB",
                progress = 45,
                maxProgress = 100,
                isOngoing = true
            )
        ) as? IslandActivity.Download
        assertNotNull(dl)
        assertEquals(0.45f, dl!!.fraction, 0.001f)

        val wa = parser.parse(
            RawNotification(
                key = "k_wa",
                packageName = SupportedApps.WHATSAPP,
                appLabel = "WhatsApp",
                title = "Ananya",
                text = "On my way!",
                isMessagingStyle = true,
                hasReplyAction = true
            )
        ) as? IslandActivity.Notification
        assertNotNull(wa)
        assertTrue(wa!!.isCommunication)
        assertTrue(wa.canReply)

        // Group summary should be ignored
        assertNull(
            parser.parse(
                RawNotification(
                    key = "k_sum",
                    packageName = SupportedApps.WHATSAPP,
                    appLabel = "WhatsApp",
                    title = "3 new messages",
                    text = "...",
                    isGroupSummary = true
                )
            )
        )
    }

    @Test
    fun dynamicThemeEngine_extractsAlbumColorsAndRespectsOverrides() {
        val pixels = IntArray(400) { idx ->
            if (idx < 300) 0xFF1DB954.toInt() else 0xFF111827.toInt()
        }
        val extracted = themeEngine.extractFromPixels(pixels)
        assertEquals(0xFFFFFFFFL, extracted.onBackgroundArgb)
        assertTrue(themeEngine.relativeLuminance(extracted.accentArgb) > 0.15)

        val spotify = IslandActivity.Music(
            id = "m",
            packageName = SupportedApps.SPOTIFY,
            appLabel = "Spotify",
            title = "Song",
            artist = "Artist",
            isPlaying = true,
            positionMs = 0,
            durationMs = 100_000,
            palette = extracted
        )

        val autoPalette = themeEngine.resolvePalette(spotify, IslandSettings(autoAlbumArtColors = true))
        assertEquals(extracted.accentArgb, autoPalette.accentArgb)

        val overridden = themeEngine.resolvePalette(
            spotify,
            IslandSettings(
                appThemes = mapOf(
                    SupportedApps.SPOTIFY to AppThemeConfig(
                        packageName = SupportedApps.SPOTIFY,
                        customAccentArgb = 0xFFE1306CL
                    )
                )
            )
        )
        assertEquals(0xFFE1306CL, overridden.accentArgb)
    }

    @Test
    fun geometryEngine_clampsPortraitLandscapeAndCutout() {
        val settings = IslandSettings(
            expandedWidthDp = 390f,
            cornerRadiusDp = 32f,
            alignment = IslandAlignment.CENTER,
            adaptToCutout = true
        )
        val portrait = geometryEngine.computeBounds(
            settings = settings,
            expansionState = IslandExpansionState.EXPANDED,
            screenWidthDp = 360f,
            screenHeightDp = 800f,
            isLandscape = false,
            cutoutTopDp = 32f,
            cutoutCenterOffsetXDp = 0f,
            statusBarHeightDp = 32f
        )
        assertTrue(portrait.visible)
        assertTrue(portrait.widthDp <= 336f)
        assertTrue(portrait.topMarginDp >= 32f)

        val hiddenLandscape = geometryEngine.computeBounds(
            settings = settings.copy(showInLandscape = false),
            expansionState = IslandExpansionState.COMPACT,
            screenWidthDp = 800f,
            screenHeightDp = 360f,
            isLandscape = true,
            cutoutTopDp = 0f,
            cutoutCenterOffsetXDp = 0f,
            statusBarHeightDp = 24f
        )
        assertFalse(hiddenLandscape.visible)
    }

    @Test
    fun geometryEngine_freePositionAndVerticalPillar() {
        val settings = IslandSettings(
            compactWidthDp = 120f,
            compactHeightDp = 34f,
            freePositionEnabled = true,
            positionXFraction = 0.0f,
            positionYFraction = 0.5f,
            isVerticalPillar = true,
            offsetXDp = 0f
        )
        val pillar = geometryEngine.computeBounds(
            settings = settings,
            expansionState = IslandExpansionState.COMPACT,
            screenWidthDp = 400f,
            screenHeightDp = 800f,
            isLandscape = false,
            cutoutTopDp = 32f,
            cutoutCenterOffsetXDp = 0f,
            statusBarHeightDp = 32f
        )
        assertTrue(pillar.visible)
        // Vertical pillar swaps width and height
        assertEquals(34f, pillar.widthDp, 0.5f)
        assertEquals(120f, pillar.heightDp, 0.5f)
        // Left edge & mid-height (ignores cutoutTopDp)
        assertTrue(pillar.horizontalOffsetDp < -150f)
        assertEquals(340f, pillar.topMarginDp, 2f)

        // Round-trip back into fractions
        val (fx, fy) = geometryEngine.fractionsFromOffset(
            horizontalOffsetDp = pillar.horizontalOffsetDp,
            topMarginDp = pillar.topMarginDp,
            pillWidthDp = pillar.widthDp,
            pillHeightDp = pillar.heightDp,
            screenWidthDp = 400f,
            screenHeightDp = 800f
        )
        assertEquals(0.0f, fx, 0.02f)
        assertEquals(0.5f, fy, 0.02f)
    }

    @Test
    fun gestureEngine_classifiesSwipesAndTransitions() {
        assertEquals(GestureType.SWIPE_LEFT, gestureEngine.classifySwipe(-80f, 10f))
        assertEquals(GestureType.SWIPE_RIGHT, gestureEngine.classifySwipe(80f, -8f))
        assertEquals(GestureType.SWIPE_UP, gestureEngine.classifySwipe(6f, -90f))
        assertEquals(GestureType.SWIPE_DOWN, gestureEngine.classifySwipe(-4f, 95f))
        assertNull(gestureEngine.classifySwipe(10f, 8f))

        assertEquals(
            IslandExpansionState.EXPANDED,
            gestureEngine.nextExpansionState(IslandExpansionState.COMPACT, GestureAction.EXPAND_TOGGLE)
        )
        assertEquals(
            IslandExpansionState.COMPACT,
            gestureEngine.nextExpansionState(IslandExpansionState.FULL, GestureAction.COLLAPSE)
        )
    }

    @Test
    fun privacyFilter_blocksAndRedactsSensitiveContent() {
        val settings = IslandSettings(
            privacy = PrivacySettings(
                hideOnLockScreen = true,
                excludedPackages = setOf("com.secret.app")
            )
        )
        assertTrue(privacyFilter.shouldBlockPackage("com.secret.app", settings))
        val msg = IslandActivity.Notification(
            id = "n", packageName = SupportedApps.WHATSAPP, appLabel = "WhatsApp",
            title = "Alex", text = "OTP is 123456", isCommunication = true, isSensitive = true, canReply = true
        )
        val redacted = privacyFilter.redact(msg, settings, isDeviceLocked = true) as IslandActivity.Notification
        assertEquals("WhatsApp", redacted.title)
        assertFalse(redacted.text.contains("123456"))
        assertFalse(redacted.canReply)
    }

    @Test
    fun batteryEvaluator_detectsTransitionsWithoutDuplicates() {
        val eval = BatteryEvaluator()
        val charging = eval.evaluate(RawBatterySnapshot(50, 100, true, false, 4, false))
        assertEquals(IslandActivity.BatteryAlertState.CHARGING, charging?.state)
        assertEquals(IslandActivity.ChargingSource.WIRELESS, charging?.chargingSource)
        assertNull(eval.evaluate(RawBatterySnapshot(52, 100, true, false, 4, false)))

        val unplugged = eval.evaluate(RawBatterySnapshot(52, 100, false, false, 0, false))
        assertEquals(IslandActivity.BatteryAlertState.UNPLUGGED, unplugged?.state)

        val low = eval.evaluate(RawBatterySnapshot(14, 100, false, false, 0, false))
        assertEquals(IslandActivity.BatteryAlertState.LOW_BATTERY, low?.state)
        assertNull(eval.evaluate(RawBatterySnapshot(13, 100, false, false, 0, false)))

        val full = eval.evaluate(RawBatterySnapshot(100, 100, true, true, 1, false))
        assertEquals(IslandActivity.BatteryAlertState.FULL, full?.state)
    }

    @Test
    fun jsonCodec_roundTripsAllStructures() {
        val preset = SavedPreset(
            id = "p1", name = "Neon\nGlass", stylePreset = IslandStylePreset.GLASS,
            compactWidthDp = 140f, compactHeightDp = 38f, cornerRadiusDp = 28f,
            backgroundStartArgb = 0xFF010203L, backgroundEndArgb = 0xFF040506L, accentArgb = 0xFF1DB954L,
            transparency = 0.8f, borderWidthDp = 1.2f, edgeGlowEnabled = true, edgeGlowIntensity = 0.7f,
            animationStyle = AnimationStyle.SPRING_BOUNCY, animationSpeed = 1.1f, textScale = 1.05f, createdAtMs = 42L
        )
        val decodedPresets = JsonCodec.decodePresets(JsonCodec.encodePresets(listOf(preset)))
        assertEquals(listOf(preset), decodedPresets)

        val themes = mapOf(
            SupportedApps.SPOTIFY to AppThemeConfig(SupportedApps.SPOTIFY, enabled = true, customAccentArgb = 0xFF1DB954L)
        )
        assertEquals(themes, JsonCodec.decodeAppThemes(JsonCodec.encodeAppThemes(themes)))

        val history = listOf(
            NotificationHistoryEntry("h1", SupportedApps.WHATSAPP, "WhatsApp", "Sam", "Hello\\World", 99L, PriorityCategory.COMMUNICATION)
        )
        assertEquals(history, JsonCodec.decodeHistory(JsonCodec.encodeHistory(history)))
    }
}
