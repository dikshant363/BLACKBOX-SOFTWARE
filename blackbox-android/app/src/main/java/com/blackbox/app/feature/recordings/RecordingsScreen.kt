package com.blackbox.app.feature.recordings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.blackbox.app.core.common.RecordingItem
import com.blackbox.app.core.designsystem.BbMuted
import com.blackbox.app.core.designsystem.BbSafe
import com.blackbox.app.core.designsystem.BbSurface

@Composable
fun RecordingsScreen(
    recordings: List<RecordingItem>,
    onOpenRecording: (String) -> Unit,
) {
    var query by remember { mutableStateOf("") }
    var favOnly by remember { mutableStateOf(false) }
    var gpsOnly by remember { mutableStateOf(false) }

    val q = query.trim().lowercase()
    val filtered = recordings.filter { rec ->
        if (favOnly && !rec.isFavorite) return@filter false
        if (gpsOnly && rec.gpsSamples.isEmpty()) return@filter false
        if (q.isEmpty()) return@filter true
        rec.title.lowercase().contains(q) ||
            rec.transcript.any { it.text.lowercase().contains(q) } ||
            rec.highlights.any { it.label.lowercase().contains(q) }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            Text("Recording Library", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            Text("Searches titles, transcripts & highlights offline (simulated data; Room DB next).", color = BbMuted, style = MaterialTheme.typography.bodySmall)
        }
        item {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Search titles, transcripts, highlights…") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = !favOnly && !gpsOnly, onClick = { favOnly = false; gpsOnly = false }, label = { Text("All") })
                FilterChip(selected = favOnly, onClick = { favOnly = !favOnly }, label = { Text("Favorites") })
                FilterChip(selected = gpsOnly, onClick = { gpsOnly = !gpsOnly }, label = { Text("GPS") })
            }
        }
        items(filtered, key = { it.id }) { rec ->
            Card(
                colors = CardDefaults.cardColors(containerColor = BbSurface),
                modifier = Modifier.fillMaxWidth().clickable { onOpenRecording(rec.id) },
            ) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text((if (rec.isFavorite) "★ " else "") + rec.title, fontWeight = FontWeight.SemiBold)
                        if (rec.sha256Verified) Text("✓ SHA-256", color = BbSafe, style = MaterialTheme.typography.labelSmall)
                    }
                    Text("${rec.dateLabel} · ${rec.durationLabel} · ${rec.codec} · ${rec.sizeLabel}", color = BbMuted, style = MaterialTheme.typography.bodySmall)
                    Text("${rec.highlights.size} highlight(s) · ${rec.transcript.size} segment(s)", color = BbMuted, style = MaterialTheme.typography.labelSmall)
                }
            }
        }
    }
}
