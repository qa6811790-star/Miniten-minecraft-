# MINITEN LAUNCHER — Phase 6 Engineering Report
**Mods, Shaders, Resource Packs, Advanced Touch Controls & Performance Settings**

Version bumped to `0.6.0-phase6` (`versionCode = 6`) while preserving all Phase 1–5 architecture, UI theme, Microsoft + Local Player Login separation, and isolated Phase 4 instance storage (`instances/<id>/`).

---

## 1. Fully Implemented Modules

### Module 1: Mod Manager (`addons/ModArchiveManager.kt`)
- Storage Access Framework (`OpenDocument` / `ContentResolver`) `.jar` import into `<instanceDir>/mods/` without requesting broad legacy storage permissions.
- Real `ZipFile` inspection for Fabric (`fabric.mod.json`), Quilt (`quilt.mod.json`), NeoForge (`META-INF/neoforge.mods.toml`), and Forge (`META-INF/mods.toml`, `mcmod.info`).
- Reads `modId`, `displayName`, `version`, and declared dependencies (`depends` in Fabric).
- Real enable/disable toggling (`.jar` ↔ `.jar.disabled`) and deletion.
- Detects incompatible mod loaders (allowing Quilt instances to accept Fabric mods) and flags unrecognized JARs.

### Module 2: Shader Pack Manager (`addons/ShaderPackManager.kt`)
- SAF `.zip` import into `<instanceDir>/shaderpacks/` with real GLSL validation (`shaders/*.vsh|*.fsh|*.gsh`).
- Evaluates renderer compatibility via `GraphicsSurfaceController.inspect` / `RendererRegistry`:
  - Flags `GL4ES` as unable to compile modern GLSL 330/460 Iris shaders.
  - Checks Vulkan 1.1+ and native library presence for `Zink` (`libOSMesa.so`) and `MobileGlues` (`libmobileglues.so`).
- `ShaderQualityPreset` (`LOW`, `MEDIUM`, `HIGH`).
- Writes real `config/iris.properties` and `optionsshaders.txt` files directly into the instance directory.

### Module 3: Resource Pack Manager (`addons/ResourcePackManager.kt`)
- SAF `.zip` import into `<instanceDir>/resourcepacks/`.
- Reads `pack.mcmeta` (`pack_format`, `description`) and `pack.png` thumbnail bytes.
- Validates `pack_format` against known Minecraft versions (`1.19.4→13`, `1.20.1→15`, `1.20.4→22`, `1.21.1→34`, `1.21.4→46`).
- Persists priority ordering into `<instanceDir>/options.txt` (`resourcePacks:[...]`).

### Module 4: Advanced Touch Controls (`controls/TouchControlModels.kt`, `TouchControlManager.kt`, `TouchControlEditorOverlay.kt`)
- All 10 controls defined with normalized landscape coordinates: Move Joystick, Jump, Sneak, Sprint, Attack, Interact, Camera Look, Inventory, Hotbar (1–9), Pause.
- Exact GLFW 3 / LWJGL 3 keyboard codes (`W=87, A=65, S=83, D=68, SPACE=32, LEFT_SHIFT=340, LEFT_CONTROL=341, E=69, ESC=256, 1–9=49–57`), with mouse buttons (`0`/`1`) modeled separately.
- 3 landscape presets: `Standard Thumb`, `Four-Finger Claw`, and `Minimal`.
- Persistent JSON save/load in `SharedPreferences`, drag-to-reposition, per-button size & opacity adjustment, and restore defaults.
- Interactive Jetpack Compose `TouchControlEditorPanel` wired directly to `TouchControlManager`.
- `LwjglTouchInputBridge` forwards keyboard, WASD vector, hotbar, and camera delta calls to `PojavNativeBridge.nativeSendKey` / `nativeSendCursor` **only** when `libpojavexec.so` is loaded.

### Module 5: Performance Settings (`settings/LauncherSettings.kt`, `settings/PerformanceOptionsWriter.kt`)
- Added `GraphicsQualityPreset` (`LOW`, `MEDIUM`, `HIGH`), `renderDistanceChunks`, `vsyncEnabled`, and `shaderPreset` with backward-compatible defaults.
- `PerformanceOptionsWriter.writeOptionsTxt` merges `maxFps`, `renderDistance`, `enableVsync`, and `graphicsMode` into `<instanceDir>/options.txt` without erasing unrelated entries.
- `evaluateRamSafety` queries `ActivityManager.MemoryInfo` and enforces a 65% safe JVM heap ceiling to mitigate Android LMK/OOM kills.
- `evaluateRendererCompatibility` produces live diagnostics from `GraphicsSurfaceController.inspect`.

### Module 6: Web Preview & Code Explorer
- Interactive Touch Control Layout Editor (draggable buttons, presets, size/opacity sliders, `localStorage` persistence, restore defaults) and Performance Preset / Render Distance / VSync controls added to `SettingsView.tsx` without redesigning Phase 1–5 screens.
- All Phase 6 Kotlin files and this report are registered in `AndroidCodeExplorer.tsx`.

---

## 2. Partially Implemented Features
- **Mod Dependency Resolution:** Fabric `depends` keys are extracted and displayed, while full version-range constraint solving and transitive mod resolution across Forge/NeoForge TOML dependency tables are not yet implemented.
- **Native UI Wiring for Addon Managers:** `ModArchiveManager`, `ShaderPackManager`, and `ResourcePackManager` are complete standalone modules; `ModManagerScreen.kt` keeps its compact Phase 1–5 visual layout while exposing a SAF `.jar`/`.zip` picker note rather than replacing the preview list on devices without an installed instance.
- **Touch Controls Runtime Overlay:** The editor panel and `LwjglTouchInputBridge` are implemented; the full-screen gameplay overlay bound to the active `SurfaceView` mounts once `libpojavexec.so` renders a live frame.

---

## 3. Pending Native Engine Integration
- **Native Binaries:** Prebuilt ARM64 `libpojavexec.so`, `libgl4es_114.so`, `libOSMesa.so`, `libtinywrapper.so`, and `libmobileglues.so` are not bundled in this repository and must be staged under `android/app/src/main/jniLibs/arm64-v8a/`.
- **Mouse Button JNI Entry Point:** `PojavNativeBridge` currently exposes `nativeSendKey`, `nativeSendCursor`, and `nativeSetWindowSize`. Left/right mouse actions (`Attack`/`Interact`) honestly report that they await a `nativeSendMouseButton` binding inside `libpojavexec.so`.
- **In-Game Shader Activation:** Writing `config/iris.properties` and `optionsshaders.txt` configures shaders properly on disk, but real rendering requires Iris/Sodium or OptiFine installed inside the instance plus a compatible renderer binary (`MobileGlues` or `Zink`).
- **OpenJDK & Mod Loader Execution:** Installing Forge/NeoForge loaders and running Minecraft Java Edition requires staging the ARM64 OpenJDK runtime binaries referenced by Phase 3.

---

## 4. Build & Test Status
- **Cloud Environment Limitation:** This AI Studio container has no JDK, Gradle, Android SDK, NDK, or CMake installed, so native APK compilation (`./gradlew assembleDebug`) cannot run here.
- **CI Configuration:** `.github/workflows/android-build.yml` requires no additional dependencies; all Phase 6 Kotlin modules use only Android SDK, Kotlin stdlib, `org.json`, and already-configured Jetpack Compose BOM `2024.10.01` APIs.
- **Web Preview Build:** Verified with `compile_applet` (Vite/TypeScript) and `lint_applet` (ESLint/TS).
