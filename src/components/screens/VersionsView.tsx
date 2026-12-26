import React from 'react';
import { Search, Upload, CheckCircle2, Info, Trash2, AlertTriangle } from 'lucide-react';
import type { GameVersionItem, VersionChannel } from '../../data/launcherData';
import { LAUNCHER_ASSETS } from '../../data/launcherData';
import { VoxelMediaImage } from '../VoxelComponents';

interface VersionsViewProps {
  versions: GameVersionItem[];
  selectedVersion: GameVersionItem | null;
  isPortrait: boolean;
  onSelectVersion: (v: GameVersionItem) => void;
  onUploadFile: (file: File) => Promise<{ ok: boolean; message: string }>;
  onDeleteVersion: (id: string) => void;
}

const CHANNEL_TABS: { id: VersionChannel | 'all'; label: string }[] = [
  { id: 'all', label: 'All' },
  { id: 'release', label: 'Release' },
  { id: 'snapshot', label: 'Snapshot' },
  { id: 'installed', label: 'Ready' },
];

export function VersionsView({
  versions,
  selectedVersion,
  isPortrait,
  onSelectVersion,
  onUploadFile,
  onDeleteVersion,
}: VersionsViewProps) {
  const [channel, setChannel] = React.useState<VersionChannel | 'all'>('all');
  const [query, setQuery] = React.useState('');
  const [uploadStatus, setUploadStatus] = React.useState<{
    busy: boolean;
    message: string;
    isError: boolean;
  }>({
    busy: false,
    message: 'Upload a Minecraft Version JSON (.json), Client JAR (.jar), or complete version package (.zip).',
    isError: false,
  });
  const [pendingDelete, setPendingDelete] = React.useState<GameVersionItem | null>(null);
  const fileInputRef = React.useRef<HTMLInputElement | null>(null);

  const triggerUpload = () => {
    fileInputRef.current?.click();
  };

  const handleFileChange = async (e: React.ChangeEvent<HTMLInputElement>) => {
    const file = e.target.files?.[0];
    e.target.value = '';
    if (!file) return;

    setUploadStatus({ busy: true, message: `Inspecting ${file.name}...`, isError: false });
    const result = await onUploadFile(file);
    setUploadStatus({ busy: false, message: result.message, isError: !result.ok });
  };

  const filtered = React.useMemo(() => {
    const q = query.trim().toLowerCase();
    return versions.filter((item) => {
      const channelMatch =
        channel === 'all'
          ? true
          : channel === 'installed'
            ? item.isInstalled
            : item.channel === channel;
      const queryMatch =
        !q ||
        item.id.toLowerCase().includes(q) ||
        item.title.toLowerCase().includes(q);
      return channelMatch && queryMatch;
    });
  }, [versions, channel, query]);

  return (
    <div className="screen-reveal flex flex-col gap-5 pb-6">
      <input
        ref={fileInputRef}
        type="file"
        accept=".json,.jar,.zip,application/json,application/java-archive,application/zip"
        onChange={handleFileChange}
        className="hidden"
        aria-label="Upload Minecraft version file"
      />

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
            Upload-only version catalog. No Minecraft versions are preloaded. Import a Version JSON
            (.json), Client JAR (.jar), or complete version package (.zip). On Android, files are
            metadata-verified and stored inside internal launcher folders.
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

      {/* Upload Action Strip */}
      <div className="flex flex-col justify-between gap-3 rounded-xl border border-[var(--forest-border)] bg-[var(--forest-surface)] p-4 sm:flex-row sm:items-center">
        <div className="min-w-0">
          <p className="text-sm font-semibold text-[var(--text-primary)]">
            Import Minecraft Version
          </p>
          <p
            className={`mt-0.5 text-xs ${
              uploadStatus.isError ? 'text-amber-300' : 'text-[var(--text-muted)]'
            }`}
          >
            {uploadStatus.message}
          </p>
        </div>
        <div className="flex items-center gap-3 shrink-0">
          <button
            type="button"
            disabled={uploadStatus.busy}
            onClick={triggerUpload}
            className="inline-flex min-h-[40px] items-center gap-2 rounded-lg bg-[var(--emerald-core)] px-4 text-xs font-semibold text-[#041209] transition-colors hover:bg-[var(--emerald-bright)] disabled:opacity-50 whitespace-nowrap cursor-pointer"
          >
            <Upload className="h-3.5 w-3.5" />
            {uploadStatus.busy ? 'Importing...' : 'Upload Version'}
          </button>
        </div>
      </div>

      {/* Main Split: Version List + Selected Info Panel */}
      <div className={`grid gap-4 ${isPortrait ? 'grid-cols-1' : 'grid-cols-1 lg:grid-cols-12'}`}>
        <div className={`flex flex-col gap-3 ${isPortrait ? '' : 'lg:col-span-8'}`}>
          {versions.length === 0 ? (
            <div className="flex flex-col items-center justify-center rounded-xl border border-[var(--forest-border)] bg-[var(--forest-surface)] p-10 text-center">
              <Info className="h-6 w-6 text-[var(--text-muted)]" />
              <p className="mt-3 font-display text-base font-bold text-[var(--text-primary)]">
                No Minecraft Versions Installed
              </p>
              <p className="mt-1 max-w-sm text-xs text-[var(--text-secondary)]">
                Upload a Minecraft Version JSON (.json), Client JAR (.jar), or complete version ZIP package to add your first version.
              </p>
              <button
                type="button"
                onClick={triggerUpload}
                className="mt-4 inline-flex min-h-[40px] items-center gap-2 rounded-lg bg-[var(--emerald-core)] px-5 text-xs font-semibold text-[#041209] transition-colors hover:bg-[var(--emerald-bright)] cursor-pointer"
              >
                <Upload className="h-3.5 w-3.5" />
                Upload Version
              </button>
            </div>
          ) : filtered.length === 0 ? (
            <div className="flex flex-col items-center justify-center rounded-xl border border-[var(--forest-border)] bg-[var(--forest-surface)] p-10 text-center">
              <Info className="h-6 w-6 text-[var(--text-muted)]" />
              <p className="mt-3 font-display text-base font-bold text-[var(--text-primary)]">
                {channel === 'installed'
                  ? 'No Ready Versions Yet'
                  : 'No Matching Versions'}
              </p>
              <p className="mt-1 max-w-sm text-xs text-[var(--text-secondary)]">
                {channel === 'installed'
                  ? 'Incomplete imports require both a valid Version JSON and Client JAR before they can be launched.'
                  : `No imported versions matched "${query}".`}
              </p>
            </div>
          ) : (
            filtered.map((item) => {
              const isSelected = item.id === selectedVersion?.id;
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
                      {!item.isInstalled && (
                        <span className="inline-flex items-center gap-1 text-xs font-medium text-amber-300">
                          <AlertTriangle className="h-3.5 w-3.5" />
                          Incomplete
                        </span>
                      )}
                    </div>
                    <p className="mt-1 font-mono-tabular text-xs text-[var(--text-muted)]">
                      {item.releaseDate} · {item.javaRequirement} · ~{item.estimatedSizeMb} MB ·{' '}
                      {item.isInstalled ? 'Ready' : 'Incomplete'}
                    </p>
                    <p className="mt-1.5 text-xs text-[var(--text-secondary)]">{item.summary}</p>
                  </div>

                  <div className="flex items-center gap-2 shrink-0">
                    {!item.isInstalled && (
                      <button
                        type="button"
                        onClick={(e) => {
                          e.stopPropagation();
                          triggerUpload();
                        }}
                        className="flex min-h-[38px] items-center justify-center gap-1.5 rounded-lg border border-emerald-500/40 bg-emerald-500/10 px-3 text-xs font-semibold text-emerald-300 transition-colors hover:bg-emerald-500/20 whitespace-nowrap cursor-pointer"
                      >
                        <Upload className="h-3.5 w-3.5" />
                        Complete
                      </button>
                    )}
                    <button
                      type="button"
                      onClick={(e) => {
                        e.stopPropagation();
                        setPendingDelete(item);
                      }}
                      className="flex min-h-[38px] items-center justify-center gap-1.5 rounded-lg border border-rose-500/35 bg-rose-500/10 px-3 text-xs font-semibold text-rose-300 transition-colors hover:bg-rose-500/20 whitespace-nowrap cursor-pointer"
                    >
                      <Trash2 className="h-3.5 w-3.5" />
                      Delete
                    </button>
                  </div>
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
          {selectedVersion ? (
            <>
              <div>
                <p className="text-xs text-emerald-400">Selected Version</p>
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
                  <dt className="text-[var(--text-muted)]">Status</dt>
                  <dd className={selectedVersion.isInstalled ? 'text-emerald-300' : 'text-amber-300'}>
                    {selectedVersion.isInstalled ? 'Ready' : 'Incomplete'}
                  </dd>
                </div>
              </dl>

              <button
                type="button"
                onClick={() => setPendingDelete(selectedVersion)}
                className="min-h-[42px] w-full rounded-lg border border-rose-500/40 bg-rose-500/10 px-4 text-xs font-semibold text-rose-300 transition-colors hover:bg-rose-500/20 cursor-pointer"
              >
                Delete Version
              </button>
            </>
          ) : (
            <div>
              <p className="text-xs text-[var(--text-muted)]">Selected Version</p>
              <h3 className="mt-1 font-display text-lg font-bold text-[var(--text-primary)]">
                No Minecraft Versions Installed
              </h3>
              <p className="mt-2 text-xs leading-relaxed text-[var(--text-secondary)]">
                Play stays disabled until a complete version (valid Version JSON and Client JAR) is uploaded.
              </p>
            </div>
          )}
        </aside>
      </div>

      {/* Delete Confirmation Modal */}
      {pendingDelete && (
        <div
          role="dialog"
          aria-modal="true"
          aria-labelledby="delete-version-title"
          className="fixed inset-0 z-50 flex items-center justify-center bg-black/70 p-4 backdrop-blur-sm"
        >
          <div className="w-full max-w-md rounded-2xl border border-[var(--forest-border)] bg-[var(--forest-surface)] p-6 shadow-2xl">
            <h3
              id="delete-version-title"
              className="font-display text-lg font-bold text-[var(--text-primary)]"
            >
              Delete Version {pendingDelete.id}?
            </h3>
            <p className="mt-2 text-xs leading-relaxed text-[var(--text-secondary)]">
              This removes the imported entry for {pendingDelete.id} from your launcher version list.
            </p>
            <div className="mt-5 flex items-center justify-end gap-3">
              <button
                type="button"
                onClick={() => setPendingDelete(null)}
                className="min-h-[38px] rounded-lg border border-[var(--forest-border)] bg-[var(--forest-deep)] px-4 text-xs font-semibold text-[var(--text-primary)] cursor-pointer"
              >
                Cancel
              </button>
              <button
                type="button"
                onClick={() => {
                  const id = pendingDelete.id;
                  setPendingDelete(null);
                  onDeleteVersion(id);
                }}
                className="min-h-[38px] rounded-lg bg-rose-500 px-4 text-xs font-semibold text-white cursor-pointer hover:bg-rose-400"
              >
                Delete Version
              </button>
            </div>
          </div>
        </div>
      )}
    </div>
  );
}
