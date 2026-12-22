package com.blackbox.app.core.bluetooth

import com.blackbox.app.core.common.ConnectionStatus
import com.blackbox.app.core.common.DeviceSnapshot
import com.blackbox.app.core.common.HardwareEdition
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
    val isRealMode: StateFlow<Boolean>

    fun connect()
    fun disconnect()
    fun toggleRecording()
    fun markHighlight()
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

    override fun connect() {
        _snapshot.update { it.copy(status = ConnectionStatus.CONNECTED, isSimulated = true) }
    }

    override fun disconnect() {
        _snapshot.update { it.copy(status = ConnectionStatus.DISCONNECTED, isRecording = false, activeHighlights = 0) }
    }

    override fun toggleRecording() {
        if (_snapshot.value.status != ConnectionStatus.CONNECTED) return
        _snapshot.update {
            val nextRec = !it.isRecording
            it.copy(isRecording = nextRec, activeHighlights = if (nextRec) 0 else it.activeHighlights)
        }
    }

    override fun markHighlight() {
        if (!_snapshot.value.isRecording) return
        _snapshot.update { it.copy(activeHighlights = it.activeHighlights + 1) }
    }

    override fun setEdition(edition: HardwareEdition) {
        _snapshot.update { it.copy(edition = edition) }
    }

    override fun setRealModeEnabled(enabled: Boolean) {
        _isRealMode.value = enabled
        if (enabled) {
            _snapshot.update { it.copy(status = ConnectionStatus.DISCONNECTED, isRecording = false, activeHighlights = 0) }
        }
    }
}
