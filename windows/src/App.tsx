import { useCallback, useEffect, useMemo, useRef, useState, useSyncExternalStore } from 'react';
import rawWallpapers from './data/wallpapers.json';
import type { DesktopWallpaperStyle, Wallpaper } from './lib/types';
import { getThumbnailUrl } from './lib/cdn';
import { downloadWallpaper, type DownloadProgress, type OutputFormat, type SizeOption } from './lib/download';
import {
  isTauriRuntime,
  onGlobalShuffleShortcut,
  onTransferProgress,
  setDesktopWallpaperFromUrl,
} from './lib/desktop';
import { useFavorites, toggleFavoriteId } from './lib/favorites';
import { applyTheme, getStoredTheme, type ThemeId } from './lib/theme';
import { sound } from './lib/sound';
import { radio } from './lib/radio';
import { Titlebar, type AutoRotateMinutes } from './components/titlebar';
import { WallpaperGrid } from './components/wallpaper-grid';
import { LightboxModal } from './components/lightbox-modal';
import { CommandPalette } from './components/command-palette';
import { CreditsPanel } from './components/credits-panel';
import { RadioPanel } from './components/radio-panel';
import { CrtOverlay } from './components/crt-overlay';
import { ColorwayModal } from './components/colorway-modal';
import { StashSyncModal } from './components/stash-sync-modal';
import {
  Archive,
  Award,
  CheckCircle2,
  Heart,
  Image as ImageIcon,
  Monitor,
  Palette,
  Radio,
  Search,
  Shuffle,
  Smartphone,
  Terminal,
  Tv,
  Volume2,
  VolumeX,
  Zap,
  Download,
} from 'lucide-react';

const REMOTE_CATALOG_URL =
  'https://raw.githubusercontent.com/vrsn001/void-walls/main/app/src/data/wallpapers.json';

const MAIN_TABS = [
  { id: 'all', label: 'STATIC_4K', sublabel: 'DESKTOP & UHD', icon: ImageIcon },
  { id: 'live', label: 'LIVE_60FPS', sublabel: 'MOTION LOOPS', icon: Zap },
  { id: 'mobile', label: 'MOBILE_9:16', sublabel: 'AMOLED VERTICAL', icon: Smartphone },
  { id: 'vaults', label: 'THE_VAULTS', sublabel: 'ARCHIVES', icon: Archive },
  { id: 'saved', label: 'THE_STASH', sublabel: 'SAVED ASSETS', icon: Heart },
];

const QUICK_FILTERS: { key: string | null; label: string }[] = [
  { key: null, label: 'ALL' },
  { key: '4k', label: '4K UHD' },
  { key: 'cyberpunk', label: 'CYBERPUNK' },
  { key: 'anime', label: 'ANIME' },
  { key: 'space', label: 'SPACE' },
  { key: 'cars', label: 'CARS' },
  { key: 'japanese', label: 'JAPANESE' },
  { key: 'minimal', label: 'MINIMAL' },
  { key: 'nord', label: 'NORD' },
  { key: 'gruvbox', label: 'GRUVBOX' },
];

const COLLECTION_ORDER = [
  'Awesome Curated Web Gallery',
  'Minimalist Collection',
  'Others',
  'Anime',
  'Linux Desktop Workstations',
  'Nord',
  'Flowers',
  'Unsorted',
  'Gruvbox',
];

const ROTATE_STEPS: AutoRotateMinutes[] = [0, 15, 30, 60, 360];

export function App() {
  const [wallpapers, setWallpapers] = useState<Wallpaper[]>(() => rawWallpapers as Wallpaper[]);
  const [query, setQuery] = useState('');
  const [mainTab, setMainTab] = useState('all');
  const [collection, setCollection] = useState<string | null>(null);
  const [quickTag, setQuickTag] = useState<string | null>(null);
  const [lightboxIndex, setLightboxIndex] = useState<number | null>(null);
  const [gridCols, setGridCols] = useState<number>(4);
  const [autoRotate, setAutoRotate] = useState<AutoRotateMinutes>(0);

  const favorites = useFavorites();
  const [statusMsg, setStatusMsg] = useState('ONLINE // 3,245 ASSETS READY');
  const [toastMsg, setToastMsg] = useState<string | null>(null);
  const toastTimerRef = useRef<number | null>(null);

  const [cmdPaletteOpen, setCmdPaletteOpen] = useState(false);
  const [creditsOpen, setCreditsOpen] = useState(false);
  const [radioPanelOpen, setRadioPanelOpen] = useState(false);
  const [crtEnabled, setCrtEnabled] = useState(false);
  const [colorwayOpen, setColorwayOpen] = useState(false);
  const [stashSyncOpen, setStashSyncOpen] = useState(false);
  const [transferProgress, setTransferProgress] = useState<DownloadProgress | null>(null);

  const subscribeSfx = useCallback((cb: () => void) => sound.subscribe(cb), []);
  const sfxEnabled = useSyncExternalStore(subscribeSfx, () => sound.isEnabled(), () => true);
  const subscribeRadio = useCallback((cb: () => void) => radio.subscribe(cb), []);
  const radioLive = useSyncExternalStore(subscribeRadio, () => radio.isActive(), () => false);

  const notify = useCallback((msg: string) => {
    setStatusMsg(msg);
    setToastMsg(msg);
    if (toastTimerRef.current) window.clearTimeout(toastTimerRef.current);
    toastTimerRef.current = window.setTimeout(() => setToastMsg(null), 2600);
  }, []);

  useEffect(() => {
    applyTheme(getStoredTheme());
  }, []);

  // Background OTA catalog refresh
  useEffect(() => {
    let active = true;
    fetch(REMOTE_CATALOG_URL)
      .then((r) => (r.ok ? r.json() : null))
      .then((data: Wallpaper[] | null) => {
        if (active && Array.isArray(data) && data.length > 0 && data.length !== wallpapers.length) {
          setWallpapers(data);
          notify(`OTA SYNC // ${data.length.toLocaleString()} ASSETS`);
        }
      })
      .catch(() => {});
    return () => {
      active = false;
    };
  }, [wallpapers.length, notify]);

  const mainFiltered = useMemo(() => {
    if (mainTab === 'live') return wallpapers.filter((w) => w.type === 'animated');
    if (mainTab === 'mobile') {
      return wallpapers.filter(
        (w) =>
          w.category === 'phone-vertical' ||
          w.category === 'vertical' ||
          (w.tags && w.tags.includes('vertical')),
      );
    }
    if (mainTab === 'saved') return wallpapers.filter((w) => favorites.has(w.id));
    return wallpapers.filter((w) => w.type === 'static');
  }, [wallpapers, mainTab, favorites]);

  const collections = useMemo(() => {
    const counts: Record<string, { count: number; cover: Wallpaper }> = {};
    mainFiltered.forEach((w) => {
      if (!counts[w.categoryLabel]) counts[w.categoryLabel] = { count: 0, cover: w };
      counts[w.categoryLabel].count++;
    });
    const ordered = COLLECTION_ORDER.filter((c) => counts[c]);
    const rest = Object.keys(counts)
      .filter((c) => !COLLECTION_ORDER.includes(c))
      .sort((a, b) => counts[b].count - counts[a].count);
    return [...ordered, ...rest].map((name) => ({
      name,
      count: counts[name].count,
      cover: counts[name].cover,
    }));
  }, [mainFiltered]);

  const filtered = useMemo(() => {
    let result = mainFiltered;
    if (collection) {
      result = result.filter((w) => w.categoryLabel === collection);
    }
    if (quickTag) {
      if (quickTag === '4k') {
        result = result.filter((w) => (w.width ?? 0) >= 3800 || w.resolutionBadge === '4K UHD');
      } else {
        result = result.filter(
          (w) =>
            w.category.toLowerCase() === quickTag ||
            w.categoryLabel.toLowerCase().includes(quickTag) ||
            w.tags.some((t) => t.toLowerCase() === quickTag),
        );
      }
    }
    if (query.trim()) {
      const q = query.toLowerCase();
      result = result.filter(
        (w) =>
          w.title.toLowerCase().includes(q) ||
          w.category.toLowerCase().includes(q) ||
          w.categoryLabel.toLowerCase().includes(q) ||
          w.tags.some((t) => t.toLowerCase().includes(q)) ||
          w.format.toLowerCase().includes(q),
      );
    }
    if (mainTab === 'all' && !collection && !quickTag && !query.trim()) {
      const priority = new Set(['cyberpunk', 'anime', 'japanese', 'cars', 'space', 'awesome', 'minimal']);
      const top = result.filter((w) => priority.has(w.category.toLowerCase()) && (w.width ?? 0) >= 2560);
      const rest = result.filter((w) => !(priority.has(w.category.toLowerCase()) && (w.width ?? 0) >= 2560));
      return [...top, ...rest];
    }
    return result;
  }, [mainFiltered, collection, quickTag, query, mainTab]);

  const spotlight = useMemo(() => {
    const picks = ['cyberpunk', 'anime', 'space', 'cars', 'japanese']
      .map((cat) => wallpapers.find((w) => w.type === 'static' && w.category === cat && (w.width ?? 0) >= 2560))
      .filter((w): w is Wallpaper => Boolean(w));
    return picks;
  }, [wallpapers]);

  const handleSetDesktop = useCallback(
    async (w: Wallpaper, style: DesktopWallpaperStyle = 'fill') => {
      sound.playDownload();
      notify(`SETTING DESKTOP WALLPAPER // ${w.title}`);
      setTransferProgress({ stage: 'DOWNLOADING', receivedBytes: 0, totalBytes: 0, percent: null });
      try {
        if (isTauriRuntime()) {
          await setDesktopWallpaperFromUrl(w, style);
          sound.playDownloadComplete();
          notify(`DESKTOP APPLIED (${style.toUpperCase()}) // ${w.title}`);
        } else {
          await downloadWallpaper(w, 'original', null, setTransferProgress);
          notify(`BROWSER PREVIEW SAVED // ${w.filename}`);
        }
      } catch (err) {
        notify(`DESKTOP APPLY ERROR: ${err instanceof Error ? err.message : 'failed'}`);
      } finally {
        setTransferProgress(null);
      }
    },
    [notify],
  );

  // Listen for byte-level transfer progress from Tauri backend
  useEffect(() => {
    let unlisten: (() => void) | undefined;
    onTransferProgress((p) => {
      setTransferProgress({
        stage: p.stage,
        receivedBytes: p.received_bytes,
        totalBytes: p.total_bytes,
        percent: p.percent,
      });
    }).then((fn) => {
      unlisten = fn;
    });
    return () => unlisten?.();
  }, []);

  const shuffleAndApplyDesktop = useCallback(() => {
    const pool = filtered.filter((w) => !w.isVideo);
    if (pool.length === 0) return;
    const pick = pool[Math.floor(Math.random() * pool.length)];
    handleSetDesktop(pick, 'fill');
  }, [filtered, handleSetDesktop]);

  // Global Ctrl+Alt+W & Tray Shuffle listener
  useEffect(() => {
    let unlisten: (() => void) | undefined;
    onGlobalShuffleShortcut(() => shuffleAndApplyDesktop()).then((fn) => {
      unlisten = fn;
    });
    return () => unlisten?.();
  }, [shuffleAndApplyDesktop]);

  // Auto-Rotate timer
  useEffect(() => {
    if (autoRotate === 0) return;
    const ms = autoRotate * 60_000;
    const id = window.setInterval(() => {
      shuffleAndApplyDesktop();
    }, ms);
    return () => window.clearInterval(id);
  }, [autoRotate, shuffleAndApplyDesktop]);

  // Ctrl+K command palette
  useEffect(() => {
    const handleKey = (e: KeyboardEvent) => {
      if (e.key === 'k' && (e.metaKey || e.ctrlKey)) {
        e.preventDefault();
        setCmdPaletteOpen((v) => !v);
      }
    };
    window.addEventListener('keydown', handleKey);
    return () => window.removeEventListener('keydown', handleKey);
  }, []);

  const handleDownload = useCallback(
    async (w: Wallpaper, format: OutputFormat = 'original', size: SizeOption | null = null) => {
      sound.playDownload();
      notify(`SAVING // ${w.title}...`);
      setTransferProgress({ stage: 'DOWNLOADING', receivedBytes: 0, totalBytes: 0, percent: null });
      try {
        const saved = await downloadWallpaper(w, format, size, setTransferProgress);
        sound.playDownloadComplete();
        notify(`SAVED -> ${saved}`);
      } catch (err) {
        notify(`SAVE ERROR: ${err instanceof Error ? err.message : 'failed'}`);
      } finally {
        setTransferProgress(null);
      }
    },
    [notify],
  );

  const handleToggleFavorite = useCallback(
    (w: Wallpaper) => {
      const saved = toggleFavoriteId(w.id);
      sound.playStash(saved);
      notify(`${saved ? 'STASHED' : 'REMOVED'} // ${w.title}`);
    },
    [notify],
  );

  const handleRandomOpen = useCallback(() => {
    if (filtered.length === 0) return;
    sound.playShuffle();
    const idx = Math.floor(Math.random() * filtered.length);
    setLightboxIndex(idx);
    notify(`SHUFFLE // ${filtered[idx].title}`);
  }, [filtered, notify]);

  const handlePaletteNavigate = useCallback(
    (action: { type: string; value?: string }) => {
      if (action.type === 'tab') {
        setMainTab(action.value!);
        setCollection(null);
        setQuickTag(null);
      } else if (action.type === 'collection') {
        setMainTab('all');
        setCollection(action.value!);
        setQuickTag(null);
      } else if (action.type === 'random') {
        handleRandomOpen();
      } else if (action.type === 'reset') {
        setMainTab('all');
        setCollection(null);
        setQuickTag(null);
        setQuery('');
        notify('FILTERS RESET');
      } else if (action.type === 'theme') {
        if (action.value) {
          applyTheme(action.value as ThemeId);
          notify(`COLORWAY // ${action.value.toUpperCase()}`);
        } else {
          setColorwayOpen(true);
        }
      } else if (action.type === 'preview') {
        const idx = filtered.findIndex((w) => w.id === action.value);
        if (idx >= 0) setLightboxIndex(idx);
      }
    },
    [filtered, handleRandomOpen, notify],
  );

  return (
    <div className="flex h-screen flex-col bg-black text-white overflow-hidden select-none">
      <Titlebar
        autoRotate={autoRotate}
        onCycleAutoRotate={() => {
          const next = ROTATE_STEPS[(ROTATE_STEPS.indexOf(autoRotate) + 1) % ROTATE_STEPS.length];
          setAutoRotate(next);
          notify(next === 0 ? 'AUTO-ROTATE DISABLED' : `AUTO-ROTATE // EVERY ${next} MIN`);
        }}
      />

      {/* Top Cyber Header */}
      <header className="shrink-0 border-b border-border bg-[#06060a] px-4 py-2.5 flex items-center justify-between gap-4">
        <div className="flex items-center gap-3 min-w-0">
          <Terminal className="h-5 w-5 text-cyan shrink-0" />
          <div className="min-w-0">
            <div className="flex items-center gap-2">
              <h1 className="text-sm font-extrabold font-sans tracking-tight text-white">
                VOID<span className="text-cyan">//</span>WALLS
              </h1>
              <span className="text-[10px] font-mono px-1.5 py-0.5 bg-cyan/10 border border-cyan/30 text-cyan rounded">
                虚無
              </span>
            </div>
            <p className="text-[10px] font-mono text-cyan/85 status-cursor truncate">{statusMsg}</p>
          </div>
        </div>

        {/* Search Input */}
        <div className="flex-1 max-w-lg relative">
          <Search className="pointer-events-none absolute left-3 top-1/2 -translate-y-1/2 h-3.5 w-3.5 text-cyan" />
          <input
            type="text"
            value={query}
            onChange={(e) => setQuery(e.target.value)}
            placeholder="Search 3,245+ wallpapers, tags, 4K... (Ctrl+K)"
            className="w-full bg-black/70 border border-border rounded-md py-1.5 pl-9 pr-4 text-xs text-white placeholder-zinc-500 focus:outline-none focus:border-cyan/60 font-sans"
          />
        </div>

        {/* Action Strip */}
        <div className="flex items-center gap-1.5 shrink-0">
          <button
            onClick={() => setCmdPaletteOpen(true)}
            title="Command Palette (Ctrl+K)"
            className="flex items-center gap-1.5 border border-border px-2.5 py-1.5 text-[11px] font-mono font-bold hover:border-cyan/50 hover:text-cyan cursor-pointer rounded"
          >
            <Terminal className="h-3.5 w-3.5 text-cyan" /> <span>CMD</span>
          </button>
          <button
            onClick={handleRandomOpen}
            title="Random Wallpaper"
            className="flex items-center gap-1.5 border border-border px-2.5 py-1.5 text-[11px] font-mono font-bold hover:border-cyan/50 hover:text-cyan cursor-pointer rounded"
          >
            <Shuffle className="h-3.5 w-3.5" /> <span>RANDOM</span>
          </button>
          <button
            onClick={() => setGridCols((c) => (c === 4 ? 3 : c === 3 ? 2 : 4))}
            title="Cycle Grid Density"
            className="border border-border px-2.5 py-1.5 text-[11px] font-mono font-bold hover:border-cyan/50 hover:text-cyan cursor-pointer rounded"
          >
            {gridCols}C
          </button>
          <button
            onClick={() => setRadioPanelOpen(true)}
            className={`flex items-center gap-1.5 border px-2.5 py-1.5 text-[11px] font-mono font-bold cursor-pointer rounded ${
              radioLive ? 'border-cyan bg-cyan/15 text-cyan' : 'border-border text-zinc-300 hover:border-cyan/50'
            }`}
          >
            <Radio className={`h-3.5 w-3.5 ${radioLive ? 'animate-pulse text-cyan' : ''}`} />
            <span>{radioLive ? 'ON AIR' : 'RADIO'}</span>
          </button>
          <button
            onClick={() => setColorwayOpen(true)}
            title="5 Colorway Themes"
            className="border border-border p-1.5 hover:border-cyan/50 hover:text-cyan cursor-pointer rounded"
          >
            <Palette className="h-3.5 w-3.5" />
          </button>
          <button
            onClick={() => setCrtEnabled((v) => !v)}
            title="CRT Scanline FX"
            className={`border p-1.5 cursor-pointer rounded ${
              crtEnabled ? 'border-cyan bg-cyan/15 text-cyan' : 'border-border text-zinc-400 hover:text-white'
            }`}
          >
            <Tv className="h-3.5 w-3.5" />
          </button>
          <button
            onClick={() => sound.toggle()}
            title="Mechanical SFX"
            className={`border p-1.5 cursor-pointer rounded ${
              sfxEnabled ? 'border-cyan/50 text-cyan' : 'border-border text-zinc-500'
            }`}
          >
            {sfxEnabled ? <Volume2 className="h-3.5 w-3.5" /> : <VolumeX className="h-3.5 w-3.5" />}
          </button>
          <button
            onClick={() => setStashSyncOpen(true)}
            title="Portable Stash Sync"
            className="border border-border p-1.5 hover:border-cyan/50 hover:text-cyan cursor-pointer rounded"
          >
            <Download className="h-3.5 w-3.5" />
          </button>
          <button
            onClick={() => setCreditsOpen(true)}
            title="Credits & Sources"
            className="border border-border p-1.5 hover:border-cyan/50 hover:text-cyan cursor-pointer rounded"
          >
            <Award className="h-3.5 w-3.5" />
          </button>
        </div>
      </header>

      {/* Tabs + Quick Filter Pills */}
      <div className="shrink-0 bg-[#07070c] border-b border-border px-4 py-2 flex flex-wrap items-center justify-between gap-2">
        <div className="flex items-center gap-1.5">
          {MAIN_TABS.map((t) => {
            const Icon = t.icon;
            const active = mainTab === t.id;
            return (
              <button
                key={t.id}
                onClick={() => {
                  sound.playSwitch();
                  setMainTab(t.id);
                  setCollection(null);
                  setQuickTag(null);
                }}
                className={`flex items-center gap-1.5 px-3 py-1.5 text-[11px] font-mono font-bold border rounded transition-colors cursor-pointer ${
                  active
                    ? 'border-cyan bg-cyan/15 text-cyan'
                    : 'border-border text-zinc-400 hover:text-white hover:border-white/20'
                }`}
              >
                <Icon className="h-3.5 w-3.5" />
                <span>{t.id === 'saved' ? `${t.label} (${favorites.size})` : t.label}</span>
              </button>
            );
          })}
        </div>

        {mainTab !== 'vaults' && (
          <div className="flex items-center gap-1.5 overflow-x-auto scrollbar-none">
            {QUICK_FILTERS.map((f) => {
              const active = quickTag === f.key;
              return (
                <button
                  key={f.label}
                  onClick={() => {
                    sound.playSwitch();
                    setQuickTag(active ? null : f.key);
                  }}
                  className={`px-2.5 py-1 text-[10px] font-mono font-bold rounded-full border cursor-pointer transition-colors shrink-0 ${
                    active
                      ? 'bg-cyan text-black border-cyan'
                      : 'border-border text-zinc-400 hover:text-white'
                  }`}
                >
                  {f.label}
                </button>
              );
            })}
          </div>
        )}
      </div>

      {/* Main Scrollable Viewport */}
      <main className="flex-1 overflow-y-auto bg-black">
        {collection && (
          <div className="mx-4 mt-3 px-4 py-2 bg-cyan/10 border border-cyan/35 rounded flex items-center justify-between text-xs font-mono">
            <span className="text-cyan font-bold">
              VAULT // {collection.toUpperCase()} ({filtered.length} ASSETS)
            </span>
            <button
              onClick={() => setCollection(null)}
              className="text-white hover:text-cyan cursor-pointer font-bold"
            >
              [ CLEAR ]
            </button>
          </div>
        )}

        {/* Spotlight Strip on Explore */}
        {mainTab === 'all' && !collection && !quickTag && !query.trim() && spotlight.length > 0 && (
          <div className="px-4 pt-4 grid grid-cols-1 md:grid-cols-5 gap-3">
            {spotlight.map((w) => (
              <div
                key={w.id}
                onClick={() => {
                  const idx = filtered.findIndex((item) => item.id === w.id);
                  setLightboxIndex(idx >= 0 ? idx : 0);
                }}
                className="group relative h-32 rounded-lg overflow-hidden border border-white/10 hover:border-cyan/60 cursor-pointer transition-all"
              >
                <img
                  src={getThumbnailUrl(w)}
                  alt={w.title}
                  className="h-full w-full object-cover group-hover:scale-105 transition-transform duration-500"
                />
                <div className="absolute inset-0 bg-gradient-to-t from-black/90 via-black/30 to-transparent p-2.5 flex flex-col justify-end">
                  <span className="text-[9px] font-mono text-cyan uppercase">SPOTLIGHT // 4K</span>
                  <span className="text-xs font-bold text-white truncate">{w.categoryLabel}</span>
                </div>
                <button
                  onClick={(e) => {
                    e.stopPropagation();
                    handleSetDesktop(w, 'fill');
                  }}
                  title="1-Click Set Desktop Wallpaper"
                  className="opacity-0 group-hover:opacity-100 transition-opacity absolute top-2 right-2 bg-cyan text-black p-1.5 rounded cursor-pointer"
                >
                  <Monitor className="h-3.5 w-3.5" />
                </button>
              </div>
            ))}
          </div>
        )}

        {mainTab === 'vaults' ? (
          <div className="grid grid-cols-2 sm:grid-cols-3 lg:grid-cols-4 xl:grid-cols-5 gap-3 p-4">
            {collections.map((col) => (
              <div
                key={col.name}
                onClick={() => {
                  sound.playSwitch();
                  setMainTab('all');
                  setCollection(col.name);
                }}
                className="wall-card bg-surface border border-border rounded-lg overflow-hidden cursor-pointer"
              >
                <div className="aspect-video bg-black overflow-hidden">
                  <img
                    src={getThumbnailUrl(col.cover)}
                    alt={col.name}
                    loading="lazy"
                    className="card-media h-full w-full object-cover"
                  />
                </div>
                <div className="p-3">
                  <h3 className="text-xs font-bold text-white truncate">{col.name}</h3>
                  <p className="text-[10px] font-mono text-cyan mt-0.5">{col.count} ASSETS</p>
                </div>
              </div>
            ))}
          </div>
        ) : (
          <WallpaperGrid
            wallpapers={filtered}
            favorites={favorites}
            cols={gridCols}
            onToggleFavorite={handleToggleFavorite}
            onDownload={(w) => handleDownload(w)}
            onSetDesktop={(w) => handleSetDesktop(w, 'fill')}
            onPreview={(w) => {
              sound.playSlide();
              const idx = filtered.indexOf(w);
              setLightboxIndex(idx >= 0 ? idx : 0);
            }}
          />
        )}
      </main>

      {/* Floating Desktop Toast */}
      {toastMsg && (
        <div className="fixed bottom-5 right-5 z-50 flex items-center gap-2 bg-[#0a0b11]/95 border border-cyan/70 px-4 py-2.5 rounded-md shadow-2xl text-xs font-mono text-white">
          <CheckCircle2 className="h-4 w-4 text-cyan shrink-0" />
          <span>{toastMsg}</span>
        </div>
      )}

      {lightboxIndex !== null && filtered[lightboxIndex] && (
        <LightboxModal
          wallpaper={filtered[lightboxIndex]}
          isFavorite={favorites.has(filtered[lightboxIndex].id)}
          hasPrev={lightboxIndex > 0}
          hasNext={lightboxIndex < filtered.length - 1}
          onClose={() => setLightboxIndex(null)}
          onPrev={() => setLightboxIndex((i) => (i !== null && i > 0 ? i - 1 : i))}
          onNext={() => setLightboxIndex((i) => (i !== null && i < filtered.length - 1 ? i + 1 : i))}
          onToggleFavorite={handleToggleFavorite}
          onSetDesktop={handleSetDesktop}
          onDownload={handleDownload}
          onStatus={notify}
          transferProgress={transferProgress}
        />
      )}

      {cmdPaletteOpen && (
        <CommandPalette
          wallpapers={wallpapers}
          collections={collections}
          onClose={() => setCmdPaletteOpen(false)}
          onNavigate={handlePaletteNavigate}
        />
      )}

      {radioPanelOpen && (
        <RadioPanel
          onClose={() => setRadioPanelOpen(false)}
          onStatusChange={notify}
        />
      )}

      <ColorwayModal
        open={colorwayOpen}
        onClose={() => setColorwayOpen(false)}
        onThemeChanged={(name: string) => notify(`COLORWAY // ${name.toUpperCase()}`)}
      />

      {stashSyncOpen && (
        <StashSyncModal
          onClose={() => setStashSyncOpen(false)}
          onStatusChange={notify}
        />
      )}

      {creditsOpen && (
        <CreditsPanel
          wallpapers={wallpapers}
          onClose={() => setCreditsOpen(false)}
        />
      )}

      <CrtOverlay enabled={crtEnabled} />
    </div>
  );
}
