# Bento Launcher

A native **Kotlin + Jetpack Compose (Material 3)** Android home screen launcher inspired by the single-page glassy Bento home screen featured in Android Police (*"I ditched my Android launcher for one Claude built; my home screen has never worked better"*).

## Features

- **Single-Page Glassy Bento Grid**: Translucent frosted tiles layered directly over your live system wallpaper with adaptive Material You dynamic color accents (Android 12+).
- **Usage-Based Dynamic Tile Sizing**: Automatically promotes your top 2 apps of the day to Large (`2×2`) hero tiles with screen-time duration badges (`1h 36m`), the next 4 to Medium (`2×1`) tiles, and remaining pinned apps to a compact `1×1` row. Refreshes hourly to preserve battery and resets daily at **4:00 AM** (requires optional Android Usage Access permission; works gracefully in pinned mode without it).
- **Signature `DotGothic16` Header with Live Weather Strip**:
  - Time-of-day greeting, Calendar-linked uppercase date, oversized `DotGothic16` clock (tap to open Alarms).
  - **Live Weather + Battery Strip**: Single-line Open-Meteo weather summary (no API key required, configurable city & °C/°F, hourly cache, tap opens your Weather app) alongside live battery % and charging state.
- **High Refresh Rate & Smooth 120Hz Scrolling**: Explicitly requests the display's maximum supported refresh rate mode (90Hz / 120Hz / 144Hz), pre-warms app icons into a 450-slot memory cache with O(1) synchronous cache hits, and ships as an R8-optimized release APK.
- **Third-Party Android Icon Pack Support**: Auto-discovers installed ADW, Nova, Apex, and GO Launcher compatible icon packs, parses `appfilter.xml` (`res/xml` or `assets`), and hot-reloads icons across the Home Bento grid, Dock, and App Drawer.
- **Customizable Quick Action Bento Tile**: Long-press any app to pin it as a dedicated accented Quick Action tile directly inside the Bento grid.
- **Native Android App Widgets (`AppWidgetHost`)**: Add, bind, configure, resize (`120dp` / `184dp` / `260dp`), and remove live Android widgets inside Bento glass frames.
- **Frosted Search Pill & 6-Icon Dock**: Instant app & web search pill with voice shortcut above a customizable 6-slot dock.
- **Polished App Drawer**: Smooth spring-animated drawer with instant fuzzy search (Enter launches top result or searches the web), Grid (3/4/5 cols) & List views, A–Z / Most Used sorting, right-edge **A–Z alphabet fast-scrub rail**, and Hidden Apps vault.
- **Home Screen Gestures**:
  - **Swipe Up** → Open App Drawer
  - **Swipe Down** → Instant App Search or Expand Notification Shade (configurable)
  - **Swipe Right** → Google Discover / Search
  - **Double-Tap empty space** → Lock screen (via minimal opt-in Accessibility Service that never reads screen content)
  - **Long-Press empty space** → Bento Home Customization Menu

## Build & Install

```bash
# Run JVM unit tests
./gradlew testDebugUnitTest

# Build R8-optimized release APK (recommended for smooth 120Hz scrolling)
./gradlew assembleRelease

# Install onto a connected Android device via ADB
adb install -r app/build/outputs/apk/release/app-release.apk
```

After installing, open **Bento Launcher** and select **Set as Default Home App** from the top-right customize button (or long-press empty space).
