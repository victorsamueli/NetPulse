# Android Network Speed Indicator — Comparative Report & App Blueprint

**Date:** December 19, 2026  
**Target:** Build a **comprehensive**, privacy-first Android network monitor from scratch, distributed via **GitHub Releases / sideloading & F-Droid**.  
**Repositories Analyzed:**
1. [`ronyaburaihan/NetSpeedIndicator`](https://github.com/ronyaburaihan/NetSpeedIndicator)
2. [`Darkstar085/SpeedIndicator`](https://github.com/Darkstar085/SpeedIndicator) *(inspired by #1)*
3. [`driversti/speedy`](https://github.com/driversti/speedy)

> All technical findings below (permissions, foreground-service types, bitmap allocation, clocks, formatters, open issues, and test counts) were verified directly against each repository's `main` branch source code and manifests.

---

## 1. Executive Summary

The three repos represent three distinct points along the evolution of modern Jetpack Compose status-bar speed monitors:

- **`ronyaburaihan/NetSpeedIndicator`** is the **clean baseline**: solid Clean Architecture + MVVM, daily/monthly Wi-Fi & mobile tracking, and signal strength — but lacks active releases, uses `dataSync` foreground service type (problematic on Android 15+), relies on wall-clock `System.currentTimeMillis()`, and allocates a new bitmap every tick.
- **`Darkstar085/SpeedIndicator`** is the **most comprehensive & actively maintained** (v5.1, Dec 2026): builds on `ronyaburaihan` with per-app usage, live waveform, 7-day/1-month/3-month history, OLED Pure Black & glassmorphism themes, `specialUse` FGS, `POST_PROMOTED_NOTIFICATIONS` (Android 16), `elapsedRealtime()`, network-transition grace periods, SHA-256 verified self-updater, CI/CD, and 22 test files. Its main trade-offs are requesting `INTERNET` + `REQUEST_INSTALL_PACKAGES`, using `PRIORITY_HIGH` notification priority, and lacking screen-off pause / zero-allocation icon reuse / active speed testing.
- **`driversti/speedy`** has the **best low-level status-bar engine**: ultra-minimal (25 Kotlin files), zero `INTERNET` permission, `minSdk 26`, single reused `96×96 ALPHA_8` bitmap (zero allocations per tick), `DisplayMode` (`BOTH` / `DOWNLOAD` / `UPLOAD`) directly inside the icon, screen-off pause (`ACTION_SCREEN_OFF`/`ON`), and auto-hide when offline. Its trade-off is having no history, no database, no per-app stats, and no unit toggle (SI bits/s only).

**Bottom line for your new app:** Combine **`speedy`'s battery- and memory-optimal core engine** + **`Darkstar085`'s comprehensive feature set, testing, and Android 16 readiness** + the missing capabilities **none of the three have** (active bandwidth speed tests, configurable units & refresh intervals, dual-SIM / custom billing cycles, Quick Settings tile, widgets, alerts, export, and floating overlay).

---

## 2. At-a-Glance Comparison

| Dimension | `ronyaburaihan/NetSpeedIndicator` | `Darkstar085/SpeedIndicator` | `driversti/speedy` |
|---|---|---|---|
| **Role** | Clean baseline | Most complete / feature-rich | Ultra-minimal engine |
| **Stars / Forks / Open Issues** | 8 / 0 / 0 | 7 / 3 / 6 | 1 / 1 / 2 |
| **Latest Activity / Releases** | July 2026 · No GitHub releases | Dec 2026 · **v5.1** (active CI/CD) | Apr 2026 · No GitHub releases |
| **License** | MIT | MIT | Apache-2.0 |
| **Kotlin Files / Test Files** | 69 / *(few)* | Much larger (multi-section UI) / **22** | 25 / 3 |
| **Min / Target / Compile SDK** | 28 / 36 / — | 28 / 37 / 37.2 | **26** / 35 / 36 |
| **Tech Stack** | Kotlin, Compose, M3, Hilt, Room, DataStore, WorkManager | Kotlin 2.4, Compose BOM 2026.12, M3, Hilt, Room, DataStore, WorkManager, JobScheduler, Lottie, Vitro | Kotlin 2.1, Compose, M3, Hilt, DataStore *(no Room, no WorkManager)* |
| **Architecture** | Clean Arch + MVVM (`presentation` / `domain` / `data` / `core`) | Clean Arch + MVVM (`core` / `data` / `domain` / `ui`) | 3-layer (`domain` / `data` / `service` / `ui`) |
| **FGS Type** | `dataSync` ⚠️ *(6h/24h cap on Android 15+)* | `specialUse` ✅ | `specialUse` ✅ |
| **Speed Sampling Clock** | `System.currentTimeMillis()` ⚠️ *(clock-jump bug)* | `SystemClock.elapsedRealtime()` ✅ | `SystemClock.elapsedRealtime()` ✅ |
| **Status Bar Icon Rendering** | New bitmap allocated every tick (`createBitmap`) | New bitmap allocated every tick (`createBitmap`) | **Single reused `96×96 ALPHA_8` bitmap** ✅ |
| **Default Units** | Binary `B/s, KB/s, MB/s, GB/s, TB/s` (1024-based) | Binary `B/s, KB/s, MB/s, GB/s, TB/s` (1024-based) | SI decimal `bps, Kbps, Mbps, Gbps` (1000-based) |
| **Icon Content Modes** | Download (with optional upload in body) | Download (with optional upload in body) | **`BOTH` (`↑`/`↓`), `DOWNLOAD`, or `UPLOAD`** in icon |
| **Notification Priority** | `PRIORITY_LOW` | `PRIORITY_HIGH` ⚠️ *(can be intrusive)* | Low-importance channel |
| **Screen-Off Pause** | ❌ Not found in service | ❌ Not found in service | ✅ Pauses on `ACTION_SCREEN_OFF`, resumes on `ACTION_SCREEN_ON` |
| **Auto-Hide When Offline** | ❌ | Grace period for transitions (`NETWORK_TRANSITION_GRACE_PERIOD_MS`) | ✅ Hides on `NetworkCallback.onLost` |
| **Has `INTERNET` Permission?** | ❌ *(offline-only, README notes it though)* | ✅ *(needed for GitHub updater)* | ❌ *(strictly offline-only)* |
| **Other Notable Permissions** | `PACKAGE_USAGE_STATS`, `POST_NOTIFICATIONS`, `RECEIVE_BOOT_COMPLETED`, `REQUEST_IGNORE_BATTERY_OPTIMIZATIONS` | Same + **`POST_PROMOTED_NOTIFICATIONS`**, **`REQUEST_INSTALL_PACKAGES`** | Minimal: `ACCESS_NETWORK_STATE`, `POST_NOTIFICATIONS`, `RECEIVE_BOOT_COMPLETED`, `REQUEST_IGNORE_BATTERY_OPTIMIZATIONS` |

---

## 3. Complete Feature Matrix

### Status Bar & Persistent Notification
| Feature | `ronyaburaihan` | `Darkstar085` | `speedy` |
|---|:---:|:---:|:---:|
| Live speed in status bar (notification small icon) | ✅ | ✅ | ✅ |
| Upload + download *stacked inside the icon itself* | ❌ | ❌ | ✅ (`↑`/`↓`) |
| Icon mode switch (`Both` / `Download` / `Upload`) | ❌ | ❌ | ✅ |
| Upload speed toggle in notification | ✅ | ✅ | ✅ (via `DisplayMode`) |
| Lock-screen visibility toggle | ✅ | ✅ | ❌ |
| Signal strength shown in notification | ✅ | ❌ *(removed)* | ❌ |
| Daily Wi-Fi / Mobile summary in notification | ✅ | ✅ | ❌ |
| Android 16 Promoted Notifications (`POST_PROMOTED_NOTIFICATIONS`) | ❌ | ✅ | ❌ |
| Auto-hide icon when offline / airplane mode | ❌ | Partial (grace period) | ✅ |
| Hide icon below speed threshold (idle hide) | ❌ | ❌ | ❌ |
| Configurable units (`B/s` vs `bps`, 1000 vs 1024) | ❌ | ❌ | ❌ |
| Configurable refresh interval (0.5s / 1s / 2s / 5s) | ❌ | ❌ | ❌ |
| Custom icon font / size / bold / decimal precision | ❌ | ❌ | ❌ |

### Speed Measurement & Accuracy
| Feature | `ronyaburaihan` | `Darkstar085` | `speedy` |
|---|:---:|:---:|:---:|
| Passive traffic rate (`TrafficStats`) | ✅ | ✅ | ✅ |
| Drift-corrected elapsed time (`elapsedRealtime`) | ❌ (`currentTimeMillis`) | ✅ | ✅ |
| Safe array-bounds coercion on huge values | Partial | ✅ (`coerceIn`) | ✅ (branch thresholds) |
| Overflow / reboot / negative-delta guard | Partial | ✅ | ✅ (unit tested) |
| Network-transition smoothing (Wi-Fi ↔ 5G) | ❌ | ✅ | ❌ |
| **Active bandwidth speed test (DL/UL/Ping/Jitter)** | ❌ | ❌ | ❌ |
| **Link / negotiated speed (`WifiInfo`, `NetworkCapabilities`)** | ❌ | ❌ | ❌ |
| **Per-app live speed (1s rate)** | ❌ | 🚧 Open Issue #15 | ❌ |
| **Exclude VPN / loopback / tethering double-counting** | ❌ | ❌ | ❌ |

### Data Usage & Analytics
| Feature | `ronyaburaihan` | `Darkstar085` | `speedy` |
|---|:---:|:---:|:---:|
| Live speed waveform / chart | ❌ | ✅ *(+ Issue #11 enhancements)* | ❌ |
| Peak speed tracking & session duration | Peak only | ✅ (+ daily reset countdown) | ❌ |
| Separate Wi-Fi & Mobile totals | ✅ | ✅ | ❌ |
| Download vs Upload byte split | ✅ | ✅ | ❌ |
| Historical usage logs | Current / Last / 3 months | **7-day, Monthly, 3-month** | ❌ |
| Per-app data usage (search, sort, Wi-Fi/Mobile) | ❌ | ✅ | ❌ |
| Custom billing cycle / reset day (e.g., 15th) | ❌ | ❌ | ❌ |
| Dual-SIM / per-subscription mobile tracking | ❌ | ❌ | ❌ |
| Data caps, warnings & daily/monthly budget alerts | ❌ | ❌ | ❌ |
| CSV / JSON export & backup/restore | ❌ | ❌ | ❌ |

### UI, System Integration & Reliability
| Feature | `ronyaburaihan` | `Darkstar085` | `speedy` |
|---|:---:|:---:|:---:|
| Material 3 + Dynamic Colors (Material You) | ✅ | ✅ | ✅ |
| Light / Dark / System theme | ✅ | ✅ | System/M3 |
| Pure Black OLED theme | ❌ | ✅ | ❌ |
| Preset / custom gradient accents & glassmorphism | ❌ | ✅ (Vitro 0.1.0) | ❌ |
| Floating nav bar & predictive back transitions | ❌ | ✅ | ❌ |
| Onboarding & guided permissions | ✅ | ✅ (+ Android 13+ restricted settings help) | Basic checklist |
| OEM Auto-start permission helper | ✅ | ✅ | ❌ |
| Auto-restart after boot | ✅ | ✅ | ✅ (`directBootAware="false"`) |
| Periodic service recovery watchdog | WorkManager (15 min) | WorkManager + JobScheduler (6 h) | ❌ |
| Screen-off sampling pause | ❌ | ❌ | ✅ |
| Quick Settings Tile (toggle / show current speed) | ❌ | ❌ | ❌ |
| Home-screen Widgets (Glance / RemoteViews) | ❌ | ❌ | ❌ |
| Floating overlay pill (for right-side/fullscreen) | ❌ | ❌ | ❌ |
| In-app self-updater (GitHub + SHA-256) | ❌ | ✅ | ❌ |
| Zero third-party trackers / ads | ✅ | ✅ | ✅ |

---

## 4. Deep-Dive Notes & Verified Code-Level Trade-Offs

### `ronyaburaihan/NetSpeedIndicator`
- **Strengths:** Straightforward Clean Architecture, clean separation of use cases/repositories, reads signal strength, omits `INTERNET` permission in the actual manifest (truly offline), uses `PRIORITY_LOW`.
- **Weaknesses / Bugs to Avoid:**
  - `foregroundServiceType="dataSync"` — Android 15+ strictly enforces a **6-hour daily timeout** on `dataSync` foreground services, killing continuous monitors!
  - Uses `System.currentTimeMillis()` for rate calculation — NTP/timezone adjustments can cause negative or massive spike readings.
  - Allocates a new `Bitmap` every second (unnecessary GC pressure).
  - README says `INTERNET` is required and `Target SDK 36 (Android 15)` *(API 36 is Android 16)*; no published GitHub releases.

### `Darkstar085/SpeedIndicator`
- **Strengths:** By far the most polished, actively shipped, and well-tested project (v5.1, 22 unit tests + Compose UI tests, CI release workflow, SHA-256 verified APK updates). Handles Android 13+ sideloaded restricted settings clearly (including Samsung One UI Auto Blocker). Already declares `POST_PROMOTED_NOTIFICATIONS` for Android 16 Live Updates.
- **Weaknesses / Open Issues to Watch:**
  - Uses `NotificationCompat.PRIORITY_HIGH` in `NotificationHelper` — if channel settings aren't strictly quiet, this risks intrusive heads-up/priority ranking.
  - Creates a new `Bitmap` every tick rather than reusing a single `ALPHA_8` buffer.
  - Doesn't pause sampling while the screen is off (unnecessary wake/CPU work).
  - Requests `INTERNET` + `REQUEST_INSTALL_PACKAGES` (acceptable for GitHub Releases, **incompatible with F-Droid's anti-feature/updater rules** unless stripped in an F-Droid flavor).
  - Active open issues show real-world edge cases worth preventing up front: `#14` racy init collector for `monitoringEnabled`, `#15` live 1s per-app rates, `#11` richer session speed chart.

### `driversti/speedy`
- **Strengths:** Cleanest low-level engine of the three. Single reused `96×96 ALPHA_8` bitmap (pixel-crisp on xxxhdpi and zero allocation per tick), `elapsedRealtime()` drift-corrected math, `ACTION_SCREEN_OFF`/`ON` pause/resume, `ConnectivityManager.NetworkCallback` offline hiding, zero `INTERNET` permission, lowest `minSdk` (26), Apache-2.0 license, clean unit tests for math & formatting edge cases.
- **Weaknesses / Open Issues:**
  - No usage persistence, history, per-app stats, themes, or unit customization.
  - Known open issue `#1`: missing `POST_NOTIFICATIONS` permission check before `NotificationManagerCompat.notify()`.
  - Known open issue `#2`: redundant `-v26` qualifier on `mipmap-anydpi`.
  - No `WorkManager` / watchdog recovery if an aggressive OEM kills the process.

---

## 5. Can You Measure Actual Network Speed? (Yes — 3 Distinct Methods)

Since you asked whether it's possible to measure actual network speed, Android supports **three fundamentally different measurements**. A comprehensive app should clearly separate them so users never confuse them:

| Method | What It Measures | Android API / Backend | Uses Data? | Battery | Notes |
|---|---|---|---|---|---|
| **1. Passive Throughput** *(all 3 repos)* | Real-time bytes/sec *currently* flowing through the device | `TrafficStats.getTotalRxBytes()` / `TxBytes()` + `NetworkStatsManager` for historical totals | **No** (0 B) | Very Low | Reads `0` when nothing is downloading. Watch out for VPN double-counting and interface resets. |
| **2. Link / Connection Rate** | Theoretical max speed negotiated with Wi-Fi router or cellular band | `WifiInfo.rxLinkSpeedMbps` / `txLinkSpeedMbps`, `NetworkCapabilities.linkDownstreamBandwidthKbps`, `TelephonyManager` (5G/LTE band, RSSI/RSRP) | **No** (0 B) | Negligible | Great for diagnosing weak Wi-Fi (e.g., 144 Mbps vs 1200 Mbps) without spending data. |
| **3. Active Bandwidth Speed Test** *(Ookla / Fast.com style)* | Actual max **Download**, **Upload**, **Ping (RTT)**, **Jitter**, **Packet Loss**, & **Bufferbloat** | HTTP/HTTPS streaming to **self-hosted or open endpoints** (e.g., [LibreSpeed](https://github.com/librespeed/speedtest-go), [Cloudflare Speed Test](https://speed.cloudflare.com/) endpoints, or **M-Lab NDT7**) | **Yes** (typically 20–200 MB per run) | High during test (5–20s) | Never run automatically in the background unless explicitly opted in on Wi-Fi. Needs `INTERNET` permission! |

> **Important privacy/distribution tip:** Because Method 3 (active speed test) and the GitHub self-updater require `INTERNET`, you can either:
> - Ship **one standard GitHub APK** (with active speed test + optional GitHub update checker + clear network-disclosure screen), **plus**
> - An optional **F-Droid / Offline flavor** (`offline` product flavor) with `INTERNET` & `REQUEST_INSTALL_PACKAGES` stripped at manifest level! That satisfies both power users and strict privacy/F-Droid users cleanly.

---

## 6. What Can Be Added to Improve All Three Repos (Prioritized)

### P0 — Core Engine & Accuracy (Must-Haves)
1. **Zero-allocation `ALPHA_8` icon renderer** (from `speedy`), extended with **customizable font, size, bold/outline, alignment, and unit styles** (`↑↓`, `DL only`, `UL only`, `Total`).
2. **Configurable units & notation:** Toggle `Bytes/s (KB/s, MB/s)` vs `bits/s (Kbps, Mbps)`, **SI (1000)** vs **Binary (1024)**, decimal precision (`0` / `1` / `2`), and fixed-width formatting (prevents status-bar icon jitter!).
3. **Configurable sampling interval** (`0.5s`, `1s`, `2s`, `5s`) with `SystemClock.elapsedRealtime()` drift correction and EMA/rolling smoothing option to reduce jumpy readings.
4. **Screen-off pause + offline auto-hide + idle threshold hide** (e.g., hide icon when speed < `1 KB/s` for `5s`, show again immediately on traffic).
5. **VPN / loopback / interface de-duplication** — read per-interface (`TrafficStats` + `ConnectivityManager` / `NetworkStatsManager`) cleanly so VPN apps (WireGuard, Tailscale, AdGuard) don't double-count traffic.
6. **Correct Android 14–16+ compliance:** `FOREGROUND_SERVICE_TYPE_SPECIAL_USE` (with manifest subtype property), `POST_NOTIFICATIONS` guard before every `notify()`, `PRIORITY_LOW` notification channel (never `HIGH`), and **Android 16 Promoted Live Updates** support (opt-in).
7. **Dual-layer reliability without draining battery:** `START_STICKY` + single `WorkManager` watchdog + OEM-specific Auto-Start/Battery-Optimization guide (Xiaomi/HyperOS, Samsung, OnePlus, Oppo, Vivo, Realme, Huawei).

### P1 — Comprehensive Monitoring Features
8. **Built-in Active Speed Test module** (Download, Upload, Ping, Jitter, Packet Loss, Loaded Latency/Bufferbloat) using open endpoints (LibreSpeed / Cloudflare / M-Lab NDT7), with **Wi-Fi-only warning**, **data-use estimator**, and saved **test history chart** (ISP/SSID/carrier/location-free tagging).
9. **Link Diagnostics Card:** Show Wi-Fi SSID/frequency (2.4/5/6 GHz)/link speed/RSSI or Cellular generation (4G/5G NR/NSA/SA), RSRP, SINR, carrier name, active VPN indicator, and local/public IP (public IP only when user taps "Check").
10. **Live Per-App Network Activity** (1s foreground refresh when Dashboard is open, finishing what `Darkstar085` #15 is exploring) + full historical per-app usage with search, sort, category/system-app filter, and background vs foreground usage split.
11. **Dual-SIM & Custom Billing Cycles:** Track SIM 1 and SIM 2 separately via `SubscriptionManager` + `NetworkStatsManager` subscriberId (where permitted across Android versions) and allow custom reset days (e.g., 1st, 15th, rolling 30 days).
12. **Smart Data Caps & Threshold Alerts:** Daily/monthly Mobile & Wi-Fi quotas with notification warnings at 75% / 90% / 100%, plus an optional "high background drain" alert when an app spikes unexpectedly.
13. **Interactive Historical Analytics:** Hour / Day / 7-day / Month / 3-month / Custom range charts (MPAndroidChart/Vico or custom Compose Canvas), breakdown by Wi-Fi vs Mobile vs Hotspot/Tethering, and **peak speed records**.

### P2 — System Integration, Power-User UX & Ecosystem
14. **Quick Settings Tile** (toggle monitoring on/off; optional tile subtitle showing today's usage or last speed test result).
15. **Home Screen Widgets (Jetpack Glance):** Compact live/last-known speed card, daily Wi-Fi vs Mobile ring/bar, and quick "Run Speed Test" button.
16. **Optional Floating Overlay Pill** (requires `SYSTEM_ALERT_WINDOW` opt-in): Draggable pill placed anywhere (including *next to Wi-Fi/battery on the right* or over full-screen games/video), with opacity, auto-fade, and per-app auto-hide.
17. **Export, Backup & Restore:** Export usage logs and speed-test history as **CSV / JSON**, plus full app settings backup/restore (no cloud account required).
18. **Localization & Accessibility:** Full RTL support, TalkBack semantics on charts/icons, tabular numerals (`tnum`), dynamic font scaling, Material You + Pure Black OLED theme.
19. **Privacy-Respecting Distribution:**
    - Reproducible release builds on GitHub Actions with SHA-256 checksums + optional GPG signing.
    - Built-in GitHub release checker (manual or periodic, opt-in) with SHA-256 verification.
    - `offline` build flavor for F-Droid (no `INTERNET`, no `REQUEST_INSTALL_PACKAGES`).
    - Zero analytics, zero crash-reporting SDKs (optional local crash log viewer + user-triggered share).

---

## 7. Proposed Architecture & Blueprint for Your New App

### Project Structure (Multi-Module or Clean Package Architecture)
Starting with a clean modularized Gradle setup (or single `:app` with strict package boundaries first, split into modules as it grows):

```text
NetSpeed/
├── app/                      # Navigation, MainActivity, DI wiring, flavors (full vs offline)
├── core/
│   ├── common/               # Result wrapper, dispatchers, clock abstraction (ElapsedClock)
│   ├── model/                # SpeedSample, DisplayMode, UnitSystem, UsageRecord, SpeedTestResult
│   ├── datastore/            # Preferences DataStore (all user settings)
│   ├── database/             # Room (daily/hourly usage, speed test history, alerts, snapshots)
│   └── network/              # TrafficStats sampler, NetworkStatsManager reader, ConnectivityCallback,
│                             # LinkInfo provider (Wi-Fi/Cellular), ActiveSpeedTestEngine
├── feature/
│   ├── dashboard/            # Live speed hero, waveform, link diagnostics, live per-app activity
│   ├── speedtest/            # Active DL/UL/Ping/Jitter gauge + saved test history
│   ├── history/              # Hourly/7d/Monthly/3m/Custom charts, CSV/JSON export, billing cycle
│   ├── appusage/             # Per-app breakdown (search, sort, system filter, Wi-Fi/Mobile/FG/BG)
│   ├── alerts/               # Data caps, SIM quotas, high-drain notifications
│   ├── onboarding/           # Guided permissions (Notifications, Usage Access, Battery, OEM Auto-Start, Android 13+ Restricted Settings)
│   └── settings/             # Status bar icon designer (live preview!), units, intervals, themes, backup, updater
├── service/
│   ├── monitor/              # SpeedMonitorService (SPECIAL_USE), ScreenStateReceiver, BootReceiver, WatchdogWorker
│   ├── notification/         # Zero-alloc ALPHA_8 SpeedIconRenderer, NotificationFactory (LOW + Android 16 Promoted option)
│   ├── tile/                 # SpeedTileService (Quick Settings)
│   ├── widget/               # Jetpack Glance home widgets
│   └── overlay/              # Optional floating overlay service (SYSTEM_ALERT_WINDOW)
└── updater/                  # GitHub Releases API client + SHA-256 verifier (excluded in `offline` flavor)
```

### Recommended Build Flavors
| Flavor | `INTERNET` | `REQUEST_INSTALL_PACKAGES` | Active Speed Test | Self-Updater | Distribution Target |
|---|:---:|:---:|:---:|:---:|---|
| **`full`** | ✅ (opt-in features only) | ✅ | ✅ | ✅ | GitHub Releases (direct APK) |
| **`offline`** | ❌ | ❌ | ❌ | ❌ | F-Droid / strict-privacy users |

### Recommended Tech Stack
- **Language / Build:** Kotlin 2.x, Gradle KTS + Version Catalog (`libs.versions.toml`), KSP
- **Android Targets:** `minSdk 26` (or `28` if you want cleaner `NetworkStatsManager` APIs), `compileSdk` / `targetSdk` latest stable
- **UI:** Jetpack Compose + Material 3 + Dynamic Color + Pure Black OLED + Jetpack Glance (widgets)
- **Charts:** Compose Canvas (or Vico) for live waveform & historical bars — lightweight, no heavy charting bloat
- **State / DI / Async:** Hilt, Kotlin Coroutines + `StateFlow` (single `@Singleton SpeedStateHolder` shared between service & UI, following `speedy`'s clean pattern!)
- **Persistence:** Room (structured time-series & test history) + Preferences DataStore (all settings, avoiding racy init collectors!)
- **Networking (only in `full` flavor):** OkHttp / Ktor streaming client (no third-party analytics SDKs) targeting LibreSpeed / Cloudflare / M-Lab NDT7
- **Testing:** JUnit + Coroutines Test + Robolectric + Compose UI Tests + **screenshot/snapshot tests for `SpeedIconRenderer`** across icon modes and densities

### Key Design Decisions Baked In (Avoiding All 3 Repos' Pitfalls)
- Single reused `ALPHA_8` bitmap in `SpeedIconRenderer` (96×96 default, scaled cleanly per density).
- `ElapsedClock` interface wrapping `SystemClock.elapsedRealtime()` for 100% deterministic unit testing.
- `SpeedMonitorService` uses `FOREGROUND_SERVICE_TYPE_SPECIAL_USE`, pauses sampling on `ACTION_SCREEN_OFF`, hides icon on offline/idle threshold, and respects `NETWORK_TRANSITION_GRACE_PERIOD_MS`.
- All `notify()` calls guarded by `POST_NOTIFICATIONS` permission check; notification channel defaults to `IMPORTANCE_LOW` (never `HIGH`).
- **Live icon preview** inside Settings so users see their exact status-bar bitmap as they tweak font, unit (`B/s` vs `bps`), precision, and `Both`/`DL`/`UL` mode.

---

## 8. Suggested Phased Roadmap

### Phase 1 — Core Engine & MVP (v0.1)
- Project scaffold (`full` & `offline` flavors), Hilt, DataStore, `ElapsedClock`, `SpeedCalculator`, `SpeedFormatter` (full unit/binary/SI matrix + unit tests).
- `SpeedMonitorService` (`specialUse`), zero-alloc `SpeedIconRenderer`, `NotificationFactory`, `ScreenStateReceiver`, `ConnectivityCallback`, `BootReceiver`, `WatchdogWorker`.
- Onboarding & Settings (units, refresh interval, `Both`/`DL`/`UL`, lock-screen visibility, idle-hide, live icon preview, theme + Pure Black OLED).
- Live Dashboard with waveform & peak speed.

### Phase 2 — Usage Analytics & App Tracking (v0.5)
- Room database with hourly/daily snapshots, midnight rollover, custom billing cycle.
- History screen (Day / 7d / Month / 3m / Custom) + CSV/JSON export.
- Per-app usage screen + live 1s foreground app activity.
- Link Diagnostics card (Wi-Fi frequency/link speed/RSSI, Cellular gen/RSRP, VPN status).

### Phase 3 — Active Speed Test & Ecosystem (v1.0)
- Active Speed Test screen (Download, Upload, Ping, Jitter, Packet Loss) with open server backend & saved history (`full` flavor).
- Data caps & threshold alerts + dual-SIM breakdown.
- Quick Settings Tile + Home-screen Glance widgets + optional Floating Overlay Pill.
- Android 16 Promoted Notification mode + GitHub Releases CI/CD + SHA-256 self-updater (`full` flavor) + F-Droid metadata (`offline` flavor).

---

## 9. Next Step
If you're happy with this blueprint, I can start **Phase 1** right here in `d:\01_VSI Academic\PhD Data\Coding\Python Coding\NetSpeed` — just let me know:
1. App name & package name (e.g., `com.example.netspeed`),
2. Whether you want **single-module** or **multi-module** right away,
3. Preferred speed-test backend for Phase 3 (**LibreSpeed**, **Cloudflare**, or **M-Lab NDT7**).
