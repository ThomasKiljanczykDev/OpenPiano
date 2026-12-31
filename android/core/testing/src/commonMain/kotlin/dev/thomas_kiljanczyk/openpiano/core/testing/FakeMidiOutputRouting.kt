package dev.thomas_kiljanczyk.openpiano.core.testing

import dev.thomas_kiljanczyk.openpiano.core.midi.MidiOutputRouting
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class FakeMidiOutputRouting : MidiOutputRouting {
    private val connected = MutableStateFlow(false)

    override val usbConnected: StateFlow<Boolean> = connected.asStateFlow()

    fun setUsbConnected(value: Boolean) {
        connected.value = value
    }

    override fun setUsbEnabled(enabled: Boolean) = Unit
}
