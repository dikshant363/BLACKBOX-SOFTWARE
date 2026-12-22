package com.blackbox.app.navigation

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Notes
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.blackbox.app.core.bluetooth.DeviceClient
import com.blackbox.app.feature.device.DeviceScreen
import com.blackbox.app.feature.home.HomeScreen
import com.blackbox.app.feature.notes.NotesScreen
import com.blackbox.app.feature.recordings.RecordingsScreen
import com.blackbox.app.feature.settings.SettingsScreen

private enum class Dest(val route: String, val label: String) {
    HOME("home", "Home"),
    RECORDINGS("recordings", "Library"),
    NOTES("notes", "AI Notes"),
    SETTINGS("settings", "Settings"),
}

@Composable
fun BlackboxNavHost(deviceClient: DeviceClient) {
    val navController = rememberNavController()
    val backStack by navController.currentBackStackEntryAsState()
    val curRoute = backStack?.destination?.route

    val snapshot by deviceClient.snapshot.collectAsState()
    val recordings by deviceClient.recordings.collectAsState()
    val realMode by deviceClient.isRealMode.collectAsState()

    Scaffold(
        bottomBar = {
            if (curRoute != "device") {
                NavigationBar {
                    Dest.entries.forEach { d ->
                        NavigationBarItem(
                            selected = curRoute == d.route,
                            onClick = {
                                navController.navigate(d.route) {
                                    popUpTo(Dest.HOME.route) { saveState = true }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            icon = {
                                Icon(
                                    when (d) {
                                        Dest.HOME -> Icons.Default.Home
                                        Dest.RECORDINGS -> Icons.Default.GraphicEq
                                        Dest.NOTES -> Icons.Default.Notes
                                        Dest.SETTINGS -> Icons.Default.Settings
                                    },
                                    contentDescription = d.label,
                                )
                            },
                            label = { Text(d.label) },
                        )
                    }
                }
            }
        },
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = Dest.HOME.route,
            modifier = Modifier.padding(innerPadding),
        ) {
            composable(Dest.HOME.route) {
                HomeScreen(
                    snapshot = snapshot,
                    recordings = recordings,
                    realModeSelected = realMode,
                    onConnectToggle = {
                        if (snapshot.status.name == "CONNECTED") deviceClient.disconnect()
                        else deviceClient.connect()
                    },
                    onRecordToggle = { deviceClient.toggleRecording() },
                    onOpenDevice = { navController.navigate("device") },
                )
            }
            composable("device") {
                DeviceScreen(
                    snapshot = snapshot,
                    onEditionChange = { deviceClient.setEdition(it) },
                    onConnectToggle = {
                        if (snapshot.status.name == "CONNECTED") deviceClient.disconnect()
                        else deviceClient.connect()
                    },
                    onBack = { navController.popBackStack() },
                )
            }
            composable(Dest.RECORDINGS.route) {
                RecordingsScreen(recordings = recordings)
            }
            composable(Dest.NOTES.route) {
                NotesScreen()
            }
            composable(Dest.SETTINGS.route) {
                SettingsScreen(
                    snapshot = snapshot,
                    realModeEnabled = realMode,
                    onRealModeToggle = { deviceClient.setRealModeEnabled(it) },
                )
            }
        }
    }
}
