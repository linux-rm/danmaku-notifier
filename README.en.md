# Danmaku Notifier (danmaku-notifier)

An Android app that turns your notifications into horizontally scrolling danmaku on screen. Built with Kotlin, Jetpack Compose and Material3.

## Overview

The app reads notifications through a `NotificationListenerService` and draws them on a non-touchable overlay at the top of the screen: one row per notification, sliding from right to left, without pop-ups or interruptions. It requests no network permission, and notification content never leaves the device.

<img src="fastlane/metadata/android/en-US/images/phoneScreenshots/01.jpg" width="24%"><img src="fastlane/metadata/android/en-US/images/phoneScreenshots/02.jpg" width="49%"><img src="fastlane/metadata/android/en-US/images/phoneScreenshots/03.jpg" width="24%">

- Identical content within 3 seconds is dropped, so a single notification cannot flood the screen
- Fields can be trimmed: app name, title, sub-text, sender and body each have their own switch; the conversation name is always kept
- Icons prefer the notification's large icon, conversation avatar or letter avatar, falling back to the app icon
- Adjustable: opacity, text size, scroll speed, vertical position, outline width, text color, outline color, background color and HDR highlight
- Scope in three modes: all apps / only selected apps / all but selected apps

## Permissions and compatibility

| Permission | Required | Purpose |
| --- | --- | --- |
| Notification access | Yes | Reads system notifications — the only source of danmaku content |
| Display over other apps | Yes | On Android 8+ the overlay is drawn with `TYPE_APPLICATION_OVERLAY` |
| Notification permission | Android 13+ | Lets the "running in background" foreground-service notification appear |
| Background keep-alive (accessibility service) | Optional | Only used to stay alive and to draw a sturdier overlay: when enabled the window switches to `TYPE_ACCESSIBILITY_OVERLAY`. It does not read screen content and does not simulate taps |
| Ignore battery optimizations | Recommended | Prevents power saving from killing notification listening |
| Installed apps access | Filtering only | Reads app names only for the "only selected / all but selected" modes |

- System requirement: Android 7.0 (`minSdk 24`) or newer.
- HDR highlight needs Android 14+ and an HDR-capable display; otherwise the switch is disabled with an explanation.

**The accessibility service is optional.** Without it the app still works on Android 8 and newer through the display-over-other-apps permission and `TYPE_APPLICATION_OVERLAY`. Enabling it only upgrades the window type and makes the overlay survive longer; Android 7.x has no `TYPE_APPLICATION_OVERLAY` and falls back to `TYPE_PHONE`.

## Tech stack

- **Kotlin** — primary language
- **Jetpack Compose / Material3** — settings UI and live preview
- **AndroidX** — notification listener, foreground service, accessibility service
- **Custom views** — `OutlineTextView` renders outlined text and caches bitmaps for the non-HDR path (`renderToBitmap`)
- **HDR** — on API 29+ brightness is pushed through `RGBA_F16` bitmaps in `EXTENDED_SRGB`, and the window requests `desiredHdrHeadroom`

## Features

### Notification capture
- `NotifyListener` — listens to system notifications, filters by scope, assembles the title row and body, and drops duplicates within 3 seconds
- `Prefs` — single source of truth for all preferences (switch, scope, app list, style, visible fields, and more)

### Danmaku layer
- `DanmakuManager` — creates the overlay window, queues rows, runs animations and rebuilds; the row count is derived from screen height, capped at 24 rows, and `rowBusyUntil` keeps a new danmaku from stealing a row that is still in use
- Scrolling is always right-to-left, and each row keeps `layoutDirection` at LTR so RTL text (Arabic, Hebrew, Persian, Urdu) still renders correctly through bidi
- Window type is chosen in three steps: accessibility service connected → `TYPE_ACCESSIBILITY_OVERLAY`; Android 8+ → `TYPE_APPLICATION_OVERLAY`; older versions → `TYPE_PHONE`
- With HDR enabled the window format is `RGBA_F16` and requests HDR headroom; if window creation fails it falls back to a translucent window

### Keep-alive
- `KeepAliveService` — foreground service with a 30-second watchdog that rebuilds the overlay layer as soon as the system drops it
- `AccessGuardService` — optional accessibility service with a 45-second heartbeat; it disables itself via `disableSelf()` when the master switch is turned off

### UI
- `MainActivity` — home screen: master switch, live preview, permission status, test danmaku, style, visible fields, scope, about
- `AppPickerActivity` — app selection: search, show system apps, switch scope mode
- `AboutScreen` — about page: version, update check, license, repository links, e-mail (`AboutActivity` lives at the end of the same file)
- `ColorPickerDialog` — color picking: hex input, RGB sliders, alpha
- `PreviewDanmakuView` — shares the exact row construction with real danmaku, so the preview is WYSIWYG
- `TestNotification` — posts a sample notification that is removed from the notification shade after 2 seconds, while the danmaku keeps scrolling
- `ui/theme/Theme.kt` — theme, spacing and Android 17 style building blocks (grouped surfaces, row switches, slider rows, color dots, section headers) plus gesture-navigation detection

<img src="fastlane/metadata/android/en-US/images/phoneScreenshots/04.jpg" width="19%"><img src="fastlane/metadata/android/en-US/images/phoneScreenshots/05.jpg" width="19%"><img src="fastlane/metadata/android/en-US/images/phoneScreenshots/06.jpg" width="19%"><img src="fastlane/metadata/android/en-US/images/phoneScreenshots/07.jpg" width="39%"><img src="fastlane/metadata/android/en-US/images/phoneScreenshots/08.jpg" width="19%"><img src="fastlane/metadata/android/en-US/images/phoneScreenshots/09.jpg" width="19%">

## Project layout

```
app/src/main/java/com/linuxrm/danmaku/notifier/
├── MainActivity.kt         # Home screen (HomeScreen) and UI logic
├── AppPickerActivity.kt    # App selection
├── AboutScreen.kt          # About page (contains AboutActivity)
├── ColorPickerDialog.kt    # Color picker dialog
├── NotifyListener.kt       # Notification listener service
├── DanmakuManager.kt       # Overlay window, row queue and animation; holds DanmakuStyle
├── PreviewDanmakuView.kt   # Live preview on the home screen
├── OutlineTextView.kt      # Outlined text and bitmap cache
├── Hdr.kt                  # HDR brightening and HDR background drawable
├── KeepAliveService.kt     # Foreground-service watchdog
├── AccessGuardService.kt   # Optional accessibility keep-alive
├── TestNotification.kt     # Test notification
├── Prefs.kt                # Preference storage
└── ui/theme/Theme.kt       # Theme, shared components, gesture-navigation detection
```

## Building

### Requirements
- JDK 21
- AGP 9.5.3 and Gradle 9.9.3 (the wrapper ships with the repository)
- Android SDK: `compileSdk = 37` (`compileSdkMinor = 2`, i.e. android-37.2), `minSdk = 24`, `targetSdk = 37`

### Command
```bash
./gradlew assembleRelease
```

If `~/my-release-key.jks` exists and `local.properties` provides `KEYSTORE_PASS` / `KEY_PASS` / `KEY_ALIAS`, the output is a signed `app-release.apk`; otherwise you get `app-release-unsigned.apk`, which makes builds reproducible in key-less environments such as the F-Droid build server. The release variant enables R8 minification and resource shrinking.

### Usage
1. Install and open the app, then grant notification access
2. Grant the display-over-other-apps permission — the overlay needs it
3. Optionally enable background keep-alive and ignore battery optimizations so the system does not kill the listener
4. Use the scope setting if you only want danmaku for certain apps

## Localization

`app/src/main/res/values-*` ships 15 locales: Simplified Chinese (base `values`), Traditional Chinese, English, Japanese, Korean, German, French, Italian, Spanish, Portuguese, Russian, Arabic, Hebrew, Persian and Urdu; `res/xml/locales_config.xml` registers them all. Hebrew keeps a `values-iw` variant for legacy resource lookup. The UI follows the system LTR/RTL setting, while danmaku rows stay LTR so mixed-direction text keeps its order.

## Privacy

The app does not request `INTERNET`, bundles no analytics or ad SDKs, and uploads nothing; notifications are processed purely on the device.

## License

GNU General Public License v3.0 — see [LICENSE](LICENSE).

Copyright (C) 2026 linux-rm

![](fastlane/metadata/android/en-US/images/phoneScreenshots/10.jpg)
