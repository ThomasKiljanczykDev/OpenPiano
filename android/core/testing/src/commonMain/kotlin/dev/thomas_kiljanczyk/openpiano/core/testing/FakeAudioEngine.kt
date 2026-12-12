package dev.thomas_kiljanczyk.openpiano.core.testing

import dev.thomas_kiljanczyk.openpiano.core.audio.AudioEngine
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

sealed interface AudioEvent {
    data class NoteOn(
        val note: Int,
        val velocity: Int,
    ) : AudioEvent

    data class NoteOff(val note: Int) : AudioEvent

    data object AllNotesOff : AudioEvent
}

class FakeAudioEngine : AudioEngine {
    private val ready = MutableStateFlow(true)
    private val recorded = MutableStateFlow<List<AudioEvent>>(emptyList())

    override val isReady: StateFlow<Boolean> = ready.asStateFlow()

    val events: List<AudioEvent> get() = recorded.value

    var started: Boolean = false
        private set

    var reverbEnabled: Boolean = true
        private set

    fun setReady(value: Boolean) {
        ready.value = value
    }

    fun clear() {
        recorded.value = emptyList()
    }

    override fun start() {
        started = true
    }

    override fun stop() {
        started = false
    }

    override fun noteOn(note: Int, velocity: Int) {
        recorded.update { it + AudioEvent.NoteOn(note, velocity) }
    }

    override fun noteOff(note: Int) {
        recorded.update { it + AudioEvent.NoteOff(note) }
    }

    override fun allNotesOff() {
        recorded.update { it + AudioEvent.AllNotesOff }
    }

    override fun setReverbEnabled(enabled: Boolean) {
        reverbEnabled = enabled
    }
}
