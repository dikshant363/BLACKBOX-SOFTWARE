package com.blackbox.app.feature.player

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.blackbox.app.core.common.AiPreviewMode
import com.blackbox.app.core.common.RecordingItem
import com.blackbox.app.core.designsystem.BbDanger
import com.blackbox.app.core.designsystem.BbMuted
import com.blackbox.app.core.designsystem.BbSafe
import com.blackbox.app.core.designsystem.BbSurface
import com.blackbox.app.core.designsystem.BbWarn

private enum class DetailTab(val label: String) {
    PLAY("Play"),
    TRANSCRIPT("Transcript"),
    SUMMARY("Summary"),
    GPS("GPS"),
}

private fun formatSec(sec: Int): String {
    val s = sec.coerceAtLeast(0)
    val m = s / 60
    val r = s % 60
    return "%02d:%02d".format(m, r)
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RecordingDetailScreen(
    recording: RecordingItem,
    aiMode: AiPreviewMode,
    onBack: () -> Unit,
    onToggleFavorite: () -> Unit,
    onRename: (String) -> Unit,
    onDeleteConfirm: () -> Unit,
    onAddHighlight: (Long, String) -> Unit,
) {
    var tab by remember { mutableStateOf(DetailTab.PLAY) }
    var positionSec by remember { mutableFloatStateOf(0f) }
    var speedIdx by remember { mutableIntStateOf(0) }
    var showRename by remember { mutableStateOf(false) }
    var renameDraft by remember(recording.title) { mutableStateOf(recording.title) }
    var showDelete by remember { mutableStateOf(false) }
    val speeds = listOf("1×", "1.5×", "2×")

    if (showRename) {
        AlertDialog(
            onDismissRequest = { showRename = false },
            title = { Text("Rename Recording") },
            text = {
                OutlinedTextField(
                    value = renameDraft,
                    onValueChange = { renameDraft = it },
                    singleLine = true,
                    label = { Text("Title") },
                )
            },
            confirmButton = {
                TextButton(onClick = { onRename(renameDraft); showRename = false }) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { showRename = false }) { Text("Cancel") }
            },
        )
    }

    if (showDelete) {
        AlertDialog(
            onDismissRequest = { showDelete = false },
            title = { Text("Delete Recording?") },
            text = { Text("Remove \"${recording.title}\" from the simulated local library? This cannot be undone.") },
            confirmButton = {
                TextButton(onClick = { showDelete = false; onDeleteConfirm() }) {
                    Text("Delete", color = BbDanger)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDelete = false }) { Text("Cancel") }
            },
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                    Column {
                        Text(recording.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text("${recording.dateLabel} · ${recording.codec} · ${recording.sizeLabel}", color = BbMuted, style = MaterialTheme.typography.bodySmall)
                    }
                }
                Row {
                    IconButton(onClick = onToggleFavorite) {
                        Icon(
                            if (recording.isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                            contentDescription = "Favorite",
                            tint = if (recording.isFavorite) BbWarn else BbMuted,
                        )
                    }
                    IconButton(onClick = { showRename = true }) {
                        Icon(Icons.Default.Edit, contentDescription = "Rename")
                    }
                    IconButton(onClick = { showDelete = true }) {
                        Icon(Icons.Default.Delete, contentDescription = "Delete", tint = BbDanger)
                    }
                }
            }
        }

        item {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                DetailTab.entries.forEach { t ->
                    FilterChip(selected = tab == t, onClick = { tab = t }, label = { Text(t.label) })
                }
            }
        }

        when (tab) {
            DetailTab.PLAY -> {
                item {
                    Card(colors = CardDefaults.cardColors(containerColor = BbSurface), modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Simulated Playback Scrubber", style = MaterialTheme.typography.labelSmall, color = BbWarn)
                            Slider(
                                value = positionSec,
                                onValueChange = { positionSec = it },
                                valueRange = 0f..recording.durationSec.coerceAtLeast(1).toFloat(),
                            )
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(formatSec(positionSec.toInt()), style = MaterialTheme.typography.bodySmall)
                                Text(recording.durationLabel, style = MaterialTheme.typography.bodySmall, color = BbMuted)
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(onClick = { speedIdx = (speedIdx + 1) % speeds.size }) {
                                    Text("Speed ${speeds[speedIdx]}")
                                }
                                Button(onClick = {
                                    val ms = positionSec.toLong() * 1000L
                                    onAddHighlight(ms, "Marked @ ${formatSec(positionSec.toInt())}")
                                }) {
                                    Text("+ Highlight")
                                }
                            }
                        }
                    }
                }
                item {
                    Card(colors = CardDefaults.cardColors(containerColor = BbSurface), modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("Highlights (tap to jump)", fontWeight = FontWeight.SemiBold)
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                recording.highlights.forEach { h ->
                                    AssistChip(
                                        onClick = { positionSec = (h.offsetMs / 1000f).coerceAtMost(recording.durationSec.toFloat()) },
                                        label = { Text("★ ${formatSec((h.offsetMs / 1000L).toInt())} · ${h.label}") },
                                    )
                                }
                            }
                        }
                    }
                }
            }

            DetailTab.TRANSCRIPT -> {
                items(recording.transcript) { seg ->
                    Card(
                        colors = CardDefaults.cardColors(containerColor = BbSurface),
                        modifier = Modifier.fillMaxWidth().clickable {
                            positionSec = seg.offsetSec.toFloat()
                            tab = DetailTab.PLAY
                        },
                    ) {
                        Column(Modifier.padding(12.dp)) {
                            Text(formatSec(seg.offsetSec), color = BbSafe, style = MaterialTheme.typography.labelSmall)
                            Spacer(Modifier.height(2.dp))
                            Text(seg.text, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            }

            DetailTab.SUMMARY -> {
                item {
                    Card(colors = CardDefaults.cardColors(containerColor = BbSurface), modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (aiMode == AiPreviewMode.NOT_CONFIGURED || recording.summary == null) {
                                Text("NOT CONFIGURED", color = BbWarn, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                                Text("No local or cloud AI summary engine is configured. Zero audio has left this phone.")
                                Text("Enable 'Simulated Demo Preview' in Settings to preview the layout honestly.", color = BbMuted, style = MaterialTheme.typography.bodySmall)
                            } else {
                                Text("SIMULATED DEMO SUMMARY (NOT REAL AI)", color = BbWarn, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                                Text(recording.summary.overview, style = MaterialTheme.typography.bodyMedium)
                                Text("Key Points", fontWeight = FontWeight.SemiBold)
                                recording.summary.keyPoints.forEach { Text("• $it", style = MaterialTheme.typography.bodySmall, color = BbMuted) }
                                Text("Action Items", fontWeight = FontWeight.SemiBold)
                                recording.summary.actionItems.forEach { Text("☐ $it", style = MaterialTheme.typography.bodySmall, color = BbMuted) }
                            }
                        }
                    }
                }
            }

            DetailTab.GPS -> {
                if (recording.gpsSamples.isEmpty()) {
                    item {
                        Card(colors = CardDefaults.cardColors(containerColor = BbSurface), modifier = Modifier.fillMaxWidth()) {
                            Text(
                                "No GPS track attached to this recording (Standard Edition or GPS switched OFF).",
                                color = BbMuted,
                                modifier = Modifier.padding(16.dp),
                            )
                        }
                    }
                } else {
                    items(recording.gpsSamples) { g ->
                        Card(colors = CardDefaults.cardColors(containerColor = BbSurface), modifier = Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(12.dp)) {
                                Text(
                                    text = if (g.fix) "● FIX · ${g.timestampUtc}" else "○ NO FIX · ${g.timestampUtc}",
                                    color = if (g.fix) BbSafe else BbWarn,
                                    fontWeight = FontWeight.SemiBold,
                                    style = MaterialTheme.typography.bodySmall,
                                )
                                Text(
                                    text = if (g.fix) "${g.latitude}, ${g.longitude} (±${g.accuracyMeters} m)"
                                    else "Honest gap: indoors / concrete roof blocked sky signal.",
                                    color = BbMuted,
                                    style = MaterialTheme.typography.bodySmall,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
