@echo off
title J.A.R.V.I.S. MARK LXXXV - GitHub Deployment Engine
color 0B
cls
echo =====================================================================
echo       STARK INDUSTRIES - J.A.R.V.I.S. MARK LXXXV
echo               ONE-CLICK GITHUB DEPLOYER
echo =====================================================================
echo.

where git >nul 2>nul
if %errorlevel% neq 0 (
    echo [!] ERROR: Git is not installed or not in your Windows PATH.
    echo     Download and install Git from https://git-scm.com/
    pause
    exit /b 1
)

set REPO_URL=%1

if not exist ".git" (
    echo [+] Initializing local Git repository...
    git init
    git branch -M main
) else (
    echo [+] Existing Git repository detected.
)

if "%REPO_URL%"=="" (
    echo [+] Please enter your GitHub repository URL:
    echo     (Create one first at https://github.com/new if needed)
    set /p REPO_URL="Repository URL (e.g. https://github.com/username/jarvis-hud.git): "
)

if "%REPO_URL%"=="" (
    echo [!] ERROR: No repository URL provided.
    pause
    exit /b 1
)

git remote | findstr "origin" >nul 2>nul
if %errorlevel% equ 0 (
    echo [+] Updating remote 'origin' to %REPO_URL%...
    git remote set-url origin %REPO_URL%
) else (
    echo [+] Adding remote 'origin' %REPO_URL%...
    git remote add origin %REPO_URL%
)

echo [+] Staging all project files...
git add .

echo [+] Committing project codebase...
git commit -m "Deploy J.A.R.V.I.S. Mark LXXXV with GitHub Actions CI/CD & multi-platform support"

git branch -M main

echo [+] Pushing to GitHub (main branch)...
git push -u origin main
if %errorlevel% neq 0 (
    echo.
    echo [!] Push failed. Please check your GitHub credentials or repository permissions.
    pause
    exit /b 1
)

echo.
echo =====================================================================
echo [SUCCESS] J.A.R.V.I.S. successfully deployed to GitHub!
echo =====================================================================
echo Check your repository: %REPO_URL%
echo Click the 'Actions' tab in GitHub to watch the automated APK build.
echo.
pause
