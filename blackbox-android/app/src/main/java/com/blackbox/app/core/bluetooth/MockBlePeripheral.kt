package com.blackbox.app.core.bluetooth

/**
 * Virtual BLE peripheral harness for verifying chunked transfer, duplicate
 * safety, interrupted resume, and SHA-256 mismatch rejection WITHOUT real hardware.
 */
class MockBlePeripheral(
    private val chunkSize: Int = 16,
) {
    data class SimulationReport(
        val summary: String,
        val result: TransferResult,
        val resumedChunks: List<Int>,
    )

    fun runTransfer(
        payload: ByteArray,
        dropSeq: Int? = null,
        duplicateSeq: Int? = null,
        corruptSeq: Int? = null,
        resumeMissing: Boolean = true,
    ): SimulationReport {
        val expectedHash = sha256Hex(payload)
        val rawChunks = payload.toList().chunked(chunkSize).mapIndexed { i, bytes ->
            TransferChunk(i, bytes.toByteArray())
        }
        val assembler = ChunkedTransferAssembler(
            totalChunks = rawChunks.size,
            expectedSha256 = expectedHash,
        )

        for (c in rawChunks) {
            if (dropSeq == c.seq) continue
            val txData = if (corruptSeq == c.seq && c.data.isNotEmpty()) {
                c.data.copyOf().also { it[0] = (it[0].toInt() xor 0xFF).toByte() }
            } else {
                c.data
            }
            assembler.accept(TransferChunk(c.seq, txData))
            if (duplicateSeq == c.seq) {
                assembler.accept(TransferChunk(c.seq, txData))
            }
        }

        val resumed = if (resumeMissing) assembler.missingSequences() else emptyList()
        if (resumeMissing) {
            for (seq in resumed) {
                assembler.accept(rawChunks[seq])
            }
        }

        val res = assembler.finalizeTransfer()
        val label = when {
            res.ok && resumed.isNotEmpty() -> "PASS (resumed ${resumed.size} dropped chunk, ignored ${res.duplicatesIgnored} dup, SHA-256 OK)"
            res.ok -> "PASS (SHA-256 verified, ignored ${res.duplicatesIgnored} dup)"
            else -> "BLOCKED/FAIL: ${res.error.code} — ${res.error.message}"
        }
        return SimulationReport(label, res, resumed)
    }
}
