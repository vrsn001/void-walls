import type { Wallpaper } from './types';

const THUMB_BASE = 'https://voidwalls.vercel.app/thumbnails/';
const RAW_BASE = 'https://raw.githubusercontent.com/vrsn001/void-walls/main/';

function baseThumbPath(wallpaper: Wallpaper): string {
  return THUMB_BASE + wallpaper.path.replace(/\.[^.]+$/, '');
}

export function getThumbnailUrl(wallpaper: Wallpaper): string {
  return baseThumbPath(wallpaper) + '.webp';
}

export function getVideoPreviewUrl(wallpaper: Wallpaper): string {
  return baseThumbPath(wallpaper) + '.preview.mp4';
}

export function getFullUrl(wallpaper: Wallpaper): string {
  return wallpaper.cdnUrl || wallpaper.rawUrl || `${RAW_BASE}${wallpaper.path}`;
}
