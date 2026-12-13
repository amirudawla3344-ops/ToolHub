# ToolHub - 3D AI-Powered Tool Discovery App

A beautiful, modern 3D Android app that lets you discover, install, and run CLI tools from GitHub using natural language chat with an AI Brain.

## Features

### 🎯 AI Brain Chat Interface
- Talk to the Brain in simple Hindi/English
- "Show me 300 tools" - Shows 300 tools at once (no lag)
- "Only net tools" - Filters to network tools only
- "Only unroot tools" - Shows tools that work without root
- "Only website tools" - Shows web scraping/API tools

### 🔍 Live GitHub Search
- Searches GitHub in real-time for tools
- No fixed/old lists - always fresh results
- Each tool shows:
  1. **Tool Name**
  2. **Root Status** - "Root Wala Hai" or "Unroot Wala Hai"
  3. **One-line Description** - "Ye Tool Net Check Karta Hai"

### 💻 Get Original Code
- Fetches ORIGINAL code from GitHub (not AI-generated)
- Shows README and source files
- Copy to clipboard ready

### ▶️ Run Tools via Termux
- Checks if tool is already installed in Termux
- If installed: Shows "Run" button, executes directly
- If not installed: Shows "Install" button
- Installs from GitHub, then shows "Run"

### 🎨 3D Modern Design
- Dark theme with animated gradients
- Floating particles background
- 3D card rotations on drag
- Smooth spring animations
- Mobile-friendly, no lag with 300+ tools

## Requirements

- Android 7.0 (API 24) or higher
- **Termux** installed (for running tools)
- Internet connection (for GitHub search)

## Build Instructions

### Prerequisites
- Android Studio Koala (2024.1.1) or later
- JDK 17
- Android SDK 34

### Building the App

1. **Clone/Navigate to project:**
   ```bash
   cd ToolHub
   ```

2. **Build Debug APK:**
   ```bash
   ./gradlew assembleDebug
   ```
   Output: `app/build/outputs/apk/debug/app-debug.apk`

3. **Build Release APK:**
   ```bash
   ./gradlew assembleRelease
   ```
   Note: Requires `release.keystore` and environment variables:
   - `KEYSTORE_PASSWORD`
   - `KEY_PASSWORD`

4. **Install on Device:**
   ```bash
   adb install app/build/outputs/apk/debug/app-debug.apk
   ```

### Using Termux
The app requires **Termux** to run tools. Install from:
- **F-Droid** (recommended): https://f-droid.org/packages/com.termux/
- **GitHub Releases**: https://github.com/termux/termux-app/releases

In Termux, run:
```bash
pkg update && pkg upgrade
pkg install git python go rust nodejs npm
```

## Usage Examples

### Chat with AI Brain:
```
You: "Show me 300 tools"
Brain: Shows 300 tools with name, root status, description

You: "Only net tools"
Brain: Filters to network tools only

You: "Only unroot tools"
Brain: Shows only tools that work without root

You: "Only website tools"
Brain: Shows web scrapers, API clients, crawlers

You: "Get code for nmap"
Brain: Fetches original nmap GitHub code

You: "Run nmap"
Brain: Checks Termux, installs if needed, runs it
```

## Architecture

```
ToolHub/
├── app/
│   ├── src/main/java/com/toolhub/
│   │   ├── ai/              # AI Brain natural language processing
│   │   ├── model/           # Room entities, DAOs, Repository
│   │   ├── network/         # Retrofit GitHub API
│   │   ├── service/         # Tool installation service
│   │   ├── ui/              # Jetpack Compose 3D UI
│   │   └── util/            # Termux integration
│   └── build.gradle.kts
├── build.gradle.kts
├── settings.gradle.kts
└── gradle.properties
```

### Key Components:

1. **AiBrainService** - Processes natural language, searches GitHub, categorizes tools
2. **GitHubApiService** - Retrofit interface for GitHub REST API
3. **ToolRepository** - Room database for caching tools and chat history
4. **TermuxManager** - Handles tool installation/execution via Termux
5. **ToolHubScreen** - 3D Compose UI with animations

## Permissions

- `INTERNET` - GitHub API access
- `FOREGROUND_SERVICE` - Background tool installation
- `REQUEST_INSTALL_PACKAGES` - APK installation (if needed)
- `MANAGE_EXTERNAL_STORAGE` - Tool file access

## Security Notes

⚠️ **Important**: This app does NOT hack or attack anything. It only:
- Searches GitHub for open-source tools
- Shows original code from repositories
- Helps install/run tools in Termux (user's own device)
- User must have permission to run tools on their device

## License

MIT License - Feel free to use and modify.

## Contributing

1. Fork the repository
2. Create feature branch
3. Commit changes
4. Push to branch
5. Open Pull Request

## Support

For issues, check:
- Termux is installed and updated
- Internet connection for GitHub API
- Android 7.0+ required
- Grant storage permissions if prompted