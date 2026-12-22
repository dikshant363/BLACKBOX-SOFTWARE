package com.blackbox.app.core.database

import com.blackbox.app.core.common.EmergencyEvent
import com.blackbox.app.core.common.GpsSample
import com.blackbox.app.core.common.HighlightMark
import com.blackbox.app.core.common.RecordingItem
import com.blackbox.app.core.common.RecordingSummary
import com.blackbox.app.core.common.TranscriptSegment
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/**
 * Persistence contract so Room SQLite can replace InMemoryRecordingRepository
 * cleanly later without changing any Compose screen.
 */
interface RecordingRepository {
    val recordings: StateFlow<List<RecordingItem>>
    val emergencyEvents: StateFlow<List<EmergencyEvent>>

    fun findById(id: String): RecordingItem?
    fun toggleFavorite(id: String)
    fun rename(id: String, newTitle: String)
    fun delete(id: String)
    fun addHighlight(id: String, offsetMs: Long, label: String)
    fun search(query: String, favoritesOnly: Boolean = false, gpsOnly: Boolean = false): List<RecordingItem>
}

class InMemoryRecordingRepository : RecordingRepository {
    private val _recordings = MutableStateFlow(seedRecordings())
    override val recordings: StateFlow<List<RecordingItem>> = _recordings.asStateFlow()

    private val _emergencyEvents = MutableStateFlow(
        listOf(
            EmergencyEvent(
                id = "EMG-SIM-001",
                timestampLabel = "21 Dec · 17:19",
                typeLabel = "Simulated SOS button test",
                deliveredStatus = "NOT SENT — No SMS/cellular integration",
                isSimulated = true,
            ),
        ),
    )
    override val emergencyEvents: StateFlow<List<EmergencyEvent>> = _emergencyEvents.asStateFlow()

    override fun findById(id: String): RecordingItem? = _recordings.value.firstOrNull { it.id == id }

    override fun toggleFavorite(id: String) {
        _recordings.update { list ->
            list.map { if (it.id == id) it.copy(isFavorite = !it.isFavorite) else it }
        }
    }

    override fun rename(id: String, newTitle: String) {
        val clean = newTitle.trim()
        if (clean.isEmpty()) return
        _recordings.update { list ->
            list.map { if (it.id == id) it.copy(title = clean) else it }
        }
    }

    override fun delete(id: String) {
        _recordings.update { list -> list.filterNot { it.id == id } }
    }

    override fun addHighlight(id: String, offsetMs: Long, label: String) {
        val clean = label.trim().ifEmpty { "Important moment" }
        _recordings.update { list ->
            list.map { rec ->
                if (rec.id == id) rec.copy(highlights = rec.highlights + HighlightMark(offsetMs, clean))
                else rec
            }
        }
    }

    override fun search(query: String, favoritesOnly: Boolean, gpsOnly: Boolean): List<RecordingItem> {
        val q = query.trim().lowercase()
        return _recordings.value.filter { rec ->
            if (favoritesOnly && !rec.isFavorite) return@filter false
            if (gpsOnly && rec.gpsSamples.isEmpty()) return@filter false
            if (q.isEmpty()) return@filter true
            rec.title.lowercase().contains(q) ||
                rec.transcript.any { it.text.lowercase().contains(q) } ||
                rec.highlights.any { it.label.lowercase().contains(q) }
        }
    }

    companion object {
        fun seedRecordings(): List<RecordingItem> = listOf(
            RecordingItem(
                id = "20261222_093000",
                title = "PCB Stackup Study Notes",
                dateLabel = "22 Dec · 09:30",
                durationSec = 1122,
                durationLabel = "18:42",
                codec = "WAV 16k",
                sizeLabel = "35.9 MB",
                sha256Verified = true,
                isFavorite = true,
                highlights = listOf(
                    HighlightMark(145_000L, "L2 GND shield tip"),
                    HighlightMark(620_000L, "Keep RF antenna bare"),
                ),
                transcript = listOf(
                    TranscriptSegment(0, "Quick recap of why a four-layer PCB beats two layers for audio wearables."),
                    TranscriptSegment(145, "Layer 2 is a solid ground plane shielding microphone traces from Wi-Fi spikes."),
                    TranscriptSegment(620, "Always keep the ESP32-S3 antenna keepout zone completely free of copper."),
                ),
                summary = RecordingSummary(
                    overview = "Key reminders on 4-layer stackup, shielding, and RF keepout clearance for Phase 7.",
                    keyPoints = listOf(
                        "Use L2 as a solid 0 V GND plane",
                        "Keep 2.4 GHz antenna keepout bare on all 4 layers",
                        "Place decoupling caps right next to ESP32 pins",
                    ),
                    actionItems = listOf(
                        "Verify ICS-43434 stock status live",
                        "Download official ESP32-S3-MINI-1 datasheet",
                    ),
                    isSimulated = true,
                ),
            ),
            RecordingItem(
                id = "20261221_171500",
                title = "Outdoor Park Voice Memo",
                dateLabel = "21 Dec · 17:15",
                durationSec = 370,
                durationLabel = "06:10",
                codec = "Opus 32k",
                sizeLabel = "1.1 MB",
                sha256Verified = true,
                highlights = listOf(HighlightMark(90_000L, "Clip higher on collar")),
                transcript = listOf(
                    TranscriptSegment(0, "Testing microphone placement outdoors in light breeze near the park gate."),
                    TranscriptSegment(90, "Clothing rustle dropped noticeably when I moved the clip higher on my collar."),
                    TranscriptSegment(240, "Walking under the concrete footbridge caused GPS to lose fix briefly."),
                ),
                summary = RecordingSummary(
                    overview = "Wind and collar-rustle memo with outdoor GNSS sky-visibility check.",
                    keyPoints = listOf(
                        "Higher collar mount reduced fabric thump",
                        "Concrete bridge caused brief NO FIX gap",
                        "Opus 32k kept file tiny at 1.1 MB",
                    ),
                    actionItems = listOf("Test foam windscreen in Phase 9"),
                    isSimulated = true,
                ),
                gpsSamples = listOf(
                    GpsSample("17:15:30Z", true, 12.9716, 77.5946, 4.2f),
                    GpsSample("17:18:30Z", false, null, null, null),
                    GpsSample("17:20:00Z", true, 12.9724, 77.5951, 5.8f),
                ),
            ),
        )
    }
}
