export type AccountTypeBadge = 'NONE' | 'LOCAL' | 'MICROSOFT';

export interface LocalPlayerProfile {
  profileId: string;
  username: string;
  offlineUuid: string;
  createdAtMs: number;
  lastUsedAtMs: number;
}

export interface ActiveAccountState {
  type: AccountTypeBadge;
  displayName: string;
  uuid: string;
  isMicrosoftAuthenticated: boolean;
  localProfileId: string | null;
}

const STORAGE_PROFILES_KEY = 'miniten_local_profiles_v1';
const STORAGE_ACTIVE_KEY = 'miniten_active_account_v1';
const USERNAME_PATTERN = /^[A-Za-z0-9_]{3,16}$/;

export function validateMinecraftUsername(raw: string): string | null {
  const trimmed = raw.trim();
  if (!trimmed) return 'Enter a player name.';
  if (trimmed.length < 3) return 'Player name must be at least 3 characters.';
  if (trimmed.length > 16) return 'Player name must be 16 characters or fewer.';
  if (!USERNAME_PATTERN.test(trimmed)) {
    return 'Use only letters, numbers, and underscores (_).';
  }
  return null;
}

/**
 * Generates a deterministic RFC-4122-shaped offline identifier from "OfflinePlayer:<name>".
 * Note: Android Kotlin uses exact MD5 UUIDv3 via java.security.MessageDigest("MD5").
 * Never represents a Microsoft account ID or ownership token.
 */
export function generateOfflinePlayerId(username: string): string {
  const input = `OfflinePlayer:${username}`;
  const hexWords = [0x67452301, 0xefcdab89, 0x98badcfe, 0x10325476];
  for (let i = 0; i < input.length; i += 1) {
    const code = input.charCodeAt(i);
    hexWords[0] = Math.imul(hexWords[0] ^ code, 0x01000193) >>> 0;
    hexWords[1] = Math.imul(hexWords[1] ^ (code + i), 0x85ebca6b) >>> 0;
    hexWords[2] = Math.imul(hexWords[2] ^ (code * 31), 0xc2b2ae35) >>> 0;
    hexWords[3] = Math.imul(hexWords[3] ^ (hexWords[0] + i), 0x27d4eb2f) >>> 0;
  }
  const bytes = new Uint8Array(16);
  const view = new DataView(bytes.buffer);
  hexWords.forEach((w, idx) => view.setUint32(idx * 4, w, false));
  bytes[6] = (bytes[6] & 0x0f) | 0x30; // version 3 shape
  bytes[8] = (bytes[8] & 0x3f) | 0x80; // RFC 4122 variant
  const hex = Array.from(bytes, (b) => b.toString(16).padStart(2, '0')).join('');
  return `${hex.slice(0, 8)}-${hex.slice(8, 12)}-${hex.slice(12, 16)}-${hex.slice(16, 20)}-${hex.slice(20, 32)}`;
}

export function loadLocalProfiles(): LocalPlayerProfile[] {
  try {
    const raw = localStorage.getItem(STORAGE_PROFILES_KEY);
    if (!raw) return [];
    const parsed = JSON.parse(raw);
    return Array.isArray(parsed) ? (parsed as LocalPlayerProfile[]) : [];
  } catch {
    return [];
  }
}

export function saveLocalProfiles(profiles: LocalPlayerProfile[]): void {
  try {
    localStorage.setItem(STORAGE_PROFILES_KEY, JSON.stringify(profiles));
  } catch {
    // Ignore storage quota restrictions in sandboxed browsers
  }
}

export function loadActiveLocalId(): string | null {
  try {
    const raw = localStorage.getItem(STORAGE_ACTIVE_KEY);
    if (!raw) return null;
    const parsed = JSON.parse(raw) as { mode?: string; id?: string | null };
    return parsed.mode === 'LOCAL' && typeof parsed.id === 'string' ? parsed.id : null;
  } catch {
    return null;
  }
}

export function saveActiveLocalId(profileId: string | null): void {
  try {
    if (!profileId) {
      localStorage.removeItem(STORAGE_ACTIVE_KEY);
    } else {
      localStorage.setItem(STORAGE_ACTIVE_KEY, JSON.stringify({ mode: 'LOCAL', id: profileId }));
    }
  } catch {
    // Ignore storage errors
  }
}

export function toActiveAccount(profile: LocalPlayerProfile | null): ActiveAccountState {
  if (!profile) {
    return {
      type: 'NONE',
      displayName: 'No Account Selected',
      uuid: 'Not linked',
      isMicrosoftAuthenticated: false,
      localProfileId: null,
    };
  }
  return {
    type: 'LOCAL',
    displayName: profile.username,
    uuid: profile.offlineUuid,
    isMicrosoftAuthenticated: false,
    localProfileId: profile.profileId,
  };
}
