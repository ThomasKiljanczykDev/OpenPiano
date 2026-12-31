package dev.thomas_kiljanczyk.openpiano.data

import dev.thomas_kiljanczyk.openpiano.core.common.di.ApplicationScope
import dev.thomas_kiljanczyk.openpiano.core.data.repository.UserPreferencesRepository
import dev.thomas_kiljanczyk.openpiano.core.midi.BluetoothMidiController
import dev.thomas_kiljanczyk.openpiano.core.midi.MidiOutputRouting
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

/** Applies the MIDI output settings and the process lifecycle to the outputs. */
@SingleIn(AppScope::class)
@Inject
class MidiOutputCoordinator(
    private val repository: UserPreferencesRepository,
    private val routing: MidiOutputRouting,
    private val bluetooth: BluetoothMidiController,
    @param:ApplicationScope private val scope: CoroutineScope,
) {
    @Volatile
    private var bluetoothEnabled = false

    fun start() {
        scope.launch {
            repository.keyboardSettings
                .map { it.midiOutputEnabled }
                .distinctUntilChanged()
                .collect(routing::setUsbEnabled)
        }
        scope.launch {
            repository.keyboardSettings
                .map { it.bluetoothMidiOutputEnabled }
                .distinctUntilChanged()
                .collect { enabled ->
                    bluetoothEnabled = enabled
                    if (enabled) bluetooth.start() else bluetooth.stop()
                }
        }
    }

    fun setForeground(foreground: Boolean) {
        bluetooth.setForeground(foreground)
        // The permission or a failure may have been resolved while in the background.
        if (foreground && bluetoothEnabled) bluetooth.start()
    }
}
