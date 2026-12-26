# Miniten Launcher — Phase 4 Status Report

## Completed in Phase 4 (`com.miniten.launcher.installer`)

1. **`InstalledVersionsDatabase.kt`** — Persistent SQLite database (`SQLiteOpenHelper`, zero kapt/ksp risk) tracking multiple isolated installations with `instanceId`, `versionId`, `loaderType`, `gameDirPath`, `requiredJavaMajor`, `status`, `verifiedBytes`, and `totalExpectedBytes`.
2. **`StorageManager.kt`** — Real `StatFs` free-space preflight guard (250 MB safety reserve), isolated instance folders (`instances/<id>/`), shared immutable cache (`minecraft_shared/`), recursive sizing, `.part` partial-download cleanup, and safe instance deletion.
3. **`AssetIndexParser.kt`** — Parses official Mojang `assets/indexes/<id>.json` files into SHA-1 deduplicated resource download descriptors pointing to `resources.download.minecraft.net`.
4. **`ResumableDownloadTask.kt`** — Real HTTPS `Range` download engine supporting pause, resume (`206 Partial Content`), exponential-backoff retry, cancellation, real-time byte progress, and mandatory SHA-1 verification before committing files.
5. **`MinecraftInstallerEngine.kt`** — Orchestrates official manifest JSON resolution, version JSON persistence, `client.jar`, OS/Android-filtered Maven libraries, asset index & object downloads, mandatory final integrity pass (`INSTALLED_VERIFIED` only when zero missing/corrupt files remain), Reinstall, Repair, Delete, and Offline Launch readiness checks.
6. **`MinecraftInstallWorker.kt`** — AndroidX `WorkManager` `CoroutineWorker` (`androidx.work:work-runtime-ktx:2.10.0`) with network constraints, lifecycle-aware cancellation/retry, and real-time `setProgressAsync(...)` telemetry.
7. **`ModLoaderInstallerContracts.kt`** — Official metadata API contracts for Fabric (`meta.fabricmc.net`), Quilt (`meta.quiltmc.org`), Forge (`files.minecraftforge.net`), and NeoForge (`maven.neoforged.net`).
8. **Phase 3 Integration** — `PojavEngineBridge` now reads from the shared `StorageManager.sharedRoot(context)` and holds `InstalledVersionsDatabase` so verified Phase 4 installs flow directly into Phase 3 preflight checks.

## Verification Notes

- `libs.versions.toml` and `app/build.gradle.kts` updated cleanly (`versionCode = 4`, `versionName = "0.4.0-phase4"`).
- Existing `.github/workflows/android-build.yml` requires no breaking changes and picks up `androidx-work-runtime-ktx` automatically via Gradle 8.9.
- Real APK compilation and live device downloads still require a JDK/SDK/NDK environment (Android Studio or GitHub Actions).
