# Miniten Launcher — Phase 1 (Android UI)

Native Kotlin + Jetpack Compose Android UI foundation prepared for future PojavLauncher-compatible Minecraft Java Edition runtime integration.

## Package Structure

- `ui/` — Root responsive scaffold (`MinitenRoot.kt`)
- `navigation/` — Navigation Compose routes and animated host
- `screens/` — Home, Versions, Mods, Settings, and Account screens
- `components/` — Reusable voxel cards, tactile buttons, nav chrome, pixel loader, dialogs
- `theme/` — Deep forest green & emerald Material 3 color system, typography, shapes
- `models/` — Immutable UI state models for versions, mods, packs, account, device stats
- `settings/` — Settings state & persistence contract ready for DataStore
- `assets/` — Custom Canvas pixel-art blocks and emblem (no proprietary Minecraft assets)
- `core/` — `EngineBridge` contract (Phase 2 hook), `ManifestContracts`, `DeviceInfoProvider`, `SampleDataProvider`

## Building a Debug APK Locally

1. Install **Android Studio Ladybug (2024.2.1+)** with **Android SDK 35** and **JDK 17**.
2. Open the `/android` folder in Android Studio.
3. Let Gradle sync dependencies from `gradle/libs.versions.toml`.
4. Build the APK via **Build → Build Bundle(s) / APK(s) → Build APK(s)** or run:
   ```bash
   ./gradlew assembleDebug
   ```
5. Output APK location:
   `app/build/outputs/apk/debug/app-debug.apk`

## Phase 1 Scope Notes

- No Java runtime or Minecraft execution engine is bundled yet.
- Version lists, mod entries, and account slots use clearly labeled sample data.
- Microsoft authentication is reserved for legitimate OAuth 2.0 integration in Phase 2 (no password fields).
- Zero unnecessary Android permissions are declared.
