mod wallpaper;

use std::fs;
use std::path::PathBuf;
use tauri::menu::{Menu, MenuItem};
use tauri::tray::TrayIconBuilder;
use tauri::{AppHandle, Emitter, Manager};
use tauri_plugin_global_shortcut::{Code, GlobalShortcutExt, Modifiers, Shortcut};
use wallpaper::{
    active_wallpaper_path, apply_windows_wallpaper, pictures_export_dir, sanitize_filename,
    write_normalized_png, WallpaperStyle,
};

#[derive(Clone, serde::Serialize)]
struct TransferProgress {
    stage: String,
    received_bytes: u64,
    total_bytes: u64,
    percent: Option<u8>,
}

fn emit_progress(app: &AppHandle, stage: &str, received_bytes: u64, total_bytes: u64) {
    let percent = if total_bytes > 0 {
        Some(((received_bytes.saturating_mul(100)) / total_bytes).min(100) as u8)
    } else {
        None
    };
    let _ = app.emit(
        "void-transfer-progress",
        TransferProgress {
            stage: stage.to_string(),
            received_bytes,
            total_bytes,
            percent,
        },
    );
}

async fn download_url_with_progress(
    app: &AppHandle,
    url: &str,
    stage: &str,
) -> Result<Vec<u8>, String> {
    let client = reqwest::Client::builder()
        .user_agent("VOID-WALLS-Desktop/1.0")
        .build()
        .map_err(|e| format!("HTTP client error: {e}"))?;

    let mut resp = client
        .get(url)
        .send()
        .await
        .map_err(|e| format!("Download failed: {e}"))?;

    if !resp.status().is_success() {
        return Err(format!("Download failed: HTTP {}", resp.status()));
    }

    let total_bytes = resp.content_length().unwrap_or(0);
    let mut buffer = Vec::with_capacity(if total_bytes > 0 { total_bytes as usize } else { 65536 });
    let mut received_bytes: u64 = 0;
    let mut last_emit: u64 = 0;
    emit_progress(app, stage, 0, total_bytes);

    while let Some(chunk) = resp
        .chunk()
        .await
        .map_err(|e| format!("Failed reading bytes: {e}"))?
    {
        buffer.extend_from_slice(&chunk);
        received_bytes += chunk.len() as u64;
        if received_bytes - last_emit >= 65_536 || (total_bytes > 0 && received_bytes >= total_bytes) {
            emit_progress(app, stage, received_bytes, total_bytes);
            last_emit = received_bytes;
        }
    }

    emit_progress(app, stage, received_bytes, total_bytes.max(received_bytes));
    Ok(buffer)
}

#[tauri::command]
async fn set_desktop_wallpaper_url(app: AppHandle, url: String, style: String) -> Result<String, String> {
    let bytes = download_url_with_progress(&app, &url, "DOWNLOADING").await?;

    emit_progress(&app, "APPLYING TO WINDOWS", bytes.len() as u64, bytes.len() as u64);
    let dest = active_wallpaper_path()?;
    write_normalized_png(&bytes, &dest)?;
    let parsed_style = WallpaperStyle::from_str_lossy(&style);
    apply_windows_wallpaper(&dest, parsed_style)?;

    Ok(dest.to_string_lossy().to_string())
}

#[tauri::command]
async fn set_desktop_wallpaper_bytes(bytes: Vec<u8>, style: String) -> Result<String, String> {
    let dest = active_wallpaper_path()?;
    write_normalized_png(&bytes, &dest)?;
    let parsed_style = WallpaperStyle::from_str_lossy(&style);
    apply_windows_wallpaper(&dest, parsed_style)?;
    Ok(dest.to_string_lossy().to_string())
}

#[tauri::command]
async fn save_wallpaper_bytes(bytes: Vec<u8>, filename: String) -> Result<String, String> {
    let dir = pictures_export_dir()?;
    let safe = sanitize_filename(&filename);
    let dest = dir.join(&safe);
    fs::write(&dest, &bytes).map_err(|e| format!("Failed writing file: {e}"))?;
    Ok(dest.to_string_lossy().to_string())
}

#[tauri::command]
async fn save_wallpaper_url(app: AppHandle, url: String, filename: String) -> Result<String, String> {
    let bytes = download_url_with_progress(&app, &url, "SAVING TO PICTURES").await?;
    save_wallpaper_bytes(bytes, filename).await
}

#[tauri::command]
fn open_pictures_folder() -> Result<(), String> {
    let dir = pictures_export_dir()?;
    open_path_in_explorer(&dir)
}

#[cfg(target_os = "windows")]
fn open_path_in_explorer(dir: &PathBuf) -> Result<(), String> {
    std::process::Command::new("explorer")
        .arg(dir)
        .spawn()
        .map_err(|e| format!("Failed launching Explorer: {e}"))?;
    Ok(())
}

#[cfg(not(target_os = "windows"))]
fn open_path_in_explorer(_dir: &PathBuf) -> Result<(), String> {
    Ok(())
}

#[tauri::command]
fn window_minimize(app: AppHandle) {
    if let Some(w) = app.get_webview_window("main") {
        let _ = w.minimize();
    }
}

#[tauri::command]
fn window_toggle_maximize(app: AppHandle) {
    if let Some(w) = app.get_webview_window("main") {
        if w.is_maximized().unwrap_or(false) {
            let _ = w.unmaximize();
        } else {
            let _ = w.maximize();
        }
    }
}

#[tauri::command]
fn window_hide_to_tray(app: AppHandle) {
    if let Some(w) = app.get_webview_window("main") {
        let _ = w.hide();
    }
}

#[tauri::command]
fn app_quit(app: AppHandle) {
    app.exit(0);
}

#[cfg_attr(mobile, tauri::mobile_entry_point)]
pub fn run() {
    tauri::Builder::default()
        .plugin(
            tauri_plugin_global_shortcut::Builder::new()
                .with_handler(|app, shortcut, event| {
                    if event.state() == tauri_plugin_global_shortcut::ShortcutState::Pressed {
                        let shuffle = Shortcut::new(Some(Modifiers::CONTROL | Modifiers::ALT), Code::KeyW);
                        if shortcut == &shuffle {
                            let _ = app.emit("void-shuffle-wallpaper", ());
                        }
                    }
                })
                .build(),
        )
        .setup(|app| {
            let show_item = MenuItem::with_id(app, "show", "Open VOID//WALLS", true, None::<&str>)?;
            let shuffle_item = MenuItem::with_id(
                app,
                "shuffle",
                "Shuffle Desktop Wallpaper (Ctrl+Alt+W)",
                true,
                None::<&str>,
            )?;
            let folder_item =
                MenuItem::with_id(app, "folder", "Open Pictures\\VOID_WALLS", true, None::<&str>)?;
            let quit_item = MenuItem::with_id(app, "quit", "Quit VOID//WALLS", true, None::<&str>)?;

            let menu = Menu::with_items(
                app,
                &[&show_item, &shuffle_item, &folder_item, &quit_item],
            )?;

            if let Some(icon) = app.default_window_icon().cloned() {
                let _tray = TrayIconBuilder::new()
                    .icon(icon)
                    .menu(&menu)
                    .tooltip("VOID//WALLS (虚無) — Desktop Terminal")
                    .on_menu_event(|app, event| match event.id.as_ref() {
                        "show" => {
                            if let Some(w) = app.get_webview_window("main") {
                                let _ = w.show();
                                let _ = w.set_focus();
                            }
                        }
                        "shuffle" => {
                            let _ = app.emit("void-shuffle-wallpaper", ());
                        }
                        "folder" => {
                            let _ = open_pictures_folder();
                        }
                        "quit" => {
                            app.exit(0);
                        }
                        _ => {}
                    })
                    .build(app)?;
            }

            let shuffle_shortcut =
                Shortcut::new(Some(Modifiers::CONTROL | Modifiers::ALT), Code::KeyW);
            let _ = app.global_shortcut().register(shuffle_shortcut);

            Ok(())
        })
        .invoke_handler(tauri::generate_handler![
            set_desktop_wallpaper_url,
            set_desktop_wallpaper_bytes,
            save_wallpaper_bytes,
            save_wallpaper_url,
            open_pictures_folder,
            window_minimize,
            window_toggle_maximize,
            window_hide_to_tray,
            app_quit,
        ])
        .run(tauri::generate_context!())
        .expect("error while running VOID//WALLS desktop application");
}
