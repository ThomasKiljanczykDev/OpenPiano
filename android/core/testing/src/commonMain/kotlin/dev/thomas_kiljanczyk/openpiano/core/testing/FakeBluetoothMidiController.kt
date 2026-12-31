package dev.thomas_kiljanczyk.openpiano.core.testing

import dev.thomas_kiljanczyk.openpiano.core.midi.BluetoothMidiController
import dev.thomas_kiljanczyk.openpiano.core.midi.BluetoothMidiState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class FakeBluetoothMidiController : BluetoothMidiController {
    private val mutableState = MutableStateFlow(BluetoothMidiState.OFF)

    override val state: StateFlow<BluetoothMidiState> = mutableState.asStateFlow()

    fun setState(value: BluetoothMidiState) {
        mutableState.value = value
    }

    override fun start() = setState(BluetoothMidiState.WAITING)

    override fun stop() = setState(BluetoothMidiState.OFF)

    override fun setForeground(foreground: Boolean) = Unit
}
