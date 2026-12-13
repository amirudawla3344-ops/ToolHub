#!/bin/bash

# ToolHub Build & Deploy Script
# Usage: ./deploy.sh [debug|release] [github|firebase|local]

set -e

PROJECT_DIR="/home/kali/ToolHub"
BUILD_TYPE="${1:-debug}"
DEPLOY_TARGET="${2:-local}"

echo "🔨 ToolHub Build & Deploy"
echo "========================="
echo "Build Type: $BUILD_TYPE"
echo "Deploy Target: $DEPLOY_TARGET"
echo ""

cd "$PROJECT_DIR"

# Check Java
if ! command -v java &> /dev/null; then
    echo "❌ Java not found. Installing OpenJDK 17..."
    sudo apt update && sudo apt install -y openjdk-17-jdk
    export JAVA_HOME=/usr/lib/jvm/java-17-openjdk-amd64
    export PATH=$JAVA_HOME/bin:$PATH
fi

echo "☕ Java: $(java -version 2>&1 | head -1)"

# Check Android SDK
if [ -z "$ANDROID_HOME" ]; then
    export ANDROID_HOME=$HOME/Android/Sdk
    export PATH=$PATH:$ANDROID_HOME/cmdline-tools/latest/bin:$ANDROID_HOME/platform-tools
fi

if [ ! -d "$ANDROID_HOME" ]; then
    echo "❌ Android SDK not found at $ANDROID_HOME"
    echo "Install Android Studio or command line tools"
    exit 1
fi

echo "📱 Android SDK: $ANDROID_HOME"

# Make gradlew executable
chmod +x gradlew

# Build
echo ""
echo "🏗️  Building $BUILD_TYPE APK..."

if [ "$BUILD_TYPE" = "release" ]; then
    ./gradlew assembleRelease --no-daemon
    APK_PATH="app/build/outputs/apk/release/app-release.apk"
else
    ./gradlew assembleDebug --no-daemon
    APK_PATH="app/build/outputs/apk/debug/app-debug.apk"
fi

if [ ! -f "$APK_PATH" ]; then
    echo "❌ Build failed - APK not found"
    exit 1
fi

APK_SIZE=$(du -h "$APK_PATH" | cut -f1)
echo "✅ Build successful! APK: $APK_PATH ($APK_SIZE)"

# Deploy
case $DEPLOY_TARGET in
    github)
        echo ""
        echo "📦 Creating GitHub Release..."
        
        if ! command -v gh &> /dev/null; then
            echo "Installing GitHub CLI..."
            curl -fsSL https://cli.github.com/packages/githubcli-archive-keyring.gpg | sudo dd of=/usr/share/keyrings/githubcli-archive-keyring.gpg
            echo "deb [arch=$(dpkg --print-architecture) signed-by=/usr/share/keyrings/githubcli-archive-keyring.gpg] https://cli.github.com/packages stable main" | sudo tee /etc/apt/sources.list.d/github-cli.list > /dev/null
            sudo apt update && sudo apt install -y gh
        fi
        
        # Check if logged in
        if ! gh auth status &> /dev/null; then
            echo "Please login to GitHub CLI first:"
            echo "  gh auth login"
            exit 1
        fi
        
        VERSION=$(grep "versionName" app/build.gradle.kts | sed 's/.*versionName = "\(.*\)".*/\1/')
        TAG="v$VERSION"
        
        echo "Creating release $TAG..."
        gh release create "$TAG" "$APK_PATH" \
            --title "ToolHub $VERSION" \
            --notes "🎯 ToolHub $VERSION - AI-powered tool discovery for Android
            
## Features
- 🤖 AI Brain chat interface (Hindi/English)
- 🔍 Live GitHub search for unlimited tools
- 📱 Unrooted tools priority (Termux compatible)
- 💻 Get original GitHub code
- ▶️ Install & run via Termux
- 🎨 3D dark theme UI

## Install
1. Download APK from assets below
2. Install on Android 7.0+
3. Install Termux from F-Droid
4. Open ToolHub and chat with AI Brain!

## Example Commands
- \"Show me 500 tools\"
- \"Only unrooted tools\" 
- \"Only net tools\"
- \"Only website tools\"
- \"Get code for nmap\"
- \"Run nmap\"

## Security
App only shows tools & code. User runs tools on own device with permission." \
            --latest
        
        RELEASE_URL=$(gh release view "$TAG" --json url -q .url)
        echo ""
        echo "🎉 Release created!"
        echo "📥 Public Download Link: $RELEASE_URL"
        echo "📱 Direct APK: $RELEASE_URL/releases/download/$TAG/$(basename $APK_PATH)"
        ;;
        
    firebase)
        echo ""
        echo "🔥 Deploying to Firebase App Distribution..."
        
        if ! command -v firebase &> /dev/null; then
            echo "Installing Firebase CLI..."
            npm install -g firebase-tools
        fi
        
        if ! firebase projects:list &> /dev/null; then
            echo "Please login to Firebase first:"
            echo "  firebase login"
            exit 1
        fi
        
        read -p "Enter Firebase Project ID: " PROJECT_ID
        read -p "Enter Firebase App ID (from console): " APP_ID
        read -p "Enter tester group (optional): " TESTER_GROUP
        
        firebase appdistribution:distribute "$APK_PATH" \
            --app "$APP_ID" \
            --project "$PROJECT_ID" \
            --groups "${TESTER_GROUP:-testers}" \
            --release-notes "ToolHub $(date +%Y-%m-%d) build"
        
        echo "✅ Deployed to Firebase App Distribution!"
        echo "🔗 Check Firebase Console for download link"
        ;;
        
    local|*)
        echo ""
        echo "📁 Local APK ready at: $APK_PATH"
        echo ""
        echo "To create a public link, you can:"
        echo "1. Upload to GitHub Releases (run: ./deploy.sh debug github)"
        echo "2. Upload to Firebase App Distribution (run: ./deploy.sh debug firebase)"
        echo "3. Host on any file sharing service"
        echo "4. Use ngrok for temporary local sharing:"
        echo "   npx ngrok http 8080  (after: python3 -m http.server 8080 --directory $(dirname $APK_PATH))"
        ;;
esac

echo ""
echo "✨ Done!"