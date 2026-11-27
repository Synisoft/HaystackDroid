# 📡 HaystackDroid

> **Unofficial Kotlin Port of OpenHaystack Mobile**

[![Android](https://img.shields.io/badge/Platform-Android_API_21%2B-brightgreen.svg)](https://developer.android.com)
[![Kotlin](https://img.shields.io/badge/Language-Kotlin-blue.svg)](https://kotlinlang.org)
[![Compose](https://img.shields.io/badge/UI-Jetpack_Compose-blueviolet.svg)](https://developer.android.com/jetpack/compose)
[![License: AGPL v3](https://img.shields.io/badge/License-AGPLv3-blue.svg)](LICENSE)

HaystackDroid is an experimental, unofficial Kotlin port of OpenHaystack Mobile for Android (built with Jetpack Compose). It generates and manages OpenHaystack-compatible cryptographic tag keys, provides an experimental feature to broadcast BLE advertisements directly from your phone, and fetches & decrypts location reports from Apple's crowdsourced Find My network.

## Status

**Experimental.** This project is created for testing and educational purposes. It is an independent open-source project and is **not** affiliated with, endorsed by, or sponsored by Apple Inc.

## Requirements

- **Android Studio**: Jellyfish (2024.1) or higher
- **JDK**: JDK 21 (or Android Studio bundled JDK)
- **Android SDK**: Android API level 34 (Compile SDK), Minimum API level 21
- **Gradle**: Gradle 8.5 (configured via Gradle Wrapper)

## Building the Project

To build the debug APK using the Gradle Wrapper:

- **Linux / macOS**:
  ```bash
  ./gradlew :app:assembleDebug
  ```

- **Windows**:
  ```cmd
  gradlew.bat :app:assembleDebug
  ```

The compiled APK will be output to `app/build/outputs/apk/debug/app-debug.apk`.

## Installation

Install the debug APK on a connected Android device or emulator via ADB:

```bash
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

## Usage Guide

1. **Add a Tag**:
   - Tap **"Add Tag"** in the app to create a new tag.
   - The app auto-generates a new NIST P-224 cryptographic key pair (Advertised Key, Public Key, and Private Key).
2. **Broadcast / Hardware Flashing**:
   - **Broadcast as Phone Tag (Experimental)**: Toggle the broadcast switch on a tag to transmit its Find My BLE payload directly from your phone's Bluetooth transmitter.
   - **External Hardware (Recommended)**: Alternatively, copy the **Advertised Key (Hex)** and flash it to an ESP32 or nRF52 board running OpenHaystack firmware for reliable, continuous operation.
3. **Configure Apple Credentials**:
   - Navigate to the **Settings** tab.
   - Enter your **Apple ID** and **SearchParty Token** (and optional custom Anisette proxy URL) to authenticate with Apple's `gateway.icloud.com` endpoint.
4. **Fetch & View Location Reports**:
   - Tap the **Refresh** button on the dashboard to fetch encrypted location reports from Apple's SearchParty network.
   - OpenHaystack decrypts the location reports on-device using your private key and displays the coordinates on the interactive **OpenStreetMap** view.

## Limitations

- **Find My App Compatibility**: Custom OpenHaystack tags do **not** appear in Apple's official iOS Find My app's *Items* tab. Locations appear exclusively inside this app.
- **Experimental Phone BLE Advertising**: Bluetooth LE peripheral advertising from Android phones is device-dependent, hardware-specific, and may be unreliable across different phone chipsets or power-saving modes. A dedicated ESP32 or nRF52 tag running OpenHaystack firmware is recommended.
- **Unofficial Endpoints**: Find My location report fetching relies on Apple's internal SearchParty network API, which can change or stop working at any time without notice.
- **Latency**: Location reports depend on nearby iPhones/iPads detecting your tag's BLE broadcast and relaying encrypted coordinates. Updates may take minutes to hours.

## Legal & Safety Notice

- **Anti-Stalking Policy**: Use this app **only** on personal items you legally own. Do not use this application or any tracking tags to stalk, monitor, or track other people or property without explicit consent.
- **Key Storage Security**: Exported JSON files contain unencrypted NIST P-224 private keys. Anyone with access to your private key file can decrypt your tag's location reports. Store exported backup files securely.
- **Credential Privacy**: Treat your Apple ID and SearchParty tokens as sensitive credentials. Do not commit or share token files publicly.

## Credits

This application is an unofficial native Android port inspired by and built upon the concepts introduced by the [OpenHaystack project](https://github.com/seemoo-lab/openhaystack) developed by SEEMOO at Technische Universität Darmstadt.

## License

Licensed under the [GNU Affero General Public License v3.0 (AGPLv3)](LICENSE).
