package com.miniten.launcher.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.Extension
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.ui.graphics.vector.ImageVector

enum class MinitenDestination(
    val route: String,
    val label: String,
    val icon: ImageVector
) {
    HOME("home", "Home", Icons.Rounded.Home),
    VERSIONS("versions", "Versions", Icons.Rounded.Layers),
    MODS("mods", "Mods", Icons.Rounded.Extension),
    SETTINGS("settings", "Settings", Icons.Rounded.Settings),
    ACCOUNT("account", "Account", Icons.Rounded.AccountCircle)
}
