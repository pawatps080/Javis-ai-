#!/usr/bin/env bash
# =====================================================================
#        STARK INDUSTRIES - J.A.R.V.I.S. MARK LXXXV
#              LINUX DEPLOYMENT INSTALLER
#       Supports Ubuntu, Debian, Arch Linux, Fedora, SteamOS
# =====================================================================

set -e

echo -e "\033[1;36m=====================================================================\033[0m"
echo -e "\033[1;33m       STARK INDUSTRIES - J.A.R.V.I.S. MARK LXXXV\033[0m"
echo -e "\033[1;36m             LINUX DEPLOYMENT ENGINE (WAYDROID / ADB)\033[0m"
echo -e "\033[1;36m=====================================================================\033[0m"
echo ""

# Find APK file
APK_FILE=""
CANDIDATES=("app-release.apk" "app-debug.apk" "app/build/outputs/apk/debug/app-debug.apk" "app/build/outputs/apk/release/app-release.apk")

for candidate in "${CANDIDATES[@]}"; do
    if [ -f "$candidate" ]; then
        APK_FILE="$candidate"
        break
    fi
done

if [ -z "$APK_FILE" ]; then
    echo -e "\033[1;31m[!] Error: No APK file detected in project directory.\033[0m"
    echo "    Export the APK from Google AI Studio settings menu and place it here."
    exit 1
fi

echo -e "\033[1;32m[+] Found APK: $APK_FILE\033[0m"

# Method 1: Check Waydroid
if command -v waydroid &> /dev/null; then
    echo -e "\033[1;34m[+] Waydroid container engine detected.\033[0m"
    echo "[+] Installing J.A.R.V.I.S. in Waydroid..."
    waydroid app install "$APK_FILE"
    echo -e "\033[1;32m[SUCCESS] Installation complete in Waydroid!\033[0m"
    echo "[+] Launching J.A.R.V.I.S. Holographic Interface..."
    waydroid app launch com.aistudio.jarvis.k7x9qp &
    exit 0
fi

# Method 2: Check ADB
if command -v adb &> /dev/null; then
    echo -e "\033[1;34m[+] ADB detected. Checking connected devices/emulators...\033[0m"
    adb devices
    echo "[+] Sideloading J.A.R.V.I.S. APK..."
    adb install -r -d "$APK_FILE"
    echo -e "\033[1;32m[SUCCESS] Installation complete via ADB!\033[0m"
    echo "[+] Launching J.A.R.V.I.S. HUD..."
    adb shell monkey -p com.aistudio.jarvis.k7x9qp 1
    exit 0
fi

echo -e "\033[1;33m[!] Neither Waydroid nor ADB was found on your Linux system.\033[0m"
echo "    To install Waydroid on Ubuntu/Debian:"
echo "      sudo apt install waydroid"
echo "    To install ADB:"
echo "      sudo apt install adb"
echo "    To install on Arch Linux:"
echo "      sudo pacman -S android-tools waydroid"
exit 1
