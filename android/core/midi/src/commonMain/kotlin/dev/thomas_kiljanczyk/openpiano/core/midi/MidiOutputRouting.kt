package dev.thomas_kiljanczyk.openpiano.core.midi

import kotlinx.coroutines.flow.StateFlow

/** Which outputs the routing [MidiOutputPort] may use. */
interface MidiOutputRouting {
    val usbConnected: StateFlow<Boolean>

    /** A disabled USB output does not take priority over Bluetooth. */
    fun setUsbEnabled(enabled: Boolean)
}
