package com.blackbox.app.feature.home

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.blackbox.app.core.common.ConnectionStatus
import com.blackbox.app.core.common.DeviceSnapshot
import com.blackbox.app.core.common.RecordingItem
import com.blackbox.app.core.designsystem.BbMuted
import com.blackbox.app.core.designsystem.BbSafe
import com.blackbox.app.core.designsystem.BbSurface
import com.blackbox.app.core.designsystem.BbWarn

@Composable
fun HomeScreen(
    snapshot: DeviceSnapshot,
    recordings: List<RecordingItem>,
    realModeSelected: Boolean,
    onConnectToggle: () -> Unit,
    onRecordToggle: () -> Unit,
    onMarkHighlight: () -> Unit,
    onOpenDevice: () -> Unit,
    onOpenEmergency: () -> Unit,
    onOpenRecording: (String) -> Unit,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("BLACKBOX", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                Surface(color = BbWarn.copy(alpha = 0.16f), shape = MaterialTheme.shapes.small) {
                    Text(
                        text = if (realModeSelected) "REAL BLE: PHASE 6" else "SIMULATED",
                        color = BbWarn,
                        style = MaterialTheme.typography.labelSmall,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                }
            }
        }

        item {
            Card(colors = CardDefaults.cardColors(containerColor = BbSurface), modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(snapshot.deviceName, fontWeight = FontWeight.SemiBold)
                        Text(snapshot.edition.label, color = BbMuted, style = MaterialTheme.typography.bodySmall)
                    }
                    Text(
                        text = snapshot.status.label + if (snapshot.isRecording) " · Recording (${snapshot.activeHighlights}★)" else "",
                        color = if (snapshot.status == ConnectionStatus.CONNECTED) BbSafe else BbMuted,
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text("Battery: ${snapshot.batteryPercent}% (${snapshot.batteryMillivolts / 1000f} V)", style = MaterialTheme.typography.bodySmall)
                        Text("Free: ${snapshot.storageFreeMb / 1000f} GB", style = MaterialTheme.typography.bodySmall)
                    }
                    if (snapshot.edition.hasGps) {
                        Text("GNSS: Offline .gps.jsonl logging (no cellular live tracking)", color = BbMuted, style = MaterialTheme.typography.labelSmall)
                    }
                    Spacer(Modifier.height(4.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = onConnectToggle, modifier = Modifier.weight(1f), enabled = !realModeSelected) {
                            Text(if (snapshot.status == ConnectionStatus.CONNECTED) "Disconnect" else "Connect (Sim)")
                        }
                        OutlinedButton(onClick = onRecordToggle, enabled = snapshot.status == ConnectionStatus.CONNECTED) {
                            Text(if (snapshot.isRecording) "Stop" else "Record")
                        }
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (snapshot.isRecording) {
                            OutlinedButton(onClick = onMarkHighlight, modifier = Modifier.weight(1f)) {
                                Text("★ Mark Highlight")
                            }
                        }
                        OutlinedButton(onClick = onOpenDevice) { Text("Device") }
                        OutlinedButton(onClick = onOpenEmergency) { Text("Emergency Log") }
                    }
                }
            }
        }

        item {
            Text("Recent Demo Recordings (tap to open)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
        }

        items(recordings, key = { it.id }) { rec ->
            Card(
                colors = CardDefaults.cardColors(containerColor = BbSurface),
                modifier = Modifier.fillMaxWidth().clickable { onOpenRecording(rec.id) },
            ) {
                Column(Modifier.padding(14.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text((if (rec.isFavorite) "★ " else "") + rec.title, fontWeight = FontWeight.SemiBold)
                        Text(rec.durationLabel, color = BbMuted, style = MaterialTheme.typography.bodySmall)
                    }
                    Text(
                        "${rec.dateLabel} · ${rec.codec} · ${rec.sizeLabel}" +
                            (if (rec.gpsSamples.isNotEmpty()) " · GPS track" else ""),
                        color = BbMuted,
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }
        }
    }
}
