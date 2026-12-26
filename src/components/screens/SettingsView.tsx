import { Sliders, Monitor, Gamepad2, Palette, Folder, Info } from 'lucide-react';
import type { LauncherSettingsState } from '../../data/launcherData';
import {
  GRAPHICS_PRESET_OPTIONS,
  LANGUAGE_OPTIONS,
  RENDERER_OPTIONS,
  THEME_OPTIONS,
} from '../../data/launcherData';
import { TouchControlEditor } from '../TouchControlEditor';

interface SettingsViewProps {
  settings: LauncherSettingsState;
  isPortrait: boolean;
  onChange: (patch: Partial<LauncherSettingsState>) => void;
}

export function SettingsView({ settings, isPortrait, onChange }: SettingsViewProps) {
  return (
    <div className="screen-reveal flex flex-col gap-5 pb-6">
      <div>
        <h2 className="font-display text-2xl font-bold text-[var(--text-primary)]">Settings</h2>
        <p className="mt-1 text-xs text-amber-300">
          Theme and touch layout save locally · Android options.txt writer and RAM safety ceiling live in PerformanceOptionsWriter.kt.
        </p>
      </div>

      <div className={`grid gap-4 ${isPortrait ? 'grid-cols-1' : 'grid-cols-1 lg:grid-cols-2'}`}>
        {/* Memory & Performance */}
        <section className="rounded-xl border border-[var(--forest-border)] bg-[var(--forest-surface)] p-5">
          <div className="flex items-center gap-2.5">
            <Sliders className="h-4 w-4 text-emerald-400" />
            <h3 className="font-display text-base font-bold text-[var(--text-primary)]">
              Memory & Frame Rate
            </h3>
          </div>
          <p className="mt-1 text-xs text-[var(--text-muted)]">Not yet connected to JVM backend</p>

          <div className="mt-5 flex flex-col gap-5">
            <div>
              <p className="mb-2 text-xs text-[var(--text-secondary)]">Graphics Quality Preset</p>
              <div className="grid grid-cols-3 gap-2">
                {GRAPHICS_PRESET_OPTIONS.map((preset) => {
                  const active = settings.graphicsPreset === preset.id;
                  return (
                    <button
                      key={preset.id}
                      type="button"
                      onClick={() =>
                        onChange({
                          graphicsPreset: preset.id,
                          renderDistanceChunks: preset.renderDistanceChunks,
                          fpsCap: preset.fpsCap,
                          resolutionScalePercent: preset.resolutionScalePercent,
                        })
                      }
                      className={`min-h-[38px] rounded-md border px-2 text-xs font-semibold transition-colors cursor-pointer ${
                        active
                          ? 'border-emerald-400 bg-emerald-500/15 text-emerald-300'
                          : 'border-[var(--forest-border)] bg-[var(--forest-deep)] text-[var(--text-secondary)] hover:text-[var(--text-primary)]'
                      }`}
                      title={preset.note}
                    >
                      {preset.label}
                    </button>
                  );
                })}
              </div>
            </div>
            <RangeControl
              label="RAM Allocation"
              valueLabel={`${settings.allocatedRamMb} MB`}
              min={1024}
              max={8192}
              step={256}
              value={settings.allocatedRamMb}
              onChange={(val) => onChange({ allocatedRamMb: val })}
            />
            <RangeControl
              label="Render Distance"
              valueLabel={`${settings.renderDistanceChunks} chunks`}
              min={2}
              max={24}
              step={1}
              value={settings.renderDistanceChunks}
              onChange={(val) => onChange({ renderDistanceChunks: val })}
            />
            <RangeControl
              label="Resolution Scale"
              valueLabel={`${settings.resolutionScalePercent}%`}
              min={50}
              max={100}
              step={5}
              value={settings.resolutionScalePercent}
              onChange={(val) => onChange({ resolutionScalePercent: val })}
            />
            <RangeControl
              label="FPS Cap"
              valueLabel={`${settings.fpsCap} FPS`}
              min={30}
              max={120}
              step={15}
              value={settings.fpsCap}
              onChange={(val) => onChange({ fpsCap: val })}
            />
            <ToggleRow
              label="VSync"
              description="Match frame output to display refresh rate to reduce tearing."
              checked={settings.vsyncEnabled}
              onToggle={() => onChange({ vsyncEnabled: !settings.vsyncEnabled })}
            />
          </div>
        </section>

        {/* Renderer Selection */}
        <section className="rounded-xl border border-[var(--forest-border)] bg-[var(--forest-surface)] p-5">
          <div className="flex items-center gap-2.5">
            <Monitor className="h-4 w-4 text-emerald-400" />
            <h3 className="font-display text-base font-bold text-[var(--text-primary)]">
              Renderer Backend
            </h3>
          </div>
          <p className="mt-1 text-xs text-[var(--text-muted)]">Selection saved in UI preview only</p>

          <div className="mt-4 flex flex-col gap-2">
            {RENDERER_OPTIONS.map((opt) => {
              const active = settings.renderer === opt.id;
              return (
                <button
                  key={opt.id}
                  type="button"
                  onClick={() => onChange({ renderer: opt.id })}
                  className={`flex min-h-[52px] items-center justify-between gap-3 rounded-lg border px-4 py-2.5 text-left transition-colors cursor-pointer ${
                    active
                      ? 'border-emerald-400 bg-emerald-500/12'
                      : 'border-[var(--forest-border)] bg-[var(--forest-deep)] hover:border-emerald-500/35'
                  }`}
                >
                  <div>
                    <p className="text-sm font-semibold text-[var(--text-primary)]">{opt.label}</p>
                    <p className="text-xs text-[var(--text-muted)]">{opt.note}</p>
                  </div>
                  <span
                    className={`text-xs font-medium whitespace-nowrap ${
                      active ? 'text-emerald-300' : 'text-[var(--text-muted)]'
                    }`}
                  >
                    {active ? 'Selected' : 'Select'}
                  </span>
                </button>
              );
            })}
          </div>
        </section>

        {/* Controls */}
        <section className="rounded-xl border border-[var(--forest-border)] bg-[var(--forest-surface)] p-5">
          <div className="flex items-center gap-2.5">
            <Gamepad2 className="h-4 w-4 text-emerald-400" />
            <h3 className="font-display text-base font-bold text-[var(--text-primary)]">
              Touch, Keyboard & Mouse
            </h3>
          </div>
          <p className="mt-1 text-xs text-[var(--text-muted)]">
            Input overlay configuration (Phase 2 binding)
          </p>

          <div className="mt-4 flex flex-col gap-4">
            <ToggleRow
              label="On-Screen Touch Controls"
              description="Show customizable virtual gamepad overlay in-game."
              checked={settings.touchControlsEnabled}
              onToggle={() => onChange({ touchControlsEnabled: !settings.touchControlsEnabled })}
            />
            <RangeControl
              label="Touch Control Scale"
              valueLabel={`${settings.virtualControlsScale}%`}
              min={70}
              max={130}
              step={5}
              value={settings.virtualControlsScale}
              onChange={(val) => onChange({ virtualControlsScale: val })}
            />
            <ToggleRow
              label="Keyboard & Mouse Capture"
              description="Enable pointer grab for Bluetooth/OTG peripherals."
              checked={settings.keyboardMouseMode}
              onToggle={() => onChange({ keyboardMouseMode: !settings.keyboardMouseMode })}
            />
          </div>
        </section>

        {/* Appearance, Language & About */}
        <section className="flex flex-col gap-5 rounded-xl border border-[var(--forest-border)] bg-[var(--forest-surface)] p-5">
          <div>
            <div className="flex items-center gap-2.5">
              <Palette className="h-4 w-4 text-emerald-400" />
              <h3 className="font-display text-base font-bold text-[var(--text-primary)]">
                Theme & Language
              </h3>
            </div>
            <div className="mt-3 grid grid-cols-1 gap-2 sm:grid-cols-3">
              {THEME_OPTIONS.map((t) => {
                const active = settings.theme === t.id;
                return (
                  <button
                    key={t.id}
                    type="button"
                    onClick={() => onChange({ theme: t.id })}
                    className={`flex min-h-[42px] items-center justify-center gap-2 rounded-lg border px-3 text-xs font-semibold transition-colors cursor-pointer whitespace-nowrap ${
                      active
                        ? 'border-emerald-400 bg-emerald-500/15 text-emerald-300'
                        : 'border-[var(--forest-border)] bg-[var(--forest-deep)] text-[var(--text-secondary)] hover:text-[var(--text-primary)]'
                    }`}
                  >
                    <span
                      className="h-2.5 w-2.5 rounded-sm shrink-0"
                      style={{ backgroundColor: t.swatch }}
                    />
                    {t.label}
                  </button>
                );
              })}
            </div>

            <label className="mt-4 block">
              <span className="text-xs text-[var(--text-secondary)]">Interface Language</span>
              <select
                value={settings.language}
                onChange={(e) => onChange({ language: e.target.value })}
                className="mt-1.5 min-h-[42px] w-full rounded-lg border border-[var(--forest-border)] bg-[var(--forest-deep)] px-3 text-sm text-[var(--text-primary)] focus:border-emerald-400 focus:outline-none"
              >
                {LANGUAGE_OPTIONS.map((lang) => (
                  <option key={lang} value={lang}>
                    {lang}
                  </option>
                ))}
              </select>
            </label>
          </div>

          <div className="border-t border-[var(--forest-border)] pt-4">
            <div className="flex items-center gap-2 text-xs font-semibold text-[var(--text-primary)]">
              <Folder className="h-4 w-4 text-emerald-400" />
              Storage Location
            </div>
            <p className="mt-1 break-all font-mono-tabular text-xs text-[var(--text-muted)]">
              {settings.storagePath}
            </p>
          </div>

          <div className="border-t border-[var(--forest-border)] pt-4">
            <div className="flex items-center gap-2 text-xs font-semibold text-[var(--text-primary)]">
              <Info className="h-4 w-4 text-emerald-400" />
              About Miniten Launcher
            </div>
            <p className="mt-1 text-xs leading-relaxed text-[var(--text-muted)]">
              Version 0.7.0-phase7 · Real Android SurfaceView host, live LWJGL3 touch overlay,
              NBT world manager, and crash recovery.
            </p>
          </div>
        </section>
      </div>

      {/* Interactive Touch Control Layout Editor */}
      <section className="rounded-xl border border-[var(--forest-border)] bg-[var(--forest-surface)] p-5">
        <div className="flex items-center gap-2.5">
          <Gamepad2 className="h-4 w-4 text-emerald-400" />
          <h3 className="font-display text-base font-bold text-[var(--text-primary)]">
            Custom Touch Control Layout Editor
          </h3>
        </div>
        <p className="mt-1 text-xs text-[var(--text-muted)]">
          Drag controls to reposition, switch presets, adjust size & opacity, and save locally.
        </p>
        <TouchControlEditor />
      </section>
    </div>
  );
}

function RangeControl({
  label,
  valueLabel,
  min,
  max,
  step,
  value,
  onChange,
}: {
  label: string;
  valueLabel: string;
  min: number;
  max: number;
  step: number;
  value: number;
  onChange: (val: number) => void;
}) {
  return (
    <label className="block">
      <div className="flex items-center justify-between text-xs">
        <span className="text-[var(--text-secondary)]">{label}</span>
        <span className="font-mono-tabular font-semibold text-emerald-300">{valueLabel}</span>
      </div>
      <input
        type="range"
        min={min}
        max={max}
        step={step}
        value={value}
        onChange={(e) => onChange(Number(e.target.value))}
        className="mt-2 h-2 w-full cursor-pointer appearance-none rounded-full bg-[var(--forest-obsidian)] accent-emerald-400"
      />
    </label>
  );
}

function ToggleRow({
  label,
  description,
  checked,
  onToggle,
}: {
  label: string;
  description: string;
  checked: boolean;
  onToggle: () => void;
}) {
  return (
    <div className="flex items-center justify-between gap-4">
      <div>
        <p className="text-sm font-medium text-[var(--text-primary)]">{label}</p>
        <p className="text-xs text-[var(--text-muted)]">{description}</p>
      </div>
      <button
        type="button"
        role="switch"
        aria-checked={checked}
        onClick={onToggle}
        className={`relative h-7 w-12 shrink-0 rounded-full transition-colors cursor-pointer ${
          checked ? 'bg-emerald-500' : 'bg-[var(--forest-obsidian)] border border-[var(--forest-border)]'
        }`}
      >
        <span
          className={`absolute top-1 h-5 w-5 rounded-full bg-white shadow transition-transform ${
            checked ? 'translate-x-6' : 'translate-x-1'
          }`}
        />
      </button>
    </div>
  );
}
