import { Play, Layers, Puzzle, Settings, HardDrive, Cpu, User, Coffee, ArrowRight } from 'lucide-react';
import type { GameVersionItem, LauncherSettingsState, NavTab } from '../../data/launcherData';
import type { ActiveAccountState } from '../../data/localProfiles';
import { LAUNCHER_ASSETS, RENDERER_OPTIONS } from '../../data/launcherData';
import { VoxelMediaImage } from '../VoxelComponents';

interface HomeViewProps {
  selectedVersion: GameVersionItem | null;
  settings: LauncherSettingsState;
  account: ActiveAccountState;
  isPortrait: boolean;
  onPlayClick: () => void;
  onNavigate: (tab: NavTab) => void;
}

export function HomeView({
  selectedVersion,
  settings,
  account,
  isPortrait,
  onPlayClick,
  onNavigate,
}: HomeViewProps) {
  const rendererLabel =
    RENDERER_OPTIONS.find((r) => r.id === settings.renderer)?.label ?? settings.renderer;
  const browserRamGb =
    typeof navigator !== 'undefined' && 'deviceMemory' in navigator
      ? Number((navigator as Navigator & { deviceMemory?: number }).deviceMemory)
      : null;
  const memoryDisplay = browserRamGb ? `~${browserRamGb} GB (browser)` : 'Android API only';
  const isReadyToPlay = Boolean(selectedVersion && selectedVersion.isInstalled);

  return (
    <div className="screen-reveal flex flex-col gap-5 pb-6">
      {/* Hero Banner with custom voxel forest art and emerald PLAY anchor */}
      <section className="relative overflow-hidden rounded-2xl border border-[var(--forest-border)] bg-[var(--forest-deep)]">
        <VoxelMediaImage
          src={LAUNCHER_ASSETS.heroForest}
          alt="Twilight voxel pine forest landscape"
          className={`w-full object-cover object-center ${
            isPortrait ? 'h-72' : 'h-72 lg:h-80'
          }`}
        />
        {/* Measured scrim ensuring strong WCAG AA contrast */}
        <div className="absolute inset-0 bg-gradient-to-t from-[#060d08] via-[#060d08]/65 to-[#060d08]/25" />

        <div className="absolute inset-0 flex flex-col justify-between p-5 sm:p-7">
          {/* Top Brand Lockup */}
          <div className="flex items-center gap-3">
            <div className="h-11 w-11 overflow-hidden rounded-xl border border-emerald-400/30 bg-[#0b1912] shadow-lg shrink-0">
              <VoxelMediaImage
                src={LAUNCHER_ASSETS.launcherIcon}
                alt="Miniten Launcher emerald cube icon"
                className="h-full w-full object-cover"
              />
            </div>
            <div className="min-w-0">
              <h1 className="font-display text-xl sm:text-2xl font-bold tracking-tight text-white truncate">
                MINITEN LAUNCHER
              </h1>
              <p className="text-xs text-emerald-300/90">
                Phase 1 Interface · Ready for PojavLauncher Engine
              </p>
            </div>
          </div>

          {/* Primary Target & PLAY Action */}
          <div
            className={`flex gap-4 ${
              isPortrait
                ? 'flex-col items-stretch'
                : 'flex-col sm:flex-row sm:items-end sm:justify-between'
            }`}
          >
            <div className="min-w-0">
              <p className="text-xs text-emerald-200/80">
                {selectedVersion
                  ? `${selectedVersion.isInstalled ? 'Ready' : 'Incomplete'} · ${selectedVersion.javaRequirement}`
                  : 'Upload a Version JSON, Client JAR, or ZIP in Versions'}
              </p>
              <p className="mt-1 font-display text-3xl sm:text-4xl font-bold tracking-tight text-white">
                {selectedVersion ? selectedVersion.title : 'No Minecraft Versions Installed'}
              </p>
              <p className="mt-1 text-xs text-[var(--text-secondary)]">
                Renderer: {rendererLabel} · RAM: {settings.allocatedRamMb} MB
              </p>
            </div>

            <button
              type="button"
              onClick={() => (isReadyToPlay ? onPlayClick() : onNavigate('versions'))}
              className="voxel-play-btn flex min-h-[54px] items-center justify-center gap-2.5 rounded-xl bg-gradient-to-b from-emerald-400 to-emerald-500 px-8 py-3 font-display text-lg font-bold tracking-wider text-[#041209] cursor-pointer whitespace-nowrap shrink-0"
            >
              {isReadyToPlay ? (
                <>
                  <Play className="h-5 w-5 fill-current" />
                  PLAY
                </>
              ) : (
                <>
                  <Layers className="h-5 w-5" />
                  UPLOAD VERSION
                </>
              )}
            </button>
          </div>
        </div>
      </section>

      {/* Environment Status Grid */}
      <section aria-label="Launcher status summary">
        <div
          className={`grid gap-3 ${
            isPortrait ? 'grid-cols-2' : 'grid-cols-2 lg:grid-cols-4'
          }`}
        >
          <StatusTile
            icon={Layers}
            label="Installation"
            value={
              !selectedVersion
                ? 'None Installed'
                : selectedVersion.isInstalled
                  ? `Ready (${selectedVersion.id})`
                  : `Incomplete (${selectedVersion.id})`
            }
            detail={
              !selectedVersion
                ? 'No Minecraft Versions Installed'
                : selectedVersion.isInstalled
                  ? 'JSON & client JAR verified'
                  : 'Missing required version file'
            }
            accent={selectedVersion?.isInstalled ? 'emerald' : 'amber'}
          />
          <StatusTile
            icon={Coffee}
            label="Java Runtime"
            value="0 Runtimes"
            detail="libjli.so / OpenJDK missing"
            accent="amber"
          />
          <StatusTile
            icon={User}
            label="Account"
            value={
              account.type === 'LOCAL'
                ? account.displayName
                : account.type === 'MICROSOFT'
                  ? account.displayName
                  : 'Signed Out'
            }
            detail={
              account.type === 'LOCAL'
                ? 'LOCAL · Offline single-player'
                : account.type === 'MICROSOFT'
                  ? 'MICROSOFT · Verified OAuth'
                  : 'Microsoft or Local in Account'
            }
            accent={
              account.type === 'MICROSOFT'
                ? 'emerald'
                : account.type === 'LOCAL'
                  ? 'amber'
                  : 'muted'
            }
          />
          <StatusTile
            icon={Cpu}
            label="Device Memory"
            value={memoryDisplay}
            detail={`Allocated: ${settings.allocatedRamMb} MB`}
            accent="emerald"
          />
        </div>
      </section>

      {/* Storage & Shortcuts Split */}
      <div className={`grid gap-4 ${isPortrait ? 'grid-cols-1' : 'grid-cols-1 lg:grid-cols-12'}`}>
        {/* Storage Card */}
        <section
          className={`flex flex-col justify-between rounded-xl border border-[var(--forest-border)] bg-[var(--forest-surface)] p-5 ${
            isPortrait ? '' : 'lg:col-span-5'
          }`}
        >
          <div className="flex items-start justify-between gap-3">
            <div>
              <h2 className="font-display text-base font-bold text-[var(--text-primary)]">
                Storage & Engine Profile
              </h2>
              <p className="mt-1 text-xs text-[var(--text-muted)]">
                Live StatFs & ActivityManager readouts run natively in Kotlin on Android
              </p>
            </div>
            <HardDrive className="h-5 w-5 text-emerald-400 shrink-0" />
          </div>

          <div className="mt-5">
            <div className="flex items-baseline justify-between font-mono-tabular text-xs">
              <span className="text-[var(--text-secondary)]">Native JNI Bridge</span>
              <span className="font-semibold text-amber-300">libpojavexec.so missing</span>
            </div>
            <div className="mt-2 h-2 w-full overflow-hidden rounded-full bg-[var(--forest-obsidian)]">
              <div
                className="h-full rounded-full bg-amber-400/70"
                style={{ width: '18%' }}
              />
            </div>
            <div className="mt-4 flex flex-wrap items-center gap-x-3 gap-y-1 font-mono-tabular text-xs text-[var(--text-muted)]">
              <span>Target ABI: arm64-v8a</span>
              <span aria-hidden="true">·</span>
              <span>Target FPS: {settings.fpsCap}</span>
              <span aria-hidden="true">·</span>
              <span>Scale: {settings.resolutionScalePercent}%</span>
            </div>
          </div>
        </section>

        {/* Quick Shortcuts */}
        <section
          className={`grid gap-3 ${
            isPortrait ? 'grid-cols-1' : 'sm:grid-cols-3 lg:col-span-7'
          }`}
        >
          <ShortcutCard
            icon={Layers}
            title="Versions"
            description="Browse sample releases, snapshots, and manifest queue."
            onClick={() => onNavigate('versions')}
          />
          <ShortcutCard
            icon={Puzzle}
            title="Mods"
            description="Forge, Fabric, Quilt, resource packs, and shaders."
            onClick={() => onNavigate('mods')}
          />
          <ShortcutCard
            icon={Settings}
            title="Settings"
            description="RAM allocation, renderer backend, and touch layout."
            onClick={() => onNavigate('settings')}
          />
        </section>
      </div>
    </div>
  );
}

function StatusTile({
  icon: Icon,
  label,
  value,
  detail,
  accent,
}: {
  icon: typeof Layers;
  label: string;
  value: string;
  detail: string;
  accent: 'emerald' | 'amber' | 'muted';
}) {
  const valueClass =
    accent === 'emerald'
      ? 'text-emerald-300'
      : accent === 'amber'
        ? 'text-amber-300'
        : 'text-[var(--text-primary)]';

  return (
    <div className="rounded-xl border border-[var(--forest-border)] bg-[var(--forest-surface)] p-4">
      <div className="flex items-center justify-between gap-2">
        <span className="text-xs text-[var(--text-muted)]">{label}</span>
        <Icon className="h-4 w-4 text-[var(--text-muted)] shrink-0" />
      </div>
      <p className={`mt-2 font-display text-base font-bold leading-tight ${valueClass}`}>
        {value}
      </p>
      <p className="mt-1 text-xs text-[var(--text-muted)]">{detail}</p>
    </div>
  );
}

function ShortcutCard({
  icon: Icon,
  title,
  description,
  onClick,
}: {
  icon: typeof Layers;
  title: string;
  description: string;
  onClick: () => void;
}) {
  return (
    <button
      type="button"
      onClick={onClick}
      className="group flex flex-col justify-between rounded-xl border border-[var(--forest-border)] bg-[var(--forest-surface)] p-5 text-left transition-all duration-150 hover:border-emerald-500/45 hover:bg-[var(--forest-elevated)] active:scale-[0.985] cursor-pointer"
    >
      <div>
        <div className="flex items-center justify-between">
          <div className="flex h-10 w-10 items-center justify-center rounded-lg bg-emerald-500/12 text-emerald-400">
            <Icon className="h-5 w-5" />
          </div>
          <ArrowRight className="h-4 w-4 text-[var(--text-muted)] transition-transform group-hover:translate-x-0.5 group-hover:text-emerald-400" />
        </div>
        <h3 className="mt-4 font-display text-base font-bold text-[var(--text-primary)]">
          {title}
        </h3>
        <p className="mt-1 text-xs leading-relaxed text-[var(--text-secondary)]">{description}</p>
      </div>
    </button>
  );
}
