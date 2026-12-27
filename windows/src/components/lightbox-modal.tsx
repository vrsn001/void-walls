import { useEffect, useMemo, useState } from 'react';
import {
  X,
  Download,
  Heart,
  ChevronLeft,
  ChevronRight,
  ChevronDown,
  ChevronUp,
  Monitor,
  Palette,
  Sliders,
  Check,
  Loader2,
  Film,
  Smartphone,
} from 'lucide-react';
import type { DesktopWallpaperStyle, Wallpaper } from '../lib/types';
import { getFullUrl } from '../lib/cdn';
import {
  canConvert,
  sizeOptions,
  type DownloadProgress,
  type OutputFormat,
  type SizeOption,
} from '../lib/download';
import { sound } from '../lib/sound';
import { PaletteModal } from './palette-modal';
import { StudioModal } from './studio-modal';

interface LightboxModalProps {
  wallpaper: Wallpaper;
  isFavorite: boolean;
  hasPrev: boolean;
  hasNext: boolean;
  onClose: () => void;
  onPrev: () => void;
  onNext: () => void;
  onToggleFavorite: (w: Wallpaper) => void;
  onSetDesktop: (w: Wallpaper, style: DesktopWallpaperStyle) => Promise<void>;
  onDownload: (w: Wallpaper, format: OutputFormat, size: SizeOption | null) => Promise<void>;
  onStatus: (msg: string) => void;
  transferProgress?: DownloadProgress | null;
}

const DESKTOP_STYLES: { id: DesktopWallpaperStyle; label: string }[] = [
  { id: 'fill', label: 'FILL' },
  { id: 'fit', label: 'FIT' },
  { id: 'stretch', label: 'STRETCH' },
  { id: 'center', label: 'CENTER' },
  { id: 'tile', label: 'TILE' },
  { id: 'span', label: 'SPAN' },
];

const FORMATS: { id: OutputFormat; label: string }[] = [
  { id: 'original', label: 'ORIGINAL' },
  { id: 'jpeg', label: 'JPEG' },
  { id: 'webp', label: 'WEBP' },
  { id: 'png', label: 'PNG' },
];

export function LightboxModal({
  wallpaper,
  isFavorite,
  hasPrev,
  hasNext,
  onClose,
  onPrev,
  onNext,
  onToggleFavorite,
  onSetDesktop,
  onDownload,
  onStatus,
  transferProgress,
}: LightboxModalProps) {
  const [desktopStyle, setDesktopStyle] = useState<DesktopWallpaperStyle>('fill');
  const [format, setFormat] = useState<OutputFormat>('original');
  const [sizeIdx, setSizeIdx] = useState(0);
  const [drawerOpen, setDrawerOpen] = useState(true);
  const [applying, setApplying] = useState(false);
  const [appliedOk, setAppliedOk] = useState(false);
  const [saving, setSaving] = useState(false);
  const [paletteOpen, setPaletteOpen] = useState(false);
  const [studioOpen, setStudioOpen] = useState(false);

  const sizes = useMemo(() => sizeOptions(wallpaper), [wallpaper]);
  const selectedSize = sizes[sizeIdx] ?? sizes[0];
  const fullUrl = getFullUrl(wallpaper);

  useEffect(() => {
    setFormat('original');
    setSizeIdx(0);
    setAppliedOk(false);
  }, [wallpaper.id]);

  useEffect(() => {
    const onKey = (e: KeyboardEvent) => {
      if (paletteOpen || studioOpen) return;
      if (e.key === 'Escape') onClose();
      if (e.key === 'ArrowLeft' && hasPrev) onPrev();
      if (e.key === 'ArrowRight' && hasNext) onNext();
    };
    window.addEventListener('keydown', onKey);
    return () => window.removeEventListener('keydown', onKey);
  }, [onClose, onPrev, onNext, hasPrev, hasNext, paletteOpen, studioOpen]);

  const handleApply = async () => {
    if (wallpaper.isVideo) return;
    setApplying(true);
    try {
      await onSetDesktop(wallpaper, desktopStyle);
      setAppliedOk(true);
      setTimeout(() => setAppliedOk(false), 2500);
    } finally {
      setApplying(false);
    }
  };

  const handleSave = async () => {
    setSaving(true);
    try {
      await onDownload(wallpaper, format, selectedSize);
    } finally {
      setSaving(false);
    }
  };

  return (
    <div
      className="lightbox-overlay fixed inset-0 z-40 flex flex-col bg-black/95 backdrop-blur-md"
      onClick={onClose}
    >
      {/* Top Bar */}
      <div
        className="flex items-center justify-between border-b border-border bg-[#07070b] px-5 py-3 shrink-0"
        onClick={(e) => e.stopPropagation()}
      >
        <div className="min-w-0">
          <h2 className="text-sm font-bold text-white font-sans truncate">
            {wallpaper.title.charAt(0).toUpperCase() + wallpaper.title.slice(1)}
          </h2>
          <p className="text-[11px] font-mono text-cyan mt-0.5">
            {wallpaper.categoryLabel} · {wallpaper.resolution || wallpaper.resolutionBadge || 'HD'} · {wallpaper.format} · {wallpaper.sizeFormatted}
          </p>
        </div>

        <div className="flex items-center gap-2">
          <button
            onClick={() => onToggleFavorite(wallpaper)}
            className={`flex items-center gap-1.5 px-3 py-1.5 border text-xs font-mono cursor-pointer transition-colors ${
              isFavorite
                ? 'border-rose-500/60 bg-rose-500/15 text-rose-400'
                : 'border-border text-zinc-300 hover:border-white/30'
            }`}
          >
            <Heart className={`h-3.5 w-3.5 ${isFavorite ? 'fill-current' : ''}`} />
            <span>{isFavorite ? 'STASHED' : 'STASH'}</span>
          </button>
          <button
            onClick={onClose}
            className="h-8 w-8 flex items-center justify-center border border-border text-zinc-300 hover:text-white cursor-pointer"
          >
            <X className="h-4 w-4" />
          </button>
        </div>
      </div>

      {/* Preview Stage */}
      <div
        className="relative flex-1 min-h-0 flex items-center justify-center p-6 overflow-hidden"
        onClick={(e) => e.stopPropagation()}
      >
        {hasPrev && (
          <button
            onClick={onPrev}
            className="absolute left-4 z-10 h-11 w-11 flex items-center justify-center rounded-full bg-black/75 border border-white/20 text-white hover:border-cyan hover:text-cyan cursor-pointer transition-colors"
          >
            <ChevronLeft className="h-5 w-5" />
          </button>
        )}

        {wallpaper.isVideo ? (
          <video
            src={fullUrl}
            autoPlay
            loop
            muted
            controls
            playsInline
            className="lightbox-panel max-h-full max-w-full border border-border shadow-2xl"
          />
        ) : (
          <img
            src={fullUrl}
            alt={wallpaper.title}
            className="lightbox-panel max-h-full max-w-full object-contain border border-white/10 shadow-2xl"
          />
        )}

        {hasNext && (
          <button
            onClick={onNext}
            className="absolute right-4 z-10 h-11 w-11 flex items-center justify-center rounded-full bg-black/75 border border-white/20 text-white hover:border-cyan hover:text-cyan cursor-pointer transition-colors"
          >
            <ChevronRight className="h-5 w-5" />
          </button>
        )}
      </div>

      {/* Collapsible LDSG Bottom Control Sheet */}
      <div
        className="border-t border-border bg-[#07070b] px-5 pt-2 pb-3.5 shrink-0 space-y-3 rounded-t-xl shadow-[0_-12px_36px_rgba(0,0,0,0.65)]"
        onClick={(e) => e.stopPropagation()}
      >
        <button
          type="button"
          onClick={() => {
            sound.playSwitch();
            setDrawerOpen((v) => !v);
          }}
          className="w-full flex items-center justify-between py-1 text-[10px] font-mono text-zinc-400 hover:text-cyan cursor-pointer"
        >
          <span className="flex items-center gap-2">
            <span className="inline-block h-1 w-8 rounded-full bg-white/25" />
            <span>STUDIO &amp; EXPORT SHEET</span>
          </span>
          <span className="flex items-center gap-1">
            {drawerOpen ? (
              <>
                COLLAPSE <ChevronDown className="h-3.5 w-3.5" />
              </>
            ) : (
              <>
                EXPAND TOOLS <ChevronUp className="h-3.5 w-3.5" />
              </>
            )}
          </span>
        </button>

        {drawerOpen && (
          <div className="flex flex-wrap items-center justify-between gap-3">
            {/* Desktop Fit Style + Studio Tools */}
            <div className="flex flex-wrap items-center gap-2">
              {!wallpaper.isVideo && (
                <>
                  <span className="text-[10px] font-mono text-zinc-500 mr-1">FIT:</span>
                  {DESKTOP_STYLES.map((s) => (
                    <button
                      key={s.id}
                      onClick={() => {
                        sound.playSwitch();
                        setDesktopStyle(s.id);
                      }}
                      className={`px-2.5 py-1 text-[10px] font-mono font-bold border cursor-pointer transition-colors ${
                        desktopStyle === s.id
                          ? 'border-cyan bg-cyan/15 text-cyan'
                          : 'border-white/10 text-zinc-400 hover:text-white'
                      }`}
                    >
                      {s.label}
                    </button>
                  ))}
                  <button
                    onClick={() => {
                      sound.playSwitch();
                      setStudioOpen(true);
                    }}
                    className="ml-2 flex items-center gap-1.5 px-3 py-1 border border-cyan/40 text-[10px] font-mono font-bold text-white hover:border-cyan hover:text-cyan cursor-pointer"
                  >
                    <Sliders className="h-3 w-3 text-cyan" /> BLACK CRUSHER
                  </button>
                  <button
                    onClick={() => {
                      sound.playSwitch();
                      setPaletteOpen(true);
                    }}
                    className="flex items-center gap-1.5 px-3 py-1 border border-cyan/40 text-[10px] font-mono font-bold text-white hover:border-cyan hover:text-cyan cursor-pointer"
                  >
                    <Palette className="h-3 w-3 text-cyan" /> RICE FORGE
                  </button>
                </>
              )}
              {wallpaper.isVideo && (
                <span className="flex items-center gap-1.5 text-[11px] font-mono text-amber">
                  <Film className="h-3.5 w-3.5" /> 60FPS VIDEO LOOP — SAVE TO MOVIES/PICTURES
                </span>
              )}
            </div>

            {/* Export Format / Size */}
            {canConvert(wallpaper) && (
              <div className="flex flex-wrap items-center gap-1.5">
                {FORMATS.map((f) => (
                  <button
                    key={f.id}
                    onClick={() => {
                      sound.playSwitch();
                      setFormat(f.id);
                    }}
                    className={`px-2.5 py-1 text-[10px] font-mono font-bold border cursor-pointer ${
                      format === f.id
                        ? 'border-cyan bg-cyan/15 text-cyan'
                        : 'border-white/10 text-zinc-400 hover:text-white'
                    }`}
                  >
                    {f.label}
                  </button>
                ))}
                {sizes.length > 1 && (
                  <div className="flex items-center gap-1.5 ml-2">
                    {sizes.map((s, i) => (
                      <button
                        key={s.id}
                        onClick={() => {
                          sound.playSwitch();
                          setSizeIdx(i);
                        }}
                        className={`px-2.5 py-1 text-[10px] font-mono font-bold border cursor-pointer ${
                          sizeIdx === i
                            ? 'border-cyan bg-cyan/15 text-cyan'
                            : 'border-white/10 text-zinc-400 hover:text-white'
                        }`}
                      >
                        {s.label.toUpperCase()}
                      </button>
                    ))}
                  </div>
                )}
              </div>
            )}
          </div>
        )}

        {(applying || saving) && (
          <div className="space-y-1.5">
            <div className="flex items-center justify-between text-[10px] font-mono text-zinc-300">
              <span className="text-cyan">{transferProgress?.stage || 'PROCESSING'}</span>
              <span>
                {transferProgress && transferProgress.totalBytes > 0
                  ? `${(transferProgress.receivedBytes / (1024 * 1024)).toFixed(1)} / ${(transferProgress.totalBytes / (1024 * 1024)).toFixed(1)} MB${transferProgress.percent !== null ? ` · ${transferProgress.percent}%` : ''}`
                  : transferProgress?.percent !== null && transferProgress?.percent !== undefined
                    ? `${transferProgress.percent}%`
                    : 'WORKING...'}
              </span>
            </div>
            <div className="h-1.5 w-full overflow-hidden rounded-full bg-white/10">
              <div
                className={`h-full bg-cyan transition-all duration-150 ${
                  transferProgress?.percent === null || transferProgress?.percent === undefined ? 'w-1/2 animate-pulse' : ''
                }`}
                style={
                  transferProgress?.percent !== null && transferProgress?.percent !== undefined
                    ? { width: `${Math.max(4, transferProgress.percent)}%` }
                    : undefined
                }
              />
            </div>
          </div>
        )}

        <div className="flex items-center gap-3">
          {!wallpaper.isVideo ? (
            <button
              onClick={handleApply}
              disabled={applying}
              className="flex-1 py-2.5 bg-cyan text-black font-mono text-xs font-extrabold tracking-wider flex items-center justify-center gap-2 hover:bg-cyan/85 transition-colors cursor-pointer disabled:opacity-60 rounded"
            >
              {applying ? (
                <Loader2 className="h-4 w-4 animate-spin" />
              ) : appliedOk ? (
                <Check className="h-4 w-4" />
              ) : (
                <Monitor className="h-4 w-4" />
              )}
              <span>
                {applying
                  ? 'SETTING WINDOWS WALLPAPER...'
                  : appliedOk
                    ? 'APPLIED TO WINDOWS DESKTOP!'
                    : `SET AS WINDOWS WALLPAPER (${desktopStyle.toUpperCase()})`}
              </span>
            </button>
          ) : (
            <div className="flex-1 py-2.5 border border-amber/40 bg-amber/10 text-amber font-mono text-xs font-bold flex items-center justify-center gap-2 rounded">
              <Smartphone className="h-4 w-4" />
              <span>60FPS VIDEO LOOP PREVIEW (SAVE MP4 BELOW)</span>
            </div>
          )}

          <button
            onClick={handleSave}
            disabled={saving}
            className="px-6 py-2.5 bg-[#10111a] border border-cyan/50 text-cyan font-mono text-xs font-bold flex items-center justify-center gap-2 hover:bg-cyan/10 transition-colors cursor-pointer disabled:opacity-60 rounded"
          >
            {saving ? <Loader2 className="h-4 w-4 animate-spin" /> : <Download className="h-4 w-4" />}
            <span>{saving ? 'SAVING...' : 'SAVE TO PICTURES'}</span>
          </button>
        </div>
      </div>

      {paletteOpen && (
        <PaletteModal
          imageSrc={fullUrl}
          title={wallpaper.title}
          onClose={() => setPaletteOpen(false)}
        />
      )}

      {studioOpen && (
        <StudioModal
          imageSrc={fullUrl}
          title={wallpaper.title}
          onStatus={onStatus}
          onClose={() => setStudioOpen(false)}
        />
      )}
    </div>
  );
}
