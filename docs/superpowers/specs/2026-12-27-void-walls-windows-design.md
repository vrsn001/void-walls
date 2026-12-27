# VOID//WALLS Windows Desktop App (Rust + Tauri 2) — Design Spec

**Repo:** `c:\Users\HP\.gemini\antigravity\scratch\wallsbyme-repo` (`vrsn001/void-walls`)
**Directory:** `windows/`

## Intent & Goals
- Deliver a standalone, fast, low-memory **Windows `.exe` desktop app** (`VOID//WALLS`) inside `windows/` without modifying the live Next.js website (`app/`) or the `android/` app (and strictly never touching `C:\Users\HP\Projects\STN-Mumbai`).
- Provide **100% feature parity** with the VOID//WALLS experience (3,245+ wallpapers, Spotlight 4K carousel, quick filter pills, 5 tabs, `/` command palette, Lightbox with zoom/lockscreen mockup, AMOLED Black Crusher, Unix Rice Forge, 10-Station Cyber Radio + Rain/Vinyl mixer, Pomodoro HUD, 5 Colorways, CRT Scanlines, Tactile SFX, Portable Stash Sync) **plus native Windows desktop superpowers**.

## Approaches Considered
1. **Self-Contained Tauri 2 App (`windows/` with bundled React/Vite/Tailwind UI + Rust backend) — Chosen:**
   - Bundles the UI directly inside `windows/` while loading WebP thumbnails from `https://voidwalls.vercel.app/thumbnails/...` and `wallpapers.json` (bundled offline snapshot + GitHub raw OTA sync).
   - Produces a tiny ~5–15 MB `.exe` / NSIS installer via Windows Edge WebView2 without touching `app/` or bloating the binary with 67 MB of WebPs.
2. **Remote-Loaded Tauri Shell (`voidwalls.vercel.app`) — Rejected:**
   - Requires modifying `app/` for desktop bridges and fails offline on startup.
3. **Electron — Rejected:**
   - Bundles ~120+ MB Chromium instead of Rust + system WebView2.

## Native Windows Features (Rust `src-tauri/`)
- **1-Click Desktop Wallpaper Setter (`set_desktop_wallpaper`):** Downloads or accepts processed PNG/JPG bytes (including Black-Crushed images), writes to `%LOCALAPPDATA%\VOID_WALLS\active_wallpaper.png`, updates Windows Registry wallpaper style (`Fill`, `Fit`, `Stretch`, `Center`, `Tile`, `Span`), and calls Win32 `SystemParametersInfoW(SPI_SETDESKWALLPAPER, ...)` with `SPIF_UPDATEINIFILE | SPIF_SENDCHANGE`.
- **Save to Pictures (`save_wallpaper_file`):** Saves original, converted, or Black-Crushed files directly to `%USERPROFILE%\Pictures\VOID_WALLS\` (plus optional Explorer reveal).
- **Auto-Rotate Desktop Wallpaper:** Configurable timer (`Off`, `15m`, `30m`, `1h`, `6h`) rotating wallpapers from the current vault/stash automatically.
- **System Tray + Background Cyber Radio:** Minimizes cleanly to the Windows system tray (`Show VOID//WALLS`, `Shuffle Wallpaper`, `Quit`) so Cyber Radio keeps playing without cluttering the taskbar.
- **Global Shortcut (`Ctrl+Alt+W`):** Instantly shuffles and sets a random 4K wallpaper in the background.
- **Custom Cyber Titlebar:** Frameless `#000000` window with custom minimize / maximize / close / minimize-to-tray controls.

## Monorepo Isolation Guards
- Update `app/vercel.json` `ignoreCommand` to exclude `android` and `windows`.
- Update `scripts/generate-manifest.mjs` and `scripts/generate-thumbnails.mjs` `IGNORED_NAMES` to skip `app`, `android`, and `windows`.
- Add `.github/workflows/build-windows.yml` so GitHub Actions (`windows-latest`) can also build and upload Windows `.exe` artifacts automatically.
