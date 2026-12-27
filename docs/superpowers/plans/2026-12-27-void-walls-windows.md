# VOID//WALLS Windows (Rust + Tauri 2) Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Build a native Rust + Tauri 2 Windows `.exe` desktop app for VOID//WALLS in `windows/` with full feature parity and Win32 desktop wallpaper integration.

**Architecture:** Tauri 2 Rust backend (`windows/src-tauri/`) handles Win32 `SystemParametersInfoW` wallpaper setting (with Fill/Fit/Stretch/Center/Tile/Span registry styles), Pictures folder exports, System Tray, and Global Shortcuts. Frontend (`windows/src/`, Vite + React 19 + TypeScript + Tailwind 4) loads bundled `wallpapers.json` with OTA sync and streams WebP thumbnails from `voidwalls.vercel.app/thumbnails/`.

**Tech Stack:** Rust (`tauri` v2, `tauri-plugin-global-shortcut`, `windows-sys`, `reqwest`, `dirs`), Node/Vite, React 19, TypeScript, Tailwind CSS v4, Lucide Icons.

**Spec:** `docs/superpowers/specs/2026-12-27-void-walls-windows-design.md`

## Global Constraints
- Strictly isolated inside `windows/` (plus `app/vercel.json`, `scripts/generate-manifest.mjs`, `scripts/generate-thumbnails.mjs`, `.github/workflows/build-windows.yml`).
- Never touch `C:\Users\HP\Projects\STN-Mumbai` or `C:\Users\HP\Projects\void-walls-android` or `android/`.
- Catalog fallback URL: `cdnUrl || rawUrl || "https://raw.githubusercontent.com/vrsn001/void-walls/main/" + path`.

## Review Focus
- `set_desktop_wallpaper` must cleanly convert WebP/PNG/JPG inputs into BMP/PNG on disk and pass a wide UTF-16 null-terminated path to `SystemParametersInfoW`.
- `SystemParametersInfoW` style mapping must set `WallpaperStyle` and `TileWallpaper` registry values correctly for Fill (`10`/`0`), Fit (`6`/`0`), Stretch (`2`/`0`), Center (`0`/`0`), Tile (`0`/`1`), Span (`22`/`0`).
- Bundled `wallpapers.json` must resolve thumbnails and full URLs cleanly even when `rawUrl` and `cdnUrl` are omitted.
- Closing window hides to System Tray when tray mode is enabled; Tray `Quit` exits cleanly.
- `app/vercel.json` and `scripts/` must ignore `windows/` so asset CI and Vercel web deploys never break.

---

### Task 1: Toolchain + Project Scaffold (`windows/`)
- Install Rust (`rustup`) on Windows if absent (`cargo --version`, `rustc --version`).
- Create `windows/package.json`, `windows/vite.config.ts`, `windows/index.html`, `windows/tsconfig.json`, `windows/src-tauri/Cargo.toml`, `windows/src-tauri/build.rs`, `windows/src-tauri/tauri.conf.json`, `windows/src-tauri/capabilities/default.json`, `windows/src-tauri/icons/`.

### Task 2: Rust Native Windows Backend (`windows/src-tauri/src/`)
- Write `wallpaper.rs` (pure unit-tested style mapping + Win32 `SystemParametersInfoW` + Registry style setter + Picture folder exporter) and `lib.rs` (Tauri commands `set_desktop_wallpaper`, `set_desktop_wallpaper_bytes`, `save_wallpaper_bytes`, `open_pictures_folder`, `fetch_remote_catalog`, System Tray, Global Shortcut `Ctrl+Alt+W`, window controls).
- Verify `cargo test` passes unit tests.

### Task 3: Desktop React + TypeScript Frontend (`windows/src/`)
- Copy `app/src/data/wallpapers.json` to `windows/src/data/wallpapers.json` (plus bundled `JetBrains Mono` & `Plus Jakarta Sans` or Google/local `@fontsource` fonts).
- Port & enhance core engines (`lib/types.ts`, `lib/cdn.ts`, `lib/favorites.ts`, `lib/sound.ts`, `lib/radio.ts`, `lib/pomodoro.ts`, `lib/theme.ts`, `lib/palette.ts`, `lib/ascii.ts`, `lib/desktop.ts`).
- Build crisp frameless cyber-brutalist UI (`App.tsx`, `Titlebar.tsx`, `WallpaperGrid.tsx`, `LightboxModal.tsx` with 1-Click Set Windows Wallpaper + Fit Style + Auto-Rotate, `StudioModal.tsx` AMOLED Black Crusher + Direct Apply to Desktop, `PaletteModal.tsx` Rice Forge, `RadioPanel.tsx` + `PomodoroHud.tsx`, `CommandPalette.tsx`, `ColorwayModal.tsx`, `StashSyncModal.tsx`, `CreditsPanel.tsx`, `CrtOverlay.tsx`).

### Task 4: Monorepo Guards & CI (`app/vercel.json`, `scripts/`, `.github/workflows/`)
- Update `app/vercel.json` `ignoreCommand` to exclude `windows`.
- Update `scripts/generate-manifest.mjs` and `scripts/generate-thumbnails.mjs` `IGNORED_NAMES`.
- Create `.github/workflows/build-windows.yml` to build & upload Windows `.exe` / `.msi` artifacts.

### Task 5: Full Build & End-to-End Verification
- Run `npm run build` inside `windows/` (TypeScript + Vite bundle).
- Run `cargo test` and `cargo tauri build` inside `windows/` to produce the signed-ready Windows `.exe` / NSIS installer, copy portable/setup `.exe` to `C:\Users\HP\Downloads\`, and launch it to verify it runs cleanly on Windows!
