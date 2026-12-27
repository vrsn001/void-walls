import { useEffect, useState } from 'react';
import { X, Sliders, Download, Check, RefreshCw, Zap, Tv, Monitor } from 'lucide-react';
import { sound } from '../lib/sound';
import { setDesktopWallpaperFromBlob, saveWallpaperFromBlob, isTauriRuntime } from '../lib/desktop';

interface StudioModalProps {
  imageSrc: string;
  title: string;
  onStatus?: (msg: string) => void;
  onClose: () => void;
}

export function StudioModal({ imageSrc, title, onStatus, onClose }: StudioModalProps) {
  const [blackCrush, setBlackCrush] = useState<number>(30);
  const [contrast, setContrast] = useState<number>(120);
  const [brightness, setBrightness] = useState<number>(100);
  const [scanlines, setScanlines] = useState<boolean>(false);
  const [vignette, setVignette] = useState<number>(40);
  const [processing, setProcessing] = useState<boolean>(false);
  const [crushProgress, setCrushProgress] = useState<{ stage: string; percent: number } | null>(null);
  const [controlsCollapsed, setControlsCollapsed] = useState<boolean>(false);
  const [actionSuccess, setActionSuccess] = useState<'apply' | 'save' | null>(null);

  useEffect(() => {
    const onKey = (e: KeyboardEvent) => {
      if (e.key === 'Escape') {
        sound.playSwitch();
        onClose();
      }
    };
    window.addEventListener('keydown', onKey);
    return () => window.removeEventListener('keydown', onKey);
  }, [onClose]);

  const handleReset = () => {
    sound.playSwitch();
    setBlackCrush(0);
    setContrast(100);
    setBrightness(100);
    setScanlines(false);
    setVignette(0);
  };

  const renderCrushedPng = async (): Promise<Blob> => {
    setCrushProgress({ stage: 'LOADING SOURCE IMAGE', percent: 18 });
    const img = new Image();
    img.crossOrigin = 'anonymous';
    await new Promise<void>((resolve, reject) => {
      img.onload = () => resolve();
      img.onerror = () => reject(new Error('Image load failed'));
      img.src = imageSrc;
    });

    const canvas = document.createElement('canvas');
    canvas.width = img.naturalWidth || img.width;
    canvas.height = img.naturalHeight || img.height;
    const ctx = canvas.getContext('2d');
    if (!ctx) throw new Error('Canvas context unavailable');

    setCrushProgress({ stage: 'CRUSHING SHADOWS TO #000000', percent: 52 });
    await new Promise((r) => setTimeout(r, 0));

    ctx.filter = `contrast(${contrast}%) brightness(${brightness}%)`;
    ctx.drawImage(img, 0, 0, canvas.width, canvas.height);
    ctx.filter = 'none';

    if (blackCrush > 0) {
      const imgData = ctx.getImageData(0, 0, canvas.width, canvas.height);
      const data = imgData.data;
      const threshold = (blackCrush / 100) * 255;
      for (let i = 0; i < data.length; i += 4) {
        const lum = 0.299 * data[i] + 0.587 * data[i + 1] + 0.114 * data[i + 2];
        if (lum < threshold) {
          data[i] = 0;
          data[i + 1] = 0;
          data[i + 2] = 0;
        }
      }
      ctx.putImageData(imgData, 0, 0);
    }

    setCrushProgress({ stage: 'RENDERING VIGNETTE & ENCODING PNG', percent: 82 });
    if (vignette > 0) {
      const radius = Math.max(canvas.width, canvas.height) * 0.75;
      const gradient = ctx.createRadialGradient(
        canvas.width / 2,
        canvas.height / 2,
        radius * 0.3,
        canvas.width / 2,
        canvas.height / 2,
        radius,
      );
      gradient.addColorStop(0, 'rgba(0,0,0,0)');
      gradient.addColorStop(1, `rgba(0,0,0,${(vignette / 100) * 0.9})`);
      ctx.fillStyle = gradient;
      ctx.fillRect(0, 0, canvas.width, canvas.height);
    }

    if (scanlines) {
      ctx.fillStyle = 'rgba(0, 0, 0, 0.25)';
      for (let y = 0; y < canvas.height; y += 4) {
        ctx.fillRect(0, y, canvas.width, 1);
      }
    }

    return await new Promise<Blob>((resolve, reject) => {
      canvas.toBlob((b) => (b ? resolve(b) : reject(new Error('PNG export failed'))), 'image/png', 1.0);
    });
  };

  const handleApplyDesktop = async () => {
    sound.playDownload();
    setProcessing(true);
    try {
      const blob = await renderCrushedPng();
      setCrushProgress({ stage: 'APPLYING TO WINDOWS DESKTOP', percent: 96 });
      await setDesktopWallpaperFromBlob(blob, 'fill');
      setCrushProgress({ stage: 'APPLIED', percent: 100 });
      sound.playDownloadComplete();
      setActionSuccess('apply');
      onStatus?.(`DESKTOP WALLPAPER APPLIED (BLACK CRUSHED) // ${title}`);
      setTimeout(() => setActionSuccess(null), 2400);
    } catch (err) {
      onStatus?.(`APPLY ERROR: ${err instanceof Error ? err.message : 'failed'}`);
    } finally {
      setProcessing(false);
      setCrushProgress(null);
    }
  };

  const handleSave = async () => {
    sound.playDownload();
    setProcessing(true);
    try {
      const blob = await renderCrushedPng();
      setCrushProgress({ stage: 'SAVING CRUSHED PNG', percent: 96 });
      const safe = `${title.replace(/[^a-z0-9]/gi, '_').toLowerCase()}_amoled.png`;
      if (isTauriRuntime()) {
        const savedPath = await saveWallpaperFromBlob(blob, safe);
        onStatus?.(`SAVED CRUSHED PNG -> ${savedPath}`);
      } else {
        const url = URL.createObjectURL(blob);
        const a = document.createElement('a');
        a.href = url;
        a.download = safe;
        a.click();
        URL.revokeObjectURL(url);
      }
      sound.playDownloadComplete();
      setActionSuccess('save');
      setTimeout(() => setActionSuccess(null), 2400);
    } catch (err) {
      onStatus?.(`SAVE ERROR: ${err instanceof Error ? err.message : 'failed'}`);
    } finally {
      setProcessing(false);
      setCrushProgress(null);
    }
  };

  return (
    <div
      className="lightbox-overlay fixed inset-0 z-50 flex items-center justify-center bg-black/90 p-4 backdrop-blur-md"
      onClick={() => {
        sound.playSwitch();
        onClose();
      }}
    >
      <div
        className="w-full max-w-4xl border border-border bg-[#08080c] flex flex-col max-h-[92vh] shadow-2xl overflow-hidden rounded-lg"
        onClick={(e) => e.stopPropagation()}
      >
        <div className="flex items-center justify-between border-b border-border px-4 py-3 bg-black/60 shrink-0">
          <div className="flex items-center gap-2">
            <Sliders className="h-4 w-4 text-cyan" />
            <h2 className="text-xs font-bold tracking-widest text-white uppercase font-mono">
              BLACK_CRUSHER <span className="text-cyan">//</span> AMOLED DESKTOP STUDIO
            </h2>
          </div>
          <div className="flex items-center gap-2">
            <button
              onClick={handleReset}
              className="flex items-center gap-1 px-2.5 py-1 text-[10px] font-mono border border-white/10 text-zinc-400 hover:text-white cursor-pointer"
            >
              <RefreshCw className="h-3 w-3" /> RESET
            </button>
            <button
              onClick={() => {
                sound.playSwitch();
                onClose();
              }}
              className="h-8 w-8 flex items-center justify-center text-zinc-400 hover:text-white cursor-pointer"
            >
              <X className="h-4 w-4" />
            </button>
          </div>
        </div>

        <div className="grid grid-cols-1 md:grid-cols-12 flex-1 min-h-0 overflow-y-auto">
          <div className="md:col-span-7 bg-black flex items-center justify-center p-4 relative min-h-[260px] border-b md:border-b-0 md:border-r border-border">
            <div className="relative overflow-hidden border border-white/10 max-h-[58vh]">
              <img
                src={imageSrc}
                alt={title}
                className="max-h-[55vh] w-auto object-contain"
                style={{
                  filter: `contrast(${contrast + blackCrush * 0.6}%) brightness(${brightness - blackCrush * 0.25}%)`,
                }}
              />
              {vignette > 0 && (
                <div
                  className="pointer-events-none absolute inset-0"
                  style={{
                    background: `radial-gradient(circle, transparent 35%, rgba(0,0,0,${(vignette / 100) * 0.85}) 100%)`,
                  }}
                />
              )}
              {scanlines && (
                <div
                  className="pointer-events-none absolute inset-0"
                  style={{
                    background:
                      'repeating-linear-gradient(0deg, rgba(0,0,0,0.35) 0px, rgba(0,0,0,0.35) 1px, transparent 1px, transparent 3px)',
                  }}
                />
              )}
            </div>
          </div>

          <div className="md:col-span-5 p-4 flex flex-col justify-between gap-4 bg-[#0a0a0f]">
            <button
              type="button"
              onClick={() => {
                sound.playSwitch();
                setControlsCollapsed((v) => !v);
              }}
              className="md:hidden w-full flex items-center justify-between border-b border-border pb-2 text-[10px] font-mono text-zinc-400 cursor-pointer"
            >
              <span>STUDIO SHEET CONTROLS</span>
              <span>{controlsCollapsed ? 'EXPAND' : 'COLLAPSE'}</span>
            </button>

            {!controlsCollapsed && (
              <div className="space-y-4">
                <SliderControl
                  label="PURE #000000 CRUSH"
                  value={`${blackCrush}%`}
                  min={0}
                  max={60}
                  current={blackCrush}
                  onChange={setBlackCrush}
                  hint="Crushes dark shadows directly to #000000 true black"
                />
                <SliderControl
                  label="CONTRAST BOOST"
                  value={`${contrast}%`}
                  min={60}
                  max={180}
                  current={contrast}
                  onChange={setContrast}
                />
                <SliderControl
                  label="BRIGHTNESS"
                  value={`${brightness}%`}
                  min={50}
                  max={150}
                  current={brightness}
                  onChange={setBrightness}
                />
                <SliderControl
                  label="CRT VIGNETTE"
                  value={`${vignette}%`}
                  min={0}
                  max={100}
                  current={vignette}
                  onChange={setVignette}
                />

                <button
                  onClick={() => {
                    sound.playSwitch();
                    setScanlines((v) => !v);
                  }}
                  className={`w-full flex items-center justify-between px-3 py-2 border text-xs font-mono cursor-pointer ${
                    scanlines ? 'border-cyan/60 bg-cyan/10 text-cyan' : 'border-white/10 text-zinc-400'
                  }`}
                >
                  <span className="flex items-center gap-2">
                    <Tv className="h-3.5 w-3.5" /> BURN SCANLINES INTO EXPORT
                  </span>
                  <span>{scanlines ? 'ON' : 'OFF'}</span>
                </button>
              </div>
            )}

            <div className="space-y-2 pt-2 border-t border-border">
              {processing && crushProgress && (
                <div className="space-y-1 pb-1">
                  <div className="flex items-center justify-between text-[10px] font-mono">
                    <span className="text-cyan">{crushProgress.stage}</span>
                    <span className="text-zinc-300">{crushProgress.percent}%</span>
                  </div>
                  <div className="h-1.5 w-full overflow-hidden rounded-full bg-white/10">
                    <div
                      className="h-full bg-cyan transition-all duration-150"
                      style={{ width: `${crushProgress.percent}%` }}
                    />
                  </div>
                </div>
              )}

              <button
                onClick={handleApplyDesktop}
                disabled={processing}
                className="w-full py-2.5 bg-cyan text-black font-mono text-xs font-bold flex items-center justify-center gap-2 hover:bg-cyan/85 transition-colors cursor-pointer disabled:opacity-50"
              >
                {actionSuccess === 'apply' ? <Check className="h-4 w-4" /> : <Monitor className="h-4 w-4" />}
                <span>{processing ? 'CRUSHING PIXELS...' : actionSuccess === 'apply' ? 'APPLIED TO DESKTOP!' : 'APPLY TO WINDOWS DESKTOP'}</span>
              </button>

              <button
                onClick={handleSave}
                disabled={processing}
                className="w-full py-2 border border-cyan/50 text-cyan font-mono text-xs font-bold flex items-center justify-center gap-2 hover:bg-cyan/10 transition-colors cursor-pointer disabled:opacity-50"
              >
                {actionSuccess === 'save' ? <Check className="h-4 w-4" /> : <Download className="h-4 w-4" />}
                <span>{actionSuccess === 'save' ? 'SAVED TO PICTURES!' : 'EXPORT CRUSHED PNG'}</span>
              </button>

              <p className="text-[10px] font-mono text-zinc-500 flex items-center gap-1 justify-center">
                <Zap className="h-3 w-3 text-cyan" /> True RGB [0,0,0] pixel crushing for OLED monitors
              </p>
            </div>
          </div>
        </div>
      </div>
    </div>
  );
}

function SliderControl({
  label,
  value,
  min,
  max,
  current,
  onChange,
  hint,
}: {
  label: string;
  value: string;
  min: number;
  max: number;
  current: number;
  onChange: (n: number) => void;
  hint?: string;
}) {
  return (
    <div className="space-y-1">
      <div className="flex items-center justify-between text-[11px] font-mono">
        <span className="text-zinc-300">{label}</span>
        <span className="text-cyan font-bold">{value}</span>
      </div>
      <input
        type="range"
        min={min}
        max={max}
        value={current}
        onChange={(e) => onChange(Number(e.target.value))}
        className="w-full accent-cyan cursor-pointer"
      />
      {hint && <p className="text-[10px] text-zinc-500 font-mono">{hint}</p>}
    </div>
  );
}
