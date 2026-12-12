package dev.thomas_kiljanczyk.openpiano.core.testing

import dev.thomas_kiljanczyk.openpiano.core.midi.MidiOutputPort
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

sealed interface MidiOutputEvent {
    data class NoteOn(
        val note: Int,
        val velocity: Int,
    ) : MidiOutputEvent

    data class NoteOff(val note: Int) : MidiOutputEvent

    data object AllNotesOff : MidiOutputEvent
}

class FakeMidiOutputPort : MidiOutputPort {
    private val connected = MutableStateFlow(false)
    private val recorded = MutableStateFlow<List<MidiOutputEvent>>(emptyList())

    override val isConnected: StateFlow<Boolean> = connected.asStateFlow()

    val events: List<MidiOutputEvent> get() = recorded.value

    fun setConnected(value: Boolean) {
        connected.value = value
    }

    fun clear() {
        recorded.value = emptyList()
    }

    override fun noteOn(note: Int, velocity: Int) {
        recorded.update { it + MidiOutputEvent.NoteOn(note, velocity) }
    }

    override fun noteOff(note: Int) {
        recorded.update { it + MidiOutputEvent.NoteOff(note) }
    }

    override fun allNotesOff() {
        recorded.update { it + MidiOutputEvent.AllNotesOff }
    }
}
