package com.zmod.ad5x.control.ui

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Scale
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.ui.graphics.vector.ImageVector

enum class AppScreen(val label: String, val icon: ImageVector) {
    Dashboard("Статус", Icons.Filled.Home),
    Files("Файлы", Icons.Filled.Folder),
    Ifs("IFS", Icons.Filled.Layers),
    Spools("Катушки", Icons.Filled.Scale),
    Tools("Инструменты", Icons.Filled.Dashboard),
    Console("Консоль", Icons.Filled.Terminal),
    Calibration("Калибровки", Icons.Filled.Build),
    Settings("Настройки", Icons.Filled.Settings),
    ;

    companion object {
        /** Five primary destinations shown in NavigationBar / NavigationRail. */
        val primary = listOf(Dashboard, Files, Ifs, Console, Settings)
    }
}
