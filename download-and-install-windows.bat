@echo off
title J.A.R.V.I.S. MARK LXXXV - Windows 10/11 Deployment Installer
color 0B
cls
echo =====================================================================
echo       STARK INDUSTRIES - J.A.R.V.I.S. MARK LXXXV
echo             WINDOWS 10 & 11 DEPLOYMENT INSTALLER
echo =====================================================================
echo.

:: 1. Check for ADB
where adb >nul 2>nul
if %errorlevel% neq 0 (
    echo [!] WARNING: 'adb' was not found in your system PATH.
    echo     Please install Android Platform Tools or add it to PATH.
    echo.
    echo     Alternatively, if using BlueStacks, LDPlayer, or Nox:
    echo     Drag and drop 'app-release.apk' directly into the emulator!
    echo.
    pause
    exit /b 1
)

echo [+] ADB detected successfully.
echo [+] Attempting connection to Windows Subsystem for Android (WSA)...
adb connect 127.0.0.1:58526 >nul 2>nul

echo [+] Searching for APK file...
if exist "app-release.apk" (
    set APK_FILE=app-release.apk
) else if exist "app-debug.apk" (
    set APK_FILE=app-debug.apk
) else if exist "app\build\outputs\apk\debug\app-debug.apk" (
    set APK_FILE=app\build\outputs\apk\debug\app-debug.apk
) else (
    echo [!] No APK file found in the current folder.
    echo     Please export the APK from AI Studio and place it in this folder.
    echo.
    pause
    exit /b 1
)

echo [+] Found APK: %APK_FILE%
echo [+] Sideloading J.A.R.V.I.S. to Windows...
adb install -r -d "%APK_FILE%"
if %errorlevel% neq 0 (
    echo [!] Installation failed. Make sure your Windows WSA or Android emulator is running.
    pause
    exit /b 1
)

echo.
echo =====================================================================
echo [SUCCESS] J.A.R.V.I.S. MARK LXXXV installed on your Windows PC!
echo =====================================================================
echo Launching holographic HUD...
adb shell monkey -p com.aistudio.jarvis.k7x9qp 1 >nul 2>nul
echo Done.
pause
