package com.blackbox.app.feature.device

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.blackbox.app.core.bluetooth.BlackboxBleUuids
import com.blackbox.app.core.bluetooth.MockBlePeripheral
import com.blackbox.app.core.common.ConnectionStatus
import com.blackbox.app.core.common.DeviceSnapshot
import com.blackbox.app.core.common.HardwareEdition
import com.blackbox.app.core.designsystem.BbDanger
import com.blackbox.app.core.designsystem.BbMuted
import com.blackbox.app.core.designsystem.BbSafe
import com.blackbox.app.core.designsystem.BbSurface
import com.blackbox.app.core.designsystem.BbWarn

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DeviceScreen(
    snapshot: DeviceSnapshot,
    onEditionChange: (HardwareEdition) -> Unit,
    onConnectToggle: () -> Unit,
    onBack: () -> Unit,
) {
    val peripheral = remember { MockBlePeripheral(chunkSize = 8) }
    var lastReport by remember { mutableStateOf("Tap a test below to verify chunk resume & SHA-256 integrity (simulated).") }
    var lastOk by remember { mutableStateOf<Boolean?>(null) }
    val sample = remember { "BLACKBOX_AUDIO_STREAM_DEMO_CHUNK_TEST_2026".encodeToByteArray() }

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Text("Device & BLE Harness (Mock)", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        }
        item {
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
                    Text("Firmware: ${snapshot.firmwareVersion} · Proto v${BlackboxBleUuids.PROTOCOL_VERSION} (PROVISIONAL)", color = BbMuted, style = MaterialTheme.typography.bodySmall)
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
        item {
            Card(colors = CardDefaults.cardColors(containerColor = BbSurface), modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Simulated BLE Transfer & Recovery Harness", fontWeight = FontWeight.SemiBold)
                    Text("Provisional Service UUID: ${BlackboxBleUuids.SERVICE_CONTROL}", color = BbWarn, style = MaterialTheme.typography.labelSmall)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = {
                            val r = peripheral.runTransfer(sample)
                            lastReport = r.summary
                            lastOk = r.result.ok
                        }) { Text("Clean Transfer") }
                        OutlinedButton(onClick = {
                            val r = peripheral.runTransfer(sample, dropSeq = 2, duplicateSeq = 1, resumeMissing = true)
                            lastReport = r.summary
                            lastOk = r.result.ok
                        }) { Text("Drop + Dup Resume") }
                        OutlinedButton(onClick = {
                            val r = peripheral.runTransfer(sample, corruptSeq = 1)
                            lastReport = r.summary
                            lastOk = r.result.ok
                        }) { Text("Corrupt Byte (E402)") }
                    }
                    Text(
                        text = lastReport,
                        color = when (lastOk) {
                            true -> BbSafe
                            false -> BbDanger
                            null -> BbMuted
                        },
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }
        }
    }
}
