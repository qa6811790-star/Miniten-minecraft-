# Native JNI Libraries Staging (`arm64-v8a`)

This directory is intentionally kept free of unverified or stub `.so` files.
Never place dummy native binaries here.

To enable real execution from **AngelAuraMC/Amethyst-Android** (LGPL-3.0):

1. Build the ARM64 native libraries from `Amethyst-Android` using Android NDK r26+ and CMake 3.22+.
2. Copy the compiled binaries into `android/app/src/main/jniLibs/arm64-v8a/`:
   - `libpojavexec.so`
   - `libgl4es_114.so` (Holy GL4ES renderer — MIT)
   - `libmobileglues.so` (MobileGlues renderer — LGPL-2.1)
   - `libOSMesa.so` (Zink/Mesa renderer — MIT)
   - `libopenal.so` (OpenAL Soft — LGPL-2.0)
3. Place the compiled `jre_lwjgl3glfw` JAR(s) under `app/src/main/assets/components/lwjgl3/`.
4. Keep corresponding license notices and source offer required by LGPL-3.0 / LGPL-2.1 / GPL-2.0+CE.
