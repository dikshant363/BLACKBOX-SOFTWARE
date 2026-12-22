package com.blackbox.app

import com.blackbox.app.core.bluetooth.MockBlackboxDevice
import com.blackbox.app.core.common.ConnectionStatus
import com.blackbox.app.core.common.HardwareEdition
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MockBlackboxDeviceTest {
    @Test
    fun startsDisconnectedInStandardSimulatedMode() {
        val dev = MockBlackboxDevice()
        assertEquals(ConnectionStatus.DISCONNECTED, dev.snapshot.value.status)
        assertEquals(HardwareEdition.STANDARD, dev.snapshot.value.edition)
        assertFalse(dev.snapshot.value.edition.hasGps)
        assertTrue(dev.snapshot.value.isSimulated)
    }

    @Test
    fun recordOnlyWorksWhenConnected() {
        val dev = MockBlackboxDevice()
        dev.toggleRecording()
        assertFalse(dev.snapshot.value.isRecording)

        dev.connect()
        dev.toggleRecording()
        assertTrue(dev.snapshot.value.isRecording)

        dev.disconnect()
        assertFalse(dev.snapshot.value.isRecording)
    }

    @Test
    fun switchingToRealModeDisconnectsHonestly() {
        val dev = MockBlackboxDevice()
        dev.connect()
        dev.setRealModeEnabled(true)
        assertTrue(dev.isRealMode.value)
        assertEquals(ConnectionStatus.DISCONNECTED, dev.snapshot.value.status)
    }

    @Test
    fun switchingToGpsEditionEnablesGpsFlag() {
        val dev = MockBlackboxDevice()
        dev.setEdition(HardwareEdition.GPS)
        assertTrue(dev.snapshot.value.edition.hasGps)
    }

    @Test
    fun highlightOnlyIncrementsWhileRecording() {
        val dev = MockBlackboxDevice()
        dev.markHighlight()
        assertEquals(0, dev.snapshot.value.activeHighlights)

        dev.connect()
        dev.toggleRecording()
        dev.markHighlight()
        dev.markHighlight()
        assertEquals(2, dev.snapshot.value.activeHighlights)
    }
}
