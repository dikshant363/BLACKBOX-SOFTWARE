package com.blackbox.app.feature.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.blackbox.app.core.common.AiPreviewMode
import com.blackbox.app.core.common.DeviceSnapshot
import com.blackbox.app.core.designsystem.BbMuted
import com.blackbox.app.core.designsystem.BbSurface
import com.blackbox.app.core.designsystem.BbWarn

@Composable
fun SettingsScreen(
    snapshot: DeviceSnapshot,
    realModeEnabled: Boolean,
    aiMode: AiPreviewMode,
    onRealModeToggle: (Boolean) -> Unit,
    onAiModeChange: (AiPreviewMode) -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text("Settings & Privacy", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)

        Card(colors = CardDefaults.cardColors(containerColor = BbSurface), modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text("Developer: Real BLE Device Mode", fontWeight = FontWeight.SemiBold)
                    Text(
                        if (realModeEnabled) "Real BLE GATT is NOT implemented yet (Phase 6)."
                        else "Using MockBlackboxDevice (safe offline development).",
                        color = if (realModeEnabled) BbWarn else BbMuted,
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
                Switch(checked = realModeEnabled, onCheckedChange = onRealModeToggle)
            }
        }

        Card(colors = CardDefaults.cardColors(containerColor = BbSurface), modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("AI Summary Display Mode", fontWeight = FontWeight.SemiBold)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AiPreviewMode.entries.forEach { m ->
                        FilterChip(
                            selected = aiMode == m,
                            onClick = { onAiModeChange(m) },
                            label = { Text(m.label) },
                        )
                    }
                }
                Text(
                    "Honesty default is 'Not Configured'. Zero audio leaves this device.",
                    color = BbMuted,
                    style = MaterialTheme.typography.bodySmall,
                )
            }
        }

        if (snapshot.edition.hasGps) {
            Card(colors = CardDefaults.cardColors(containerColor = BbSurface), modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("GPS Sampling Interval (GPS Edition Only)", fontWeight = FontWeight.SemiBold)
                    Text("Default: every 30 s (switchable OFF to conserve battery). Hidden on Standard Edition.", color = BbMuted, style = MaterialTheme.typography.bodySmall)
                }
            }
        }

        Card(colors = CardDefaults.cardColors(containerColor = BbSurface), modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Privacy Defaults", fontWeight = FontWeight.SemiBold)
                Text("• Zero silent phone microphone recording\n• Zero undisclosed audio uploads\n• Local backups disabled (allowBackup=false)", color = BbMuted, style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}
