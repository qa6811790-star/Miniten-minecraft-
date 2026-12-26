import React from 'react';
import {
  ShieldCheck,
  LogOut,
  UserCircle2,
  ExternalLink,
  Pencil,
  Trash2,
  Check,
  X,
  WifiOff,
} from 'lucide-react';
import type { ActiveAccountState, LocalPlayerProfile } from '../../data/localProfiles';
import { validateMinecraftUsername } from '../../data/localProfiles';

interface AccountViewProps {
  account: ActiveAccountState;
  localProfiles: LocalPlayerProfile[];
  onCreateLocal: (username: string) => string | null;
  onSelectLocal: (profileId: string) => void;
  onRenameLocal: (profileId: string, newName: string) => string | null;
  onDeleteLocal: (profileId: string) => void;
  onSignOut: () => void;
  onMicrosoftClick: () => void;
}

export function AccountView({
  account,
  localProfiles,
  onCreateLocal,
  onSelectLocal,
  onRenameLocal,
  onDeleteLocal,
  onSignOut,
  onMicrosoftClick,
}: AccountViewProps) {
  const [playerName, setPlayerName] = React.useState('');
  const [formError, setFormError] = React.useState<string | null>(null);
  const [editingId, setEditingId] = React.useState<string | null>(null);
  const [editDraft, setEditDraft] = React.useState('');
  const [editError, setEditError] = React.useState<string | null>(null);

  const handleCreateSubmit = (e: React.FormEvent) => {
    e.preventDefault();
    const validationError = validateMinecraftUsername(playerName);
    if (validationError) {
      setFormError(validationError);
      return;
    }
    const err = onCreateLocal(playerName);
    if (err) {
      setFormError(err);
      return;
    }
    setPlayerName('');
    setFormError(null);
  };

  const handleSaveRename = (profileId: string) => {
    const err = onRenameLocal(profileId, editDraft);
    if (err) {
      setEditError(err);
      return;
    }
    setEditingId(null);
    setEditError(null);
  };

  return (
    <div className="screen-reveal flex flex-col gap-5 pb-6">
      <div>
        <h2 className="font-display text-2xl font-bold text-[var(--text-primary)]">Account</h2>
        <p className="mt-1 text-xs text-[var(--text-secondary)]">
          Choose between official Microsoft sign-in (online services) or a separate Local Player
          profile (offline single-player only).
        </p>
      </div>

      {/* Active Session Strip */}
      <section className="flex flex-col justify-between gap-4 rounded-2xl border border-[var(--forest-border)] bg-[var(--forest-surface)] p-5 sm:flex-row sm:items-center">
        <div className="flex items-start gap-4 min-w-0">
          <div className="flex h-12 w-12 items-center justify-center rounded-xl border border-[var(--forest-border)] bg-[var(--forest-deep)] text-emerald-400 shrink-0">
            <UserCircle2 className="h-7 w-7" />
          </div>
          <div className="min-w-0">
            <p className="font-mono-tabular text-xs font-semibold">
              <span
                className={
                  account.type === 'MICROSOFT'
                    ? 'text-emerald-300'
                    : account.type === 'LOCAL'
                      ? 'text-amber-300'
                      : 'text-[var(--text-muted)]'
                }
              >
                Account Type: {account.type}
              </span>
              <span className="text-[var(--text-muted)]">
                {' '}
                ·{' '}
                {account.type === 'LOCAL'
                  ? 'Offline Single-Player Only'
                  : account.type === 'MICROSOFT'
                    ? 'Verified OAuth Session'
                    : 'Signed Out'}
              </span>
            </p>
            <h3 className="mt-0.5 truncate font-display text-xl font-bold text-[var(--text-primary)]">
              {account.displayName}
            </h3>
            <p className="mt-0.5 break-all font-mono-tabular text-xs text-[var(--text-muted)]">
              ID: {account.uuid}
            </p>
          </div>
        </div>

        <button
          type="button"
          onClick={onSignOut}
          disabled={account.type === 'NONE'}
          className="flex min-h-[42px] items-center justify-center gap-2 rounded-lg border border-[var(--forest-border)] bg-[var(--forest-deep)] px-4 text-xs font-semibold text-[var(--text-secondary)] transition-colors hover:text-[var(--text-primary)] disabled:opacity-45 disabled:cursor-not-allowed whitespace-nowrap shrink-0 cursor-pointer"
        >
          <LogOut className="h-4 w-4" />
          {account.type === 'LOCAL' ? 'Deactivate Local' : 'Sign Out'}
        </button>
      </section>

      {/* Two Clear Login Choices */}
      <div className="grid gap-4 lg:grid-cols-2">
        {/* Choice 1: Microsoft */}
        <section className="flex flex-col justify-between rounded-2xl border border-[var(--forest-border)] bg-[var(--forest-surface)] p-6">
          <div>
            <p className="font-mono-tabular text-xs text-emerald-300">MICROSOFT · Online & Verified</p>
            <h3 className="mt-1.5 font-display text-lg font-bold text-[var(--text-primary)]">
              Continue with Microsoft
            </h3>
            <p className="mt-2 text-xs leading-relaxed text-[var(--text-secondary)]">
              Required for online multiplayer servers, Realms, and verified Minecraft ownership.
              Connects via legitimate OAuth 2.0 browser authentication — never requests passwords.
            </p>
          </div>
          <div className="mt-5">
            <button
              type="button"
              onClick={onMicrosoftClick}
              className="flex min-h-[46px] w-full items-center justify-center gap-2 rounded-lg bg-[var(--emerald-core)] px-5 text-sm font-semibold text-[#041209] transition-colors hover:bg-[var(--emerald-bright)] whitespace-nowrap cursor-pointer"
            >
              Continue with Microsoft
              <ExternalLink className="h-4 w-4" />
            </button>
          </div>
        </section>

        {/* Choice 2: Local Player */}
        <section className="flex flex-col justify-between rounded-2xl border border-[var(--forest-border)] bg-[var(--forest-surface)] p-6">
          <div>
            <p className="inline-flex items-center gap-1.5 font-mono-tabular text-xs text-amber-300">
              <WifiOff className="h-3.5 w-3.5" />
              LOCAL · Offline Single-Player Only
            </p>
            <h3 className="mt-1.5 font-display text-lg font-bold text-[var(--text-primary)]">
              Continue with Local Player
            </h3>
            <p className="mt-2 text-xs leading-relaxed text-[var(--text-secondary)]">
              Enter only a Minecraft player name (3–16 letters, numbers, or underscores). No email,
              password, or internet required. Never grants Microsoft ownership or fake tokens.
            </p>
          </div>

          <form onSubmit={handleCreateSubmit} className="mt-4 flex flex-col gap-3">
            <label className="block">
              <span className="text-xs text-[var(--text-secondary)]">Player Name</span>
              <input
                type="text"
                value={playerName}
                onChange={(e) => {
                  setPlayerName(e.target.value);
                  if (formError) setFormError(null);
                }}
                placeholder="e.g. ForestExplorer"
                maxLength={16}
                autoComplete="off"
                className="mt-1.5 min-h-[44px] w-full rounded-lg border border-[var(--forest-border)] bg-[var(--forest-deep)] px-3 text-sm text-[var(--text-primary)] placeholder:text-[var(--text-muted)] focus:border-emerald-400 focus:outline-none"
              />
            </label>
            {formError && (
              <p className="text-xs text-red-400" role="alert">
                {formError}
              </p>
            )}
            <button
              type="submit"
              className="min-h-[46px] w-full rounded-lg border border-amber-400/50 bg-amber-500/15 px-5 text-sm font-semibold text-amber-200 transition-colors hover:bg-amber-500/25 cursor-pointer"
            >
              Continue with Local Player
            </button>
          </form>
        </section>
      </div>

      {/* Local Player Profile Manager */}
      <section className="rounded-2xl border border-[var(--forest-border)] bg-[var(--forest-surface)] p-6">
        <div className="flex flex-wrap items-center justify-between gap-2">
          <div>
            <h3 className="font-display text-base font-bold text-[var(--text-primary)]">
              Local Player Profile Manager ({localProfiles.length})
            </h3>
            <p className="mt-0.5 text-xs text-[var(--text-muted)]">
              Saved locally in browser storage here and SQLite (miniten_profiles.db) on Android.
            </p>
          </div>
          <div className="inline-flex items-center gap-1.5 text-xs text-emerald-300">
            <ShieldCheck className="h-4 w-4" />
            Separated from Microsoft OAuth
          </div>
        </div>

        {localProfiles.length === 0 ? (
          <p className="mt-4 rounded-xl border border-[var(--forest-border)] bg-[var(--forest-deep)] px-4 py-6 text-center text-xs text-[var(--text-muted)]">
            No local profiles saved yet. Enter a player name above to create one offline.
          </p>
        ) : (
          <div className="mt-4 flex flex-col gap-2.5">
            {localProfiles.map((profile) => {
              const active = account.localProfileId === profile.profileId;
              const isEditing = editingId === profile.profileId;

              return (
                <div
                  key={profile.profileId}
                  className={`flex flex-col justify-between gap-3 rounded-xl border p-4 sm:flex-row sm:items-center ${
                    active
                      ? 'border-amber-400/60 bg-[var(--forest-elevated)]'
                      : 'border-[var(--forest-border)] bg-[var(--forest-deep)]'
                  }`}
                >
                  {isEditing ? (
                    <div className="flex flex-1 flex-col gap-2 sm:flex-row sm:items-center">
                      <input
                        type="text"
                        value={editDraft}
                        maxLength={16}
                        onChange={(e) => {
                          setEditDraft(e.target.value);
                          setEditError(null);
                        }}
                        className="min-h-[40px] flex-1 rounded-lg border border-emerald-400/60 bg-[var(--forest-obsidian)] px-3 text-sm text-[var(--text-primary)] focus:outline-none"
                      />
                      <div className="flex items-center gap-2">
                        <button
                          type="button"
                          onClick={() => handleSaveRename(profile.profileId)}
                          className="inline-flex min-h-[38px] items-center gap-1 rounded-lg bg-emerald-500 px-3 text-xs font-semibold text-[#041209] cursor-pointer"
                        >
                          <Check className="h-3.5 w-3.5" />
                          Save
                        </button>
                        <button
                          type="button"
                          onClick={() => {
                            setEditingId(null);
                            setEditError(null);
                          }}
                          className="inline-flex min-h-[38px] items-center gap-1 rounded-lg border border-[var(--forest-border)] px-3 text-xs text-[var(--text-secondary)] cursor-pointer"
                        >
                          <X className="h-3.5 w-3.5" />
                          Cancel
                        </button>
                      </div>
                      {editError && <p className="text-xs text-red-400">{editError}</p>}
                    </div>
                  ) : (
                    <>
                      <div className="min-w-0">
                        <p className="font-display text-base font-bold text-[var(--text-primary)]">
                          {profile.username}{' '}
                          <span className="font-mono-tabular text-xs font-semibold text-amber-300">
                            · LOCAL
                          </span>
                        </p>
                        <p className="mt-0.5 break-all font-mono-tabular text-[11px] text-[var(--text-muted)]">
                          Offline ID: {profile.offlineUuid}
                        </p>
                      </div>

                      <div className="flex items-center gap-2 shrink-0">
                        <button
                          type="button"
                          onClick={() => onSelectLocal(profile.profileId)}
                          className={`min-h-[36px] rounded-lg px-3.5 text-xs font-semibold transition-colors cursor-pointer ${
                            active
                              ? 'bg-amber-400 text-[#1b1202]'
                              : 'border border-[var(--forest-border)] bg-[var(--forest-surface)] text-[var(--text-primary)] hover:border-amber-400/50'
                          }`}
                        >
                          {active ? 'Active' : 'Use'}
                        </button>
                        <button
                          type="button"
                          aria-label={`Rename ${profile.username}`}
                          onClick={() => {
                            setEditingId(profile.profileId);
                            setEditDraft(profile.username);
                            setEditError(null);
                          }}
                          className="flex h-9 w-9 items-center justify-center rounded-lg border border-[var(--forest-border)] text-[var(--text-secondary)] hover:text-[var(--text-primary)] cursor-pointer"
                        >
                          <Pencil className="h-3.5 w-3.5" />
                        </button>
                        <button
                          type="button"
                          aria-label={`Delete ${profile.username}`}
                          onClick={() => onDeleteLocal(profile.profileId)}
                          className="flex h-9 w-9 items-center justify-center rounded-lg border border-[var(--forest-border)] text-[var(--text-secondary)] hover:border-red-400/50 hover:text-red-400 cursor-pointer"
                        >
                          <Trash2 className="h-3.5 w-3.5" />
                        </button>
                      </div>
                    </>
                  )}
                </div>
              );
            })}
          </div>
        )}
      </section>
    </div>
  );
}
