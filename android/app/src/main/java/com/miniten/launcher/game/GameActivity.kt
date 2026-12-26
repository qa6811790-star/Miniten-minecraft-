package com.miniten.launcher.game

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.SurfaceHolder
import android.view.SurfaceView
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.miniten.launcher.controls.LwjglTouchInputBridge
import com.miniten.launcher.controls.TouchControlManager
import com.miniten.launcher.core.ClasspathBuilder
import com.miniten.launcher.core.DiagnosticLogBuffer
import com.miniten.launcher.core.LaunchCommandBuilder
import com.miniten.launcher.core.LogSeverity
import com.miniten.launcher.core.LwjglCompatibilityManager
import com.miniten.launcher.core.MinecraftManifestRepository
import com.miniten.launcher.core.MinitenNativeBridge
import com.miniten.launcher.core.PojavEngineBridge
import com.miniten.launcher.core.PojavNativeBridge
import com.miniten.launcher.core.RendererRegistry
import com.miniten.launcher.core.RuntimeManager
import com.miniten.launcher.installer.StorageManager
import com.miniten.launcher.models.AccountProfile
import com.miniten.launcher.models.AccountType
import com.miniten.launcher.models.GameVersion
import com.miniten.launcher.models.VersionChannel
import com.miniten.launcher.settings.GraphicsQualityPreset
import com.miniten.launcher.settings.LauncherSettings
import com.miniten.launcher.settings.PerformanceOptionsWriter
import com.miniten.launcher.settings.RendererOption
import com.miniten.launcher.theme.MinitenColors
import com.miniten.launcher.theme.MinitenTheme
import java.io.File
import kotlin.concurrent.thread
import org.json.JSONObject

sealed interface GameRuntimeUiState {
    data object WaitingForSurface : GameRuntimeUiState
    data class Starting(val stageLabel: String) : GameRuntimeUiState
    data class NativeRunning(val versionId: String) : GameRuntimeUiState
    data class LaunchError(
        val title: String,
        val details: String,
        val logPath: String
    ) : GameRuntimeUiState
}

/**
 * Dedicated immersive landscape Activity hosting the genuine Android SurfaceView
 * for real Minecraft Java Edition execution via PojavNativeBridge (libpojavexec.so).
 *
 * Strictly forbids fake blocks, simulated 3D worlds, simulated FPS, or fake success states.
 * Displays real blockers, native exit codes, and log paths whenever launch cannot proceed.
 */
class GameActivity : ComponentActivity(), SurfaceHolder.Callback {

    private var uiState by mutableStateOf<GameRuntimeUiState>(GameRuntimeUiState.WaitingForSurface)
    private var jvmThreadStarted = false
    private var surfaceAttached = false

    private lateinit var versionId: String
    private lateinit var requiredJavaLabel: String
    private lateinit var instanceDir: File
    private lateinit var account: AccountProfile
    private lateinit var settings: LauncherSettings
    private var accessToken: String = ""
    private var quickPlayWorld: String? = null
    private lateinit var logFile: File
    private lateinit var touchManager: TouchControlManager

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        hideSystemBars()

        touchManager = TouchControlManager(this)
        logFile = DiagnosticLogBuffer.latestLogFile(this)

        versionId = intent.getStringExtra(EXTRA_VERSION_ID).orEmpty().ifBlank { "1.21.4" }
        requiredJavaLabel = intent.getStringExtra(EXTRA_JAVA_REQ).orEmpty().ifBlank { "Java 21" }
        val instancePath = intent.getStringExtra(EXTRA_INSTANCE_DIR)
        instanceDir = if (!instancePath.isNullOrBlank()) File(instancePath) else StorageManager.sharedRoot(this)
        quickPlayWorld = intent.getStringExtra(EXTRA_QUICK_PLAY_WORLD)?.takeIf { it.isNotBlank() }

        accessToken = intent.getStringExtra(EXTRA_ACCESS_TOKEN).orEmpty()
        val accType = runCatching {
            AccountType.valueOf(intent.getStringExtra(EXTRA_ACCOUNT_TYPE) ?: AccountType.NONE.name)
        }.getOrDefault(AccountType.NONE)
        account = AccountProfile(
            type = accType,
            isAuthenticated = accType == AccountType.MICROSOFT && accessToken.isNotBlank(),
            displayName = intent.getStringExtra(EXTRA_PLAYER_NAME).orEmpty(),
            accountType = when (accType) {
                AccountType.MICROSOFT -> "Microsoft (Verified)"
                AccountType.LOCAL -> "Local Offline Player"
                AccountType.NONE -> "Not Connected"
            },
            uuidPreview = intent.getStringExtra(EXTRA_PLAYER_UUID).orEmpty()
        )

        val renderer = runCatching {
            RendererOption.valueOf(intent.getStringExtra(EXTRA_RENDERER) ?: RendererOption.GL4ES.name)
        }.getOrDefault(RendererOption.GL4ES)
        val preset = runCatching {
            GraphicsQualityPreset.valueOf(intent.getStringExtra(EXTRA_GRAPHICS_PRESET) ?: GraphicsQualityPreset.MEDIUM.name)
        }.getOrDefault(GraphicsQualityPreset.MEDIUM)

        settings = LauncherSettings(
            allocatedRamMb = intent.getIntExtra(EXTRA_RAM_MB, 2048),
            resolutionScalePercent = intent.getIntExtra(EXTRA_RES_SCALE, 80),
            fpsCap = intent.getIntExtra(EXTRA_FPS_CAP, 60),
            renderer = renderer,
            touchControlsEnabled = intent.getBooleanExtra(EXTRA_TOUCH_ENABLED, true),
            renderDistanceChunks = intent.getIntExtra(EXTRA_RENDER_DISTANCE, 8),
            graphicsPreset = preset,
            vsyncEnabled = intent.getBooleanExtra(EXTRA_VSYNC, false)
        )

        setContent {
            MinitenTheme {
                Box(modifier = Modifier.fillMaxSize().background(MinitenColors.ForestObsidian)) {
                    AndroidView(
                        modifier = Modifier.fillMaxSize(),
                        factory = { ctx ->
                            SurfaceView(ctx).apply {
                                holder.addCallback(this@GameActivity)
                            }
                        }
                    )

                    if (settings.touchControlsEnabled && uiState is GameRuntimeUiState.NativeRunning) {
                        LiveGameplayTouchOverlay(
                            layout = touchManager.loadLayout(),
                            isNativeConnected = LwjglTouchInputBridge.isConnected()
                        )
                    }

                    when (val state = uiState) {
                        is GameRuntimeUiState.WaitingForSurface -> {
                            DiagnosticBanner(
                                title = "Initializing Display Surface",
                                message = "Waiting for Android ANativeWindow for Minecraft $versionId...",
                                showClose = true,
                                onClose = { finish() }
                            )
                        }
                        is GameRuntimeUiState.Starting -> {
                            DiagnosticBanner(
                                title = "Preparing Minecraft $versionId",
                                message = state.stageLabel,
                                showClose = true,
                                onClose = { finish() }
                            )
                        }
                        is GameRuntimeUiState.LaunchError -> {
                            DiagnosticBanner(
                                title = state.title,
                                message = "${state.details}\n\nLog file:\n${state.logPath}",
                                showClose = true,
                                onClose = { finish() }
                            )
                        }
                        is GameRuntimeUiState.NativeRunning -> Unit
                    }
                }
            }
        }
    }

    override fun surfaceCreated(holder: SurfaceHolder) {
        if (jvmThreadStarted) return
        jvmThreadStarted = true

        val width = holder.surfaceFrame.width().coerceAtLeast(320)
        val height = holder.surfaceFrame.height().coerceAtLeast(240)
        startRealMinecraftClient(holder, width, height)
    }

    override fun surfaceChanged(holder: SurfaceHolder, format: Int, width: Int, height: Int) {
        if (!surfaceAttached) return
        val scale = settings.resolutionScalePercent.coerceIn(50, 100) / 100f
        val scaledW = (width * scale).toInt().coerceAtLeast(320)
        val scaledH = (height * scale).toInt().coerceAtLeast(240)
        runCatching { PojavNativeBridge.nativeSetWindowSize(scaledW, scaledH) }
    }

    override fun surfaceDestroyed(holder: SurfaceHolder) {
        LwjglTouchInputBridge.releaseAllMovement()
        if (surfaceAttached) {
            surfaceAttached = false
            runCatching { PojavNativeBridge.nativeDetachSurface() }
        }
    }

    private fun startRealMinecraftClient(holder: SurfaceHolder, rawWidth: Int, rawHeight: Int) {
        thread(start = true, isDaemon = true, name = "miniten-jvm-main") {
            runOnUiThread {
                uiState = GameRuntimeUiState.Starting("Running real preflight checks (ABI, JRE, LWJGL, renderer, files)...")
            }

            val sharedRoot = StorageManager.sharedRoot(this)
            val versionStub = GameVersion(
                id = versionId,
                title = versionId,
                channel = VersionChannel.RELEASE,
                releaseDate = "",
                javaRequirement = requiredJavaLabel,
                estimatedSizeMb = 0,
                summary = ""
            )

            val bridge = PojavEngineBridge(this)
            val preflight = bridge.inspectEnvironment(versionStub, account, settings, instanceDir)
            if (!preflight.readyToLaunch) {
                DiagnosticLogBuffer.log(LogSeverity.ERROR, "GameActivity", preflight.summaryMessage, this)
                runOnUiThread {
                    uiState = GameRuntimeUiState.LaunchError(
                        title = "Cannot Launch Real Client",
                        details = preflight.summaryMessage,
                        logPath = logFile.absolutePath
                    )
                }
                return@thread
            }

            val versionJsonFile = File(sharedRoot, "versions/$versionId/$versionId.json")
            if (!versionJsonFile.exists()) {
                val msg = "Version metadata JSON missing at ${versionJsonFile.absolutePath}."
                DiagnosticLogBuffer.log(LogSeverity.ERROR, "GameActivity", msg, this)
                runOnUiThread {
                    uiState = GameRuntimeUiState.LaunchError("Missing Version JSON", msg, logFile.absolutePath)
                }
                return@thread
            }

            val metadata = runCatching {
                MinecraftManifestRepository.parseVersionMetadata(JSONObject(versionJsonFile.readText()))
            }.getOrElse { err ->
                runOnUiThread {
                    uiState = GameRuntimeUiState.LaunchError(
                        "Invalid Version Metadata",
                        "Failed parsing ${versionJsonFile.name}: ${err.message}",
                        logFile.absolutePath
                    )
                }
                return@thread
            }

            val classpath = ClasspathBuilder.build(
                gameDir = sharedRoot,
                lwjglBridgeDir = LwjglCompatibilityManager.bridgeDirectory(this),
                metadata = metadata
            )
            if (!classpath.isComplete) {
                val msg = "Missing ${classpath.missingEntries.size} required library/client JAR(s). Run Repair in Version Manager."
                DiagnosticLogBuffer.log(LogSeverity.ERROR, "GameActivity", msg, this)
                runOnUiThread {
                    uiState = GameRuntimeUiState.LaunchError("Incomplete Installation", msg, logFile.absolutePath)
                }
                return@thread
            }

            val requiredJava = Regex("""(\d+)""").find(requiredJavaLabel)?.groupValues?.get(1)?.toIntOrNull() ?: 21
            val runtime = RuntimeManager.selectCompatibleRuntime(RuntimeManager.discoverInstalledRuntimes(this), requiredJava)
                ?: run {
                    runOnUiThread {
                        uiState = GameRuntimeUiState.LaunchError(
                            "Missing Java Runtime",
                            "No ARM64 OpenJDK $requiredJava+ found in ${RuntimeManager.runtimesDir(this).absolutePath}.",
                            logFile.absolutePath
                        )
                    }
                    return@thread
                }

            val rendererInfo = RendererRegistry.inspect(this, settings.renderer)
            val ramSafety = PerformanceOptionsWriter.evaluateRamSafety(this, settings.allocatedRamMb)
            val safeSettings = settings.copy(allocatedRamMb = ramSafety.clampedHeapMb)

            // Write genuine Minecraft options.txt settings into the instance directory before JVM start
            PerformanceOptionsWriter.writeOptionsTxt(instanceDir, safeSettings)

            val launchPlan = runCatching {
                LaunchCommandBuilder.build(
                    metadata = metadata,
                    classpath = classpath,
                    account = account,
                    accessToken = accessToken,
                    gameDir = instanceDir,
                    nativeLibDir = File(applicationInfo.nativeLibraryDir),
                    renderer = rendererInfo,
                    settings = safeSettings,
                    windowWidth = rawWidth,
                    windowHeight = rawHeight,
                    quickPlayWorld = quickPlayWorld
                )
            }.getOrElse { err ->
                runOnUiThread {
                    uiState = GameRuntimeUiState.LaunchError(
                        "Invalid Launch Configuration",
                        err.message ?: "Failed building launch arguments.",
                        logFile.absolutePath
                    )
                }
                return@thread
            }

            // Apply POSIX environment variables via libminiten_bridge.so before launching JVM
            if (MinitenNativeBridge.load().isSuccess) {
                launchPlan.environmentVars.forEach { (k, v) ->
                    MinitenNativeBridge.nativeSetEnvVar(k, v)
                }
                val mem = MinitenNativeBridge.nativeReadMemInfo()
                DiagnosticLogBuffer.log(LogSeverity.NATIVE, "Memory", mem, this)
            }

            val scale = safeSettings.resolutionScalePercent.coerceIn(50, 100) / 100f
            val scaledW = (rawWidth * scale).toInt().coerceAtLeast(320)
            val scaledH = (rawHeight * scale).toInt().coerceAtLeast(240)

            runOnUiThread {
                uiState = GameRuntimeUiState.Starting("Attaching Surface and starting OpenJDK ${runtime.majorVersion}...")
            }

            val exitCode = try {
                PojavNativeBridge.nativeRedirectStdio(logFile.absolutePath)
                val initCode = PojavNativeBridge.nativeInitRuntime(runtime.rootDir.absolutePath, instanceDir.absolutePath)
                if (initCode != 0) {
                    throw IllegalStateException("nativeInitRuntime failed with exit code $initCode")
                }

                PojavNativeBridge.nativeAttachSurface(holder.surface, scaledW, scaledH)
                surfaceAttached = true
                PojavNativeBridge.nativeSetWindowSize(scaledW, scaledH)

                runOnUiThread {
                    uiState = GameRuntimeUiState.NativeRunning(versionId)
                }

                PojavNativeBridge.nativeLaunchJvm(
                    libJliPath = runtime.libJliFile.absolutePath,
                    jvmArgs = launchPlan.jvmArgs.toTypedArray(),
                    mainClass = launchPlan.mainClass,
                    gameArgs = launchPlan.gameArgs.toTypedArray()
                )
            } catch (err: Throwable) {
                DiagnosticLogBuffer.log(LogSeverity.ERROR, "JVM", "Crash launching Minecraft: ${err.message}", this)
                runOnUiThread {
                    uiState = GameRuntimeUiState.LaunchError(
                        title = "Native Launch Failure",
                        details = "${err::class.java.simpleName}: ${err.message}",
                        logPath = logFile.absolutePath
                    )
                }
                return@thread
            }

            DiagnosticLogBuffer.log(LogSeverity.INFO, "JVM", "Minecraft process exited with code $exitCode", this)
            if (exitCode != 0) {
                runOnUiThread {
                    uiState = GameRuntimeUiState.LaunchError(
                        title = "Minecraft Exited Unexpectedly",
                        details = "JVM returned non-zero exit code $exitCode. Inspect the log file for stack traces.",
                        logPath = logFile.absolutePath
                    )
                }
            } else {
                runOnUiThread { finish() }
            }
        }
    }

    private fun hideSystemBars() {
        WindowCompat.setDecorFitsSystemWindows(window, false)
        WindowInsetsControllerCompat(window, window.decorView).apply {
            systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            hide(WindowInsetsCompat.Type.systemBars())
        }
    }

    companion object {
        const val EXTRA_VERSION_ID = "extra_version_id"
        const val EXTRA_JAVA_REQ = "extra_java_req"
        const val EXTRA_INSTANCE_DIR = "extra_instance_dir"
        const val EXTRA_ACCOUNT_TYPE = "extra_account_type"
        const val EXTRA_PLAYER_NAME = "extra_player_name"
        const val EXTRA_PLAYER_UUID = "extra_player_uuid"
        const val EXTRA_ACCESS_TOKEN = "extra_access_token"
        const val EXTRA_RENDERER = "extra_renderer"
        const val EXTRA_GRAPHICS_PRESET = "extra_graphics_preset"
        const val EXTRA_RAM_MB = "extra_ram_mb"
        const val EXTRA_RES_SCALE = "extra_res_scale"
        const val EXTRA_FPS_CAP = "extra_fps_cap"
        const val EXTRA_RENDER_DISTANCE = "extra_render_distance"
        const val EXTRA_VSYNC = "extra_vsync"
        const val EXTRA_TOUCH_ENABLED = "extra_touch_enabled"
        const val EXTRA_QUICK_PLAY_WORLD = "extra_quick_play_world"

        fun createIntent(
            context: Context,
            versionId: String,
            javaRequirement: String,
            instanceDir: File,
            account: AccountProfile,
            settings: LauncherSettings,
            accessToken: String = "",
            quickPlayWorld: String? = null
        ): Intent = Intent(context, GameActivity::class.java).apply {
            putExtra(EXTRA_VERSION_ID, versionId)
            putExtra(EXTRA_JAVA_REQ, javaRequirement)
            putExtra(EXTRA_INSTANCE_DIR, instanceDir.absolutePath)
            putExtra(EXTRA_ACCOUNT_TYPE, account.type.name)
            putExtra(EXTRA_PLAYER_NAME, account.displayName)
            putExtra(EXTRA_PLAYER_UUID, account.uuidPreview)
            putExtra(EXTRA_ACCESS_TOKEN, accessToken)
            putExtra(EXTRA_RENDERER, settings.renderer.name)
            putExtra(EXTRA_GRAPHICS_PRESET, settings.graphicsPreset.name)
            putExtra(EXTRA_RAM_MB, settings.allocatedRamMb)
            putExtra(EXTRA_RES_SCALE, settings.resolutionScalePercent)
            putExtra(EXTRA_FPS_CAP, settings.fpsCap)
            putExtra(EXTRA_RENDER_DISTANCE, settings.renderDistanceChunks)
            putExtra(EXTRA_VSYNC, settings.vsyncEnabled)
            putExtra(EXTRA_TOUCH_ENABLED, settings.touchControlsEnabled)
            if (!quickPlayWorld.isNullOrBlank()) {
                putExtra(EXTRA_QUICK_PLAY_WORLD, quickPlayWorld)
            }
        }
    }
}

@Composable
private fun DiagnosticBanner(
    title: String,
    message: String,
    showClose: Boolean,
    onClose: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MinitenColors.ForestObsidian.copy(alpha = 0.94f))
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth(0.85f)
                .background(MinitenColors.ForestSurface, RoundedCornerShape(14.dp))
                .border(1.dp, MinitenColors.ForestBorder, RoundedCornerShape(14.dp))
                .padding(20.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(text = title, style = MaterialTheme.typography.titleLarge, color = MinitenColors.TextPrimary)
            Text(text = message, style = MaterialTheme.typography.bodySmall, color = MinitenColors.TextSecondary)
            if (showClose) {
                Button(onClick = onClose) {
                    Text("Return to Launcher")
                }
            }
        }
    }
}
