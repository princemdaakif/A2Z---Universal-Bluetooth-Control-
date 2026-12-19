# ERD CONTROL

<!-- ERD_BADGES:START -->
[![Android CI Build](https://github.com/princemdaakif/A2Z---Universal-Bluetooth-Control-/actions/workflows/android-build.yml/badge.svg)](https://github.com/princemdaakif/A2Z---Universal-Bluetooth-Control-/actions/workflows/android-build.yml)
[![Auto Release](https://github.com/princemdaakif/A2Z---Universal-Bluetooth-Control-/actions/workflows/auto-release.yml/badge.svg)](https://github.com/princemdaakif/A2Z---Universal-Bluetooth-Control-/actions/workflows/auto-release.yml)
[![Latest Release](https://img.shields.io/github/v/release/princemdaakif/A2Z---Universal-Bluetooth-Control-?color=00F0FF&style=for-the-badge&label=Latest%20Release)](https://github.com/princemdaakif/A2Z---Universal-Bluetooth-Control-/releases/latest)
[![Latest APK Version](https://img.shields.io/badge/APK-v1.0.1-B026FF?style=for-the-badge&logo=android&logoColor=white)](https://github.com/princemdaakif/A2Z---Universal-Bluetooth-Control-/releases/latest)
[![License](https://img.shields.io/github/license/princemdaakif/A2Z---Universal-Bluetooth-Control-?color=00FF9C&style=for-the-badge)](https://github.com/princemdaakif/A2Z---Universal-Bluetooth-Control-/blob/main/LICENSE)
![Platform](https://img.shields.io/badge/Android-API%2024--37-00F0FF?style=for-the-badge&logo=android&logoColor=white)
<!-- ERD_BADGES:END -->

**Universal Bluetooth Audio Control Center** — built natively in Kotlin and Jetpack Compose with an AMOLED cyberpunk HUD, dual Classic/BLE radar discovery, honest battery telemetry, phone-side equalizer DSP, read-only GATT inspection, and zero cloud or API-key dependencies.

---

## Project Overview

ERD CONTROL is an offline-first Android application designed to inspect, organize, monitor, and control standard Bluetooth audio hardware across brands and form factors. Rather than locking discovery to a single headset model, its multi-signal classifier evaluates Bluetooth Class of Device (CoD), advertised service UUIDs, BLE manufacturer Company IDs, OUI prefixes, GATT Device Information Service values, and model signatures.

**Core Reliability Principles:**
- No fabricated connection states, battery percentages, or proprietary features.
- Unavailable battery fields render honestly as `N/A`.
- Unverified device-side features display `NOT SUPPORTED BY THIS DEVICE`.
- GATT inspection is strictly read-only on standard Bluetooth SIG characteristics (`0x180F`, `0x180A`).

---

## Features

| Module | Screen | Description |
| :--- | :--- | :--- |
| **Home Dashboard** | `HomeDashboardScreen` | Cyberpunk hero card, active link spotlight, sound-wave visualizer, telemetry counters, and universal device cards. |
| **Device Scanner** | `DeviceScannerScreen` | Animated 60 FPS Bluetooth radar plotting live RSSI blips with Classic, BLE, and Dual scan modes plus 10-category filtering. |
| **Connected Device** | `ConnectedDeviceScreen` | Hardware metadata, active audio profiles, verified capability matrix, and Apple AirPods standard-audio disclosure. |
| **Audio Controls** | `AudioControlsScreen` | Play/Pause, Previous, Next, volume slider, Up/Down/Mute, and live `AudioManager` output routing switcher. |
| **Battery Monitor** | `BatteryMonitorScreen` | Radial gauge, L/R/Case slots (`N/A` when unexposed), Room-backed history chart, and low-battery notifications. |
| **Equalizer** | `EqualizerScreen` | Phone-side Android `AudioEffect` DSP (`Equalizer`, `BassBoost`, `Virtualizer`) with 7 built-in presets and custom preset saving. |
| **Device Diagnostics** | `DiagnosticsScreen` | Read-only GATT service/characteristic inspector with `READ`/`WRITE`/`NOTIFY`/`INDICATE` flags and TXT/JSON export via `FileProvider`. |
| **Device Library** | `DeviceLibraryScreen` | Offline Room SQLite catalog with search, favorites, custom aliases/notes, and independent capability database viewer. |
| **Settings** | `SettingsScreen` | Jetpack DataStore preferences, runtime permission matrix, scan duration control, and local history cleanup. |
| **About** | `AboutScreen` | Offline privacy pledge, supported audio categories, and modular `DeviceProtocolRegistry` plugin inspector. |

---

## Supported Bluetooth Device Categories

1. **TWS Earbuds**
2. **Wireless Earbuds**
3. **Neckbands**
4. **Apple AirPods** *(standard A2DP/HFP/AVRCP audio only — see Compatibility Limitations)*
5. **Bluetooth Headphones**
6. **Bluetooth Speakers**
7. **Party Speakers**
8. **Portable Speakers**
9. **Car Bluetooth Audio Systems**
10. **Other Compatible Bluetooth Audio Devices**

---

## Screenshots

Screenshots can be added to a `docs/screenshots/` directory once captured from a physical Android device or streaming preview:

| Home Dashboard | Device Scanner Radar | Battery Monitor | Diagnostics Inspector |
| :---: | :---: | :---: | :---: |
| _Coming soon_ | _Coming soon_ | _Coming soon_ | _Coming soon_ |

---

## Technology Stack

| Layer | Technology |
| :--- | :--- |
| **Language** | Kotlin (`2.4.21`) |
| **UI Framework** | Jetpack Compose + Material 3 + custom 60 FPS Canvas HUD |
| **Architecture** | MVVM (`AndroidViewModel` + `StateFlow` + Repository pattern) |
| **Navigation** | Navigation Compose (`NavigationBar` on phones, `NavigationRail` on wide screens) |
| **Local Persistence** | Room SQLite (devices, battery history, capability records, EQ presets) + Jetpack DataStore (settings) |
| **Audio & Bluetooth** | Android Bluetooth Classic/BLE APIs, `BluetoothProfile` (A2DP/HFP), `BluetoothGatt`, `AudioManager`, `AudioEffect` |
| **Typography** | Locally bundled Google Fonts (`Orbitron`, `Space Grotesk`, `JetBrains Mono`) |
| **Build System** | Gradle `9.3.1` (Kotlin DSL) + Android Gradle Plugin `9.1.1` + KSP |
| **Testing** | JUnit 4 + Robolectric (`4.16.1`) |
| **CI/CD** | GitHub Actions (`android-build.yml`, `auto-release.yml`, `android-release.yml`) |

---

## Android Requirements

- **Minimum SDK:** Android 7.0 Nougat (API 24)
- **Target / Compile SDK:** API 37
- **Java Compatibility:** Source/Target Java 11 (compiled with JDK 21)
- **Hardware:** Bluetooth / Bluetooth LE adapter recommended for scanning and GATT inspection
- **Root Required:** No
- **Internet / Account / API Keys Required:** No (100% offline-first core)

---

## APK Download Instructions

<!-- ERD_DOWNLOAD:START -->
- **Latest Version:** `v1.0.1`
- **Latest Release Link:** [https://github.com/princemdaakif/A2Z---Universal-Bluetooth-Control-/releases/latest](https://github.com/princemdaakif/A2Z---Universal-Bluetooth-Control-/releases/latest)
- **Latest CI Build Artifacts:** [https://github.com/princemdaakif/A2Z---Universal-Bluetooth-Control-/actions/workflows/android-build.yml](https://github.com/princemdaakif/A2Z---Universal-Bluetooth-Control-/actions/workflows/android-build.yml)
- **Direct APK Download (v1.0.1 — Unsigned Release (signing secrets not configured)):** [ERD-CONTROL-v1.0.1-unsigned.apk](https://github.com/princemdaakif/A2Z---Universal-Bluetooth-Control-/releases/download/v1.0.1/ERD-CONTROL-v1.0.1-unsigned.apk)
<!-- ERD_DOWNLOAD:END -->

---

## Installation Instructions

1. Download the `.apk` file from **GitHub Releases** (recommended) or **GitHub Actions Artifacts** (extract the `.zip` archive first).
2. On your Android device, open the downloaded APK file.
3. If prompted, allow **Install unknown apps** for your browser or file manager.
4. Launch **ERD Control** and grant **Nearby devices** (`BLUETOOTH_SCAN` & `BLUETOOTH_CONNECT`) permissions when requested.
5. *(Optional)* Grant **Notifications** permission on Android 13+ to receive low-battery alerts.

---

## Build Instructions

### Local Build (CLI)

Prerequisites: **JDK 21** and **Android SDK** (`ANDROID_SDK_ROOT` configured).

```bash
# 1. Verify Gradle wrapper
chmod +x gradlew
./gradlew --version

# 2. Run unit & Robolectric tests
./gradlew :app:testDebugUnitTest

# 3. Build Debug APK (requires debug.keystore at project root or generate one via keytool)
./gradlew :app:assembleDebug
```

Debug APK output path:
```text
app/build/outputs/apk/debug/app-debug.apk
```

### Custom Version Overrides

Override version metadata without editing Gradle files:

```bash
./gradlew :app:assembleDebug -PappVersionCode=10200 -PappVersionName=1.2.0
```

---

## Permissions Explanation

| Permission | API Scope | Why It Is Needed |
| :--- | :--- | :--- |
| `BLUETOOTH_SCAN` (`neverForLocation`) | Android 12+ (API 31+) | Discover nearby Bluetooth Classic & BLE audio hardware without requiring GPS location. |
| `BLUETOOTH_CONNECT` | Android 12+ (API 31+) | Read paired device list, names, profiles, battery level, and inspect GATT services. |
| `BLUETOOTH` / `BLUETOOTH_ADMIN` | Android 11 and below | Legacy Bluetooth discovery and paired device access. |
| `ACCESS_FINE_LOCATION` / `ACCESS_COARSE_LOCATION` | Android 11 and below | Required by legacy Android OS versions to receive Bluetooth scan results. |
| `POST_NOTIFICATIONS` | Android 13+ (API 33+) | Optional runtime permission to display low-battery notifications. |
| `MODIFY_AUDIO_SETTINGS` | All versions | Adjust media volume, mute state, and phone-side audio routing settings. |

No broad storage permissions (`READ_MEDIA_IMAGES`, `WRITE_EXTERNAL_STORAGE`) are used. Diagnostic TXT/JSON exports share securely via `FileProvider`.

---

## Compatibility Limitations

- **Apple AirPods on Android:** AirPods function as standard Bluetooth audio devices (A2DP/HFP/AVRCP). Apple restricts proprietary ANC toggles, Spatial Audio, dual/case battery reporting, Find My, and firmware updates from third-party Android apps.
- **Phone-Side Equalizer:** The built-in Equalizer modifies Android's global audio mix (`AudioEffect` session `0`) on the phone. It does **not** alter a Bluetooth device's internal firmware EQ, and certain media apps or OEM Bluetooth stacks may bypass global session `0` effects.
- **Programmatic Connect / Disconnect:** Modern Android releases restrict third-party apps from forcibly invoking hidden `BluetoothA2dp.connect()`/`disconnect()` APIs. When restricted, ERD Control safely opens the system Bluetooth settings panel.
- **Proprietary Vendor Features:** ANC, Transparency, Gaming Mode, Touch Customization, Multipoint, and In-Ear Detection remain locked as `NOT SUPPORTED BY THIS DEVICE` unless verified support exists in the protocol registry or capability database.
- **GATT Inspection:** Classic-only Bluetooth speakers and older car stereos may not expose a BLE GATT server; read-only GATT inspection will report this cleanly without crashing.

---

## Troubleshooting

- **No devices appear in Scanner:** Confirm Bluetooth is enabled, `BLUETOOTH_SCAN` and `BLUETOOTH_CONNECT` are granted, and the audio device is powered on or in pairing mode.
- **Battery shows `N/A`:** The headset/speaker does not report battery via HFP/OS APIs or standard GATT Battery Service (`0x180F`).
- **Equalizer has no audible effect:** Ensure the master DSP switch is enabled, check whether your OEM allows global session `0` `AudioEffect` processing, and test with another media app.
- **Unsigned release APK warning in CI:** Configure all four repository secrets (`ANDROID_KEYSTORE_BASE64`, `ANDROID_KEYSTORE_PASSWORD`, `ANDROID_KEY_ALIAS`, `ANDROID_KEY_PASSWORD`) in GitHub **Settings -> Secrets and variables -> Actions**.

---

## GitHub Actions Build Information

<!-- ERD_BUILD_INFO:START -->
| Metric | Value |
| :--- | :--- |
| Repository | [`princemdaakif/A2Z---Universal-Bluetooth-Control-`](https://github.com/princemdaakif/A2Z---Universal-Bluetooth-Control-) |
| Base `versionName` | `1.0.0` |
| Base `versionCode` | `1` |
| Last CI Metadata Sync | `2026-12-19` |
| Actions Dashboard | [https://github.com/princemdaakif/A2Z---Universal-Bluetooth-Control-/actions](https://github.com/princemdaakif/A2Z---Universal-Bluetooth-Control-/actions) |
<!-- ERD_BUILD_INFO:END -->

### Required Repository Secrets (for Signed Releases)

| Secret Name | Purpose |
| :--- | :--- |
| `ANDROID_KEYSTORE_BASE64` | Base64-encoded contents of your release `.jks`/`.keystore` file. |
| `ANDROID_KEYSTORE_PASSWORD` | Password for the release keystore. |
| `ANDROID_KEY_ALIAS` | Alias name of your signing key inside the keystore. |
| `ANDROID_KEY_PASSWORD` | Password for the signing key alias. |

> Never commit `.jks` or `.keystore` files or passwords into the repository. If any secret is missing, workflows clearly log a warning and build an explicitly labeled **unsigned** APK instead of falsely reporting a signed release.

---

## Release History

<!-- ERD_RELEASE_HISTORY:START -->
| Version | Date (UTC) | Signing | APK Asset |
| :--- | :--- | :--- | :--- |
| `v1.0.1` | 2026-12-19 | Unsigned | [ERD-CONTROL-v1.0.1-unsigned.apk](https://github.com/princemdaakif/A2Z---Universal-Bluetooth-Control-/releases/download/v1.0.1/ERD-CONTROL-v1.0.1-unsigned.apk) |
<!-- ERD_RELEASE_HISTORY:END -->

---

## License

This project is licensed under the **MIT License** — see the [LICENSE](LICENSE) file for full details.
