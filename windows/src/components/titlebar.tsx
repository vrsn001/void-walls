import { FolderOpen, Minus, Square, X, EyeOff, Timer } from 'lucide-react';
import {
  hideToTray,
  minimizeWindow,
  openPicturesFolder,
  quitApp,
  toggleMaximizeWindow,
} from '../lib/desktop';
import { sound } from '../lib/sound';

export type AutoRotateMinutes = 0 | 15 | 30 | 60 | 360;

interface TitlebarProps {
  autoRotate: AutoRotateMinutes;
  onCycleAutoRotate: () => void;
}

export function Titlebar({ autoRotate, onCycleAutoRotate }: TitlebarProps) {
  const rotateLabel =
    autoRotate === 0 ? 'AUTO: OFF' : autoRotate >= 60 ? `AUTO: ${autoRotate / 60}H` : `AUTO: ${autoRotate}M`;

  return (
    <div
      data-tauri-drag-region
      className="h-9 shrink-0 bg-[#040407] border-b border-white/10 flex items-center justify-between px-3 select-none"
    >
      <div data-tauri-drag-region className="flex items-center gap-2.5">
        <span className="inline-block h-2 w-2 bg-cyan shadow-[0_0_8px_var(--accent)]" />
        <span data-tauri-drag-region className="font-mono text-[11px] font-bold tracking-widest text-white">
          VOID<span className="text-cyan">//</span>WALLS
        </span>
        <span
          data-tauri-drag-region
          className="font-mono text-[9px] px-1.5 py-0.5 bg-cyan/10 border border-cyan/30 text-cyan"
        >
          WIN64 DESKTOP
        </span>
        <span data-tauri-drag-region className="hidden md:inline font-mono text-[9px] text-zinc-500">
          Ctrl+Alt+W: Shuffle Wallpaper
        </span>
      </div>

      <div className="flex items-center gap-1">
        <button
          onClick={() => {
            sound.playSwitch();
            onCycleAutoRotate();
          }}
          title="Auto-rotate desktop wallpaper"
          className={`flex items-center gap-1 px-2 py-1 text-[10px] font-mono border transition-colors cursor-pointer ${
            autoRotate > 0
              ? 'border-cyan/50 bg-cyan/15 text-cyan'
              : 'border-white/10 text-zinc-400 hover:text-white'
          }`}
        >
          <Timer className="h-3 w-3" />
          <span>{rotateLabel}</span>
        </button>

        <button
          onClick={() => {
            sound.playSwitch();
            openPicturesFolder().catch(() => {});
          }}
          title="Open Pictures\\VOID_WALLS"
          className="flex items-center gap-1 px-2 py-1 text-[10px] font-mono border border-white/10 text-zinc-400 hover:text-cyan hover:border-cyan/40 transition-colors cursor-pointer mr-2"
        >
          <FolderOpen className="h-3 w-3" />
          <span className="hidden sm:inline">SAVES</span>
        </button>

        <button
          onClick={() => hideToTray()}
          title="Minimize to System Tray (keep Radio playing)"
          className="h-7 w-8 flex items-center justify-center text-zinc-400 hover:text-cyan hover:bg-white/5 transition-colors cursor-pointer"
        >
          <EyeOff className="h-3.5 w-3.5" />
        </button>
        <button
          onClick={() => minimizeWindow()}
          title="Minimize"
          className="h-7 w-8 flex items-center justify-center text-zinc-400 hover:text-white hover:bg-white/5 transition-colors cursor-pointer"
        >
          <Minus className="h-3.5 w-3.5" />
        </button>
        <button
          onClick={() => toggleMaximizeWindow()}
          title="Maximize"
          className="h-7 w-8 flex items-center justify-center text-zinc-400 hover:text-white hover:bg-white/5 transition-colors cursor-pointer"
        >
          <Square className="h-3 w-3" />
        </button>
        <button
          onClick={() => quitApp()}
          title="Quit"
          className="h-7 w-8 flex items-center justify-center text-zinc-400 hover:text-white hover:bg-rose-600/80 transition-colors cursor-pointer"
        >
          <X className="h-3.5 w-3.5" />
        </button>
      </div>
    </div>
  );
}
