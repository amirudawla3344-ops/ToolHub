# 🚀 ToolHub - Public Link & Unlimited Unrooted Tools Guide

## 📱 App Features for Unlimited Unrooted Tools

The app now searches **ALL unrooted tools from GitHub** with these enhancements:

### 🔍 Enhanced Search Commands
```
"Show me 500 tools"           → 500 tools (all categories)
"Show me 1000 tools"          → 1000 tools (max 5000+)
"Only unrooted tools"         → ONLY tools that work WITHOUT root
"Only unrooted net tools"     → Network tools, no root needed
"Only unrooted website tools" → Web tools, no root needed
"Show me termux tools"        → Tools made for Termux
"Show me proot tools"         → Tools using proot/userland
```

### 🎯 Unrooted Tool Detection
The AI Brain automatically detects unrooted tools by checking:
- ✅ **Keywords**: `termux`, `proot`, `userland`, `android`, `no root`, `bina root`
- ✅ **Languages**: Python, Go, Rust, JS/TS, Dart, Kotlin, Java (typically no root)
- ✅ **Topics**: `termux`, `android`, `proot`, `userland`, `no-root`
- ❌ **Excludes**: `root`, `sudo`, `capability`, `kernel`, `magisk`, `xposed`

### 📊 Unlimited Results
- **Pagination**: Up to 50 pages × 100 results = 5000+ tools per search
- **Multiple Queries**: Searches 10+ different GitHub queries per category
- **Deduplication**: Removes duplicate tools automatically
- **Caching**: Caches results for instant re-filtering

---

## 🌐 Creating a Public Download Link

### Option 1: GitHub Releases (Recommended - Free & Permanent)

#### Quick Setup (One-time):
```bash
# 1. Push to GitHub
git init
git add .
git commit -m "Initial ToolHub release"
git branch -M main
git remote add origin https://github.com/YOUR_USERNAME/ToolHub.git
git push -u origin main

# 2. Create a tag to trigger auto-build
git tag v1.0.0
git push origin v1.0.0
```

#### GitHub Actions will automatically:
1. ✅ Build debug & release APKs
2. ✅ Run tests & lint
3. ✅ Create GitHub Release with APKs
4. ✅ Generate permanent download links

#### Your Public Links Will Be:
```
📦 Release Page: https://github.com/YOUR_USERNAME/ToolHub/releases
📥 Direct APK:   https://github.com/YOUR_USERNAME/ToolHub/releases/download/v1.0.0/app-release.apk
📥 Debug APK:    https://github.com/YOUR_USERNAME/ToolHub/releases/download/v1.0.0/app-debug.apk
```

### Option 2: Firebase App Distribution (For Testing)

```bash
# 1. Install Firebase CLI
npm install -g firebase-tools
firebase login

# 2. Create Firebase project at console.firebase.google.com
# 3. Add Android app with package: com.toolhub
# 4. Get App ID from Project Settings

# 5. Deploy
firebase appdistribution:distribute app/build/outputs/apk/release/app-release.apk \
  --app YOUR_FIREBASE_APP_ID \
  --project YOUR_PROJECT_ID \
  --groups testers \
  --release-notes "ToolHub v1.0.0"
```

#### Firebase Links:
```
🔗 Console: https://console.firebase.google.com/project/YOUR_PROJECT_ID/appdistribution
📱 Tester Link: Sent via email to testers
```

### Option 3: Local Deploy Script

```bash
cd /home/kali/ToolHub
chmod +x deploy.sh

# Build & create GitHub Release
./deploy.sh release github

# Build & deploy to Firebase
./deploy.sh release firebase

# Just build locally
./deploy.sh debug local
```

---

## 📋 Complete Setup Checklist

### 1. GitHub Repository Setup
- [ ] Create GitHub repo: `ToolHub`
- [ ] Push code to `main` branch
- [ ] Enable GitHub Actions (Settings → Actions → General → Allow all)
- [ ] Create first tag: `git tag v1.0.0 && git push origin v1.0.0`

### 2. GitHub Actions Secrets (Optional)
Go to: `Settings → Secrets and variables → Actions → New repository secret`

| Secret Name | Value | Purpose |
|------------|-------|---------|
| `FIREBASE_TOKEN` | `firebase login:ci` output | Auto-deploy to Firebase |
| `FIREBASE_PROJECT_ID` | Your Firebase project ID | Firebase project |
| `FIREBASE_APP_ID` | `1:123:android:abc` | Android app in Firebase |
| `KEYSTORE_PASSWORD` | Your keystore password | Sign release APK |
| `KEY_PASSWORD` | Your key password | Sign release APK |

### 3. Sign Release APK (For Play Store)
```bash
# Generate keystore (one-time)
keytool -genkey -v -keystore release.keystore -alias toolhub -keyalg RSA -keysize 2048 -validity 10000

# Add to project root
cp release.keystool /home/kali/ToolHub/

# Add passwords to GitHub Secrets (see above)
```

---

## 🎯 Example Usage After Install

### User opens ToolHub → Types in chat:

| User Types | AI Brain Response |
|------------|-------------------|
| `"Show me 500 unrooted tools"` | Fetches 500 tools that work without root |
| `"Only net unrooted tools"` | Shows network tools (nmap, masscan, etc.) no root |
| `"Only website unrooted tools"` | Web scrapers, API clients, crawlers no root |
| `"Show me termux tools"` | Tools specifically for Termux |
| `"Get code for sqlmap"` | Shows original GitHub code for sqlmap |
| `"Run nmap"` | Checks Termux, installs if needed, runs it |

### Tool Card Shows:
```
┌─────────────────────────────────────┐
│ nmap                    ⭐ 45,000   │
│ ───────────────────────────────── │
│ Unroot Wala Hai (Bina root ke chalega) │
│ Ye Network Tool Hai. Network scanner... │
│ ───────────────────────────────── │
│ [Get Code] [Install/Run]          │
└─────────────────────────────────────┘
```

---

## 🔧 Advanced: Increase Search Limits

Edit `AiBrainService.kt` for more tools:

```kotlin
// In searchTools function:
val maxPages = if (count > 1000) 100 else 50  // More pages = more tools
val perPage = 100  // Max allowed by GitHub API

// Add more search queries in buildSearchQueries:
val moreQueries = listOf(
    "topic:cli-tool stars:>1",
    "topic:command-line-tool stars:>1",
    "topic:terminal-tool stars:>1",
    "language:python topic:tool stars:>1",
    "language:go topic:cli stars:>1",
    "language:rust topic:tool stars:>1",
)
```

---

## 📱 User Requirements

### Must Have:
1. **Android 7.0+** (API 24)
2. **Termux** from F-Droid: https://f-droid.org/packages/com.termux/
3. **Internet** for GitHub search

### Termux Setup (User runs once):
```bash
pkg update && pkg upgrade
pkg install git python go rust nodejs npm proot-distro
```

---

## 🎉 Summary

| Feature | Status |
|---------|--------|
| ✅ Unlimited unrooted tools from GitHub | **DONE** |
| ✅ Live search (no fixed list) | **DONE** |
| ✅ "Only unrooted" filter | **DONE** |
| ✅ 3D Dark Theme UI | **DONE** |
| ✅ Get original GitHub code | **DONE** |
| ✅ Install & Run via Termux | **DONE** |
| ✅ Public link via GitHub Releases | **READY** |
| ✅ Auto-build on tag push | **READY** |

**Next Step**: Push to GitHub and create first tag `v1.0.0` to get your permanent public download link!