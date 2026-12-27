import { memo, useEffect, useRef, useState } from 'react';
import { Download, Heart, Film, Smartphone, Maximize2, Monitor } from 'lucide-react';
import type { Wallpaper } from '../lib/types';
import { getThumbnailUrl, getFullUrl, getVideoPreviewUrl } from '../lib/cdn';

const BATCH = 48;

interface WallpaperGridProps {
  wallpapers: Wallpaper[];
  favorites: Set<string>;
  cols?: number;
  onToggleFavorite: (w: Wallpaper) => void;
  onDownload: (w: Wallpaper) => void;
  onSetDesktop: (w: Wallpaper) => void;
  onPreview: (w: Wallpaper) => void;
}

interface CardProps {
  wallpaper: Wallpaper;
  index: number;
  isFavorite: boolean;
  onToggleFavorite: (w: Wallpaper) => void;
  onDownload: (w: Wallpaper) => void;
  onSetDesktop: (w: Wallpaper) => void;
  onPreview: (w: Wallpaper) => void;
}

function InViewVideo({ src, poster, onReady }: { src: string; poster: string; onReady: () => void }) {
  const ref = useRef<HTMLVideoElement>(null);

  useEffect(() => {
    const el = ref.current;
    if (!el) return;
    const io = new IntersectionObserver(([entry]) => {
      if (entry.isIntersecting) el.play().catch(() => {});
      else el.pause();
    });
    io.observe(el);
    return () => io.disconnect();
  }, []);

  return (
    <video
      ref={ref}
      src={src}
      poster={poster}
      loop
      muted
      playsInline
      preload="auto"
      className="card-media h-full w-full object-cover"
      onLoadedData={onReady}
    />
  );
}

const WallpaperCard = memo(function WallpaperCard({
  wallpaper,
  index,
  isFavorite,
  onToggleFavorite,
  onDownload,
  onSetDesktop,
  onPreview,
}: CardProps) {
  const isAnimated = wallpaper.type === 'animated';
  const [loaded, setLoaded] = useState(false);
  const [src, setSrc] = useState(() => getThumbnailUrl(wallpaper));
  const imgRef = useRef<HTMLImageElement>(null);

  useEffect(() => {
    if (imgRef.current?.complete && imgRef.current.naturalWidth > 0) setLoaded(true);
  }, []);

  useEffect(() => {
    if (!isAnimated || wallpaper.isVideo || !loaded) return;
    const full = getFullUrl(wallpaper);
    const preload = new Image();
    preload.onload = () => setSrc(full);
    preload.src = full;
    return () => {
      preload.onload = null;
    };
  }, [isAnimated, loaded, wallpaper]);

  const handleError = () => {
    const full = getFullUrl(wallpaper);
    if (src !== full) setSrc(full);
    else setLoaded(true);
  };

  const isVertical =
    wallpaper.category === 'phone-vertical' ||
    wallpaper.category === 'vertical' ||
    (!!wallpaper.width && !!wallpaper.height && wallpaper.height > wallpaper.width * 1.3);

  const displayTitle =
    wallpaper.title.charAt(0).toUpperCase() + wallpaper.title.slice(1);

  return (
    <div
      className="wall-card group relative flex flex-col bg-surface border border-border rounded-lg overflow-hidden cursor-pointer"
      onClick={() => onPreview(wallpaper)}
    >
      <div className={`relative overflow-hidden bg-black ${isVertical ? 'aspect-[9/16] max-h-[360px]' : 'aspect-video'}`}>
        {!loaded && <div className="absolute inset-0 bg-[#0b0c12] animate-pulse" />}

        {wallpaper.isVideo ? (
          <InViewVideo
            src={getVideoPreviewUrl(wallpaper)}
            poster={getThumbnailUrl(wallpaper)}
            onReady={() => setLoaded(true)}
          />
        ) : (
          <img
            ref={imgRef}
            src={src}
            alt={displayTitle}
            loading={index < 8 ? 'eager' : 'lazy'}
            decoding="async"
            className={`card-media h-full w-full object-cover transition-opacity duration-300 ${
              loaded ? 'opacity-100' : 'opacity-0'
            }`}
            onLoad={() => setLoaded(true)}
            onError={handleError}
          />
        )}

        <div className="absolute top-2 left-2 flex items-center gap-1.5">
          {isAnimated && (
            <span className="flex items-center gap-1 bg-black/75 border border-amber/40 px-1.5 py-0.5 text-[9px] font-bold text-amber uppercase tracking-wider rounded">
              <Film className="h-2.5 w-2.5" /> {wallpaper.isVideo ? '60FPS' : 'GIF'}
            </span>
          )}
          {isVertical && (
            <span className="flex items-center gap-1 bg-black/75 border border-cyan/40 px-1.5 py-0.5 text-[9px] font-bold text-cyan uppercase tracking-wider rounded">
              <Smartphone className="h-2.5 w-2.5" /> 9:16
            </span>
          )}
        </div>

        {/* Hover Desktop Quick Actions */}
        <div className="opacity-0 group-hover:opacity-100 transition-opacity duration-200 absolute inset-0 bg-black/65 flex items-center justify-center gap-2">
          {!wallpaper.isVideo && (
            <button
              onClick={(e) => {
                e.stopPropagation();
                onSetDesktop(wallpaper);
              }}
              className="flex items-center gap-1.5 bg-cyan px-3 py-2 text-[11px] font-bold text-black hover:bg-cyan/85 transition-colors cursor-pointer rounded"
            >
              <Monitor className="h-3.5 w-3.5" /> SET DESKTOP
            </button>
          )}
          <button
            onClick={(e) => {
              e.stopPropagation();
              onDownload(wallpaper);
            }}
            title="Save to Pictures\\VOID_WALLS"
            className="flex h-9 w-9 items-center justify-center bg-white/10 border border-white/20 text-white hover:bg-white/20 transition-colors cursor-pointer rounded"
          >
            <Download className="h-4 w-4" />
          </button>
          <button
            onClick={(e) => {
              e.stopPropagation();
              onPreview(wallpaper);
            }}
            title="Fullscreen Preview"
            className="flex h-9 w-9 items-center justify-center bg-white/10 border border-white/20 text-white hover:bg-white/20 transition-colors cursor-pointer rounded"
          >
            <Maximize2 className="h-4 w-4" />
          </button>
        </div>

        <button
          onClick={(e) => {
            e.stopPropagation();
            onToggleFavorite(wallpaper);
          }}
          aria-label={isFavorite ? 'Remove from stash' : 'Save to stash'}
          className={`absolute top-2 right-2 flex h-8 w-8 items-center justify-center rounded-full border transition-all cursor-pointer ${
            isFavorite
              ? 'bg-rose-500/25 border-rose-500/70 text-rose-400 opacity-100'
              : 'bg-black/65 border-white/20 text-white/75 opacity-0 group-hover:opacity-100'
          }`}
        >
          <Heart className={`h-4 w-4 ${isFavorite ? 'fill-current' : ''}`} />
        </button>
      </div>

      <div className="px-3 py-2.5 border-t border-border">
        <h3 className="text-[13px] font-semibold text-white font-sans truncate leading-tight">
          {displayTitle}
        </h3>
        <div className="flex items-center justify-between mt-1.5 gap-2 font-mono">
          <span className="text-[11px] text-zinc-400 truncate font-sans">{wallpaper.categoryLabel}</span>
          <span className="text-[10px] font-bold text-cyan bg-cyan/10 px-1.5 py-0.5 rounded shrink-0">
            {wallpaper.resolutionBadge || wallpaper.resolution || 'HD'} · {wallpaper.format}
          </span>
        </div>
      </div>
    </div>
  );
});

export function WallpaperGrid({
  wallpapers,
  favorites,
  cols = 4,
  onToggleFavorite,
  onDownload,
  onSetDesktop,
  onPreview,
}: WallpaperGridProps) {
  const [count, setCount] = useState(BATCH);
  const [prevList, setPrevList] = useState(wallpapers);
  const sentinelRef = useRef<HTMLDivElement>(null);

  if (prevList !== wallpapers) {
    setPrevList(wallpapers);
    setCount(BATCH);
  }

  const hasMore = count < wallpapers.length;

  useEffect(() => {
    const el = sentinelRef.current;
    if (!el || !hasMore) return;
    const io = new IntersectionObserver(
      ([entry]) => {
        if (entry.isIntersecting) setCount((c) => c + BATCH);
      },
      { rootMargin: '1200px 0px' },
    );
    io.observe(el);
    return () => io.disconnect();
  }, [hasMore, count]);

  if (wallpapers.length === 0) {
    return (
      <div className="flex-1 flex items-center justify-center py-32">
        <div className="text-center">
          <p className="text-white/20 text-2xl font-sans font-bold mb-2">NO_RESULTS</p>
          <p className="text-muted text-xs font-mono">Try another search or press Ctrl+K for commands</p>
        </div>
      </div>
    );
  }

  const colClass =
    cols === 2
      ? 'grid-cols-1 sm:grid-cols-2 gap-4'
      : cols === 3
        ? 'grid-cols-1 sm:grid-cols-2 lg:grid-cols-3 gap-3.5'
        : 'grid-cols-1 sm:grid-cols-2 lg:grid-cols-3 xl:grid-cols-4 gap-3';

  return (
    <>
      <div className={`grid ${colClass} p-4`}>
        {wallpapers.slice(0, count).map((w, i) => (
          <WallpaperCard
            key={w.id}
            wallpaper={w}
            index={i}
            isFavorite={favorites.has(w.id)}
            onToggleFavorite={onToggleFavorite}
            onDownload={onDownload}
            onSetDesktop={onSetDesktop}
            onPreview={onPreview}
          />
        ))}
      </div>
      {hasMore && (
        <div ref={sentinelRef} className="flex justify-center py-8 text-[10px] font-mono text-muted tracking-widest">
          LOADING_MORE // {count} / {wallpapers.length}
        </div>
      )}
    </>
  );
}
