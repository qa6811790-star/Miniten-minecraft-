import React from 'react';
import { FolderPlus, PackageOpen, Upload } from 'lucide-react';
import type { ModCategory, ModCatalogItem } from '../../data/launcherData';
import { LAUNCHER_ASSETS, MOD_CATEGORIES } from '../../data/launcherData';
import { VoxelMediaImage } from '../VoxelComponents';

interface ModsViewProps {
  mods: ModCatalogItem[];
  isPortrait: boolean;
  onPlannedAction: (title: string, message: string) => void;
}

export function ModsView({ mods, isPortrait, onPlannedAction }: ModsViewProps) {
  const [category, setCategory] = React.useState<ModCategory>('fabric');
  const activeMeta = MOD_CATEGORIES.find((c) => c.id === category)!;
  const visibleItems = React.useMemo(
    () => mods.filter((item) => item.category === category),
    [mods, category]
  );

  return (
    <div className="screen-reveal flex flex-col gap-5 pb-6">
      {/* Header Split with isometric voxel workshop illustration */}
      <section
        className={`grid overflow-hidden rounded-2xl border border-[var(--forest-border)] bg-[var(--forest-surface)] ${
          isPortrait ? 'grid-cols-1' : 'grid-cols-1 md:grid-cols-12'
        }`}
      >
        <div
          className={`flex flex-col justify-center p-5 sm:p-6 ${
            isPortrait ? '' : 'md:col-span-7'
          }`}
        >
          <h2 className="font-display text-2xl font-bold text-[var(--text-primary)]">
            Mod & Pack Manager
          </h2>
          <p className="mt-2 max-w-lg text-sm leading-relaxed text-[var(--text-secondary)]">
            Dedicated slots for Forge, Fabric, Quilt, installed mods, resource packs, and shader
            packs. Local file importing and loader installers are planned for Phase 2.
          </p>
          <div className="mt-4 flex flex-wrap gap-2.5">
            <button
              type="button"
              onClick={() =>
                onPlannedAction(
                  'Import File (Planned Feature)',
                  `Selecting local .jar or .zip files for ${activeMeta.label} will connect to Android Storage Access Framework in Phase 2.`
                )
              }
              className="flex min-h-[44px] items-center gap-2 rounded-lg bg-[var(--emerald-core)] px-4 text-xs font-semibold text-[#041209] transition-colors hover:bg-[var(--emerald-bright)] whitespace-nowrap cursor-pointer"
            >
              <Upload className="h-4 w-4" />
              Import Package
            </button>
            <button
              type="button"
              onClick={() =>
                onPlannedAction(
                  'Directory Picker (Planned Feature)',
                  'Opening the managed game directory will be wired after storage initialization is added in Phase 2.'
                )
              }
              className="flex min-h-[44px] items-center gap-2 rounded-lg border border-[var(--forest-border)] bg-[var(--forest-deep)] px-4 text-xs font-medium text-[var(--text-primary)] transition-colors hover:border-emerald-500/40 whitespace-nowrap cursor-pointer"
            >
              <FolderPlus className="h-4 w-4 text-emerald-400" />
              Manage Folders
            </button>
          </div>
        </div>
        <div className={`${isPortrait ? 'h-44' : 'h-48 md:col-span-5 md:h-auto'} relative`}>
          <VoxelMediaImage
            src={LAUNCHER_ASSETS.modBackdrop}
            alt="Isometric voxel modding alchemy workshop"
            className="h-full w-full object-cover"
          />
        </div>
      </section>

      {/* Scrollable Category Tabs */}
      <div className="flex gap-1.5 overflow-x-auto pb-1 forest-scroll">
        {MOD_CATEGORIES.map((tab) => {
          const active = tab.id === category;
          return (
            <button
              key={tab.id}
              type="button"
              onClick={() => setCategory(tab.id)}
              className={`min-h-[40px] rounded-lg border px-4 text-xs font-semibold transition-colors whitespace-nowrap shrink-0 cursor-pointer ${
                active
                  ? 'border-emerald-400 bg-emerald-500/15 text-emerald-300'
                  : 'border-[var(--forest-border)] bg-[var(--forest-surface)] text-[var(--text-secondary)] hover:text-[var(--text-primary)]'
              }`}
            >
              {tab.label}
            </button>
          );
        })}
      </div>

      {/* Category Info Line */}
      <p className="text-xs text-[var(--text-muted)]">
        {activeMeta.label} · {activeMeta.summary}
      </p>

      {/* Items / Empty State */}
      {visibleItems.length === 0 ? (
        <div className="flex flex-col items-center justify-center rounded-xl border border-[var(--forest-border)] bg-[var(--forest-surface)] px-6 py-12 text-center">
          <PackageOpen className="h-8 w-8 text-[var(--text-muted)]" />
          <h3 className="mt-3 font-display text-base font-bold text-[var(--text-primary)]">
            No {activeMeta.label} Added Yet
          </h3>
          <p className="mt-1 max-w-md text-xs leading-relaxed text-[var(--text-secondary)]">
            Fake installation actions are intentionally disabled in Phase 1. Import and package
            verification hooks are prepared for Phase 2 runtime integration.
          </p>
        </div>
      ) : (
        <div className={`grid gap-3 ${isPortrait ? 'grid-cols-1' : 'grid-cols-1 md:grid-cols-2'}`}>
          {visibleItems.map((item) => (
            <article
              key={item.id}
              className="flex flex-col justify-between rounded-xl border border-[var(--forest-border)] bg-[var(--forest-surface)] p-5"
            >
              <div>
                <h3 className="font-display text-base font-bold text-[var(--text-primary)]">
                  {item.name}
                </h3>
                <p className="mt-1 font-mono-tabular text-xs text-[var(--text-muted)]">
                  {item.loaderOrType} {item.version} · Target {item.targetGameVersion} · {item.author}
                </p>
                <p className="mt-2.5 text-xs leading-relaxed text-[var(--text-secondary)]">
                  {item.description}
                </p>
              </div>
              <div className="mt-4 flex items-center justify-between border-t border-[var(--forest-border)] pt-3">
                <span className="text-xs text-amber-300">Sample UI entry</span>
                <button
                  type="button"
                  onClick={() =>
                    onPlannedAction(
                      `${item.name} (Planned Feature)`,
                      `Installing ${item.loaderOrType} ${item.version} requires the Phase 2 profile downloader and Java runtime.`
                    )
                  }
                  className="text-xs font-semibold text-emerald-400 transition-colors hover:text-emerald-300 cursor-pointer"
                >
                  Inspect Setup
                </button>
              </div>
            </article>
          ))}
        </div>
      )}
    </div>
  );
}
