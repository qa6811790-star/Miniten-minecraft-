# MINITEN LAUNCHER — Phase 7 Engineering & Test Report
**Real Minecraft Java Gameplay Integration (`0.7.0-phase7`, `versionCode = 7`)**

No Minecraft clone, fake block engine, simulated 3D world, simulated FPS counter, or fake launch success state was added. Every Phase 7 component targets genuine Minecraft Java Edition execution via `AngelAuraMC/Amethyst-Android`-compatible JNI hooks.

---

## 1. Phase 1–6 Project Audit Fixes
- **`AndroidManifest.xml`:** Registered dedicated landscape immersive `.game.GameActivity` (`hardwareAccelerated="true"`, `screenOrientation="sensorLandscape"`, full `configChanges`).
- **`PojavNativeBridge.kt`:** Added missing `nativeSendMouseButton(button, isDown, modifiers)` and `nativeDetachSurface()` JNI entry points.
- **`miniten_jni.cpp` + `MinitenNativeBridge.kt`:** Added real POSIX `nativeSetEnvVar` (`setenv`) so renderer/library environment variables actually reach the process before JVM launch, plus real `nativeReadMemInfo` reading `/proc/meminfo`.
- **`LaunchCommandBuilder.kt`:** Updated stale `launcher_version` from `0.5.0-phase5` to `0.7.0-phase7` and added optional `--quickPlaySingleplayer <worldFolder>` support.
- **`PojavEngineBridge.kt`:** Fixed preflight checks to validate both `<id>.jar` AND `<id>.json`, accept isolated Phase 4 `instanceDir`, and provide `launchCheckForAccount` using the real active account instead of an empty `AccountProfile()`.
- **`LaunchConfiguration.kt` + `ProcessLifecycleManager.kt`:** Forwarded `renderDistanceChunks`, `graphicsPreset`, and `vsyncEnabled` cleanly into `GameActivity`, replacing the old dead-end failure stub with a genuine `ReadyForGameActivity` intent handoff once preflight and `JNI_OnLoad` pass.
- **`.github/workflows/android-build.yml`:** Updated artifact name from `miniten-launcher-phase3-debug-apk` to `miniten-launcher-phase7-debug-apk`.

---

## 2. Status Summary (Honest Verification)

### Actual Minecraft Launch Status
- **Architecture implemented:** `GameActivity` hosts a real `SurfaceView`, runs strict preflight validation, parses genuine Mojang `<id>.json` via `MinecraftManifestRepository.parseVersionMetadata`, builds the classpath (prioritizing Android `jre_lwjgl3glfw` JARs ahead of desktop natives), writes `options.txt`, sets POSIX env vars, redirects stdio to `logs/launcher_latest.log`, and executes `nativeInitRuntime` → `nativeAttachSurface` → `nativeSetWindowSize` → `nativeLaunchJvm` on a dedicated daemon thread (`miniten-jvm-main`).
- **Actual execution test status:** **Not executed / blocked by environment.** Prebuilt ARM64 `libpojavexec.so`, OpenJDK 17/21 ARM64 (`libjli.so`, `libjvm.so`), `jre_lwjgl3glfw` JARs, and downloaded Minecraft Java client assets are not present in this cloud container, and no Android device/emulator is attached.

### Rendering Status
- **Architecture implemented:** Real `SurfaceHolder.Callback` surface attachment, dynamic resolution scaling on `surfaceChanged`, `GL4ES` / `Zink` / `ANGLE` / `MobileGlues` environment propagation, `options.txt` persistence (`maxFps`, `renderDistance`, `enableVsync`, `graphicsMode`), and `CrashRecoveryManager` failure classification for OOM/EGL/GL errors.
- **Actual 3D terrain test status:** **Not executed.** Genuine 3D rendering requires staging the native renderer libraries (`libgl4es_114.so`, `libOSMesa.so`, `libtinywrapper.so`, or `libmobileglues.so`) in `jniLibs/arm64-v8a/` and running on an ARM64 Android GPU.

### Touch Input Status
- **Architecture implemented:** `LiveGameplayTouchOverlay` layers the user's saved `TouchLayoutConfig` over the `SurfaceView` and dispatches:
  - Analog joystick vector → `WASD` (`87, 65, 83, 68`)
  - Camera touch-look drag → `nativeSendCursor`
  - Jump (`32`), Sneak toggle (`340`), Sprint toggle (`341`), Inventory (`69`), Pause (`256`) → `nativeSendKey`
  - Hotbar 1–9 → `49..57`
  - Attack (`0`) / Interact (`1`) → `nativeSendMouseButton` (guarded against `UnsatisfiedLinkError`)
- **In-game input test status:** **Not executed** (requires live `libpojavexec.so` + running Minecraft process).

### Block Interaction Status
- **Implementation:** Zero fake block breaking/placing exists. Attack (`MOUSE_BUTTON_LEFT = 0`) and Interact (`MOUSE_BUTTON_RIGHT = 1`) forward real pointer press/release events to LWJGL so the genuine Minecraft client performs raycasting, block breaking, placement, item collection, and survival/creative mechanics.
- **Test status:** **Not executed** (awaiting real client launch on Android).

### World Save / Load Status
- **Architecture implemented:** `MinecraftWorldManager` reads genuine gzipped NBT `level.dat` files directly from `<instanceDir>/saves/<world>/` (extracting `LevelName`, `GameType`, `hardcore`, `LastPlayed`, `Version.Name`), lists real worlds, validates folder names, renames/deletes worlds safely, creates real `.zip` backups (excluding `session.lock`), and launches directly via `--quickPlaySingleplayer`.
- **World creation note:** New playable chunk worlds are created natively inside the running Minecraft Java client; this launcher never writes fake `level.dat` files.
- **Restart persistence test status:** **Not executed** on an Android device (filesystem save directories live under app-private `context.filesDir/instances/<id>/saves/`).

### Performance Test Results
- **No simulated FPS or benchmark figures reported.** Real runtime performance (FPS, chunk gen time, RAM pressure via `/proc/meminfo` & `ActivityManager`) can only be measured on target ARM64 Android hardware after staging native binaries and launching Minecraft Java Edition.

---

## 3. Remaining Technical Limitations
1. **Unbundled Native Binaries:** `libpojavexec.so`, renderer `.so` libraries, `jre_lwjgl3glfw` JARs, and ARM64 OpenJDK 17/21 runtimes must be built/staged from LGPL-3.0 `AngelAuraMC/Amethyst-Android` into `jniLibs/arm64-v8a/` and `files/runtimes/` / `files/components/lwjgl3/`.
2. **Microsoft OAuth Token Acquisition:** Interactive Azure AD / Xbox Live / Minecraft Services OAuth browser flow is not yet wired to supply live Bearer tokens to `GameActivity.createIntent`; `LaunchCommandBuilder` strictly refuses Microsoft launches without a non-blank verified token, while `LOCAL` offline profiles remain strictly for offline single-player (`--userType legacy --accessToken 0`).
3. **Android Toolchain in Cloud Container:** This workspace lacks JDK, Gradle, Android SDK/NDK, and CMake. Use `.github/workflows/android-build.yml` or Android Studio locally to compile the debug APK (`./gradlew :app:assembleDebug`).
4. **End-to-End Gameplay Checklist (Steps 1–9):** All 9 physical device gameplay tests (real launch, 3D screen, world creation, touch movement, break/place block, inventory, save/reload, app restart) remain **pending real ARM64 Android execution**.
