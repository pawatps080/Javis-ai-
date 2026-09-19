<#
.SYNOPSIS
    J.A.R.V.I.S. Mark LXXXV - Windows 10/11 Automated PowerShell Sideload Installer
.DESCRIPTION
    Detects ADB, connects to Windows Subsystem for Android (WSA) or local PC emulator,
    installs the APK, and launches the application.
#>

Write-Host "=====================================================================" -ForegroundColor Cyan
Write-Host "     STARK INDUSTRIES - J.A.R.V.I.S. MARK LXXXV" -ForegroundColor Yellow
Write-Host "         WINDOWS 10 & 11 POWERSHELL INSTALLER" -ForegroundColor Cyan
Write-Host "=====================================================================" -ForegroundColor Cyan
Write-Host ""

# Check for ADB
$adbPath = Get-Command adb -ErrorAction SilentlyContinue
if (-not $adbPath) {
    Write-Warning "[!] ADB command not found in PATH."
    Write-Host "    To install Android Platform Tools via winget:" -ForegroundColor Gray
    Write-Host "    winget install Google.PlatformTools" -ForegroundColor White
    Write-Host ""
    Write-Host "    Alternatively, drag and drop the APK into BlueStacks, LDPlayer, or WSA-Pacman." -ForegroundColor Green
    Read-Host "Press Enter to exit"
    exit 1
}

Write-Host "[+] ADB located at: $($adbPath.Source)" -ForegroundColor Green

# Connect to WSA
Write-Host "[+] Connecting to Windows Subsystem for Android (127.0.0.1:58526)..." -ForegroundColor Cyan
adb connect 127.0.0.1:58526 | Out-Null

# Locate APK
$apkCandidates = @(
    "app-release.apk",
    "app-debug.apk",
    ".\app\build\outputs\apk\debug\app-debug.apk",
    ".\app\build\outputs\apk\release\app-release.apk"
)

$targetApk = $null
foreach ($candidate in $apkCandidates) {
    if (Test-Path $candidate) {
        $targetApk = $candidate
        break
    }
}

if (-not $targetApk) {
    Write-Warning "[!] No APK file found in current workspace directory."
    Write-Host "    Please export the APK from AI Studio and place it in this folder." -ForegroundColor Yellow
    Read-Host "Press Enter to exit"
    exit 1
}

Write-Host "[+] Found APK: $targetApk" -ForegroundColor Green
Write-Host "[+] Sideloading J.A.R.V.I.S. onto Windows..." -ForegroundColor Cyan

$installResult = adb install -r -d $targetApk
Write-Host $installResult

if ($LASTEXITCODE -eq 0) {
    Write-Host ""
    Write-Host "[SUCCESS] J.A.R.V.I.S. successfully installed on Windows PC!" -ForegroundColor Green
    Write-Host "[+] Launching Stark HUD..." -ForegroundColor Cyan
    adb shell monkey -p com.aistudio.jarvis.k7x9qp 1 | Out-Null
} else {
    Write-Error "[!] Installation failed. Ensure WSA Developer Mode or PC Emulator is running."
}

Write-Host "=====================================================================" -ForegroundColor Cyan
