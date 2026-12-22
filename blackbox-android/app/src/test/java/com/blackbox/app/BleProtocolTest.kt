package com.blackbox.app

import com.blackbox.app.core.bluetooth.BlackboxBleUuids
import com.blackbox.app.core.bluetooth.ChunkedTransferAssembler
import com.blackbox.app.core.bluetooth.MockBlePeripheral
import com.blackbox.app.core.bluetooth.ProtocolErrorCode
import com.blackbox.app.core.bluetooth.TransferChunk
import com.blackbox.app.core.bluetooth.isProtocolCompatible
import com.blackbox.app.core.bluetooth.sha256Hex
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BleProtocolTest {
    @Test
    fun allProvisionalUuidsParseAsValidHex() {
        assertEquals("0.1.0", BlackboxBleUuids.PROTOCOL_VERSION)
        val all = listOf(
            BlackboxBleUuids.SERVICE_CONTROL,
            BlackboxBleUuids.CHAR_DEVICE_INFO,
            BlackboxBleUuids.CHAR_DEVICE_STATE,
            BlackboxBleUuids.CHAR_BATTERY_SIG,
            BlackboxBleUuids.CHAR_STORAGE,
            BlackboxBleUuids.CHAR_CONTROL_CMD,
            BlackboxBleUuids.CHAR_SETTINGS,
            BlackboxBleUuids.CHAR_WIFI_SYNC_INFO,
        )
        assertEquals(all.size, all.toSet().size)
    }

    @Test
    fun checksMajorProtocolCompatibility() {
        assertTrue(isProtocolCompatible("0.1.0", "0.2.5"))
        assertFalse(isProtocolCompatible("0.1.0", "1.0.0"))
        assertFalse(isProtocolCompatible("invalid", "0.1.0"))
    }

    @Test
    fun cleanTransferVerifiesSha256() {
        val payload = "BLACKBOX_SAMPLE_AUDIO_PAYLOAD_1234567890".encodeToByteArray()
        val report = MockBlePeripheral(chunkSize = 10).runTransfer(payload)
        assertTrue(report.result.ok)
        assertEquals(ProtocolErrorCode.OK, report.result.error)
        assertArrayEquals(payload, report.result.bytes)
    }

    @Test
    fun ignoresDuplicateChunkAndResumesDroppedChunk() {
        val payload = "RESUMABLE_BLACKBOX_RECORDING_STREAM_2026!".encodeToByteArray()
        val report = MockBlePeripheral(chunkSize = 8).runTransfer(
            payload = payload,
            dropSeq = 2,
            duplicateSeq = 1,
            resumeMissing = true,
        )
        assertTrue(report.result.ok)
        assertEquals(listOf(2), report.resumedChunks)
        assertEquals(1, report.result.duplicatesIgnored)
        assertArrayEquals(payload, report.result.bytes)
    }

    @Test
    fun rejectsCorruptChunkWithE402ChecksumMismatch() {
        val payload = "INTEGRITY_CHECK_PROTECT_SOURCE_FILE".encodeToByteArray()
        val report = MockBlePeripheral(chunkSize = 8).runTransfer(
            payload = payload,
            corruptSeq = 1,
        )
        assertFalse(report.result.ok)
        assertEquals(ProtocolErrorCode.CHECKSUM_MISMATCH, report.result.error)
    }

    @Test
    fun rejectsOutOfBoundsSequenceSafely() {
        val assembler = ChunkedTransferAssembler(totalChunks = 2, expectedSha256 = sha256Hex(byteArrayOf(1)))
        assertFalse(assembler.accept(TransferChunk(seq = -1, data = byteArrayOf(1))))
        assertFalse(assembler.accept(TransferChunk(seq = 5, data = byteArrayOf(1))))
        assertEquals(listOf(0, 1), assembler.missingSequences())
    }
}
