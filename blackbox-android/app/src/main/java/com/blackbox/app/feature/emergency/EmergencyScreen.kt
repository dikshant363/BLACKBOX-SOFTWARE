package com.blackbox.app.feature.emergency

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.blackbox.app.core.common.EmergencyEvent
import com.blackbox.app.core.designsystem.BbMuted
import com.blackbox.app.core.designsystem.BbSurface
import com.blackbox.app.core.designsystem.BbWarn

@Composable
fun EmergencyScreen(
    events: List<EmergencyEvent>,
    onBack: () -> Unit,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Text("Emergency Event History", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            Card(colors = CardDefaults.cardColors(containerColor = BbSurface), modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("NO REAL SOS INTEGRATION", color = BbWarn, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                    Text(
                        "BLACKBOX wearable has no cellular modem. No emergency SMS, call, or alert is sent from this app unless a verified integration is built and confirmed.",
                        color = BbMuted,
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }
        }
        items(events, key = { it.id }) { ev ->
            Card(colors = CardDefaults.cardColors(containerColor = BbSurface), modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text("${ev.id} · ${ev.typeLabel}", fontWeight = FontWeight.SemiBold)
                    Text(ev.timestampLabel, color = BbMuted, style = MaterialTheme.typography.bodySmall)
                    Text(ev.deliveredStatus, color = BbWarn, style = MaterialTheme.typography.labelSmall)
                }
            }
        }
        item {
            OutlinedButton(onClick = onBack) { Text("Back") }
        }
    }
}
