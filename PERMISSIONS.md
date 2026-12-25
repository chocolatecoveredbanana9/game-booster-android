# ANDROID PERMISSIONS DOCUMENTATION — GAME BOOSTER

GAME BOOSTER follows least-privilege Android design, explains sensitive permissions before requesting them, and uses public Android APIs only.

| Permission | Required? | Purpose |
|---|---|---|
| `INTERNET` | Yes | Measures real TCP 443 RTT latency, jitter, packet loss, and optional HTTPS speed tests. |
| `ACCESS_NETWORK_STATE` | Yes | Reads active connection type (Wi-Fi/Cellular/Ethernet/VPN), validation, captive portal, and DNS metadata via `ConnectivityManager`. |
| `ACCESS_WIFI_STATE` | Yes | Reads Wi-Fi link speed, band/frequency, signal strength (RSSI), and security protocol when permitted. |
| `SYSTEM_ALERT_WINDOW` | Optional (HUD only) | Draws the user-initiated Floating Gaming HUD over games and other apps. Requested via Android Settings only when the user enables the HUD. |
| `FOREGROUND_SERVICE` & `FOREGROUND_SERVICE_SPECIAL_USE` | Optional (HUD / Session) | Keeps the Floating Gaming HUD or optional active monitoring notification alive reliably on Android 8–15 (`PROPERTY_SPECIAL_USE_FGS_SUBTYPE` declared in `AndroidManifest.xml`). |
| `POST_NOTIFICATIONS` | Optional (Android 13+) | Displays persistent notification controls (Hide/Show, Expand, Stop) while the HUD or monitoring session runs. |
| `ACCESS_COARSE_LOCATION` / `ACCESS_FINE_LOCATION` | Optional (Security/Network) | Android 10+ masks Wi-Fi SSID and some protocol metadata unless location permission is granted. Only requested when the user taps the button on the Security screen. |
| `REQUEST_IGNORE_BATTERY_OPTIMIZATIONS` | Optional | Provides a shortcut in Settings to exempt the app from aggressive Doze killing during active gaming HUD sessions. |

## Package Visibility (`<queries>`)
Instead of requesting the broad `QUERY_ALL_PACKAGES` permission, `AndroidManifest.xml` declares a targeted `<queries>` filter for launchable activities (`ACTION_MAIN` + `CATEGORY_LAUNCHER`). This allows **My Games** to discover installed games using `ApplicationInfo.CATEGORY_GAME` and let users manually add launchable apps.

## Android Platform Restrictions (Honest Disclosure)
- **CPU Utilization (`/proc/stat`):** Blocked by SELinux for third-party apps on most Android 8+ devices. The app displays `UNAVAILABLE ON THIS DEVICE` if restricted.
- **GPU Utilization:** Android exposes no public API for system-wide GPU load. Vendor sysfs nodes are checked read-only and otherwise marked `UNAVAILABLE ON THIS DEVICE`.
- **SoC / Skin Temperature (°C):** Often blocked by SELinux; the app shows real battery temperature (°C) and `PowerManager` Thermal Status (Android 10+) instead of inventing numbers.
- **Background Game Launch Detection:** Android restricts silently intercepting third-party app launches from the background. Profiles & auto-HUD activate reliably when games are launched from **My Games**.
- **Wi-Fi Security Inspection:** Passive inspection of public connection metadata cannot detect all malware, rogue hotspots, ARP spoofing, or encrypted traffic attacks.
