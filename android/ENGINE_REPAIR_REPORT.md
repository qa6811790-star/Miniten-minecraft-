# MINITEN LAUNCHER — Engine Repair & 7-Step Preflight Audit
**Target:** Minecraft `1.21.4` · `arm64-v8a` · Profile `Vikuu` (`LOCAL` offline single-player)

This report strictly separates **integrated source code**, **CI-compiled components**, **user-imported runtime archives**, and **untested physical-device steps**. No binaries were fabricated, and no preflight safety check was bypassed.

---

## 1. Critical Source Bugs Found & Fixed
1. **Truncated Mojang Version JSON Bug (`MinecraftInstallerEngine.kt`):** Previously saved only a 5-field summary JSON (`id`, `type`, `mainClass`, `requiredJavaMajor`, `assetIndexId`), which lacked `downloads`, `assetIndex`, and `libraries`, causing `GameActivity`'s `MinecraftManifestRepository.parseVersionMetadata(...)` to throw `JSONException`. Fixed by adding `fetchVersionJsonWithRaw` and persisting the **complete official Mojang version JSON**.
2. **Shallow Filename-Only Preflight (`PojavEngineBridge.kt`):** Upgraded all 7 steps to strict statuses (`READY`, `MISSING`, `INCOMPATIBLE`, `LOAD FAILED`), adding real POSIX `dlopen`/`dlsym` probing, ARM64 `OS_ARCH` validation, LWJGL3 `GLFW.class` ZIP verification, `client.jar` integrity checking, and full Mojang JSON parsing.
3. **Disconnected Downloader & Component Importers (`VersionManagerScreen.kt`, `MinitenRoot.kt`):** Connected the existing Phase 4 `MinecraftInstallerEngine` directly to the **Install** button (live %, pause, resume, cancel, SHA-1 verify) and added `EngineComponentInstaller` for automatic APK asset extraction (`assets/components/lwjgl3/`) plus SAF importing of verified ARM64 **OpenJDK 21** ZIPs and LWJGL3 bridge JARs.

---

## 2. Dependency Matrix (Exact Source, License, Arch & Real Status)

| # | Component | Legitimate Upstream Source | License | Arch | Status in Repo / CI | Device Test Status |
|---|-----------|----------------------------|---------|------|---------------------|--------------------|
| 1 | `libminiten_bridge.so` | `android/app/src/main/jni/miniten_jni.cpp` | Project | `arm64-v8a` | **Integrated & compiled by CMake/CI** | Reported `READY` on device |
| 2 | `libpojavexec.so` | `AngelAuraMC/Amethyst-Android` | LGPL-3.0 | `arm64-v8a` | **Not committed (pending native submodule build/staging)** | `MISSING` until staged in `jniLibs/arm64-v8a/` |
| 3 | OpenJDK 21 Runtime (`libjli.so`, `libjvm.so`) | `PojavLauncherTeam/android-openjdk-build-multiarch` | GPLv2+CE | `aarch64` | **Not committed (~120 MB); SAF importer integrated (`EngineComponentInstaller`)** | `MISSING` until ARM64 ZIP is imported |
| 4 | LWJGL3 Android Bridge (`jre_lwjgl3glfw`) | `AngelAuraMC/Amethyst-Android` (`:jre_lwjgl3glfw:build`) | LGPL-3.0 / BSD | JVM + ARM64 | **CI build step added + auto-extractor + SAF JAR importer integrated** | `MISSING` until CI packages or JARs imported |
| 5 | GL4ES Renderer (`libgl4es_114.so`) | `ptitSeb/gl4es` | MIT | `arm64-v8a` | **GitHub Actions CMake cross-compile & packaging integrated** | Pending CI build & device run |
| 6 | Minecraft `1.21.4` Client, Libs & Assets | `piston-meta.mojang.com` / `resources.download.minecraft.net` | Mojang Terms | JVM | **Official downloader fixed & wired into Version Manager UI** | `MISSING` until user taps **Install** |
| 7 | Local Player Profile (`Vikuu`) | `LocalProfileManager.kt` | Project | N/A | **Integrated (offline single-player only)** | Reported `READY` on device |

---

## 3. Why `libpojavexec.so` & OpenJDK 21 Are Not Committed to Git
- **OpenJDK 21 ARM64** exceeds 100 MB uncompressed and is distributed via `PojavLauncherTeam/android-openjdk-build-multiarch` GitHub Actions workflows. `EngineComponentInstaller.importOpenJdkZipFromSaf` imports it into app-managed `files/runtimes/jre21-arm64/` with zip-slip protection, `OS_ARCH=aarch64` verification, and executable bit restoration.
- **`libpojavexec.so`** belongs to `AngelAuraMC/Amethyst-Android` (LGPL-3.0) and depends on its native module build pipeline. Never fabricating a fake `.so` preserves legal compliance and prevents native crashes. Once compiled for `arm64-v8a` and staged in `android/app/src/main/jniLibs/arm64-v8a/libpojavexec.so`, the 7-Step Preflight Report verifies `JNI_OnLoad` via `dlsym` and loads it directly.

---

## 4. Remaining Validation Checklist (Pending Real Device)
1. Run the updated GitHub Actions workflow to build `libgl4es_114.so` + `jre_lwjgl3glfw` JARs + debug APK.
2. Stage genuine LGPL-3.0 `libpojavexec.so` into `jniLibs/arm64-v8a/`.
3. Import genuine ARM64 OpenJDK 21 ZIP via **Version Manager → Import Java 21 ZIP**.
4. Tap **Install** on **Release 1.21.4** to download Mojang `1.21.4.json`, `client.jar`, libraries, and assets.
5. Confirm all 7 preflight steps show `[READY]`.
6. Launch genuine Minecraft `1.21.4` main menu, open a local single-player world as `Vikuu`, and verify touch controls.
