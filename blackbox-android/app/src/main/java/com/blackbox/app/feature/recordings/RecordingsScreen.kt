package com.blackbox.app.feature.recordings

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
fun RecordingsScreen(recordings: List<RecordingItem>) {
    var query by remember { mutableStateOf("") }
    val filtered = recordings.filter { query.isBlank() || it.title.contains(query, ignoreCase = true) }

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            Text("Recording Library", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            Text("Simulated demo records — Room DB & Media3 player arrive in Phase 5.", color = BbMuted, style = MaterialTheme.typography.bodySmall)
        }
        item {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Search recordings…") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
        }
        items(filtered, key = { it.id }) { rec ->
            Card(colors = CardDefaults.cardColors(containerColor = BbSurface), modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(rec.title, fontWeight = FontWeight.SemiBold)
                        if (rec.sha256Verified) Text("✓ SHA-256", color = BbSafe, style = MaterialTheme.typography.labelSmall)
                    }
                    Text("${rec.dateLabel} · ${rec.durationLabel} · ${rec.codec} · ${rec.sizeLabel}", color = BbMuted, style = MaterialTheme.typography.bodySmall)
                    Text("${rec.highlights.size} highlight(s)", color = BbMuted, style = MaterialTheme.typography.labelSmall)
                }
            }
        }
    }
}
