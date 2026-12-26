# Miniten Launcher — Phase 5 Status Report

## Completed: Local Offline Player Login (`com.miniten.launcher.accounts`)

- **Separate Account Types:** Added `AccountType` (`NONE`, `LOCAL`, `MICROSOFT`) in `LauncherModels.kt`. Local profiles are strictly flagged `isAuthenticated = false` and never claim Microsoft ownership or generate fake tokens.
- **Persistent Android Storage:** Created `LocalProfileDatabase` (`SQLiteOpenHelper`, `miniten_profiles.db`) and `LocalProfileManager` (`SharedPreferences` active profile pointer + `StateFlow` updates). Profiles survive app restarts with zero internet required.
- **Username Validation & Offline UUID:** Enforced Minecraft's `^[A-Za-z0-9_]{3,16}$` rule with case-insensitive duplicate checks and deterministic RFC 4122 UUIDv3 generation from `"OfflinePlayer:<username>"`.
- **Profile Manager UI:** Updated `AccountScreen.kt` (Kotlin Compose) and `AccountView.tsx` (interactive preview using `localStorage`) with **Continue with Microsoft** and **Continue with Local Player** plus create, select, rename, delete, and switch controls.
- **Engine Launch Wiring:**
  - `LaunchCommandBuilder.kt` emits `--userType legacy` and `--accessToken 0` strictly for `LOCAL` offline single-player launches, while continuing to enforce verified non-blank OAuth tokens (`--userType msa`) for `MICROSOFT` launches.
  - `PojavEngineBridge.kt` and `MinecraftInstallerEngine.canLaunchOffline` recognize `LOCAL` profiles for offline single-player readiness while explicitly noting that online servers require Microsoft OAuth.

## Tested vs. Pending

- **Tested in Web Preview:** Username validation, duplicate rejection, deterministic offline ID generation, create/select/rename/delete lifecycle, `localStorage` persistence across page reloads, account switching, and live Home/Play preflight integration.
- **Pending on Real ARM64 Device / CI:** Compiling `miniten_profiles.db` APK via GitHub Actions / Android Studio and launching an actual offline single-player Minecraft world once `libpojavexec.so`, `jre_lwjgl3glfw`, ARM64 OpenJDK 17/21, renderer `.so`, and downloaded game files are staged.
