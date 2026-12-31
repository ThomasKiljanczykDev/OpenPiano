package dev.thomas_kiljanczyk.openpiano.core.midi

import dev.thomas_kiljanczyk.openpiano.core.common.di.ApplicationScope
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.BindingContainer
import dev.zacsweers.metro.ContributesTo
import dev.zacsweers.metro.Provides
import dev.zacsweers.metro.SingleIn
import kotlinx.coroutines.CoroutineScope

@ContributesTo(AppScope::class)
@BindingContainer
object MidiProviders {

    @Provides
    @SingleIn(AppScope::class)
    fun providesMidiOutputPort(
        usb: UsbMidiOutputPort,
        bluetooth: BleMidiOutputPort,
        @ApplicationScope scope: CoroutineScope,
    ): MidiOutputPort = RoutingMidiOutputPort(usb, bluetooth, scope)
}
