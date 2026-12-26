# Miniten Launcher — Phase 3 Status Report

## Completed in Phase 3

1. **Native C++ JNI Bridge (`libminiten_bridge.so`)**
   - `android/app/src/main/jni/CMakeLists.txt` (CMake 3.22.1, C++17, linked against `android`, `log`, `EGL`, `GLESv3`, `dl`).
   - `android/app/src/main/jni/miniten_jni.cpp` implementing real ABI detection, POSIX `dlopen`/`dlsym` library probing, `stdout`/`stderr` diagnostic redirection, EGL/GLES3 probing, and Pojav `JNI_OnLoad` symbol verification.
2. **Modular Engine & Runtime Architecture (`com.miniten.launcher.core`)**
   - `MinitenNativeBridge.kt` — JNI bindings matching `miniten_jni.cpp`.
   - `NativeLibraryLoader.kt` — ARM64 (`arm64-v8a`) detection and real `.so` linkage probes.
   - `RuntimeManager.kt` — on-disk ARM64 OpenJDK 8/17/21 discovery (`libjli.so`, `libjvm.so`, `release` metadata).
   - `LwjglCompatibilityManager.kt` — verifies `jre_lwjgl3glfw` JARs and rejects desktop-only native classifiers.
   - `GraphicsSurfaceController.kt` — EGL/OpenGL ES 3.0+ & Vulkan 1.1+ capability checks + renderer selection.
   - `LaunchConfiguration.kt` — immutable validated launch config clamping heap safely to 65% of real device RAM.
   - `ProcessLifecycleManager.kt` — coroutine state machine connecting Play button checks, EGL probing, JNI verification, and structured logging (never fakes launch success).
   - `DiagnosticLogBuffer.kt` — thread-safe ring buffer mirrored to `logs/launcher_latest.log`.
   - `PojavEngineBridge.kt` — unified 7-step preflight orchestrator wired to `MinitenRoot`.
3. **GitHub Actions CI Build**
   - `.github/workflows/android-build.yml` compiles both native C++ JNI (`libminiten_bridge.so`) and `:app:assembleDebug` using JDK 17, Android SDK 35, NDK 26.3, CMake 3.22.1, and Gradle 8.9.

## Pending External Artifacts (Cannot Be Generated Here)

- Upstream ARM64 binaries from `AngelAuraMC/Amethyst-Android` (LGPL-3.0): `libpojavexec.so`, `libgl4es_114.so`, `libmobileglues.so`, `libOSMesa.so`, `libopenal.so`, and `jre_lwjgl3glfw` JARs.
- Prebuilt ARM64 mobile OpenJDK 17 & 21 runtime tarballs (`libjli.so`, `libjvm.so`).
- Live Microsoft Entra / Azure OAuth 2.0 Client ID for Chrome Custom Tabs PKCE ownership verification.
- In-activity `SurfaceView` / `ANativeWindow` binding once `libpojavexec.so` is staged.
