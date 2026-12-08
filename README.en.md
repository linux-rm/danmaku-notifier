# Danmaku Notifier (danmaku-notifier)

An Android app that turns your notifications into horizontally scrolling danmaku on screen. Built with Kotlin, Jetpack Compose and Material3.

## Overview

The app reads notifications through a `NotificationListenerService` and draws them as a floating overlay above the screen via an accessibility overlay. Each notification slides from right to left without interrupting what you are doing.

- Notification fields (conversation title, sender, sub-text, body) can be trimmed freely
- Icons prefer large icon / conversation avatar / letter avatar, falling back to the app icon
- Adjustable text size, speed, position, text color, outline, background and HDR brightness
- 15 locales, including four RTL languages (Arabic, Persian, Urdu, Hebrew); UI direction follows the system LTR/RTL setting

## Tech Stack

- **Kotlin** — primary language
- **Jetpack Compose / Material3** — settings UI and preview
- **AndroidX** — NotificationListenerService and accessibility service
- Custom views render danmaku rows (`OutlineTextView` for outlined text with a `renderToBitmap` cache)

## Features

### Notification capture
- `NotifyListener` — listens to system notifications and filters by app allow/block list
- `Prefs` — single source of truth for all preferences (scope, app list, alpha, text size, speed, position, colors, and more)

### Danmaku layer
- `DanmakuManager` — floating window (`TYPE_ACCESSIBILITY_OVERLAY` / `TYPE_APPLICATION_OVERLAY`), row queueing and `rowBusyUntil` to avoid overlapping rows
- Scrolling is always right-to-left, and each row keeps `layoutDirection` at LTR so RTL text still renders correctly through bidi
- Identical content within 3 seconds is de-duplicated

### UI
- `MainActivity` — settings list (toggles, sliders, color pickers, app selection)
- `AppPickerActivity` — app filtering
- `AboutActivity` — about page
- `PreviewDanmakuView` — live preview using the real style

## Project Structure

```
app/src/main/java/com/linuxrm/danmaku/notifier/
├── MainActivity.kt        # Settings screen
├── AppPickerActivity.kt   # App filtering
├── AboutActivity.kt       # About screen
├── NotifyListener.kt      # Notification listener service
├── AccessGuardService.kt  # Accessibility overlay keeper
├── DanmakuManager.kt      # Danmaku rendering and animation
├── PreviewDanmakuView.kt  # Preview view
├── OutlineTextView.kt     # Outlined text
├── Prefs.kt               # Preference storage
├── TestNotification.kt    # Test notification
└── ui/theme/Theme.kt      # Theme (DanmakuTheme) and shared components
```

## Quick Start

### Requirements
- Android Studio (AGP 9.5.3 / Gradle 9.9.3)
- JDK 21
- Android SDK, `compileSdk = 37` (`compileSdkMinor = 2`, i.e. android-37.2), `minSdk = 24`, `targetSdk = 37`

### Build
```bash
./gradlew assembleRelease
```
Produces a signed `app-release.apk` when `~/my-release-key.jks` exists and `local.properties` has `KEYSTORE_PASS` / `KEY_PASS` / `KEY_ALIAS`; otherwise `app-release-unsigned.apk`, so builds stay reproducible on machines without the key.

### Usage
1. Install and grant notification access
2. Enable the accessibility service (required for the overlay)
3. Pick the apps to watch and tune size, speed, position and colors

## Localization

`app/src/main/res/values-*` ships 15 locales: zh-CN, zh-TW, en, ja, ko, de, fr, it, es, pt, ru, ar, he, fa, ur, all registered in `res/xml/locales_config.xml`. Hebrew also keeps `values-iw` for legacy resource lookup.

## License

This project is for learning and reference purposes only.
