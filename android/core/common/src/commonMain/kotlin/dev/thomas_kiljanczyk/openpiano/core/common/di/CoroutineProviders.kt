package dev.thomas_kiljanczyk.openpiano.core.common.di

import dev.thomas_kiljanczyk.openpiano.core.common.ioDispatcher
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.BindingContainer
import dev.zacsweers.metro.ContributesTo
import dev.zacsweers.metro.Provides
import dev.zacsweers.metro.SingleIn
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

@ContributesTo(AppScope::class)
@BindingContainer
object CoroutineProviders {

    @Provides
    @Dispatcher(OpenPianoDispatcher.Default)
    fun providesDefaultDispatcher(): CoroutineDispatcher = Dispatchers.Default

    @Provides
    @Dispatcher(OpenPianoDispatcher.IO)
    fun providesIoDispatcher(): CoroutineDispatcher = ioDispatcher

    @Provides
    @SingleIn(AppScope::class)
    @ApplicationScope
    fun providesApplicationScope(
        @Dispatcher(OpenPianoDispatcher.Default) dispatcher: CoroutineDispatcher,
    ): CoroutineScope = CoroutineScope(SupervisorJob() + dispatcher)
}
