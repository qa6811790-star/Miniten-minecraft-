import React from 'react';
import { RotateCcw, Save } from 'lucide-react';

export type ControlPresetId = 'default_thumb' | 'claw_four_finger' | 'minimal_controller';

export interface TouchControlItem {
  id: string;
  label: string;
  name: string;
  xPct: number;
  yPct: number;
  scale: number;
  alpha: number;
  binding: string;
}

interface TouchLayoutState {
  preset: ControlPresetId;
  buttons: TouchControlItem[];
}

const STORAGE_KEY = 'miniten_touch_layout_v1';

const PRESET_META: { id: ControlPresetId; label: string }[] = [
  { id: 'default_thumb', label: 'Standard Thumb' },
  { id: 'claw_four_finger', label: 'Four-Finger Claw' },
  { id: 'minimal_controller', label: 'Minimal' },
];

function buildPreset(preset: ControlPresetId): TouchControlItem[] {
  if (preset === 'claw_four_finger') {
    return [
      { id: 'joystick_move', label: 'MOVE', name: 'Move Joystick', xPct: 13, yPct: 74, scale: 1.08, alpha: 0.78, binding: 'WASD' },
      { id: 'jump', label: 'JUMP', name: 'Jump', xPct: 88, yPct: 26, scale: 1.0, alpha: 0.84, binding: 'GLFW_KEY_SPACE (32)' },
      { id: 'sneak', label: 'SNEAK', name: 'Sneak', xPct: 13, yPct: 26, scale: 0.92, alpha: 0.8, binding: 'GLFW_KEY_LEFT_SHIFT (340)' },
      { id: 'sprint', label: 'SPRINT', name: 'Sprint', xPct: 25, yPct: 26, scale: 0.86, alpha: 0.78, binding: 'GLFW_KEY_LEFT_CONTROL (341)' },
      { id: 'attack', label: 'ATK', name: 'Attack / Break', xPct: 78, yPct: 26, scale: 1.02, alpha: 0.85, binding: 'MOUSE_LEFT (0)' },
      { id: 'interact', label: 'USE', name: 'Interact / Place', xPct: 89, yPct: 66, scale: 1.0, alpha: 0.82, binding: 'MOUSE_RIGHT (1)' },
      { id: 'camera_look', label: 'LOOK', name: 'Camera Touch Look', xPct: 58, yPct: 48, scale: 1.25, alpha: 0.28, binding: 'CURSOR_DELTA' },
      { id: 'inventory', label: 'INV', name: 'Inventory', xPct: 75, yPct: 89, scale: 0.8, alpha: 0.8, binding: 'GLFW_KEY_E (69)' },
      { id: 'hotbar', label: '1-9 HOTBAR', name: 'Hotbar Slots 1-9', xPct: 50, yPct: 90, scale: 0.96, alpha: 0.88, binding: 'GLFW_KEY_1..9 (49..57)' },
      { id: 'pause', label: 'II', name: 'Pause Menu', xPct: 6, yPct: 12, scale: 0.78, alpha: 0.86, binding: 'GLFW_KEY_ESCAPE (256)' },
    ];
  }
  if (preset === 'minimal_controller') {
    return [
      { id: 'joystick_move', label: 'MOVE', name: 'Move Joystick', xPct: 12, yPct: 75, scale: 0.92, alpha: 0.56, binding: 'WASD' },
      { id: 'jump', label: 'JUMP', name: 'Jump', xPct: 90, yPct: 77, scale: 0.88, alpha: 0.58, binding: 'GLFW_KEY_SPACE (32)' },
      { id: 'sneak', label: 'SNEAK', name: 'Sneak', xPct: 81, yPct: 85, scale: 0.78, alpha: 0.52, binding: 'GLFW_KEY_LEFT_SHIFT (340)' },
      { id: 'sprint', label: 'SPRINT', name: 'Sprint', xPct: 12, yPct: 50, scale: 0.76, alpha: 0.5, binding: 'GLFW_KEY_LEFT_CONTROL (341)' },
      { id: 'attack', label: 'ATK', name: 'Attack / Break', xPct: 82, yPct: 62, scale: 0.86, alpha: 0.56, binding: 'MOUSE_LEFT (0)' },
      { id: 'interact', label: 'USE', name: 'Interact / Place', xPct: 91, yPct: 56, scale: 0.84, alpha: 0.56, binding: 'MOUSE_RIGHT (1)' },
      { id: 'camera_look', label: 'LOOK', name: 'Camera Touch Look', xPct: 58, yPct: 44, scale: 1.15, alpha: 0.22, binding: 'CURSOR_DELTA' },
      { id: 'inventory', label: 'INV', name: 'Inventory', xPct: 76, yPct: 91, scale: 0.74, alpha: 0.58, binding: 'GLFW_KEY_E (69)' },
      { id: 'hotbar', label: '1-9 HOTBAR', name: 'Hotbar Slots 1-9', xPct: 50, yPct: 91, scale: 0.88, alpha: 0.68, binding: 'GLFW_KEY_1..9 (49..57)' },
      { id: 'pause', label: 'II', name: 'Pause Menu', xPct: 94, yPct: 12, scale: 0.72, alpha: 0.6, binding: 'GLFW_KEY_ESCAPE (256)' },
    ];
  }
  return [
    { id: 'joystick_move', label: 'MOVE', name: 'Move Joystick', xPct: 14, yPct: 72, scale: 1.12, alpha: 0.82, binding: 'WASD' },
    { id: 'jump', label: 'JUMP', name: 'Jump', xPct: 89, yPct: 77, scale: 1.04, alpha: 0.84, binding: 'GLFW_KEY_SPACE (32)' },
    { id: 'sneak', label: 'SNEAK', name: 'Sneak', xPct: 79, yPct: 84, scale: 0.9, alpha: 0.78, binding: 'GLFW_KEY_LEFT_SHIFT (340)' },
    { id: 'sprint', label: 'SPRINT', name: 'Sprint', xPct: 14, yPct: 44, scale: 0.86, alpha: 0.76, binding: 'GLFW_KEY_LEFT_CONTROL (341)' },
    { id: 'attack', label: 'ATK', name: 'Attack / Break', xPct: 81, yPct: 60, scale: 1.0, alpha: 0.82, binding: 'MOUSE_LEFT (0)' },
    { id: 'interact', label: 'USE', name: 'Interact / Place', xPct: 91, yPct: 54, scale: 0.96, alpha: 0.82, binding: 'MOUSE_RIGHT (1)' },
    { id: 'camera_look', label: 'LOOK', name: 'Camera Touch Look', xPct: 58, yPct: 44, scale: 1.25, alpha: 0.28, binding: 'CURSOR_DELTA' },
    { id: 'inventory', label: 'INV', name: 'Inventory', xPct: 72, yPct: 90, scale: 0.82, alpha: 0.8, binding: 'GLFW_KEY_E (69)' },
    { id: 'hotbar', label: '1-9 HOTBAR', name: 'Hotbar Slots 1-9', xPct: 50, yPct: 90, scale: 1.0, alpha: 0.88, binding: 'GLFW_KEY_1..9 (49..57)' },
    { id: 'pause', label: 'II', name: 'Pause Menu', xPct: 94, yPct: 12, scale: 0.78, alpha: 0.86, binding: 'GLFW_KEY_ESCAPE (256)' },
  ];
}

function loadSavedLayout(): TouchLayoutState {
  try {
    const raw = window.localStorage.getItem(STORAGE_KEY);
    if (!raw) return { preset: 'default_thumb', buttons: buildPreset('default_thumb') };
    const parsed = JSON.parse(raw) as Partial<TouchLayoutState>;
    if (Array.isArray(parsed.buttons) && parsed.buttons.length > 0) {
      return {
        preset: parsed.preset ?? 'default_thumb',
        buttons: parsed.buttons,
      };
    }
  } catch {
    // Fallback cleanly if storage is unavailable or corrupted
  }
  return { preset: 'default_thumb', buttons: buildPreset('default_thumb') };
}

export function TouchControlEditor() {
  const [layout, setLayout] = React.useState<TouchLayoutState>(() => loadSavedLayout());
  const [selectedId, setSelectedId] = React.useState<string>('jump');
  const [savedNotice, setSavedNotice] = React.useState<string | null>(null);
  const canvasRef = React.useRef<HTMLDivElement | null>(null);
  const draggingIdRef = React.useRef<string | null>(null);

  const selected = layout.buttons.find((b) => b.id === selectedId) ?? layout.buttons[0];

  const handlePointerMove = (e: React.PointerEvent<HTMLDivElement>) => {
    const id = draggingIdRef.current;
    const rect = canvasRef.current?.getBoundingClientRect();
    if (!id || !rect || rect.width === 0 || rect.height === 0) return;

    const xPct = Math.min(95, Math.max(5, ((e.clientX - rect.left) / rect.width) * 100));
    const yPct = Math.min(92, Math.max(8, ((e.clientY - rect.top) / rect.height) * 100));

    setLayout((prev) => ({
      ...prev,
      buttons: prev.buttons.map((btn) =>
        btn.id === id ? { ...btn, xPct: Math.round(xPct * 10) / 10, yPct: Math.round(yPct * 10) / 10 } : btn
      ),
    }));
  };

  const stopDragging = () => {
    draggingIdRef.current = null;
  };

  const applyPreset = (preset: ControlPresetId) => {
    setLayout({ preset, buttons: buildPreset(preset) });
    setSavedNotice(null);
  };

  const handleSave = () => {
    try {
      window.localStorage.setItem(STORAGE_KEY, JSON.stringify(layout));
      setSavedNotice('Layout saved locally');
      window.setTimeout(() => setSavedNotice(null), 2000);
    } catch {
      setSavedNotice('Could not save layout');
    }
  };

  const handleRestoreDefaults = () => {
    const next: TouchLayoutState = { preset: 'default_thumb', buttons: buildPreset('default_thumb') };
    setLayout(next);
    try {
      window.localStorage.setItem(STORAGE_KEY, JSON.stringify(next));
    } catch {
      // Ignore storage errors
    }
    setSavedNotice('Restored default layout');
    window.setTimeout(() => setSavedNotice(null), 2000);
  };

  const updateSelected = (patch: Partial<Pick<TouchControlItem, 'scale' | 'alpha'>>) => {
    setLayout((prev) => ({
      ...prev,
      buttons: prev.buttons.map((btn) => (btn.id === selected.id ? { ...btn, ...patch } : btn)),
    }));
  };

  return (
    <div className="mt-4 flex flex-col gap-4">
      <div className="flex flex-wrap items-center justify-between gap-2">
        <div className="flex flex-wrap gap-2">
          {PRESET_META.map((p) => {
            const active = layout.preset === p.id;
            return (
              <button
                key={p.id}
                type="button"
                onClick={() => applyPreset(p.id)}
                className={`min-h-[34px] rounded-md border px-3 text-xs font-semibold transition-colors whitespace-nowrap cursor-pointer ${
                  active
                    ? 'border-emerald-400 bg-emerald-500/15 text-emerald-300'
                    : 'border-[var(--forest-border)] bg-[var(--forest-deep)] text-[var(--text-secondary)] hover:text-[var(--text-primary)]'
                }`}
              >
                {p.label}
              </button>
            );
          })}
        </div>
        <div className="flex items-center gap-2">
          <button
            type="button"
            onClick={handleRestoreDefaults}
            className="flex min-h-[34px] items-center gap-1.5 rounded-md border border-[var(--forest-border)] bg-[var(--forest-deep)] px-3 text-xs font-medium text-[var(--text-secondary)] hover:text-[var(--text-primary)] whitespace-nowrap cursor-pointer"
          >
            <RotateCcw className="h-3.5 w-3.5" />
            Defaults
          </button>
          <button
            type="button"
            onClick={handleSave}
            className="flex min-h-[34px] items-center gap-1.5 rounded-md bg-emerald-600 px-3 text-xs font-semibold text-white hover:bg-emerald-500 whitespace-nowrap cursor-pointer"
          >
            <Save className="h-3.5 w-3.5" />
            Save
          </button>
        </div>
      </div>

      {/* Landscape Interactive Drag Canvas */}
      <div
        ref={canvasRef}
        onPointerMove={handlePointerMove}
        onPointerUp={stopDragging}
        onPointerLeave={stopDragging}
        className="relative h-[220px] w-full select-none overflow-hidden rounded-xl border border-[var(--forest-border)] bg-[#060d08]"
        style={{
          backgroundImage:
            'linear-gradient(to right, rgba(33,60,43,0.22) 1px, transparent 1px), linear-gradient(to bottom, rgba(33,60,43,0.22) 1px, transparent 1px)',
          backgroundSize: '32px 32px',
          touchAction: 'none',
        }}
      >
        {layout.buttons.map((btn) => {
          const isSelected = btn.id === selected.id;
          const isHotbar = btn.id === 'hotbar';
          const isJoystick = btn.id === 'joystick_move';
          const baseWidth = isHotbar ? 136 : isJoystick ? 58 : 44;
          const baseHeight = isHotbar ? 28 : isJoystick ? 58 : 34;

          return (
            <button
              key={btn.id}
              type="button"
              onPointerDown={(e) => {
                e.currentTarget.setPointerCapture(e.pointerId);
                draggingIdRef.current = btn.id;
                setSelectedId(btn.id);
              }}
              onClick={() => setSelectedId(btn.id)}
              style={{
                left: `${btn.xPct}%`,
                top: `${btn.yPct}%`,
                width: `${Math.round(baseWidth * btn.scale)}px`,
                height: `${Math.round(baseHeight * btn.scale)}px`,
                opacity: btn.alpha,
                transform: 'translate(-50%, -50%)',
              }}
              className={`absolute flex items-center justify-center border font-mono-tabular text-[10px] font-bold tracking-wide text-white transition-colors cursor-grab active:cursor-grabbing ${
                isJoystick ? 'rounded-full' : 'rounded-md'
              } ${
                isSelected
                  ? 'z-20 border-white bg-emerald-500/80'
                  : 'z-10 border-[var(--forest-border)] bg-[#193022]'
              }`}
              title={`${btn.name} (${btn.binding})`}
            >
              {btn.label}
            </button>
          );
        })}
      </div>

      {/* Per-button tuning */}
      <div className="grid grid-cols-1 gap-4 rounded-lg border border-[var(--forest-border)] bg-[var(--forest-deep)] p-3.5 sm:grid-cols-2">
        <div className="sm:col-span-2 flex flex-wrap items-center justify-between gap-2 text-xs">
          <span className="font-semibold text-[var(--text-primary)]">{selected.name}</span>
          <span className="font-mono-tabular text-emerald-300">{selected.binding}</span>
        </div>
        <label className="block">
          <div className="flex justify-between text-xs">
            <span className="text-[var(--text-secondary)]">Button Size</span>
            <span className="font-mono-tabular text-emerald-300">{Math.round(selected.scale * 100)}%</span>
          </div>
          <input
            type="range"
            min={0.65}
            max={1.6}
            step={0.05}
            value={selected.scale}
            onChange={(e) => updateSelected({ scale: Number(e.target.value) })}
            className="mt-1.5 h-2 w-full cursor-pointer appearance-none rounded-full bg-[var(--forest-obsidian)] accent-emerald-400"
          />
        </label>
        <label className="block">
          <div className="flex justify-between text-xs">
            <span className="text-[var(--text-secondary)]">Opacity</span>
            <span className="font-mono-tabular text-emerald-300">{Math.round(selected.alpha * 100)}%</span>
          </div>
          <input
            type="range"
            min={0.2}
            max={1.0}
            step={0.05}
            value={selected.alpha}
            onChange={(e) => updateSelected({ alpha: Number(e.target.value) })}
            className="mt-1.5 h-2 w-full cursor-pointer appearance-none rounded-full bg-[var(--forest-obsidian)] accent-emerald-400"
          />
        </label>
      </div>

      <p className="text-xs leading-relaxed text-amber-300">
        {savedNotice
          ? `${savedNotice} · `
          : ''}
        Preview layout saves to localStorage. Live LWJGL 3 input forwarding activates on Android only when libpojavexec.so is attached.
      </p>
    </div>
  );
}
