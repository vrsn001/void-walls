use std::fs;
use std::path::{Path, PathBuf};

#[derive(Debug, Clone, Copy, PartialEq, Eq)]
pub enum WallpaperStyle {
    Fill,
    Fit,
    Stretch,
    Center,
    Tile,
    Span,
}

impl WallpaperStyle {
    pub fn from_str_lossy(raw: &str) -> Self {
        match raw.trim().to_ascii_lowercase().as_str() {
            "fit" => Self::Fit,
            "stretch" => Self::Stretch,
            "center" => Self::Center,
            "tile" => Self::Tile,
            "span" => Self::Span,
            _ => Self::Fill,
        }
    }

    /// Returns `(WallpaperStyle, TileWallpaper)` values for `HKCU\Control Panel\Desktop`.
    pub fn registry_pair(self) -> (&'static str, &'static str) {
        match self {
            Self::Fill => ("10", "0"),
            Self::Fit => ("6", "0"),
            Self::Stretch => ("2", "0"),
            Self::Center => ("0", "0"),
            Self::Tile => ("0", "1"),
            Self::Span => ("22", "0"),
        }
    }
}

pub fn sanitize_filename(name: &str) -> String {
    let cleaned: String = name
        .chars()
        .map(|c| {
            if c.is_ascii_alphanumeric() || c == '-' || c == '_' || c == '.' {
                c
            } else {
                '_'
            }
        })
        .collect();
    if cleaned.trim_matches('.').is_empty() {
        "void_wallpaper.png".to_string()
    } else {
        cleaned
    }
}

pub fn active_wallpaper_path() -> Result<PathBuf, String> {
    let base = dirs::data_local_dir()
        .ok_or_else(|| "Could not resolve LOCALAPPDATA directory".to_string())?;
    let dir = base.join("VOID_WALLS");
    fs::create_dir_all(&dir).map_err(|e| format!("Failed creating app data dir: {e}"))?;
    Ok(dir.join("active_wallpaper.png"))
}

pub fn pictures_export_dir() -> Result<PathBuf, String> {
    let pics = dirs::picture_dir()
        .or_else(|| dirs::home_dir().map(|h| h.join("Pictures")))
        .ok_or_else(|| "Could not resolve Pictures directory".to_string())?;
    let dir = pics.join("VOID_WALLS");
    fs::create_dir_all(&dir).map_err(|e| format!("Failed creating Pictures\\VOID_WALLS: {e}"))?;
    Ok(dir)
}

pub fn write_normalized_png(bytes: &[u8], dest: &Path) -> Result<(), String> {
    let img = image::load_from_memory(bytes)
        .map_err(|e| format!("Failed decoding wallpaper image: {e}"))?;
    img.save_with_format(dest, image::ImageFormat::Png)
        .map_err(|e| format!("Failed saving wallpaper PNG: {e}"))
}

#[cfg(target_os = "windows")]
pub fn apply_windows_wallpaper(path: &Path, style: WallpaperStyle) -> Result<(), String> {
    use std::os::windows::ffi::OsStrExt;
    use windows_sys::Win32::UI::WindowsAndMessaging::{
        SystemParametersInfoW, SPIF_SENDCHANGE, SPIF_UPDATEINIFILE, SPI_SETDESKWALLPAPER,
    };
    use winreg::enums::HKEY_CURRENT_USER;
    use winreg::RegKey;

    let hkcu = RegKey::predef(HKEY_CURRENT_USER);
    let (desktop_key, _) = hkcu
        .create_subkey("Control Panel\\Desktop")
        .map_err(|e| format!("Failed opening Desktop registry key: {e}"))?;

    let (style_val, tile_val) = style.registry_pair();
    desktop_key
        .set_value("WallpaperStyle", &style_val)
        .map_err(|e| format!("Failed setting WallpaperStyle: {e}"))?;
    desktop_key
        .set_value("TileWallpaper", &tile_val)
        .map_err(|e| format!("Failed setting TileWallpaper: {e}"))?;

    let wide: Vec<u16> = path
        .as_os_str()
        .encode_wide()
        .chain(std::iter::once(0))
        .collect();

    let ok = unsafe {
        SystemParametersInfoW(
            SPI_SETDESKWALLPAPER,
            0,
            wide.as_ptr() as *mut _,
            SPIF_UPDATEINIFILE | SPIF_SENDCHANGE,
        )
    };

    if ok == 0 {
        Err("SystemParametersInfoW returned 0 (failed to update desktop wallpaper)".to_string())
    } else {
        Ok(())
    }
}

#[cfg(not(target_os = "windows"))]
pub fn apply_windows_wallpaper(_path: &Path, _style: WallpaperStyle) -> Result<(), String> {
    Err("Desktop wallpaper application is only supported on Windows".to_string())
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn registry_mapping_matches_windows_desktop_constants() {
        assert_eq!(WallpaperStyle::Fill.registry_pair(), ("10", "0"));
        assert_eq!(WallpaperStyle::Fit.registry_pair(), ("6", "0"));
        assert_eq!(WallpaperStyle::Stretch.registry_pair(), ("2", "0"));
        assert_eq!(WallpaperStyle::Center.registry_pair(), ("0", "0"));
        assert_eq!(WallpaperStyle::Tile.registry_pair(), ("0", "1"));
        assert_eq!(WallpaperStyle::Span.registry_pair(), ("22", "0"));
    }

    #[test]
    fn style_parser_defaults_to_fill() {
        assert_eq!(WallpaperStyle::from_str_lossy("span"), WallpaperStyle::Span);
        assert_eq!(WallpaperStyle::from_str_lossy("FIT"), WallpaperStyle::Fit);
        assert_eq!(WallpaperStyle::from_str_lossy("unknown"), WallpaperStyle::Fill);
    }

    #[test]
    fn filename_sanitizer_strips_invalid_chars() {
        assert_eq!(sanitize_filename("cyber:punk/01?.png"), "cyber_punk_01_.png");
        assert_eq!(sanitize_filename("..."), "void_wallpaper.png");
    }
}
