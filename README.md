# NetPulse 🚀

<div align="center">

![Android](https://img.shields.io/badge/Platform-Android-3DDC84.svg?logo=android&logoColor=white)
![API](https://img.shields.io/badge/API-26%2B-brightgreen.svg)
![Kotlin](https://img.shields.io/badge/Kotlin-2.3-7F52FF.svg?logo=kotlin&logoColor=white)
![Compose](https://img.shields.io/badge/Jetpack%20Compose-Material%203-4285F4.svg?logo=jetpackcompose&logoColor=white)
![Release](https://img.shields.io/github/v/release/victorsamueli/NetPulse?label=Latest%20Release)
![License](https://img.shields.io/badge/License-MIT-yellow.svg)

**A modern, privacy-first Android application for real-time status-bar network speed monitoring, active M-Lab NDT7 bandwidth testing, and data usage tracking**

[Features](#-features) • [Screenshots](#-screenshots) • [Architecture](#-architecture) • [Build Flavors](#-build-flavors) • [Installation](#-installation) • [Contributing](#-contributing) • [License](#-license)

</div>

---

## 📱 Overview

**NetPulse** delivers real-time upload and download speed right inside your Android status bar, paired with a clean Material Design 3 dashboard, active **M-Lab NDT7** speed testing, historical Wi-Fi & mobile analytics, per-app breakdowns, and a first-time interactive guided tour — with **zero ads, zero trackers, and zero analytics SDKs**.

### ✨ Key Highlights

- 🎯 **Live Status-Bar Icon** — Zero-allocation `96×96 ALPHA_8` bitmap icon (`Up & Down`, `Download`, `Upload`, or `Total`) with bold toggle and live preview inside Settings
- ⚡ **Active Speed Test (M-Lab NDT7)** — Measure real Download, Upload, Ping, and Jitter via free public M-Lab servers (`full` flavor only) with explicit CC0 open-data consent
- 📊 **Data Usage Analytics** — Daily donut breakdown, 7-day / 1-month / 3-month Wi-Fi vs mobile logs, CSV export, and per-app breakdowns
- 🌓 **Modern Material 3 UI** — `System Default`, `Light`, and `Dark` themes with Material You dynamic color support
- 🧭 **Interactive Guided Tour** — 5-step spotlight walkthrough on first launch (plus **Replay Guided Tour** in Settings)
- 🔋 **Battery & Android 14–16 Ready** — `FOREGROUND_SERVICE_TYPE_SPECIAL_USE`, screen-off pause, offline grace period, idle-hide, boot auto-restart, and WorkManager watchdog
- 🔒 **Strict Privacy Flavors** — Choose `full` (M-Lab speed test) or `offline` (literally **zero `INTERNET` permission** — F-Droid ready)

---

## 🎯 Features

### Core Features

#### 🌐 Real-Time Speed Monitoring
- Drift-corrected download, upload, and total throughput using monotonic `SystemClock.elapsedRealtime()`
- Optional EMA smoothing to reduce jumpy readings
- Live dual-line throughput waveform with session duration and peak tracking
- Link diagnostics: Wi-Fi band (2.4 / 5 / 6 GHz), negotiated link speed, RSSI, carrier name, and VPN badge

#### ⚡ Active Bandwidth Testing (`full` flavor)
- Built-in **M-Lab NDT7** WebSocket client (Locate API v2 + `wss://`)
- Measures Download, Upload, Ping (MinRTT), and Jitter
- One-time open-data disclosure dialog before first run
- Local test history stored in SQLite

#### 📈 Data Usage & History
- Today's Wi-Fi vs mobile donut chart and breakdown cards
- Segmented **Last 7 Days / This Month / Last 3M** history with stacked bar chart and daily table
- Period summary footer and **CSV export**
- Daily mobile data cap alerts at 75%, 90%, and 100%

#### 📱 Per-App Usage
- 30-day Wi-Fi and mobile breakdown per app
- Search bar, sort chips (`Total` / `Wi-Fi` / `Mobile` / `Name`), and system-app toggle

#### 🎨 Customization & Settings
- **Live Status-Bar Icon Preview** right inside Settings
- Configurable units (`Bytes/s` vs `Bits/s`), number base (`Binary 1024` vs `SI 1000`), decimal precision (`0`–`2`), and refresh interval (`0.5s`–`5s`)
- `System Default`, `Light`, and `Dark` themes + Material You dynamic colors
- Quick Settings Tile to toggle live monitoring from the notification shade
- **Send Suggestion / Report Bug** — opens a pre-filled GitHub Issue with app version, flavor, Android API, and device model attached

#### 🔄 Background Reliability
- Quiet `IMPORTANCE_LOW` foreground notification with `POST_NOTIFICATIONS` guard
- Automatic pause on `ACTION_SCREEN_OFF` and instant resume on `ACTION_SCREEN_ON`
- Offline auto-hide with Wi-Fi ↔ cellular transition grace period
- Boot auto-restart (`RECEIVE_BOOT_COMPLETED`) and 6-hour WorkManager watchdog

---

## 📸 Screenshots

<div align="center">

| Dashboard | Speed Test | History | Settings |
|:---:|:---:|:---:|:---:|
| <img src="screenshots/dashboard.png" width="210"/> | <img src="screenshots/speedtest.png" width="210"/> | <img src="screenshots/history.png" width="210"/> | <img src="screenshots/settings.png" width="210"/> |

*Material Design 3 UI with live status-bar icon preview, donut usage ring, and M-Lab NDT7 testing*

</div>

---

## 📦 Build Flavors

| Flavor | `INTERNET` Permission | Active Speed Test | APK Size (Release) | Distribution Target |
|---|:---:|:---:|:---:|---|
| **`full`** | Yes *(speed test only)* | M-Lab NDT7 | ~2.1 MB | GitHub Releases / direct APK |
| **`offline`** | **No** | Disabled | ~1.9 MB | F-Droid / strict-privacy builds |

---

## 🏗️ Architecture

NetPulse uses a clean, single-module architecture with strict package boundaries and **manual DI (`AppContainer`)** — zero KSP/Hilt code-gen overhead and fast incremental builds.

```text
┌─────────────────────────────────────────────┐
│                UI Layer                     │
│  Jetpack Compose · Material 3 · Canvas      │
│  Dashboard · Test · History · Apps ·        │
│  Settings · Guided Tour · Feedback Dialog   │
└──────────────────────┬──────────────────────┘
                       │ StateFlow
┌──────────────────────▼──────────────────────┐
│              Domain Layer                   │
│  SpeedCalculator · SpeedFormatter ·         │
│  ElapsedClock · Models · SpeedTestClient    │
└──────────────────────┬──────────────────────┘
                       │
┌──────────────────────▼──────────────────────┐
│          Data & Service Layer               │
│  DataStore · SQLite · NetworkStatsManager · │
│  LinkInfoProvider · SpeedMonitorService ·   │
│  SpeedIconRenderer · BootReceiver · Tile    │
└─────────────────────────────────────────────┘
```

### Project Structure

```text
app/src/
├── main/kotlin/com/netpulse/app/
│   ├── domain/          # Pure Kotlin speed math, formatters, models, interfaces
│   ├── data/            # DataStore, SQLite DB, UsageStatsReader, LinkInfoProvider
│   ├── service/         # SpeedMonitorService, SpeedIconRenderer, NotificationFactory,
│   │                    # BootReceiver, SpeedWatchdogWorker, SpeedTileService
│   └── ui/              # Theme, MainViewModel, screens, GuidedTourOverlay, FeedbackDialog
├── full/                # MlabNdt7SpeedTestClient (OkHttp + INTERNET permission)
├── offline/             # Zero-network SpeedTestProvider stub (no INTERNET permission)
└── test/                # JUnit unit tests (calculator, formatter, theme, feedback URL)
```

---

## 🛠️ Tech Stack

- **Language:** Kotlin 2.3.20
- **UI:** Jetpack Compose + Material Design 3 (Compose BOM `2026.03.01`)
- **Build:** Gradle KTS · AGP 9.0.1 · Version Catalog (`libs.versions.toml`) · R8 minification
- **Persistence:** Jetpack DataStore Preferences · SQLite (`SQLiteOpenHelper`)
- **Background:** Foreground Service (`specialUse`) · WorkManager 2.10.1 · Quick Settings `TileService`
- **Networking (`full` flavor only):** OkHttp 4.12.0 (M-Lab NDT7 Locate API v2 + WebSockets)
- **Android SDK:** `minSdk 26` (Android 8.0) · `compileSdk 36` · `targetSdk 36`

---

## 📥 Installation

### Download APK (Recommended)
Grab the latest **`NetPulse-v0.1.0-full.apk`** or **`NetPulse-v0.1.0-offline.apk`** (plus `SHA256SUMS.txt`) from the [Releases](https://github.com/victorsamueli/NetPulse/releases) page.

### Build from Source

```sh
git clone https://github.com/victorsamueli/NetPulse.git
cd NetPulse

# Run unit tests
./gradlew testFullDebugUnitTest

# Build release APKs (full & offline)
./gradlew assembleFullRelease assembleOfflineRelease
```

### Required Permissions

- **`ACCESS_NETWORK_STATE` / `ACCESS_WIFI_STATE`** — Connectivity & Wi-Fi link diagnostics
- **`FOREGROUND_SERVICE` / `FOREGROUND_SERVICE_SPECIAL_USE`** — Continuous status-bar speed indicator
- **`POST_NOTIFICATIONS`** — Status-bar notification (Android 13+)
- **`PACKAGE_USAGE_STATS`** — Wi-Fi, mobile & per-app history *(optional; on Android 13+ sideloads, allow restricted settings in App Info → `⋮` if greyed out)*
- **`RECEIVE_BOOT_COMPLETED`** — Auto-start after reboot if enabled
- **`REQUEST_IGNORE_BATTERY_OPTIMIZATIONS`** — Keeps monitoring alive on aggressive OEM ROMs
- **`INTERNET`** — Declared **only** in the `full` flavor for user-initiated M-Lab NDT7 speed tests

---

## 🤝 Contributing

Contributions, ideas, and bug reports are welcome!
- Open **Settings → Send Suggestion / Report Bug** inside the app, or
- File an issue directly on [victorsamueli/NetPulse/issues](https://github.com/victorsamueli/NetPulse/issues).

---

## 📄 License

This project is licensed under the **MIT License** — see the [LICENSE](LICENSE) file for details.

---

## 👨‍💻 Author

**Victor Samuel** — [@victorsamueli](https://github.com/victorsamueli)

*Inspired by open-source Android speed monitors including [`ronyaburaihan/NetSpeedIndicator`](https://github.com/ronyaburaihan/NetSpeedIndicator), [`Darkstar085/SpeedIndicator`](https://github.com/Darkstar085/SpeedIndicator), and [`driversti/speedy`](https://github.com/driversti/speedy).*
