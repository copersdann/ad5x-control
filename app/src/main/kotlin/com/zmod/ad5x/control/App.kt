package com.zmod.ad5x.control

import android.app.Activity
import android.app.Application
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.windowsizeclass.ExperimentalMaterial3WindowSizeClassApi
import androidx.compose.material3.windowsizeclass.WindowWidthSizeClass
import androidx.compose.material3.windowsizeclass.calculateWindowSizeClass
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.zmod.ad5x.control.di.AppContainer
import com.zmod.ad5x.control.ui.AppScreen
import com.zmod.ad5x.control.ui.screens.CalibrationScreen
import com.zmod.ad5x.control.ui.screens.ConsoleScreen
import com.zmod.ad5x.control.ui.screens.DashboardScreen
import com.zmod.ad5x.control.ui.screens.FilesScreen
import com.zmod.ad5x.control.ui.screens.IfsScreen
import com.zmod.ad5x.control.ui.screens.SettingsScreen
import com.zmod.ad5x.control.ui.screens.SpoolsScreen
import com.zmod.ad5x.control.ui.screens.ToolsScreen
import com.zmod.ad5x.control.ui.main.MainViewModel
import com.zmod.ad5x.control.ui.theme.AD5XControlTheme
import com.zmod.ad5x.control.util.NavRequest

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3WindowSizeClassApi::class)
@Composable
fun AppRoot() {
    val context = LocalContext.current
    val app = context.applicationContext as AD5XApp
    val container: AppContainer = app.container
    val vm: MainViewModel = viewModel(factory = object : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T = MainViewModel(app) as T
    })
    val state by vm.uiState.collectAsStateWithLifecycle()
    var screen by remember { mutableStateOf(AppScreen.Dashboard) }
    val snackbar = remember { SnackbarHostState() }

    var lastShownError by remember { mutableStateOf<String?>(null) }
    var lastShownAt by remember { mutableStateOf(0L) }
    LaunchedEffect(state.error) {
        val error = state.error?.takeIf { it.isNotBlank() } ?: return@LaunchedEffect
        val now = System.currentTimeMillis()
        // Polling may fail every 5 s while the printer is offline — show once, then at most 1/min.
        if (error != lastShownError || now - lastShownAt > 60_000L) {
            snackbar.showSnackbar(error)
            lastShownError = error
            lastShownAt = now
        }
    }

    val navRequest by NavRequest.target.collectAsStateWithLifecycle()
    LaunchedEffect(navRequest) {
        when (navRequest) {
            "dashboard" -> screen = AppScreen.Dashboard
            "ifs" -> screen = AppScreen.Ifs
            "files" -> screen = AppScreen.Files
            "tools" -> screen = AppScreen.Tools
            "spools" -> screen = AppScreen.Spools
        }
        NavRequest.clear()
    }

    val dark = when (state.settings.theme) {
        "dark" -> true
        "light" -> false
        else -> androidx.compose.foundation.isSystemInDarkTheme()
    }

    AD5XControlTheme(darkTheme = dark, dynamicColor = state.settings.dynamicColor) {
        val activity = context as Activity
        val wide = calculateWindowSizeClass(activity).widthSizeClass != WindowWidthSizeClass.Compact

        Scaffold(
            topBar = {
                TopAppBar(
                    title = { Text("AD5X Control · ${screen.label}") },
                    actions = {
                        IconButton(onClick = { vm.refresh() }) {
                            Icon(Icons.Filled.Refresh, contentDescription = "Обновить")
                        }
                    },
                )
            },
            snackbarHost = { SnackbarHost(snackbar) },
            bottomBar = {
                if (!wide) {
                    NavigationBar {
                        AppScreen.primary.forEach { s ->
                            NavigationBarItem(
                                selected = screen == s,
                                onClick = { screen = s },
                                icon = { Icon(s.icon, contentDescription = s.label) },
                                label = { Text(s.label) },
                            )
                        }
                    }
                }
            },
        ) { padding ->
            Row(Modifier.fillMaxSize().padding(padding)) {
                if (wide) {
                    NavigationRail {
                        AppScreen.primary.forEach { s ->
                            NavigationRailItem(
                                selected = screen == s,
                                onClick = { screen = s },
                                icon = { Icon(s.icon, contentDescription = s.label) },
                                label = { Text(s.label) },
                            )
                        }
                    }
                }
                Column(
                    Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(16.dp)
                ) {
                    when (screen) {
                        AppScreen.Dashboard -> DashboardScreen(state, vm, container.cameraUrl()) { screen = it }
                        AppScreen.Files -> FilesScreen(state, vm)
                        AppScreen.Ifs -> IfsScreen(state, vm)
                        AppScreen.Spools -> SpoolsScreen(state, vm)
                        AppScreen.Tools -> ToolsScreen(state, vm)
                        AppScreen.Console -> ConsoleScreen(state, vm)
                        AppScreen.Calibration -> CalibrationScreen()
                        AppScreen.Settings -> SettingsScreen(state, vm)
                    }
                }
            }
        }
    }
}
