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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.blackbox.app.core.bluetooth.DeviceClient
import com.blackbox.app.core.common.AiPreviewMode
import com.blackbox.app.core.common.ConnectionStatus
import com.blackbox.app.core.database.RecordingRepository
import com.blackbox.app.feature.device.DeviceScreen
import com.blackbox.app.feature.emergency.EmergencyScreen
import com.blackbox.app.feature.home.HomeScreen
import com.blackbox.app.feature.notes.NotesScreen
import com.blackbox.app.feature.player.RecordingDetailScreen
import com.blackbox.app.feature.recordings.RecordingsScreen
import com.blackbox.app.feature.settings.SettingsScreen

private enum class Dest(val route: String, val label: String) {
    HOME("home", "Home"),
    RECORDINGS("recordings", "Library"),
    NOTES("notes", "AI Notes"),
    SETTINGS("settings", "Settings"),
}

@Composable
fun BlackboxNavHost(
    deviceClient: DeviceClient,
    repository: RecordingRepository,
) {
    val navController = rememberNavController()
    val backStack by navController.currentBackStackEntryAsState()
    val curRoute = backStack?.destination?.route

    val snapshot by deviceClient.snapshot.collectAsState()
    val realMode by deviceClient.isRealMode.collectAsState()
    val recordings by repository.recordings.collectAsState()
    val emergencyEvents by repository.emergencyEvents.collectAsState()
    var aiMode by remember { mutableStateOf(AiPreviewMode.NOT_CONFIGURED) }

    val hideBar = curRoute == "device" || curRoute == "emergency" || (curRoute?.startsWith("recording/") == true)

    Scaffold(
        bottomBar = {
            if (!hideBar) {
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
                        if (snapshot.status == ConnectionStatus.CONNECTED) deviceClient.disconnect()
                        else deviceClient.connect()
                    },
                    onRecordToggle = { deviceClient.toggleRecording() },
                    onMarkHighlight = { deviceClient.markHighlight() },
                    onOpenDevice = { navController.navigate("device") },
                    onOpenEmergency = { navController.navigate("emergency") },
                    onOpenRecording = { id -> navController.navigate("recording/$id") },
                )
            }
            composable("device") {
                DeviceScreen(
                    snapshot = snapshot,
                    onEditionChange = { deviceClient.setEdition(it) },
                    onConnectToggle = {
                        if (snapshot.status == ConnectionStatus.CONNECTED) deviceClient.disconnect()
                        else deviceClient.connect()
                    },
                    onBack = { navController.popBackStack() },
                )
            }
            composable("emergency") {
                EmergencyScreen(events = emergencyEvents, onBack = { navController.popBackStack() })
            }
            composable(Dest.RECORDINGS.route) {
                RecordingsScreen(
                    recordings = recordings,
                    onOpenRecording = { id -> navController.navigate("recording/$id") },
                )
            }
            composable(
                route = "recording/{id}",
                arguments = listOf(navArgument("id") { type = NavType.StringType }),
            ) { entry ->
                val id = entry.arguments?.getString("id") ?: ""
                val rec = recordings.firstOrNull { it.id == id }
                if (rec != null) {
                    RecordingDetailScreen(
                        recording = rec,
                        aiMode = aiMode,
                        onBack = { navController.popBackStack() },
                        onToggleFavorite = { repository.toggleFavorite(id) },
                        onRename = { repository.rename(id, it) },
                        onDeleteConfirm = {
                            repository.delete(id)
                            navController.popBackStack()
                        },
                        onAddHighlight = { ms, label -> repository.addHighlight(id, ms, label) },
                    )
                }
            }
            composable(Dest.NOTES.route) {
                NotesScreen()
            }
            composable(Dest.SETTINGS.route) {
                SettingsScreen(
                    snapshot = snapshot,
                    realModeEnabled = realMode,
                    aiMode = aiMode,
                    onRealModeToggle = { deviceClient.setRealModeEnabled(it) },
                    onAiModeChange = { aiMode = it },
                )
            }
        }
    }
}
