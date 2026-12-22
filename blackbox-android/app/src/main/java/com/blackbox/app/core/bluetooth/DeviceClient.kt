package com.blackbox.app.core.bluetooth

import com.blackbox.app.core.common.ConnectionStatus
import com.blackbox.app.core.common.DeviceSnapshot
import com.blackbox.app.core.common.GpsSample
import com.blackbox.app.core.common.HardwareEdition
import com.blackbox.app.core.common.HighlightMark
import com.blackbox.app.core.common.RecordingItem
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/**
 * Hardware-independent contract so MockBlackboxDevice can later be swapped
 * for a real Android BLE GATT implementation without rewriting UI screens.
 *
 * NOTE: Provisional BLE UUIDs remain locked in docs/ble-protocol/ until Phase 6 approval.
 */
interface DeviceClient {
    val snapshot: StateFlow<DeviceSnapshot>
    val recordings: StateFlow<List<RecordingItem>>
    val isRealMode: StateFlow<Boolean>

    fun connect()
    fun disconnect()
    fun toggleRecording()
    fun setEdition(edition: HardwareEdition)
    fun setRealModeEnabled(enabled: Boolean)
}

/**
 * Mandatory offline simulator — ALWAYS flags isSimulated = true.
 * Never presents mock data as physical hardware measurements.
 */
class MockBlackboxDevice : DeviceClient {
    private val _snapshot = MutableStateFlow(DeviceSnapshot())
    override val snapshot: StateFlow<DeviceSnapshot> = _snapshot.asStateFlow()

    private val _isRealMode = MutableStateFlow(false)
    override val isRealMode: StateFlow<Boolean> = _isRealMode.asStateFlow()

    private val _recordings = MutableStateFlow(
        listOf(
            RecordingItem(
                id = "20261222_093000",
                title = "PCB Stackup Study Notes",
                dateLabel = "22 Dec · 09:30",
                durationLabel = "18:42",
                codec = "WAV 16k",
                sizeLabel = "35.9 MB",
                sha256Verified = true,
                highlights = listOf(
                    HighlightMark(145_000L, "L2 GND shield tip"),
                    HighlightMark(620_000L, "Keep RF antenna bare"),
                ),
            ),
            RecordingItem(
                id = "20261221_171500",
                title = "Outdoor Park Voice Memo",
                dateLabel = "21 Dec · 17:15",
                durationLabel = "06:10",
                codec = "Opus 32k",
                sizeLabel = "1.1 MB",
                sha256Verified = true,
                highlights = listOf(HighlightMark(90_000L, "Clip higher on collar")),
                gpsSamples = listOf(
                    GpsSample("17:15:30Z", true, 12.9716, 77.5946, 4.2f),
                    GpsSample("17:18:30Z", false, null, null, null),
                ),
            ),
        ),
    )
    override val recordings: StateFlow<List<RecordingItem>> = _recordings.asStateFlow()

    override fun connect() {
        _snapshot.update { it.copy(status = ConnectionStatus.CONNECTED, isSimulated = true) }
    }

    override fun disconnect() {
        _snapshot.update { it.copy(status = ConnectionStatus.DISCONNECTED, isRecording = false) }
    }

    override fun toggleRecording() {
        if (_snapshot.value.status != ConnectionStatus.CONNECTED) return
        _snapshot.update { it.copy(isRecording = !it.isRecording) }
    }

    override fun setEdition(edition: HardwareEdition) {
        _snapshot.update { it.copy(edition = edition) }
    }

    override fun setRealModeEnabled(enabled: Boolean) {
        _isRealMode.value = enabled
        if (enabled) {
            // Honest guard: Real BLE GATT is not implemented yet (Phase 6)!
            _snapshot.update { it.copy(status = ConnectionStatus.DISCONNECTED, isRecording = false) }
        }
    }
}
