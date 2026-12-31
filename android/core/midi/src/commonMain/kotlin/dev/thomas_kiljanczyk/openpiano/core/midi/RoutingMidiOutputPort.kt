package dev.thomas_kiljanczyk.openpiano.core.midi

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn

private const val NOTE_COUNT = 128

/**
 * Sends to [primary] while it is connected and to [fallback] otherwise.
 * A note-off goes to the port that received the note-on. Call notes from one thread.
 */
internal class RoutingMidiOutputPort(
    private val primary: MidiOutputPort,
    private val fallback: MidiOutputPort,
    scope: CoroutineScope,
) : MidiOutputPort {

    private val owners = arrayOfNulls<MidiOutputPort>(NOTE_COUNT)

    override val isConnected: StateFlow<Boolean> =
        combine(primary.isConnected, fallback.isConnected) { a, b -> a || b }
            .stateIn(
                scope,
                SharingStarted.Eagerly,
                primary.isConnected.value || fallback.isConnected.value,
            )

    init {
        // Notes held on the fallback get their note-off now, not when the key is lifted.
        primary.isConnected
            .onEach { connected -> if (connected) fallback.allNotesOff() }
            .launchIn(scope)
    }

    override fun noteOn(note: Int, velocity: Int) {
        val port = if (primary.isConnected.value) primary else fallback
        owners[note] = port
        port.noteOn(note, velocity)
    }

    override fun noteOff(note: Int) {
        val port = owners[note] ?: return
        owners[note] = null
        port.noteOff(note)
    }

    override fun allNotesOff() {
        owners.fill(null)
        primary.allNotesOff()
        fallback.allNotesOff()
    }
}
