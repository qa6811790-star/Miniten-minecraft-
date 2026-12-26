import React from 'react';
import {
  Home,
  Layers,
  Puzzle,
  Settings,
  UserCircle2,
  Smartphone,
  Monitor,
  Code2,
  ArrowLeft,
} from 'lucide-react';
import type {
  GameVersionItem,
  LauncherSettingsState,
  NavTab,
} from './data/launcherData';
import {
  DEFAULT_SETTINGS,
  SAMPLE_MODS,
  SAMPLE_VERSIONS,
} from './data/launcherData';
import type { LocalPlayerProfile } from './data/localProfiles';
import {
  generateOfflinePlayerId,
  loadActiveLocalId,
  loadLocalProfiles,
  saveActiveLocalId,
  saveLocalProfiles,
  toActiveAccount,
  validateMinecraftUsername,
} from './data/localProfiles';
import { HomeView } from './components/screens/HomeView';
import { VersionsView } from './components/screens/VersionsView';
import { ModsView } from './components/screens/ModsView';
import { SettingsView } from './components/screens/SettingsView';
import { AccountView } from './components/screens/AccountView';
import { AndroidCodeExplorer } from './components/AndroidCodeExplorer';
import { MinitenCubeMark, NoticeModal } from './components/VoxelComponents';

type AppView = 'launcher' | 'android-code';
type OrientationMode = 'landscape' | 'portrait';

const NAV_ITEMS: { id: NavTab; label: string; icon: typeof Home }[] = [
  { id: 'home', label: 'Home', icon: Home },
  { id: 'versions', label: 'Versions', icon: Layers },
  { id: 'mods', label: 'Mods', icon: Puzzle },
  { id: 'settings', label: 'Settings', icon: Settings },
  { id: 'account', label: 'Account', icon: UserCircle2 },
];

export default function App() {
  const [view, setView] = React.useState<AppView>('launcher');
  const [orientation, setOrientation] = React.useState<OrientationMode>('landscape');
  const [tabHistory, setTabHistory] = React.useState<NavTab[]>(['home']);
  const activeTab = tabHistory[tabHistory.length - 1];

  const [selectedVersion, setSelectedVersion] = React.useState<GameVersionItem>(
    SAMPLE_VERSIONS[0]
  );
  const [settings, setSettings] = React.useState<LauncherSettingsState>(DEFAULT_SETTINGS);
  const [localProfiles, setLocalProfiles] = React.useState<LocalPlayerProfile[]>(() =>
    loadLocalProfiles()
  );
  const [activeLocalId, setActiveLocalId] = React.useState<string | null>(() =>
    loadActiveLocalId()
  );
  const activeProfileObj = React.useMemo(
    () => localProfiles.find((p) => p.profileId === activeLocalId) ?? null,
    [localProfiles, activeLocalId]
  );
  const activeAccount = React.useMemo(
    () => toActiveAccount(activeProfileObj),
    [activeProfileObj]
  );

  React.useEffect(() => {
    saveLocalProfiles(localProfiles);
  }, [localProfiles]);

  React.useEffect(() => {
    saveActiveLocalId(activeLocalId);
  }, [activeLocalId]);

  const [notice, setNotice] = React.useState<{
    title: string;
    message: string;
    meta?: string;
  } | null>(null);

  const navigateTab = (next: NavTab) => {
    setTabHistory((prev) => {
      if (prev[prev.length - 1] === next) return prev;
      return [...prev.slice(-10), next];
    });
  };

  const goBackTab = () => {
    setTabHistory((prev) => (prev.length > 1 ? prev.slice(0, -1) : prev));
  };

  const updateSettings = (patch: Partial<LauncherSettingsState>) => {
    setSettings((prev) => ({ ...prev, ...patch }));
  };

  const handleCreateLocal = (rawName: string): string | null => {
    const validationErr = validateMinecraftUsername(rawName);
    if (validationErr) return validationErr;
    const trimmed = rawName.trim();
    if (localProfiles.some((p) => p.username.toLowerCase() === trimmed.toLowerCase())) {
      return `A local profile named "${trimmed}" already exists.`;
    }
    const now = Date.now();
    const profile: LocalPlayerProfile = {
      profileId: `local_${now}_${Math.random().toString(36).slice(2, 8)}`,
      username: trimmed,
      offlineUuid: generateOfflinePlayerId(trimmed),
      createdAtMs: now,
      lastUsedAtMs: now,
    };
    setLocalProfiles((prev) => [profile, ...prev]);
    setActiveLocalId(profile.profileId);
    return null;
  };

  const handleSelectLocal = (profileId: string) => {
    setLocalProfiles((prev) =>
      prev.map((p) => (p.profileId === profileId ? { ...p, lastUsedAtMs: Date.now() } : p))
    );
    setActiveLocalId(profileId);
  };

  const handleRenameLocal = (profileId: string, rawNewName: string): string | null => {
    const validationErr = validateMinecraftUsername(rawNewName);
    if (validationErr) return validationErr;
    const trimmed = rawNewName.trim();
    if (
      localProfiles.some(
        (p) => p.profileId !== profileId && p.username.toLowerCase() === trimmed.toLowerCase()
      )
    ) {
      return `Another local profile already uses "${trimmed}".`;
    }
    const newUuid = generateOfflinePlayerId(trimmed);
    setLocalProfiles((prev) =>
      prev.map((p) =>
        p.profileId === profileId
          ? { ...p, username: trimmed, offlineUuid: newUuid, lastUsedAtMs: Date.now() }
          : p
      )
    );
    return null;
  };

  const handleDeleteLocal = (profileId: string) => {
    setLocalProfiles((prev) => prev.filter((p) => p.profileId !== profileId));
    if (activeLocalId === profileId) {
      setActiveLocalId(null);
    }
  };

  const handlePlayClick = () => {
    const accountLine =
      activeAccount.type === 'LOCAL'
        ? `• Player Profile (LOCAL): Ready — ${activeAccount.displayName} (offline single-player only; online servers require Microsoft OAuth)`
        : activeAccount.type === 'MICROSOFT'
          ? `• Player Profile (MICROSOFT): Ready — ${activeAccount.displayName}`
          : '• Player Profile (NONE): Select Continue with Microsoft or Local Player in Account';

    setNotice({
      title: 'Launch Blocked — 7-Step Preflight Report',
      message:
        'ProcessLifecycleManager ran the Phase 5 engine checklist and logged diagnostics:\n' +
        '• CPU ABI & JNI Bridge: libminiten_bridge.so built via CMake/NDK (CI ready)\n' +
        '• Pojav Native Bridge: Missing libpojavexec.so in jniLibs/arm64-v8a/\n' +
        '• Java Runtime: No ARM64 OpenJDK (libjli.so / libjvm.so) installed\n' +
        '• LWJGL3 Bridge: Missing jre_lwjgl3glfw JARs (desktop natives rejected)\n' +
        `• Renderer (${settings.renderer.toUpperCase()}): Native translation .so not bundled\n` +
        `• Game Files (${selectedVersion.id}): client.jar not downloaded\n` +
        accountLine,
      meta: `Target: ${selectedVersion.id} · Mode: ${activeAccount.type} · RAM: ${settings.allocatedRamMb} MB`,
    });
  };

  const handlePlannedAction = (title: string, message: string) => {
    setNotice({ title, message });
  };

  const themeClass =
    settings.theme === 'emerald_canopy'
      ? 'theme-emerald-canopy'
      : settings.theme === 'obsidian_night'
        ? 'theme-obsidian-night'
        : '';

  const isPortrait = orientation === 'portrait';

  return (
    <div
      className={`min-h-screen bg-[var(--forest-obsidian)] text-[var(--text-primary)] ${themeClass}`}
    >
      {/* Top Bar — clean 3-zone single-line header */}
      <header className="sticky top-0 z-30 border-b border-[var(--forest-border)] bg-[var(--forest-obsidian)]/92 backdrop-blur-md">
        <div className="mx-auto flex h-16 max-w-7xl items-center justify-between gap-6 px-4 sm:px-6">
          {/* Zone 1: Brand Wordmark */}
          <button
            type="button"
            onClick={() => {
              setView('launcher');
              navigateTab('home');
            }}
            className="flex items-center gap-2.5 whitespace-nowrap shrink-0 cursor-pointer"
          >
            <MinitenCubeMark className="h-7 w-7 shrink-0" />
            <span className="font-display text-lg font-bold tracking-tight text-[var(--text-primary)]">
              Miniten Launcher
            </span>
          </button>

          {/* Zone 2: Concise single-line navigation switches */}
          <nav className="hidden items-center gap-6 text-sm font-medium sm:flex">
            <button
              type="button"
              onClick={() => setView('launcher')}
              className={`whitespace-nowrap shrink-0 transition-colors cursor-pointer ${
                view === 'launcher'
                  ? 'text-emerald-300 underline decoration-emerald-400 decoration-2 underline-offset-8'
                  : 'text-[var(--text-secondary)] hover:text-[var(--text-primary)]'
              }`}
            >
              Launcher UI
            </button>
            <button
              type="button"
              onClick={() => setView('android-code')}
              className={`whitespace-nowrap shrink-0 transition-colors cursor-pointer ${
                view === 'android-code'
                  ? 'text-emerald-300 underline decoration-emerald-400 decoration-2 underline-offset-8'
                  : 'text-[var(--text-secondary)] hover:text-[var(--text-primary)]'
              }`}
            >
              Android Project
            </button>
            <button
              type="button"
              onClick={() => {
                setView('launcher');
                setOrientation('landscape');
              }}
              className={`inline-flex items-center gap-1.5 whitespace-nowrap shrink-0 transition-colors cursor-pointer ${
                view === 'launcher' && !isPortrait
                  ? 'text-[var(--text-primary)]'
                  : 'text-[var(--text-muted)] hover:text-[var(--text-primary)]'
              }`}
            >
              <Monitor className="h-4 w-4" />
              Landscape
            </button>
            <button
              type="button"
              onClick={() => {
                setView('launcher');
                setOrientation('portrait');
              }}
              className={`inline-flex items-center gap-1.5 whitespace-nowrap shrink-0 transition-colors cursor-pointer ${
                view === 'launcher' && isPortrait
                  ? 'text-[var(--text-primary)]'
                  : 'text-[var(--text-muted)] hover:text-[var(--text-primary)]'
              }`}
            >
              <Smartphone className="h-4 w-4" />
              Portrait
            </button>
          </nav>

          {/* Zone 3: Single primary contextual action */}
          <div className="flex items-center shrink-0">
            <button
              type="button"
              onClick={() =>
                setView((v) => (v === 'android-code' ? 'launcher' : 'android-code'))
              }
              className="flex min-h-[38px] items-center gap-2 rounded-lg border border-[var(--forest-border)] bg-[var(--forest-surface)] px-3.5 text-xs font-semibold text-[var(--text-primary)] transition-colors hover:border-emerald-500/50 whitespace-nowrap shrink-0 cursor-pointer"
            >
              <Code2 className="h-4 w-4 text-emerald-400" />
              {view === 'android-code' ? 'Back to UI' : 'Kotlin Code'}
            </button>
          </div>
        </div>
      </header>

      {/* Main Content */}
      <main className="mx-auto max-w-7xl px-4 py-6 sm:px-6">
        {view === 'android-code' ? (
          <AndroidCodeExplorer />
        ) : (
          <div
            className={`mx-auto transition-all duration-200 ${
              isPortrait
                ? 'max-w-[420px] rounded-[28px] border border-[var(--forest-border)] bg-[var(--forest-deep)] shadow-2xl overflow-hidden'
                : 'w-full'
            }`}
          >
            {/* Optional Android-style sub-header inside Portrait phone preview */}
            {isPortrait && (
              <div className="flex items-center justify-between border-b border-[var(--forest-border)] bg-[var(--forest-obsidian)] px-5 py-3 text-xs text-[var(--text-muted)]">
                <button
                  type="button"
                  onClick={goBackTab}
                  disabled={tabHistory.length <= 1}
                  className="inline-flex items-center gap-1 text-[var(--text-secondary)] disabled:opacity-35 cursor-pointer disabled:cursor-default"
                >
                  <ArrowLeft className="h-3.5 w-3.5" />
                  Back
                </button>
                <span className="font-mono-tabular">Portrait Preview</span>
                <span className="capitalize text-emerald-300">{activeTab}</span>
              </div>
            )}

            <div className={`flex ${isPortrait ? 'flex-col' : 'flex-col md:flex-row gap-6'}`}>
              {/* Landscape / Desktop Left Navigation Rail */}
              {!isPortrait && (
                <aside
                  aria-label="Launcher navigation"
                  className="hidden md:flex w-52 shrink-0 flex-col justify-between rounded-2xl border border-[var(--forest-border)] bg-[var(--forest-deep)] p-3 self-start sticky top-22"
                >
                  <nav className="flex flex-col gap-1">
                    {NAV_ITEMS.map((item) => {
                      const Icon = item.icon;
                      const active = activeTab === item.id;
                      return (
                        <button
                          key={item.id}
                          type="button"
                          onClick={() => navigateTab(item.id)}
                          className={`flex min-h-[44px] items-center gap-3 rounded-xl px-3.5 text-sm font-medium transition-all cursor-pointer ${
                            active
                              ? 'bg-emerald-500/15 text-emerald-300'
                              : 'text-[var(--text-secondary)] hover:bg-white/5 hover:text-[var(--text-primary)]'
                          }`}
                        >
                          <Icon
                            className={`h-4 w-4 transition-transform ${
                              active ? 'scale-110 text-emerald-400' : ''
                            }`}
                          />
                          <span>{item.label}</span>
                        </button>
                      );
                    })}
                  </nav>

                  <div className="mt-6 border-t border-[var(--forest-border)] px-2 pt-3">
                    <p className="font-mono-tabular text-[11px] text-[var(--text-muted)]">
                      Engine: Phase 1 UI
                    </p>
                    <p className="mt-0.5 font-mono-tabular text-[11px] text-amber-300">
                      Java: Not bundled
                    </p>
                  </div>
                </aside>
              )}

              {/* Active Screen Viewport */}
              <div
                className={`flex-1 min-w-0 ${
                  isPortrait ? 'max-h-[680px] overflow-y-auto px-4 pt-4 forest-scroll' : 'pb-20 md:pb-4'
                }`}
              >
                {activeTab === 'home' && (
                  <HomeView
                    selectedVersion={selectedVersion}
                    settings={settings}
                    account={activeAccount}
                    isPortrait={isPortrait}
                    onPlayClick={handlePlayClick}
                    onNavigate={navigateTab}
                  />
                )}
                {activeTab === 'versions' && (
                  <VersionsView
                    versions={SAMPLE_VERSIONS}
                    selectedVersion={selectedVersion}
                    isPortrait={isPortrait}
                    onSelectVersion={setSelectedVersion}
                    onRequestInstallInfo={(v) =>
                      handlePlannedAction(
                        'Install Queued (Planned Feature)',
                        `Downloading ${v.id} (${v.javaRequirement}) will connect to the official Minecraft version manifest and SHA-1 asset verifier in Phase 4 on Android.`
                      )
                    }
                  />
                )}
                {activeTab === 'mods' && (
                  <ModsView
                    mods={SAMPLE_MODS}
                    isPortrait={isPortrait}
                    onPlannedAction={handlePlannedAction}
                  />
                )}
                {activeTab === 'settings' && (
                  <SettingsView
                    settings={settings}
                    isPortrait={isPortrait}
                    onChange={updateSettings}
                  />
                )}
                {activeTab === 'account' && (
                  <AccountView
                    account={activeAccount}
                    localProfiles={localProfiles}
                    onCreateLocal={handleCreateLocal}
                    onSelectLocal={handleSelectLocal}
                    onRenameLocal={handleRenameLocal}
                    onDeleteLocal={handleDeleteLocal}
                    onSignOut={() => setActiveLocalId(null)}
                    onMicrosoftClick={() =>
                      handlePlannedAction(
                        'Microsoft OAuth 2.0 (Planned)',
                        'Official Microsoft browser OAuth 2.0 requires an Azure application client ID. It remains strictly separate from Local Player offline profiles — no fake tokens or password forms are used.'
                      )
                    }
                  />
                )}
              </div>

              {/* Bottom Navigation Bar (Portrait preview + mobile viewports) */}
              <nav
                aria-label="Mobile launcher navigation"
                className={`${
                  isPortrait
                    ? 'grid'
                    : 'fixed bottom-0 left-0 right-0 z-30 grid md:hidden'
                } grid-cols-5 border-t border-[var(--forest-border)] bg-[var(--forest-obsidian)]/95 backdrop-blur-md`}
              >
                {NAV_ITEMS.map((item) => {
                  const Icon = item.icon;
                  const active = activeTab === item.id;
                  return (
                    <button
                      key={item.id}
                      type="button"
                      onClick={() => navigateTab(item.id)}
                      className="flex min-h-[60px] flex-col items-center justify-center gap-1 px-1 py-2 transition-colors cursor-pointer"
                    >
                      <Icon
                        className={`h-5 w-5 transition-transform ${
                          active ? 'scale-110 text-emerald-400' : 'text-[var(--text-muted)]'
                        }`}
                      />
                      <span
                        className={`text-[10px] font-medium ${
                          active ? 'text-emerald-300' : 'text-[var(--text-muted)]'
                        }`}
                      >
                        {item.label}
                      </span>
                    </button>
                  );
                })}
              </nav>
            </div>
          </div>
        )}
      </main>

      {notice && (
        <NoticeModal
          title={notice.title}
          message={notice.message}
          meta={notice.meta}
          onClose={() => setNotice(null)}
        />
      )}
    </div>
  );
}
