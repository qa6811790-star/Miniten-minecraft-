package com.miniten.launcher.core

import android.content.Context
import com.miniten.launcher.installer.InstalledVersionsDatabase
import com.miniten.launcher.installer.StorageManager
import com.miniten.launcher.models.AccountProfile
import com.miniten.launcher.models.EnginePhaseStatus
import com.miniten.launcher.models.GameVersion
import com.miniten.launcher.settings.LauncherSettings
import java.io.File
import java.util.zip.ZipFile
import org.json.JSONObject

enum class PreflightStatus(val badge: String) {
    READY("READY"),
    MISSING("MISSING"),
    INCOMPATIBLE("INCOMPATIBLE"),
    LOAD_FAILED("INITIALIZATION FAILED")
}

data class PreflightCheckItem(
    val stepNumber: Int,
    val label: String,
    val status: PreflightStatus,
    val detail: String,
    val passed: Boolean = status == PreflightStatus.READY
)

data class EnginePreflightReport(
    val readyToLaunch: Boolean,
    val checks: List<PreflightCheckItem>,
    val summaryMessage: String
)

/**
 * Upgraded 7-Step Preflight Report enforcing strict real verification:
 * file existence, ARM64 architecture, POSIX dlopen/dlsym loading, valid ZIP/class entries,
 * and complete Mojang JSON parsing. Never marks a component READY merely because a file exists.
 */
class PojavEngineBridge(
    private val context: Context
) : EngineBridge {
    private val gameDir: File get() = StorageManager.sharedRoot(context)
    private val installationsDb by lazy { InstalledVersionsDatabase(context) }

    fun inspectEnvironment(
        version: GameVersion,
        account: AccountProfile,
        settings: LauncherSettings,
        instanceDir: File = gameDir
    ): EnginePreflightReport {
        val requiredJava = Regex("""(\d+)""").find(version.javaRequirement)
            ?.groupValues?.get(1)?.toIntOrNull() ?: 21

        val nativeReport = NativeLibraryLoader.inspect(context)
        val nativeDir = File(context.applicationInfo.nativeLibraryDir)
        val bridgeOk = MinitenNativeBridge.load().isSuccess

        // Step 1: CPU ABI & Miniten JNI Bridge
        val step1Status = when {
            !nativeReport.isArm64 -> PreflightStatus.INCOMPATIBLE
            !nativeReport.bridgeLoaded -> PreflightStatus.LOAD_FAILED
            nativeReport.compiledBridgeAbi != "arm64-v8a" -> PreflightStatus.INCOMPATIBLE
            else -> PreflightStatus.READY
        }
        val step1Detail = "primaryAbi=${nativeReport.primaryAbi} · bridge=${
            if (nativeReport.bridgeLoaded) "libminiten_bridge.so (${nativeReport.compiledBridgeAbi})"
            else "failed (${MinitenNativeBridge.lastLoadError ?: "not loaded"})"
        }"

        // Step 2: Pojav-Compatible Native Bridge (libpojavexec.so)
        val pojavFile = File(nativeDir, "libpojavexec.so")
        val pojavCheck = when {
            !pojavFile.exists() -> PreflightStatus.MISSING to
                "Missing libpojavexec.so in ${nativeDir.absolutePath} (jniLibs/arm64-v8a/)."
            !bridgeOk -> PreflightStatus.LOAD_FAILED to
                "Cannot verify libpojavexec.so symbols because libminiten_bridge.so is not loaded."
            else -> {
                val verify = MinitenNativeBridge.nativeVerifyPojavEntry(pojavFile.absolutePath)
                if (verify.startsWith("OK")) {
                    val loadRes = PojavNativeBridge.ensureLoaded()
                    if (loadRes.isSuccess) PreflightStatus.READY to "libpojavexec.so loaded & JNI_OnLoad verified."
                    else PreflightStatus.LOAD_FAILED to "JNI_OnLoad found, but System.loadLibrary failed: ${loadRes.exceptionOrNull()?.message}"
                } else {
                    PreflightStatus.LOAD_FAILED to verify
                }
            }
        }

        // Step 3: Java Runtime (OpenJDK ARM64)
        val runtimes = RuntimeManager.discoverInstalledRuntimes(context)
        val matchedRuntime = RuntimeManager.selectCompatibleRuntime(runtimes, requiredJava)
        val javaCheck = when {
            runtimes.isEmpty() -> PreflightStatus.MISSING to
                "No ARM64 OpenJDK runtime installed in ${RuntimeManager.runtimesDir(context).absolutePath}. Missing libjli.so and libjvm.so."
            matchedRuntime == null -> PreflightStatus.INCOMPATIBLE to
                "Installed runtime(s) [${runtimes.joinToString { "Java ${it.majorVersion}" }}] do not satisfy Java $requiredJava+ for ${version.id}."
            !matchedRuntime.architecture.contains("aarch64", ignoreCase = true) &&
                !matchedRuntime.architecture.contains("arm64", ignoreCase = true) -> PreflightStatus.INCOMPATIBLE to
                "Runtime ${matchedRuntime.versionLabel} architecture (${matchedRuntime.architecture}) is incompatible with ARM64."
            !matchedRuntime.libJliFile.exists() || !matchedRuntime.libJvmFile.exists() -> PreflightStatus.MISSING to
                "Runtime directory incomplete (missing libjli.so or libjvm.so)."
            bridgeOk -> {
                val probeJli = MinitenNativeBridge.nativeProbeSharedLibrary(matchedRuntime.libJliFile.absolutePath)
                if (probeJli == "OK") {
                    PreflightStatus.READY to "OpenJDK ${matchedRuntime.versionLabel} (${matchedRuntime.architecture}) verified via dlopen."
                } else {
                    PreflightStatus.LOAD_FAILED to "libjli.so failed to load: $probeJli"
                }
            }
            else -> PreflightStatus.LOAD_FAILED to
                "Found ${matchedRuntime.versionLabel}, but native bridge could not dlopen-verify libjli.so."
        }

        // Step 4: LWJGL3 Android Bridge (jre_lwjgl3glfw)
        val lwjglReport = LwjglCompatibilityManager.inspect(context, File(gameDir, "libraries"))
        val lwjglCheck = when {
            lwjglReport.compatibleJars.isEmpty() -> PreflightStatus.MISSING to lwjglReport.reason
            !hasValidLwjglBridgeClasses(lwjglReport.compatibleJars) -> PreflightStatus.INCOMPATIBLE to
                "JARs found in ${lwjglReport.bridgeDir.absolutePath}, but missing org/lwjgl/glfw/GLFW.class or org/lwjgl/Version.class."
            else -> PreflightStatus.READY to
                "${lwjglReport.compatibleJars.size} Android LWJGL3/GLFW JAR(s) verified (desktop natives excluded: ${lwjglReport.rejectedDesktopJars.size})."
        }

        // Step 5: Renderer Backend (GL4ES / Zink / ANGLE / MobileGlues)
        val gfxReport = GraphicsSurfaceController.inspect(context, settings.renderer)
        val rendererInfo = gfxReport.selectedRenderer
        val rendererFile = File(nativeDir, rendererInfo.nativeLibraryName)
        val rendererCheck = when {
            !rendererInfo.hardwareSupported -> PreflightStatus.INCOMPATIBLE to rendererInfo.statusReason
            !rendererFile.exists() -> PreflightStatus.MISSING to
                "${settings.renderer.label} library (${rendererInfo.nativeLibraryName}) is not bundled in jniLibs/arm64-v8a/."
            bridgeOk -> {
                val probe = MinitenNativeBridge.nativeProbeSharedLibrary(rendererFile.absolutePath)
                if (probe == "OK") {
                    PreflightStatus.READY to "${settings.renderer.label} (${rendererInfo.nativeLibraryName}) loaded · ${gfxReport.eglProbeSummary}"
                } else {
                    PreflightStatus.LOAD_FAILED to "${rendererInfo.nativeLibraryName} failed dlopen: $probe"
                }
            }
            else -> PreflightStatus.LOAD_FAILED to
                "${rendererInfo.nativeLibraryName} present, but EGL/dlopen probe unavailable."
        }

        // Step 6: Minecraft Game Files (JAR + complete Mojang JSON)
        val clientJar = File(gameDir, "versions/${version.id}/${version.id}.jar")
        val versionJson = File(gameDir, "versions/${version.id}/${version.id}.json")
        val gameFilesCheck = validateGameFiles(version.id, clientJar, versionJson, instanceDir)

        // Step 7: Player Profile
        val accountCheck = when {
            account.isMicrosoftAuthenticated -> PreflightStatus.READY to
                "${account.displayName} (MICROSOFT — verified session)"
            account.isLocalOffline -> PreflightStatus.READY to
                "${account.displayName} (LOCAL — offline single-player only; online servers require Microsoft OAuth)"
            else -> PreflightStatus.MISSING to
                "Choose Continue with Microsoft or Continue with Local Player in Account."
        }

        val checks = listOf(
            PreflightCheckItem(1, "CPU ABI & JNI Bridge", step1Status, step1Detail),
            PreflightCheckItem(2, "Pojav Native Bridge", pojavCheck.first, pojavCheck.second),
            PreflightCheckItem(3, "Java Runtime (Java $requiredJava+)", javaCheck.first, javaCheck.second),
            PreflightCheckItem(4, "LWJGL3 Android Bridge", lwjglCheck.first, lwjglCheck.second),
            PreflightCheckItem(5, "Renderer (${settings.renderer.label})", rendererCheck.first, rendererCheck.second),
            PreflightCheckItem(6, "Minecraft Game Files (${version.id})", gameFilesCheck.first, gameFilesCheck.second),
            PreflightCheckItem(7, "Player Profile (${account.type.badge})", accountCheck.first, accountCheck.second)
        )

        val failing = checks.filterNot { it.status == PreflightStatus.READY }
        val summary = if (failing.isEmpty()) {
            "All 7 preflight checks READY. Handing off to real Android GameActivity Surface."
        } else {
            buildString {
                appendLine("Launch Blocked — 7-Step Preflight Report (${failing.size} issue(s))")
                appendLine("Target: Minecraft ${version.id} · ARM64 · ${account.type.badge} (${account.displayName})")
                appendLine()
                checks.forEach { item ->
                    appendLine("${item.stepNumber}. [${item.status.badge}] ${item.label}")
                    appendLine("   ${item.detail}")
                }
            }.trimEnd()
        }

        return EnginePreflightReport(
            readyToLaunch = failing.isEmpty(),
            checks = checks,
            summaryMessage = summary
        )
    }

    private fun hasValidLwjglBridgeClasses(jars: List<File>): Boolean {
        var foundGlfwOrVersion = false
        jars.forEach { jar ->
            runCatching {
                ZipFile(jar).use { zip ->
                    if (zip.getEntry("org/lwjgl/glfw/GLFW.class") != null ||
                        zip.getEntry("org/lwjgl/Version.class") != null
                    ) {
                        foundGlfwOrVersion = true
                    }
                }
            }
        }
        return foundGlfwOrVersion
    }

    private fun validateGameFiles(
        versionId: String,
        clientJar: File,
        versionJson: File,
        instanceDir: File
    ): Pair<PreflightStatus, String> {
        if (!clientJar.exists() || clientJar.length() == 0L) {
            return PreflightStatus.MISSING to
                "Minecraft $versionId client.jar has not been downloaded (${clientJar.absolutePath}). Use Version Manager to download."
        }
        if (!versionJson.exists() || versionJson.length() == 0L) {
            return PreflightStatus.MISSING to
                "Version metadata JSON missing (${versionJson.absolutePath}). Run Repair/Download in Version Manager."
        }

        val jarCheck = runCatching {
            ZipFile(clientJar).use { zip ->
                val isServerBundler = zip.getEntry("net/minecraft/bundler/Main.class") != null
                val hasClientMain = zip.getEntry("net/minecraft/client/main/Main.class") != null
                isServerBundler to hasClientMain
            }
        }.getOrNull()
        if (jarCheck == null) {
            return PreflightStatus.LOAD_FAILED to
                "client.jar is corrupted or unreadable (failed ZIP verification). Re-download $versionId."
        }
        if (jarCheck.first) {
            return PreflightStatus.INCOMPATIBLE to
                "Detected dedicated server JAR (net/minecraft/bundler/Main.class). Download the official game client JAR instead."
        }
        if (!jarCheck.second) {
            return PreflightStatus.INCOMPATIBLE to
                "JAR is missing net/minecraft/client/main/Main.class and is not a genuine Minecraft Java client JAR."
        }

        val jsonValid = runCatching {
            MinecraftManifestRepository.parseVersionMetadata(JSONObject(versionJson.readText()))
        }
        if (jsonValid.isFailure) {
            return PreflightStatus.LOAD_FAILED to
                "Version JSON is incomplete or corrupt (${jsonValid.exceptionOrNull()?.message}). Re-download $versionId."
        }

        return PreflightStatus.READY to
            "client.jar (${clientJar.length()} B) + complete Mojang JSON verified · instance=${instanceDir.name}"
    }

    override val engineStatus: EnginePhaseStatus
        get() = if (PojavNativeBridge.ensureLoaded().isSuccess &&
            RuntimeManager.discoverInstalledRuntimes(context).isNotEmpty()
        ) EnginePhaseStatus.READY else EnginePhaseStatus.NOT_CONFIGURED

    override val javaRuntimeLabel: String
        get() {
            val found = RuntimeManager.discoverInstalledRuntimes(context)
            return if (found.isEmpty()) {
                "Not Installed (0 runtimes found)"
            } else {
                found.joinToString(", ") { "Java ${it.majorVersion}" }
            }
        }

    override fun launchCheck(
        version: GameVersion,
        settings: LauncherSettings
    ): LaunchCheckResult {
        val report = inspectEnvironment(version, AccountProfile(), settings)
        return LaunchCheckResult(
            canLaunch = report.readyToLaunch,
            title = if (report.readyToLaunch) "Ready to Launch" else "Launch Blocked — 7-Step Preflight Report",
            message = report.summaryMessage
        )
    }

    fun launchCheckForAccount(
        version: GameVersion,
        account: AccountProfile,
        settings: LauncherSettings,
        instanceDir: File = gameDir
    ): LaunchCheckResult {
        val report = inspectEnvironment(version, account, settings, instanceDir)
        return LaunchCheckResult(
            canLaunch = report.readyToLaunch,
            title = if (report.readyToLaunch) "Ready to Launch" else "Launch Blocked — 7-Step Preflight Report",
            message = report.summaryMessage
        )
    }
}
