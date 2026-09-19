# J.A.R.V.I.S. Mark LXXXV — Holographic AI HUD & Assistant

[![Build & Deploy](https://github.com/actions/starter-workflows/actions/workflows/android.yml/badge.svg)](https://github.com)
[![Platform](https://img.shields.io/badge/Platform-Android%20%7C%20Windows%2010%2F11%20%7C%20Linux-00E5FF.svg)](https://github.com)
[![Engine](https://img.shields.io/badge/AI%20Engine-Gemini%202.5%20Flash-FFD700.svg)](https://ai.google.dev/)
[![Language](https://img.shields.io/badge/Language-Kotlin%20%2F%20Compose-7F52FF.svg)](https://kotlinlang.org/)
[![License](https://img.shields.io/badge/License-MIT-green.svg)](LICENSE)

An autonomous, multi-platform Iron Man Mark LXXXV tactical HUD assistant engineered with **Jetpack Compose**, **Kotlin Coroutines**, and **Google Gemini Flash Voice AI**. Built to run seamlessly across **Android (Mobile & Tablet)**, **Windows 10/11 (PC Desktop)**, and **Linux (Waydroid & Workstations)**.

---

## ⚡ Key Features

- **Gemini Flash Voice AI Core**: Real-time conversational AI assistant responding as J.A.R.V.I.S., Friday, or Veronica with natural acoustic feedback and hands-free microphone input.
- **Arc Reactor Telemetry Engine**: Interactive animated canvas visualizer with pulsing magnetic coils, core frequency monitors, and holographic arc glow.
- **Crypto & Financial Matrix**: Real-time ticker rates for Stark Industries assets, Bitcoin, Ethereum, and market indicators.
- **Atmospheric Weather Radar**: Live meteorological telemetry, barometric pressure, UV index, and tactical conditions.
- **Hardware & Sensor Telemetry**: Battery voltage, thermals, storage, camera tactical scanner, device orientation, and flashlight controls.
- **Procedural Sound FX Synthesizer**: Low-latency PCM harmonic audio feedback crafted specifically for tactical sci-fi HUD operations.
- **Multi-Platform Deployment**: Native support for Android, Windows Subsystem for Android (WSA), PC emulators, and Linux Waydroid containers.

---

## 🚀 One-Command Deployment to GitHub

Deploy this entire codebase to your GitHub repository with one command:

### On Linux / macOS / Git Bash:
```bash
chmod +x deploy-to-github.sh
./deploy-to-github.sh https://github.com/YOUR_USERNAME/jarvis-mark-lxxxv.git
```

### On Windows Command Prompt:
```cmd
deploy-to-github.bat https://github.com/YOUR_USERNAME/jarvis-mark-lxxxv.git
```

### Or Manual Git Commands:
```bash
git init
git add .
git commit -m "Initial J.A.R.V.I.S. Mark LXXXV release"
git branch -M main
git remote add origin https://github.com/YOUR_USERNAME/jarvis-mark-lxxxv.git
git push -u origin main
```

---

## 🤖 Automated CI/CD (GitHub Actions)

A GitHub Actions workflow is included at `.github/workflows/deploy.yml`:
1. Every `git push` to `main` automatically runs tests and compiles the **Universal APK**.
2. Download the built APK immediately from the **Actions** tab under **Artifacts**.
3. Pushing a version tag (e.g. `git tag v1.0.0 && git push origin v1.0.0`) automatically creates a official **GitHub Release** with download links for Android, Windows, and Linux packages.

### Secrets Configuration (Optional)
To enable real Gemini AI responses in automated builds:
1. Navigate to your GitHub repository **Settings** -> **Secrets and variables** -> **Actions**.
2. Add a new repository secret named `GEMINI_API_KEY` with your Google AI Studio API key.

---

## 💻 Multi-Platform Installation Guide

| Platform | Recommended Execution Method | Quick Command |
| :--- | :--- | :--- |
| **Windows 11** | Windows Subsystem for Android (WSA) | `powershell -File .\install-windows.ps1` |
| **Windows 10/11** | BlueStacks 5 / LDPlayer 9 / PC Emulator | Drag and drop `jarvis.apk` into emulator |
| **Linux** | Waydroid Native LXC Container | `bash install-linux.sh` |
| **Linux Workstation** | ADB USB / Wireless Sideload | `adb install -r jarvis.apk` |
| **Android** | Universal APK (Phones, Foldables, Tablets) | Tap to install or `adb install -r jarvis.apk` |

For deep-dive setup instructions, refer to [`CROSS_PLATFORM_SETUP.md`](CROSS_PLATFORM_SETUP.md).

---

## 🛠️ Local Build Instructions

To build and compile locally using Gradle:

```bash
# Clone the repository
git clone https://github.com/YOUR_USERNAME/jarvis-mark-lxxxv.git
cd jarvis-mark-lxxxv

# Run Robolectric unit tests
./gradlew :app:testDebugUnitTest

# Build Debug APK
./gradlew :app:assembleDebug

# The APK will be located at:
# app/build/outputs/apk/debug/app-debug.apk
```

---

## 🛡️ License & Architecture

- **Minimum SDK**: Android 7.0 Nougat (API 24)
- **Target SDK**: Android 16 (API 36)
- **Architecture Support**: `arm64-v8a`, `armeabi-v7a`, `x86_64`, `x86`
- **UI Framework**: Jetpack Compose with Material Design 3
- Inspired by the Stark Industries holographic Mark LXXXV interface.
