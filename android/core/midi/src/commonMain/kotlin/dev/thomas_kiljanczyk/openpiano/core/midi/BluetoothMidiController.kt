package dev.thomas_kiljanczyk.openpiano.core.midi

import kotlinx.coroutines.flow.StateFlow

enum class BluetoothMidiState {
    OFF,
    BLUETOOTH_OFF,
    PERMISSION_REQUIRED,
    UNSUPPORTED,
    FAILED,
    WAITING,
    CONNECTED,
}

/** Lifecycle of the Bluetooth LE MIDI peripheral that a host computer connects to. */
interface BluetoothMidiController {
    val state: StateFlow<BluetoothMidiState>

    /** Also retries after a permission grant or a failure. */
    fun start()

    fun stop()

    /** Advertising runs only in the foreground. An existing connection stays open. */
    fun setForeground(foreground: Boolean)
}
