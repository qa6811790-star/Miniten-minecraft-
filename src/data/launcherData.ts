export type NavTab = 'home' | 'versions' | 'mods' | 'settings' | 'account';
export type VersionChannel = 'release' | 'snapshot' | 'installed';
export type ModCategory =
  | 'forge'
  | 'fabric'
  | 'quilt'
  | 'installed_mods'
  | 'resource_packs'
  | 'shader_packs';
export type RendererId = 'gl4es' | 'zink' | 'angle' | 'vulkan_native';
export type ThemeId = 'deep_forest' | 'emerald_canopy' | 'obsidian_night';
export type GraphicsPresetId = 'low' | 'medium' | 'high';

export interface GameVersionItem {
  id: string;
  title: string;
  channel: Exclude<VersionChannel, 'installed'>;
  releaseDate: string;
  javaRequirement: string;
  estimatedSizeMb: number;
  summary: string;
  isInstalled: boolean;
  isSampleOnly: true;
}

export interface ModCatalogItem {
  id: string;
  name: string;
  loaderOrType: string;
  version: string;
  targetGameVersion: string;
  author: string;
  category: ModCategory;
  description: string;
  isSampleOnly: true;
}

export interface LauncherSettingsState {
  allocatedRamMb: number;
  resolutionScalePercent: number;
  fpsCap: number;
  renderer: RendererId;
  touchControlsEnabled: boolean;
  virtualControlsScale: number;
  keyboardMouseMode: boolean;
  language: string;
  theme: ThemeId;
  storagePath: string;
  renderDistanceChunks: number;
  graphicsPreset: GraphicsPresetId;
  vsyncEnabled: boolean;
  shaderPreset: GraphicsPresetId;
}

export const LAUNCHER_ASSETS = {
  heroForest: '/src/assets/images/miniten_hero_forest_1798263589486.jpg',
  launcherIcon: '/src/assets/images/miniten_launcher_icon_1798263591653.jpg',
  worldBanner: '/src/assets/images/miniten_world_banner_1798263591644.jpg',
  modBackdrop: '/src/assets/images/miniten_mod_backdrop_1798263591936.jpg',
};

export const SAMPLE_VERSIONS: GameVersionItem[] = [
  {
    id: '1.21.4',
    title: 'Release 1.21.4',
    channel: 'release',
    releaseDate: 'Dec 2024',
    javaRequirement: 'Java 21',
    estimatedSizeMb: 420,
    summary: 'Sample release entry awaiting official Mojang version_manifest_v2.json sync.',
    isInstalled: false,
    isSampleOnly: true,
  },
  {
    id: '1.21.1',
    title: 'Release 1.21.1',
    channel: 'release',
    releaseDate: 'Aug 2024',
    javaRequirement: 'Java 21',
    estimatedSizeMb: 412,
    summary: 'Common modding baseline for Fabric and NeoForge ecosystems (sample entry).',
    isInstalled: false,
    isSampleOnly: true,
  },
  {
    id: '1.20.4',
    title: 'Release 1.20.4',
    channel: 'release',
    releaseDate: 'Dec 2023',
    javaRequirement: 'Java 17',
    estimatedSizeMb: 385,
    summary: 'Widely supported Java 17 target for mobile renderers (sample entry).',
    isInstalled: false,
    isSampleOnly: true,
  },
  {
    id: '1.19.4',
    title: 'Release 1.19.4',
    channel: 'release',
    releaseDate: 'Mar 2023',
    javaRequirement: 'Java 17',
    estimatedSizeMb: 350,
    summary: 'Legacy release entry prepared for multi-runtime switching.',
    isInstalled: false,
    isSampleOnly: true,
  },
  {
    id: '25w06a',
    title: 'Snapshot 25w06a',
    channel: 'snapshot',
    releaseDate: 'Feb 2025',
    javaRequirement: 'Java 21',
    estimatedSizeMb: 435,
    summary: 'Sample snapshot entry for upcoming manifest channel filtering.',
    isInstalled: false,
    isSampleOnly: true,
  },
  {
    id: '24w44a',
    title: 'Snapshot 24w44a',
    channel: 'snapshot',
    releaseDate: 'Oct 2024',
    javaRequirement: 'Java 21',
    estimatedSizeMb: 428,
    summary: 'Experimental preview entry showing snapshot metadata layout.',
    isInstalled: false,
    isSampleOnly: true,
  },
];

export const MOD_CATEGORIES: { id: ModCategory; label: string; summary: string }[] = [
  { id: 'forge', label: 'Forge', summary: 'Classic mod loader profiles and installer hooks.' },
  { id: 'fabric', label: 'Fabric', summary: 'Lightweight mod loader optimized for ARM64 phones.' },
  { id: 'quilt', label: 'Quilt', summary: 'Community-driven modular loader target.' },
  { id: 'installed_mods', label: 'Installed Mods', summary: 'Local .jar library list (empty in Phase 1).' },
  { id: 'resource_packs', label: 'Resource Packs', summary: 'Texture and audio archives (.zip).' },
  { id: 'shader_packs', label: 'Shader Packs', summary: 'GLSL/Iris packs requiring supported mobile renderer.' },
];

export const SAMPLE_MODS: ModCatalogItem[] = [
  {
    id: 'forge-profile-slot',
    name: 'Forge Loader Profile',
    loaderOrType: 'Forge',
    version: '54.0.12',
    targetGameVersion: '1.21.4',
    author: 'Sample Slot',
    category: 'forge',
    description: 'Layout preview showing how verified Forge loader profiles will appear after Phase 2.',
    isSampleOnly: true,
  },
  {
    id: 'fabric-api-slot',
    name: 'Fabric Loader & API',
    loaderOrType: 'Fabric',
    version: '0.16.10',
    targetGameVersion: '1.21.4',
    author: 'Sample Slot',
    category: 'fabric',
    description: 'Preview entry demonstrating version compatibility metadata and import readiness.',
    isSampleOnly: true,
  },
  {
    id: 'quilt-core-slot',
    name: 'Quilt Standard Libraries',
    loaderOrType: 'Quilt',
    version: '9.1.0',
    targetGameVersion: '1.20.4',
    author: 'Sample Slot',
    category: 'quilt',
    description: 'Preview slot for Quilt loader configuration and dependency resolution.',
    isSampleOnly: true,
  },
];

export const RENDERER_OPTIONS: { id: RendererId; label: string; note: string }[] = [
  { id: 'gl4es', label: 'Holy GL4ES', note: 'Balanced OpenGL ES 2/3 translation' },
  { id: 'zink', label: 'Zink (Vulkan)', note: 'Requires Vulkan 1.1+ mobile driver' },
  { id: 'angle', label: 'ANGLE', note: 'Alternative translation layer (planned)' },
  { id: 'vulkan_native', label: 'Native Vulkan', note: 'Experimental Phase 2 extension' },
];

export const THEME_OPTIONS: { id: ThemeId; label: string; swatch: string }[] = [
  { id: 'deep_forest', label: 'Deep Forest', swatch: '#10b981' },
  { id: 'emerald_canopy', label: 'Emerald Canopy', swatch: '#22c55e' },
  { id: 'obsidian_night', label: 'Obsidian Night', swatch: '#34d399' },
];

export const GRAPHICS_PRESET_OPTIONS: {
  id: GraphicsPresetId;
  label: string;
  renderDistanceChunks: number;
  fpsCap: number;
  resolutionScalePercent: number;
  note: string;
}[] = [
  { id: 'low', label: 'Low', renderDistanceChunks: 4, fpsCap: 30, resolutionScalePercent: 65, note: 'Fast · 4 chunks · 65% scale' },
  { id: 'medium', label: 'Medium', renderDistanceChunks: 8, fpsCap: 60, resolutionScalePercent: 80, note: 'Balanced · 8 chunks · 80% scale' },
  { id: 'high', label: 'High', renderDistanceChunks: 12, fpsCap: 60, resolutionScalePercent: 100, note: 'High · 12 chunks · 100% scale' },
];

export const DEFAULT_SETTINGS: LauncherSettingsState = {
  allocatedRamMb: 2048,
  resolutionScalePercent: 80,
  fpsCap: 60,
  renderer: 'gl4es',
  touchControlsEnabled: true,
  virtualControlsScale: 100,
  keyboardMouseMode: false,
  language: 'English',
  theme: 'deep_forest',
  storagePath: '/Android/data/com.miniten.launcher/files',
  renderDistanceChunks: 8,
  graphicsPreset: 'medium',
  vsyncEnabled: false,
  shaderPreset: 'low',
};

export const LANGUAGE_OPTIONS = ['English', 'Español', 'Português', 'Français', 'Deutsch', '日本語'];
