package com.miniten.launcher.ui
import com.miniten.launcher.core.EngineComponentInstaller
import android.content.res.Configuration
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.miniten.launcher.accounts.LocalProfileManager
import com.miniten.launcher.components.MinitenBottomBar
import com.miniten.launcher.components.MinitenNavRail
import com.miniten.launcher.components.PhaseNoticeDialog
import com.miniten.launcher.core.CrashRecoveryManager
import com.miniten.launcher.core.DeviceInfoProvider
import com.miniten.launcher.core.EngineComponentInstaller
import com.miniten.launcher.core.EngineLaunchState
import com.miniten.launcher.core.InstalledJavaRuntime
import com.miniten.launcher.core.LaunchConfigurationFactory
import com.miniten.launcher.core.PojavEngineBridge
import com.miniten.launcher.core.ProcessLifecycleManager
import com.miniten.launcher.core.RuntimeManager
import com.miniten.launcher.core.SampleDataProvider
import com.miniten.launcher.installer.InstallProgressSnapshot
import com.miniten.launcher.installer.MinecraftInstallerEngine
import com.miniten.launcher.installer.StorageManager
import com.miniten.launcher.installer.VersionImportManager
import com.miniten.launcher.models.GameVersion
import com.miniten.launcher.navigation.MinitenDestination
import com.miniten.launcher.navigation.MinitenNavHost
import com.miniten.launcher.settings.SettingsRepository
import com.miniten.launcher.theme.MinitenColors
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun MinitenRoot() {
    val context = LocalContext.current
    val configuration = LocalConfiguration.current
    val isLandscape = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
    val scope = rememberCoroutineScope()

    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: MinitenDestination.HOME.route
    val currentDestination = MinitenDestination.entries.firstOrNull { it.route == currentRoute }
        ?: MinitenDestination.HOME

    val settingsRepository = remember { SettingsRepository() }
    val settings by settingsRepository.settings.collectAsState()

    val profileManager = remember(context) { LocalProfileManager(context) }
    val localProfiles by profileManager.profiles.collectAsState()
    val account by profileManager.activeAccount.collectAsState()

    val engineBridge = remember(context) { PojavEngineBridge(context) }
    val lifecycleManager = remember(context, engineBridge) {
        ProcessLifecycleManager(context, engineBridge)
    }
    val installerEngine = remember(context) { MinecraftInstallerEngine(context) }
    val deviceInfo = remember(context) { DeviceInfoProvider.read(context) }

    var refreshTick by remember { mutableIntStateOf(0) }
    val versions = remember(refreshTick) {
        VersionImportManager.listImportedVersions(context)
    }
    val mods = remember { SampleDataProvider.sampleMods }
    var selectedVersionId by remember { mutableStateOf<String?>(null) }
    val selectedVersion: GameVersion? = remember(versions, selectedVersionId) {
        versions.firstOrNull { it.id == selectedVersionId } ?: versions.firstOrNull()
    }
    var activeInstall by remember { mutableStateOf<InstallProgressSnapshot?>(null) }
    var isInstallPaused by remember { mutableStateOf(false) }
    var installStatusMessage by remember { mutableStateOf<String?>(null) }
    var dialogNotice by remember { mutableStateOf<Pair<String, String>?>(null) }

    val runtimeLabel = remember(refreshTick) { engineBridge.javaRuntimeLabel }

    val javaZipPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        installStatusMessage = "Importing ARM64 OpenJDK runtime..."
        scope.launch {
            val result: Result<InstalledJavaRuntime> = withContext(Dispatchers.IO) {
                EngineComponentInstaller.importOpenJdkZipFromSaf(context, uri)
            }
            result.onSuccess { rt: InstalledJavaRuntime ->
                installStatusMessage = "Installed OpenJDK ${rt.versionLabel} (${rt.architecture})."
                refreshTick++
                dialogNotice = "Java Runtime Installed" to "Verified ${rt.versionLabel} (${rt.architecture}). Re-run Play to refresh 7-Step Preflight."
            }.onFailure { err: Throwable ->
                installStatusMessage = "Java import failed: ${err.message}"
                dialogNotice = "Java Runtime Import Failed" to (err.message ?: "Unknown archive error.")
            }
        }
    }

    val lwjglJarPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        val fileName = runCatching {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
                if (c.moveToFirst()) c.getString(0) else null
            }
        }.getOrNull() ?: "lwjgl3_bridge.jar"

        scope.launch {
            val result: Result<File> = withContext(Dispatchers.IO) {
                EngineComponentInstaller.importLwjglBridgeJarFromSaf(context, uri, fileName)
            }
            result.onSuccess { file: File ->
                installStatusMessage = "Imported LWJGL3 bridge JAR: ${file.name}."
                refreshTick++
                dialogNotice = "LWJGL3 JAR Imported" to "Staged ${file.name} into components/lwjgl3/."
            }.onFailure { err: Throwable ->
                installStatusMessage = "LWJGL3 import rejected: ${err.message}"
                dialogNotice = "LWJGL3 Import Rejected" to (err.message ?: "Incompatible JAR.")
            }
        }
    }

    val versionPackagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        installStatusMessage = "Inspecting and importing Minecraft version file..."
        scope.launch {
            val result = withContext(Dispatchers.IO) {
                VersionImportManager.importFromSaf(
                    context = context,
                    uri = uri,
                    fallbackVersionId = selectedVersion?.id
                )
            }
            result.onSuccess { imported ->
                selectedVersionId = imported.versionId
                installStatusMessage = imported.message
                refreshTick++
                dialogNotice = "Version ${imported.versionId} (${imported.status.name})" to imported.message
            }.onFailure { err ->
                installStatusMessage = "Version import failed: ${err.message}"
                dialogNotice = "Import Rejected" to (err.message ?: "Invalid Minecraft version file.")
            }
        }
    }

    LaunchedEffect(context) {
        val lastCrash = CrashRecoveryManager.readLastCrash(context)
        if (lastCrash != null) {
            dialogNotice = "Crash Recovery: ${lastCrash.classification}" to
                "${lastCrash.recommendation}\n\n${lastCrash.exceptionClass}: ${lastCrash.message}"
            CrashRecoveryManager.clearLastCrash(context)
        }
    }

    val navigateTo: (MinitenDestination) -> Unit = { target ->
        navController.navigate(target.route) {
            popUpTo(navController.graph.startDestinationId) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    Scaffold(
        containerColor = MinitenColors.ForestObsidian,
        bottomBar = {
            if (!isLandscape) {
                MinitenBottomBar(current = currentDestination, onSelect = navigateTo)
            }
        }
    ) { innerPadding ->
        Row(
            modifier = Modifier
                .fillMaxSize()
                .background(MinitenColors.ForestObsidian)
                .statusBarsPadding()
                .padding(innerPadding)
        ) {
            if (isLandscape) {
                MinitenNavRail(current = currentDestination, onSelect = navigateTo)
            }
            Box(modifier = Modifier.weight(1f)) {
                MinitenNavHost(
                    navController = navController,
                    selectedVersion = selectedVersion,
                    versions = versions,
                    mods = mods,
                    account = account,
                    localProfiles = localProfiles,
                    deviceInfo = deviceInfo,
                    javaRuntimeLabel = runtimeLabel,
                    settings = settings,
                    isLandscape = isLandscape,
                    activeInstall = activeInstall,
                    isInstallPaused = isInstallPaused,
                    installStatusMessage = installStatusMessage,
                    onSelectVersion = { selectedVersionId = it.id },
                    onUploadVersionClick = {
                        versionPackagePicker.launch(
                            arrayOf(
                                "application/json",
                                "application/java-archive",
                                "application/zip",
                                "application/x-zip-compressed",
                                "application/octet-stream",
                                "*/*"
                            )
                        )
                    },
                    onDeleteVersion = { target ->
                        scope.launch {
                            val delResult = withContext(Dispatchers.IO) {
                                VersionImportManager.deleteVersion(context, target.id)
                            }
                            delResult.onSuccess {
                                if (selectedVersionId == target.id) selectedVersionId = null
                                refreshTick++
                                installStatusMessage = "Deleted Minecraft version ${target.id}."
                            }.onFailure { err ->
                                dialogNotice = "Delete Failed" to (err.message ?: "Could not remove ${target.id}.")
                            }
                        }
                    },
                    onUpdateSettings = settingsRepository::update,
                    onCreateLocalProfile = profileManager::createProfile,
                    onSelectLocalProfile = profileManager::selectLocalProfile,
                    onRenameLocalProfile = profileManager::renameProfile,
                    onDeleteLocalProfile = profileManager::deleteProfile,
                    onLogoutAccount = profileManager::signOutActiveProfile,
                    onInstallVersion = { target ->
                        if (activeInstall != null) return@MinitenNavHost
                        isInstallPaused = false
                        installStatusMessage = "Fetching official Mojang manifest for ${target.id}..."
                        scope.launch {
                            val result = installerEngine.installVersionById(
                                versionId = target.id,
                                onProgress = { snap -> scope.launch { activeInstall = snap } }
                            )
                            activeInstall = null
                            isInstallPaused = false
                            result.onSuccess { record ->
                                selectedVersionId = record.versionId
                                refreshTick++
                                installStatusMessage = "Installed & SHA-1 verified Minecraft ${record.versionId}."
                                dialogNotice = "Minecraft ${record.versionId} Ready" to
                                    "Official client.jar, full version JSON, libraries, and assets downloaded and verified."
                            }.onFailure { err ->
                                installStatusMessage = "Download failed: ${err.message}"
                                dialogNotice = "Download Failed" to (err.message ?: "Unable to download ${target.id}.")
                            }
                        }
                    },
                    onTogglePauseInstall = {
                        if (isInstallPaused) {
                            installerEngine.resume()
                            isInstallPaused = false
                        } else {
                            installerEngine.pause()
                            isInstallPaused = true
                        }
                    },
                    onCancelInstall = {
                        installerEngine.cancel()
                        activeInstall = null
                        isInstallPaused = false
                        installStatusMessage = "Download cancelled."
                    },
                    onImportJavaRuntimeClick = {
                        javaZipPicker.launch(arrayOf("application/zip", "application/x-zip-compressed", "*/*"))
                    },
                    onImportLwjglBridgeClick = {
                        lwjglJarPicker.launch(arrayOf("application/java-archive", "application/octet-stream", "*/*"))
                    },
                    onPlayClick = {
                        val target = selectedVersion
                        if (target == null || !target.isInstalled) {
                            dialogNotice = "No Complete Version Installed" to
                                "Upload a complete Minecraft Version JSON and Client JAR (or ZIP package) in Versions before launching."
                            return@MinitenNavHost
                        }
                        val launchConfig = LaunchConfigurationFactory.build(
                            version = target,
                            settings = settings,
                            deviceInfo = deviceInfo,
                            gameDir = StorageManager.sharedRoot(context),
                            runtimeDir = RuntimeManager.runtimesDir(context),
                            account = account
                        )
                        when (val result = lifecycleManager.attemptLaunch(launchConfig)) {
                            is EngineLaunchState.Blocked -> dialogNotice = result.title to result.summary
                            is EngineLaunchState.Failed -> dialogNotice = "Launch Error" to "${result.reason}\n\nLog: ${result.logPath}"
                            is EngineLaunchState.ReadyForGameActivity -> context.startActivity(result.intent)
                            is EngineLaunchState.Running -> dialogNotice = "Running ${result.versionId}" to result.runtimeLabel
                            else -> Unit
                        }
                    },
                    onPlannedAction = { title, message ->
                        dialogNotice = title to message
                    }
                )
            }
        }
    }

    dialogNotice?.let { (title, message) ->
        PhaseNoticeDialog(
            title = title,
            message = message,
            onDismiss = { dialogNotice = null }
        )
    }
}
