# Contributing to HaystackDroid

Thank you for your interest in contributing to **HaystackDroid**! This is an experimental open-source project aimed at providing a native Android client for OpenHaystack and the Apple Find My network.

---

## How You Can Help

We welcome contributions of all kinds! Here are a few key areas where help is needed:

1. **Hardware & Device Compatibility Testing**:
   - Test the **"Broadcast as Phone Tag"** feature on your Android phone model (e.g., Google Pixel, Samsung Galaxy, OnePlus, Xiaomi).
   - Report whether your phone's Bluetooth chipset supports `BluetoothLeAdvertiser` and whether nearby iOS devices relay encrypted location reports.
2. **Bug Reports & Improvements**:
   - Report UI bugs, BLE scanner issues, or network fetch errors.
3. **Feature Enhancements**:
   - Improve Jetpack Compose UI/UX, add dark mode optimizations, or implement background Foreground Services for continuous BLE advertising.

---

## Building the Project

### Prerequisites
- **Android Studio**: Jellyfish (2024.1+) or newer
- **JDK**: JDK 21
- **Android SDK**: API 34 (Compile SDK), API 21+ (Min SDK)

### Build Commands
To build the debug APK locally:

- **Linux / macOS**:
  ```bash
  ./gradlew :app:assembleDebug
  ```

- **Windows**:
  ```cmd
  gradlew.bat :app:assembleDebug
  ```

Run unit tests:
```bash
gradlew.bat :app:test
```

---

## Reporting Bugs

1. Search existing GitHub Issues before opening a new one to avoid duplicates.
2. Provide your **Android device model**, **Android OS version**, and **steps to reproduce**.
3. Include relevant log output or stack traces if available.

### ⚠️ Critical Security & Privacy Rule
- **DO NOT post real keys or credentials**: Never include real private keys, Apple ID emails, or SearchParty tokens in issue descriptions, logs, or screenshots. Always replace credentials with placeholders (e.g., `0000000000000000000` or `user@example.com`).

---

## Pull Request Guidelines

1. Fork the repository and create a feature branch (`git checkout -b feature/my-feature`).
2. Keep commits concise and well-described.
3. Ensure the project builds cleanly without errors:
   ```bash
   gradlew.bat :app:assembleDebug :app:test
   ```
4. Open a Pull Request on GitHub and describe your changes.

Thank you for helping improve HaystackDroid!
