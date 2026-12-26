# VOID//WALLS Native Android (Kotlin + Jetpack Compose) Implementation Plan

> **For agentic workers:** Implementing in isolated project root `C:\Users\HP\Projects\void-walls-android`. **NEVER touch `C:\Users\HP\Projects\STN-Mumbai` or `C:\Users\HP\.gemini\antigravity\scratch\wallsbyme-repo`.**

**Goal:** Build a standalone, pure-native Kotlin + Jetpack Compose Android app for **VOID//WALLS** in `C:\Users\HP\Projects\void-walls-android` with feature parity to `voidwalls.vercel.app` plus Android-native wallpaper superpowers.

**Architecture:** Offline-first MVVM + UDF (`StateFlow`) consuming `wallpapers.json` (bundled snapshot in `assets/wallpapers.json` + OTA sync from GitHub raw) and `66.97 MB` WebP thumbnails from `https://voidwalls.vercel.app/thumbnails/` cached via Coil 3 + OkHttp. Media3 `ExoPlayer` + `MediaSessionService` powers 60FPS live video loops and background Cyber Radio alongside a native `AudioTrack` procedural synthesizer, Android `WallpaperManager` + `WallpaperService` handles 1-tap static & live video wallpapers, and pure-Kotlin `Bitmap` engines drive the AMOLED Black Crusher and Rice Forge.

**Tech Stack:** Kotlin 2.2.10, AGP 9.5.3, Gradle 9.7.1, Jetpack Compose BOM `2026.12.00`, Material 3, Coil 3 (`3.7.0`), Media3 ExoPlayer & Session (`1.12.0`), Kotlinx Serialization, Coroutines, JUnit 4.

## Global Constraints
- **Folder isolation (hard rule):** All writes stay strictly inside `C:\Users\HP\Projects\void-walls-android`. Never modify `C:\Users\HP\Projects\STN-Mumbai` (open in Android Studio) or `C:\Users\HP\.gemini\antigravity\scratch\wallsbyme-repo`.
- **Android SDK:** `compileSdk = 37`, `targetSdk = 36`, `minSdk = 26`, JVM target 17.
- **Catalog URL derivation:** `app/src/data/wallpapers.json` omits `rawUrl` on all 3,245 items and omits `cdnUrl` on 2,408 static items; `Wallpaper.fullUrl` MUST fall back to `https://raw.githubusercontent.com/vrsn001/void-walls/main/${path}`.
- **WebP thumbnail convention:** `https://voidwalls.vercel.app/thumbnails/${pathWithoutExt}.webp` and `${pathWithoutExt}.preview.mp4`.
- **Portable Stash compatibility:** Import/Export JSON (`{ version: 1, app: "void-walls", stash: [...] }`) and Base64 compact token must match `wallsbyme-repo/app/src/lib/favorites.ts`.

## Review Focus
- `wallpapers.json` entries without `rawUrl`/`cdnUrl` must resolve valid full-res GitHub Raw URLs without crashing or returning empty strings.
- Importing Base64, JSON object `{ stash: [...] }`, raw JSON array `[...]`, or comma-separated IDs must deduplicate cleanly and reject malformed payloads without throwing.
- `BlackCrusherEngine` with `blackCrush = 0` must preserve image pixels (modulo contrast/brightness), while `blackCrush > 0` must crush pixels with perceptual luminance `< threshold` to exact `#FF000000`.
- `RiceForgeEngine` must handle small/transparent bitmaps cleanly and produce valid 2:1 aspect ASCII + 5-tone palette hexes + Hyprland/Kitty/Alacritty/Pywal/Waybar configs.
- `WallpaperApplier` and `VoidLiveWallpaperService` must safely handle rotated/large bitmaps and missing local video files without OOM or uncaught exceptions.

---

### Task 1: Isolated Gradle & Android Studio Scaffold
- Create `C:\Users\HP\Projects\void-walls-android` with Gradle 9.7.1 wrapper, `libs.versions.toml`, `build.gradle.kts`, `app/build.gradle.kts`, `AndroidManifest.xml`, `local.properties` (`sdk.dir`), and read-only copy of `assets/wallpapers.json`.
- Verify `./gradlew :app:dependencies` or Gradle sync resolves cleanly.

### Task 2: Domain Models, Catalog Repository & Portable Stash Preferences
- Create `Wallpaper.kt`, `RadioStation.kt`, `ColorwayTheme.kt`, `WallpaperRepository.kt`, `VoidPreferences.kt`.
- Unit tests: `WallpaperModelTest.kt`, `StashSyncTest.kt`.

### Task 3: Native Image, Audio & Wallpaper Engines + Services
- Create `BlackCrusherEngine.kt`, `RiceForgeEngine.kt`, `WallpaperApplier.kt`, `SoundEngine.kt`, `ProceduralSynthEngine.kt`, `RadioPlayerManager.kt`, `VoidRadioService.kt`, `VoidLiveWallpaperService.kt`.
- Unit tests: `BlackCrusherEngineTest.kt`, `RiceForgeEngineTest.kt`.

### Task 4: Cyber-Brutalist Compose Theme, ViewModel & Main Grid/Vaults UI
- Create `VoidTheme.kt`, `VoidViewModel.kt`, `WallpaperCard.kt`, `MainScreen.kt`, `CrtOverlay.kt`, `MainActivity.kt`, `VoidWallsApplication.kt`.

### Task 5: All Interactive Feature Sheets & Lightbox
- Create `LightboxSheet.kt` (full preview + 1-tap Home/Lock/Both + Live MP4 Wallpaper + Format/Resolution export), `StudioCrusherSheet.kt` (AMOLED Black Crusher + direct apply), `RiceForgeSheet.kt` (ASCII/ANSI + 5-Tone Palette + Dotfiles), `RadioPomodoroSheet.kt` (10-Station Tuner + Rain/Vinyl mixer + FFT bars + Pomodoro HUD), `CommandPaletteSheet.kt`, `ColorwaySheet.kt`, `StashSyncSheet.kt`, `CreditsSheet.kt`.

### Task 6: Verification & Clean Build
- Run unit tests (`.\gradlew.bat testDebugUnitTest`) and assemble debug APK (`.\gradlew.bat assembleDebug`), verifying zero errors and confirming `STN-Mumbai` and `wallsbyme-repo` remain completely untouched.
