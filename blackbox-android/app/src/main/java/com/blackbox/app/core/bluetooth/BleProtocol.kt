package com.blackbox.app.core.bluetooth

import java.security.MessageDigest
import java.util.UUID

/**
 * PROVISIONAL BLE UUIDs matching docs/ble-protocol/BLACKBOX_BLE_PROTOCOL.md (v0.1.0-PROVISIONAL).
 * DO NOT treat as final hardware UUIDs until ESP32 firmware & app specs are jointly locked!
 */
object BlackboxBleUuids {
    const val PROTOCOL_VERSION = "0.1.0"

    val SERVICE_CONTROL: UUID = UUID.fromString("bb000001-5a1e-4c2b-9e10-b1ac4b0c0000")
    val CHAR_DEVICE_INFO: UUID = UUID.fromString("bb000001-5a1e-4c2b-9e10-b1ac4b0c0001")
    val CHAR_DEVICE_STATE: UUID = UUID.fromString("bb000001-5a1e-4c2b-9e10-b1ac4b0c0002")
    val CHAR_BATTERY_SIG: UUID = UUID.fromString("00002a19-0000-1000-8000-00805f9b34fb")
    val CHAR_STORAGE: UUID = UUID.fromString("bb000001-5a1e-4c2b-9e10-b1ac4b0c0004")
    val CHAR_CONTROL_CMD: UUID = UUID.fromString("bb000001-5a1e-4c2b-9e10-b1ac4b0c0005")
    val CHAR_SETTINGS: UUID = UUID.fromString("bb000001-5a1e-4c2b-9e10-b1ac4b0c0006")
    val CHAR_WIFI_SYNC_INFO: UUID = UUID.fromString("bb000001-5a1e-4c2b-9e10-b1ac4b0c0007")
}

enum class ProtocolErrorCode(val code: String, val message: String) {
    OK("E000", "OK"),
    SD_MISSING("E101", "No microSD card detected"),
    SD_FULL("E102", "Storage full — sync & free space"),
    SD_WRITE_FAIL("E103", "Card write error / brownout"),
    MIC_INIT_FAIL("E201", "Microphone self-test failed"),
    LOW_BATTERY("E301", "Voltage below safe cutoff — auto-finalized"),
    WIFI_TIMEOUT("E401", "Sync hotspot timed out (120 s)"),
    CHECKSUM_MISMATCH("E402", "SHA-256 mismatch — source NOT deleted!"),
    GPS_NO_FIX("E501", "GNSS enabled, no sky lock yet"),
    PROTO_MISMATCH("E901", "Firmware/app protocol major version mismatch"),
}

fun isProtocolCompatible(appVersion: String, firmwareVersion: String): Boolean {
    val appMajor = appVersion.substringBefore(".").toIntOrNull() ?: return false
    val fwMajor = firmwareVersion.substringBefore(".").toIntOrNull() ?: return false
    return appMajor == fwMajor
}

fun sha256Hex(bytes: ByteArray): String {
    val digest = MessageDigest.getInstance("SHA-256").digest(bytes)
    return digest.joinToString("") { "%02x".format(it) }
}

data class TransferChunk(
    val seq: Int,
    val data: ByteArray,
)

data class TransferResult(
    val ok: Boolean,
    val error: ProtocolErrorCode,
    val bytes: ByteArray? = null,
    val actualSha256: String? = null,
    val duplicatesIgnored: Int = 0,
    val missingSequences: List<Int> = emptyList(),
)

/**
 * Deterministic chunk assembler with:
 * - Out-of-order placement by `seq`
 * - Duplicate chunk deduplication
 * - Missing-chunk resume list
 * - Final SHA-256 integrity gate (E402 on mismatch!)
 */
class ChunkedTransferAssembler(
    val totalChunks: Int,
    val expectedSha256: String,
) {
    private val chunks = mutableMapOf<Int, ByteArray>()
    var duplicatesIgnored: Int = 0
        private set

    fun accept(chunk: TransferChunk): Boolean {
        if (chunk.seq < 0 || chunk.seq >= totalChunks) return false
        if (chunks.containsKey(chunk.seq)) {
            duplicatesIgnored++
            return false
        }
        chunks[chunk.seq] = chunk.data.copyOf()
        return true
    }

    fun missingSequences(): List<Int> = (0 until totalChunks).filter { !chunks.containsKey(it) }

    fun finalizeTransfer(): TransferResult {
        val missing = missingSequences()
        if (missing.isNotEmpty()) {
            return TransferResult(
                ok = false,
                error = ProtocolErrorCode.WIFI_TIMEOUT,
                duplicatesIgnored = duplicatesIgnored,
                missingSequences = missing,
            )
        }
        val totalLen = (0 until totalChunks).sumOf { chunks[it]?.size ?: 0 }
        val merged = ByteArray(totalLen)
        var pos = 0
        for (i in 0 until totalChunks) {
            val part = chunks[i] ?: continue
            part.copyInto(merged, destinationOffset = pos)
            pos += part.size
        }
        val actual = sha256Hex(merged)
        return if (actual.equals(expectedSha256, ignoreCase = true)) {
            TransferResult(
                ok = true,
                error = ProtocolErrorCode.OK,
                bytes = merged,
                actualSha256 = actual,
                duplicatesIgnored = duplicatesIgnored,
            )
        } else {
            TransferResult(
                ok = false,
                error = ProtocolErrorCode.CHECKSUM_MISMATCH,
                actualSha256 = actual,
                duplicatesIgnored = duplicatesIgnored,
            )
        }
    }
}
