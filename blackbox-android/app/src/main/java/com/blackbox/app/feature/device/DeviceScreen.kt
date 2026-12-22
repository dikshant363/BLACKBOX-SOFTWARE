package com.blackbox.app.feature.device

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.blackbox.app.core.common.ConnectionStatus
import com.blackbox.app.core.common.DeviceSnapshot
import com.blackbox.app.core.common.HardwareEdition
import com.blackbox.app.core.designsystem.BbMuted
import com.blackbox.app.core.designsystem.BbSurface

@Composable
fun DeviceScreen(
    snapshot: DeviceSnapshot,
    onEditionChange: (HardwareEdition) -> Unit,
    onConnectToggle: () -> Unit,
    onBack: () -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text("Device & Pairing (Mock Mode)", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        Card(colors = CardDefaults.cardColors(containerColor = BbSurface), modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Hardware Edition", fontWeight = FontWeight.SemiBold)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    HardwareEdition.entries.forEach { ed ->
                        FilterChip(
                            selected = snapshot.edition == ed,
                            onClick = { onEditionChange(ed) },
                            label = { Text(ed.label) },
                        )
                    }
                }
                Text("Firmware: ${snapshot.firmwareVersion}", color = BbMuted, style = MaterialTheme.typography.bodySmall)
                Text("Status: ${snapshot.status.label}", color = BbMuted, style = MaterialTheme.typography.bodySmall)
                Text(
                    if (snapshot.edition.hasGps) "GPS Edition supports offline .gps.jsonl logs when outdoors."
                    else "Standard Edition omits GNSS hardware — GPS controls are hidden.",
                    color = BbMuted,
                    style = MaterialTheme.typography.bodySmall,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = onConnectToggle) {
                        Text(if (snapshot.status == ConnectionStatus.CONNECTED) "Disconnect" else "Connect Simulated Pin")
                    }
                    OutlinedButton(onClick = onBack) { Text("Back") }
                }
            }
        }
    }
}
