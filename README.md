# NetPulse

A modern, privacy-first Android network speed monitor with live status-bar throughput, active **M-Lab NDT7** bandwidth testing, Wi-Fi/mobile usage history, per-app breakdowns, and a guided first-time tour.

## Features

- **Live Status-Bar Indicator** — zero-allocation `96×96 ALPHA_8` bitmap icon (`Up & Down`, `Download`, `Upload`, or `Total`) with bold toggle and live preview in Settings.
- **Drift-Corrected & Battery-Aware Engine** — monotonic `elapsedRealtime()` calculations, optional EMA smoothing, `FOREGROUND_SERVICE_TYPE_SPECIAL_USE`, screen-off pause, offline transition grace period, idle-hide threshold, boot auto-restart, and WorkManager watchdog.
- **Active Speed Test (M-Lab NDT7)** — Download, Upload, Ping, and Jitter via free public M-Lab servers (`full` flavor only), with an explicit CC0 open-data consent notice before running and saved local history.
- **Data Usage & History** — 7D / 1M / 3M stacked Wi-Fi vs Mobile charts, daily totals, CSV export, and daily mobile data cap alerts (75% / 90% / 100%).
- **Per-App Usage** — 30-day Wi-Fi and mobile breakdown with search, sorting, and system-app toggle.
- **Link Diagnostics** — Transport, Wi-Fi band (2.4 / 5 / 6 GHz), negotiated link speed, RSSI, carrier name, and VPN badge.
- **Quick Settings Tile** — Toggle live monitoring right from the notification shade.
- **Interactive Guided Tour** — Spotlight walkthrough on first launch (`Replay Guided Tour` available in Settings).
- **Appearance** — `System Default`, `Light`, and `Dark` themes with Material You dynamic color support.
- **Built-in Suggestions** — Pre-filled GitHub Issues flow (Feature Suggestion / Bug Report) attaching app version, flavor, Android API, and device model.

## Build Flavors

| Flavor | `INTERNET` Permission | Active Speed Test | Target Distribution |
|---|:---:|:---:|---|
| **`full`** | Yes *(user-initiated speed tests only)* | M-Lab NDT7 | GitHub Releases / direct APK |
| **`offline`** | **No** | Disabled | F-Droid / strict-privacy builds |

## Tech Stack

- Kotlin 2.3 · AGP 9.0 · Gradle KTS · Jetpack Compose + Material 3
- `minSdk 26` · `compileSdk 36` · `targetSdk 36`
- DataStore Preferences · SQLite (`SQLiteOpenHelper`) · WorkManager · OkHttp (`full` flavor only)
- Zero analytics, zero ads, zero trackers.

## Building & Testing

```sh
./gradlew testFullDebugUnitTest assembleFullDebug assembleOfflineDebug
```

## Contributing & Suggestions

Use **Settings → Send Suggestion / Report Bug** inside the app or open an issue at [victorsamueli/NetPulse/issues](https://github.com/victorsamueli/NetPulse/issues).
