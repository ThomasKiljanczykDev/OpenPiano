package dev.thomas_kiljanczyk.openpiano.di

import android.content.Context
import dev.thomas_kiljanczyk.openpiano.core.analytics.AnalyticsHelper
import dev.thomas_kiljanczyk.openpiano.core.audio.AudioEngine
import dev.thomas_kiljanczyk.openpiano.data.LocaleManagerImpl
import dev.thomas_kiljanczyk.openpiano.data.MidiOutputCoordinator
import dev.thomas_kiljanczyk.openpiano.data.ThemeManager
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.DependencyGraph
import dev.zacsweers.metro.Provides
import dev.zacsweers.metrox.viewmodel.ViewModelGraph

/** Bindings that `OpenPianoApplication` and `MainActivity` read. Test graphs implement it too. */
interface OpenPianoGraph : ViewModelGraph {
    val localeManager: LocaleManagerImpl
    val themeManager: ThemeManager
    val analyticsHelper: AnalyticsHelper
    val audioEngine: AudioEngine
    val midiOutputCoordinator: MidiOutputCoordinator
}

@DependencyGraph(AppScope::class)
interface AppGraph : OpenPianoGraph {

    @DependencyGraph.Factory
    fun interface Factory {
        fun create(@Provides context: Context): AppGraph
    }
}
