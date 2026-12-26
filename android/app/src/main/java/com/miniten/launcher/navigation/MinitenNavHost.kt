package com.miniten.launcher.navigation

import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import com.miniten.launcher.installer.InstallProgressSnapshot
import com.miniten.launcher.models.AccountProfile
import com.miniten.launcher.models.DeviceResourceInfo
import com.miniten.launcher.models.GameVersion
import com.miniten.launcher.models.LocalPlayerProfile
import com.miniten.launcher.models.ModEntry
import com.miniten.launcher.screens.AccountScreen
import com.miniten.launcher.screens.HomeScreen
import com.miniten.launcher.screens.ModManagerScreen
import com.miniten.launcher.screens.SettingsScreen
import com.miniten.launcher.screens.VersionManagerScreen
import com.miniten.launcher.settings.LauncherSettings

@Composable
fun MinitenNavHost(
    navController: NavHostController,
    selectedVersion: GameVersion?,
    versions: List<GameVersion>,
    mods: List<ModEntry>,
    account: AccountProfile,
    localProfiles: List<LocalPlayerProfile>,
    deviceInfo: DeviceResourceInfo,
    javaRuntimeLabel: String,
    settings: LauncherSettings,
    isLandscape: Boolean,
    onSelectVersion: (GameVersion) -> Unit,
    onUpdateSettings: ((LauncherSettings) -> LauncherSettings) -> Unit,
    onCreateLocalProfile: (String) -> Result<LocalPlayerProfile>,
    onSelectLocalProfile: (String) -> Unit,
    onRenameLocalProfile: (String, String) -> Result<Unit>,
    onDeleteLocalProfile: (String) -> Unit,
    onLogoutAccount: () -> Unit,
    onPlayClick: () -> Unit,
    onPlannedAction: (String, String) -> Unit,
    activeInstall: InstallProgressSnapshot? = null,
    isInstallPaused: Boolean = false,
    installStatusMessage: String? = null,
    onUploadVersionClick: () -> Unit = {},
    onDeleteVersion: (GameVersion) -> Unit = {},
    onInstallVersion: (GameVersion) -> Unit = {},
    onTogglePauseInstall: () -> Unit = {},
    onCancelInstall: () -> Unit = {},
    onImportJavaRuntimeClick: () -> Unit = {},
    onImportLwjglBridgeClick: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    NavHost(
        navController = navController,
        startDestination = MinitenDestination.HOME.route,
        modifier = modifier,
        enterTransition = { fadeIn(tween(180)) },
        exitTransition = { fadeOut(tween(150)) }
    ) {
        composable(MinitenDestination.HOME.route) {
            HomeScreen(
                selectedVersion = selectedVersion,
                account = account,
                deviceInfo = deviceInfo,
                javaRuntimeLabel = javaRuntimeLabel,
                isLandscape = isLandscape,
                onPlayClick = onPlayClick,
                onNavigate = { target ->
                    navController.navigate(target.route) {
                        popUpTo(navController.graph.startDestinationId) { saveState = true }
                        launchSingleTop = true
                        restoreState = true
                    }
                }
            )
        }
        composable(MinitenDestination.VERSIONS.route) {
            VersionManagerScreen(
                versions = versions,
                selectedVersion = selectedVersion,
                activeInstall = activeInstall,
                isInstallPaused = isInstallPaused,
                installStatusMessage = installStatusMessage,
                onSelectVersion = onSelectVersion,
                onUploadVersionClick = onUploadVersionClick,
                onDeleteVersion = onDeleteVersion,
                onInstallVersion = onInstallVersion,
                onTogglePauseInstall = onTogglePauseInstall,
                onCancelInstall = onCancelInstall,
                onImportJavaRuntimeClick = onImportJavaRuntimeClick,
                onImportLwjglBridgeClick = onImportLwjglBridgeClick,
                onPlannedAction = onPlannedAction
            )
        }
        composable(MinitenDestination.MODS.route) {
            ModManagerScreen(
                mods = mods,
                onPlannedAction = onPlannedAction
            )
        }
        composable(MinitenDestination.SETTINGS.route) {
            SettingsScreen(
                settings = settings,
                onUpdate = onUpdateSettings
            )
        }
        composable(MinitenDestination.ACCOUNT.route) {
            AccountScreen(
                account = account,
                localProfiles = localProfiles,
                onMicrosoftConnectClick = {
                    onPlannedAction(
                        "Microsoft OAuth Planned",
                        "Legitimate browser-based Microsoft OAuth 2.0 will be integrated with an Azure Client ID. No passwords are requested by this launcher."
                    )
                },
                onCreateLocalProfile = onCreateLocalProfile,
                onSelectLocalProfile = onSelectLocalProfile,
                onRenameLocalProfile = onRenameLocalProfile,
                onDeleteLocalProfile = onDeleteLocalProfile,
                onLogoutClick = onLogoutAccount
            )
        }
    }
}
