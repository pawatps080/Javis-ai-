#!/usr/bin/env bash
# =====================================================================
#        STARK INDUSTRIES - J.A.R.V.I.S. MARK LXXXV
#             GITHUB DEPLOYMENT ENGINE
# =====================================================================

set -e

echo -e "\033[1;36m=====================================================================\033[0m"
echo -e "\033[1;33m       STARK INDUSTRIES - J.A.R.V.I.S. MARK LXXXV\033[0m"
echo -e "\033[1;36m              ONE-COMMAND GITHUB DEPLOYER\033[0m"
echo -e "\033[1;36m=====================================================================\033[0m"
echo ""

REPO_URL="$1"

# 1. Check if git is installed
if ! command -v git &> /dev/null; then
    echo -e "\033[1;31m[!] Error: 'git' is not installed or not in PATH.\033[0m"
    exit 1
fi

# 2. Check if git repo exists, if not initialize
if [ ! -d ".git" ]; then
    echo -e "\033[1;34m[+] Initializing local Git repository...\033[0m"
    git init
    git branch -M main
else
    echo -e "\033[1;32m[+] Git repository already initialized.\033[0m"
fi

# 3. Prompt for remote URL if not supplied as argument
if [ -z "$REPO_URL" ]; then
    EXISTING_REMOTE=$(git remote get-url origin 2>/dev/null || true)
    if [ -n "$EXISTING_REMOTE" ]; then
        echo -e "\033[1;32m[+] Current remote origin:\033[0m $EXISTING_REMOTE"
        read -p "Use this repository URL? (Y/n): " CONFIRM
        if [[ "$CONFIRM" =~ ^[Nn]$ ]]; then
            read -p "Enter your GitHub repository URL (e.g. https://github.com/username/jarvis-hud.git): " REPO_URL
        else
            REPO_URL="$EXISTING_REMOTE"
        fi
    else
        echo -e "\033[1;33mPlease create an empty repository on https://github.com/new\033[0m"
        read -p "Enter your GitHub repository URL (e.g. https://github.com/username/jarvis-hud.git): " REPO_URL
    fi
fi

if [ -z "$REPO_URL" ]; then
    echo -e "\033[1;31m[!] Error: No repository URL provided.\033[0m"
    exit 1
fi

# 4. Configure remote origin
if git remote | grep -q "origin"; then
    echo -e "\033[1;34m[+] Updating remote 'origin' to:\033[0m $REPO_URL"
    git remote set-url origin "$REPO_URL"
else
    echo -e "\033[1;34m[+] Adding remote 'origin':\033[0m $REPO_URL"
    git remote add origin "$REPO_URL"
fi

# 5. Stage files (ignoring build artifacts as defined in .gitignore)
echo -e "\033[1;34m[+] Staging project files...\033[0m"
git add .

# 6. Commit changes
COMMIT_MSG="${2:-"Deploy J.A.R.V.I.S. Mark LXXXV multi-platform edition with GitHub Actions CI/CD"}"
if git status --porcelain | grep -q .; then
    echo -e "\033[1;34m[+] Committing changes:\033[0m $COMMIT_MSG"
    git commit -m "$COMMIT_MSG"
else
    echo -e "\033[1;33m[!] Working tree clean, nothing new to commit.\033[0m"
fi

# 7. Set branch to main and push
git branch -M main
echo -e "\033[1;34m[+] Pushing codebase to GitHub...\033[0m"
git push -u origin main

echo ""
echo -e "\033[1;32m=====================================================================\033[0m"
echo -e "\033[1;32m[SUCCESS] J.A.R.V.I.S. successfully deployed to GitHub!\033[0m"
echo -e "\033[1;32m=====================================================================\033[0m"
echo -e "Next steps:"
echo -e " 1. Visit your repository: \033[1;36m$REPO_URL\033[0m"
echo -e " 2. Click the \033[1;33m'Actions'\033[0m tab to watch GitHub build your universal APKs automatically."
echo -e " 3. Under \033[1;33m'Artifacts'\033[0m or \033[1;33m'Releases'\033[0m, download the ready-to-run package for Android, Windows, and Linux."
echo -e " 4. (Optional) Add your GEMINI_API_KEY in GitHub Settings -> Secrets and variables -> Actions."
