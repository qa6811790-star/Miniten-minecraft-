# Miniten Launcher — Phase 2 Engine Audit & Integration Report

## 1. Current Project Architecture (Audited)

- **Android Module:** Single `:app` Gradle module (`com.miniten.launcher`), `minSdk 26`, `targetSdk 35`, `compileSdk 35`, JDK 17 target, Kotlin `2.0.21`, Jetpack Compose BOM `2024.10.01`, Navigation Compose `2.8.4`.
- **ABI Targets:** `arm64-v8a` (primary), `armeabi-v7a`.
- **Existing Kotlin Packages:** `ui`, `navigation`, `screens`, `components`, `theme`, `models`, `settings`, `assets`, `core` (all Phase 1 UI screens intact).
- **Existing Capabilities:** Live `DeviceInfoProvider` (`ActivityManager` + `StatFs`), `EngineBridge` boundary interface, `ManifestContracts` DTOs, `SettingsRepository`.

## 2. Available Execution Components

- `com.miniten.launcher.core.DeviceInfoProvider` — real Android RAM, internal storage, and CPU ABI reader.
- `com.miniten.launcher.core.MinecraftManifestRepository` — official HTTPS `version_manifest_v2.json` client, version JSON parser, Maven artifact path resolver, OS/arch rule evaluator, and SHA-1 downloader.
- `com.miniten.launcher.core.RuntimeManager` — real disk inspector for ARM64 OpenJDK 8/17/21 installations (`libjli.so`, `libjvm.so`, `release` metadata).
- `com.miniten.launcher.core.RendererRegistry` — real hardware feature check (Vulkan/GLES) + native renderer `.so` discovery (`libgl4es_114.so`, `libmobileglues.so`, `libOSMesa.so`).
- `com.miniten.launcher.core.ClasspathBuilder` & `LaunchCommandBuilder` — real ordered classpath assembly and JVM/game argument expansion.
- `com.miniten.launcher.core.PojavNativeBridge` — strict JNI contract with safe `UnsatisfiedLinkError` diagnostics.
- `com.miniten.launcher.core.PojavEngineBridge` — real sequential preflight orchestrator connected to the Play button.

## 3. Missing Native / External Components (Environment Blockers)

This cloud workspace contains **no JDK, Gradle, Android SDK, Android NDK, CMake, or ARM64 OpenJDK binaries**. Therefore, the following binary artifacts **cannot be compiled or bundled here**:

1. `libpojavexec.so` & `libpojavexec_awt.so` (native JNI process/window/input bridge from Amethyst-Android / PojavLauncher).
2. `jre_lwjgl3glfw` JAR + native GLFW stub bindings bridging LWJGL3 onto Android `ANativeWindow`.
3. Mobile OpenJDK runtimes (`jre8`, `jre17`, `jre21` for `aarch64` / `arm64-v8a`).
4. Graphics translation binaries: `libgl4es_114.so` (GL4ES), `libmobileglues.so` (MobileGlues), `libOSMesa.so` (Zink/Mesa).
5. `libopenal.so` (OpenAL Soft ARM64 audio backend) and `arc_dns_injector` / `forge_installer` helpers.
6. Live Microsoft OAuth 2.0 App Registration (Azure client ID) for Xbox Live / Minecraft Services entitlement verification.

## 4. Recommended Upstream Base & License Audit

| Repository | Status | License | Recommendation |
| --- | --- | --- | --- |
| `PojavLauncherTeam/PojavLauncher` | **Archived / Discontinued** | LGPL-3.0 | Reference only; do not base new active integrations on it. |
| `AngelAuraMC/Amethyst-Android` | **Active Successor** | LGPL-3.0 | **Best base** for ARM64 runtime, `jre_lwjgl3glfw` (LWJGL 3.3.3/3.4.1), and MobileGlues support. |

### Third-Party Component License Matrix

- **PojavLauncher / Amethyst core:** LGPL-3.0 (dynamic linking or source-availability compliance required).
- **OpenJDK mobile ports:** GPL-2.0 with Classpath Exception (ship separately / preserve license notice).
- **LWJGL3:** BSD-3-Clause.
- **GL4ES / Mesa / Zink / libepoxy / virglrenderer:** MIT.
- **MobileGlues:** LGPL-2.1.
- **SDL3 / sdl2-compat:** zlib.

> **Do not copy proprietary Minecraft assets, bypass ownership checks, or redistribute closed-source binaries.** Maintain LGPL-3.0 compliance when linking Amethyst-Android / PojavLauncher native modules.

## 5. Required Source Files & Build Dependencies (Local Android Studio)

To finish compiling real native execution on a developer machine with **Android Studio + SDK 35 + NDK r26+ + CMake 3.22+ + JDK 17**:

1. Clone `https://github.com/AngelAuraMC/Amethyst-Android.git` with `--recursive`.
2. Build or export ARM64 artifacts:
   - `./gradlew :jre_lwjgl3glfw:build`
   - Native `.so` libraries from `app_pojavlauncher/src/main/jni/` (`arm64-v8a`)
   - Compatible prebuilt mobile OpenJDK 17 & 21 runtime tarballs (`aarch64`).
3. Stage `.so` binaries into `android/app/src/main/jniLibs/arm64-v8a/`:
   - `libpojavexec.so`, `libgl4es_114.so`, `libmobileglues.so`, `libOSMesa.so`, `libopenal.so`, `libistdio.so` (as built by upstream).
4. Configure an official Microsoft Entra / Azure OAuth 2.0 application client ID via `local.properties` / `BuildConfig` for legitimate Java Edition account verification.

## 6. Known Compatibility Constraints

- **ARM64 priority:** Modern Minecraft (1.17–1.21+) strongly prefers `arm64-v8a` with 6+ GB device RAM; 32-bit `armeabi-v7a` devices face severe JVM heap limits.
- **Renderers:** Holy GL4ES covers legacy OpenGL 1.5–2.1 well; MobileGlues targets OpenGL ES 3.2 GPUs for newer versions and Sodium/Iris; Zink requires working Vulkan 1.1+ drivers (varies by Adreno/Mali/PowerVR driver).
- **Shaders & Mods:** Heavy shaders and large Forge/Fabric modpacks are **not guaranteed** to run on every phone GPU or memory budget.
- **Android 14+ target restrictions:** W^X / `exec` rules require native libraries inside `nativeLibraryDir` (`jniLibs`), never executed from writable app storage.

## 7. Incremental Integration Plan

1. **Completed in this turn:** Real Manifest & SHA-1 downloader, Runtime scanner, Renderer registry, Classpath & JVM argument builders, JNI bridge contract, `PojavEngineBridge` preflight orchestrator, and live UI wiring (with zero fake launch success).
2. **Next (requires local NDK/JDK machine):** Stage compiled ARM64 `.so` libraries from `AngelAuraMC/Amethyst-Android` + `jre_lwjgl3glfw` JAR.
3. **Next (requires Azure OAuth client ID):** Connect legitimate Chrome Custom Tabs PKCE Microsoft → XBL → XSTS → Minecraft Services token flow with Android Keystore storage.
4. **Final verification:** Test real Java 17/21 boot, `SurfaceTexture`/`ANativeWindow` binding, touch/keyboard input forwarding, and real version downloads on an ARM64 Android device.
