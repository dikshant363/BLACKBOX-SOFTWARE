package com.blackbox.app.core.common

enum class HardwareEdition(val label: String, val hasGps: Boolean) {
    STANDARD("Standard Edition", hasGps = false),
    GPS("GPS Edition", hasGps = true),
}

enum class ConnectionStatus(val label: String) {
    DISCONNECTED("Disconnected"),
    CONNECTING("Connecting…"),
    CONNECTED("Connected (Simulated BLE)"),
    SYNCING("Syncing (Simulated Wi-Fi)"),
}

data class DeviceSnapshot(
    val deviceName: String = "BLACKBOX-PIN-SIM",
    val edition: HardwareEdition = HardwareEdition.STANDARD,
    val status: ConnectionStatus = ConnectionStatus.DISCONNECTED,
    val batteryPercent: Int = 78,
    val batteryMillivolts: Int = 3940,
    val storageFreeMb: Int = 28_400,
    val storageTotalMb: Int = 32_000,
    val firmwareVersion: String = "0.1.0-sim",
    val isRecording: Boolean = false,
    val isSimulated: Boolean = true,
)

data class HighlightMark(
    val offsetMs: Long,
    val label: String,
)

data class GpsSample(
    val timestampUtc: String,
    val fix: Boolean,
    val latitude: Double?,
    val longitude: Double?,
    val accuracyMeters: Float?,
)

data class RecordingItem(
    val id: String,
    val title: String,
    val dateLabel: String,
    val durationLabel: String,
    val codec: String,
    val sizeLabel: String,
    val sha256Verified: Boolean,
    val highlights: List<HighlightMark> = emptyList(),
    val gpsSamples: List<GpsSample> = emptyList(),
    val isSimulated: Boolean = true,
)
