import React from 'react';
import { Copy, Check, FileCode2, Terminal } from 'lucide-react';

import engineRepairReportRaw from '../../android/ENGINE_REPAIR_REPORT.md?raw';
import engineComponentInstallerRaw from '../../android/app/src/main/java/com/miniten/launcher/core/EngineComponentInstaller.kt?raw';
import phase7ReportRaw from '../../android/PHASE7_REPORT.md?raw';
import gameActivityRaw from '../../android/app/src/main/java/com/miniten/launcher/game/GameActivity.kt?raw';
import liveOverlayRaw from '../../android/app/src/main/java/com/miniten/launcher/game/LiveGameplayTouchOverlay.kt?raw';
import worldMgrRaw from '../../android/app/src/main/java/com/miniten/launcher/worlds/MinecraftWorldManager.kt?raw';
import crashRecoveryRaw from '../../android/app/src/main/java/com/miniten/launcher/core/CrashRecoveryManager.kt?raw';
import phase6ReportRaw from '../../android/PHASE6_REPORT.md?raw';
import modArchiveMgrRaw from '../../android/app/src/main/java/com/miniten/launcher/addons/ModArchiveManager.kt?raw';
import shaderPackMgrRaw from '../../android/app/src/main/java/com/miniten/launcher/addons/ShaderPackManager.kt?raw';
import resourcePackMgrRaw from '../../android/app/src/main/java/com/miniten/launcher/addons/ResourcePackManager.kt?raw';
import touchModelsRaw from '../../android/app/src/main/java/com/miniten/launcher/controls/TouchControlModels.kt?raw';
import touchMgrRaw from '../../android/app/src/main/java/com/miniten/launcher/controls/TouchControlManager.kt?raw';
import touchEditorRaw from '../../android/app/src/main/java/com/miniten/launcher/controls/TouchControlEditorOverlay.kt?raw';
import perfWriterRaw from '../../android/app/src/main/java/com/miniten/launcher/settings/PerformanceOptionsWriter.kt?raw';
import launcherSettingsRaw from '../../android/app/src/main/java/com/miniten/launcher/settings/LauncherSettings.kt?raw';
import phase5ReportRaw from '../../android/PHASE5_REPORT.md?raw';
import localProfileMgrRaw from '../../android/app/src/main/java/com/miniten/launcher/accounts/LocalProfileManager.kt?raw';
import phase4ReportRaw from '../../android/PHASE4_REPORT.md?raw';
import installedDbRaw from '../../android/app/src/main/java/com/miniten/launcher/installer/InstalledVersionsDatabase.kt?raw';
import versionImportMgrRaw from '../../android/app/src/main/java/com/miniten/launcher/installer/VersionImportManager.kt?raw';
import storageMgrRaw from '../../android/app/src/main/java/com/miniten/launcher/installer/StorageManager.kt?raw';
import assetIndexParserRaw from '../../android/app/src/main/java/com/miniten/launcher/installer/AssetIndexParser.kt?raw';
import resumableDlRaw from '../../android/app/src/main/java/com/miniten/launcher/installer/ResumableDownloadTask.kt?raw';
import installerEngineRaw from '../../android/app/src/main/java/com/miniten/launcher/installer/MinecraftInstallerEngine.kt?raw';
import installWorkerRaw from '../../android/app/src/main/java/com/miniten/launcher/installer/MinecraftInstallWorker.kt?raw';
import modLoaderContractsRaw from '../../android/app/src/main/java/com/miniten/launcher/installer/ModLoaderInstallerContracts.kt?raw';
import phase3ReportRaw from '../../android/PHASE3_REPORT.md?raw';
import githubWorkflowRaw from '../../.github/workflows/android-build.yml?raw';
import cmakeListsRaw from '../../android/app/src/main/jni/CMakeLists.txt?raw';
import minitenJniCppRaw from '../../android/app/src/main/jni/miniten_jni.cpp?raw';
import minitenNativeBridgeRaw from '../../android/app/src/main/java/com/miniten/launcher/core/MinitenNativeBridge.kt?raw';
import nativeLibLoaderRaw from '../../android/app/src/main/java/com/miniten/launcher/core/NativeLibraryLoader.kt?raw';
import lwjglCompatRaw from '../../android/app/src/main/java/com/miniten/launcher/core/LwjglCompatibilityManager.kt?raw';
import graphicsSurfaceRaw from '../../android/app/src/main/java/com/miniten/launcher/core/GraphicsSurfaceController.kt?raw';
import launchConfigRaw from '../../android/app/src/main/java/com/miniten/launcher/core/LaunchConfiguration.kt?raw';
import lifecycleMgrRaw from '../../android/app/src/main/java/com/miniten/launcher/core/ProcessLifecycleManager.kt?raw';
import diagLogRaw from '../../android/app/src/main/java/com/miniten/launcher/core/DiagnosticLogBuffer.kt?raw';
import integrationReportRaw from '../../android/INTEGRATION_REPORT.md?raw';
import jniReadmeRaw from '../../android/app/src/main/jni/README.md?raw';
import readmeRaw from '../../android/README.md?raw';
import settingsGradleRaw from '../../android/settings.gradle.kts?raw';
import libsTomlRaw from '../../android/gradle/libs.versions.toml?raw';
import appBuildGradleRaw from '../../android/app/build.gradle.kts?raw';
import manifestRaw from '../../android/app/src/main/AndroidManifest.xml?raw';
import mainActivityRaw from '../../android/app/src/main/java/com/miniten/launcher/MainActivity.kt?raw';
import minitenAppRaw from '../../android/app/src/main/java/com/miniten/launcher/MinitenApp.kt?raw';
import minitenRootRaw from '../../android/app/src/main/java/com/miniten/launcher/ui/MinitenRoot.kt?raw';
import navHostRaw from '../../android/app/src/main/java/com/miniten/launcher/navigation/MinitenNavHost.kt?raw';
import engineBridgeRaw from '../../android/app/src/main/java/com/miniten/launcher/core/EngineBridge.kt?raw';
import pojavEngineBridgeRaw from '../../android/app/src/main/java/com/miniten/launcher/core/PojavEngineBridge.kt?raw';
import pojavNativeBridgeRaw from '../../android/app/src/main/java/com/miniten/launcher/core/PojavNativeBridge.kt?raw';
import manifestRepoRaw from '../../android/app/src/main/java/com/miniten/launcher/core/MinecraftManifestRepository.kt?raw';
import runtimeManagerRaw from '../../android/app/src/main/java/com/miniten/launcher/core/RuntimeManager.kt?raw';
import rendererRegistryRaw from '../../android/app/src/main/java/com/miniten/launcher/core/RendererRegistry.kt?raw';
import classpathBuilderRaw from '../../android/app/src/main/java/com/miniten/launcher/core/ClasspathBuilder.kt?raw';
import launchCmdBuilderRaw from '../../android/app/src/main/java/com/miniten/launcher/core/LaunchCommandBuilder.kt?raw';
import deviceInfoRaw from '../../android/app/src/main/java/com/miniten/launcher/core/DeviceInfoProvider.kt?raw';
import manifestContractsRaw from '../../android/app/src/main/java/com/miniten/launcher/core/ManifestContracts.kt?raw';
import homeScreenRaw from '../../android/app/src/main/java/com/miniten/launcher/screens/HomeScreen.kt?raw';
import versionScreenRaw from '../../android/app/src/main/java/com/miniten/launcher/screens/VersionManagerScreen.kt?raw';
import modScreenRaw from '../../android/app/src/main/java/com/miniten/launcher/screens/ModManagerScreen.kt?raw';
import settingsScreenRaw from '../../android/app/src/main/java/com/miniten/launcher/screens/SettingsScreen.kt?raw';
import accountScreenRaw from '../../android/app/src/main/java/com/miniten/launcher/screens/AccountScreen.kt?raw';
import voxelArtRaw from '../../android/app/src/main/java/com/miniten/launcher/assets/VoxelArt.kt?raw';
import themeColorRaw from '../../android/app/src/main/java/com/miniten/launcher/theme/Color.kt?raw';
import buttonsRaw from '../../android/app/src/main/java/com/miniten/launcher/components/MinitenButtons.kt?raw';
import navChromeRaw from '../../android/app/src/main/java/com/miniten/launcher/components/MinitenNavChrome.kt?raw';
import pixelLoaderRaw from '../../android/app/src/main/java/com/miniten/launcher/components/PixelLoadingIndicator.kt?raw';

interface ProjectFile {
  path: string;
  group: string;
  content: string;
}

const ANDROID_FILES: ProjectFile[] = [
  { path: 'android/ENGINE_REPAIR_REPORT.md', group: 'Phase 7 Real Gameplay', content: engineRepairReportRaw },
  { path: 'com/miniten/launcher/core/EngineComponentInstaller.kt', group: 'Phase 7 Real Gameplay', content: engineComponentInstallerRaw },
  { path: 'android/PHASE7_REPORT.md', group: 'Phase 7 Real Gameplay', content: phase7ReportRaw },
  { path: 'com/miniten/launcher/game/GameActivity.kt', group: 'Phase 7 Real Gameplay', content: gameActivityRaw },
  { path: 'com/miniten/launcher/game/LiveGameplayTouchOverlay.kt', group: 'Phase 7 Real Gameplay', content: liveOverlayRaw },
  { path: 'com/miniten/launcher/worlds/MinecraftWorldManager.kt', group: 'Phase 7 Real Gameplay', content: worldMgrRaw },
  { path: 'com/miniten/launcher/core/CrashRecoveryManager.kt', group: 'Phase 7 Real Gameplay', content: crashRecoveryRaw },
  { path: 'android/PHASE6_REPORT.md', group: 'Phase 6 Addons & Controls', content: phase6ReportRaw },
  { path: 'com/miniten/launcher/addons/ModArchiveManager.kt', group: 'Phase 6 Addons & Controls', content: modArchiveMgrRaw },
  { path: 'com/miniten/launcher/addons/ShaderPackManager.kt', group: 'Phase 6 Addons & Controls', content: shaderPackMgrRaw },
  { path: 'com/miniten/launcher/addons/ResourcePackManager.kt', group: 'Phase 6 Addons & Controls', content: resourcePackMgrRaw },
  { path: 'com/miniten/launcher/controls/TouchControlModels.kt', group: 'Phase 6 Addons & Controls', content: touchModelsRaw },
  { path: 'com/miniten/launcher/controls/TouchControlManager.kt', group: 'Phase 6 Addons & Controls', content: touchMgrRaw },
  { path: 'com/miniten/launcher/controls/TouchControlEditorOverlay.kt', group: 'Phase 6 Addons & Controls', content: touchEditorRaw },
  { path: 'com/miniten/launcher/settings/PerformanceOptionsWriter.kt', group: 'Phase 6 Addons & Controls', content: perfWriterRaw },
  { path: 'com/miniten/launcher/settings/LauncherSettings.kt', group: 'Phase 6 Addons & Controls', content: launcherSettingsRaw },
  { path: 'android/PHASE5_REPORT.md', group: 'Phase 5 Local Auth', content: phase5ReportRaw },
  { path: 'com/miniten/launcher/accounts/LocalProfileManager.kt', group: 'Phase 5 Local Auth', content: localProfileMgrRaw },
  { path: 'android/PHASE4_REPORT.md', group: 'Phase 4 Installer', content: phase4ReportRaw },
  { path: 'com/miniten/launcher/installer/InstalledVersionsDatabase.kt', group: 'Phase 4 Installer', content: installedDbRaw },
  { path: 'com/miniten/launcher/installer/VersionImportManager.kt', group: 'Phase 4 Installer', content: versionImportMgrRaw },
  { path: 'com/miniten/launcher/installer/StorageManager.kt', group: 'Phase 4 Installer', content: storageMgrRaw },
  { path: 'com/miniten/launcher/installer/AssetIndexParser.kt', group: 'Phase 4 Installer', content: assetIndexParserRaw },
  { path: 'com/miniten/launcher/installer/ResumableDownloadTask.kt', group: 'Phase 4 Installer', content: resumableDlRaw },
  { path: 'com/miniten/launcher/installer/MinecraftInstallerEngine.kt', group: 'Phase 4 Installer', content: installerEngineRaw },
  { path: 'com/miniten/launcher/installer/MinecraftInstallWorker.kt', group: 'Phase 4 Installer', content: installWorkerRaw },
  { path: 'com/miniten/launcher/installer/ModLoaderInstallerContracts.kt', group: 'Phase 4 Installer', content: modLoaderContractsRaw },
  { path: 'android/PHASE3_REPORT.md', group: 'Phase 3 JNI & CI', content: phase3ReportRaw },
  { path: '.github/workflows/android-build.yml', group: 'Phase 3 JNI & CI', content: githubWorkflowRaw },
  { path: 'android/app/src/main/jni/CMakeLists.txt', group: 'Phase 3 JNI & CI', content: cmakeListsRaw },
  { path: 'android/app/src/main/jni/miniten_jni.cpp', group: 'Phase 3 JNI & CI', content: minitenJniCppRaw },
  { path: 'com/miniten/launcher/core/MinitenNativeBridge.kt', group: 'Phase 3 JNI & CI', content: minitenNativeBridgeRaw },
  { path: 'com/miniten/launcher/core/NativeLibraryLoader.kt', group: 'Phase 3 JNI & CI', content: nativeLibLoaderRaw },
  { path: 'com/miniten/launcher/core/LwjglCompatibilityManager.kt', group: 'Phase 3 JNI & CI', content: lwjglCompatRaw },
  { path: 'com/miniten/launcher/core/GraphicsSurfaceController.kt', group: 'Phase 3 JNI & CI', content: graphicsSurfaceRaw },
  { path: 'com/miniten/launcher/core/LaunchConfiguration.kt', group: 'Phase 3 JNI & CI', content: launchConfigRaw },
  { path: 'com/miniten/launcher/core/ProcessLifecycleManager.kt', group: 'Phase 3 JNI & CI', content: lifecycleMgrRaw },
  { path: 'com/miniten/launcher/core/DiagnosticLogBuffer.kt', group: 'Phase 3 JNI & CI', content: diagLogRaw },
  { path: 'android/INTEGRATION_REPORT.md', group: 'Phase 2 Engine', content: integrationReportRaw },
  { path: 'android/app/src/main/jni/README.md', group: 'Phase 2 Engine', content: jniReadmeRaw },
  { path: 'com/miniten/launcher/core/PojavEngineBridge.kt', group: 'Phase 2 Engine', content: pojavEngineBridgeRaw },
  { path: 'com/miniten/launcher/core/PojavNativeBridge.kt', group: 'Phase 2 Engine', content: pojavNativeBridgeRaw },
  { path: 'com/miniten/launcher/core/MinecraftManifestRepository.kt', group: 'Phase 2 Engine', content: manifestRepoRaw },
  { path: 'com/miniten/launcher/core/RuntimeManager.kt', group: 'Phase 2 Engine', content: runtimeManagerRaw },
  { path: 'com/miniten/launcher/core/RendererRegistry.kt', group: 'Phase 2 Engine', content: rendererRegistryRaw },
  { path: 'com/miniten/launcher/core/ClasspathBuilder.kt', group: 'Phase 2 Engine', content: classpathBuilderRaw },
  { path: 'com/miniten/launcher/core/LaunchCommandBuilder.kt', group: 'Phase 2 Engine', content: launchCmdBuilderRaw },
  { path: 'android/README.md', group: 'Setup & Gradle', content: readmeRaw },
  { path: 'android/settings.gradle.kts', group: 'Setup & Gradle', content: settingsGradleRaw },
  { path: 'android/gradle/libs.versions.toml', group: 'Setup & Gradle', content: libsTomlRaw },
  { path: 'android/app/build.gradle.kts', group: 'Setup & Gradle', content: appBuildGradleRaw },
  { path: 'android/app/src/main/AndroidManifest.xml', group: 'Setup & Gradle', content: manifestRaw },
  { path: 'com/miniten/launcher/MinitenApp.kt', group: 'Core & Entry', content: minitenAppRaw },
  { path: 'com/miniten/launcher/MainActivity.kt', group: 'Core & Entry', content: mainActivityRaw },
  { path: 'com/miniten/launcher/ui/MinitenRoot.kt', group: 'Core & Entry', content: minitenRootRaw },
  { path: 'com/miniten/launcher/navigation/MinitenNavHost.kt', group: 'Core & Entry', content: navHostRaw },
  { path: 'com/miniten/launcher/core/EngineBridge.kt', group: 'Core & Entry', content: engineBridgeRaw },
  { path: 'com/miniten/launcher/core/DeviceInfoProvider.kt', group: 'Core & Entry', content: deviceInfoRaw },
  { path: 'com/miniten/launcher/core/ManifestContracts.kt', group: 'Core & Entry', content: manifestContractsRaw },
  { path: 'com/miniten/launcher/screens/HomeScreen.kt', group: 'Screens', content: homeScreenRaw },
  { path: 'com/miniten/launcher/screens/VersionManagerScreen.kt', group: 'Screens', content: versionScreenRaw },
  { path: 'com/miniten/launcher/screens/ModManagerScreen.kt', group: 'Screens', content: modScreenRaw },
  { path: 'com/miniten/launcher/screens/SettingsScreen.kt', group: 'Screens', content: settingsScreenRaw },
  { path: 'com/miniten/launcher/screens/AccountScreen.kt', group: 'Screens', content: accountScreenRaw },
  { path: 'com/miniten/launcher/assets/VoxelArt.kt', group: 'UI & Theme', content: voxelArtRaw },
  { path: 'com/miniten/launcher/theme/Color.kt', group: 'UI & Theme', content: themeColorRaw },
  { path: 'com/miniten/launcher/components/MinitenButtons.kt', group: 'UI & Theme', content: buttonsRaw },
  { path: 'com/miniten/launcher/components/MinitenNavChrome.kt', group: 'UI & Theme', content: navChromeRaw },
  { path: 'com/miniten/launcher/components/PixelLoadingIndicator.kt', group: 'UI & Theme', content: pixelLoaderRaw },
];

const GROUPS = ['Phase 7 Real Gameplay', 'Phase 6 Addons & Controls', 'Phase 5 Local Auth', 'Phase 4 Installer', 'Phase 3 JNI & CI', 'Phase 2 Engine', 'Setup & Gradle', 'Core & Entry', 'Screens', 'UI & Theme'];

export function AndroidCodeExplorer() {
  const [activePath, setActivePath] = React.useState(ANDROID_FILES[0].path);
  const [copied, setCopied] = React.useState(false);

  const activeFile = ANDROID_FILES.find((f) => f.path === activePath) ?? ANDROID_FILES[0];

  const handleCopy = async () => {
    try {
      await navigator.clipboard.writeText(activeFile.content);
      setCopied(true);
      setTimeout(() => setCopied(false), 1600);
    } catch {
      setCopied(false);
    }
  };

  return (
    <div className="screen-reveal flex flex-col gap-5">
      <div className="flex flex-col justify-between gap-4 rounded-2xl border border-[var(--forest-border)] bg-[var(--forest-surface)] p-5 sm:flex-row sm:items-center">
        <div>
          <h2 className="font-display text-xl font-bold text-[var(--text-primary)]">
            Native Android Project (Kotlin + Jetpack Compose)
          </h2>
          <p className="mt-1 max-w-2xl text-xs leading-relaxed text-[var(--text-secondary)]">
            All native Kotlin, Compose, Navigation, Gradle, and manifest files live in{' '}
            <span className="font-mono-tabular text-emerald-300">/android/</span>. This cloud
            environment lacks JDK, Gradle, and Android SDK, so build the debug APK locally in
            Android Studio.
          </p>
        </div>
        <div className="flex items-center gap-2 rounded-lg border border-[var(--forest-border)] bg-[var(--forest-obsidian)] px-3.5 py-2.5 font-mono-tabular text-xs text-emerald-300 shrink-0">
          <Terminal className="h-4 w-4 shrink-0" />
          ./gradlew assembleDebug
        </div>
      </div>

      <div className="grid grid-cols-1 gap-4 lg:grid-cols-12">
        {/* File Tree */}
        <aside className="rounded-xl border border-[var(--forest-border)] bg-[var(--forest-surface)] p-4 lg:col-span-4 xl:col-span-3">
          <div className="flex flex-col gap-4 max-h-[580px] overflow-y-auto forest-scroll pr-1">
            {GROUPS.map((group) => (
              <div key={group}>
                <p className="px-2 pb-1.5 text-xs font-semibold text-[var(--text-muted)]">
                  {group}
                </p>
                <div className="flex flex-col gap-0.5">
                  {ANDROID_FILES.filter((f) => f.group === group).map((file) => {
                    const active = file.path === activePath;
                    const shortName = file.path.split('/').pop();
                    return (
                      <button
                        key={file.path}
                        type="button"
                        onClick={() => setActivePath(file.path)}
                        className={`flex items-center gap-2 rounded-lg px-2.5 py-2 text-left font-mono-tabular text-xs transition-colors cursor-pointer ${
                          active
                            ? 'bg-emerald-500/15 text-emerald-300'
                            : 'text-[var(--text-secondary)] hover:bg-white/5 hover:text-[var(--text-primary)]'
                        }`}
                        title={file.path}
                      >
                        <FileCode2 className="h-3.5 w-3.5 shrink-0 opacity-75" />
                        <span className="truncate">{shortName}</span>
                      </button>
                    );
                  })}
                </div>
              </div>
            ))}
          </div>
        </aside>

        {/* Source Viewer */}
        <section className="flex flex-col overflow-hidden rounded-xl border border-[var(--forest-border)] bg-[#070f0a] lg:col-span-8 xl:col-span-9">
          <div className="flex items-center justify-between gap-4 border-b border-[var(--forest-border)] bg-[var(--forest-surface)] px-4 py-3">
            <span className="truncate font-mono-tabular text-xs text-[var(--text-secondary)]">
              {activeFile.path}
            </span>
            <button
              type="button"
              onClick={handleCopy}
              className="flex min-h-[34px] items-center gap-1.5 rounded-md border border-[var(--forest-border)] bg-[var(--forest-deep)] px-3 text-xs font-medium text-[var(--text-primary)] transition-colors hover:border-emerald-500/40 whitespace-nowrap cursor-pointer"
            >
              {copied ? (
                <>
                  <Check className="h-3.5 w-3.5 text-emerald-400" />
                  Copied
                </>
              ) : (
                <>
                  <Copy className="h-3.5 w-3.5" />
                  Copy
                </>
              )}
            </button>
          </div>
          <pre className="max-h-[540px] overflow-auto p-4 font-mono-tabular text-xs leading-relaxed text-[#d7e8dc] forest-scroll">
            <code>{activeFile.content}</code>
          </pre>
        </section>
      </div>
    </div>
  );
}
