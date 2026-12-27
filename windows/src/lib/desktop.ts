import { invoke } from '@tauri-apps/api/core';
import { listen } from '@tauri-apps/api/event';
import type { DesktopWallpaperStyle, Wallpaper } from './types';
import { getFullUrl } from './cdn';

export function isTauriRuntime(): boolean {
  return typeof window !== 'undefined' && '__TAURI_INTERNALS__' in window;
}

export async function setDesktopWallpaperFromUrl(
  wallpaper: Wallpaper,
  style: DesktopWallpaperStyle = 'fill',
): Promise<string> {
  const url = getFullUrl(wallpaper);
  return invoke<string>('set_desktop_wallpaper_url', { url, style });
}

export async function setDesktopWallpaperFromBlob(
  blob: Blob,
  style: DesktopWallpaperStyle = 'fill',
): Promise<string> {
  const buf = await blob.arrayBuffer();
  return invoke<string>('set_desktop_wallpaper_bytes', {
    bytes: Array.from(new Uint8Array(buf)),
    style,
  });
}

export async function saveWallpaperFromBlob(blob: Blob, filename: string): Promise<string> {
  const buf = await blob.arrayBuffer();
  return invoke<string>('save_wallpaper_bytes', {
    bytes: Array.from(new Uint8Array(buf)),
    filename,
  });
}

export async function saveWallpaperFromUrl(wallpaper: Wallpaper): Promise<string> {
  return invoke<string>('save_wallpaper_url', {
    url: getFullUrl(wallpaper),
    filename: wallpaper.filename,
  });
}

export async function openPicturesFolder(): Promise<void> {
  await invoke('open_pictures_folder');
}

export async function minimizeWindow(): Promise<void> {
  if (isTauriRuntime()) await invoke('window_minimize');
}

export async function toggleMaximizeWindow(): Promise<void> {
  if (isTauriRuntime()) await invoke('window_toggle_maximize');
}

export async function hideToTray(): Promise<void> {
  if (isTauriRuntime()) await invoke('window_hide_to_tray');
}

export async function quitApp(): Promise<void> {
  if (isTauriRuntime()) await invoke('app_quit');
}

export interface NativeTransferProgress {
  stage: string;
  received_bytes: number;
  total_bytes: number;
  percent: number | null;
}

export async function onGlobalShuffleShortcut(handler: () => void): Promise<() => void> {
  if (!isTauriRuntime()) return () => {};
  return listen('void-shuffle-wallpaper', () => handler());
}

export async function onTransferProgress(
  handler: (progress: NativeTransferProgress) => void,
): Promise<() => void> {
  if (!isTauriRuntime()) return () => {};
  return listen<NativeTransferProgress>('void-transfer-progress', (event) => {
    handler(event.payload);
  });
}
