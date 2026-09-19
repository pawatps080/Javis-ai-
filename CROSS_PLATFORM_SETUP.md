# J.A.R.V.I.S. MARK LXXXV - Multi-Platform Deployment Guide

Run **J.A.R.V.I.S.** across three major platforms: **Windows 10 & 11**, **Linux (Ubuntu, Debian, Fedora, Arch)**, and **Android**.

---

## 1. WINDOWS 10 / 11 (PC Desktop Edition)

### Method A: Windows Subsystem for Android (WSA) (Windows 11)
Runs as a native desktop window with hardware GPU acceleration, resizable window, and Start Menu integration.

1. Enable **Developer Mode** in the Windows Subsystem for Android Settings app.
2. Note the IP/Port (default: `127.0.0.1:58526`).
3. Connect and install the APK via PowerShell or Command Prompt:
   ```powershell
   adb connect 127.0.0.1:58526
   adb install -r app-release.apk
   ```
4. Or simply run the automated PowerShell script:
   ```powershell
   powershell -ExecutionPolicy Bypass -File .\install-windows.ps1
   ```
5. Or double-click `download-and-install-windows.bat`.

### Method B: PC Android Emulators (Windows 10 / 11)
Compatible with any Windows 10 or 11 desktop or laptop:
1. Install **BlueStacks 5**, **LDPlayer 9**, or **Google Play Games PC**.
2. Drag and drop `app-release.apk` into the emulator window.
3. Launch J.A.R.V.I.S. in full-screen desktop HUD mode.

---

## 2. LINUX (Ubuntu, Debian, Fedora, Arch, SteamOS)

### Method A: Waydroid (Native Linux Container)
Waydroid runs Android applications inside an LXC container directly on the Linux kernel with native Wayland/X11 rendering:
1. Start Waydroid session:
   ```bash
   waydroid session start &
   ```
2. Install the APK:
   ```bash
   waydroid app install app-release.apk
   ```
3. Run the automated script:
   ```bash
   chmod +x install-linux.sh
   ./install-linux.sh
   ```
4. (Optional) Copy `jarvis-hud.desktop` to `~/.local/share/applications/` to launch J.A.R.V.I.S. directly from GNOME, KDE, or your Linux app launcher.

### Method B: ADB Sideload (Linux)
```bash
sudo apt install adb   # On Debian/Ubuntu
adb install -r app-release.apk
adb shell monkey -p com.aistudio.jarvis.k7x9qp 1
```

---

## 3. ANDROID (Phones, Tablets, Foldables)

### How to Download from Google AI Studio
1. In the upper-right corner of Google AI Studio, click the **Settings / Menu** icon.
2. Click **Export as APK** or **Download Project ZIP**.
3. Install the `.apk` on any device running **Android 7.0 (API 24)** up to **Android 16**.
4. Sideload via USB / Wi-Fi debugging:
   ```bash
   adb install -r -d app-release.apk
   ```

---

## System Architecture Support
- **ARM64 (aarch64)**: Android mobile devices, Snapdragon X Elite Windows laptops, ARM Linux.
- **x86_64 (amd64)**: Standard Intel/AMD Windows 10/11 PCs, Linux desktop workstations.
- **armeabi-v7a & x86**: 32-bit legacy devices and older virtual machines.
