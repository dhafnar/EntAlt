# EntAlt

EntAlt is an unofficial native Android client for **Entia** smart home systems, built as a hobby project using coding agents (mostly from the Gemini 4 family) and not affiliated with or endorsed by Entia (**use at your own risk**).

It works both as an app on Android phones and tablets and as a wall-mount unit app, where `1:1` (`480×480`) screens automatically switch to a dedicated clock-first screen (made for the wall-mounted unit used in **Židanov kvart**).

Mind that as a hobby project, the codebase has not been manually reviewed and the automated tests were also written and run by the coding agents, while the built app itself has been manually tested and confirmed working.

## Download & Installation

> [!IMPORTANT]
> **[Download EntAlt 0.14.0 APK (`EntAlt-0.14.0-optimized.apk`)](output/apk/EntAlt-0.14.0-optimized.apk)**
> Android 8.0+ (API 26), R8-minified, development-signed · [`SHA-256`](output/apk/EntAlt-0.14.0-optimized.apk.sha256): `0af64a9993df2810b871445eacef82f97a974a9f91d059a276fbcab96ba63fa0`

1. Download the APK above onto your Android device or wall-mounted unit and open it to install (allow installs from unknown sources if prompted), or install over ADB:
   ```sh
   adb install -r output/apk/EntAlt-0.14.0-optimized.apk
   ```
2. Launch EntAlt and sign in using the **username and password assigned to you by Entia** (or choose **Explore the demo home** to preview the interface offline).

> [!TIP]
> To transfer the `.apk` file wirelessly to the wall-mounted unit, you can use the **Send files to TV** app from the Google Play Store.

## Previews

| Wall-Mount Unit (`480×480`) | Wall-Mount Unit (Settings) |
| --- | --- |
| ![Wall-mount unit](docs/previews/wall-panel-clock.jpg) | ![Wall-mount settings](docs/previews/wall-panel-settings.png) |

| Pixel Phone (Room Controls) | Pixel Phone (Rooms Overview) |
| --- | --- |
| ![Pixel phone room controls](docs/previews/pixel-phone-room.png) | ![Pixel phone rooms overview](docs/previews/pixel-phone-rooms.png) |

## Features

- **Android Phone, Tablet & Widget**:
  - Per-room controls for lights, blinds (top-down slider with presets), climate (target temperature and mode, with optional **Hide Cool mode**), and whole-home HRV ventilation.
  - Optional **Open-Meteo** outdoor air temperature setting (`Sensor`, `Both`, or `Weather` with city search and presets) alongside or instead of the Entia outdoor sensor.
  - Encrypted credential storage via Android Keystore (`AES/GCM/NoPadding`) with automatic token renewal.
  - Local **Philips Hue** Bridge (CLIP v2) pairing to link bulbs/rooms/zones to Entia switches (preserving sibling bulb states on shared outlets) or add standalone Hue lights.
  - Responsive home-screen widget that adapts to resized launcher dimensions (`1×1` up to `4×3+`).
  - English and Slovenian UI (`System`, `English`, or `Slovenščina` in Settings).
- **Special `480×480` Wall-Mount Screen**:
  - Ambient dark clock face (`HH:mm`), week progress slider, and large indoor/outdoor temperatures.
  - Fixed-position bottom **Heating rooms bar** highlighting actively heating rooms (red background, black text), toggleable in **Settings**.
  - Optional **Panel child lock** in **Settings** requiring a 1.5-second hold on the clock face to unlock controls.

## Repository Structure

```text
.
├── android/     # Native Android Gradle project (Kotlin)
├── docs/        # Architecture plan, checkpoint notes, previews, and legacy Swagger docs
├── output/apk/  # Packaged optimized APK and SHA-256 checksum
└── scripts/     # Local build and verification helper scripts
```

## Building from Source

Open `android/` in Android Studio or build with Android SDK 36 and JDK 17+:

```sh
cd android
./gradlew :app:testDebugUnitTest :app:testOptimizedUnitTest :app:assembleDebug :app:assembleOptimized :app:lintDebug :app:lintOptimized
```

- Debug APK: `android/app/build/outputs/apk/debug/app-debug.apk`
- Optimized APK: `android/app/build/outputs/apk/optimized/app-optimized.apk`

## Acknowledgements & Sources

- **[HomeAssistant-Entia](https://github.com/dsoklic/HomeAssistant-Entia)** by `@dsoklic`: primary protocol reference for authentication, `/flat` and `/flat/device` snapshots, `/rt` writes, WebSocket events, and device/attribute mappings.
- **Entia API V1 Documentation** (`https://api.entia.si/doc/`, archived snapshot in [`docs/api/entia/`](docs/api/entia/)): supplementary REST schema reference.
- **Philips Hue CLIP API v2**: local Hue Bridge discovery and HTTPS control.

## Security Notes

Credentials, Hue application keys, and signing keystores are never committed to source control.
