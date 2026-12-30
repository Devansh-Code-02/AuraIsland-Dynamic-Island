# AuraIsland — Android Dynamic Island

A fully functional, intelligent, customizable Android Dynamic Island application built with **Kotlin**, **Jetpack Compose**, **Material 3**, **NotificationListenerService**, **MediaSessionManager**, **WindowManager**, **BatteryManager**, and **DataStore Preferences**.

## Key Features

- **Real Floating Overlay (`IslandOverlayService`)**: Renders a fluid pill-shaped Dynamic Island above the status bar using `TYPE_APPLICATION_OVERLAY`, adapting automatically to screen sizes, `DisplayCutout` punch-holes, portrait/landscape orientations, and screen-off power saving.
- **Spotify & Media Integration (`MediaSessionController`)**: Uses Android's `MediaSessionManager` and `MediaController.TransportControls` to display live song title, artist, album art, playback progress, duration, and working Play/Pause/Next/Previous/Seek controls. Extracts dominant colors from album artwork (`PaletteExtractor` + `DynamicThemeEngine`) to theme the island dynamically per song.
- **Automatic App-Based Themes (`SupportedApps`)**: Dedicated automatic themes for Spotify, YouTube Music, YouTube, WhatsApp, WhatsApp Business, Instagram, Telegram, Gmail, Google Maps, Google Clock, Google Calendar, Phone, Battery, Bluetooth, Wi-Fi, and Camera, plus per-app custom theme overrides.
- **Live Activities & System Integrations (`IslandNotificationListener` & `SystemMonitor`)**:
  - Incoming, ongoing, and missed calls with Answer/Decline `PendingIntent` actions where exposed by the calling app.
  - Turn-by-turn navigation (direction icon, distance, next turn, ETA) from Google Maps / compatible apps.
  - Active countdown timers, stopwatches, and alarms from Clock apps.
  - Real `BatteryManager` charging alerts (AC, USB, Wireless), low/full alerts, and Battery Saver status (no fabricated wattage or health claims).
  - Bluetooth device connection status (with `BLUETOOTH_CONNECT` runtime guard and `neverForLocation`), Wi-Fi status, camera privacy dot, and live download progress bars.
- **Intelligent Priority Engine & Multi-Activity Support (`ActivityPriorityEngine`)**: Ranks simultaneous activities (calls, system alerts, navigation, media, timers, battery, messages, devices, downloads) with user-reorderable priority rules and swipe cycling.
- **Customization Studio & Live Preview**: Live sticky preview shared directly with the real overlay (`DynamicIslandView`), style presets (`iOS`, `HyperOS`, `ColorOS`, `AMOLED`, `Glassmorphism`, `Transparent`, `Minimal`), custom saved presets, shape/position/cutout tuning, gradients, borders, edge glow, spring motion speed, typography, and spacing.
- **Privacy & Permission Manager (`PermissionsScreen` & `PrivacyFilter`)**: Zero invasive permissions (no `INTERNET`, `CAMERA`, `RECORD_AUDIO`, `READ_SMS`, or location). Transparent setup wizard explaining each permission before requesting. Optional privacy-first `AccessibilityService` (`canRetrieveWindowContent="false"`) strictly for user-bound global gesture actions.

## Project Structure

- `app/src/main/java/com/auraisland/dynamic/model/` — Domain models, presets, supported app catalog, settings.
- `app/src/main/java/com/auraisland/dynamic/engine/` — Pure Kotlin engines (priority, notification parser, theme/palette math, cutout geometry, gestures, privacy filter, battery evaluator, DataStore codec).
- `app/src/main/java/com/auraisland/dynamic/data/` — `IslandEventBus` reactive coordinator & DataStore `SettingsRepository`.
- `app/src/main/java/com/auraisland/dynamic/service/` — Real Android services (`IslandNotificationListener`, `MediaSessionController`, `SystemMonitor`, `IslandOverlayService`, `IslandAccessibilityService`, `IslandQuickSettingsTile`, `BootCompletedReceiver`).
- `app/src/main/java/com/auraisland/dynamic/ui/` — Shared `DynamicIslandView` renderer + 8 Jetpack Compose screens & Material 3 theme.
- `app/src/test/java/com/auraisland/dynamic/` — JUnit tests for all core engines.

## Building & Running

Open `/home/antigravity/DynamicIsland` in **Android Studio** (or build via Gradle on a machine with access to Google Maven & Maven Central):

```bash
gradle assembleDebug
gradle testDebugUnitTest
```

(Or install the Gradle wrapper script via `gradle wrapper` and run `./gradlew assembleDebug`.)

### First-Time Setup on Device

1. Launch **AuraIsland** and open **Permission Manager**.
2. Grant **Display Over Other Apps** and **Notification Access**.
3. Optionally grant **Post Notifications** (Android 13+), **Bluetooth Devices** (Android 12+), and **Battery Optimization Exemption**.
4. Toggle **Dynamic Island Overlay** ON from Home or the Quick Settings tile.

## Android Sandbox Notes

- Direct Answer/Decline/Quick-Reply controls only work when the source app attaches `PendingIntent` / `RemoteInput` actions to its notifications; otherwise AuraIsland opens the app gracefully.
- Battery wattage and battery health are intentionally not displayed because standard Android APIs do not provide universally reliable values across devices.
- Full APK compilation requires downloading AndroidX, Jetpack Compose, and AGP artifacts from `dl.google.com` and `repo.maven.apache.org`.
