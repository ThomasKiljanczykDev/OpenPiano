package dev.thomas_kiljanczyk.openpiano.core.midi

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

private class RecordingPort : MidiOutputPort {
    override val isConnected = MutableStateFlow(false)
    val events = mutableListOf<String>()

    override fun noteOn(note: Int, velocity: Int) {
        events += "on $note"
    }

    override fun noteOff(note: Int) {
        events += "off $note"
    }

    override fun allNotesOff() {
        events += "all off"
    }
}

@OptIn(ExperimentalCoroutinesApi::class)
class RoutingMidiOutputPortTest {
    private val usb = RecordingPort()
    private val bluetooth = RecordingPort()

    @Test
    fun `notes go to the fallback until the primary connects`() = runTest(UnconfinedTestDispatcher()) {
        val router = RoutingMidiOutputPort(usb, bluetooth, backgroundScope)

        router.noteOn(60, 100)
        usb.isConnected.value = true
        router.noteOn(62, 100)
        router.noteOff(60)
        router.noteOff(62)

        assertEquals(listOf("on 60", "all off", "off 60"), bluetooth.events)
        assertEquals(listOf("on 62", "off 62"), usb.events)
    }

    @Test
    fun `a disabled primary releases its notes and yields to the fallback`() =
        runTest(UnconfinedTestDispatcher()) {
            val router = RoutingMidiOutputPort(usb, bluetooth, backgroundScope)
            usb.isConnected.value = true
            usb.events.clear()

            router.setUsbEnabled(false)
            router.noteOn(60, 100)

            assertEquals(listOf("all off"), usb.events)
            assertEquals("on 60", bluetooth.events.last())
        }

    @Test
    fun `either port connected counts as connected`() = runTest(UnconfinedTestDispatcher()) {
        val router = RoutingMidiOutputPort(usb, bluetooth, backgroundScope)

        bluetooth.isConnected.value = true

        assertEquals(true, router.isConnected.value)
    }
}
