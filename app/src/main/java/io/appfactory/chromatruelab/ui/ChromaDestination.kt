package io.appfactory.chromatruelab.ui

import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CenterFocusStrong
import androidx.compose.material.icons.outlined.CollectionsBookmark
import androidx.compose.material.icons.outlined.Science
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.ui.graphics.vector.ImageVector
import io.appfactory.chromatruelab.R

enum class ChromaDestination(
    val route: String,
    val label: String,
    val icon: ImageVector,
) {
    STUDIO("studio", "Studio", Icons.Outlined.CenterFocusStrong),
    INSPECTOR("inspector", "Inspector", Icons.Outlined.Science),
    BOARDS("boards", "Boards", Icons.Outlined.CollectionsBookmark),
    SETTINGS("settings", "Settings", Icons.Outlined.Tune),
    ;

    @get:StringRes
    val labelRes: Int
        get() =
            when (this) {
                STUDIO -> R.string.nav_studio
                INSPECTOR -> R.string.nav_inspector
                BOARDS -> R.string.nav_boards
                SETTINGS -> R.string.nav_settings
            }
}
