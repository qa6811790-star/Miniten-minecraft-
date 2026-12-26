import React from 'react';
import { Search, Download, CheckCircle2, Info } from 'lucide-react';
import type { GameVersionItem, VersionChannel } from '../../data/launcherData';
import { LAUNCHER_ASSETS } from '../../data/launcherData';
import { PixelBlockLoader, VoxelMediaImage } from '../VoxelComponents';

interface VersionsViewProps {
  versions: GameVersionItem[];
  selectedVersion: GameVersionItem;
  isPortrait: boolean;
  onSelectVersion: (v: GameVersionItem) => void;
  onRequestInstallInfo: (v: GameVersionItem) => void;
}

const CHANNEL_TABS: { id: VersionChannel; label: string }[] = [
  { id: 'release', label: 'Release' },
  { id: 'snapshot', label: 'Snapshot' },
  { id: 'installed', label: 'Installed' },
];

export function VersionsView({
  versions,
  selectedVersion,
  isPortrait,
  onSelectVersion,
  onRequestInstallInfo,
}: VersionsViewProps) {
  const [channel, setChannel] = React.useState<VersionChannel>('release');
  const [query, setQuery] = React.useState('');
  const [manifestState, setManifestState] = React.useState<{
    loading: boolean;
    status: string;
    error: boolean;
  }>({
    loading: false,
    status: 'Idle · Click Refresh to query piston-meta.mojang.com',
    error: false,
  });

  const handleRefreshManifest = async () => {
    setManifestState({ loading: true, status: 'Fetching official version_manifest_v2.json...', error: false });
    try {
      const res = await fetch('https://piston-meta.mojang.com/mc/game/version_manifest_v2.json');
      if (!res.ok) throw new Error(`HTTP ${res.status}`);
      const data = (await res.json()) as {
        latest?: { release?: string; snapshot?: string };
        versions?: unknown[];
      };
      const list = Array.isArray(data.versions) ? (data.versions as { id?: string; url?: string }[]) : [];
      const found1214 = list.find((v) => v.id === '1.21.4');
      setManifestState({
        loading: false,
        status: `Official manifest reachable · ${list.length} versions · 1.21.4 ${found1214 ? 'verified in manifest' : 'not found'} · Latest ${data.latest?.release ?? 'unknown'}`,
        error: false,
      });
    } catch (err) {
      const msg = err instanceof Error ? err.message : 'Network or CORS restriction';
      setManifestState({
        loading: false,
        status: `Could not reach Mojang manifest from browser (${msg}). Android client uses HTTPS via HttpURLConnection.`,
        error: true,
      });
    }
  };

  const filtered = React.useMemo(() => {
    const q = query.trim().toLowerCase();
    return versions.filter((item) => {
      const channelMatch =
        channel === 'installed' ? item.isInstalled : item.channel === channel;
      const queryMatch =
        !q ||
        item.id.toLowerCase().includes(q) ||
        item.title.toLowerCase().includes(q);
      return channelMatch && queryMatch;
    });
  }, [versions, channel, query]);

  return (
    <div className="screen-reveal flex flex-col gap-5 pb-6">
      {/* Header Banner */}
      <section className="relative overflow-hidden rounded-2xl border border-[var(--forest-border)] bg-[var(--forest-deep)]">
        <VoxelMediaImage
          src={LAUNCHER_ASSETS.worldBanner}
          alt="Lantern lit voxel forest clearing"
          className="h-36 w-full object-cover object-center sm:h-40"
        />
        <div className="absolute inset-0 bg-gradient-to-r from-[#060d08]/95 via-[#060d08]/80 to-[#060d08]/45" />
        <div className="absolute inset-0 flex flex-col justify-center p-5 sm:p-6">
          <h2 className="font-display text-2xl font-bold text-white">Version Manager</h2>
          <p className="mt-1 max-w-xl text-xs leading-relaxed text-[var(--text-secondary)]">
            No manual JAR or JSON upload needed. Inside the Android app, MinecraftInstallerEngine
            automatically fetches version_manifest_v2.json, locates 1.21.4, and downloads the real
            client.jar, libraries, and assets with SHA-1 verification, pause, resume, and retry.
          </p>
        </div>
      </section>

      {/* Search & Filter Controls */}
      <div className={`flex gap-3 ${isPortrait ? 'flex-col' : 'flex-col sm:flex-row sm:items-center sm:justify-between'}`}>
        <div className="inline-flex items-center gap-1 rounded-xl border border-[var(--forest-border)] bg-[var(--forest-deep)] p-1 self-start">
          {CHANNEL_TABS.map((tab) => {
            const active = channel === tab.id;
            return (
              <button
                key={tab.id}
                type="button"
                onClick={() => setChannel(tab.id)}
                className={`min-h-[38px] rounded-lg px-4 text-xs font-semibold transition-colors whitespace-nowrap cursor-pointer ${
                  active
                    ? 'bg-[var(--emerald-core)] text-[#041209]'
                    : 'text-[var(--text-secondary)] hover:text-[var(--text-primary)]'
                }`}
              >
                {tab.label}
              </button>
            );
          })}
        </div>

        <label className="relative flex items-center sm:w-72">
          <Search className="pointer-events-none absolute left-3 h-4 w-4 text-[var(--text-muted)]" />
          <input
            type="search"
            value={query}
            onChange={(e) => setQuery(e.target.value)}
            placeholder="Search version ID..."
            aria-label="Search versions"
            className="min-h-[44px] w-full rounded-xl border border-[var(--forest-border)] bg-[var(--forest-surface)] pl-9 pr-3 text-sm text-[var(--text-primary)] placeholder:text-[var(--text-muted)] focus:border-emerald-400 focus:outline-none"
          />
        </label>
      </div>

      {/* Live Manifest Check Strip */}
      <div className="flex flex-col justify-between gap-3 rounded-xl border border-[var(--forest-border)] bg-[var(--forest-surface)] p-4 sm:flex-row sm:items-center">
        <div className="min-w-0">
          <p className="text-sm font-semibold text-[var(--text-primary)]">
            Official Mojang Manifest Endpoint
          </p>
          <p
            className={`mt-0.5 text-xs ${
              manifestState.error ? 'text-amber-300' : 'text-[var(--text-muted)]'
            }`}
          >
            {manifestState.status}
          </p>
        </div>
        <div className="flex items-center gap-3 shrink-0">
          {manifestState.loading && <PixelBlockLoader />}
          <button
            type="button"
            disabled={manifestState.loading}
            onClick={handleRefreshManifest}
            className="min-h-[38px] rounded-lg border border-emerald-500/40 bg-emerald-500/12 px-4 text-xs font-semibold text-emerald-300 transition-colors hover:bg-emerald-500/20 disabled:opacity-50 whitespace-nowrap cursor-pointer"
          >
            {manifestState.loading ? 'Checking...' : 'Check Official Manifest'}
          </button>
        </div>
      </div>

      {/* Main Split: Version List + Selected Info Panel */}
      <div className={`grid gap-4 ${isPortrait ? 'grid-cols-1' : 'grid-cols-1 lg:grid-cols-12'}`}>
        <div className={`flex flex-col gap-3 ${isPortrait ? '' : 'lg:col-span-8'}`}>
          {filtered.length === 0 ? (
            <div className="flex flex-col items-center justify-center rounded-xl border border-[var(--forest-border)] bg-[var(--forest-surface)] p-10 text-center">
              <Info className="h-6 w-6 text-[var(--text-muted)]" />
              <p className="mt-3 font-display text-base font-bold text-[var(--text-primary)]">
                {channel === 'installed'
                  ? 'No Versions Installed'
                  : 'No Matching Sample Entries'}
              </p>
              <p className="mt-1 max-w-sm text-xs text-[var(--text-secondary)]">
                {channel === 'installed'
                  ? 'Sample catalog entries are intentionally not marked as installed. Real version downloads will populate this tab in Phase 2.'
                  : `No entries matched "${query}". Try searching for 1.21 or switching tabs.`}
              </p>
            </div>
          ) : (
            filtered.map((item) => {
              const isSelected = item.id === selectedVersion.id;
              return (
                <div
                  key={item.id}
                  onClick={() => onSelectVersion(item)}
                  role="button"
                  tabIndex={0}
                  onKeyDown={(e) => {
                    if (e.key === 'Enter' || e.key === ' ') {
                      e.preventDefault();
                      onSelectVersion(item);
                    }
                  }}
                  className={`flex flex-col justify-between gap-3 rounded-xl border p-4 transition-colors cursor-pointer sm:flex-row sm:items-center ${
                    isSelected
                      ? 'border-emerald-400/70 bg-[var(--forest-elevated)]'
                      : 'border-[var(--forest-border)] bg-[var(--forest-surface)] hover:border-emerald-500/35'
                  }`}
                >
                  <div className="min-w-0 flex-1">
                    <div className="flex flex-wrap items-center gap-x-2.5 gap-y-1">
                      <h3 className="font-display text-base font-bold text-[var(--text-primary)]">
                        {item.title}
                      </h3>
                      {isSelected && (
                        <span className="inline-flex items-center gap-1 text-xs font-medium text-emerald-400">
                          <CheckCircle2 className="h-3.5 w-3.5" />
                          Selected
                        </span>
                      )}
                    </div>
                    <p className="mt-1 font-mono-tabular text-xs text-[var(--text-muted)]">
                      {item.releaseDate} · {item.javaRequirement} · ~{item.estimatedSizeMb} MB · Sample Data
                    </p>
                    <p className="mt-1.5 text-xs text-[var(--text-secondary)]">{item.summary}</p>
                  </div>

                  <button
                    type="button"
                    onClick={(e) => {
                      e.stopPropagation();
                      onRequestInstallInfo(item);
                    }}
                    className="flex min-h-[42px] items-center justify-center gap-2 rounded-lg border border-emerald-500/40 bg-emerald-500/10 px-4 text-xs font-semibold text-emerald-300 transition-colors hover:bg-emerald-500/20 whitespace-nowrap shrink-0 cursor-pointer"
                  >
                    <Download className="h-3.5 w-3.5" />
                    Install (Planned)
                  </button>
                </div>
              );
            })
          )}
        </div>

        {/* Detail Sidebar */}
        <aside
          className={`flex flex-col gap-4 rounded-xl border border-[var(--forest-border)] bg-[var(--forest-surface)] p-5 self-start ${
            isPortrait ? '' : 'lg:col-span-4'
          }`}
        >
          <div>
            <p className="text-xs text-emerald-400">Selected Target</p>
            <h3 className="mt-1 font-display text-xl font-bold text-[var(--text-primary)]">
              {selectedVersion.title}
            </h3>
            <p className="mt-2 text-xs leading-relaxed text-[var(--text-secondary)]">
              {selectedVersion.summary}
            </p>
          </div>

          <dl className="flex flex-col gap-2.5 border-t border-[var(--forest-border)] pt-4 font-mono-tabular text-xs">
            <div className="flex justify-between">
              <dt className="text-[var(--text-muted)]">Version ID</dt>
              <dd className="text-[var(--text-primary)]">{selectedVersion.id}</dd>
            </div>
            <div className="flex justify-between">
              <dt className="text-[var(--text-muted)]">Channel</dt>
              <dd className="capitalize text-[var(--text-primary)]">{selectedVersion.channel}</dd>
            </div>
            <div className="flex justify-between">
              <dt className="text-[var(--text-muted)]">Java Target</dt>
              <dd className="text-[var(--text-primary)]">{selectedVersion.javaRequirement}</dd>
            </div>
            <div className="flex justify-between">
              <dt className="text-[var(--text-muted)]">Est. Size</dt>
              <dd className="text-[var(--text-primary)]">~{selectedVersion.estimatedSizeMb} MB</dd>
            </div>
            <div className="flex justify-between">
              <dt className="text-[var(--text-muted)]">Status</dt>
              <dd className="text-amber-300">Sample only</dd>
            </div>
          </dl>

          <button
            type="button"
            onClick={() => onRequestInstallInfo(selectedVersion)}
            className="min-h-[44px] w-full rounded-lg bg-[var(--emerald-core)] px-4 text-xs font-semibold text-[#041209] transition-colors hover:bg-[var(--emerald-bright)] cursor-pointer"
          >
            Preview Install Flow
          </button>
        </aside>
      </div>
    </div>
  );
}
