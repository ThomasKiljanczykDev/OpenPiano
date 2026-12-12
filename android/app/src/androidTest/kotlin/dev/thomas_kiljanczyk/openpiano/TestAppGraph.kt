package dev.thomas_kiljanczyk.openpiano

import android.content.Context
import dev.thomas_kiljanczyk.openpiano.core.audio.AudioEngine
import dev.thomas_kiljanczyk.openpiano.core.audio.OboeAudioEngine
import dev.thomas_kiljanczyk.openpiano.core.data.repository.UserPreferencesRepository
import dev.thomas_kiljanczyk.openpiano.core.data.repository.UserPreferencesRepositoryImpl
import dev.thomas_kiljanczyk.openpiano.core.testing.FakeAudioEngine
import dev.thomas_kiljanczyk.openpiano.core.testing.FakeUserPreferencesRepository
import dev.thomas_kiljanczyk.openpiano.di.OpenPianoGraph
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.DependencyGraph
import dev.zacsweers.metro.Provides
import dev.zacsweers.metro.SingleIn

@DependencyGraph(AppScope::class, excludes = [OboeAudioEngine::class, UserPreferencesRepositoryImpl::class])
interface TestAppGraph : OpenPianoGraph {
    val fakeRepository: FakeUserPreferencesRepository
    val fakeAudioEngine: FakeAudioEngine

    @Provides
    @SingleIn(AppScope::class)
    fun providesFakeRepository(): FakeUserPreferencesRepository = FakeUserPreferencesRepository()

    @Provides
    fun providesRepository(fake: FakeUserPreferencesRepository): UserPreferencesRepository = fake

    @Provides
    @SingleIn(AppScope::class)
    fun providesFakeAudioEngine(): FakeAudioEngine = FakeAudioEngine()

    @Provides
    fun providesAudioEngine(fake: FakeAudioEngine): AudioEngine = fake

    @DependencyGraph.Factory
    fun interface Factory {
        fun create(@Provides context: Context): TestAppGraph
    }
}
