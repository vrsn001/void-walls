import type { Wallpaper } from './types';
import { getFullUrl } from './cdn';
import { isTauriRuntime, saveWallpaperFromBlob, saveWallpaperFromUrl } from './desktop';

export type OutputFormat = 'original' | 'jpeg' | 'webp' | 'png';

export interface SizeOption {
  id: string;
  label: string;
  longEdge: number | null;
}

const PRESETS: SizeOption[] = [
  { id: '4k', label: '4K', longEdge: 3840 },
  { id: '1440p', label: '1440p', longEdge: 2560 },
  { id: '1080p', label: '1080p', longEdge: 1920 },
  { id: '720p', label: '720p', longEdge: 1280 },
];

const MIME: Record<Exclude<OutputFormat, 'original'>, string> = {
  jpeg: 'image/jpeg',
  webp: 'image/webp',
  png: 'image/png',
};

const EXT: Record<Exclude<OutputFormat, 'original'>, string> = {
  jpeg: 'jpg',
  webp: 'webp',
  png: 'png',
};

export interface DownloadProgress {
  stage: string;
  receivedBytes: number;
  totalBytes: number;
  percent: number | null;
}

export function canConvert(w: Wallpaper): boolean {
  return !w.isVideo && w.format.toUpperCase() !== 'GIF';
}

export function sizeOptions(w: Wallpaper): SizeOption[] {
  const longEdge = Math.max(w.width || 0, w.height || 0);
  const original: SizeOption = {
    id: 'original',
    label: w.width && w.height ? `Original · ${w.width}×${w.height}` : 'Original',
    longEdge: null,
  };
  if (!canConvert(w) || !longEdge) return [original];
  return [original, ...PRESETS.filter((p) => p.longEdge! < longEdge)];
}

async function fetchOriginal(
  w: Wallpaper,
  onProgress?: (p: DownloadProgress) => void,
): Promise<Blob> {
  const urls = [w.cdnUrl, w.rawUrl, getFullUrl(w)].filter((u): u is string => Boolean(u));
  let lastError: unknown;
  for (const url of urls) {
    try {
      const res = await fetch(url);
      if (!res.ok) {
        lastError = new Error(`HTTP ${res.status}`);
        continue;
      }

      const totalBytes = Number(res.headers.get('content-length') || '0');
      const reader = res.body?.getReader();
      if (!reader) {
        const blob = await res.blob();
        onProgress?.({ stage: 'DOWNLOADING', receivedBytes: blob.size, totalBytes: blob.size, percent: 100 });
        return blob;
      }

      const chunks: BlobPart[] = [];
      let receivedBytes = 0;
      onProgress?.({ stage: 'DOWNLOADING', receivedBytes: 0, totalBytes, percent: totalBytes > 0 ? 0 : null });
      while (true) {
        const { done, value } = await reader.read();
        if (done) break;
        if (value) {
          chunks.push(value);
          receivedBytes += value.byteLength;
          onProgress?.({
            stage: 'DOWNLOADING',
            receivedBytes,
            totalBytes,
            percent: totalBytes > 0 ? Math.min(100, Math.round((receivedBytes / totalBytes) * 100)) : null,
          });
        }
      }
      return new Blob(chunks, { type: res.headers.get('content-type') || 'application/octet-stream' });
    } catch (err) {
      lastError = err;
    }
  }
  throw lastError ?? new Error('No source URL');
}

function browserSaveBlob(blob: Blob, filename: string) {
  const url = URL.createObjectURL(blob);
  const a = document.createElement('a');
  a.href = url;
  a.download = filename;
  document.body.appendChild(a);
  a.click();
  a.remove();
  setTimeout(() => URL.revokeObjectURL(url), 10_000);
}

async function convert(
  source: Blob,
  format: Exclude<OutputFormat, 'original'>,
  longEdge: number | null,
): Promise<Blob> {
  const probe = await createImageBitmap(source);
  const scale = longEdge ? Math.min(1, longEdge / Math.max(probe.width, probe.height)) : 1;
  const width = Math.round(probe.width * scale);
  const height = Math.round(probe.height * scale);

  const bitmap =
    scale === 1
      ? probe
      : await createImageBitmap(source, { resizeWidth: width, resizeHeight: height, resizeQuality: 'high' });
  if (bitmap !== probe) probe.close();

  const canvas = document.createElement('canvas');
  canvas.width = width;
  canvas.height = height;
  const ctx = canvas.getContext('2d')!;
  if (format === 'jpeg') {
    ctx.fillStyle = '#000';
    ctx.fillRect(0, 0, width, height);
  }
  ctx.drawImage(bitmap, 0, 0);
  bitmap.close();

  return new Promise((resolve, reject) =>
    canvas.toBlob((b) => (b ? resolve(b) : reject(new Error('Encoding failed'))), MIME[format], 0.92),
  );
}

function sourceFormat(w: Wallpaper): Exclude<OutputFormat, 'original'> {
  const f = w.format.toUpperCase();
  if (f === 'PNG') return 'png';
  if (f === 'WEBP') return 'webp';
  return 'jpeg';
}

export async function downloadWallpaper(
  w: Wallpaper,
  format: OutputFormat = 'original',
  size: SizeOption | null = null,
  onProgress?: (p: DownloadProgress) => void,
): Promise<string> {
  const longEdge = size?.longEdge ?? null;

  if (format === 'original' && !longEdge) {
    if (isTauriRuntime()) {
      return await saveWallpaperFromUrl(w);
    }
    const source = await fetchOriginal(w, onProgress);
    browserSaveBlob(source, w.filename);
    return w.filename;
  }

  const source = await fetchOriginal(w, onProgress);
  onProgress?.({ stage: 'TRANSCODING', receivedBytes: source.size, totalBytes: source.size, percent: 100 });
  const target = format === 'original' ? sourceFormat(w) : format;
  const blob = await convert(source, target, longEdge);
  const base = w.filename.replace(/\.[^.]+$/, '');
  const suffix = size && size.id !== 'original' ? `_${size.id}` : '';
  const outName = `${base}${suffix}.${EXT[target]}`;

  if (isTauriRuntime()) {
    onProgress?.({ stage: 'WRITING TO PICTURES', receivedBytes: blob.size, totalBytes: blob.size, percent: 100 });
    return await saveWallpaperFromBlob(blob, outName);
  }
  browserSaveBlob(blob, outName);
  return outName;
}
