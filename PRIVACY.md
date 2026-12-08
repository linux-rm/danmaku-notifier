# Privacy Policy — Danmaku Notifier

Last updated: 2026-12-08

Danmaku Notifier (`com.linuxrm.danmaku.notifier`) is an open source Android app that renders
notifications as floating danmaku overlays. This policy explains exactly what the app does with
your data: **nothing leaves your device.**

## Summary

- No data collection, no data sharing, no data selling.
- No analytics, no advertising, no tracking SDKs of any kind.
- The app does not request the `INTERNET` permission and cannot send data anywhere.
- No account, no login, no cloud sync.

## Permissions and what they are used for

| Permission | Purpose |
| --- | --- |
| Notification access (`BIND_NOTIFICATION_LISTENER_SERVICE`) | Reads the notifications you allow it to read, so they can be rendered as danmaku. Text is processed in memory only. |
| Display over other apps (`SYSTEM_ALERT_WINDOW`) | Required to draw the danmaku overlay on top of other apps. |
| Accessibility service (optional) | An optional alternative path for reading notifications. It only reads notification content; it never performs clicks, gestures or input injection. Users who prefer not to enable it can use the normal notification listener path. |
| Foreground service / notification | Keeps the listener alive while you are using the feature. |
| Ignore battery optimizations (optional, user-initiated) | Prevents the system from killing the listener in the background. |

## Data the app stores

Settings such as overlay style, text size, speed, colors, and the per-app scope filter are stored
locally on your device using Android's app-private storage. Nothing is synchronized or uploaded.
Uninstalling the app deletes this data.

## Notification content

Notification titles, text and app names are read locally and drawn as overlays. They are not
logged, not persisted to external storage, not uploaded, and not shared with any third party.
The app has no network permission, so transmission is technically impossible.

## Children

The app does not collect any personal information from anyone, including children under 13.

## Third parties

There are no third-party SDKs, no crash reporting, no advertising networks, and no external
scripts. The app ships without any network capability.

## Open source

The full source code is public: https://gitee.com/linux-rm/danmaku-notifier
License: GNU General Public License v3.0.

## Changes to this policy

Any change will be committed to this file in the source repository, and the "Last updated" date
above will be revised. Because the app cannot transmit data, future changes cannot retroactively
enable data collection in an already installed version.

## Contact

Questions or concerns: open an issue at https://gitee.com/linux-rm/danmaku-notifier/issues
