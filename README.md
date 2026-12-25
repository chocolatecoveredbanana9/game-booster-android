# GAME BOOSTER — Native Android Gaming Utility

A complete, production-structured native Android application built with **Kotlin**, **Jetpack Compose**, **Material 3**, **MVVM Clean Architecture**, **Room**, and **DataStore Preferences**.

## Design Philosophy — Honest Engineering
- **ZERO fake statistics:** When Android blocks a metric through public API restrictions (e.g., `/proc/stat` CPU utilization on Android 8+ SELinux or system-wide GPU utilization), the app honestly displays **`UNAVAILABLE ON THIS DEVICE`** instead of inventing numbers.
- **No unrealistic promises:** Performance modes adjust real telemetry sampling intervals, HUD update cadence, ping frequency, and actionable recommendations. The app does **not** claim to overclock CPUs/GPUs, force-close background apps, or reroute game servers.
- **Modern Android compatibility:** Targets **Android 15 (API 35)** with minimum **Android 8.0 (API 26)**, zero root access, zero hidden APIs.

## Key Features
1. **Home Dashboard:** Live RAM usage/available, battery percentage, battery temperature, thermal status, CPU/GPU honesty indicators, real TCP latency, animated gauges, and Canvas line charts.
2. **Floating Gaming HUD:** Genuine `WindowManager` overlay foreground service with drag repositioning, transparency slider, size scaling, compact/expanded modes, hide-to-pill toggle, and customizable metric toggles persisted in DataStore.
3. **Gaming Performance Modes:** `LOW POWER`, `BALANCED`, and `PERFORMANCE` modes with animated status indicators that genuinely alter polling cadence and HUD refresh rates.
4. **My Games Library:** `PackageManager` discovery using modern Android 11+ `<queries>` declarations, `CATEGORY_GAME` tagging, manual add/remove dialog, Room-persisted per-game profiles, and one-tap profile + HUD game launching.
5. **Network Diagnostics:** Real TCP 443 RTT ping probes, jitter (mean absolute deviation), packet loss, stability rating, Wi-Fi metadata, DNS/Private DNS inspection, server latency comparison, and controlled HTTPS throughput tests (`speed.cloudflare.com`).
6. **Wi-Fi Security Scanner:** Passive inspection of current connection security protocol (API 31+), open/WEP/WPA detection, DNS/Private DNS check, captive portal status, VPN detection, GREEN/ORANGE/RED verdict with explanations, and shareable text report.
7. **Six-Section Bottom Navigation:** HOME, GAMES, MODES, NETWORK, SECURITY, SETTINGS.
8. **Settings:** Full DataStore-backed HUD customization, default gaming mode, refresh interval override, notifications preference, dark theme styles, permission management hub, and battery optimization shortcut.

## Tech Stack
- **Language:** Kotlin 2.0.21
- **UI:** Jetpack Compose (BOM 2024.10.01) + Material 3
- **Navigation:** Navigation Compose 2.8.4
- **Database:** Room 2.6.1 (KSP)
- **Preferences:** DataStore Preferences 1.1.1
- **Async:** Kotlin Coroutines & StateFlow
- **Build System:** Gradle 8.9 (Kotlin DSL) + AGP 8.7.3

## Project Structure
```
GAME_BOOSTER/
├── app/
│   ├── build.gradle.kts
│   ├── proguard-rules.pro
│   └── src/
│       ├── main/
│       │   ├── AndroidManifest.xml
│       │   ├── res/ (drawables, adaptive icons, PNG mipmaps, values, xml)
│       │   └── java/com/gamebooster/app/
│       │       ├── di/
│       │       ├── domain/ (model, repository, usecase)
│       │       ├── data/ (database, datastore, repository)
│       │       ├── monitoring/ (cpu, gpu, memory, battery, temperature, network)
│       │       ├── permissions/
│       │       ├── service/ (FloatingHudService, MonitoringService)
│       │       ├── utils/
│       │       └── presentation/ (theme, navigation, components, screens)
│       └── test/ (JUnit unit tests)
├── gradle/ (libs.versions.toml, wrapper)
├── build.gradle.kts
├── settings.gradle.kts
├── gradle.properties
├── BUILD_INSTRUCTIONS.md
└── PERMISSIONS.md
```

## Install & Build (No Android Studio Needed)
- **Fastest:** Install the pre-built, signed & R8-optimized **`GAME_BOOSTER.apk`** (~1.7 MB) directly on any Android 8.0+ (API 26+) device.
- **Cloud rebuilds:** Push to GitHub and download fresh APKs from `.github/workflows/build-apk.yml`.
- **One-click CLI rebuild:** Run `./build-apk.sh` (Linux/macOS) or `build-apk.bat` (Windows) with just JDK 17 + Android Command-Line Tools.
- See [BUILD_INSTRUCTIONS.md](BUILD_INSTRUCTIONS.md) for full details and [PERMISSIONS.md](PERMISSIONS.md) for a complete breakdown of declared Android permissions.
